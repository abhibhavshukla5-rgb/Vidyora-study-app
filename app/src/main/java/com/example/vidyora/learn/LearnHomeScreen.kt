package com.example.vidyora.learn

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.core.firebase.UiState
import com.example.ui.theme.AmberSoft
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.RoyalIndigo
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SuccessSoft
import com.example.ui.theme.VidyoraCardShape
import com.example.ui.theme.WarmAmber
import com.example.ui.theme.learnCardBorder
import com.example.ui.theme.learnCardColors

@Composable
fun LearnHomeScreen(
    vm: LearnViewModel,
    onNavigateTab: (LearnTab) -> Unit,
    onOpenStudySubTab: (Int) -> Unit,
    onOpenPlannerSubTab: (Int) -> Unit,
    onOpenPricing: () -> Unit
) {
    val profileState by vm.profileState.collectAsStateWithLifecycle()
    val subsState by vm.mySubscriptions.collectAsStateWithLifecycle()
    val plansState by vm.studyPlansState.collectAsStateWithLifecycle()
    val attemptsState by vm.quizAttemptsState.collectAsStateWithLifecycle()
    val announcementsState by vm.announcementsState.collectAsStateWithLifecycle()
    val mistakesState by vm.mistakesState.collectAsStateWithLifecycle()
    val bookmarksState by vm.bookmarksState.collectAsStateWithLifecycle()

    val profile = (profileState as? UiState.Success)?.data
    val activePlan = (subsState as? UiState.Success)?.data?.firstOrNull { it.status == "active" }?.planId
    val studyPlans = (plansState as? UiState.Success)?.data.orEmpty()
    val attempts = (attemptsState as? UiState.Success)?.data.orEmpty()
    val announcements = (announcementsState as? UiState.Success)?.data.orEmpty()
    val mistakes = (mistakesState as? UiState.Success)?.data.orEmpty()
    val bookmarks = (bookmarksState as? UiState.Success)?.data.orEmpty()

    val goalMins = (profile?.dailyGoalMinutes ?: 45L).coerceAtLeast(1L)
    val studiedMins = profile?.totalStudyMinutes ?: 0L
    val goalProgress = (studiedMins.toFloat() / goalMins.toFloat()).coerceIn(0f, 1f)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Hero Welcome & Mascot Card
        item {
            Card(
                shape = VidyoraCardShape,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = learnCardBorder(),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    RoyalIndigo.copy(alpha = 0.08f),
                                    ElectricViolet.copy(alpha = 0.12f),
                                    Color.White
                                )
                            )
                        )
                        .padding(18.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (activePlan == null) AmberSoft else SuccessSoft
                            ) {
                                Text(
                                    text = when (activePlan) {
                                        "premium" -> "PREMIUM SCHOLAR"
                                        "pro" -> "PRO SCHOLAR"
                                        "free" -> "FREE PLAN ACTIVE"
                                        else -> "PLAN NOT ENROLLED"
                                    },
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (activePlan == null) WarmAmber else SuccessGreen
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = "Hello, ${(profile?.fullName ?: vm.userDisplayName).split(" ").first()}!",
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${profile?.studentClass ?: "Class 12"} • ${profile?.board ?: "CBSE"}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { onNavigateTab(LearnTab.GENIUS) },
                                    modifier = Modifier.testTag("home_ask_genius_btn"),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = RoyalIndigo)
                                ) {
                                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Ask Genius")
                                }
                                if (activePlan == null) {
                                    AssistChip(
                                        onClick = onOpenPricing,
                                        label = { Text("Enroll Free") }
                                    )
                                }
                            }
                        }

                        Image(
                            painter = painterResource(id = R.drawable.img_vidyora_mascot_1796302279697),
                            contentDescription = "Vidyora Genius AI Tutor Mascot",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(92.dp)
                                .clip(RoundedCornerShape(22.dp))
                        )
                    }
                }
            }
        }

        // Streak, Study Time, Daily Goal & Chapters KPI Row
        item {
            Card(
                shape = VidyoraCardShape,
                colors = learnCardColors(),
                border = learnCardBorder()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Daily Learning Goal", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "$studiedMins / $goalMins min",
                            style = MaterialTheme.typography.labelLarge,
                            color = RoyalIndigo
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { goalProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(50)),
                        color = SuccessGreen,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        StatBadge(
                            icon = Icons.Rounded.LocalFireDepartment,
                            tint = WarmAmber,
                            value = "${profile?.streakCount ?: 1}d",
                            label = "Streak"
                        )
                        StatBadge(
                            icon = Icons.Rounded.CheckCircle,
                            tint = SuccessGreen,
                            value = "${profile?.completedChaptersCount ?: 0}",
                            label = "Chapters"
                        )
                        StatBadge(
                            icon = Icons.Rounded.Quiz,
                            tint = RoyalIndigo,
                            value = "${attempts.size}",
                            label = "Quizzes"
                        )
                        StatBadge(
                            icon = Icons.Rounded.WarningAmber,
                            tint = ElectricViolet,
                            value = "${mistakes.count { !it.mastered }}",
                            label = "Mistakes"
                        )
                    }
                }
            }
        }

        // 6 Quick Action Buttons
        item {
            Text("Quick Actions", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(10.dp))
            val actions = listOf(
                Triple("Ask Genius", Icons.Rounded.AutoAwesome) { onNavigateTab(LearnTab.GENIUS) },
                Triple("Study Notes", Icons.Rounded.MenuBook) { onOpenStudySubTab(0); onNavigateTab(LearnTab.STUDY) },
                Triple("Start Quiz", Icons.Rounded.Quiz) { onOpenStudySubTab(1); onNavigateTab(LearnTab.STUDY) },
                Triple("Revise Cards", Icons.Rounded.Replay) { onOpenStudySubTab(3); onNavigateTab(LearnTab.STUDY) },
                Triple("Study Plan", Icons.Rounded.CalendarMonth) { onOpenPlannerSubTab(0); onNavigateTab(LearnTab.PLANNER) },
                Triple("Focus Timer", Icons.Rounded.Timer) { onOpenPlannerSubTab(1); onNavigateTab(LearnTab.PLANNER) }
            )
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                actions.chunked(3).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowItems.forEach { (title, icon, onClick) ->
                            Card(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable(onClick = onClick)
                                    .testTag("quick_${title.lowercase().replace(" ", "_")}"),
                                shape = RoundedCornerShape(16.dp),
                                colors = learnCardColors(),
                                border = learnCardBorder()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 14.dp, horizontal = 8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(RoyalIndigo.copy(alpha = 0.1f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(icon, contentDescription = title, tint = RoyalIndigo)
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        title,
                                        style = MaterialTheme.typography.labelMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Today's Learning Plan
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Today's Learning Plan", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Open Planner",
                    style = MaterialTheme.typography.labelLarge,
                    color = RoyalIndigo,
                    modifier = Modifier.clickable { onNavigateTab(LearnTab.PLANNER) }
                )
            }
            Spacer(Modifier.height(8.dp))
            if (studyPlans.isEmpty()) {
                Card(
                    shape = VidyoraCardShape,
                    colors = learnCardColors(),
                    border = learnCardBorder(),
                    modifier = Modifier.fillMaxWidth().clickable { onNavigateTab(LearnTab.PLANNER) }
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Bolt, contentDescription = null, tint = ElectricViolet)
                        Spacer(Modifier.width(12.dp))
                        Text(
                            "No sessions scheduled yet. Tap to build a personalized AI study schedule.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    studyPlans.take(3).forEach { slot ->
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = learnCardColors(),
                            border = learnCardBorder(),
                            modifier = Modifier.fillMaxWidth().clickable { vm.toggleStudyPlanDone(slot) }
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Rounded.CheckCircle,
                                    contentDescription = "Status",
                                    tint = if (slot.completed) SuccessGreen else MaterialTheme.colorScheme.outline
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(slot.taskTitle, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "${slot.subjectName} • ${slot.timeSlot} (${slot.durationMinutes} min)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Announcements & Saved Bookmarks
        if (announcements.isNotEmpty()) {
            item {
                Text("Announcements", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(announcements, key = { it.id }) { ann ->
                        Card(
                            modifier = Modifier.width(270.dp),
                            shape = VidyoraCardShape,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = RoyalIndigo, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(ann.category.uppercase(), style = MaterialTheme.typography.labelSmall, color = RoyalIndigo)
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(ann.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Spacer(Modifier.height(4.dp))
                                Text(ann.message, style = MaterialTheme.typography.bodySmall, maxLines = 3, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }

        if (bookmarks.isNotEmpty()) {
            item {
                Text("Saved Bookmarks (${bookmarks.size})", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    bookmarks.take(3).forEach { bm ->
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = learnCardColors(),
                            border = learnCardBorder()
                        ) {
                            Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.MenuBook, contentDescription = null, tint = RoyalIndigo)
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(bm.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(bm.subtitle, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
private fun StatBadge(icon: ImageVector, tint: Color, value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(tint.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.height(4.dp))
        Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
