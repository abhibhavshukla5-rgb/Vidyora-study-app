package com.example.vidyora.control

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.firebase.PlatformSetting
import com.example.core.firebase.UiState
import com.example.ui.theme.LuxuryAmber
import com.example.ui.theme.LuxuryCyan
import com.example.ui.theme.LuxuryEmerald
import com.example.ui.theme.LuxuryIndigo
import com.example.ui.theme.LuxuryRose
import com.example.ui.theme.LuxuryTextSecondary
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.VidyoraCardShape
import com.example.ui.theme.glassCardBorder
import com.example.ui.theme.glassCardColors

@Composable
fun ControlOperationsScreen(vm: ControlViewModel) {
    var subTab by remember { mutableIntStateOf(0) }
    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = subTab) {
            Tab(selected = subTab == 0, onClick = { subTab = 0 }, text = { Text("Support & Circle") })
            Tab(selected = subTab == 1, onClick = { subTab = 1 }, text = { Text("Settings & Admins") })
            Tab(selected = subTab == 2, onClick = { subTab = 2 }, text = { Text("Logs & Export") })
        }
        when (subTab) {
            0 -> SupportAndCommunityModerationTab(vm)
            1 -> PlatformSettingsAndAdminsTab(vm)
            else -> SecurityLogsAndExportTab(vm)
        }
    }
}

@Composable
private fun SupportAndCommunityModerationTab(vm: ControlViewModel) {
    val ticketsState by vm.tickets.collectAsStateWithLifecycle()
    val postsState by vm.communityPosts.collectAsStateWithLifecycle()
    val tickets = (ticketsState as? UiState.Success)?.data.orEmpty()
    val posts = (postsState as? UiState.Success)?.data.orEmpty()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.SupportAgent, contentDescription = null, tint = LuxuryCyan)
                Spacer(Modifier.width(8.dp))
                Text("Student Support & Feedback (${tickets.size})", style = MaterialTheme.typography.titleMedium)
            }
        }
        items(tickets, key = { it.id }) { t ->
            var reply by remember(t.id, t.adminReply) { mutableStateOf(t.adminReply) }
            Card(shape = VidyoraCardShape, colors = glassCardColors(), border = glassCardBorder()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("${t.category.uppercase()}: ${t.subject}", style = MaterialTheme.typography.titleSmall, color = LuxuryEmerald)
                    Text("${t.userEmail} • Status: ${t.status}", style = MaterialTheme.typography.labelSmall, color = LuxuryTextSecondary)
                    Text(t.message, style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(
                        value = reply,
                        onValueChange = { reply = it },
                        label = { Text("Owner Response") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { vm.replySupportTicket(t.id, "in_progress", reply) },
                            colors = ButtonDefaults.buttonColors(containerColor = LuxuryIndigo)
                        ) { Text("Mark In Progress") }
                        Button(
                            onClick = { vm.replySupportTicket(t.id, "resolved", reply.ifBlank { "Resolved by Vidyora Support" }) },
                            colors = ButtonDefaults.buttonColors(containerColor = LuxuryEmerald, contentColor = ObsidianBg)
                        ) { Text("Resolve") }
                    }
                }
            }
        }

        item { Text("Vidyora Circle Moderation (${posts.size})", style = MaterialTheme.typography.titleMedium) }
        items(posts, key = { it.id }) { post ->
            Card(shape = RoundedCornerShape(14.dp), colors = glassCardColors(), border = glassCardBorder(if (post.hidden) LuxuryRose else LuxuryCyan)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("${post.title} • by ${post.authorHandle}", style = MaterialTheme.typography.titleSmall)
                    Text(post.body, style = MaterialTheme.typography.bodySmall, color = LuxuryTextSecondary)
                    Text("Reports: ${post.reportCount} • Hidden: ${post.hidden}", style = MaterialTheme.typography.labelSmall, color = LuxuryAmber)
                    OutlinedButton(onClick = { vm.moderatePost(post.id, !post.hidden) }) {
                        Text(if (post.hidden) "Restore Post" else "Hide Post")
                    }
                }
            }
        }
    }
}

