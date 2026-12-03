package com.example.vidyora.learn

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.core.firebase.UiState
import com.example.ui.theme.RoyalIndigo
import com.example.ui.theme.VidyoraCardShape
import com.example.ui.theme.VidyoraLearnTheme
import com.example.ui.theme.VidyoraVectorLogo
import com.example.ui.theme.learnCardBorder
import com.example.ui.theme.learnCardColors

enum class LearnTab(val label: String, val icon: ImageVector) {
    HOME("Home", Icons.Rounded.Home),
    GENIUS("Genius AI", Icons.Rounded.AutoAwesome),
    STUDY("Study", Icons.Rounded.MenuBook),
    PLANNER("Planner", Icons.Rounded.CalendarMonth),
    ACCOUNT("More", Icons.Rounded.Person)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VidyoraLearnRoot(
    vm: LearnViewModel,
    isOwnerAccount: Boolean,
    onSwitchToControl: () -> Unit,
    onSignOut: () -> Unit
) {
    VidyoraLearnTheme {
        val profileState by vm.profileState.collectAsStateWithLifecycle()
        val settingsState by vm.platformSettings.collectAsStateWithLifecycle()
        val banner by vm.statusBanner.collectAsStateWithLifecycle()
        val snackbarHostState = remember { SnackbarHostState() }

        LaunchedEffect(banner) {
            if (!banner.isNullOrBlank()) {
                snackbarHostState.showSnackbar(banner!!)
                vm.clearBanner()
            }
        }

        val settings = (settingsState as? UiState.Success)?.data
        if (settings?.maintenanceMode == true && !isOwnerAccount) {
            Surface(modifier = Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(32.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    VidyoraVectorLogo(size = 64.dp)
                    Spacer(Modifier.height(16.dp))
                    Text("Scheduled Maintenance", style = MaterialTheme.typography.headlineMedium)
                    Spacer(Modifier.height(8.dp))
                    Text("Vidyora AI is undergoing an infrastructure upgrade. Please check back shortly.", style = MaterialTheme.typography.bodyMedium)
                }
            }
            return@VidyoraLearnTheme
        }

        // Student Onboarding if profile has not been saved yet
        val loadedProfile = (profileState as? UiState.Success)?.data
        if (profileState is UiState.Success && loadedProfile == null) {
            StudentOnboardingScreen(
                defaultName = vm.userDisplayName,
                boards = settings?.boards ?: listOf("CBSE", "ICSE", "State Board", "JEE / NEET"),
                classes = settings?.classes ?: listOf("Class 9", "Class 10", "Class 11", "Class 12", "Dropper"),
                onComplete = { name, cls, board, subjs, pref ->
                    vm.saveStudentProfile(name, cls, board, subjs, pref, 45L, communityOptIn = false, notificationsEnabled = true)
                },
                isOwnerAccount = isOwnerAccount,
                onSwitchToControl = onSwitchToControl
            )
            return@VidyoraLearnTheme
        }

        var currentTab by rememberSaveable { mutableStateOf(LearnTab.HOME) }
        var studySubTab by rememberSaveable { mutableIntStateOf(0) }
        var plannerSubTab by rememberSaveable { mutableIntStateOf(0) }
        var accountSubTab by rememberSaveable { mutableIntStateOf(0) }

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 680.dp
            Scaffold(
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                    TopAppBar(
                        title = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                VidyoraVectorLogo(size = 32.dp)
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text("VIDYORA LEARN", style = MaterialTheme.typography.titleMedium)
                                    Text(settings?.tagline ?: "Learn Smarter. Think Deeper. Achieve More.", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        },
                        actions = {
                            if (isOwnerAccount) {
                                TextButton(
                                    onClick = onSwitchToControl,
                                    modifier = Modifier.testTag("topbar_switch_control")
                                ) {
                                    Text("Owner Control")
                                }
                            }
                        }
                    )
                },
                bottomBar = {
                    if (!useRail) {
                        NavigationBar {
                            LearnTab.entries.forEach { tab ->
                                NavigationBarItem(
                                    selected = currentTab == tab,
                                    onClick = { currentTab = tab },
                                    icon = { Icon(tab.icon, contentDescription = tab.label) },
                                    label = { Text(tab.label) },
                                    modifier = Modifier.testTag("learn_nav_${tab.name.lowercase()}")
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                    if (useRail) {
                        NavigationRail {
                            LearnTab.entries.forEach { tab ->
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
                        LearnTab.HOME -> LearnHomeScreen(
                            vm = vm,
                            onNavigateTab = { currentTab = it },
                            onOpenStudySubTab = { studySubTab = it },
                            onOpenPlannerSubTab = { plannerSubTab = it },
                            onOpenPricing = {
                                accountSubTab = 1
                                currentTab = LearnTab.ACCOUNT
                            }
                        )
                        LearnTab.GENIUS -> AiTutorScreen(vm = vm)
                        LearnTab.STUDY -> StudyLibraryScreen(
                            vm = vm,
                            selectedSubTab = studySubTab,
                            onSelectSubTab = { studySubTab = it }
                        )
                        LearnTab.PLANNER -> PlannerInsightsScreen(
                            vm = vm,
                            selectedSubTab = plannerSubTab,
                            onSelectSubTab = { plannerSubTab = it }
                        )
                        LearnTab.ACCOUNT -> LearnAccountScreen(
                            vm = vm,
                            selectedSubTab = accountSubTab,
                            onSelectSubTab = { accountSubTab = it },
                            isOwnerAccount = isOwnerAccount,
                            onSwitchToControl = onSwitchToControl,
                            onSignOut = onSignOut
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StudentOnboardingScreen(
    defaultName: String,
    boards: List<String>,
    classes: List<String>,
    onComplete: (String, String, String, List<String>, String) -> Unit,
    isOwnerAccount: Boolean,
    onSwitchToControl: () -> Unit
) {
    var fullName by remember { mutableStateOf(defaultName.ifBlank { "Student" }) }
    var selectedBoard by remember { mutableStateOf(boards.firstOrNull() ?: "CBSE") }
    var selectedClass by remember { mutableStateOf(classes.lastOrNull() ?: "Class 12") }
    var subjectsCsv by remember { mutableStateOf("Physics, Mathematics, Chemistry") }
    var learningPref by remember { mutableStateOf("Step-by-Step Visual") }

    Scaffold(contentWindowInsets = WindowInsets.safeDrawing) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier.widthIn(max = 540.dp).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    VidyoraVectorLogo(size = 48.dp)
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("Personalize Vidyora Learn", style = MaterialTheme.typography.headlineSmall)
                        Text("Tailor AI Tutor & Notes to your syllabus", style = MaterialTheme.typography.bodySmall)
                    }
                }

                if (isOwnerAccount) {
                    Button(
                        onClick = onSwitchToControl,
                        modifier = Modifier.fillMaxWidth().testTag("onboarding_open_control_btn"),
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalIndigo)
                    ) { Text("Open Owner Command Center (VIDYORA CONTROL)") }
                }

                Card(shape = VidyoraCardShape, colors = learnCardColors(), border = learnCardBorder()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedTextField(value = fullName, onValueChange = { fullName = it }, label = { Text("Full Name") }, modifier = Modifier.fillMaxWidth())

                        Text("Select Board", style = MaterialTheme.typography.labelLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            boards.take(4).forEach { b ->
                                FilterChip(selected = selectedBoard == b, onClick = { selectedBoard = b }, label = { Text(b) })
                            }
                        }

                        Text("Select Class", style = MaterialTheme.typography.labelLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            classes.take(4).forEach { c ->
                                FilterChip(selected = selectedClass == c, onClick = { selectedClass = c }, label = { Text(c) })
                            }
                        }

                        OutlinedTextField(value = subjectsCsv, onValueChange = { subjectsCsv = it }, label = { Text("Subjects") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = learningPref, onValueChange = { learningPref = it }, label = { Text("Learning Style Preference") }, modifier = Modifier.fillMaxWidth())

                        Button(
                            onClick = {
                                val list = subjectsCsv.split(",").map { it.trim() }.filter { it.isNotBlank() }
                                onComplete(fullName, selectedClass, selectedBoard, list, learningPref)
                            },
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("onboarding_continue_btn"),
                            colors = ButtonDefaults.buttonColors(containerColor = RoyalIndigo)
                        ) { Text("Enter VIDYORA LEARN") }
                    }
                }
            }
        }
    }
}
