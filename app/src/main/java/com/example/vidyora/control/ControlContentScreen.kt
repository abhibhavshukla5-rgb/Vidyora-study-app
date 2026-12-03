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
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Copyright
import androidx.compose.material.icons.rounded.LibraryAdd
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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
fun ControlContentScreen(vm: ControlViewModel) {
    var subTab by remember { mutableIntStateOf(0) }
    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = subTab) {
            Tab(selected = subTab == 0, onClick = { subTab = 0 }, text = { Text("Notes & Copyright") })
            Tab(selected = subTab == 1, onClick = { subTab = 1 }, text = { Text("Subjects & Quizzes") })
            Tab(selected = subTab == 2, onClick = { subTab = 2 }, text = { Text("Broadcast") })
        }
        when (subTab) {
            0 -> NotesCopyrightManager(vm)
            1 -> SubjectsAndQuizzesManager(vm)
            else -> AnnouncementsManager(vm)
        }
    }
}

@Composable
private fun NotesCopyrightManager(vm: ControlViewModel) {
    val notesState by vm.notes.collectAsStateWithLifecycle()
    val notes = (notesState as? UiState.Success)?.data.orEmpty()

    var subjectName by remember { mutableStateOf("Physics") }
    var chapterTitle by remember { mutableStateOf("Electrostatics") }
    var topicTitle by remember { mutableStateOf("") }
    var studentClass by remember { mutableStateOf("Class 12") }
    var board by remember { mutableStateOf("CBSE") }
    var markdown by remember { mutableStateOf("") }
    var creatorName by remember { mutableStateOf("Vidyora Academic Board") }
    var ownership by remember { mutableStateOf("Original Educational Content by Vidyora AI") }
    var licenseType by remember { mutableStateOf("Vidyora Standard License") }
    var attribution by remember { mutableStateOf("Vidyora Curriculum Lab") }
    var copyrightNotice by remember { mutableStateOf("© 2026 Vidyora AI. Authorized for registered student study only.") }
    var downloadPermitted by remember { mutableStateOf(true) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(shape = VidyoraCardShape, colors = glassCardColors(), border = glassCardBorder(LuxuryEmerald)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Copyright, contentDescription = null, tint = LuxuryEmerald)
                        Spacer(Modifier.width(8.dp))
                        Text("Publish Original Study Note & Attribution", style = MaterialTheme.typography.titleMedium)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = subjectName, onValueChange = { subjectName = it }, label = { Text("Subject") }, modifier = Modifier.weight(1f), singleLine = true)
                        OutlinedTextField(value = studentClass, onValueChange = { studentClass = it }, label = { Text("Class") }, modifier = Modifier.weight(1f), singleLine = true)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = chapterTitle, onValueChange = { chapterTitle = it }, label = { Text("Chapter") }, modifier = Modifier.weight(1f), singleLine = true)
                        OutlinedTextField(value = board, onValueChange = { board = it }, label = { Text("Board") }, modifier = Modifier.weight(1f), singleLine = true)
                    }
                    OutlinedTextField(value = topicTitle, onValueChange = { topicTitle = it }, label = { Text("Topic Title") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = markdown, onValueChange = { markdown = it }, label = { Text("Original Lesson Content") }, modifier = Modifier.fillMaxWidth(), minLines = 3)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = creatorName, onValueChange = { creatorName = it }, label = { Text("Creator / Author") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = licenseType, onValueChange = { licenseType = it }, label = { Text("License") }, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(value = ownership, onValueChange = { ownership = it }, label = { Text("Ownership Info") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = attribution, onValueChange = { attribution = it }, label = { Text("Source Attribution") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = copyrightNotice, onValueChange = { copyrightNotice = it }, label = { Text("Copyright Notice") }, modifier = Modifier.fillMaxWidth())
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Allow Student Offline Reference Export", style = MaterialTheme.typography.bodySmall)
                        Switch(checked = downloadPermitted, onCheckedChange = { downloadPermitted = it })
                    }
                    Button(
                        onClick = {
                            if (topicTitle.isNotBlank() && markdown.isNotBlank()) {
                                vm.createOriginalNote(
                                    subjectName, chapterTitle, topicTitle, studentClass, board,
                                    markdown, creatorName, ownership, licenseType, attribution,
                                    copyrightNotice, downloadPermitted
                                )
                                topicTitle = ""
                                markdown = ""
                            }
                        },
                        modifier = Modifier.fillMaxWidth().testTag("control_publish_note_btn"),
                        colors = ButtonDefaults.buttonColors(containerColor = LuxuryEmerald, contentColor = ObsidianBg)
                    ) { Text("Publish Note with Copyright Metadata") }
                }
            }
        }

        item { Text("Published & Draft Notes (${notes.size})", style = MaterialTheme.typography.titleMedium) }
        items(notes, key = { it.id }) { note ->
            Card(shape = VidyoraCardShape, colors = glassCardColors(), border = glassCardBorder()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(note.topicTitle, style = MaterialTheme.typography.titleSmall)
                            Text("${note.subjectName} • ${note.chapterTitle} • ${note.studentClass}", style = MaterialTheme.typography.labelSmall, color = LuxuryTextSecondary)
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (note.published) LuxuryEmerald.copy(alpha = 0.2f) else LuxuryAmber.copy(alpha = 0.2f)
                        ) {
                            Text(
                                if (note.published) "PUBLISHED" else "HIDDEN",
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (note.published) LuxuryEmerald else LuxuryAmber
                            )
                        }
                    }
                    Text("${note.creatorName} • ${note.licenseType}", style = MaterialTheme.typography.labelSmall, color = LuxuryCyan)
                    Text(note.copyrightNotice, style = MaterialTheme.typography.labelSmall, color = LuxuryTextSecondary)
                    OutlinedButton(onClick = { vm.toggleNoteVisibility(note) }) {
                        Text(if (note.published) "Unpublish" else "Publish")
                    }
                }
            }
        }
    }
}

