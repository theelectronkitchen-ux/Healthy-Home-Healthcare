package com.example.ui.patient

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.CompanyDefaults
import com.example.core.LocalAppStrings
import com.example.core.UpiHelper
import com.example.data.Booking
import com.example.data.BookingStatus
import com.example.data.CompanySettings
import com.example.data.FamilyMember
import com.example.data.HealthcareService
import com.example.data.PatientProfile
import com.example.data.PaymentRecord
import com.example.data.PaymentStatus
import com.example.ui.components.BookingStatusBadge
import com.example.ui.components.ConfirmDialog
import com.example.ui.components.DocumentUploadRow
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.PaymentStatusBadge
import com.example.ui.components.SimpleDropdownField

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookServiceScreen(
    patientProfile: PatientProfile?,
    familyMembers: List<FamilyMember>,
    services: List<HealthcareService>,
    preselectedService: HealthcareService?,
    busy: Boolean,
    onBack: () -> Unit,
    onSubmitBooking: (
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
    ) -> Unit
) {
    BackHandler(onBack = onBack)
    val s = LocalAppStrings.current
    val availableServices = remember(services) { services.filter { it.available } }

    var createdBooking by remember { mutableStateOf<Booking?>(null) }

    val selfLabel = "${s.myself} (${patientProfile?.fullName?.ifBlank { "Me" } ?: "Me"})"
    val personOptions = remember(familyMembers, selfLabel) {
        listOf(selfLabel) + familyMembers.map { "${it.fullName} (${it.relation})" }
    }
    var selectedPersonIdx by rememberSaveable { mutableStateOf(0) }
    var selectedServiceId by rememberSaveable {
        mutableStateOf(preselectedService?.id ?: availableServices.firstOrNull()?.id ?: "")
    }
    var medicalCondition by rememberSaveable { mutableStateOf("") }
    var serviceAddress by rememberSaveable {
        mutableStateOf(
            listOfNotNull(
                patientProfile?.fullAddress?.takeIf { it.isNotBlank() },
                patientProfile?.city?.takeIf { it.isNotBlank() },
                patientProfile?.pinCode?.takeIf { it.isNotBlank() }
            ).joinToString(", ")
        )
    }
    var startDate by rememberSaveable { mutableStateOf(UpiHelper.todayIsoDate()) }
    var shift by rememberSaveable { mutableStateOf("12-Hour Day (8 AM - 8 PM)") }
    var duration by rememberSaveable { mutableStateOf("7 Days") }
    var instructions by rememberSaveable { mutableStateOf("") }
    var emergencyContact by rememberSaveable { mutableStateOf(patientProfile?.emergencyContact ?: patientProfile?.mobileNumber ?: "") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val selectedService = availableServices.firstOrNull { it.id == selectedServiceId } ?: availableServices.firstOrNull()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(s.bookService) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        if (createdBooking != null) {
            val bk = createdBooking!!
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(64.dp))
                Text("Booking Submitted!", style = MaterialTheme.typography.headlineSmall)
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Booking ID: ${bk.bookingCode}", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                        Text("Service: ${bk.serviceName}", style = MaterialTheme.typography.bodyMedium)
                        Text("For: ${bk.forPersonName}", style = MaterialTheme.typography.bodyMedium)
                        Text("Start Date: ${bk.preferredStartDate} • ${bk.preferredShift}", style = MaterialTheme.typography.bodySmall)
                        Text("Estimated Amount: ${UpiHelper.formatInr(bk.payableAmountInr)}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        BookingStatusBadge(bk.status)
                        Text(
                            text = "Admin has been notified. Once Admin approves your booking, you can pay via UPI and a verified nurse will be assigned.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Button(onClick = onBack, modifier = Modifier.fillMaxWidth().testTag("booking_done_button")) {
                    Text("View My Bookings")
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (!errorMsg.isNullOrBlank()) {
                    Surface(color = MaterialTheme.colorScheme.errorContainer, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Text(errorMsg!!, color = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.padding(12.dp), style = MaterialTheme.typography.bodySmall)
                    }
                }

                SimpleDropdownField(
                    label = s.selectPerson,
                    selected = personOptions.getOrElse(selectedPersonIdx) { selfLabel },
                    options = personOptions,
                    onSelected = { label ->
                        val idx = personOptions.indexOf(label).coerceAtLeast(0)
                        selectedPersonIdx = idx
                        if (idx > 0) {
                            val member = familyMembers[idx - 1]
                            if (member.medicalCondition.isNotBlank() && medicalCondition.isBlank()) {
                                medicalCondition = member.medicalCondition
                            }
                        }
                    }
                )

                SimpleDropdownField(
                    label = s.selectService,
                    selected = selectedService?.let { "${it.name} (${UpiHelper.formatInr(it.priceInr)})" } ?: "",
                    options = availableServices.map { "${it.name} (${UpiHelper.formatInr(it.priceInr)})" },
                    onSelected = { label ->
                        val match = availableServices.firstOrNull { label.startsWith(it.name) }
                        if (match != null) selectedServiceId = match.id
                    }
                )

                OutlinedTextField(
                    value = medicalCondition,
                    onValueChange = { medicalCondition = it },
                    label = { Text(s.medicalCondition) },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("booking_condition_input")
                )

                OutlinedTextField(
                    value = serviceAddress,
                    onValueChange = { serviceAddress = it },
                    label = { Text(s.fullAddress) },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("booking_address_input")
                )

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = startDate,
                        onValueChange = { startDate = it },
                        label = { Text(s.preferredStartDate) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = duration,
                        onValueChange = { duration = it },
                        label = { Text(s.requiredDuration) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                SimpleDropdownField(
                    label = s.preferredShift,
                    selected = shift,
                    options = listOf(
                        "12-Hour Day (8 AM - 8 PM)",
                        "12-Hour Night (8 PM - 8 AM)",
                        "24-Hour Live-In Care",
                        "Single Visit / Session"
                    ),
                    onSelected = { shift = it }
                )

                OutlinedTextField(
                    value = emergencyContact,
                    onValueChange = { emergencyContact = it },
                    label = { Text(s.emergencyContact) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("booking_emergency_input")
                )

                OutlinedTextField(
                    value = instructions,
                    onValueChange = { instructions = it },
                    label = { Text(s.additionalInstructions) },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(6.dp))
                Button(
                    onClick = {
                        val svc = selectedService
                        when {
                            svc == null -> errorMsg = "Please select a healthcare service."
                            medicalCondition.trim().length < 3 -> errorMsg = "Please describe the patient's medical condition."
                            serviceAddress.trim().length < 5 -> errorMsg = "Please enter the full service address."
                            emergencyContact.trim().length < 5 -> errorMsg = "Please enter an emergency contact."
                            else -> {
                                errorMsg = null
                                val famMember = if (selectedPersonIdx > 0) familyMembers.getOrNull(selectedPersonIdx - 1) else null
                                val forName = famMember?.fullName ?: patientProfile?.fullName?.ifBlank { "Self" } ?: "Self"
                                onSubmitBooking(
                                    famMember?.id ?: "",
                                    forName,
                                    svc,
                                    medicalCondition.trim(),
                                    serviceAddress.trim(),
                                    startDate.trim(),
                                    shift,
                                    duration.trim(),
                                    instructions.trim(),
                                    emergencyContact.trim()
                                ) { createdBooking = it }
                            }
                        }
                    },
                    enabled = !busy,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("submit_booking_button")
                ) {
                    if (busy) CircularProgressIndicator(modifier = Modifier.size(20.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                    else Text(s.submit)
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
fun PatientBookingsTab(
    bookings: List<Booking>,
    onBookNew: () -> Unit,
    onPayBooking: (Booking) -> Unit,
    onChatNurse: (Booking) -> Unit,
    onCancelBooking: (String) -> Unit
) {
    val s = LocalAppStrings.current
    var cancelBookingId by remember { mutableStateOf<String?>(null) }

    if (cancelBookingId != null) {
        ConfirmDialog(
            title = "Cancel Booking?",
            message = "Are you sure you want to cancel this service request?",
            confirmLabel = s.cancel,
            onConfirm = {
                onCancelBooking(cancelBookingId!!)
                cancelBookingId = null
            },
            onDismiss = { cancelBookingId = null }
        )
    }

    if (bookings.isEmpty()) {
        Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
            EmptyStateCard(
                title = "No Bookings Yet",
                subtitle = "Book trusted home nursing, attendant, elderly care, or physiotherapy services in Ranchi.",
                actionLabel = s.bookService,
                onAction = onBookNew
            )
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(bookings, key = { it.id }) { bk ->
            val st = BookingStatus.fromWire(bk.status)
            val paySt = PaymentStatus.fromWire(bk.paymentStatus)
            val canPay = (st == BookingStatus.APPROVED || st == BookingStatus.NURSE_ASSIGNED || st == BookingStatus.IN_PROGRESS) &&
                (paySt == PaymentStatus.UNPAID || paySt == PaymentStatus.REJECTED)
            val canCancel = st == BookingStatus.PENDING_APPROVAL || st == BookingStatus.APPROVED
            val canChatNurse = bk.assignedNurseId.isNotBlank() &&
                (st == BookingStatus.NURSE_ASSIGNED || st == BookingStatus.IN_PROGRESS || st == BookingStatus.COMPLETED)

            Card(
                modifier = Modifier.fillMaxWidth().testTag("patient_booking_card_${bk.id}"),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(bk.bookingCode, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        BookingStatusBadge(bk.status)
                    }
                    Text(bk.serviceName, style = MaterialTheme.typography.titleMedium)
                    Text("Patient: ${bk.forPersonName} • Condition: ${bk.medicalCondition}", style = MaterialTheme.typography.bodySmall)
                    Text("Schedule: ${bk.preferredStartDate} | ${bk.preferredShift} | ${bk.durationLabel}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("Address: ${bk.serviceAddress}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

                    if (bk.assignedNurseName.isNotBlank()) {
                        Surface(color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f), shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "Assigned Nurse: ${bk.assignedNurseName} (${bk.assignedNursePhone})",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    if (bk.adminRemarks.isNotBlank()) {
                        Text("Admin Remarks: ${bk.adminRemarks}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
                    }

                    HorizontalDivider()

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Payable: ${UpiHelper.formatInr(bk.payableAmountInr)}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        PaymentStatusBadge(bk.paymentStatus)
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        if (canPay) {
                            Button(
                                onClick = { onPayBooking(bk) },
                                modifier = Modifier.weight(1f).testTag("pay_upi_booking_${bk.id}")
                            ) {
                                Icon(Icons.Default.AccountBalanceWallet, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (paySt == PaymentStatus.REJECTED) "Resubmit Payment" else s.payViaUpi)
                            }
                        }
                        if (canChatNurse) {
                            OutlinedButton(
                                onClick = { onChatNurse(bk) },
                                modifier = Modifier.weight(1f).testTag("chat_nurse_${bk.id}")
                            ) {
                                Icon(Icons.Default.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Chat Nurse")
                            }
                        }
                        if (canCancel) {
                            TextButton(onClick = { cancelBookingId = bk.id }) {
                                Text(s.cancel, color = MaterialTheme.colorScheme.error)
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
fun UpiPaymentScreen(
    currentUid: String,
    booking: Booking,
    companySettings: CompanySettings,
    existingPayment: PaymentRecord?,
    busy: Boolean,
    onBack: () -> Unit,
    onToast: (String) -> Unit,
    onSubmitProof: (utr: String, paymentDate: String, screenshotUrl: String, existingRejectedId: String?) -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val s = LocalAppStrings.current
    val officialUpi = companySettings.upiId.ifBlank { CompanyDefaults.OFFICIAL_UPI_ID }

    var utr by rememberSaveable { mutableStateOf(if (existingPayment?.status == PaymentStatus.REJECTED.wireValue) "" else existingPayment?.utrNumber.orEmpty()) }
    var paymentDate by rememberSaveable { mutableStateOf(UpiHelper.todayIsoDate()) }
    var screenshotUrl by rememberSaveable { mutableStateOf("") }
    var showNoUpiAppDialog by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    if (showNoUpiAppDialog) {
        AlertDialog(
            onDismissRequest = { showNoUpiAppDialog = false },
            title = { Text(s.manualUpiFallbackTitle) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(s.manualUpiFallbackBody)
                    Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = officialUpi,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    UpiHelper.copyToClipboard(context, "Healthy Home UPI ID", officialUpi)
                    onToast(s.upiCopied)
                    showNoUpiAppDialog = false
                }) {
                    Text(s.copyUpiId)
                }
            },
            dismissButton = {
                TextButton(onClick = { showNoUpiAppDialog = false }) { Text("OK") }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("UPI Payment") },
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
            // Booking & Payable Summary Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Booking ID: ${booking.bookingCode}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        PaymentStatusBadge(booking.paymentStatus)
                    }
                    Text("Service: ${booking.serviceName}", style = MaterialTheme.typography.titleMedium)
                    Text("Customer: ${booking.patientName}", style = MaterialTheme.typography.bodyMedium)
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    Text("Total Payable Amount", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = UpiHelper.formatInr(booking.payableAmountInr),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            if (existingPayment?.status == PaymentStatus.REJECTED.wireValue) {
                Surface(color = MaterialTheme.colorScheme.errorContainer, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Previous Payment Rejected", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onErrorContainer)
                        Text(
                            text = "Reason: ${existingPayment.rejectionReason.ifBlank { "Please verify UTR & screenshot and submit again." }}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
            }

            // Official UPI ID & Launch UPI App Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(s.officialUpiIdLabel, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = officialUpi,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.testTag("official_upi_id_text")
                        )
                        OutlinedButton(
                            onClick = {
                                UpiHelper.copyToClipboard(context, "Healthy Home UPI ID", officialUpi)
                                onToast("Copied: $officialUpi")
                            },
                            modifier = Modifier.testTag("copy_upi_id_button")
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = s.copyUpiId, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(s.copyUpiId)
                        }
                    }

                    Text(
                        text = "Steps: 1) Tap 'Pay via UPI' to open GPay, PhonePe, Paytm, or BHIM. 2) Complete payment to $officialUpi. 3) Return here and submit your 12-digit UTR & payment screenshot.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Button(
                        onClick = {
                            val launched = UpiHelper.launchUpiPayment(
                                context = context,
                                upiId = officialUpi,
                                payeeName = CompanyDefaults.PAYEE_NAME,
                                transactionNote = CompanyDefaults.PAYMENT_NOTE,
                                amountInr = booking.payableAmountInr,
                                transactionRef = booking.bookingCode
                            )
                            if (!launched) {
                                showNoUpiAppDialog = true
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("launch_upi_intent_button")
                    ) {
                        Icon(Icons.Default.AccountBalanceWallet, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(s.payViaUpi)
                    }
                }
            }

            // Security Rule Disclaimer
            Surface(
                color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
                    Icon(Icons.Default.Security, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(20.dp))
                    Text(s.paymentSecurityNotice, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onTertiaryContainer)
                }
            }

            // Payment Proof Submission Form
            if (!errorMsg.isNullOrBlank()) {
                Surface(color = MaterialTheme.colorScheme.errorContainer, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Text(errorMsg!!, color = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.padding(12.dp), style = MaterialTheme.typography.bodySmall)
                }
            }

            Text("Submit Payment Proof", style = MaterialTheme.typography.titleMedium)

            OutlinedTextField(
                value = utr,
                onValueChange = { utr = it.take(64) },
                label = { Text(s.utrLabel) },
                placeholder = { Text("e.g., 432198765432") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("payment_utr_input")
            )

            OutlinedTextField(
                value = paymentDate,
                onValueChange = { paymentDate = it.take(20) },
                label = { Text(s.paymentDateLabel) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("payment_date_input")
            )

            DocumentUploadRow(
                label = s.uploadScreenshot,
                storagePath = "payment_proofs/$currentUid/${booking.id}_${System.currentTimeMillis()}.jpg",
                currentUrl = screenshotUrl,
                onUploaded = { screenshotUrl = it; onToast(s.screenshotSelected) },
                onError = { errorMsg = it },
                testTag = "upload_payment_screenshot_button"
            )

            Button(
                onClick = {
                    when {
                        utr.trim().length < 4 -> errorMsg = "Please enter your UPI Transaction ID / UTR number."
                        paymentDate.trim().length < 4 -> errorMsg = "Please enter the payment date."
                        else -> {
                            errorMsg = null
                            val resubmitId = existingPayment?.takeIf { it.status == PaymentStatus.REJECTED.wireValue }?.id
                            onSubmitProof(utr.trim(), paymentDate.trim(), screenshotUrl, resubmitId)
                        }
                    }
                },
                enabled = !busy,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("submit_payment_proof_button")
            ) {
                if (busy) CircularProgressIndicator(modifier = Modifier.size(20.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                else Text(s.submitPaymentProof)
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FamilyMembersScreen(
    members: List<FamilyMember>,
    busy: Boolean,
    onBack: () -> Unit,
    onSaveMember: (FamilyMember) -> Unit,
    onDeleteMember: (String) -> Unit
) {
    BackHandler(onBack = onBack)
    val s = LocalAppStrings.current
    var showEditor by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<FamilyMember?>(null) }

    if (showEditor) {
        var name by rememberSaveable(editing) { mutableStateOf(editing?.fullName ?: "") }
        var relation by rememberSaveable(editing) { mutableStateOf(editing?.relation ?: "Father") }
        var age by rememberSaveable(editing) { mutableStateOf(editing?.age?.takeIf { it > 0 }?.toString() ?: "") }
        var gender by rememberSaveable(editing) { mutableStateOf(editing?.gender ?: "Male") }
        var condition by rememberSaveable(editing) { mutableStateOf(editing?.medicalCondition ?: "") }
        var notes by rememberSaveable(editing) { mutableStateOf(editing?.notes ?: "") }

        AlertDialog(
            onDismissRequest = { showEditor = false },
            title = { Text(if (editing == null) s.addFamilyMember else "Edit Family Member") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(s.fullName) }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("family_name_input"))
                    OutlinedTextField(value = relation, onValueChange = { relation = it }, label = { Text("Relation (e.g., Mother, Father)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = age,
                            onValueChange = { age = it.filter(Char::isDigit).take(3) },
                            label = { Text(s.age) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        SimpleDropdownField(label = s.gender, selected = gender, options = listOf("Male", "Female", "Other"), onSelected = { gender = it }, modifier = Modifier.weight(1.2f))
                    }
                    OutlinedTextField(value = condition, onValueChange = { condition = it }, label = { Text(s.medicalCondition) }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Additional Notes (Optional)") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (name.trim().isNotEmpty() && relation.trim().isNotEmpty()) {
                            onSaveMember(
                                FamilyMember(
                                    id = editing?.id ?: "",
                                    fullName = name.trim(),
                                    relation = relation.trim(),
                                    age = (age.toIntOrNull() ?: 0).coerceIn(0, 130),
                                    gender = gender,
                                    medicalCondition = condition.trim(),
                                    notes = notes.trim()
                                )
                            )
                            showEditor = false
                        }
                    },
                    enabled = !busy,
                    modifier = Modifier.testTag("save_family_member_button")
                ) { Text(s.save) }
            },
            dismissButton = {
                TextButton(onClick = { showEditor = false }) { Text(s.cancel) }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(s.familyMembers) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { editing = null; showEditor = true },
                modifier = Modifier.testTag("add_family_member_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = s.addFamilyMember)
            }
        }
    ) { padding ->
        if (members.isEmpty()) {
            Column(modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
                EmptyStateCard(
                    title = "No Family Members Added",
                    subtitle = "Save profiles for parents, elders, or children to book home healthcare quickly.",
                    actionLabel = s.addFamilyMember,
                    onAction = { editing = null; showEditor = true }
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(members, key = { it.id }) { member ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("${member.fullName} (${member.relation})", style = MaterialTheme.typography.titleMedium)
                                Text("${member.age} yrs • ${member.gender}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                if (member.medicalCondition.isNotBlank()) {
                                    Text("Medical Condition: ${member.medicalCondition}", style = MaterialTheme.typography.bodySmall)
                                }
                                if (member.notes.isNotBlank()) {
                                    Text("Notes: ${member.notes}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            Row {
                                TextButton(onClick = { editing = member; showEditor = true }) { Text(s.edit) }
                                IconButton(onClick = { onDeleteMember(member.id) }) {
                                    Icon(Icons.Default.Delete, contentDescription = s.delete, tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
