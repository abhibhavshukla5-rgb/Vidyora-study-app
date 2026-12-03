package com.example.vidyora.control

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.CurrencyRupee
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.LibraryBooks
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.firebase.UiState
import com.example.ui.theme.LuxuryAmber
import com.example.ui.theme.LuxuryCyan
import com.example.ui.theme.LuxuryEmerald
import com.example.ui.theme.LuxuryIndigo
import com.example.ui.theme.LuxuryRose
import com.example.ui.theme.LuxuryTextSecondary
import com.example.ui.theme.LuxuryViolet
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.VidyoraCardShape
import com.example.ui.theme.glassCardBorder
import com.example.ui.theme.glassCardColors

@Composable
fun ControlDashboardScreen(vm: ControlViewModel) {
    val studentsState by vm.students.collectAsStateWithLifecycle()
    val subsState by vm.subscriptions.collectAsStateWithLifecycle()
    val paymentsState by vm.payments.collectAsStateWithLifecycle()
    val notesState by vm.notes.collectAsStateWithLifecycle()
    val quizzesState by vm.quizzes.collectAsStateWithLifecycle()
    val ticketsState by vm.tickets.collectAsStateWithLifecycle()
    val plansState by vm.plans.collectAsStateWithLifecycle()

    val students = (studentsState as? UiState.Success)?.data.orEmpty()
    val subs = (subsState as? UiState.Success)?.data.orEmpty()
    val payments = (paymentsState as? UiState.Success)?.data.orEmpty()
    val notes = (notesState as? UiState.Success)?.data.orEmpty()
    val quizzes = (quizzesState as? UiState.Success)?.data.orEmpty()
    val tickets = (ticketsState as? UiState.Success)?.data.orEmpty()
    val plans = (plansState as? UiState.Success)?.data.orEmpty()

    var filterWindow by remember { mutableStateOf("All Time") }

    val activeStudents = students.count { it.accountStatus == "active" }
    val freeSubs = subs.count { it.status == "active" && it.planId == "free" }
    val proSubs = subs.count { it.status == "active" && it.planId == "pro" }
    val premiumSubs = subs.count { it.status == "active" && it.planId == "premium" }
    val mrrInr = subs.filter { it.status == "active" }.sumOf { it.amountInr }
    val collectedInr = payments.filter { it.status == "captured" || it.status == "settled" }.sumOf { it.amountInr }
    val pendingInr = payments.filter { it.status == "pending_verification" }.sumOf { it.amountInr }
    val refundedInr = payments.filter { it.status == "refunded" }.sumOf { it.amountInr }
    val openTickets = tickets.count { it.status != "resolved" }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Luxury Header Banner
        item {
            Card(
                shape = VidyoraCardShape,
                colors = glassCardColors(),
                border = glassCardBorder(LuxuryEmerald)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    LuxuryEmerald.copy(alpha = 0.16f),
                                    LuxuryIndigo.copy(alpha = 0.14f),
                                    ObsidianBg
                                )
                            )
                        )
                        .padding(18.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(shape = RoundedCornerShape(50), color = LuxuryEmerald.copy(alpha = 0.18f)) {
                            Text(
                                "OWNER COMMAND CENTER • VERIFIED",
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = LuxuryEmerald
                            )
                        }
                        Text("VIDYORA CONTROL", style = MaterialTheme.typography.headlineMedium)
                        Text(
                            "Real-time database telemetry across students, subscriptions, Razorpay orders, and content licensing.",
                            style = MaterialTheme.typography.bodySmall,
                            color = LuxuryTextSecondary
                        )
                        if (plans.isEmpty() || notes.isEmpty()) {
                            Button(
                                onClick = { vm.bootstrapStarterCatalog() },
                                modifier = Modifier.fillMaxWidth().testTag("control_bootstrap_btn"),
                                colors = ButtonDefaults.buttonColors(containerColor = LuxuryEmerald, contentColor = ObsidianBg)
                            ) {
                                Icon(Icons.Rounded.CloudUpload, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text("Bootstrap Starter Plans & Curriculum", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        // Date Window Filter Chips
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("All Time", "This Month", "7 Days").forEach { w ->
                    FilterChip(
                        selected = filterWindow == w,
                        onClick = { filterWindow = w },
                        label = { Text(w) }
                    )
                }
            }
        }

        // KPI Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    LuxuryKpiCard(
                        modifier = Modifier.weight(1f),
                        title = "Monthly Recurring",
                        value = "₹$mrrInr",
                        subtitle = "$proSubs Pro • $premiumSubs Prem",
                        accent = LuxuryEmerald,
                        icon = Icons.Rounded.CurrencyRupee
                    )
                    LuxuryKpiCard(
                        modifier = Modifier.weight(1f),
                        title = "Students",
                        value = "${students.size}",
                        subtitle = "$activeStudents active • $freeSubs free",
                        accent = LuxuryCyan,
                        icon = Icons.Rounded.Groups
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    LuxuryKpiCard(
                        modifier = Modifier.weight(1f),
                        title = "Collected / Pending",
                        value = "₹$collectedInr",
                        subtitle = "₹$pendingInr pending • ₹$refundedInr ref",
                        accent = LuxuryViolet,
                        icon = Icons.Rounded.VerifiedUser
                    )
                    LuxuryKpiCard(
                        modifier = Modifier.weight(1f),
                        title = "Content & Support",
                        value = "${notes.size} Notes",
                        subtitle = "${quizzes.size} quizzes • $openTickets open",
                        accent = LuxuryAmber,
                        icon = Icons.Rounded.LibraryBooks
                    )
                }
            }
        }

        // Glassmorphism Tier & Payment Breakdown Chart
        item {
            Card(
                shape = VidyoraCardShape,
                colors = glassCardColors(),
                border = glassCardBorder(LuxuryIndigo)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.AutoGraph, contentDescription = null, tint = LuxuryCyan)
                        Spacer(Modifier.width(8.dp))
                        Text("Subscription & Revenue Distribution", style = MaterialTheme.typography.titleMedium)
                    }
                    val bars = listOf(
                        Triple("Free", freeSubs.toFloat(), LuxuryCyan),
                        Triple("Pro", proSubs.toFloat(), LuxuryIndigo),
                        Triple("Prem", premiumSubs.toFloat(), LuxuryViolet),
                        Triple("Notes", notes.size.toFloat(), LuxuryEmerald),
                        Triple("Tickets", tickets.size.toFloat(), LuxuryRose)
                    )
                    val maxVal = bars.maxOfOrNull { it.second }?.coerceAtLeast(1f) ?: 1f
                    Canvas(modifier = Modifier.fillMaxWidth().height(130.dp)) {
                        val slotW = size.width / bars.size
                        val barW = (slotW * 0.45f).coerceAtMost(56f)
                        bars.forEachIndexed { idx, (_, v, col) ->
                            val ratio = (v / maxVal).coerceIn(0.08f, 1f)
                            val h = size.height * ratio
                            val x = idx * slotW + (slotW - barW) / 2f
                            drawRoundRect(
                                color = col,
                                topLeft = Offset(x, size.height - h),
                                size = Size(barW, h),
                                cornerRadius = CornerRadius(12f, 12f)
                            )
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        bars.forEach { (label, v, col) ->
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("${v.toInt()}", style = MaterialTheme.typography.titleSmall, color = col)
                                Text(label, style = MaterialTheme.typography.labelSmall, color = LuxuryTextSecondary)
                            }
                        }
                    }
                }
            }
        }

        // Live Operational Snapshot
        item {
            Card(shape = VidyoraCardShape, colors = glassCardColors(), border = glassCardBorder()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.SupportAgent, contentDescription = null, tint = LuxuryEmerald)
                        Spacer(Modifier.width(8.dp))
                        Text("System Health & Security", style = MaterialTheme.typography.titleMedium)
                    }
                    Text("Failed / Cancelled subs: ${subs.count { it.status == "cancelled" || it.status == "expired" }}", style = MaterialTheme.typography.bodySmall, color = LuxuryTextSecondary)
                    Text("Deletion requests pending: ${students.count { it.deletionRequested }}", style = MaterialTheme.typography.bodySmall, color = LuxuryTextSecondary)
                    Text("Owner identity: ${vm.ownerEmail}", style = MaterialTheme.typography.labelSmall, color = LuxuryEmerald)
                }
            }
        }
    }
}

@Composable
private fun LuxuryKpiCard(
    modifier: Modifier,
    title: String,
    value: String,
    subtitle: String,
    accent: Color,
    icon: ImageVector
) {
    Card(
        modifier = modifier,
        shape = VidyoraCardShape,
        colors = glassCardColors(),
        border = glassCardBorder(accent)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(title, style = MaterialTheme.typography.labelMedium, color = LuxuryTextSecondary)
                Box(
                    modifier = Modifier
                        .background(ObsidianElevated, RoundedCornerShape(8.dp))
                        .padding(6.dp)
                ) {
                    Icon(icon, contentDescription = title, tint = accent)
                }
            }
            Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = accent)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = LuxuryTextSecondary)
        }
    }
}
