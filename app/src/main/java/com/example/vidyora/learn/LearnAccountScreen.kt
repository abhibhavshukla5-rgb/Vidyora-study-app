package com.example.vidyora.learn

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
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.HelpCenter
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Report
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.firebase.UiState
import com.example.ui.theme.AmberSoft
import com.example.ui.theme.CrimsonRed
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
fun LearnAccountScreen(
    vm: LearnViewModel,
    selectedSubTab: Int,
    onSelectSubTab: (Int) -> Unit,
    isOwnerAccount: Boolean,
    onSwitchToControl: () -> Unit,
    onSignOut: () -> Unit
) {
    val tabs = listOf("Vidyora Circle", "Plans & Billing", "Profile & Settings", "Help & Support")
    Column(modifier = Modifier.fillMaxSize()) {
        ScrollableTabRow(selectedTabIndex = selectedSubTab.coerceIn(0, 3), edgePadding = 12.dp) {
            tabs.forEachIndexed { idx, label ->
                Tab(selected = selectedSubTab == idx, onClick = { onSelectSubTab(idx) }, text = { Text(label) })
            }
        }
        when (selectedSubTab) {
            0 -> CommunityCircleTab(vm)
            1 -> PricingAndPaymentsTab(vm)
            2 -> ProfileSettingsTab(vm, isOwnerAccount, onSwitchToControl, onSignOut)
            else -> HelpSupportTab(vm)
        }
    }
}