@Composable
private fun PlatformSettingsAndAdminsTab(vm: ControlViewModel) {
    val settingsState by vm.platformSettings.collectAsStateWithLifecycle()
    val adminsState by vm.admins.collectAsStateWithLifecycle()
    val current = (settingsState as? UiState.Success)?.data ?: PlatformSetting()
    val admins = (adminsState as? UiState.Success)?.data.orEmpty()

    var appName by remember(current) { mutableStateOf(current.appName) }
    var tagline by remember(current) { mutableStateOf(current.tagline) }
    var supportEmail by remember(current) { mutableStateOf(current.supportEmail) }
    var maintenance by remember(current) { mutableStateOf(current.maintenanceMode) }
    var communityEnabled by remember(current) { mutableStateOf(current.communityEnabled) }
    var aiTutorEnabled by remember(current) { mutableStateOf(current.aiTutorEnabled) }
    var razorpayMode by remember(current) { mutableStateOf(current.razorpayMode) }
    var freeQuota by remember(current) { mutableStateOf(current.freeDailyAiQuota.toString()) }
    var proQuota by remember(current) { mutableStateOf(current.proDailyAiQuota.toString()) }
    var premQuota by remember(current) { mutableStateOf(current.premiumDailyAiQuota.toString()) }

    var newAdminUid by remember { mutableStateOf("") }
    var newAdminEmail by remember { mutableStateOf("") }
    var newAdminName by remember { mutableStateOf("") }
    var newAdminRole by remember { mutableStateOf("content_admin") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(shape = VidyoraCardShape, colors = glassCardColors(), border = glassCardBorder(LuxuryIndigo)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Settings, contentDescription = null, tint = LuxuryIndigo)
                        Spacer(Modifier.width(8.dp))
                        Text("Branding, Features & AI Quota Configuration", style = MaterialTheme.typography.titleMedium)
                    }
                    OutlinedTextField(value = appName, onValueChange = { appName = it }, label = { Text("App Name") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = tagline, onValueChange = { tagline = it }, label = { Text("Brand Tagline") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = supportEmail, onValueChange = { supportEmail = it }, label = { Text("Support Email") }, modifier = Modifier.fillMaxWidth())

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = freeQuota, onValueChange = { freeQuota = it }, label = { Text("Free AI/d") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = proQuota, onValueChange = { proQuota = it }, label = { Text("Pro AI/d") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = premQuota, onValueChange = { premQuota = it }, label = { Text("Prem AI/d") }, modifier = Modifier.weight(1f))
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = razorpayMode == "test", onClick = { razorpayMode = "test" }, label = { Text("Razorpay Test") })
                        FilterChip(selected = razorpayMode == "live_verified", onClick = { razorpayMode = "live_verified" }, label = { Text("Live Verified") })
                    }

                    SettingToggleRow("Maintenance Mode (Lock Student App)", maintenance) { maintenance = it }
                    SettingToggleRow("Enable Vidyora Genius AI Tutor", aiTutorEnabled) { aiTutorEnabled = it }
                    SettingToggleRow("Enable Vidyora Circle Community", communityEnabled) { communityEnabled = it }

                    Button(
                        onClick = {
                            vm.saveSettings(
                                current.copy(
                                    appName = appName,
                                    tagline = tagline,
                                    supportEmail = supportEmail,
                                    maintenanceMode = maintenance,
                                    communityEnabled = communityEnabled,
                                    aiTutorEnabled = aiTutorEnabled,
                                    razorpayMode = razorpayMode,
                                    freeDailyAiQuota = freeQuota.toLongOrNull() ?: current.freeDailyAiQuota,
                                    proDailyAiQuota = proQuota.toLongOrNull() ?: current.proDailyAiQuota,
                                    premiumDailyAiQuota = premQuota.toLongOrNull() ?: current.premiumDailyAiQuota
                                )
                            )
                        },
                        modifier = Modifier.fillMaxWidth().testTag("control_save_settings_btn"),
                        colors = ButtonDefaults.buttonColors(containerColor = LuxuryEmerald, contentColor = ObsidianBg)
                    ) { Text("Save Global Platform Config") }
                }
            }
        }

        item {
            Card(shape = VidyoraCardShape, colors = glassCardColors(), border = glassCardBorder(LuxuryCyan)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, tint = LuxuryCyan)
                        Spacer(Modifier.width(8.dp))
                        Text("Delegated Admins (${admins.size})", style = MaterialTheme.typography.titleMedium)
                    }
                    OutlinedTextField(value = newAdminUid, onValueChange = { newAdminUid = it }, label = { Text("Firebase Auth UID") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = newAdminEmail, onValueChange = { newAdminEmail = it }, label = { Text("Admin Email") }, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = newAdminName, onValueChange = { newAdminName = it }, label = { Text("Display Name") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = newAdminRole, onValueChange = { newAdminRole = it }, label = { Text("Role") }, modifier = Modifier.weight(1f))
                    }
                    Button(
                        onClick = {
                            if (newAdminUid.isNotBlank() && newAdminEmail.isNotBlank()) {
                                vm.addDelegatedAdmin(newAdminUid, newAdminEmail, newAdminRole, newAdminName.ifBlank { "Admin" })
                                newAdminUid = ""; newAdminEmail = ""; newAdminName = ""
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = LuxuryCyan, contentColor = ObsidianBg)
                    ) { Text("Provision Delegated Admin") }
                }
            }
        }

        items(admins, key = { it.id }) { a ->
            Card(shape = RoundedCornerShape(14.dp), colors = glassCardColors(), border = glassCardBorder()) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("${a.displayName} (${a.role})", style = MaterialTheme.typography.titleSmall, color = LuxuryEmerald)
                    Text("${a.email} • UID: ${a.uid}", style = MaterialTheme.typography.labelSmall, color = LuxuryTextSecondary)
                }
            }
        }
    }
}

