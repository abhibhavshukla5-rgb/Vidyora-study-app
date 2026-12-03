package com.example.vidyora.learn

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.firebase.UiState
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.LavenderSurface
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalIndigo
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SuccessSoft
import com.example.ui.theme.VidyoraCardShape
import com.example.ui.theme.WarmAmber
import com.example.ui.theme.learnCardBorder
import com.example.ui.theme.learnCardColors

@Composable
fun PlannerInsightsScreen(
    vm: LearnViewModel,
    selectedSubTab: Int,
    onSelectSubTab: (Int) -> Unit
) {
    val tabs = listOf("Study Planner", "Focus Timer", "Vidyora Insights")
    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = selectedSubTab.coerceIn(0, 2)) {
            tabs.forEachIndexed { idx, label ->
                Tab(
                    selected = selectedSubTab == idx,
                    onClick = { onSelectSubTab(idx) },
                    text = { Text(label) }
                )
            }
        }
        when (selectedSubTab) {
            0 -> StudyPlannerTab(vm)
            1 -> FocusTimerTab(vm)
            else -> InsightsAnalyticsTab(vm)
        }
    }
}

@Composable
private fun StudyPlannerTab(vm: LearnViewModel) {
    val plansState by vm.studyPlansState.collectAsStateWithLifecycle()
    val isGenerating by vm.isGeneratingAiTool.collectAsStateWithLifecycle()
    val plans = (plansState as? UiState.Success)?.data.orEmpty()

    var dailyHours by remember { mutableIntStateOf(3) }
    var examDate by remember { mutableStateOf("March 15 Board Exams") }
    var preferredTime by remember { mutableStateOf("Evening 5 PM - 9 PM") }
    var weakSubj by remember { mutableStateOf("Physics") }

    var manualTask by remember { mutableStateOf("") }
    var manualSubj by remember { mutableStateOf("Mathematics") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(shape = VidyoraCardShape, colors = CardDefaults.cardColors(containerColor = LavenderSurface)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = RoyalIndigo)
                        Spacer(Modifier.width(8.dp))
                        Text("AI Personalized Study Schedule", style = MaterialTheme.typography.titleMedium, color = RoyalIndigo)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = examDate, onValueChange = { examDate = it }, label = { Text("Exam Target") }, modifier = Modifier.weight(1f), singleLine = true)
                        OutlinedTextField(value = weakSubj, onValueChange = { weakSubj = it }, label = { Text("Weak Subject") }, modifier = Modifier.weight(1f), singleLine = true)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(2, 3, 4, 6).forEach { hrs ->
                            FilterChip(
                                selected = dailyHours == hrs,
                                onClick = { dailyHours = hrs },
                                label = { Text("${hrs}h/day") }
                            )
                        }
                    }
                    Button(
                        onClick = {
                            vm.generateAiStudySchedule(
                                dailyHours = dailyHours,
                                examDate = examDate,
                                preferredTime = preferredTime,
                                weakSubjects = weakSubj.split(",").map { it.trim() }.filter { it.isNotBlank() }
                            )
                        },
                        enabled = !isGenerating,
                        modifier = Modifier.fillMaxWidth().testTag("ai_generate_plan_btn"),
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalIndigo)
                    ) {
                        Text(if (isGenerating) "Building Schedule with Gemini..." else "Generate AI Schedule")
                    }
                }
            }
        }

        item {
            Card(shape = VidyoraCardShape, colors = learnCardColors(), border = learnCardBorder()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Add Manual Study Block", style = MaterialTheme.typography.titleSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = manualSubj, onValueChange = { manualSubj = it }, label = { Text("Subject") }, modifier = Modifier.weight(1f), singleLine = true)
                        OutlinedTextField(value = manualTask, onValueChange = { manualTask = it }, label = { Text("Task") }, modifier = Modifier.weight(1.4f), singleLine = true)
                    }
                    OutlinedButton(
                        onClick = {
                            vm.addManualStudySlot("Today", "06:00 PM", manualSubj, manualTask, 45L)
                            manualTask = ""
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Add to Planner") }
                }
            }
        }

        item { Text("Scheduled Sessions (${plans.size})", style = MaterialTheme.typography.titleMedium) }
        items(plans, key = { it.id }) { slot ->
            Card(
                modifier = Modifier.fillMaxWidth().clickable { vm.toggleStudyPlanDone(slot) },
                shape = RoundedCornerShape(16.dp),
                colors = learnCardColors(),
                border = learnCardBorder()
            ) {
                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Rounded.CheckCircle,
                        contentDescription = "Toggle done",
                        tint = if (slot.completed) SuccessGreen else MaterialTheme.colorScheme.outline
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(slot.taskTitle, style = MaterialTheme.typography.titleSmall)
                        Text(
                            "${slot.dayLabel} • ${slot.timeSlot} • ${slot.subjectName} (${slot.durationMinutes}m) ${if (slot.generatedByAi) "• AI" else ""}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FocusTimerTab(vm: LearnViewModel) {
    val remaining by vm.focusRemainingSeconds.collectAsStateWithLifecycle()
    val isRunning by vm.isFocusRunning.collectAsStateWithLifecycle()
    val sessionsState by vm.studySessionsState.collectAsStateWithLifecycle()
    val sessions = (sessionsState as? UiState.Success)?.data.orEmpty()

    var focusSubject by remember { mutableStateOf("Physics") }
    val mins = remaining / 60
    val secs = remaining % 60

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Card(shape = VidyoraCardShape, colors = learnCardColors(), border = learnCardBorder()) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Icon(Icons.Rounded.Timer, contentDescription = null, tint = RoyalIndigo, modifier = Modifier.size(36.dp))
                    Text(
                        "%02d:%02d".format(mins, secs),
                        style = MaterialTheme.typography.displaySmall,
                        fontWeight = FontWeight.Bold,
                        color = RoyalIndigo
                    )
                    OutlinedTextField(
                        value = focusSubject,
                        onValueChange = { focusSubject = it },
                        label = { Text("Focus Subject") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(15, 25, 45).forEach { preset ->
                            FilterChip(
                                selected = false,
                                onClick = { vm.setFocusPresetMinutes(preset) },
                                label = { Text("${preset}m") }
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = { vm.toggleFocusTimer(focusSubject) },
                            modifier = Modifier.weight(1f).height(48.dp).testTag("focus_toggle_btn"),
                            colors = ButtonDefaults.buttonColors(containerColor = if (isRunning) WarmAmber else RoyalIndigo)
                        ) {
                            Icon(if (isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text(if (isRunning) "Pause" else "Start Focus")
                        }
                        OutlinedButton(
                            onClick = { vm.logQuickStudySession(focusSubject, 25L) },
                            modifier = Modifier.height(48.dp)
                        ) { Text("+25m Log") }
                    }
                }
            }
        }

        item { Text("Logged Focus Sessions (${sessions.size})", style = MaterialTheme.typography.titleMedium) }
        items(sessions, key = { it.id }) { s ->
            Card(shape = RoundedCornerShape(14.dp), colors = learnCardColors(), border = learnCardBorder()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("${s.subjectName} • ${s.mode}", style = MaterialTheme.typography.titleSmall)
                    Text("+${s.durationMinutes} min", style = MaterialTheme.typography.labelLarge, color = SuccessGreen)
                }
            }
        }
    }
}

@Composable
private fun InsightsAnalyticsTab(vm: LearnViewModel) {
    val profileState by vm.profileState.collectAsStateWithLifecycle()
    val attemptsState by vm.quizAttemptsState.collectAsStateWithLifecycle()
    val sessionsState by vm.studySessionsState.collectAsStateWithLifecycle()
    val mistakesState by vm.mistakesState.collectAsStateWithLifecycle()

    val profile = (profileState as? UiState.Success)?.data
    val attempts = (attemptsState as? UiState.Success)?.data.orEmpty()
    val sessions = (sessionsState as? UiState.Success)?.data.orEmpty()
    val mistakes = (mistakesState as? UiState.Success)?.data.orEmpty()

    val subjectAccuracy = remember(attempts) {
        attempts.groupBy { it.subjectName }.mapValues { (_, list) ->
            val earned = list.sumOf { it.score }
            val total = list.sumOf { it.totalQuestions }.coerceAtLeast(1L)
            (earned.toFloat() / total.toFloat()).coerceIn(0f, 1f)
        }
    }

    val badges = buildList {
        if ((profile?.streakCount ?: 0L) >= 1L) add("Consistent Learner (${profile?.streakCount ?: 1}d Streak)")
        if (attempts.isNotEmpty()) add("Quiz Challenger (${attempts.size} Quizzes)")
        if (sessions.sumOf { it.durationMinutes } >= 25L) add("Deep Focus Explorer")
        if ((profile?.completedChaptersCount ?: 0L) >= 1L) add("Chapter Finisher")
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(shape = VidyoraCardShape, colors = learnCardColors(), border = learnCardBorder()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Insights, contentDescription = null, tint = RoyalIndigo)
                        Spacer(Modifier.width(8.dp))
                        Text("Measured Learning Analytics", style = MaterialTheme.typography.titleMedium)
                    }
                    Text(
                        "Derived strictly from your verified Firestore quiz attempts and logged focus sessions.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (subjectAccuracy.isEmpty()) {
                        Text("Complete at least one quiz to view subject accuracy bars.", style = MaterialTheme.typography.bodyMedium)
                    } else {
                        val entries = subjectAccuracy.entries.toList()
                        Canvas(modifier = Modifier.fillMaxWidth().height(130.dp)) {
                            val barWidth = (size.width / (entries.size * 2f)).coerceAtMost(60f)
                            entries.forEachIndexed { idx, (_, acc) ->
                                val x = idx * (size.width / entries.size) + (size.width / entries.size - barWidth) / 2f
                                val barH = size.height * acc.coerceAtLeast(0.08f)
                                drawRoundRect(
                                    color = RoyalIndigo,
                                    topLeft = Offset(x, size.height - barH),
                                    size = Size(barWidth, barH),
                                    cornerRadius = CornerRadius(12f, 12f)
                                )
                            }
                        }
                        entries.forEach { (subj, acc) ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(subj, style = MaterialTheme.typography.bodyMedium)
                                Text("${(acc * 100).toInt()}% accuracy", style = MaterialTheme.typography.labelLarge, color = RoyalIndigo)
                            }
                        }
                    }
                }
            }
        }

        // Achievements earned from real activity only
        item {
            Card(shape = VidyoraCardShape, colors = learnCardColors(), border = learnCardBorder()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = WarmAmber)
                        Spacer(Modifier.width(8.dp))
                        Text("Earned Milestones", style = MaterialTheme.typography.titleMedium)
                    }
                    if (badges.isEmpty()) {
                        Text("Start a quiz or focus session to unlock real milestones.", style = MaterialTheme.typography.bodySmall)
                    } else {
                        badges.forEach { b ->
                            Surface(shape = RoundedCornerShape(12.dp), color = SuccessSoft, modifier = Modifier.fillMaxWidth()) {
                                Text(b, modifier = Modifier.padding(10.dp), style = MaterialTheme.typography.labelLarge, color = SuccessGreen)
                            }
                        }
                    }
                }
            }
        }

        // Weakness diagnosis
        item {
            Card(shape = VidyoraCardShape, colors = CardDefaults.cardColors(containerColor = LavenderSurface)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Weakness Focus Summary", style = MaterialTheme.typography.titleSmall, color = RoyalIndigo)
                    val openMistakes = mistakes.filter { !it.mastered }
                    Text(
                        if (openMistakes.isEmpty()) {
                            "Zero unmastered mistakes logged. Challenge yourself with an AI mock quiz!"
                        } else {
                            "Top focus area: ${openMistakes.groupBy { it.subjectName }.maxByOrNull { it.value.size }?.key ?: "General"} (${openMistakes.size} active mistakes to review)."
                        },
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }
    }
}