@Composable
private fun CommunityCircleTab(vm: LearnViewModel) {
    val profileState by vm.profileState.collectAsStateWithLifecycle()
    val postsState by vm.communityPostsState.collectAsStateWithLifecycle()

    val profile = (profileState as? UiState.Success)?.data
    val posts = (postsState as? UiState.Success)?.data.orEmpty()
    val optedIn = profile?.communityOptIn == true

    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var subject by remember { mutableStateOf("Physics") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (!optedIn) {
            item {
                Card(shape = VidyoraCardShape, colors = CardDefaults.cardColors(containerColor = LavenderSurface)) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Forum, contentDescription = null, tint = RoyalIndigo)
                            Spacer(Modifier.width(8.dp))
                            Text("Vidyora Circle (Moderated & Optional)", style = MaterialTheme.typography.titleMedium, color = RoyalIndigo)
                        }
                        Text(
                            "Community participation is strictly optional and privacy-first. Your email and contact details are never exposed publicly.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Button(
                            onClick = {
                                if (profile != null) {
                                    vm.saveStudentProfile(
                                        profile.fullName, profile.studentClass, profile.board,
                                        profile.subjects, profile.learningPreference, profile.dailyGoalMinutes,
                                        communityOptIn = true, notificationsEnabled = profile.notificationsEnabled
                                    )
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = RoyalIndigo)
                        ) { Text("Opt-In to Vidyora Circle") }
                    }
                }
            }
        } else {
            item {
                Card(shape = VidyoraCardShape, colors = learnCardColors(), border = learnCardBorder()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Ask a Study Question (Public Handle Only)", style = MaterialTheme.typography.titleSmall)
                        OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text("Subject") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                        OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Question Title") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                        OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("Details") }, modifier = Modifier.fillMaxWidth())
                        Button(
                            onClick = {
                                if (title.isNotBlank() && body.isNotBlank()) {
                                    vm.createCommunityPost(subject, "General", title, body)
                                    title = ""
                                    body = ""
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Post to Discussion Room") }
                    }
                }
            }
            items(posts, key = { it.id }) { post ->
                Card(shape = VidyoraCardShape, colors = learnCardColors(), border = learnCardBorder()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("${post.authorHandle} • ${post.subjectName}", style = MaterialTheme.typography.labelSmall, color = RoyalIndigo)
                        Text(post.title, style = MaterialTheme.typography.titleMedium)
                        Text(post.body, style = MaterialTheme.typography.bodyMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedButton(onClick = { vm.upvotePost(post) }) {
                                Icon(Icons.Rounded.ThumbUp, contentDescription = "Upvote", modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("${post.upvotes}")
                            }
                            IconButton(onClick = { vm.reportPost(post) }) {
                                Icon(Icons.Rounded.Report, contentDescription = "Report post", tint = CrimsonRed)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PricingAndPaymentsTab(vm: LearnViewModel) {
    val plansState by vm.plansState.collectAsStateWithLifecycle()
    val subsState by vm.mySubscriptions.collectAsStateWithLifecycle()
    val paymentsState by vm.myPayments.collectAsStateWithLifecycle()

    val plans = (plansState as? UiState.Success)?.data.orEmpty()
    val subs = (subsState as? UiState.Success)?.data.orEmpty()
    val payments = (paymentsState as? UiState.Success)?.data.orEmpty()
    val activeSub = subs.firstOrNull { it.status == "active" }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(shape = VidyoraCardShape, colors = CardDefaults.cardColors(containerColor = LavenderSurface)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.WorkspacePremium, contentDescription = null, tint = RoyalIndigo)
                        Spacer(Modifier.width(8.dp))
                        Text("Your Subscription", style = MaterialTheme.typography.titleMedium, color = RoyalIndigo)
                    }
                    Text(
                        if (activeSub == null) "No active subscription record yet. Enroll in FREE or request Pro/Premium checkout."
                        else "Active Plan: ${activeSub.planId.uppercase()} (₹${activeSub.amountInr}/${activeSub.billingPeriod})",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    if (activeSub != null) {
                        OutlinedButton(onClick = { vm.cancelSubscription(activeSub.id) }) {
                            Text("Cancel Auto-Renewal")
                        }
                    }
                }
            }
        }

        val displayPlans = plans.ifEmpty {
            listOf(
                com.example.core.firebase.SubscriptionPlan(planCode = "free", title = "FREE", priceInr = 0, billingPeriod = "monthly", description = "Starter notes, daily goals & 10 AI doubts/day.", dailyAiQuota = 10, features = listOf("Core notes", "Daily goals", "10 AI doubts/day")),
                com.example.core.firebase.SubscriptionPlan(planCode = "pro", title = "PRO", priceInr = 99, billingPeriod = "monthly", description = "Full notes, Mistake Book, Study Planner & 75 AI doubts/day.", dailyAiQuota = 75, features = listOf("Expanded quizzes", "Mistake Book", "75 AI doubts/day")),
                com.example.core.firebase.SubscriptionPlan(planCode = "premium", title = "PREMIUM", priceInr = 199, billingPeriod = "monthly", description = "Mock exams, AI study schedules, deep insights & 250 AI doubts/day.", dailyAiQuota = 250, features = listOf("Mock exams", "AI schedules", "250 AI doubts/day"))
            )
        }

        items(displayPlans, key = { it.planCode }) { plan ->
            Card(shape = VidyoraCardShape, colors = learnCardColors(), border = learnCardBorder()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(plan.title, style = MaterialTheme.typography.titleLarge, color = RoyalIndigo)
                        Text("₹${plan.priceInr}/${plan.billingPeriod}", style = MaterialTheme.typography.titleMedium)
                    }
                    Text(plan.description, style = MaterialTheme.typography.bodySmall)
                    Text("Daily AI Quota: ${plan.dailyAiQuota} requests/day (subject to provider limits)", style = MaterialTheme.typography.labelSmall, color = SuccessGreen)
                    plan.features.forEach { feat ->
                        Text("• $feat", style = MaterialTheme.typography.bodySmall)
                    }
                    if (plan.planCode == "free") {
                        Button(
                            onClick = { vm.enrollFreePlan() },
                            enabled = activeSub?.planId != "free",
                            modifier = Modifier.fillMaxWidth().testTag("enroll_free_btn"),
                            colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen)
                        ) {
                            Text(if (activeSub?.planId == "free") "Enrolled" else "Enroll in FREE Plan (₹0)")
                        }
                    } else {
                        Button(
                            onClick = { vm.initiateRazorpayTestCheckout(plan) },
                            modifier = Modifier.fillMaxWidth().testTag("checkout_${plan.planCode}_btn"),
                            colors = ButtonDefaults.buttonColors(containerColor = RoyalIndigo)
                        ) {
                            Text("Create Razorpay Test Order (₹${plan.priceInr})")
                        }
                    }
                }
            }
        }

        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Payments, contentDescription = null, tint = RoyalIndigo)
                Spacer(Modifier.width(8.dp))
                Text("Payment Verification History", style = MaterialTheme.typography.titleMedium)
            }
        }
        items(payments, key = { it.id }) { p ->
            Card(shape = RoundedCornerShape(14.dp), colors = learnCardColors(), border = learnCardBorder()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${p.planId.uppercase()} • ₹${p.amountInr}", style = MaterialTheme.typography.titleSmall)
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (p.status == "captured" || p.status == "settled") SuccessSoft else AmberSoft
                        ) {
                            Text(
                                p.status.uppercase(),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (p.status == "captured" || p.status == "settled") SuccessGreen else WarmAmber
                            )
                        }
                    }
                    Text("Order Ref: ${p.orderRef} (${p.mode.uppercase()} MODE)", style = MaterialTheme.typography.labelSmall)
                    Text(p.notes, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
private fun ProfileSettingsTab(
    vm: LearnViewModel,
    isOwnerAccount: Boolean,
    onSwitchToControl: () -> Unit,
    onSignOut: () -> Unit
) {
    val profileState by vm.profileState.collectAsStateWithLifecycle()
    val profile = (profileState as? UiState.Success)?.data

    var fullName by remember(profile) { mutableStateOf(profile?.fullName ?: vm.userDisplayName) }
    var studentClass by remember(profile) { mutableStateOf(profile?.studentClass ?: "Class 12") }
    var board by remember(profile) { mutableStateOf(profile?.board ?: "CBSE") }
    var subjectsCsv by remember(profile) { mutableStateOf((profile?.subjects ?: listOf("Physics", "Mathematics", "Chemistry")).joinToString(", ")) }
    var preference by remember(profile) { mutableStateOf(profile?.learningPreference ?: "Step-by-Step Visual") }
    var goalMins by remember(profile) { mutableIntStateOf((profile?.dailyGoalMinutes ?: 45L).toInt()) }
    var communityOptIn by remember(profile) { mutableStateOf(profile?.communityOptIn ?: false) }
    var notifications by remember(profile) { mutableStateOf(profile?.notificationsEnabled ?: true) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (isOwnerAccount) {
            item {
                Card(shape = VidyoraCardShape, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, tint = RoyalIndigo)
                            Spacer(Modifier.width(8.dp))
                            Text("Owner Command Center Access", style = MaterialTheme.typography.titleMedium)
                        }
                        Text("Your verified owner identity grants access to the separate VIDYORA CONTROL application.", style = MaterialTheme.typography.bodySmall)
                        Button(
                            onClick = onSwitchToControl,
                            modifier = Modifier.fillMaxWidth().testTag("switch_to_control_btn"),
                            colors = ButtonDefaults.buttonColors(containerColor = RoyalIndigo)
                        ) { Text("Launch VIDYORA CONTROL") }
                    }
                }
            }
        }

        item {
            Card(shape = VidyoraCardShape, colors = learnCardColors(), border = learnCardBorder()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Person, contentDescription = null, tint = RoyalIndigo)
                        Spacer(Modifier.width(8.dp))
                        Text("Academic Profile", style = MaterialTheme.typography.titleMedium)
                    }
                    OutlinedTextField(value = fullName, onValueChange = { fullName = it }, label = { Text("Full Name") }, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = studentClass, onValueChange = { studentClass = it }, label = { Text("Class") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = board, onValueChange = { board = it }, label = { Text("Board") }, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(value = subjectsCsv, onValueChange = { subjectsCsv = it }, label = { Text("Subjects (comma-separated)") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = preference, onValueChange = { preference = it }, label = { Text("Learning Preference") }, modifier = Modifier.fillMaxWidth())
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Vidyora Circle Opt-In")
                        Switch(checked = communityOptIn, onCheckedChange = { communityOptIn = it })
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Study Reminders")
                        Switch(checked = notifications, onCheckedChange = { notifications = it })
                    }
                    Button(
                        onClick = {
                            vm.saveStudentProfile(
                                fullName = fullName,
                                studentClass = studentClass,
                                board = board,
                                subjects = subjectsCsv.split(",").map { it.trim() }.filter { it.isNotBlank() },
                                learningPreference = preference,
                                dailyGoalMinutes = goalMins.toLong(),
                                communityOptIn = communityOptIn,
                                notificationsEnabled = notifications
                            )
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) { Text("Save Profile Changes") }
                }
            }
        }

        item {
            OutlinedButton(
                onClick = onSignOut,
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("learn_sign_out_btn")
            ) {
                Icon(Icons.Rounded.Logout, contentDescription = null, tint = CrimsonRed)
                Spacer(Modifier.width(8.dp))
                Text("Sign Out", color = CrimsonRed)
            }
        }
    }
}