@Composable
private fun SecurityLogsAndExportTab(vm: ControlViewModel) {
    val logsState by vm.auditLogs.collectAsStateWithLifecycle()
    val exportedJson by vm.exportedJson.collectAsStateWithLifecycle()
    val logs = (logsState as? UiState.Success)?.data.orEmpty()
    val clipboard = LocalClipboardManager.current

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(shape = VidyoraCardShape, colors = glassCardColors(), border = glassCardBorder(LuxuryEmerald)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Download, contentDescription = null, tint = LuxuryEmerald)
                        Spacer(Modifier.width(8.dp))
                        Text("Backup & Platform Data Export", style = MaterialTheme.typography.titleMedium)
                    }
                    Button(
                        onClick = { vm.generateBackupExportJson() },
                        modifier = Modifier.fillMaxWidth().testTag("control_export_json_btn"),
                        colors = ButtonDefaults.buttonColors(containerColor = LuxuryEmerald, contentColor = ObsidianBg)
                    ) { Text("Generate JSON Snapshot") }

                    if (!exportedJson.isNullOrBlank()) {
                        Text(exportedJson!!, style = MaterialTheme.typography.bodySmall, color = LuxuryCyan)
                        OutlinedButton(onClick = { clipboard.setText(AnnotatedString(exportedJson!!)) }) {
                            Text("Copy Export JSON")
                        }
                    }
                }
            }
        }

        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Security, contentDescription = null, tint = LuxuryCyan)
                Spacer(Modifier.width(8.dp))
                Text("Immutable Owner Security Audit Logs (${logs.size})", style = MaterialTheme.typography.titleMedium)
            }
        }

        items(logs, key = { it.id }) { log ->
            Card(shape = RoundedCornerShape(14.dp), colors = glassCardColors(), border = glassCardBorder()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("${log.action} • ${log.target}", style = MaterialTheme.typography.titleSmall, color = LuxuryCyan)
                    Text(log.details, style = MaterialTheme.typography.bodySmall, color = LuxuryTextSecondary)
                    Text("Actor: ${log.actorEmail}", style = MaterialTheme.typography.labelSmall, color = LuxuryEmerald)
                }
            }
        }
    }
}

@Composable
private fun SettingToggleRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
