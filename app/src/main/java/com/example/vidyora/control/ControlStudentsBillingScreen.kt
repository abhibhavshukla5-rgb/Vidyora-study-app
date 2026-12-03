package com.example.vidyora.control

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.firebase.UiState
import com.example.ui.theme.LuxuryAmber
import com.example.ui.theme.LuxuryEmerald
import com.example.ui.theme.LuxuryIndigo
import com.example.ui.theme.LuxuryRose
import com.example.ui.theme.LuxuryTextSecondary
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.VidyoraCardShape
import com.example.ui.theme.glassCardBorder
import com.example.ui.theme.glassCardColors

@Composable
fun ControlStudentsBillingScreen(vm: ControlViewModel) {
    var subTab by remember { mutableIntStateOf(0) }
    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = subTab) {
            Tab(selected = subTab == 0, onClick = { subTab = 0 }, text = { Text("Students") })
            Tab(selected = subTab == 1, onClick = { subTab = 1 }, text = { Text("Subscriptions & Plans") })
        }
        if (subTab == 0) StudentsManagementList(vm) else SubscriptionPlansManager(vm)
    }
}

@Composable
private fun StudentsManagementList(vm: ControlViewModel) {
    val studentsState by vm.students.collectAsStateWithLifecycle()
    val students = (studentsState as? UiState.Success)?.data.orEmpty()

    var search by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf("all") }

    val filtered = remember(students, search, statusFilter) {
        students.filter { st ->
            val matchFilter = when (statusFilter) {
                "active" -> st.accountStatus == "active"
                "suspended" -> st.accountStatus == "suspended"
                "deletion" -> st.deletionRequested
                else -> true
            }
            val matchSearch = search.isBlank() ||
                st.fullName.contains(search, ignoreCase = true) ||
                st.email.contains(search, ignoreCase = true) ||
                st.studentClass.contains(search, ignoreCase = true)
            matchFilter && matchSearch
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                placeholder = { Text("Search name, email, or class...") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                singleLine = true
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("all", "active", "suspended", "deletion").forEach { f ->
                    FilterChip(
                        selected = statusFilter == f,
                        onClick = { statusFilter = f },
                        label = { Text(f.uppercase(), style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }
        }

        items(filtered, key = { it.id }) { st ->
            Card(shape = VidyoraCardShape, colors = glassCardColors(), border = glassCardBorder()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(st.fullName, style = MaterialTheme.typography.titleMedium)
                            Text(st.email, style = MaterialTheme.typography.labelSmall, color = LuxuryTextSecondary)
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (st.accountStatus == "active") LuxuryEmerald.copy(alpha = 0.2f) else LuxuryRose.copy(alpha = 0.2f)
                        ) {
                            Text(
                                st.accountStatus.uppercase(),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (st.accountStatus == "active") LuxuryEmerald else LuxuryRose
                            )
                        }
                    }
                    Text("${st.studentClass} • ${st.board} • Streak ${st.streakCount}d • ${st.totalStudyMinutes}m", style = MaterialTheme.typography.bodySmall, color = LuxuryTextSecondary)
                    if (st.deletionRequested) {
                        Text("Account Deletion Requested", style = MaterialTheme.typography.labelSmall, color = LuxuryAmber)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                val next = if (st.accountStatus == "active") "suspended" else "active"
                                vm.setStudentAccountStatus(st.userId, next)
                            }
                        ) {
                            Text(if (st.accountStatus == "active") "Suspend" else "Restore")
                        }
                        Button(
                            onClick = { vm.grantPlanToStudent(st.userId, st.email, "pro", 99L) },
                            colors = ButtonDefaults.buttonColors(containerColor = LuxuryIndigo)
                        ) { Text("Grant Pro") }
                        Button(
                            onClick = { vm.grantPlanToStudent(st.userId, st.email, "premium", 199L) },
                            colors = ButtonDefaults.buttonColors(containerColor = LuxuryEmerald, contentColor = ObsidianBg)
                        ) { Text("Grant Prem") }
                    }
                }
            }
        }
    }
}

@Composable
private fun SubscriptionPlansManager(vm: ControlViewModel) {
    val plansState by vm.plans.collectAsStateWithLifecycle()
    val subsState by vm.subscriptions.collectAsStateWithLifecycle()

    val plans = (plansState as? UiState.Success)?.data.orEmpty()
    val subs = (subsState as? UiState.Success)?.data.orEmpty()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                "Configure pricing for future purchases (existing paid subscriptions keep their original terms).",
                style = MaterialTheme.typography.bodySmall,
                color = LuxuryTextSecondary
            )
        }
        items(plans, key = { it.planCode }) { plan ->
            var priceText by remember(plan) { mutableStateOf(plan.priceInr.toString()) }
            var quotaText by remember(plan) { mutableStateOf(plan.dailyAiQuota.toString()) }
            var descText by remember(plan) { mutableStateOf(plan.description) }

            Card(shape = VidyoraCardShape, colors = glassCardColors(), border = glassCardBorder(LuxuryIndigo)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${plan.title} (${plan.planCode.uppercase()})", style = MaterialTheme.typography.titleMedium, color = LuxuryEmerald)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = priceText, onValueChange = { priceText = it }, label = { Text("Price ₹") }, modifier = Modifier.weight(1f), singleLine = true)
                        OutlinedTextField(value = quotaText, onValueChange = { quotaText = it }, label = { Text("AI Quota/day") }, modifier = Modifier.weight(1f), singleLine = true)
                    }
                    OutlinedTextField(value = descText, onValueChange = { descText = it }, label = { Text("Description") }, modifier = Modifier.fillMaxWidth())
                    Button(
                        onClick = {
                            vm.updatePlanConfig(
                                plan = plan,
                                newPrice = priceText.toLongOrNull() ?: plan.priceInr,
                                newQuota = quotaText.toLongOrNull() ?: plan.dailyAiQuota,
                                newDesc = descText
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = LuxuryEmerald, contentColor = ObsidianBg)
                    ) { Text("Save Future Plan Terms") }
                }
            }
        }

        item { Text("Active & Past Subscription Records (${subs.size})", style = MaterialTheme.typography.titleMedium) }
        items(subs, key = { it.id }) { sub ->
            Card(shape = RoundedCornerShape(14.dp), colors = glassCardColors(), border = glassCardBorder()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${sub.planId.uppercase()} • ₹${sub.amountInr}", style = MaterialTheme.typography.titleSmall)
                        Text("${sub.userEmail} • ${sub.status}", style = MaterialTheme.typography.labelSmall, color = LuxuryTextSecondary)
                    }
                    if (sub.status == "active") {
                        OutlinedButton(onClick = { vm.updateSubscriptionStatus(sub.id, "cancelled") }) {
                            Text("Cancel")
                        }
                    }
                }
            }
        }
    }
}
