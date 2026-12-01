package com.example.ui.auth

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.core.AppLanguage
import com.example.core.CompanyDefaults
import com.example.core.LocalAppStrings
import com.example.data.AuthHelper
import com.example.data.CaregiverProfile
import com.example.data.PatientProfile
import com.example.ui.components.DocumentUploadRow
import com.example.ui.components.LanguageSelectorRow
import com.example.ui.components.SimpleDropdownField
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

@Composable
fun AuthScreen(
    language: AppLanguage,
    onLanguageSelected: (AppLanguage) -> Unit,
    onAuthSuccess: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val s = LocalAppStrings.current

    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        AuthHelper.attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = onAuthSuccess,
            onUnauthenticated = {},
            scope = scope
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.background
                    )
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top bar with Location Badge & Language switcher
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            Icons.Default.LocationOn,
                            contentDescription = "Ranchi, Jharkhand",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Ranchi, Jharkhand",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(
                        onClick = {
                            onLanguageSelected(if (language == AppLanguage.EN) AppLanguage.HI else AppLanguage.EN)
                        },
                        modifier = Modifier.testTag("auth_language_toggle")
                    ) {
                        Text(if (language == AppLanguage.EN) "हिंदी" else "English")
                    }
                }
            }

            // Hero Healthcare Artwork
            Card(
                shape = RoundedCornerShape(24.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box {
                    Image(
                        painter = painterResource(id = R.drawable.img_hero_healthcare),
                        contentDescription = CompanyDefaults.COMPANY_NAME,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(210.dp)
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(210.dp)
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color.Transparent, Color(0xCC043F2D))
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(18.dp)
                    ) {
                        Text(
                            text = CompanyDefaults.COMPANY_NAME,
                            style = MaterialTheme.typography.headlineSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = s.tagline,
                            style = MaterialTheme.typography.titleSmall,
                            color = Color(0xFFC5F2DF)
                        )
                    }
                }
            }

            // Main Sign-In Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.HealthAndSafety,
                            contentDescription = CompanyDefaults.COMPANY_NAME,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(32.dp)
                        )
                    }

                    Text(
                        text = s.signInSubtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )

                    if (!errorMessage.isNullOrBlank()) {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = errorMessage!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    Button(
                        onClick = {
                            errorMessage = null
                            isLoading = true
                            AuthHelper.onGoogleSignInClicked(
                                context = context,
                                credentialManager = credentialManager,
                                onAuthSuccess = {
                                    isLoading = false
                                    onAuthSuccess()
                                },
                                onAuthError = { msg ->
                                    isLoading = false
                                    errorMessage = msg
                                },
                                scope = scope,
                                onAuthCancelled = {
                                    isLoading = false
                                }
                            )
                        },
                        enabled = !isLoading,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("google_sign_in_button")
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(Icons.Default.VerifiedUser, contentDescription = null)
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = s.signInWithGoogle,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }

                    Text(
                        text = "Patients, Caregivers & Authorized Admins sign in securely with Google.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }

            // Company Contact Footer
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Phone, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        Text(CompanyDefaults.CONTACT_NUMBER, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    }
                    Text(
                        text = CompanyDefaults.OFFICE_ADDRESS,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = CompanyDefaults.EMAIL,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoleSelectionScreen(
    language: AppLanguage,
    onLanguageSelected: (AppLanguage) -> Unit,
    onSelectPatient: () -> Unit,
    onSelectNurse: () -> Unit,
    onLogout: () -> Unit
) {
    val s = LocalAppStrings.current
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(CompanyDefaults.COMPANY_NAME) },
                actions = {
                    IconButton(onClick = onLogout, modifier = Modifier.testTag("role_logout_button")) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = s.logout)
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(s.chooseRoleTitle, style = MaterialTheme.typography.headlineSmall)
            Text(
                s.chooseRoleSubtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            LanguageSelectorRow(current = language, onSelect = onLanguageSelected)

            // Patient Role Card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onSelectPatient)
                    .testTag("select_patient_role_card"),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(28.dp))
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(s.registerAsPatient, style = MaterialTheme.typography.titleMedium)
                        Text(
                            s.registerAsPatientDesc,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Nurse / Caregiver Role Card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onSelectNurse)
                    .testTag("select_nurse_role_card"),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.secondary)
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.secondaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.MedicalServices, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(28.dp))
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(s.registerAsNurse, style = MaterialTheme.typography.titleMedium)
                        Text(
                            s.registerAsNurseDesc,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.LocalHospital, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(
                        text = "Admin accounts are provisioned strictly by Healthy Home Healthcare management and cannot be self-registered.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PatientRegistrationScreen(
    existingProfile: PatientProfile?,
    busy: Boolean,
    onBack: (() -> Unit)?,
    onSubmit: (PatientProfile) -> Unit
) {
    if (onBack != null) {
        BackHandler(onBack = onBack)
    }
    val s = LocalAppStrings.current
    val currentUser = Firebase.auth.currentUser
    var fullName by rememberSaveable { mutableStateOf(existingProfile?.fullName ?: currentUser?.displayName.orEmpty()) }
    var ageText by rememberSaveable { mutableStateOf(existingProfile?.age?.takeIf { it > 0 }?.toString() ?: "") }
    var gender by rememberSaveable { mutableStateOf(existingProfile?.gender ?: "Male") }
    var mobile by rememberSaveable { mutableStateOf(existingProfile?.mobileNumber ?: "") }
    var altMobile by rememberSaveable { mutableStateOf(existingProfile?.alternateMobile ?: "") }
    var email by rememberSaveable { mutableStateOf(existingProfile?.email ?: currentUser?.email.orEmpty()) }
    var address by rememberSaveable { mutableStateOf(existingProfile?.fullAddress ?: "") }
    var state by rememberSaveable { mutableStateOf(existingProfile?.state ?: CompanyDefaults.DEFAULT_STATE) }
    var district by rememberSaveable { mutableStateOf(existingProfile?.district ?: CompanyDefaults.DEFAULT_DISTRICT) }
    var city by rememberSaveable { mutableStateOf(existingProfile?.city ?: CompanyDefaults.DEFAULT_CITY) }
    var pinCode by rememberSaveable { mutableStateOf(existingProfile?.pinCode ?: "834001") }
    var emergencyContact by rememberSaveable { mutableStateOf(existingProfile?.emergencyContact ?: "") }
    var prefLang by rememberSaveable { mutableStateOf(existingProfile?.preferredLanguage ?: s.language.code) }
    var validationError by remember { mutableStateOf<String?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (existingProfile == null) s.registerAsPatient else s.profile) },
                navigationIcon = {
                    if (onBack != null) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (!validationError.isNullOrBlank()) {
                Surface(color = MaterialTheme.colorScheme.errorContainer, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Text(validationError!!, color = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.padding(12.dp), style = MaterialTheme.typography.bodySmall)
                }
            }

            OutlinedTextField(value = fullName, onValueChange = { fullName = it }, label = { Text(s.fullName) }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("patient_name_input"))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = ageText,
                    onValueChange = { ageText = it.filter(Char::isDigit).take(3) },
                    label = { Text(s.age) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("patient_age_input")
                )
                SimpleDropdownField(
                    label = s.gender,
                    selected = gender,
                    options = listOf("Male", "Female", "Other"),
                    onSelected = { gender = it },
                    modifier = Modifier.weight(1.2f)
                )
            }
            OutlinedTextField(
                value = mobile,
                onValueChange = { mobile = it.take(15) },
                label = { Text(s.mobileNumber) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("patient_mobile_input")
            )
            OutlinedTextField(
                value = altMobile,
                onValueChange = { altMobile = it.take(15) },
                label = { Text(s.alternateMobile) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                label = { Text(s.email) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = address,
                onValueChange = { address = it },
                label = { Text(s.fullAddress) },
                minLines = 2,
                modifier = Modifier.fillMaxWidth().testTag("patient_address_input")
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = city, onValueChange = { city = it }, label = { Text(s.city) }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(value = district, onValueChange = { district = it }, label = { Text(s.district) }, singleLine = true, modifier = Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = state, onValueChange = { state = it }, label = { Text(s.state) }, singleLine = true, modifier = Modifier.weight(1.2f))
                OutlinedTextField(
                    value = pinCode,
                    onValueChange = { pinCode = it.filter(Char::isDigit).take(6) },
                    label = { Text(s.pinCode) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(0.8f)
                )
            }
            OutlinedTextField(
                value = emergencyContact,
                onValueChange = { emergencyContact = it },
                label = { Text(s.emergencyContact) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("patient_emergency_input")
            )
            SimpleDropdownField(
                label = s.languageLabel,
                selected = if (prefLang == "hi") "हिंदी (hi)" else "English (en)",
                options = listOf("English (en)", "हिंदी (hi)"),
                onSelected = { prefLang = if (it.contains("hi")) "hi" else "en" }
            )

            Spacer(Modifier.height(6.dp))
            Button(
                onClick = {
                    val ageVal = ageText.toIntOrNull()
                    when {
                        fullName.trim().length < 2 -> validationError = "Please enter full name."
                        ageVal == null || ageVal !in 1..120 -> validationError = "Please enter a valid age (1–120)."
                        mobile.trim().length < 10 -> validationError = "Please enter a valid 10-digit mobile number."
                        address.trim().length < 5 -> validationError = "Please enter your complete home address."
                        pinCode.trim().length < 6 -> validationError = "Please enter a valid 6-digit PIN code."
                        emergencyContact.trim().length < 7 -> validationError = "Please enter an emergency contact number/name."
                        else -> {
                            validationError = null
                            onSubmit(
                                PatientProfile(
                                    fullName = fullName.trim(),
                                    age = ageVal,
                                    gender = gender,
                                    mobileNumber = mobile.trim(),
                                    alternateMobile = altMobile.trim(),
                                    email = email.trim(),
                                    fullAddress = address.trim(),
                                    state = state.trim().ifBlank { CompanyDefaults.DEFAULT_STATE },
                                    district = district.trim().ifBlank { CompanyDefaults.DEFAULT_DISTRICT },
                                    city = city.trim().ifBlank { CompanyDefaults.DEFAULT_CITY },
                                    pinCode = pinCode.trim(),
                                    emergencyContact = emergencyContact.trim(),
                                    preferredLanguage = prefLang
                                )
                            )
                        }
                    }
                },
                enabled = !busy,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("patient_submit_button")
            ) {
                if (busy) CircularProgressIndicator(modifier = Modifier.size(20.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                else Text(s.save)
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NurseRegistrationScreen(
    currentUid: String,
    existingProfile: CaregiverProfile?,
    busy: Boolean,
    onBack: (() -> Unit)?,
    onUploadError: (String) -> Unit,
    onSubmit: (CaregiverProfile, Boolean) -> Unit
) {
    if (onBack != null) {
        BackHandler(onBack = onBack)
    }
    val s = LocalAppStrings.current
    val currentUser = Firebase.auth.currentUser
    var fullName by rememberSaveable { mutableStateOf(existingProfile?.fullName ?: currentUser?.displayName.orEmpty()) }
    var fatherName by rememberSaveable { mutableStateOf(existingProfile?.fatherName ?: "") }
    var dob by rememberSaveable { mutableStateOf(existingProfile?.dateOfBirth ?: "") }
    var gender by rememberSaveable { mutableStateOf(existingProfile?.gender ?: "Female") }
    var mobile by rememberSaveable { mutableStateOf(existingProfile?.mobileNumber ?: "") }
    var altMobile by rememberSaveable { mutableStateOf(existingProfile?.alternateNumber ?: "") }
    var email by rememberSaveable { mutableStateOf(existingProfile?.email ?: currentUser?.email.orEmpty()) }
    var address by rememberSaveable { mutableStateOf(existingProfile?.address ?: "") }
    var city by rememberSaveable { mutableStateOf(existingProfile?.city ?: CompanyDefaults.DEFAULT_CITY) }
    var district by rememberSaveable { mutableStateOf(existingProfile?.district ?: CompanyDefaults.DEFAULT_DISTRICT) }
    var pinCode by rememberSaveable { mutableStateOf(existingProfile?.pinCode ?: "834001") }

    val qualifications = listOf("ANM", "GNM", "BSc Nursing", "Patient Attendant", "Caregiver", "Elderly Care", "Physiotherapist", "Other")
    var qualification by rememberSaveable { mutableStateOf(existingProfile?.qualification ?: "GNM") }
    var specialization by rememberSaveable { mutableStateOf(existingProfile?.specialization ?: "GNM") }
    var regNumber by rememberSaveable { mutableStateOf(existingProfile?.registrationNumber ?: "") }
    var experienceYears by rememberSaveable { mutableStateOf(existingProfile?.experienceYears?.toString() ?: "1") }
    var languagesKnown by rememberSaveable { mutableStateOf(existingProfile?.languagesKnown ?: "Hindi, English") }
    var preferredArea by rememberSaveable { mutableStateOf(existingProfile?.preferredWorkingArea ?: "Kanke Road, Lalpur, Ranchi") }
    var preferredShift by rememberSaveable { mutableStateOf(existingProfile?.preferredShift ?: "12-Hour Day") }
    var expectedSalary by rememberSaveable { mutableStateOf(existingProfile?.expectedSalary ?: "15000") }
    var availability by rememberSaveable { mutableStateOf(existingProfile?.availability ?: "Immediate") }

    var profilePhotoUrl by rememberSaveable { mutableStateOf(existingProfile?.profilePhotoUrl ?: "") }
    var govIdUrl by rememberSaveable { mutableStateOf(existingProfile?.govIdUrl ?: "") }
    var qualCertUrl by rememberSaveable { mutableStateOf(existingProfile?.qualificationCertUrl ?: "") }
    var expCertUrl by rememberSaveable { mutableStateOf(existingProfile?.experienceCertUrl ?: "") }
    var nursingRegUrl by rememberSaveable { mutableStateOf(existingProfile?.nursingRegCertUrl ?: "") }
    var validationError by remember { mutableStateOf<String?>(null) }

    val isRejected = existingProfile?.verificationStatus == "REJECTED"

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (existingProfile == null) s.registerAsNurse else s.profile) },
                navigationIcon = {
                    if (onBack != null) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (!validationError.isNullOrBlank()) {
                Surface(color = MaterialTheme.colorScheme.errorContainer, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Text(validationError!!, color = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.padding(12.dp), style = MaterialTheme.typography.bodySmall)
                }
            }

            Text("Personal Information", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            OutlinedTextField(value = fullName, onValueChange = { fullName = it }, label = { Text(s.fullName) }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("nurse_name_input"))
            OutlinedTextField(value = fatherName, onValueChange = { fatherName = it }, label = { Text(s.fatherName) }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = dob, onValueChange = { dob = it }, label = { Text(s.dob) }, placeholder = { Text("15/08/1996") }, singleLine = true, modifier = Modifier.weight(1.2f))
                SimpleDropdownField(label = s.gender, selected = gender, options = listOf("Female", "Male", "Other"), onSelected = { gender = it }, modifier = Modifier.weight(1f))
            }
            OutlinedTextField(value = mobile, onValueChange = { mobile = it.take(15) }, label = { Text(s.mobileNumber) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true, modifier = Modifier.fillMaxWidth().testTag("nurse_mobile_input"))
            OutlinedTextField(value = altMobile, onValueChange = { altMobile = it.take(15) }, label = { Text(s.alternateMobile) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text(s.email) }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text(s.fullAddress) }, minLines = 2, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = city, onValueChange = { city = it }, label = { Text(s.city) }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(value = district, onValueChange = { district = it }, label = { Text(s.district) }, singleLine = true, modifier = Modifier.weight(1f))
            }
            OutlinedTextField(value = pinCode, onValueChange = { pinCode = it.filter(Char::isDigit).take(6) }, label = { Text(s.pinCode) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())

            Spacer(Modifier.height(4.dp))
            Text("Professional Information", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            SimpleDropdownField(label = s.qualification, selected = qualification, options = qualifications, onSelected = { qualification = it; specialization = it })
            OutlinedTextField(value = regNumber, onValueChange = { regNumber = it }, label = { Text(s.registrationNumber) }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = experienceYears,
                    onValueChange = { experienceYears = it.filter(Char::isDigit).take(2) },
                    label = { Text(s.experienceYears) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(value = expectedSalary, onValueChange = { expectedSalary = it }, label = { Text(s.expectedSalary) }, singleLine = true, modifier = Modifier.weight(1f))
            }
            OutlinedTextField(value = languagesKnown, onValueChange = { languagesKnown = it }, label = { Text(s.languagesKnown) }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = preferredArea, onValueChange = { preferredArea = it }, label = { Text(s.preferredArea) }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SimpleDropdownField(
                    label = s.preferredShift,
                    selected = preferredShift,
                    options = listOf("12-Hour Day", "12-Hour Night", "24-Hour Full Time", "Visit Based"),
                    onSelected = { preferredShift = it },
                    modifier = Modifier.weight(1f)
                )
                SimpleDropdownField(
                    label = s.availability,
                    selected = availability,
                    options = listOf("Immediate", "Within 3 Days", "Within 1 Week", "Part-Time"),
                    onSelected = { availability = it },
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(Modifier.height(4.dp))
            Text(s.documentsSection, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            DocumentUploadRow("Profile Photograph", "caregiver_docs/$currentUid/profile_photo.jpg", profilePhotoUrl, { profilePhotoUrl = it }, onUploadError, "upload_profile_photo")
            DocumentUploadRow("Government ID Proof (Aadhaar / Voter ID)", "caregiver_docs/$currentUid/gov_id.jpg", govIdUrl, { govIdUrl = it }, onUploadError, "upload_gov_id")
            DocumentUploadRow("Qualification Certificate", "caregiver_docs/$currentUid/qualification_cert.jpg", qualCertUrl, { qualCertUrl = it }, onUploadError, "upload_qual_cert")
            DocumentUploadRow("Experience Certificate (Optional)", "caregiver_docs/$currentUid/experience_cert.jpg", expCertUrl, { expCertUrl = it }, onUploadError, "upload_exp_cert")
            DocumentUploadRow("Nursing Registration Certificate (If applicable)", "caregiver_docs/$currentUid/nursing_reg_cert.jpg", nursingRegUrl, { nursingRegUrl = it }, onUploadError, "upload_nursing_reg")

            Spacer(Modifier.height(8.dp))
            Button(
                onClick = {
                    val expVal = experienceYears.toIntOrNull() ?: 0
                    when {
                        fullName.trim().length < 2 -> validationError = "Please enter full name."
                        fatherName.trim().length < 2 -> validationError = "Please enter father's name."
                        dob.trim().length < 4 -> validationError = "Please enter date of birth."
                        mobile.trim().length < 10 -> validationError = "Please enter a valid mobile number."
                        address.trim().length < 5 -> validationError = "Please enter your full address."
                        pinCode.trim().length < 6 -> validationError = "Please enter a valid 6-digit PIN code."
                        else -> {
                            validationError = null
                            onSubmit(
                                CaregiverProfile(
                                    userId = currentUid,
                                    fullName = fullName.trim(),
                                    fatherName = fatherName.trim(),
                                    dateOfBirth = dob.trim(),
                                    gender = gender,
                                    mobileNumber = mobile.trim(),
                                    alternateNumber = altMobile.trim(),
                                    email = email.trim(),
                                    address = address.trim(),
                                    city = city.trim().ifBlank { CompanyDefaults.DEFAULT_CITY },
                                    district = district.trim().ifBlank { CompanyDefaults.DEFAULT_DISTRICT },
                                    pinCode = pinCode.trim(),
                                    qualification = qualification,
                                    specialization = specialization,
                                    registrationNumber = regNumber.trim(),
                                    experienceYears = expVal,
                                    languagesKnown = languagesKnown.trim(),
                                    preferredWorkingArea = preferredArea.trim(),
                                    preferredShift = preferredShift,
                                    expectedSalary = expectedSalary.trim(),
                                    availability = availability,
                                    profilePhotoUrl = profilePhotoUrl,
                                    govIdUrl = govIdUrl,
                                    qualificationCertUrl = qualCertUrl,
                                    experienceCertUrl = expCertUrl,
                                    nursingRegCertUrl = nursingRegUrl
                                ),
                                isRejected
                            )
                        }
                    }
                },
                enabled = !busy,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("nurse_submit_button")
            ) {
                if (busy) CircularProgressIndicator(modifier = Modifier.size(20.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                else Text(if (isRejected) "Resubmit for Verification" else s.submit)
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}
