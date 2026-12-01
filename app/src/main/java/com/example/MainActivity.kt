package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.core.AppLanguage
import com.example.core.CompanyDefaults
import com.example.core.LanguagePreferences
import com.example.core.LocalAppStrings
import com.example.core.stringsFor
import com.example.data.AuthHelper
import com.example.data.Booking
import com.example.data.Conversation
import com.example.data.HealthcareRepository
import com.example.data.HealthcareService
import com.example.data.UserRole
import com.example.data.VerificationStatus
import com.example.ui.admin.AdminBookingsTab
import com.example.ui.admin.AdminMoreTab
import com.example.ui.admin.AdminNursesTab
import com.example.ui.admin.AdminOverviewTab
import com.example.ui.admin.AdminPaymentsTab
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.NurseRegistrationScreen
import com.example.ui.auth.PatientRegistrationScreen
import com.example.ui.auth.RoleSelectionScreen
import com.example.ui.chat.ChatThreadScreen
import com.example.ui.chat.ConversationsListSection
import com.example.ui.nurse.NurseHistoryTab
import com.example.ui.nurse.NurseHomeTab
import com.example.ui.nurse.NurseProfileTab
import com.example.ui.patient.BookServiceScreen
import com.example.ui.patient.ContactSupportAndAboutScreen
import com.example.ui.patient.FamilyMembersScreen
import com.example.ui.patient.NotificationsScreen
import com.example.ui.patient.PatientBookingsTab
import com.example.ui.patient.PatientHomeTab
import com.example.ui.patient.PatientProfileTab
import com.example.ui.patient.PaymentHistoryTab
import com.example.ui.patient.UpiPaymentScreen
import com.example.ui.theme.HealthyHomeTheme
import com.example.ui.viewmodel.AdminViewModel
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            HealthyHomeTheme {
                HealthyHomeAppRoot()
            }
        }
    }
}

@Composable
fun HealthyHomeAppRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val languagePrefs = remember(context) { LanguagePreferences(context.applicationContext) }
    val language by languagePrefs.languageFlow.collectAsStateWithLifecycle(initialValue = AppLanguage.EN)

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            currentUser = firebaseAuth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    CompositionLocalProvider(LocalAppStrings provides stringsFor(language)) {
        val user = currentUser
        if (user == null) {
            AuthScreen(
                language = language,
                onLanguageSelected = { lang -> scope.launch { languagePrefs.setLanguage(lang) } },
                onAuthSuccess = { currentUser = Firebase.auth.currentUser }
            )
        } else {
            val uid = user.uid
            key(uid) {
                AuthenticatedAppContent(
                    currentUserId = uid,
                    languagePrefs = languagePrefs,
                    onSignedOut = { currentUser = null }
                )
            }
        }
    }
}

