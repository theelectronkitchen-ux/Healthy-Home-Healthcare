package com.example.ui.patient

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.FamilyRestroom
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.AppLanguage
import com.example.core.CompanyDefaults
import com.example.core.LocalAppStrings
import com.example.core.UpiHelper
import com.example.data.Booking
import com.example.data.HealthcareService
import com.example.data.PatientProfile
import com.example.ui.components.BookingStatusBadge
import com.example.ui.components.PaymentStatusBadge
import com.example.ui.components.SectionHeader

@Composable
fun PatientHomeTab(
    profile: PatientProfile?,
    services: List<HealthcareService>,
    bookings: List<Booking>,
    unreadNotifications: Int,
    onBookService: (HealthcareService?) -> Unit,
    onOpenBookings: () -> Unit,
    onOpenFamily: () -> Unit,
    onOpenPayments: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenSupport: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenProfile: () -> Unit
) {
    val s = LocalAppStrings.current
    val availableServices = services.filter { it.available }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Brand Hero Banner
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box {
                    Image(
                        painter = painterResource(id = R.drawable.img_hero_healthcare),
                        contentDescription = CompanyDefaults.COMPANY_NAME,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(168.dp)
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(168.dp)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Color(0xE0044230), Color(0x80044230), Color(0x33044230))
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = if (profile != null) "Namaste, ${profile.fullName}" else CompanyDefaults.COMPANY_NAME,
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = s.tagline,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFC5F2DF)
                        )
                        Spacer(Modifier.height(6.dp))
                        Button(
                            onClick = { onBookService(null) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("hero_book_service_button")
                        ) {
                            Icon(Icons.Default.MedicalServices, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(s.bookService)
                        }
                    }
                }
            }
        }

        // 8 Required Quick Actions Grid (2 rows x 4 or 4 rows x 2)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    DashboardQuickTile(s.bookService, Icons.Default.MedicalServices, onClick = { onBookService(null) }, modifier = Modifier.weight(1f).testTag("tile_book_service"))
                    DashboardQuickTile(s.myBookings, Icons.Default.CalendarMonth, badgeCount = bookings.size, onClick = onOpenBookings, modifier = Modifier.weight(1f).testTag("tile_my_bookings"))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    DashboardQuickTile(s.familyMembers, Icons.Default.FamilyRestroom, onClick = onOpenFamily, modifier = Modifier.weight(1f).testTag("tile_family"))
                    DashboardQuickTile(s.paymentHistory, Icons.Default.AccountBalanceWallet, onClick = onOpenPayments, modifier = Modifier.weight(1f).testTag("tile_payments"))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    DashboardQuickTile(s.notifications, Icons.Default.Notifications, badgeCount = unreadNotifications, onClick = onOpenNotifications, modifier = Modifier.weight(1f).testTag("tile_notifications"))
                    DashboardQuickTile(s.contactSupport, Icons.Default.SupportAgent, onClick = onOpenSupport, modifier = Modifier.weight(1f).testTag("tile_support"))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    DashboardQuickTile(s.profile, Icons.Default.Person, onClick = onOpenProfile, modifier = Modifier.weight(1f).testTag("tile_profile"))
                    DashboardQuickTile(s.aboutUs, Icons.Default.Info, onClick = onOpenAbout, modifier = Modifier.weight(1f).testTag("tile_about"))
                }
            }
        }

        // Latest Booking Snapshot if any
        if (bookings.isNotEmpty()) {
            val latest = bookings.first()
            item {
                SectionHeader(title = s.myBookings)
            }
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenBookings),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(latest.bookingCode, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                            BookingStatusBadge(latest.status)
                        }
                        Text(latest.serviceName, style = MaterialTheme.typography.titleMedium)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("For: ${latest.forPersonName} • ${latest.preferredStartDate}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            PaymentStatusBadge(latest.paymentStatus)
                        }
                    }
                }
            }
        }

        // All 8 Healthcare Services Catalog
        item {
            SectionHeader(
                title = "Home Healthcare Services",
                subtitle = "Verified caregivers in Ranchi, Jharkhand"
            )
        }

        items(availableServices, key = { it.id }) { service ->
            val title = if (s.language == AppLanguage.HI && service.nameHi.isNotBlank()) service.nameHi else service.name
            val desc = if (s.language == AppLanguage.HI && service.descriptionHi.isNotBlank()) service.descriptionHi else service.description
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onBookService(service) }
                    .testTag("service_card_${service.id}"),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.weight(1f)
                        )
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = if (service.quotationRequired) "Quotation" else UpiHelper.formatInr(service.priceInr),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Text(
                        text = desc,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${service.category} • ${service.durationLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@Composable
private fun DashboardQuickTile(
    label: String,
    icon: ImageVector,
    badgeCount: Int = 0,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .height(78.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            BadgedBox(
                badge = {
                    if (badgeCount > 0) {
                        Badge { Text(badgeCount.toString()) }
                    }
                }
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = label, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                }
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
