package com.example.vidyora.learn

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Copyright
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Functions
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.firebase.StudyNoteItem
import com.example.core.firebase.UiState
import com.example.ui.theme.AmberSoft
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.LavenderSurface
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RedSoft
import com.example.ui.theme.RoyalIndigo
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SuccessSoft
import com.example.ui.theme.VidyoraCardShape
import com.example.ui.theme.WarmAmber
import com.example.ui.theme.learnCardBorder
import com.example.ui.theme.learnCardColors

@Composable
fun StudyLibraryScreen(
    vm: LearnViewModel,
    selectedSubTab: Int,
    onSelectSubTab: (Int) -> Unit
) {
    val activeQuiz by vm.activeQuiz.collectAsStateWithLifecycle()
    var openNote by remember { mutableStateOf<StudyNoteItem?>(null) }

    if (activeQuiz != null) {
        BackHandler { vm.closeActiveQuiz() }
        ActiveQuizView(vm = vm, session = activeQuiz!!)
        return
    }

    if (openNote != null) {
        BackHandler { openNote = null }
        NoteReaderView(
            note = openNote!!,
            onBack = { openNote = null },
            onBookmark = { vm.bookmarkNote(openNote!!) },
            onMarkCompleted = { vm.markChapterCompleted() }
        )
        return
    }

    val tabs = listOf("Notes", "Quizzes", "Mistake Book", "Flashcards", "Bookmarks")
    Column(modifier = Modifier.fillMaxSize()) {
        ScrollableTabRow(
            selectedTabIndex = selectedSubTab.coerceIn(0, tabs.lastIndex),
            edgePadding = 12.dp
        ) {
            tabs.forEachIndexed { idx, label ->
                Tab(
                    selected = selectedSubTab == idx,
                    onClick = { onSelectSubTab(idx) },
                    text = { Text(label) }
                )
            }
        }
        when (selectedSubTab) {
            0 -> NotesAndFormulasTab(vm = vm, onOpenNote = { openNote = it })
            1 -> QuizzesTab(vm = vm)
            2 -> MistakeBookTab(vm = vm)
            3 -> FlashcardsTab(vm = vm)
            else -> BookmarksTab(vm = vm)
        }
    }
}