@Composable
private fun HelpSupportTab(vm: LearnViewModel) {
    val ticketsState by vm.ticketsState.collectAsStateWithLifecycle()
    val tickets = (ticketsState as? UiState.Success)?.data.orEmpty()

    var category by remember { mutableStateOf("support") }
    var subject by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(shape = VidyoraCardShape, colors = learnCardColors(), border = learnCardBorder()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.HelpCenter, contentDescription = null, tint = RoyalIndigo)
                        Spacer(Modifier.width(8.dp))
                        Text("Help, Feedback & Account Requests", style = MaterialTheme.typography.titleMedium)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("support", "feedback", "bug", "deletion").forEach { cat ->
                            FilterChip(
                                selected = category == cat,
                                onClick = { category = cat },
                                label = { Text(cat.uppercase(), style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                    OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text("Subject") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = message, onValueChange = { message = it }, label = { Text("Message") }, modifier = Modifier.fillMaxWidth(), minLines = 3)
                    Button(
                        onClick = {
                            if (subject.isNotBlank() && message.isNotBlank()) {
                                vm.submitTicket(category, subject, message, requestDeletion = category == "deletion")
                                subject = ""
                                message = ""
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = if (category == "deletion") CrimsonRed else RoyalIndigo)
                    ) { Text(if (category == "deletion") "Request Account Deletion" else "Submit to Owner Support") }
                }
            }
        }

        items(tickets, key = { it.id }) { t ->
            Card(shape = RoundedCornerShape(14.dp), colors = learnCardColors(), border = learnCardBorder()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(t.subject, style = MaterialTheme.typography.titleSmall)
                        Text(t.status.uppercase(), style = MaterialTheme.typography.labelSmall, color = RoyalIndigo)
                    }
                    Text(t.message, style = MaterialTheme.typography.bodySmall)
                    if (t.adminReply.isNotBlank()) {
                        Text("Owner Reply: ${t.adminReply}", style = MaterialTheme.typography.bodySmall, color = SuccessGreen)
                    }
                }
            }
        }
    }
}
