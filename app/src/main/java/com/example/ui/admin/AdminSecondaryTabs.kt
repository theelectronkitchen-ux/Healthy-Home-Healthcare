package com.example.ui.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.AppLanguage
import com.example.core.UpiHelper
import com.example.data.AccountStatus
import com.example.data.CompanySettings
import com.example.data.Conversation
import com.example.data.FamilyMember
import com.example.data.HealthcareService
import com.example.data.PatientProfile
import com.example.data.UserAccount
import com.example.ui.chat.ConversationsListSection
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.LanguageSelectorRow

@Composable
fun AdminMoreTab(
    users: List<UserAccount>,
    patients: List<PatientProfile>,
    familyMembers: List<FamilyMember>,
    services: List<HealthcareService>,
    companySettings: CompanySettings,
    conversations: List<Conversation>,
    currentUid: String,
    language: AppLanguage,
    onLanguageSelected: (AppLanguage) -> Unit,
    onUpdateAccountStatus: (String, AccountStatus) -> Unit,
    onSaveService: (HealthcareService) -> Unit,
    onSeedServices: () -> Unit,
    onSaveCompanySettings: (CompanySettings) -> Unit,
    onOpenConversation: (Conversation) -> Unit,
    onLogout: () -> Unit
) {
    var section by rememberSaveable { mutableStateOf("PATIENTS") }
    var editingService by remember { mutableStateOf<HealthcareService?>(null) }
    var showServiceDialog by remember { mutableStateOf(false) }

    if (showServiceDialog) {
        val svc = editingService
        var name by remember(svc) { mutableStateOf(svc?.name ?: "") }
        var nameHi by remember(svc) { mutableStateOf(svc?.nameHi ?: "") }
        var desc by remember(svc) { mutableStateOf(svc?.description ?: "") }
        var category by remember(svc) { mutableStateOf(svc?.category ?: "Home Care") }
        var priceText by remember(svc) { mutableStateOf(svc?.priceInr?.toInt()?.toString() ?: "1000") }
        var duration by remember(svc) { mutableStateOf(svc?.durationLabel ?: "12 Hours") }
        var available by remember(svc) { mutableStateOf(svc?.available ?: true) }
        var quotation by remember(svc) { mutableStateOf(svc?.quotationRequired ?: false) }

        AlertDialog(
            onDismissRequest = { showServiceDialog = false },
            title = { Text(if (svc == null) "Add Healthcare Service" else "Edit Service") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Service Name (English)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = nameHi, onValueChange = { nameHi = it }, label = { Text("Service Name (Hindi, Optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Category") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = priceText,
                            onValueChange = { priceText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                            label = { Text("Price (INR)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(value = duration, onValueChange = { duration = it }, label = { Text("Duration") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("Available")
                        Switch(checked = available, onCheckedChange = { available = it })
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("Quotation Required")
                        Switch(checked = quotation, onCheckedChange = { quotation = it })
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (name.trim().length >= 2 && desc.trim().length >= 2) {
                        onSaveService(
                            HealthcareService(
                                id = svc?.id ?: "",
                                name = name.trim(),
                                nameHi = nameHi.trim(),
                                description = desc.trim(),
                                descriptionHi = svc?.descriptionHi ?: "",
                                category = category.trim().ifBlank { "Home Care" },
                                priceInr = priceText.toDoubleOrNull() ?: 0.0,
                                quotationRequired = quotation,
                                durationLabel = duration.trim().ifBlank { "12 Hours" },
                                available = available,
                                sortOrder = svc?.sortOrder ?: (services.size + 1)
                            )
                        )
                        showServiceDialog = false
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showServiceDialog = false }) { Text("Cancel") } }
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf("PATIENTS" to "Patients", "SERVICES" to "Services", "CHATS" to "Chats", "SETTINGS" to "Settings").forEach { (key, label) ->
                FilterChip(selected = section == key, onClick = { section = key }, label = { Text(label) })
            }
        }

        when (section) {
            "PATIENTS" -> {
                if (patients.isEmpty()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        EmptyStateCard(title = "No Patients Registered Yet", subtitle = "Registered patient accounts and their family member profiles will appear here.")
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(patients, key = { it.userId }) { patient ->
                            val acct = users.firstOrNull { it.userId == patient.userId }
                            val fams = familyMembers.filter { it.patientId == patient.userId }
                            val isSuspended = acct?.accountStatus == AccountStatus.SUSPENDED.wireValue
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(patient.fullName, style = MaterialTheme.typography.titleMedium)
                                        Text(acct?.accountStatus ?: "ACTIVE", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                    }
                                    Text("${patient.age} yrs • ${patient.gender} • ${patient.mobileNumber}", style = MaterialTheme.typography.bodySmall)
                                    Text("${patient.fullAddress}, ${patient.city}, ${patient.district} - ${patient.pinCode}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text("Emergency: ${patient.emergencyContact}", style = MaterialTheme.typography.bodySmall)
                                    if (fams.isNotEmpty()) {
                                        HorizontalDivider()
                                        Text("Family Members (${fams.size}):", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                                        fams.forEach { fm ->
                                            Text("• ${fm.fullName} (${fm.relation}, ${fm.age} yrs) — ${fm.medicalCondition.ifBlank { "No condition noted" }}", style = MaterialTheme.typography.bodySmall)
                                        }
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            onUpdateAccountStatus(
                                                patient.userId,
                                                if (isSuspended) AccountStatus.ACTIVE else AccountStatus.SUSPENDED
                                            )
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(if (isSuspended) "Reactivate Account" else "Suspend Account")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            "SERVICES" -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = { editingService = null; showServiceDialog = true },
                                modifier = Modifier.weight(1f).testTag("admin_add_service_button")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null)
                                Spacer(Modifier.width(4.dp))
                                Text("Add Service")
                            }
                            OutlinedButton(onClick = onSeedServices, modifier = Modifier.weight(1f)) {
                                Text("Sync 8 Defaults")
                            }
                        }
                    }
                    items(services, key = { it.id }) { svc ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(svc.name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                                    Switch(
                                        checked = svc.available,
                                        onCheckedChange = { onSaveService(svc.copy(available = it)) }
                                    )
                                }
                                Text("${svc.category} • ${svc.durationLabel} • ${UpiHelper.formatInr(svc.priceInr)}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                Text(svc.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                OutlinedButton(onClick = { editingService = svc; showServiceDialog = true }, modifier = Modifier.fillMaxWidth()) {
                                    Text("Edit Name / Price / Details")
                                }
                            }
                        }
                    }
                }
            }

            "CHATS" -> {
                Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                    ConversationsListSection(
                        conversations = conversations,
                        currentUid = currentUid,
                        isAdminView = true,
                        onOpenConversation = onOpenConversation
                    )
                }
            }

            "SETTINGS" -> {
                var companyName by remember(companySettings) { mutableStateOf(companySettings.companyName) }
                var tagline by remember(companySettings) { mutableStateOf(companySettings.tagline) }
                var phone by remember(companySettings) { mutableStateOf(companySettings.contactNumber) }
                var email by remember(companySettings) { mutableStateOf(companySettings.email) }
                var address by remember(companySettings) { mutableStateOf(companySettings.officeAddress) }
                var upiId by remember(companySettings) { mutableStateOf(companySettings.upiId) }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Company & UPI Settings", style = MaterialTheme.typography.titleLarge)
                    OutlinedTextField(value = companyName, onValueChange = { companyName = it }, label = { Text("Company Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = tagline, onValueChange = { tagline = it }, label = { Text("Tagline") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Support Phone") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Support Email") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Office Address") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = upiId, onValueChange = { upiId = it }, label = { Text("Official Company UPI ID") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("admin_upi_input"))

                    Button(
                        onClick = {
                            onSaveCompanySettings(
                                CompanySettings(
                                    companyName = companyName,
                                    tagline = tagline,
                                    contactNumber = phone,
                                    email = email,
                                    officeAddress = address,
                                    upiId = upiId
                                )
                            )
                        },
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("admin_save_settings_button")
                    ) { Text("Save Company Settings") }

                    HorizontalDivider()
                    LanguageSelectorRow(current = language, onSelect = onLanguageSelected)

                    OutlinedButton(onClick = onLogout, modifier = Modifier.fillMaxWidth().testTag("admin_logout_button")) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                        Spacer(Modifier.width(8.dp))
                        Text("Logout", color = MaterialTheme.colorScheme.error)
                    }
                    Spacer(Modifier.height(24.dp))
                }
            }
        }
    }
}
