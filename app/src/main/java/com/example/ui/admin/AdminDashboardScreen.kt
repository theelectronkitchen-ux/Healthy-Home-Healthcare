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
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.UpiHelper
import com.example.data.Booking
import com.example.data.BookingStatus
import com.example.data.CaregiverProfile
import com.example.data.PaymentRecord
import com.example.data.PaymentStatus
import com.example.data.VerificationStatus
import com.example.ui.components.BookingStatusBadge
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.MetricCard
import com.example.ui.components.PaymentStatusBadge
import com.example.ui.components.RemoteOrInlineImage
import com.example.ui.components.SectionHeader
import com.example.ui.components.VerificationStatusBadge
import com.example.ui.theme.StatusAmberFg
import com.example.ui.theme.StatusBlueFg
import com.example.ui.theme.StatusGreenFg
import com.example.ui.viewmodel.AdminDashboardSummary

@Composable
fun AdminOverviewTab(
    summary: AdminDashboardSummary,
    onJumpToBookings: () -> Unit,
    onJumpToPayments: () -> Unit,
    onJumpToNurses: () -> Unit,
    onJumpToMore: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Total Verified Collections",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primaryContainer
                    )
                    Text(
                        text = UpiHelper.formatInr(summary.totalVerifiedCollectionsInr),
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.onPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${summary.verifiedPayments} Verified Payments • ${summary.pendingPayments} Pending Verification",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primaryContainer
                    )
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                MetricCard("Total Patients", summary.totalPatients.toString(), Icons.Default.Group, StatusBlueFg, Modifier.weight(1f))
                MetricCard("Total Nurses", summary.totalNurses.toString(), Icons.Default.MedicalServices, StatusGreenFg, Modifier.weight(1f))
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                MetricCard("Pending Nurse Checks", summary.pendingNurseVerifications.toString(), Icons.Default.HourglassTop, StatusAmberFg, Modifier.weight(1f))
                MetricCard("Pending Bookings", summary.pendingBookings.toString(), Icons.Default.CalendarMonth, StatusAmberFg, Modifier.weight(1f))
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                MetricCard("Active / Approved", summary.approvedBookings.toString(), Icons.Default.Verified, StatusBlueFg, Modifier.weight(1f))
                MetricCard("Completed Bookings", summary.completedBookings.toString(), Icons.Default.CheckCircle, StatusGreenFg, Modifier.weight(1f))
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                MetricCard("Total Bookings", summary.totalBookings.toString(), Icons.Default.CalendarMonth, MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                MetricCard("Pending Payments", summary.pendingPayments.toString(), Icons.Default.AccountBalanceWallet, StatusAmberFg, Modifier.weight(1f))
            }
        }

        item {
            SectionHeader(title = "Quick Admin Actions")
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(onClick = onJumpToBookings, modifier = Modifier.weight(1f).testTag("admin_quick_bookings")) { Text("Bookings (${summary.pendingBookings})") }
                    Button(onClick = onJumpToPayments, modifier = Modifier.weight(1f).testTag("admin_quick_payments")) { Text("Payments (${summary.pendingPayments})") }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onJumpToNurses, modifier = Modifier.weight(1f).testTag("admin_quick_nurses")) { Text("Verify Nurses (${summary.pendingNurseVerifications})") }
                    OutlinedButton(onClick = onJumpToMore, modifier = Modifier.weight(1f).testTag("admin_quick_more")) { Text("Patients & Services") }
                }
            }
        }
    }
}