@Composable
private fun AuthenticatedAppContent(
    currentUserId: String,
    languagePrefs: LanguagePreferences,
    onSignedOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val mainVm: MainViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                MainViewModel(HealthcareRepository(db), languagePrefs, currentUserId)
            }
        }
    )

    val accountState by mainVm.userAccountState.collectAsStateWithLifecycle()
    val isAuthorizedAdmin by mainVm.isAuthorizedAdmin.collectAsStateWithLifecycle()
    val effectiveRole by mainVm.effectiveRole.collectAsStateWithLifecycle()
    val language by mainVm.language.collectAsStateWithLifecycle()
    val busy by mainVm.busy.collectAsStateWithLifecycle()
    val patientProfile by mainVm.patientProfile.collectAsStateWithLifecycle()
    val caregiverProfile by mainVm.caregiverProfile.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(mainVm) {
        mainVm.events.collect { msg -> snackbarHostState.showSnackbar(msg) }
    }

    val doLogout: () -> Unit = {
        AuthHelper.signOut(credentialManager, scope, onSignOutComplete = onSignedOut)
    }

    var pendingOnboardingRole by rememberSaveable { mutableStateOf<String?>(null) }

    if (accountState is UiState.Loading && !isAuthorizedAdmin) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    // If user is neither an authorized Admin nor registered in `users/{uid}` yet -> Role Selection / Registration
    val account = (accountState as? UiState.Success)?.data
    if (!isAuthorizedAdmin && account == null) {
        when (pendingOnboardingRole) {
            UserRole.PATIENT.wireValue -> {
                PatientRegistrationScreen(
                    existingProfile = patientProfile,
                    busy = busy,
                    onBack = { pendingOnboardingRole = null },
                    onSubmit = { prof ->
                        mainVm.registerOrUpdatePatient(prof, isNew = true) {
                            pendingOnboardingRole = null
                        }
                    }
                )
            }
            UserRole.NURSE.wireValue -> {
                NurseRegistrationScreen(
                    currentUid = currentUserId,
                    existingProfile = caregiverProfile,
                    busy = busy,
                    onBack = { pendingOnboardingRole = null },
                    onUploadError = { mainVm.emitMessage(it) },
                    onSubmit = { prof, resubmit ->
                        mainVm.registerOrUpdateCaregiver(prof, isNew = true, resubmit = resubmit) {
                            pendingOnboardingRole = null
                        }
                    }
                )
            }
            else -> {
                RoleSelectionScreen(
                    language = language,
                    onLanguageSelected = mainVm::setLanguage,
                    onSelectPatient = { pendingOnboardingRole = UserRole.PATIENT.wireValue },
                    onSelectNurse = { pendingOnboardingRole = UserRole.NURSE.wireValue },
                    onLogout = doLogout
                )
            }
        }
        return
    }

    when (effectiveRole) {
        UserRole.ADMIN -> {
            AdminShell(
                mainVm = mainVm,
                currentUserId = currentUserId,
                snackbarHostState = snackbarHostState,
                onLogout = doLogout
            )
        }
        UserRole.NURSE -> {
            NurseShell(
                mainVm = mainVm,
                currentUserId = currentUserId,
                isAuthorizedAdmin = isAuthorizedAdmin,
                snackbarHostState = snackbarHostState,
                onLogout = doLogout
            )
        }
        else -> {
            PatientShell(
                mainVm = mainVm,
                currentUserId = currentUserId,
                isAuthorizedAdmin = isAuthorizedAdmin,
                snackbarHostState = snackbarHostState,
                onLogout = doLogout
            )
        }
    }
}

