package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.AppLanguage
import com.example.core.LanguagePreferences
import com.example.data.AccountStatus
import com.example.data.AdminRecord
import com.example.data.AppNotification
import com.example.data.AuthHelper
import com.example.data.Booking
import com.example.data.CaregiverProfile
import com.example.data.CompanySettings
import com.example.data.Conversation
import com.example.data.DefaultServicesCatalog
import com.example.data.FamilyMember
import com.example.data.HealthcareRepository
import com.example.data.HealthcareService
import com.example.data.PatientProfile
import com.example.data.PaymentRecord
import com.example.data.UserAccount
import com.example.data.UserRole
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

class MainViewModel(
    val repository: HealthcareRepository,
    private val languagePreferences: LanguagePreferences,
    val currentUserId: String
) : ViewModel() {

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val events: SharedFlow<String> = _events.asSharedFlow()

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    // For authorized Admins only: allows previewing Patient/Nurse flows on a single test phone
    private val _adminWorkspaceOverride = MutableStateFlow<UserRole?>(null)
    val adminWorkspaceOverride: StateFlow<UserRole?> = _adminWorkspaceOverride.asStateFlow()

    val language: StateFlow<AppLanguage> = languagePreferences.languageFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), AppLanguage.EN)

    val userAccountState: StateFlow<UiState<UserAccount?>> =
        repository.observeUserAccount(currentUserId).toUiState("account")

    val adminRecordState: StateFlow<UiState<AdminRecord?>> =
        repository.observeAdminRecord(currentUserId).toUiState("admin")

    val isAuthorizedAdmin: StateFlow<Boolean> = adminRecordState
        .map { state ->
            val fromDoc = (state as? UiState.Success)?.data?.active == true
            val fromBootstrap = AuthHelper.isBootstrappedAdmin(Firebase.auth.currentUser)
            fromDoc || fromBootstrap
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), AuthHelper.isBootstrappedAdmin(Firebase.auth.currentUser))

    val effectiveRole: StateFlow<UserRole?> = combine(
        userAccountState,
        isAuthorizedAdmin,
        adminWorkspaceOverride
    ) { accountState, isAdmin, overrideRole ->
        if (isAdmin && overrideRole != null) {
            overrideRole
        } else if (isAdmin) {
            UserRole.ADMIN
        } else {
            val acct = (accountState as? UiState.Success)?.data
            acct?.let { UserRole.fromWire(it.role) }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    val services: StateFlow<List<HealthcareService>> = repository.observeServices(currentUserId)
        .catch { error ->
            unwrapOrThrow(error, "services")
            emit(DefaultServicesCatalog.all)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), DefaultServicesCatalog.all)

    val companySettings: StateFlow<CompanySettings> = repository.observeCompanySettings(currentUserId)
        .catch { error ->
            unwrapOrThrow(error, "company_settings")
            emit(CompanySettings())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), CompanySettings())

    val patientProfile: StateFlow<PatientProfile?> = repository.observePatientProfile(currentUserId)
        .catch { error ->
            unwrapOrThrow(error, "patient_profile")
            emit(null)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    val familyMembers: StateFlow<List<FamilyMember>> = repository.observeFamilyMembers(currentUserId)
        .catch { error ->
            unwrapOrThrow(error, "family_members")
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val caregiverProfile: StateFlow<CaregiverProfile?> = repository.observeCaregiverProfile(currentUserId)
        .catch { error ->
            unwrapOrThrow(error, "caregiver_profile")
            emit(null)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    val patientBookings: StateFlow<List<Booking>> = repository.observePatientBookings(currentUserId)
        .catch { error ->
            unwrapOrThrow(error, "patient_bookings")
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val patientPayments: StateFlow<List<PaymentRecord>> = repository.observePatientPayments(currentUserId)
        .catch { error ->
            unwrapOrThrow(error, "patient_payments")
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val nurseAssignedBookings: StateFlow<List<Booking>> = repository.observeNurseAssignedBookings(currentUserId)
        .catch { error ->
            unwrapOrThrow(error, "nurse_bookings")
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val userNotifications: StateFlow<List<AppNotification>> =
        repository.observeNotifications(currentUserId, currentUserId)
            .catch { error ->
                unwrapOrThrow(error, "notifications")
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val userConversations: StateFlow<List<Conversation>> =
        repository.observeConversationsForParticipant(currentUserId, currentUserId)
            .catch { error ->
                unwrapOrThrow(error, "conversations")
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    init {
        viewModelScope.launch {
            if (AuthHelper.isBootstrappedAdmin(Firebase.auth.currentUser)) {
                repository.ensureBootstrappedAdminDocument()
            }
        }
    }

    fun switchAdminWorkspace(role: UserRole?) {
        if (isAuthorizedAdmin.value) {
            _adminWorkspaceOverride.value = role
        }
    }

    fun setLanguage(lang: AppLanguage) {
        viewModelScope.launch {
            languagePreferences.setLanguage(lang)
            repository.updatePreferredLanguage(lang.code)
        }
    }

    fun registerOrUpdatePatient(profile: PatientProfile, isNew: Boolean, onSuccess: () -> Unit = {}) {
        runAction("Profile saved successfully!") {
            repository.registerOrUpdatePatient(profile, isNew).also { result ->
                if (result.isSuccess) onSuccess()
            }
        }
    }

    fun saveFamilyMember(member: FamilyMember, onSuccess: () -> Unit = {}) {
        runAction("Family member saved.") {
            repository.saveFamilyMember(member).also { result ->
                if (result.isSuccess) onSuccess()
            }
        }
    }

    fun deleteFamilyMember(memberId: String) {
        runAction("Family member removed.") {
            repository.deleteFamilyMember(memberId)
        }
    }

    fun registerOrUpdateCaregiver(
        profile: CaregiverProfile,
        isNew: Boolean,
        resubmit: Boolean = false,
        onSuccess: () -> Unit = {}
    ) {
        val msg = if (isNew || resubmit) {
            "Caregiver profile submitted for Admin verification."
        } else {
            "Caregiver profile updated."
        }
        runAction(msg) {
            repository.registerOrUpdateCaregiver(profile, isNew, resubmit).also { result ->
                if (result.isSuccess) onSuccess()
            }
        }
    }

    fun createBooking(
        forFamilyMemberId: String,
        forPersonName: String,
        service: HealthcareService,
        medicalCondition: String,
        serviceAddress: String,
        preferredStartDate: String,
        preferredShift: String,
        durationLabel: String,
        additionalInstructions: String,
        emergencyContact: String,
        onCreated: (Booking) -> Unit
    ) {
        val p = patientProfile.value
        val account = (userAccountState.value as? UiState.Success)?.data
        val patientName = p?.fullName?.ifBlank { account?.fullName } ?: Firebase.auth.currentUser?.displayName ?: "Patient"
        val patientPhone = p?.mobileNumber?.ifBlank { account?.phone } ?: emergencyContact

        viewModelScope.launch {
            _busy.value = true
            val result = repository.createBooking(
                patientName = patientName,
                patientPhone = patientPhone,
                forFamilyMemberId = forFamilyMemberId,
                forPersonName = forPersonName,
                service = service,
                medicalCondition = medicalCondition,
                serviceAddress = serviceAddress,
                preferredStartDate = preferredStartDate,
                preferredShift = preferredShift,
                durationLabel = durationLabel,
                additionalInstructions = additionalInstructions,
                emergencyContact = emergencyContact
            )
            _busy.value = false
            result.onSuccess { booking ->
                _events.tryEmit("Booking ${booking.bookingCode} submitted! Pending Admin approval.")
                onCreated(booking)
            }.onFailure { err ->
                _events.tryEmit(err.localizedMessage ?: "Failed to create booking.")
            }
        }
    }

    fun cancelBooking(bookingId: String) {
        runAction("Booking cancelled.") {
            repository.cancelBookingByPatient(bookingId)
        }
    }

    fun submitPaymentProof(
        booking: Booking,
        utrNumber: String,
        paymentDate: String,
        screenshotUrl: String,
        existingRejectedPaymentId: String? = null,
        onSuccess: () -> Unit = {}
    ) {
        val upiId = companySettings.value.upiId
        runAction("Payment proof submitted! Status: Pending Verification by Admin.") {
            repository.submitPaymentProof(
                booking = booking,
                companyUpiId = upiId,
                utrNumber = utrNumber,
                paymentDate = paymentDate,
                screenshotUrl = screenshotUrl,
                existingRejectedPaymentId = existingRejectedPaymentId
            ).also { if (it.isSuccess) onSuccess() }
        }
    }

    fun markNotificationRead(id: String) {
        viewModelScope.launch {
            repository.markNotificationRead(id)
        }
    }

    fun openAdminSupportChat(role: UserRole, onReady: (Conversation) -> Unit) {
        val name = when (role) {
            UserRole.PATIENT -> patientProfile.value?.fullName
            UserRole.NURSE -> caregiverProfile.value?.fullName
            UserRole.ADMIN -> "Admin"
        }?.takeIf { it.isNotBlank() } ?: Firebase.auth.currentUser?.displayName ?: "User"

        viewModelScope.launch {
            _busy.value = true
            val result = repository.openOrCreateAdminSupportConversation(name, role)
            _busy.value = false
            result.onSuccess(onReady)
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Could not start support chat.") }
        }
    }

    fun openBookingChat(booking: Booking, role: UserRole, onReady: (Conversation) -> Unit) {
        viewModelScope.launch {
            _busy.value = true
            val result = repository.openOrCreateBookingNurseConversation(booking, role)
            _busy.value = false
            result.onSuccess(onReady)
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Could not open chat.") }
        }
    }

    fun emitMessage(msg: String) {
        _events.tryEmit(msg)
    }

    private fun runAction(successMessage: String, block: suspend () -> Result<Unit>) {
        viewModelScope.launch {
            _busy.value = true
            val result = block()
            _busy.value = false
            result.onSuccess {
                _events.tryEmit(successMessage)
            }.onFailure { err ->
                _events.tryEmit(err.localizedMessage ?: "Operation failed.")
            }
        }
    }

    private fun <T> Flow<T>.toUiState(label: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val root = unwrapOrThrow(error, label)
                emit(UiState.Error(root.message ?: "Failed to load $label"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    private fun unwrapOrThrow(error: Throwable, label: String): Throwable {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val root = firestoreError ?: error
        Log.w(TAG, "Stream error ($label)", root)
        return root
    }

    private companion object {
        const val TAG = "MainViewModel"
        const val STOP_TIMEOUT_MS = 5000L
    }
}