@Composable
private fun SubjectsAndQuizzesManager(vm: ControlViewModel) {
    val subjectsState by vm.subjects.collectAsStateWithLifecycle()
    val quizzesState by vm.quizzes.collectAsStateWithLifecycle()
    val subjects = (subjectsState as? UiState.Success)?.data.orEmpty()
    val quizzes = (quizzesState as? UiState.Success)?.data.orEmpty()

    var subName by remember { mutableStateOf("") }
    var subBoard by remember { mutableStateOf("CBSE") }
    var subClass by remember { mutableStateOf("Class 12") }

    var qSubject by remember { mutableStateOf("Physics") }
    var qChapter by remember { mutableStateOf("Current Electricity") }
    var qTitle by remember { mutableStateOf("") }
    var qPrompt by remember { mutableStateOf("") }
    var optA by remember { mutableStateOf("") }
    var optB by remember { mutableStateOf("") }
    var optC by remember { mutableStateOf("") }
    var optD by remember { mutableStateOf("") }
    var correctIdx by remember { mutableStateOf("0") }
    var qExplanation by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(shape = VidyoraCardShape, colors = glassCardColors(), border = glassCardBorder(LuxuryCyan)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.LibraryAdd, contentDescription = null, tint = LuxuryCyan)
                        Spacer(Modifier.width(8.dp))
                        Text("Create Curriculum Subject", style = MaterialTheme.typography.titleMedium)
                    }
                    OutlinedTextField(value = subName, onValueChange = { subName = it }, label = { Text("Subject Name") }, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = subBoard, onValueChange = { subBoard = it }, label = { Text("Board") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = subClass, onValueChange = { subClass = it }, label = { Text("Class") }, modifier = Modifier.weight(1f))
                    }
                    Button(
                        onClick = {
                            if (subName.isNotBlank()) {
                                vm.createSubject(subName.trim(), subBoard.trim(), subClass.trim())
                                subName = ""
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = LuxuryCyan, contentColor = ObsidianBg)
                    ) { Text("Add Subject (${subjects.size} total)") }
                }
            }
        }

        item {
            Card(shape = VidyoraCardShape, colors = glassCardColors(), border = glassCardBorder(LuxuryIndigo)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Quiz, contentDescription = null, tint = LuxuryIndigo)
                        Spacer(Modifier.width(8.dp))
                        Text("Publish Quiz Assessment", style = MaterialTheme.typography.titleMedium)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = qSubject, onValueChange = { qSubject = it }, label = { Text("Subject") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = qChapter, onValueChange = { qChapter = it }, label = { Text("Chapter") }, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(value = qTitle, onValueChange = { qTitle = it }, label = { Text("Quiz Title") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = qPrompt, onValueChange = { qPrompt = it }, label = { Text("Question Prompt") }, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = optA, onValueChange = { optA = it }, label = { Text("Option 0") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = optB, onValueChange = { optB = it }, label = { Text("Option 1") }, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = optC, onValueChange = { optC = it }, label = { Text("Option 2") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = optD, onValueChange = { optD = it }, label = { Text("Option 3") }, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = correctIdx, onValueChange = { correctIdx = it }, label = { Text("Correct Index (0-3)") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = qExplanation, onValueChange = { qExplanation = it }, label = { Text("Explanation") }, modifier = Modifier.weight(2f))
                    }
                    Button(
                        onClick = {
                            if (qTitle.isNotBlank() && qPrompt.isNotBlank() && optA.isNotBlank() && optB.isNotBlank()) {
                                vm.createSampleOrCustomQuiz(
                                    qSubject, qChapter, qTitle, qPrompt,
                                    optA, optB, optC.ifBlank { "None" }, optD.ifBlank { "All" },
                                    correctIdx.toLongOrNull()?.coerceIn(0L, 3L) ?: 0L,
                                    qExplanation.ifBlank { "Reviewed by Vidyora faculty." }
                                )
                                qTitle = ""; qPrompt = ""; optA = ""; optB = ""; optC = ""; optD = ""; qExplanation = ""
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = LuxuryIndigo)
                    ) { Text("Publish Quiz (${quizzes.size} active)") }
                }
            }
        }
    }
}

@Composable
private fun AnnouncementsManager(vm: ControlViewModel) {
    val annState by vm.announcements.collectAsStateWithLifecycle()
    val announcements = (annState as? UiState.Success)?.data.orEmpty()

    var title by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Exam Alert") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(shape = VidyoraCardShape, colors = glassCardColors(), border = glassCardBorder(LuxuryRose)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Campaign, contentDescription = null, tint = LuxuryRose)
                        Spacer(Modifier.width(8.dp))
                        Text("Broadcast Platform Announcement", style = MaterialTheme.typography.titleMedium)
                    }
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Headline") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Category") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = message, onValueChange = { message = it }, label = { Text("Message to All Students") }, modifier = Modifier.fillMaxWidth(), minLines = 3)
                    Button(
                        onClick = {
                            if (title.isNotBlank() && message.isNotBlank()) {
                                vm.publishAnnouncement(title.trim(), message.trim(), category.trim())
                                title = ""; message = ""
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = LuxuryEmerald, contentColor = ObsidianBg)
                    ) { Text("Send Announcement") }
                }
            }
        }

        items(announcements, key = { it.id }) { a ->
            Card(shape = RoundedCornerShape(14.dp), colors = glassCardColors(), border = glassCardBorder()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("${a.category}: ${a.title}", style = MaterialTheme.typography.titleSmall, color = LuxuryCyan)
                    Text(a.message, style = MaterialTheme.typography.bodySmall, color = LuxuryTextSecondary)
                }
            }
        }
    }
}
