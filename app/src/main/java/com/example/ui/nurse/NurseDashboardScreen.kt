package com.example.ui.nurse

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.AppLanguage
import com.example.core.LocalAppStrings
import com.example.core.UpiHelper
import com.example.data.Booking
import com.example.data.BookingStatus
import com.example.data.CaregiverProfile
import com.example.data.CompanySettings
import com.example.data.VerificationStatus
import com.example.ui.components.BookingStatusBadge
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.LanguageSelectorRow
import com.example.ui.components.RemoteOrInlineImage
import com.example.ui.components.SectionHeader
import com.example.ui.components.VerificationStatusBadge
import com.example.ui.theme.StatusAmberBg
import com.example.ui.theme.StatusAmberFg
import com.example.ui.theme.StatusGreenBg
import com.example.ui.theme.StatusGreenFg
import com.example.ui.theme.StatusRedBg
import com.example.ui.theme.StatusRedFg

@Composable
fun NurseHomeTab(
    profile: CaregiverProfile?,
    assignedBookings: List<Booking>,
    onEditProfile: () -> Unit,
    onChatPatient: (Booking) -> Unit,
    onContactAdmin: () -> Unit
) {
    val s = LocalAppStrings.current
    val context = LocalContext.current
    val activeAssigned = assignedBookings.filter {
        it.status == BookingStatus.NURSE_ASSIGNED.wireValue || it.status == BookingStatus.IN_PROGRESS.wireValue
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Verification Status Card
        item {
            val status = VerificationStatus.fromWire(profile?.verificationStatus)
            val (bg, fg, icon, message) = when (status) {
                VerificationStatus.VERIFIED -> Quad(StatusGreenBg, StatusGreenFg, Icons.Default.CheckCircle, s.nurseVerifiedBanner)
                VerificationStatus.REJECTED -> Quad(StatusRedBg, StatusRedFg, Icons.Default.ErrorOutline, s.nurseRejectedBanner)
                VerificationStatus.PENDING_VERIFICATION -> Quad(StatusAmberBg, StatusAmberFg, Icons.Default.HourglassTop, s.nursePendingBanner)
            }
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = bg)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(icon, contentDescription = null, tint = fg)
                        Text(
                            text = profile?.fullName?.ifBlank { "Caregiver" } ?: "Caregiver",
                            style = MaterialTheme.typography.titleMedium,
                            color = fg,
                            modifier = Modifier.weight(1f)
                        )
                        VerificationStatusBadge(profile?.verificationStatus ?: VerificationStatus.PENDING_VERIFICATION.wireValue)
                    }
                    Text(message, style = MaterialTheme.typography.bodySmall, color = fg)
                    if (!profile?.rejectionRemarks.isNullOrBlank()) {
                        Text("Admin Remarks: ${profile?.rejectionRemarks}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = fg)
                    }
                    if (status == VerificationStatus.REJECTED || profile == null) {
                        Button(onClick = onEditProfile) {
                            Text(if (profile == null) "Complete Registration" else "Update & Resubmit")
                        }
                    }
                }
            }
        }

        // Quick Admin Contact Row
        item {
            OutlinedButton(
                onClick = onContactAdmin,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("nurse_contact_admin_button")
            ) {
                Icon(Icons.Default.SupportAgent, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Contact Admin Support")
            }
        }

        item {
            SectionHeader(
                title = s.assignedBookingsTitle,
                subtitle = "Only Admin-assigned bookings appear here"
            )
        }

        if (activeAssigned.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "No Active Assigned Bookings",
                    subtitle = s.noAssignedBookings
                )
            }
        } else {
            items(activeAssigned, key = { it.id }) { bk ->
                NurseBookingCard(
                    booking = bk,
                    onCallPatient = { UpiHelper.dialPhone(context, bk.patientPhone) },
                    onChatPatient = { onChatPatient(bk) }
                )
            }
        }
    }
}

@Composable
fun NurseHistoryTab(
    assignedBookings: List<Booking>,
    onChatPatient: (Booking) -> Unit
) {
    val context = LocalContext.current
    val history = assignedBookings.filter { it.status == BookingStatus.COMPLETED.wireValue }
    if (history.isEmpty()) {
        Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
            EmptyStateCard(
                title = "No Completed Bookings Yet",
                subtitle = "Completed patient care assignments will appear in your history."
            )
        }
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(history, key = { it.id }) { bk ->
            NurseBookingCard(
                booking = bk,
                onCallPatient = { UpiHelper.dialPhone(context, bk.patientPhone) },
                onChatPatient = { onChatPatient(bk) }
            )
        }
    }
}