@Composable
private fun NotesAndFormulasTab(vm: LearnViewModel, onOpenNote: (StudyNoteItem) -> Unit) {
    val subjectsState by vm.subjectsState.collectAsStateWithLifecycle()
    val chaptersState by vm.chaptersState.collectAsStateWithLifecycle()
    val notesState by vm.notesState.collectAsStateWithLifecycle()

    val subjects = (subjectsState as? UiState.Success)?.data.orEmpty()
    val chapters = (chaptersState as? UiState.Success)?.data.orEmpty()
    val notes = (notesState as? UiState.Success)?.data.orEmpty()

    var searchQuery by remember { mutableStateOf("") }
    var selectedSubject by remember { mutableStateOf("All") }

    val filteredNotes = remember(notes, searchQuery, selectedSubject) {
        notes.filter { note ->
            val matchSubj = selectedSubject == "All" || note.subjectName.equals(selectedSubject, ignoreCase = true)
            val matchQ = searchQuery.isBlank() ||
                note.topicTitle.contains(searchQuery, ignoreCase = true) ||
                note.chapterTitle.contains(searchQuery, ignoreCase = true) ||
                note.contentMarkdown.contains(searchQuery, ignoreCase = true)
            matchSubj && matchQ
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                placeholder = { Text("Search topics, chapters, formulas...") },
                modifier = Modifier.fillMaxWidth().testTag("notes_search_input"),
                shape = RoundedCornerShape(16.dp),
                singleLine = true
            )
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = selectedSubject == "All",
                        onClick = { selectedSubject = "All" },
                        label = { Text("All") }
                    )
                }
                items(subjects, key = { it.id }) { s ->
                    FilterChip(
                        selected = selectedSubject == s.name,
                        onClick = { selectedSubject = s.name },
                        label = { Text(s.name) }
                    )
                }
            }
        }

        if (filteredNotes.isEmpty()) {
            item {
                Card(shape = VidyoraCardShape, colors = learnCardColors(), border = learnCardBorder()) {
                    Text(
                        "No published study notes match your filter yet. Owners can publish notes in Vidyora Control.",
                        modifier = Modifier.padding(18.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(filteredNotes, key = { it.id }) { note ->
                Card(
                    modifier = Modifier.fillMaxWidth().clickable { onOpenNote(note) }.testTag("note_card_${note.id}"),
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
                            Surface(shape = RoundedCornerShape(50), color = LavenderSurface) {
                                Text(
                                    "${note.subjectName} • ${note.studentClass}",
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = RoyalIndigo
                                )
                            }
                            Text(note.board, style = MaterialTheme.typography.labelSmall)
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(note.topicTitle, style = MaterialTheme.typography.titleMedium)
                        Text(note.chapterTitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(8.dp))
                        Text(
                            note.copyrightNotice,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Formula Vault from Chapters
        if (chapters.any { it.keyFormulas.isNotEmpty() }) {
            item {
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Functions, contentDescription = null, tint = RoyalIndigo)
                    Spacer(Modifier.width(8.dp))
                    Text("Formula Vault", style = MaterialTheme.typography.titleMedium)
                }
            }
            items(chapters.filter { it.keyFormulas.isNotEmpty() }, key = { "fv_${it.id}" }) { ch ->
                Card(shape = VidyoraCardShape, colors = learnCardColors(), border = learnCardBorder()) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("${ch.subjectName} • ${ch.title}", style = MaterialTheme.typography.titleSmall, color = RoyalIndigo)
                        Spacer(Modifier.height(6.dp))
                        ch.keyFormulas.forEach { formula ->
                            Text("• $formula", style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(vertical = 2.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NoteReaderView(
    note: StudyNoteItem,
    onBack: () -> Unit,
    onBookmark: () -> Unit,
    onMarkCompleted: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to library")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(note.topicTitle, style = MaterialTheme.typography.titleLarge)
                    Text("${note.subjectName} • ${note.chapterTitle}", style = MaterialTheme.typography.bodySmall)
                }
                IconButton(onClick = onBookmark) {
                    Icon(Icons.Rounded.BookmarkAdd, contentDescription = "Bookmark note", tint = RoyalIndigo)
                }
            }
        }
        item {
            Card(shape = VidyoraCardShape, colors = learnCardColors(), border = learnCardBorder()) {
                Text(
                    text = note.contentMarkdown,
                    modifier = Modifier.padding(18.dp),
                    style = MaterialTheme.typography.bodyLarge
                )
            }
        }
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = LavenderSurface)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Copyright, contentDescription = null, tint = RoyalIndigo, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Copyright & Attribution", style = MaterialTheme.typography.titleSmall, color = RoyalIndigo)
                    }
                    Text("Creator: ${note.creatorName}", style = MaterialTheme.typography.bodySmall)
                    Text("Ownership: ${note.ownershipInfo}", style = MaterialTheme.typography.bodySmall)
                    Text("License: ${note.licenseType} | Source: ${note.sourceAttribution}", style = MaterialTheme.typography.bodySmall)
                    Text("Offline / Download: ${if (note.downloadPermitted) "Permitted for enrolled study" else "View-only"}", style = MaterialTheme.typography.bodySmall)
                    Text(note.copyrightNotice, style = MaterialTheme.typography.labelSmall)
                }
            }
        }
        item {
            Button(
                onClick = onMarkCompleted,
                modifier = Modifier.fillMaxWidth().height(48.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen)
            ) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Mark Chapter Completed")
            }
        }
    }
}

@Composable
private fun QuizzesTab(vm: LearnViewModel) {
    val quizzesState by vm.quizzesState.collectAsStateWithLifecycle()
    val attemptsState by vm.quizAttemptsState.collectAsStateWithLifecycle()
    val isGenerating by vm.isGeneratingAiTool.collectAsStateWithLifecycle()

    val quizzes = (quizzesState as? UiState.Success)?.data.orEmpty()
    val attempts = (attemptsState as? UiState.Success)?.data.orEmpty()

    var aiSubject by remember { mutableStateOf("Physics") }
    var aiChapter by remember { mutableStateOf("Electrostatics") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // AI Quiz Generator Card
        item {
            Card(shape = VidyoraCardShape, colors = CardDefaults.cardColors(containerColor = LavenderSurface)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = RoyalIndigo)
                        Spacer(Modifier.width(8.dp))
                        Text("AI Custom Quiz Generator", style = MaterialTheme.typography.titleMedium, color = RoyalIndigo)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = aiSubject,
                            onValueChange = { aiSubject = it },
                            label = { Text("Subject") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = aiChapter,
                            onValueChange = { aiChapter = it },
                            label = { Text("Topic / Chapter") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                    }
                    Button(
                        onClick = { vm.generateAiQuizAndStart(aiSubject, aiChapter) },
                        enabled = !isGenerating && aiSubject.isNotBlank() && aiChapter.isNotBlank(),
                        modifier = Modifier.fillMaxWidth().testTag("generate_ai_quiz_btn"),
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalIndigo)
                    ) {
                        if (isGenerating) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), color = PureWhite, strokeWidth = 2.dp)
                            Spacer(Modifier.width(8.dp))
                            Text("Generating MCQs via Gemini...")
                        } else {
                            Text("Generate & Start 5-MCQ AI Quiz")
                        }
                    }
                }
            }
        }

        item { Text("Published Quizzes & Mock Exams", style = MaterialTheme.typography.titleMedium) }
        items(quizzes, key = { it.id }) { quiz ->
            Card(shape = VidyoraCardShape, colors = learnCardColors(), border = learnCardBorder()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(quiz.title, style = MaterialTheme.typography.titleMedium)
                        Text(
                            "${quiz.subjectName} • ${quiz.quizType.uppercase()} • ${quiz.durationMinutes} min • ${quiz.parsedQuestions().size} Qs",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Button(
                        onClick = { vm.startQuiz(quiz) },
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalIndigo)
                    ) {
                        Text("Start")
                    }
                }
            }
        }

        if (attempts.isNotEmpty()) {
            item { Text("Recent Quiz Attempts", style = MaterialTheme.typography.titleMedium) }
            items(attempts, key = { it.id }) { att ->
                Card(shape = RoundedCornerShape(14.dp), colors = learnCardColors(), border = learnCardBorder()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(att.quizTitle, style = MaterialTheme.typography.titleSmall)
                            Text("${att.subjectName} • ${att.chapterTitle}", style = MaterialTheme.typography.bodySmall)
                        }
                        Surface(shape = RoundedCornerShape(50), color = SuccessSoft) {
                            Text(
                                "${att.score}/${att.totalQuestions}",
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                style = MaterialTheme.typography.labelLarge,
                                color = SuccessGreen
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ActiveQuizView(vm: LearnViewModel, session: ActiveQuizSession) {
    val q = session.questions[session.currentIndex]
    val selected = session.selectedAnswers[session.currentIndex]
    val mins = session.remainingSeconds / 60
    val secs = session.remainingSeconds % 60

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { vm.closeActiveQuiz() }) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Exit quiz")
                }
                Text(session.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                Surface(shape = RoundedCornerShape(50), color = AmberSoft) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Timer, contentDescription = null, tint = WarmAmber, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            "%02d:%02d".format(mins, secs),
                            style = MaterialTheme.typography.labelSmall,
                            color = WarmAmber
                        )
                    }
                }
            }
        }

        // Question Navigator Pills
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(session.questions.indices.toList()) { idx ->
                    val isCurrent = idx == session.currentIndex
                    val isAnswered = idx in session.selectedAnswers
                    val isMarked = idx in session.markedForReview
                    Surface(
                        modifier = Modifier.clickable { vm.navigateQuizQuestion(idx) },
                        shape = RoundedCornerShape(10.dp),
                        color = when {
                            isCurrent -> RoyalIndigo
                            isMarked -> AmberSoft
                            isAnswered -> SuccessSoft
                            else -> MaterialTheme.colorScheme.surfaceVariant
                        }
                    ) {
                        Text(
                            "Q${idx + 1}",
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            color = if (isCurrent) PureWhite else MaterialTheme.colorScheme.onSurface,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }
        }

        item {
            Card(shape = VidyoraCardShape, colors = learnCardColors(), border = learnCardBorder()) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Question ${session.currentIndex + 1} of ${session.questions.size}", style = MaterialTheme.typography.labelSmall, color = RoyalIndigo)
                    Text(q.prompt, style = MaterialTheme.typography.titleMedium)

                    q.options.forEachIndexed { optIdx, optText ->
                        val isChosen = selected == optIdx
                        val isCorrect = session.submitted && optIdx.toLong() == q.correctIndex
                        val isWrongChosen = session.submitted && isChosen && !isCorrect
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = !session.submitted) {
                                    vm.selectQuizAnswer(session.currentIndex, optIdx)
                                },
                            shape = RoundedCornerShape(14.dp),
                            color = when {
                                isCorrect -> SuccessSoft
                                isWrongChosen -> RedSoft
                                isChosen -> LavenderSurface
                                else -> MaterialTheme.colorScheme.surfaceVariant
                            }
                        ) {
                            Text(
                                text = "${('A' + optIdx)}. $optText",
                                modifier = Modifier.padding(14.dp),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (isChosen || isCorrect) FontWeight.SemiBold else FontWeight.Normal
                            )
                        }
                    }

                    if (session.submitted) {
                        Spacer(Modifier.height(6.dp))
                        Text("Explanation: ${q.explanation}", style = MaterialTheme.typography.bodySmall, color = RoyalIndigo)
                        if (selected?.toLong() != q.correctIndex) {
                            OutlinedButton(
                                onClick = {
                                    vm.saveMistakeFromQuestion(q, selected, session.subjectName, session.chapterTitle)
                                }
                            ) {
                                Text("Save to Personal Mistake Book")
                            }
                        }
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { vm.navigateQuizQuestion(session.currentIndex - 1) },
                    enabled = session.currentIndex > 0,
                    modifier = Modifier.weight(1f)
                ) { Text("Prev") }

                if (!session.submitted) {
                    OutlinedButton(
                        onClick = { vm.toggleQuizMarkForReview(session.currentIndex) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Flag, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Review")
                    }
                }

                if (session.currentIndex < session.questions.lastIndex) {
                    Button(
                        onClick = { vm.navigateQuizQuestion(session.currentIndex + 1) },
                        modifier = Modifier.weight(1f)
                    ) { Text("Next") }
                } else if (!session.submitted) {
                    Button(
                        onClick = { vm.submitActiveQuiz() },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen)
                    ) { Text("Submit") }
                } else {
                    Button(
                        onClick = { vm.closeActiveQuiz() },
                        modifier = Modifier.weight(1f)
                    ) { Text("Done") }
                }
            }
        }
    }
}