@Composable
private fun AdminWorkspaceSwitcherBar(
    activeRole: UserRole,
    onSwitch: (UserRole) -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(Icons.Default.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
            Text("View:", style = MaterialTheme.typography.labelSmall)
            listOf(UserRole.ADMIN to "Admin", UserRole.PATIENT to "Patient", UserRole.NURSE to "Nurse").forEach { (role, label) ->
                FilterChip(
                    selected = activeRole == role,
                    onClick = { onSwitch(role) },
                    label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                    modifier = Modifier.testTag("admin_switch_${role.wireValue.lowercase()}")
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PatientShell(
    mainVm: MainViewModel,
    currentUserId: String,
    isAuthorizedAdmin: Boolean,
    snackbarHostState: SnackbarHostState,
    onLogout: () -> Unit
) {
    val s = LocalAppStrings.current
    val profile by mainVm.patientProfile.collectAsStateWithLifecycle()
    val family by mainVm.familyMembers.collectAsStateWithLifecycle()
    val services by mainVm.services.collectAsStateWithLifecycle()
    val bookings by mainVm.patientBookings.collectAsStateWithLifecycle()
    val payments by mainVm.patientPayments.collectAsStateWithLifecycle()
    val notifications by mainVm.userNotifications.collectAsStateWithLifecycle()
    val conversations by mainVm.userConversations.collectAsStateWithLifecycle()
    val companySettings by mainVm.companySettings.collectAsStateWithLifecycle()
    val language by mainVm.language.collectAsStateWithLifecycle()
    val busy by mainVm.busy.collectAsStateWithLifecycle()

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var subScreen by remember { mutableStateOf<PatientSubScreen?>(null) }

    when (val sub = subScreen) {
        is PatientSubScreen.BookService -> {
            BookServiceScreen(
                patientProfile = profile,
                familyMembers = family,
                services = services,
                preselectedService = sub.preselected,
                busy = busy,
                onBack = { subScreen = null },
                onSubmitBooking = { famId, forName, svc, cond, addr, date, shift, dur, instr, emerg, onCreated ->
                    mainVm.createBooking(famId, forName, svc, cond, addr, date, shift, dur, instr, emerg, onCreated)
                }
            )
            return
        }
        is PatientSubScreen.UpiPayment -> {
            val latestBooking = bookings.firstOrNull { it.id == sub.booking.id } ?: sub.booking
            val latestPayment = payments.firstOrNull { it.bookingId == latestBooking.id }
            UpiPaymentScreen(
                currentUid = currentUserId,
                booking = latestBooking,
                companySettings = companySettings,
                existingPayment = latestPayment,
                busy = busy,
                onBack = { subScreen = null },
                onToast = mainVm::emitMessage,
                onSubmitProof = { utr, date, shotUrl, rejectedId ->
                    mainVm.submitPaymentProof(latestBooking, utr, date, shotUrl, rejectedId) {
                        subScreen = null
                        selectedTab = 2
                    }
                }
            )
            return
        }
        PatientSubScreen.Family -> {
            FamilyMembersScreen(
                members = family,
                busy = busy,
                onBack = { subScreen = null },
                onSaveMember = { mainVm.saveFamilyMember(it) },
                onDeleteMember = { mainVm.deleteFamilyMember(it) }
            )
            return
        }
        PatientSubScreen.Notifications -> {
            NotificationsScreen(
                notifications = notifications,
                onBack = { subScreen = null },
                onMarkRead = mainVm::markNotificationRead
            )
            return
        }
        is PatientSubScreen.SupportAbout -> {
            ContactSupportAndAboutScreen(
                settings = companySettings,
                showAboutFocus = sub.aboutFocus,
                onBack = { subScreen = null },
                onStartAdminChat = {
                    mainVm.openAdminSupportChat(UserRole.PATIENT) { conv ->
                        subScreen = PatientSubScreen.Chat(conv)
                    }
                }
            )
            return
        }
        PatientSubScreen.EditProfile -> {
            PatientRegistrationScreen(
                existingProfile = profile,
                busy = busy,
                onBack = { subScreen = null },
                onSubmit = { prof ->
                    mainVm.registerOrUpdatePatient(prof, isNew = profile == null) {
                        subScreen = null
                    }
                }
            )
            return
        }
        is PatientSubScreen.Chat -> {
            ChatThreadScreen(
                repository = mainVm.repository,
                conversation = sub.conversation,
                participantKey = currentUserId,
                viewerUid = currentUserId,
                senderName = profile?.fullName?.ifBlank { "Patient" } ?: "Patient",
                senderRole = UserRole.PATIENT,
                onBack = { subScreen = null }
            )
            return
        }
        null -> Unit
    }

    val unreadCount = notifications.count { !it.read }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            Column {
                TopAppBar(
                    title = { Text(CompanyDefaults.COMPANY_NAME, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    actions = {
                        IconButton(onClick = { subScreen = PatientSubScreen.Notifications }) {
                            BadgedBox(badge = { if (unreadCount > 0) Badge { Text(unreadCount.toString()) } }) {
                                Icon(Icons.Default.Notifications, contentDescription = s.notifications)
                            }
                        }
                    }
                )
                if (isAuthorizedAdmin) {
                    AdminWorkspaceSwitcherBar(activeRole = UserRole.PATIENT) { role ->
                        mainVm.switchAdminWorkspace(if (role == UserRole.ADMIN) null else role)
                    }
                }
            }
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(selected = selectedTab == 0, onClick = { selectedTab = 0 }, icon = { Icon(Icons.Default.Home, null) }, label = { Text(s.home, maxLines = 1) })
                NavigationBarItem(selected = selectedTab == 1, onClick = { selectedTab = 1 }, icon = { Icon(Icons.Default.CalendarMonth, null) }, label = { Text(s.bookings, maxLines = 1) })
                NavigationBarItem(selected = selectedTab == 2, onClick = { selectedTab = 2 }, icon = { Icon(Icons.Default.AccountBalanceWallet, null) }, label = { Text(s.payments, maxLines = 1) })
                NavigationBarItem(selected = selectedTab == 3, onClick = { selectedTab = 3 }, icon = { Icon(Icons.Default.Chat, null) }, label = { Text(s.messages, maxLines = 1) })
                NavigationBarItem(selected = selectedTab == 4, onClick = { selectedTab = 4 }, icon = { Icon(Icons.Default.Person, null) }, label = { Text(s.profile, maxLines = 1) })
            }
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            when (selectedTab) {
                0 -> PatientHomeTab(
                    profile = profile,
                    services = services,
                    bookings = bookings,
                    unreadNotifications = unreadCount,
                    onBookService = { svc -> subScreen = PatientSubScreen.BookService(svc) },
                    onOpenBookings = { selectedTab = 1 },
                    onOpenFamily = { subScreen = PatientSubScreen.Family },
                    onOpenPayments = { selectedTab = 2 },
                    onOpenNotifications = { subScreen = PatientSubScreen.Notifications },
                    onOpenSupport = { subScreen = PatientSubScreen.SupportAbout(aboutFocus = false) },
                    onOpenAbout = { subScreen = PatientSubScreen.SupportAbout(aboutFocus = true) },
                    onOpenProfile = { selectedTab = 4 }
                )
                1 -> PatientBookingsTab(
                    bookings = bookings,
                    onBookNew = { subScreen = PatientSubScreen.BookService(null) },
                    onPayBooking = { bk -> subScreen = PatientSubScreen.UpiPayment(bk) },
                    onChatNurse = { bk ->
                        mainVm.openBookingChat(bk, UserRole.PATIENT) { conv ->
                            subScreen = PatientSubScreen.Chat(conv)
                        }
                    },
                    onCancelBooking = mainVm::cancelBooking
                )
                2 -> PaymentHistoryTab(
                    payments = payments,
                    onResubmitPayment = { pay ->
                        val bk = bookings.firstOrNull { it.id == pay.bookingId }
                        if (bk != null) subScreen = PatientSubScreen.UpiPayment(bk)
                        else mainVm.emitMessage("Open My Bookings to resubmit payment.")
                    }
                )
                3 -> Box(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                    ConversationsListSection(
                        conversations = conversations,
                        currentUid = currentUserId,
                        isAdminView = false,
                        onOpenConversation = { subScreen = PatientSubScreen.Chat(it) },
                        onStartAdminSupport = {
                            mainVm.openAdminSupportChat(UserRole.PATIENT) { conv ->
                                subScreen = PatientSubScreen.Chat(conv)
                            }
                        }
                    )
                }
                4 -> PatientProfileTab(
                    profile = profile,
                    language = language,
                    onLanguageSelected = mainVm::setLanguage,
                    onEditProfile = { subScreen = PatientSubScreen.EditProfile },
                    onOpenFamily = { subScreen = PatientSubScreen.Family },
                    onOpenSupport = { subScreen = PatientSubScreen.SupportAbout(false) },
                    onOpenAbout = { subScreen = PatientSubScreen.SupportAbout(true) },
                    onLogout = onLogout
                )
            }
        }
    }
}

private sealed interface PatientSubScreen {
    data class BookService(val preselected: HealthcareService?) : PatientSubScreen
    data class UpiPayment(val booking: Booking) : PatientSubScreen
    data object Family : PatientSubScreen
    data object Notifications : PatientSubScreen
    data class SupportAbout(val aboutFocus: Boolean) : PatientSubScreen
    data object EditProfile : PatientSubScreen
    data class Chat(val conversation: Conversation) : PatientSubScreen
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NurseShell(
    mainVm: MainViewModel,
    currentUserId: String,
    isAuthorizedAdmin: Boolean,
    snackbarHostState: SnackbarHostState,
    onLogout: () -> Unit
) {
    val s = LocalAppStrings.current
    val profile by mainVm.caregiverProfile.collectAsStateWithLifecycle()
    val assignedBookings by mainVm.nurseAssignedBookings.collectAsStateWithLifecycle()
    val notifications by mainVm.userNotifications.collectAsStateWithLifecycle()
    val conversations by mainVm.userConversations.collectAsStateWithLifecycle()
    val companySettings by mainVm.companySettings.collectAsStateWithLifecycle()
    val language by mainVm.language.collectAsStateWithLifecycle()
    val busy by mainVm.busy.collectAsStateWithLifecycle()

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var editingProfile by remember { mutableStateOf(false) }
    var showNotifications by remember { mutableStateOf(false) }
    var activeChat by remember { mutableStateOf<Conversation?>(null) }

    if (editingProfile) {
        NurseRegistrationScreen(
            currentUid = currentUserId,
            existingProfile = profile,
            busy = busy,
            onBack = { editingProfile = false },
            onUploadError = mainVm::emitMessage,
            onSubmit = { prof, resubmit ->
                mainVm.registerOrUpdateCaregiver(prof, isNew = profile == null, resubmit = resubmit) {
                    editingProfile = false
                }
            }
        )
        return
    }
    if (showNotifications) {
        NotificationsScreen(
            notifications = notifications,
            onBack = { showNotifications = false },
            onMarkRead = mainVm::markNotificationRead
        )
        return
    }
    if (activeChat != null) {
        ChatThreadScreen(
            repository = mainVm.repository,
            conversation = activeChat!!,
            participantKey = currentUserId,
            viewerUid = currentUserId,
            senderName = profile?.fullName?.ifBlank { "Nurse" } ?: "Nurse",
            senderRole = UserRole.NURSE,
            onBack = { activeChat = null }
        )
        return
    }

    val unreadCount = notifications.count { !it.read }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            Column {
                TopAppBar(
                    title = { Text("Nurse / Caregiver Portal", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    actions = {
                        IconButton(onClick = { showNotifications = true }) {
                            BadgedBox(badge = { if (unreadCount > 0) Badge { Text(unreadCount.toString()) } }) {
                                Icon(Icons.Default.Notifications, contentDescription = s.notifications)
                            }
                        }
                    }
                )
                if (isAuthorizedAdmin) {
                    AdminWorkspaceSwitcherBar(activeRole = UserRole.NURSE) { role ->
                        mainVm.switchAdminWorkspace(if (role == UserRole.ADMIN) null else role)
                    }
                }
            }
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(selected = selectedTab == 0, onClick = { selectedTab = 0 }, icon = { Icon(Icons.Default.MedicalServices, null) }, label = { Text("Assigned", maxLines = 1) })
                NavigationBarItem(selected = selectedTab == 1, onClick = { selectedTab = 1 }, icon = { Icon(Icons.Default.History, null) }, label = { Text("History", maxLines = 1) })
                NavigationBarItem(selected = selectedTab == 2, onClick = { selectedTab = 2 }, icon = { Icon(Icons.Default.Chat, null) }, label = { Text(s.messages, maxLines = 1) })
                NavigationBarItem(selected = selectedTab == 3, onClick = { selectedTab = 3 }, icon = { Icon(Icons.Default.Person, null) }, label = { Text(s.profile, maxLines = 1) })
            }
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            when (selectedTab) {
                0 -> NurseHomeTab(
                    profile = profile,
                    assignedBookings = assignedBookings,
                    onEditProfile = { editingProfile = true },
                    onChatPatient = { bk ->
                        mainVm.openBookingChat(bk, UserRole.NURSE) { activeChat = it }
                    },
                    onContactAdmin = {
                        mainVm.openAdminSupportChat(UserRole.NURSE) { activeChat = it }
                    }
                )
                1 -> NurseHistoryTab(
                    assignedBookings = assignedBookings,
                    onChatPatient = { bk ->
                        mainVm.openBookingChat(bk, UserRole.NURSE) { activeChat = it }
                    }
                )
                2 -> Box(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                    ConversationsListSection(
                        conversations = conversations,
                        currentUid = currentUserId,
                        isAdminView = false,
                        onOpenConversation = { activeChat = it },
                        onStartAdminSupport = {
                            mainVm.openAdminSupportChat(UserRole.NURSE) { activeChat = it }
                        }
                    )
                }
                3 -> NurseProfileTab(
                    profile = profile,
                    companySettings = companySettings,
                    language = language,
                    onLanguageSelected = mainVm::setLanguage,
                    onEditProfile = { editingProfile = true },
                    onLogout = onLogout
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AdminShell(
    mainVm: MainViewModel,
    currentUserId: String,
    snackbarHostState: SnackbarHostState,
    onLogout: () -> Unit
) {
    val s = LocalAppStrings.current
    val adminVm: AdminViewModel = viewModel(
        key = "admin_$currentUserId",
        factory = viewModelFactory {
            initializer { AdminViewModel(mainVm.repository, currentUserId) }
        }
    )

    LaunchedEffect(adminVm) {
        adminVm.events.collect { msg -> snackbarHostState.showSnackbar(msg) }
    }

    val summary by adminVm.summary.collectAsStateWithLifecycle()
    val allUsers by adminVm.allUsers.collectAsStateWithLifecycle()
    val allPatients by adminVm.allPatients.collectAsStateWithLifecycle()
    val allFamily by adminVm.allFamilyMembers.collectAsStateWithLifecycle()
    val allCaregivers by adminVm.allCaregivers.collectAsStateWithLifecycle()
    val allBookings by adminVm.allBookings.collectAsStateWithLifecycle()
    val allPayments by adminVm.allPayments.collectAsStateWithLifecycle()
    val adminNotifications by adminVm.adminNotifications.collectAsStateWithLifecycle()
    val adminConversations by adminVm.adminConversations.collectAsStateWithLifecycle()
    val services by mainVm.services.collectAsStateWithLifecycle()
    val companySettings by mainVm.companySettings.collectAsStateWithLifecycle()
    val language by mainVm.language.collectAsStateWithLifecycle()

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var showNotifications by remember { mutableStateOf(false) }
    var activeChat by remember { mutableStateOf<Conversation?>(null) }

    if (showNotifications) {
        NotificationsScreen(
            notifications = adminNotifications,
            onBack = { showNotifications = false },
            onMarkRead = adminVm::markNotificationRead
        )
        return
    }
    if (activeChat != null) {
        ChatThreadScreen(
            repository = mainVm.repository,
            conversation = activeChat!!,
            participantKey = "ADMIN",
            viewerUid = currentUserId,
            senderName = "Healthy Home Admin",
            senderRole = UserRole.ADMIN,
            onBack = { activeChat = null }
        )
        return
    }

    val unreadCount = adminNotifications.count { !it.read }
    val verifiedNurses = remember(allCaregivers) {
        allCaregivers.filter {
            it.verificationStatus == VerificationStatus.VERIFIED.wireValue && it.active
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            Column {
                TopAppBar(
                    title = { Text(s.adminDashboardTitle, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    actions = {
                        IconButton(onClick = { showNotifications = true }) {
                            BadgedBox(badge = { if (unreadCount > 0) Badge { Text(unreadCount.toString()) } }) {
                                Icon(Icons.Default.Notifications, contentDescription = s.notifications)
                            }
                        }
                    }
                )
                AdminWorkspaceSwitcherBar(activeRole = UserRole.ADMIN) { role ->
                    mainVm.switchAdminWorkspace(if (role == UserRole.ADMIN) null else role)
                }
            }
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(selected = selectedTab == 0, onClick = { selectedTab = 0 }, icon = { Icon(Icons.Default.Dashboard, null) }, label = { Text("Stats", maxLines = 1) })
                NavigationBarItem(selected = selectedTab == 1, onClick = { selectedTab = 1 }, icon = { Icon(Icons.Default.CalendarMonth, null) }, label = { Text(s.bookings, maxLines = 1) })
                NavigationBarItem(selected = selectedTab == 2, onClick = { selectedTab = 2 }, icon = { Icon(Icons.Default.AccountBalanceWallet, null) }, label = { Text(s.payments, maxLines = 1) })
                NavigationBarItem(selected = selectedTab == 3, onClick = { selectedTab = 3 }, icon = { Icon(Icons.Default.MedicalServices, null) }, label = { Text(s.nursesTab, maxLines = 1) })
                NavigationBarItem(selected = selectedTab == 4, onClick = { selectedTab = 4 }, icon = { Icon(Icons.Default.MoreHoriz, null) }, label = { Text("More", maxLines = 1) })
            }
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            when (selectedTab) {
                0 -> AdminOverviewTab(
                    summary = summary,
                    onJumpToBookings = { selectedTab = 1 },
                    onJumpToPayments = { selectedTab = 2 },
                    onJumpToNurses = { selectedTab = 3 },
                    onJumpToMore = { selectedTab = 4 }
                )
                1 -> AdminBookingsTab(
                    bookings = allBookings,
                    verifiedNurses = verifiedNurses,
                    onApproveOrReject = adminVm::approveOrRejectBooking,
                    onAssignNurse = adminVm::assignNurse,
                    onUpdateStatus = adminVm::updateBookingStatus
                )
                2 -> AdminPaymentsTab(
                    payments = allPayments,
                    totalVerifiedCollectionsInr = summary.totalVerifiedCollectionsInr,
                    onVerifyOrReject = adminVm::verifyOrRejectPayment
                )
                3 -> AdminNursesTab(
                    caregivers = allCaregivers,
                    onReviewCaregiver = adminVm::reviewCaregiver
                )
                4 -> AdminMoreTab(
                    users = allUsers,
                    patients = allPatients,
                    familyMembers = allFamily,
                    services = services,
                    companySettings = companySettings,
                    conversations = adminConversations,
                    currentUid = currentUserId,
                    language = language,
                    onLanguageSelected = mainVm::setLanguage,
                    onUpdateAccountStatus = adminVm::updateUserAccountStatus,
                    onSaveService = adminVm::saveService,
                    onSeedServices = adminVm::seedDefaultServices,
                    onSaveCompanySettings = adminVm::saveCompanySettings,
                    onOpenConversation = { activeChat = it },
                    onLogout = onLogout
                )
            }
        }
    }
}
