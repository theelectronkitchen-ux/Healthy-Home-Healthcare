package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AccountStatus
import com.example.data.AppNotification
import com.example.data.Booking
import com.example.data.BookingStatus
import com.example.data.CaregiverProfile
import com.example.data.CompanySettings
import com.example.data.Conversation
import com.example.data.FamilyMember
import com.example.data.HealthcareRepository
import com.example.data.HealthcareService
import com.example.data.PatientProfile
import com.example.data.PaymentRecord
import com.example.data.PaymentStatus
import com.example.data.UserAccount
import com.example.data.VerificationStatus
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class AdminDashboardSummary(
    val totalPatients: Int = 0,
    val totalNurses: Int = 0,
    val pendingNurseVerifications: Int = 0,
    val totalBookings: Int = 0,
    val pendingBookings: Int = 0,
    val approvedBookings: Int = 0,
    val completedBookings: Int = 0,
    val pendingPayments: Int = 0,
    val verifiedPayments: Int = 0,
    val totalVerifiedCollectionsInr: Double = 0.0
)

class AdminViewModel(
    private val repository: HealthcareRepository,
    private val adminUid: String
) : ViewModel() {

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val events: SharedFlow<String> = _events.asSharedFlow()

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    val allUsers: StateFlow<List<UserAccount>> = repository.observeAllUsersForAdmin(adminUid)
        .catch { unwrapOrThrow(it, "allUsers"); emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val allPatients: StateFlow<List<PatientProfile>> = repository.observeAllPatientsForAdmin(adminUid)
        .catch { unwrapOrThrow(it, "allPatients"); emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val allFamilyMembers: StateFlow<List<FamilyMember>> = repository.observeAllFamilyMembersForAdmin(adminUid)
        .catch { unwrapOrThrow(it, "allFamilyMembers"); emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val allCaregivers: StateFlow<List<CaregiverProfile>> = repository.observeAllCaregiversForAdmin(adminUid)
        .catch { unwrapOrThrow(it, "allCaregivers"); emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val allBookings: StateFlow<List<Booking>> = repository.observeAllBookingsForAdmin(adminUid)
        .catch { unwrapOrThrow(it, "allBookings"); emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val allPayments: StateFlow<List<PaymentRecord>> = repository.observeAllPaymentsForAdmin(adminUid)
        .catch { unwrapOrThrow(it, "allPayments"); emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val adminNotifications: StateFlow<List<AppNotification>> =
        repository.observeNotifications("ADMIN", adminUid)
            .catch { unwrapOrThrow(it, "adminNotifications"); emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val adminConversations: StateFlow<List<Conversation>> =
        repository.observeConversationsForParticipant("ADMIN", adminUid)
            .catch { unwrapOrThrow(it, "adminConversations"); emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val summary: StateFlow<AdminDashboardSummary> = combine(
        allPatients,
        allCaregivers,
        allBookings,
        allPayments
    ) { patients, caregivers, bookings, payments ->
        val verifiedPayments = payments.filter { it.status == PaymentStatus.PAID.wireValue }
        AdminDashboardSummary(
            totalPatients = patients.size,
            totalNurses = caregivers.size,
            pendingNurseVerifications = caregivers.count { it.verificationStatus == VerificationStatus.PENDING_VERIFICATION.wireValue },
            totalBookings = bookings.size,
            pendingBookings = bookings.count { it.status == BookingStatus.PENDING_APPROVAL.wireValue },
            approvedBookings = bookings.count {
                it.status == BookingStatus.APPROVED.wireValue ||
                    it.status == BookingStatus.NURSE_ASSIGNED.wireValue ||
                    it.status == BookingStatus.IN_PROGRESS.wireValue
            },
            completedBookings = bookings.count { it.status == BookingStatus.COMPLETED.wireValue },
            pendingPayments = payments.count { it.status == PaymentStatus.PENDING_VERIFICATION.wireValue },
            verifiedPayments = verifiedPayments.size,
            totalVerifiedCollectionsInr = verifiedPayments.sumOf { it.amountInr }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), AdminDashboardSummary())

    fun updateUserAccountStatus(targetUid: String, status: AccountStatus) {
        runAction("Account status updated to ${status.wireValue}.") {
            repository.adminUpdateUserAccountStatus(targetUid, status)
        }
    }

    fun reviewCaregiver(
        caregiverUid: String,
        status: VerificationStatus,
        active: Boolean,
        remarks: String
    ) {
        val label = when (status) {
            VerificationStatus.VERIFIED -> if (active) "Nurse verified and activated." else "Nurse deactivated."
            VerificationStatus.REJECTED -> "Nurse verification rejected."
            VerificationStatus.PENDING_VERIFICATION -> "Status set to pending."
        }
        runAction(label) {
            repository.adminReviewCaregiver(caregiverUid, status, active, remarks)
        }
    }

    fun approveOrRejectBooking(booking: Booking, approved: Boolean, finalAmountInr: Double, remarks: String) {
        runAction(if (approved) "Booking ${booking.bookingCode} approved." else "Booking ${booking.bookingCode} rejected.") {
            repository.adminApproveOrRejectBooking(booking, approved, finalAmountInr, remarks)
        }
    }

    fun assignNurse(booking: Booking, nurse: CaregiverProfile) {
        runAction("Assigned ${nurse.fullName} to ${booking.bookingCode}.") {
            repository.adminAssignNurseToBooking(booking, nurse)
        }
    }

    fun updateBookingStatus(booking: Booking, status: BookingStatus) {
        runAction("Booking ${booking.bookingCode} marked ${status.wireValue.replace('_', ' ')}.") {
            repository.adminUpdateBookingStatus(booking, status)
        }
    }

    fun verifyOrRejectPayment(payment: PaymentRecord, verifiedPaid: Boolean, reasonOrRemarks: String) {
        runAction(
            if (verifiedPaid) "Payment verified & marked PAID."
            else "Payment rejected. Patient notified to resubmit."
        ) {
            repository.adminVerifyOrRejectPayment(payment, verifiedPaid, reasonOrRemarks)
        }
    }

    fun saveService(service: HealthcareService) {
        runAction("Service '${service.name}' saved.") {
            repository.adminSaveService(service)
        }
    }

    fun seedDefaultServices() {
        runAction("Default 8 healthcare services synced.") {
            repository.seedDefaultServicesAndSettingsIfMissing()
        }
    }

    fun saveCompanySettings(settings: CompanySettings) {
        runAction("Company details & UPI settings saved.") {
            repository.adminSaveCompanySettings(settings)
        }
    }

    fun markNotificationRead(id: String) {
        viewModelScope.launch { repository.markNotificationRead(id) }
    }

    private fun runAction(successMsg: String, block: suspend () -> Result<Unit>) {
        viewModelScope.launch {
            _busy.value = true
            val result = block()
            _busy.value = false
            result.onSuccess { _events.tryEmit(successMsg) }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Admin action failed.") }
        }
    }

    private fun unwrapOrThrow(error: Throwable, label: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        Log.w("AdminViewModel", "Error observing $label", firestoreError ?: error)
    }
}