@Composable
private fun MistakeBookTab(vm: LearnViewModel) {
    val mistakesState by vm.mistakesState.collectAsStateWithLifecycle()
    val mistakes = (mistakesState as? UiState.Success)?.data.orEmpty()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (mistakes.isEmpty()) {
            item {
                Card(shape = VidyoraCardShape, colors = learnCardColors(), border = learnCardBorder()) {
                    Text(
                        "Your Mistake Book is clean! Whenever you miss a quiz question, save it here for targeted revision.",
                        modifier = Modifier.padding(18.dp),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        } else {
            items(mistakes, key = { it.id }) { m ->
                Card(shape = VidyoraCardShape, colors = learnCardColors(), border = learnCardBorder()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("${m.subjectName} • ${m.chapterTitle}", style = MaterialTheme.typography.labelSmall, color = RoyalIndigo)
                            Surface(shape = RoundedCornerShape(50), color = if (m.mastered) SuccessSoft else RedSoft) {
                                Text(
                                    if (m.mastered) "Mastered" else "Needs Review",
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (m.mastered) SuccessGreen else CrimsonRed
                                )
                            }
                        }
                        Text(m.question, style = MaterialTheme.typography.titleSmall)
                        Text("Your answer: ${m.studentAnswer}", style = MaterialTheme.typography.bodySmall, color = CrimsonRed)
                        Text("Correct: ${m.correctAnswer}", style = MaterialTheme.typography.bodySmall, color = SuccessGreen)
                        Text("Why: ${m.explanation}", style = MaterialTheme.typography.bodySmall)
                        OutlinedButton(onClick = { vm.toggleMistakeMastered(m) }) {
                            Text(if (m.mastered) "Mark for Review Again" else "Mark as Mastered")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FlashcardsTab(vm: LearnViewModel) {
    val cardsState by vm.flashcardsState.collectAsStateWithLifecycle()
    val isGenerating by vm.isGeneratingAiTool.collectAsStateWithLifecycle()
    val cards = (cardsState as? UiState.Success)?.data.orEmpty()

    var currentIndex by remember { mutableIntStateOf(0) }
    var flipped by remember { mutableStateOf(false) }
    var subject by remember { mutableStateOf("Physics") }
    var chapter by remember { mutableStateOf("Electrostatics") }
    var frontInput by remember { mutableStateOf("") }
    var backInput by remember { mutableStateOf("") }

    val safeCard = cards.getOrNull(currentIndex.coerceIn(0, (cards.size - 1).coerceAtLeast(0)))
    val rotation by animateFloatAsState(targetValue = if (flipped) 180f else 0f, label = "card_flip")

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (safeCard != null) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp)
                        .graphicsLayer {
                            rotationY = rotation
                            cameraDistance = 12f * density
                        }
                        .clickable { flipped = !flipped },
                    shape = VidyoraCardShape,
                    colors = CardDefaults.cardColors(
                        containerColor = if (rotation <= 90f) RoyalIndigo else MaterialTheme.colorScheme.surface
                    ),
                    border = learnCardBorder()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp)
                            .graphicsLayer {
                                if (rotation > 90f) rotationY = 180f
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                if (rotation <= 90f) "FRONT (Tap to flip)" else "ANSWER (Confidence ${safeCard.confidenceLevel}/5)",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (rotation <= 90f) PureWhite.copy(alpha = 0.8f) else RoyalIndigo
                            )
                            Spacer(Modifier.height(10.dp))
                            Text(
                                if (rotation <= 90f) safeCard.front else safeCard.back,
                                style = MaterialTheme.typography.titleMedium,
                                color = if (rotation <= 90f) PureWhite else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = {
                            vm.reviewFlashcard(safeCard, knewIt = false)
                            flipped = false
                            currentIndex = (currentIndex + 1) % cards.size
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("Need Practice") }
                    Button(
                        onClick = {
                            vm.reviewFlashcard(safeCard, knewIt = true)
                            flipped = false
                            currentIndex = (currentIndex + 1) % cards.size
                        },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen)
                    ) { Text("Know It!") }
                }
            }
        }

        // AI + Manual Flashcard Creator
        item {
            Card(shape = VidyoraCardShape, colors = learnCardColors(), border = learnCardBorder()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Style, contentDescription = null, tint = ElectricViolet)
                        Spacer(Modifier.width(8.dp))
                        Text("Create or Generate Flashcards", style = MaterialTheme.typography.titleMedium)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text("Subject") }, modifier = Modifier.weight(1f), singleLine = true)
                        OutlinedTextField(value = chapter, onValueChange = { chapter = it }, label = { Text("Chapter") }, modifier = Modifier.weight(1f), singleLine = true)
                    }
                    Button(
                        onClick = { vm.generateAiFlashcards(subject, chapter) },
                        enabled = !isGenerating,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalIndigo)
                    ) {
                        Text(if (isGenerating) "Generating via Gemini..." else "AI-Generate 4 Flashcards")
                    }
                    OutlinedTextField(value = frontInput, onValueChange = { frontInput = it }, label = { Text("Manual Front") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = backInput, onValueChange = { backInput = it }, label = { Text("Manual Back") }, modifier = Modifier.fillMaxWidth())
                    OutlinedButton(
                        onClick = {
                            vm.addManualFlashcard(subject, chapter, frontInput, backInput)
                            frontInput = ""
                            backInput = ""
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Save Manual Flashcard") }
                }
            }
        }
    }
}

@Composable
private fun BookmarksTab(vm: LearnViewModel) {
    val bookmarksState by vm.bookmarksState.collectAsStateWithLifecycle()
    val bookmarks = (bookmarksState as? UiState.Success)?.data.orEmpty()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (bookmarks.isEmpty()) {
            item {
                Card(shape = VidyoraCardShape, colors = learnCardColors(), border = learnCardBorder()) {
                    Text(
                        "No bookmarks yet. Save notes or Vidyora Genius AI explanations to revisit them quickly.",
                        modifier = Modifier.padding(18.dp),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        } else {
            items(bookmarks, key = { it.id }) { bm ->
                Card(shape = VidyoraCardShape, colors = learnCardColors(), border = learnCardBorder()) {
                    Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(bm.itemType.uppercase(), style = MaterialTheme.typography.labelSmall, color = RoyalIndigo)
                            Text(bm.title, style = MaterialTheme.typography.titleSmall)
                            Text(bm.subtitle, style = MaterialTheme.typography.bodySmall, maxLines = 3)
                        }
                        IconButton(onClick = { vm.removeBookmark(bm.id) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Remove bookmark")
                        }
                    }
                }
            }
        }
    }
}