@Composable
fun AdminBookingsTab(
    bookings: List<Booking>,
    verifiedNurses: List<CaregiverProfile>,
    onApproveOrReject: (Booking, Boolean, Double, String) -> Unit,
    onAssignNurse: (Booking, CaregiverProfile) -> Unit,
    onUpdateStatus: (Booking, BookingStatus) -> Unit
) {
    var filter by remember { mutableStateOf("ALL") }
    var reviewingBooking by remember { mutableStateOf<Booking?>(null) }
    var assigningBooking by remember { mutableStateOf<Booking?>(null) }

    if (reviewingBooking != null) {
        val bk = reviewingBooking!!
        var amountText by remember(bk.id) { mutableStateOf(bk.payableAmountInr.toInt().toString()) }
        var remarks by remember(bk.id) { mutableStateOf(bk.adminRemarks) }
        AlertDialog(
            onDismissRequest = { reviewingBooking = null },
            title = { Text("Review Booking ${bk.bookingCode}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("${bk.serviceName} for ${bk.forPersonName}")
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("Final Payable Amount (INR)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("admin_booking_amount_input")
                    )
                    OutlinedTextField(
                        value = remarks,
                        onValueChange = { remarks = it },
                        label = { Text("Admin Remarks / Rejection Reason") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val amt = amountText.toDoubleOrNull() ?: bk.payableAmountInr
                        onApproveOrReject(bk, true, amt, remarks)
                        reviewingBooking = null
                    },
                    modifier = Modifier.testTag("admin_confirm_approve_booking")
                ) { Text("Approve") }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = {
                        onApproveOrReject(bk, false, bk.payableAmountInr, remarks.ifBlank { "Unable to fulfill at requested time." })
                        reviewingBooking = null
                    }) { Text("Reject", color = MaterialTheme.colorScheme.error) }
                    TextButton(onClick = { reviewingBooking = null }) { Text("Close") }
                }
            }
        )
    }

    if (assigningBooking != null) {
        val bk = assigningBooking!!
        AlertDialog(
            onDismissRequest = { assigningBooking = null },
            title = { Text("Assign Verified Nurse") },
            text = {
                if (verifiedNurses.isEmpty()) {
                    Text("No verified & active nurses available yet. Please verify a nurse in the Nurses tab first.")
                } else {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.verticalScroll(rememberScrollState())
                    ) {
                        verifiedNurses.forEach { nurse ->
                            Card(
                                onClick = {
                                    onAssignNurse(bk, nurse)
                                    assigningBooking = null
                                },
                                modifier = Modifier.fillMaxWidth().testTag("assign_nurse_option_${nurse.userId}"),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(nurse.fullName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                    Text("${nurse.qualification} • ${nurse.experienceYears} yrs • ${nurse.preferredShift}", style = MaterialTheme.typography.bodySmall)
                                    Text("Area: ${nurse.preferredWorkingArea} • ${nurse.mobileNumber}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { assigningBooking = null }) { Text("Close") } }
        )
    }

    val filtered = remember(bookings, filter) {
        when (filter) {
            "PENDING" -> bookings.filter { it.status == BookingStatus.PENDING_APPROVAL.wireValue }
            "APPROVED" -> bookings.filter { it.status in listOf("APPROVED", "NURSE_ASSIGNED", "IN_PROGRESS") }
            "COMPLETED" -> bookings.filter { it.status == BookingStatus.COMPLETED.wireValue }
            else -> bookings
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("ALL" to "All", "PENDING" to "Pending", "APPROVED" to "Active", "COMPLETED" to "Done").forEach { (key, label) ->
                FilterChip(selected = filter == key, onClick = { filter = key }, label = { Text(label) })
            }
        }
        if (filtered.isEmpty()) {
            Column(modifier = Modifier.padding(16.dp)) {
                EmptyStateCard(title = "No Bookings Found", subtitle = "Customer service bookings will appear here for Admin approval and nurse assignment.")
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(filtered, key = { it.id }) { bk ->
                    val status = BookingStatus.fromWire(bk.status)
                    Card(
                        modifier = Modifier.fillMaxWidth().testTag("admin_booking_card_${bk.id}"),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(bk.bookingCode, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                BookingStatusBadge(bk.status)
                            }
                            Text(bk.serviceName, style = MaterialTheme.typography.titleMedium)
                            Text("Customer: ${bk.patientName} (${bk.patientPhone})", style = MaterialTheme.typography.bodySmall)
                            Text("Patient: ${bk.forPersonName} • Condition: ${bk.medicalCondition}", style = MaterialTheme.typography.bodySmall)
                            Text("Address: ${bk.serviceAddress}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("Start: ${bk.preferredStartDate} • ${bk.preferredShift} • ${bk.durationLabel}", style = MaterialTheme.typography.bodySmall)
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("Amount: ${UpiHelper.formatInr(bk.payableAmountInr)}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                PaymentStatusBadge(bk.paymentStatus)
                            }
                            if (bk.assignedNurseName.isNotBlank()) {
                                Text("Assigned Nurse: ${bk.assignedNurseName} (${bk.assignedNursePhone})", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                            }
                            HorizontalDivider()
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                if (status == BookingStatus.PENDING_APPROVAL) {
                                    Button(onClick = { reviewingBooking = bk }, modifier = Modifier.weight(1f).testTag("admin_review_booking_${bk.id}")) {
                                        Text("Approve / Reject")
                                    }
                                }
                                if (status == BookingStatus.APPROVED || status == BookingStatus.NURSE_ASSIGNED) {
                                    Button(onClick = { assigningBooking = bk }, modifier = Modifier.weight(1f).testTag("admin_assign_nurse_${bk.id}")) {
                                        Text(if (bk.assignedNurseId.isBlank()) "Assign Nurse" else "Reassign")
                                    }
                                }
                                if (status == BookingStatus.NURSE_ASSIGNED) {
                                    OutlinedButton(onClick = { onUpdateStatus(bk, BookingStatus.IN_PROGRESS) }, modifier = Modifier.weight(1f)) {
                                        Text("Start Care")
                                    }
                                }
                                if (status == BookingStatus.IN_PROGRESS) {
                                    Button(onClick = { onUpdateStatus(bk, BookingStatus.COMPLETED) }, modifier = Modifier.weight(1f)) {
                                        Text("Complete")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AdminPaymentsTab(
    payments: List<PaymentRecord>,
    totalVerifiedCollectionsInr: Double,
    onVerifyOrReject: (PaymentRecord, Boolean, String) -> Unit
) {
    var filter by remember { mutableStateOf("ALL") }
    var rejectingPayment by remember { mutableStateOf<PaymentRecord?>(null) }
    var previewScreenshotUrl by remember { mutableStateOf<String?>(null) }

    if (rejectingPayment != null) {
        val pay = rejectingPayment!!
        var reason by remember(pay.id) { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { rejectingPayment = null },
            title = { Text("Reject Payment ${pay.bookingCode}") },
            text = {
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("Rejection Reason (Required)") },
                    placeholder = { Text("e.g., UTR not matched in bank statement") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("admin_reject_payment_reason_input")
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onVerifyOrReject(pay, false, reason.ifBlank { "UTR could not be verified. Please resubmit." })
                        rejectingPayment = null
                    },
                    modifier = Modifier.testTag("admin_confirm_reject_payment")
                ) { Text("Reject Payment") }
            },
            dismissButton = { TextButton(onClick = { rejectingPayment = null }) { Text("Cancel") } }
        )
    }

    if (previewScreenshotUrl != null) {
        AlertDialog(
            onDismissRequest = { previewScreenshotUrl = null },
            title = { Text("Payment Screenshot") },
            text = {
                RemoteOrInlineImage(
                    url = previewScreenshotUrl!!,
                    contentDescription = "Full payment screenshot",
                    modifier = Modifier.fillMaxWidth().height(340.dp).clip(RoundedCornerShape(12.dp))
                )
            },
            confirmButton = { TextButton(onClick = { previewScreenshotUrl = null }) { Text("Close") } }
        )
    }

    val filtered = remember(payments, filter) {
        when (filter) {
            "PENDING" -> payments.filter { it.status == PaymentStatus.PENDING_VERIFICATION.wireValue }
            "PAID" -> payments.filter { it.status == PaymentStatus.PAID.wireValue }
            "REJECTED" -> payments.filter { it.status == PaymentStatus.REJECTED.wireValue }
            else -> payments
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Surface(color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f), modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Verified Collections", style = MaterialTheme.typography.titleSmall)
                Text(UpiHelper.formatInr(totalVerifiedCollectionsInr), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("ALL" to "All", "PENDING" to "Pending", "PAID" to "Paid", "REJECTED" to "Rejected").forEach { (k, lbl) ->
                FilterChip(selected = filter == k, onClick = { filter = k }, label = { Text(lbl) })
            }
        }

        if (filtered.isEmpty()) {
            Column(modifier = Modifier.padding(16.dp)) {
                EmptyStateCard(title = "No Payment Submissions", subtitle = "Customer UPI payment proofs (UTR & screenshots) will appear here for manual verification.")
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(filtered, key = { it.id }) { pay ->
                    Card(
                        modifier = Modifier.fillMaxWidth().testTag("admin_payment_card_${pay.id}"),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("${pay.bookingCode} • ${UpiHelper.formatInr(pay.amountInr)}", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                                PaymentStatusBadge(pay.status)
                            }
                            Text("Patient: ${pay.patientName} • ${pay.serviceName}", style = MaterialTheme.typography.bodySmall)
                            Text("UTR / Txn ID: ${pay.utrNumber}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text("UPI ID: ${pay.companyUpiId} • Date: ${pay.paymentDate}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

                            if (pay.screenshotUrl.isNotBlank()) {
                                RemoteOrInlineImage(
                                    url = pay.screenshotUrl,
                                    contentDescription = "Payment screenshot",
                                    modifier = Modifier.fillMaxWidth().height(140.dp).clip(RoundedCornerShape(10.dp))
                                )
                                TextButton(onClick = { previewScreenshotUrl = pay.screenshotUrl }) {
                                    Text("View Full Screenshot")
                                }
                            } else {
                                Text("No screenshot attached (UTR only)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }

                            if (pay.rejectionReason.isNotBlank()) {
                                Text("Rejection Reason: ${pay.rejectionReason}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                            }

                            if (pay.status == PaymentStatus.PENDING_VERIFICATION.wireValue) {
                                HorizontalDivider()
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    Button(
                                        onClick = { onVerifyOrReject(pay, true, "Manually verified by Admin") },
                                        modifier = Modifier.weight(1f).testTag("admin_verify_paid_${pay.id}")
                                    ) { Text("Verify PAID") }
                                    OutlinedButton(
                                        onClick = { rejectingPayment = pay },
                                        modifier = Modifier.weight(1f).testTag("admin_reject_pay_${pay.id}")
                                    ) { Text("Reject", color = MaterialTheme.colorScheme.error) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AdminNursesTab(
    caregivers: List<CaregiverProfile>,
    onReviewCaregiver: (uid: String, status: VerificationStatus, active: Boolean, remarks: String) -> Unit
) {
    var rejectingNurse by remember { mutableStateOf<CaregiverProfile?>(null) }
    var docsNurse by remember { mutableStateOf<CaregiverProfile?>(null) }

    if (rejectingNurse != null) {
        val nurse = rejectingNurse!!
        var remarks by remember(nurse.userId) { mutableStateOf(nurse.rejectionRemarks) }
        AlertDialog(
            onDismissRequest = { rejectingNurse = null },
            title = { Text("Reject ${nurse.fullName}") },
            text = {
                OutlinedTextField(
                    value = remarks,
                    onValueChange = { remarks = it },
                    label = { Text("Rejection Remarks") },
                    placeholder = { Text("e.g., Please upload clear qualification certificate") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    onReviewCaregiver(nurse.userId, VerificationStatus.REJECTED, false, remarks.ifBlank { "Documents incomplete." })
                    rejectingNurse = null
                }) { Text("Confirm Reject") }
            },
            dismissButton = { TextButton(onClick = { rejectingNurse = null }) { Text("Cancel") } }
        )
    }

    if (docsNurse != null) {
        val nurse = docsNurse!!
        val docList = listOf(
            "Profile Photograph" to nurse.profilePhotoUrl,
            "Government ID Proof" to nurse.govIdUrl,
            "Qualification Certificate" to nurse.qualificationCertUrl,
            "Experience Certificate" to nurse.experienceCertUrl,
            "Nursing Registration Certificate" to nurse.nursingRegCertUrl
        )
        AlertDialog(
            onDismissRequest = { docsNurse = null },
            title = { Text("${nurse.fullName} — Documents") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                    docList.forEach { (title, url) ->
                        Text(title, style = MaterialTheme.typography.labelLarge)
                        if (url.isNotBlank()) {
                            RemoteOrInlineImage(
                                url = url,
                                contentDescription = title,
                                modifier = Modifier.fillMaxWidth().height(150.dp).clip(RoundedCornerShape(10.dp))
                            )
                        } else {
                            Text("Not uploaded", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { docsNurse = null }) { Text("Close") } }
        )
    }

    if (caregivers.isEmpty()) {
        Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
            EmptyStateCard(title = "No Nurses Registered Yet", subtitle = "Registered nurses and caregivers will appear here for document verification.")
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(caregivers, key = { it.userId }) { nurse ->
            val st = VerificationStatus.fromWire(nurse.verificationStatus)
            Card(
                modifier = Modifier.fillMaxWidth().testTag("admin_nurse_card_${nurse.userId}"),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(nurse.fullName, style = MaterialTheme.typography.titleMedium)
                        VerificationStatusBadge(nurse.verificationStatus)
                    }
                    Text("${nurse.qualification} • ${nurse.experienceYears} yrs • ${nurse.preferredShift}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                    Text("Mobile: ${nurse.mobileNumber} • Area: ${nurse.preferredWorkingArea}", style = MaterialTheme.typography.bodySmall)
                    Text("Address: ${nurse.address}, ${nurse.city} - ${nurse.pinCode}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (nurse.registrationNumber.isNotBlank()) {
                        Text("Council Reg: ${nurse.registrationNumber}", style = MaterialTheme.typography.bodySmall)
                    }
                    Text("Status: ${if (nurse.active) "Active for Assignment" else "Inactive"}", style = MaterialTheme.typography.labelMedium)

                    TextButton(onClick = { docsNurse = nurse }) {
                        Text("View Uploaded Documents")
                    }

                    HorizontalDivider()
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        if (st != VerificationStatus.VERIFIED) {
                            Button(
                                onClick = { onReviewCaregiver(nurse.userId, VerificationStatus.VERIFIED, true, "") },
                                modifier = Modifier.weight(1f).testTag("admin_approve_nurse_${nurse.userId}")
                            ) { Text("Verify & Activate") }
                            OutlinedButton(
                                onClick = { rejectingNurse = nurse },
                                modifier = Modifier.weight(1f)
                            ) { Text("Reject", color = MaterialTheme.colorScheme.error) }
                        } else {
                            OutlinedButton(
                                onClick = { onReviewCaregiver(nurse.userId, VerificationStatus.VERIFIED, !nurse.active, "") },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text(if (nurse.active) "Deactivate Nurse" else "Activate Nurse") }
                        }
                    }
                }
            }
        }
    }
}
