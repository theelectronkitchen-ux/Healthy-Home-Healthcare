package com.example.ui.patient

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.AppLanguage
import com.example.core.CompanyDefaults
import com.example.core.LocalAppStrings
import com.example.core.UpiHelper
import com.example.data.AppNotification
import com.example.data.CompanySettings
import com.example.data.PatientProfile
import com.example.data.PaymentRecord
import com.example.data.PaymentStatus
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.LanguageSelectorRow
import com.example.ui.components.PaymentStatusBadge
import com.example.ui.components.RemoteOrInlineImage

@Composable
fun PaymentHistoryTab(
    payments: List<PaymentRecord>,
    onResubmitPayment: (PaymentRecord) -> Unit
) {
    if (payments.isEmpty()) {
        Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
            EmptyStateCard(
                title = "No Payment Records",
                subtitle = "Once Admin approves a booking, pay via UPI (${CompanyDefaults.OFFICIAL_UPI_ID}) and submit your UTR & screenshot."
            )
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(payments, key = { it.id }) { pay ->
            Card(
                modifier = Modifier.fillMaxWidth().testTag("payment_history_card_${pay.id}"),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(pay.bookingCode, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        PaymentStatusBadge(pay.status)
                    }
                    Text("${pay.serviceName} • ${UpiHelper.formatInr(pay.amountInr)}", style = MaterialTheme.typography.titleMedium)
                    Text("UTR: ${pay.utrNumber} • Date: ${pay.paymentDate}", style = MaterialTheme.typography.bodySmall)
                    Text("UPI ID: ${pay.companyUpiId}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (pay.screenshotUrl.isNotBlank()) {
                        RemoteOrInlineImage(
                            url = pay.screenshotUrl,
                            contentDescription = "Payment screenshot",
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(130.dp)
                                .clip(RoundedCornerShape(10.dp))
                        )
                    }
                    if (pay.rejectionReason.isNotBlank()) {
                        Surface(color = MaterialTheme.colorScheme.errorContainer, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                            Text("Rejection Reason: ${pay.rejectionReason}", color = MaterialTheme.colorScheme.onErrorContainer, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(10.dp))
                        }
                    }
                    if (pay.status == PaymentStatus.REJECTED.wireValue) {
                        Button(onClick = { onResubmitPayment(pay) }, modifier = Modifier.fillMaxWidth()) {
                            Text("Submit Payment Proof Again")
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsScreen(
    notifications: List<AppNotification>,
    onBack: () -> Unit,
    onMarkRead: (String) -> Unit
) {
    BackHandler(onBack = onBack)
    val s = LocalAppStrings.current
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(s.notifications) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        if (notifications.isEmpty()) {
            Column(modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
                EmptyStateCard(title = "All Caught Up", subtitle = "Booking approvals, nurse assignments, and payment verification alerts appear here.")
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(notifications, key = { it.id }) { notif ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { if (!notif.read) onMarkRead(notif.id) },
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (notif.read) MaterialTheme.colorScheme.surface
                            else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(modifier = Modifier.padding(14.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Icon(Icons.Default.Notifications, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(notif.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                Text(notif.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContactSupportAndAboutScreen(
    settings: CompanySettings,
    showAboutFocus: Boolean,
    onBack: () -> Unit,
    onStartAdminChat: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val s = LocalAppStrings.current
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (showAboutFocus) s.aboutUs else s.contactSupport) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f))
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(settings.companyName, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
                    Text(settings.tagline, style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = "Providing compassionate, verified home nursing, patient attendant, elderly, maternity, post-hospitalization, and rehabilitation care across Ranchi, Jharkhand.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Default.Call, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(settings.contactNumber, style = MaterialTheme.typography.titleSmall)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Default.Email, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(settings.email, style = MaterialTheme.typography.bodyMedium)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Default.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(settings.officeAddress, style = MaterialTheme.typography.bodyMedium)
                    }
                    HorizontalDivider()
                    Text("Official UPI ID: ${settings.upiId}", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                }
            }

            Button(
                onClick = { UpiHelper.dialPhone(context, settings.contactNumber) },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("call_support_button")
            ) {
                Icon(Icons.Default.Call, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(s.callSupport)
            }

            OutlinedButton(
                onClick = { UpiHelper.sendEmail(context, settings.email, "Support Inquiry - Healthy Home Healthcare") },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Icon(Icons.Default.Email, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(s.emailSupport)
            }

            OutlinedButton(
                onClick = onStartAdminChat,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("support_chat_admin_button")
            ) {
                Icon(Icons.Default.SupportAgent, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(s.chatWithAdmin)
            }
        }
    }
}

@Composable
fun PatientProfileTab(
    profile: PatientProfile?,
    language: AppLanguage,
    onLanguageSelected: (AppLanguage) -> Unit,
    onEditProfile: () -> Unit,
    onOpenFamily: () -> Unit,
    onOpenSupport: () -> Unit,
    onOpenAbout: () -> Unit,
    onLogout: () -> Unit
) {
    val s = LocalAppStrings.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(profile?.fullName?.ifBlank { "Patient Profile" } ?: "Complete Profile", style = MaterialTheme.typography.titleLarge)
                if (profile != null) {
                    Text("${profile.age} yrs • ${profile.gender}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("Mobile: ${profile.mobileNumber}", style = MaterialTheme.typography.bodyMedium)
                    Text("Email: ${profile.email}", style = MaterialTheme.typography.bodySmall)
                    Text("Address: ${profile.fullAddress}, ${profile.city}, ${profile.district}, ${profile.state} - ${profile.pinCode}", style = MaterialTheme.typography.bodySmall)
                    Text("Emergency Contact: ${profile.emergencyContact}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                }
                Spacer(Modifier.height(6.dp))
                Button(onClick = onEditProfile, modifier = Modifier.fillMaxWidth().testTag("edit_patient_profile_button")) {
                    Text(if (profile == null) "Complete Registration" else "${s.edit} ${s.profile}")
                }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(s.settings, style = MaterialTheme.typography.titleMedium)
                LanguageSelectorRow(current = language, onSelect = onLanguageSelected)
            }
        }

        OutlinedButton(onClick = onOpenFamily, modifier = Modifier.fillMaxWidth()) { Text(s.familyMembers) }
        OutlinedButton(onClick = onOpenSupport, modifier = Modifier.fillMaxWidth()) { Text(s.contactSupport) }
        OutlinedButton(onClick = onOpenAbout, modifier = Modifier.fillMaxWidth()) { Text(s.aboutUs) }

        OutlinedButton(
            onClick = onLogout,
            modifier = Modifier.fillMaxWidth().testTag("patient_logout_button")
        ) {
            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = MaterialTheme.colorScheme.error)
            Spacer(Modifier.width(8.dp))
            Text(s.logout, color = MaterialTheme.colorScheme.error)
        }
    }
}