@Composable
private fun NurseBookingCard(
    booking: Booking,
    onCallPatient: () -> Unit,
    onChatPatient: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth().testTag("nurse_booking_card_${booking.id}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(booking.bookingCode, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                BookingStatusBadge(booking.status)
            }
            Text(booking.serviceName, style = MaterialTheme.typography.titleMedium)
            Text("Patient: ${booking.forPersonName} (Booked by ${booking.patientName})", style = MaterialTheme.typography.bodyMedium)
            Text("Medical Condition: ${booking.medicalCondition}", style = MaterialTheme.typography.bodySmall)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Default.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                Text(booking.serviceAddress, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text("Shift: ${booking.preferredStartDate} • ${booking.preferredShift} • ${booking.durationLabel}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
            if (booking.additionalInstructions.isNotBlank()) {
                Text("Instructions: ${booking.additionalInstructions}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            HorizontalDivider()
            Text("Patient Contact: ${booking.patientPhone} • Emergency: ${booking.emergencyContact}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Button(onClick = onCallPatient, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Call Patient")
                }
                OutlinedButton(onClick = onChatPatient, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Chat")
                }
            }
        }
    }
}

@Composable
fun NurseProfileTab(
    profile: CaregiverProfile?,
    companySettings: CompanySettings,
    language: AppLanguage,
    onLanguageSelected: (AppLanguage) -> Unit,
    onEditProfile: () -> Unit,
    onLogout: () -> Unit
) {
    val s = LocalAppStrings.current
    val context = LocalContext.current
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
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(profile?.fullName?.ifBlank { "Caregiver Profile" } ?: "Caregiver Profile", style = MaterialTheme.typography.titleLarge)
                    VerificationStatusBadge(profile?.verificationStatus ?: VerificationStatus.PENDING_VERIFICATION.wireValue)
                }
                if (profile != null) {
                    if (profile.profilePhotoUrl.isNotBlank()) {
                        RemoteOrInlineImage(
                            url = profile.profilePhotoUrl,
                            contentDescription = "Profile photograph",
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(140.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                    }
                    Text("${profile.qualification} • ${profile.experienceYears} yrs experience", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                    Text("Mobile: ${profile.mobileNumber} • DOB: ${profile.dateOfBirth}", style = MaterialTheme.typography.bodySmall)
                    Text("Address: ${profile.address}, ${profile.city}, ${profile.district} - ${profile.pinCode}", style = MaterialTheme.typography.bodySmall)
                    Text("Shift: ${profile.preferredShift} • Area: ${profile.preferredWorkingArea}", style = MaterialTheme.typography.bodySmall)
                    Text("Languages: ${profile.languagesKnown} • Availability: ${profile.availability}", style = MaterialTheme.typography.bodySmall)
                    if (profile.registrationNumber.isNotBlank()) {
                        Text("Council Reg No: ${profile.registrationNumber}", style = MaterialTheme.typography.bodySmall)
                    }
                    val docsUploaded = listOf(
                        profile.profilePhotoUrl,
                        profile.govIdUrl,
                        profile.qualificationCertUrl,
                        profile.experienceCertUrl,
                        profile.nursingRegCertUrl
                    ).count { it.isNotBlank() }
                    Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(8.dp)) {
                        Text("$docsUploaded / 5 documents uploaded", style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                    }
                }
                Spacer(Modifier.height(6.dp))
                Button(onClick = onEditProfile, modifier = Modifier.fillMaxWidth().testTag("edit_nurse_profile_button")) {
                    Text(if (profile == null) "Register Caregiver Profile" else "Edit Profile & Documents")
                }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(s.settings, style = MaterialTheme.typography.titleMedium)
                LanguageSelectorRow(current = language, onSelect = onLanguageSelected)
            }
        }

        OutlinedButton(
            onClick = { UpiHelper.dialPhone(context, companySettings.contactNumber) },
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Default.Call, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Call Office: ${companySettings.contactNumber}")
        }

        OutlinedButton(
            onClick = onLogout,
            modifier = Modifier.fillMaxWidth().testTag("nurse_logout_button")
        ) {
            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = MaterialTheme.colorScheme.error)
            Spacer(Modifier.width(8.dp))
            Text(s.logout, color = MaterialTheme.colorScheme.error)
        }
    }
}

private data class Quad<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)
