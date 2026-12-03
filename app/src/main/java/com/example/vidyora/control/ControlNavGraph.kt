package com.example.vidyora.control

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.LibraryBooks
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.theme.LuxuryEmerald
import com.example.ui.theme.LuxuryTextSecondary
import com.example.ui.theme.VidyoraControlTheme
import com.example.ui.theme.VidyoraVectorLogo

enum class ControlTab(val label: String, val icon: ImageVector) {
    DASHBOARD("Metrics", Icons.Rounded.Dashboard),
    STUDENTS("Users", Icons.Rounded.Groups),
    FINANCE("Finance", Icons.Rounded.AccountBalance),
    CONTENT("Content", Icons.Rounded.LibraryBooks),
    OPERATIONS("Admin", Icons.Rounded.AdminPanelSettings)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VidyoraControlRoot(
    vm: ControlViewModel,
    onSwitchToLearn: () -> Unit,
    onSignOut: () -> Unit
) {
    VidyoraControlTheme {
        val banner by vm.banner.collectAsStateWithLifecycle()
        val snackbarHostState = remember { SnackbarHostState() }

        LaunchedEffect(banner) {
            if (!banner.isNullOrBlank()) {
                snackbarHostState.showSnackbar(banner!!)
                vm.clearBanner()
            }
        }

        var currentTab by rememberSaveable { mutableStateOf(ControlTab.DASHBOARD) }

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 680.dp
            Scaffold(
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                    TopAppBar(
                        title = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                VidyoraVectorLogo(size = 32.dp, darkSurface = true)
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text("VIDYORA CONTROL", style = MaterialTheme.typography.titleMedium, color = LuxuryEmerald)
                                    Text("Private Owner Command Center", style = MaterialTheme.typography.labelSmall, color = LuxuryTextSecondary)
                                }
                            }
                        },
                        actions = {
                            TextButton(
                                onClick = onSwitchToLearn,
                                modifier = Modifier.testTag("control_switch_learn_btn")
                            ) {
                                Text("Student App")
                            }
                            IconButton(
                                onClick = onSignOut,
                                modifier = Modifier.testTag("control_sign_out_btn")
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = "Sign out")
                            }
                        }
                    )
                },
                bottomBar = {
                    if (!useRail) {
                        NavigationBar {
                            ControlTab.entries.forEach { tab ->
                                NavigationBarItem(
                                    selected = currentTab == tab,
                                    onClick = { currentTab = tab },
                                    icon = { Icon(tab.icon, contentDescription = tab.label) },
                                    label = { Text(tab.label) },
                                    modifier = Modifier.testTag("control_nav_${tab.name.lowercase()}")
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                    if (useRail) {
                        NavigationRail {
                            ControlTab.entries.forEach { tab ->
                                NavigationRailItem(
                                    selected = currentTab == tab,
                                    onClick = { currentTab = tab },
                                    icon = { Icon(tab.icon, contentDescription = tab.label) },
                                    label = { Text(tab.label) }
                                )
                            }
                        }
                    }
                    when (currentTab) {
                        ControlTab.DASHBOARD -> ControlDashboardScreen(vm)
                        ControlTab.STUDENTS -> ControlStudentsBillingScreen(vm)
                        ControlTab.FINANCE -> ControlFinanceScreen(vm)
                        ControlTab.CONTENT -> ControlContentScreen(vm)
                        ControlTab.OPERATIONS -> ControlOperationsScreen(vm)
                    }
                }
            }
        }
    }
}
