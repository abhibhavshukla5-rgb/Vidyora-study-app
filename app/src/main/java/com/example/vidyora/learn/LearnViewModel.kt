package com.example.vidyora.learn

import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.ai.TutorMode
import com.example.core.ai.VidyoraAiService
import com.example.core.data.StudentRepository
import com.example.core.firebase.AiConversationMessage
import com.example.core.firebase.AnnouncementItem
import com.example.core.firebase.BookmarkItem
import com.example.core.firebase.ChapterItem
import com.example.core.firebase.CommunityPostItem
import com.example.core.firebase.FlashcardItem
import com.example.core.firebase.MistakeItem
import com.example.core.firebase.PaymentRecord
import com.example.core.firebase.PlatformSetting
import com.example.core.firebase.QuizAttemptItem
import com.example.core.firebase.QuizQuestionItem
import com.example.core.firebase.QuizSetItem
import com.example.core.firebase.StudyNoteItem
import com.example.core.firebase.StudyPlanItem
import com.example.core.firebase.StudySessionItem
import com.example.core.firebase.SubjectItem
import com.example.core.firebase.SubscriptionPlan
import com.example.core.firebase.SubscriptionRecord
import com.example.core.firebase.SupportTicketItem
import com.example.core.firebase.UiState
import com.example.core.firebase.UserProfile
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "LearnViewModel"
private const val STOP_TIMEOUT_MS = 5000L

sealed interface AiStreamState {
    data object Idle : AiStreamState
    data object Loading : AiStreamState
    data class Streaming(val text: String) : AiStreamState
    data class Error(val message: String) : AiStreamState
}

data class ActiveQuizSession(
    val quizId: String,
    val title: String,
    val subjectName: String,
    val chapterTitle: String,
    val questions: List<QuizQuestionItem>,
    val currentIndex: Int = 0,
    val selectedAnswers: Map<Int, Int> = emptyMap(),
    val markedForReview: Set<Int> = emptySet(),
    val remainingSeconds: Int = 600,
    val submitted: Boolean = false
)

class LearnViewModel(
    private val repo: StudentRepository,
    private val aiService: VidyoraAiService,
    val currentUserId: String,
    val userEmail: String,
    val userDisplayName: String
) : ViewModel() {

    private fun <T> Flow<T>.toUiStateFlow(): StateFlow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                val root = fsError ?: error
                Log.w(TAG, "Stream error", root)
                emit(UiState.Error(root.message ?: "Unable to load data."))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val profileState: StateFlow<UiState<UserProfile?>> = repo.observeProfile(currentUserId).toUiStateFlow()
    val platformSettings: StateFlow<UiState<PlatformSetting?>> = repo.observePlatformSettings().toUiStateFlow()
    val plansState: StateFlow<UiState<List<SubscriptionPlan>>> = repo.observePlans().toUiStateFlow()
    val mySubscriptions: StateFlow<UiState<List<SubscriptionRecord>>> = repo.observeMySubscriptions(currentUserId).toUiStateFlow()
    val myPayments: StateFlow<UiState<List<PaymentRecord>>> = repo.observeMyPayments(currentUserId).toUiStateFlow()
    val subjectsState: StateFlow<UiState<List<SubjectItem>>> = repo.observePublishedSubjects().toUiStateFlow()
    val chaptersState: StateFlow<UiState<List<ChapterItem>>> = repo.observePublishedChapters().toUiStateFlow()
    val notesState: StateFlow<UiState<List<StudyNoteItem>>> = repo.observePublishedNotes().toUiStateFlow()
    val quizzesState: StateFlow<UiState<List<QuizSetItem>>> = repo.observePublishedQuizzes().toUiStateFlow()
    val announcementsState: StateFlow<UiState<List<AnnouncementItem>>> = repo.observeAnnouncements().toUiStateFlow()
    val quizAttemptsState: StateFlow<UiState<List<QuizAttemptItem>>> = repo.observeQuizAttempts(currentUserId).toUiStateFlow()
    val mistakesState: StateFlow<UiState<List<MistakeItem>>> = repo.observeMistakes(currentUserId).toUiStateFlow()
    val flashcardsState: StateFlow<UiState<List<FlashcardItem>>> = repo.observeFlashcards(currentUserId).toUiStateFlow()
    val studyPlansState: StateFlow<UiState<List<StudyPlanItem>>> = repo.observeStudyPlans(currentUserId).toUiStateFlow()
    val studySessionsState: StateFlow<UiState<List<StudySessionItem>>> = repo.observeStudySessions(currentUserId).toUiStateFlow()
    val aiMessagesState: StateFlow<UiState<List<AiConversationMessage>>> = repo.observeAiMessages(currentUserId).toUiStateFlow()
    val bookmarksState: StateFlow<UiState<List<BookmarkItem>>> = repo.observeBookmarks(currentUserId).toUiStateFlow()
    val communityPostsState: StateFlow<UiState<List<CommunityPostItem>>> = repo.observeCommunityPosts().toUiStateFlow()
    val ticketsState: StateFlow<UiState<List<SupportTicketItem>>> = repo.observeMyTickets(currentUserId).toUiStateFlow()

    private val _aiStreamState = MutableStateFlow<AiStreamState>(AiStreamState.Idle)
    val aiStreamState: StateFlow<AiStreamState> = _aiStreamState.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _activeQuiz = MutableStateFlow<ActiveQuizSession?>(null)
    val activeQuiz: StateFlow<ActiveQuizSession?> = _activeQuiz.asStateFlow()

    private val _isGeneratingAiTool = MutableStateFlow(false)
    val isGeneratingAiTool: StateFlow<Boolean> = _isGeneratingAiTool.asStateFlow()

    private val _focusRemainingSeconds = MutableStateFlow(25 * 60)
    val focusRemainingSeconds: StateFlow<Int> = _focusRemainingSeconds.asStateFlow()

    private val _focusTotalSeconds = MutableStateFlow(25 * 60)
    val focusTotalSeconds: StateFlow<Int> = _focusTotalSeconds.asStateFlow()

    private val _isFocusRunning = MutableStateFlow(false)
    val isFocusRunning: StateFlow<Boolean> = _isFocusRunning.asStateFlow()

    private var quizTimerJob: Job? = null
    private var focusTimerJob: Job? = null

    fun clearBanner() {
        _statusBanner.value = null
    }

    fun activePlanCode(): String {
        val subs = (mySubscriptions.value as? UiState.Success)?.data.orEmpty()
        return subs.firstOrNull { it.status == "active" }?.planId ?: "none"
    }

    fun dailyAiQuotaLimit(): Long {
        val settings = (platformSettings.value as? UiState.Success)?.data
        return when (activePlanCode()) {
            "premium" -> settings?.premiumDailyAiQuota ?: 250L
            "pro" -> settings?.proDailyAiQuota ?: 75L
            "free" -> settings?.freeDailyAiQuota ?: 10L
            else -> settings?.freeDailyAiQuota ?: 10L
        }
    }

    fun saveStudentProfile(
        fullName: String,
        studentClass: String,
        board: String,
        subjects: List<String>,
        learningPreference: String,
        dailyGoalMinutes: Long,
        communityOptIn: Boolean,
        notificationsEnabled: Boolean
    ) {
        viewModelScope.launch {
            val existing = (profileState.value as? UiState.Success)?.data
            val res = repo.saveProfile(
                fullName = fullName,
                email = userEmail,
                studentClass = studentClass,
                board = board,
                subjects = subjects,
                learningPreference = learningPreference,
                dailyGoalMinutes = dailyGoalMinutes,
                communityOptIn = communityOptIn,
                notificationsEnabled = notificationsEnabled,
                existingProfile = existing
            )
            _statusBanner.value = if (res.isSuccess) "Profile saved!" else "Could not save profile: ${res.exceptionOrNull()?.localizedMessage}"
        }
    }

    fun enrollFreePlan() {
        viewModelScope.launch {
            val res = repo.enrollFreePlan(userEmail)
            _statusBanner.value = if (res.isSuccess) {
                "Enrolled in Vidyora FREE plan!"
            } else {
                "Enrollment failed: ${res.exceptionOrNull()?.localizedMessage}"
            }
        }
    }

    fun cancelSubscription(subId: String) {
        viewModelScope.launch {
            val res = repo.cancelSubscription(subId)
            _statusBanner.value = if (res.isSuccess) "Subscription cancelled." else "Failed: ${res.exceptionOrNull()?.localizedMessage}"
        }
    }

    fun initiateRazorpayTestCheckout(plan: SubscriptionPlan) {
        viewModelScope.launch {
            val res = repo.createRazorpayTestOrder(userEmail, plan.planCode, plan.priceInr)
            _statusBanner.value = if (res.isSuccess) {
                "Razorpay Test Order ${res.getOrNull()} created (Pending Verification). Paid entitlements activate only after backend/owner verification."
            } else {
                "Checkout order failed: ${res.exceptionOrNull()?.localizedMessage}"
            }
        }
    }

    fun askAiTutor(
        question: String,
        mode: TutorMode,
        subjectName: String,
        attachedImage: Bitmap? = null
    ) {
        val trimmed = question.trim()
        if (trimmed.isBlank()) return
        val history = (aiMessagesState.value as? UiState.Success)?.data.orEmpty()
        val userMessageCount = history.count { it.role == "user" }
        val quota = dailyAiQuotaLimit()
        if (userMessageCount >= quota) {
            _aiStreamState.value = AiStreamState.Error(
                "Daily AI quota ($quota requests) reached for your current plan. Upgrade or check back tomorrow."
            )
            return
        }

        val profile = (profileState.value as? UiState.Success)?.data
        viewModelScope.launch {
            _aiStreamState.value = AiStreamState.Loading
            repo.saveAiMessage("user", mode.label, subjectName, trimmed)
            try {
                var latestText = ""
                aiService.streamTutorResponse(
                    question = trimmed,
                    mode = mode,
                    subjectName = subjectName,
                    profile = profile,
                    recentHistory = history,
                    attachedImage = attachedImage
                ).collect { streamed ->
                    latestText = streamed
                    _aiStreamState.value = AiStreamState.Streaming(streamed)
                }
                if (latestText.isNotBlank()) {
                    repo.saveAiMessage("model", mode.label, subjectName, latestText)
                    _aiStreamState.value = AiStreamState.Idle
                } else {
                    _aiStreamState.value = AiStreamState.Error("AI returned an empty response.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI tutor timed out", e)
                _aiStreamState.value = AiStreamState.Error("Request timed out. Please retry with a shorter question.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI tutor failed", e)
                _aiStreamState.value = AiStreamState.Error(e.localizedMessage ?: "AI tutor error.")
            }
        }
    }

    fun bookmarkNote(note: StudyNoteItem) {
        viewModelScope.launch {
            val res = repo.addBookmark("note", note.id, note.topicTitle, "${note.subjectName} • ${note.chapterTitle}")
            _statusBanner.value = if (res.isSuccess) "Note bookmarked!" else "Bookmark failed."
        }
    }

    fun bookmarkAiAnswer(msg: AiConversationMessage) {
        viewModelScope.launch {
            val res = repo.addBookmark("ai_answer", msg.id.ifBlank { msg.text.take(24) }, "${msg.subjectName} • ${msg.mode}", msg.text.take(200))
            _statusBanner.value = if (res.isSuccess) "AI answer saved to Bookmarks!" else "Could not save bookmark."
        }
    }

    fun removeBookmark(id: String) {
        viewModelScope.launch { repo.removeBookmark(id) }
    }

    fun markChapterCompleted() {
        viewModelScope.launch {
            val res = repo.incrementCompletedChapters()
            _statusBanner.value = if (res.isSuccess) "Chapter marked completed!" else "Could not update progress."
        }
    }

    fun startQuiz(quiz: QuizSetItem) {
        val qs = quiz.parsedQuestions()
        if (qs.isEmpty()) {
            _statusBanner.value = "Quiz has no questions yet."
            return
        }
        val seconds = (quiz.durationMinutes * 60).toInt().coerceAtLeast(60)
        _activeQuiz.value = ActiveQuizSession(
            quizId = quiz.id,
            title = quiz.title,
            subjectName = quiz.subjectName,
            chapterTitle = quiz.chapterTitle,
            questions = qs,
            remainingSeconds = seconds
        )
        startQuizTimer()
    }

    fun generateAiQuizAndStart(subject: String, chapter: String) {
        val profile = (profileState.value as? UiState.Success)?.data
        viewModelScope.launch {
            _isGeneratingAiTool.value = true
            try {
                val qs = aiService.generateQuizQuestions(
                    subject = subject,
                    chapter = chapter,
                    studentClass = profile?.studentClass ?: "Class 12",
                    board = profile?.board ?: "CBSE",
                    count = 5
                )
                _activeQuiz.value = ActiveQuizSession(
                    quizId = "ai_quiz_${System.currentTimeMillis()}",
                    title = "AI Practice: $chapter",
                    subjectName = subject,
                    chapterTitle = chapter,
                    questions = qs,
                    remainingSeconds = 5 * 60
                )
                startQuizTimer()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _statusBanner.value = "AI quiz generation failed: ${e.localizedMessage}"
            } finally {
                _isGeneratingAiTool.value = false
            }
        }
    }

    private fun startQuizTimer() {
        quizTimerJob?.cancel()
        quizTimerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                val current = _activeQuiz.value ?: break
                if (current.submitted) break
                if (current.remainingSeconds <= 1) {
                    submitActiveQuiz()
                    break
                } else {
                    _activeQuiz.value = current.copy(remainingSeconds = current.remainingSeconds - 1)
                }
            }
        }
    }

    fun selectQuizAnswer(questionIndex: Int, optionIndex: Int) {
        val current = _activeQuiz.value ?: return
        if (current.submitted) return
        _activeQuiz.value = current.copy(
            selectedAnswers = current.selectedAnswers + (questionIndex to optionIndex)
        )
    }

    fun navigateQuizQuestion(index: Int) {
        val current = _activeQuiz.value ?: return
        _activeQuiz.value = current.copy(currentIndex = index.coerceIn(0, current.questions.lastIndex))
    }

    fun toggleQuizMarkForReview(index: Int) {
        val current = _activeQuiz.value ?: return
        val next = if (index in current.markedForReview) current.markedForReview - index else current.markedForReview + index
        _activeQuiz.value = current.copy(markedForReview = next)
    }

    fun submitActiveQuiz() {
        val current = _activeQuiz.value ?: return
        if (current.submitted) return
        quizTimerJob?.cancel()
        _activeQuiz.value = current.copy(submitted = true)

        var score = 0L
        current.questions.forEachIndexed { idx, q ->
            if (current.selectedAnswers[idx]?.toLong() == q.correctIndex) score++
        }
        viewModelScope.launch {
            repo.recordQuizAttempt(
                quizId = current.quizId,
                quizTitle = current.title,
                subjectName = current.subjectName,
                chapterTitle = current.chapterTitle,
                score = score,
                totalQuestions = current.questions.size.toLong(),
                timeSpentSeconds = 120L
            )
        }
    }

    fun closeActiveQuiz() {
        quizTimerJob?.cancel()
        _activeQuiz.value = null
    }

    fun saveMistakeFromQuestion(
        question: QuizQuestionItem,
        selectedOptionIdx: Int?,
        subjectName: String,
        chapterTitle: String
    ) {
        val studentAns = selectedOptionIdx?.let { question.options.getOrNull(it) } ?: "Not Answered"
        val correctAns = question.options.getOrNull(question.correctIndex.toInt()) ?: ""
        viewModelScope.launch {
            val res = repo.saveMistake(
                question = question.prompt,
                studentAnswer = studentAns,
                correctAnswer = correctAns,
                explanation = question.explanation,
                subjectName = subjectName,
                chapterTitle = chapterTitle
            )
            _statusBanner.value = if (res.isSuccess) "Saved to Personal Mistake Book!" else "Save failed."
        }
    }

    fun toggleMistakeMastered(item: MistakeItem) {
        viewModelScope.launch { repo.markMistakeMastered(item.id, !item.mastered) }
    }

    fun addManualFlashcard(subject: String, chapter: String, front: String, back: String) {
        if (front.isBlank() || back.isBlank()) return
        viewModelScope.launch {
            val res = repo.saveFlashcard(subject, chapter, front.trim(), back.trim(), "manual")
            _statusBanner.value = if (res.isSuccess) "Flashcard created!" else "Failed to create flashcard."
        }
    }

    fun generateAiFlashcards(subject: String, chapter: String) {
        val profile = (profileState.value as? UiState.Success)?.data
        viewModelScope.launch {
            _isGeneratingAiTool.value = true
            try {
                val cards = aiService.generateFlashcards(subject, chapter, profile?.studentClass ?: "Class 12", 4)
                cards.forEach { card ->
                    repo.saveFlashcard(subject, chapter, card.front, card.back, "ai")
                }
                _statusBanner.value = "Generated ${cards.size} AI flashcards!"
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _statusBanner.value = "Flashcard generation failed: ${e.localizedMessage}"
            } finally {
                _isGeneratingAiTool.value = false
            }
        }
    }

    fun reviewFlashcard(card: FlashcardItem, knewIt: Boolean) {
        viewModelScope.launch { repo.reviewFlashcard(card, knewIt) }
    }

    fun addManualStudySlot(dayLabel: String, timeSlot: String, subject: String, taskTitle: String, durationMinutes: Long) {
        if (taskTitle.isBlank()) return
        viewModelScope.launch {
            val res = repo.addStudyPlanSlot(dayLabel, timeSlot, subject, taskTitle.trim(), "study", durationMinutes, false)
            _statusBanner.value = if (res.isSuccess) "Study slot added!" else "Could not add slot."
        }
    }

    fun generateAiStudySchedule(dailyHours: Int, examDate: String, preferredTime: String, weakSubjects: List<String>) {
        val profile = (profileState.value as? UiState.Success)?.data
        val subjects = profile?.subjects?.ifEmpty { listOf("Physics", "Mathematics", "Chemistry") }
            ?: listOf("Physics", "Mathematics", "Chemistry")
        viewModelScope.launch {
            _isGeneratingAiTool.value = true
            try {
                val slots = aiService.generateStudySchedule(
                    studentClass = profile?.studentClass ?: "Class 12",
                    board = profile?.board ?: "CBSE",
                    subjects = subjects,
                    weakSubjects = weakSubjects,
                    dailyHours = dailyHours,
                    examDateLabel = examDate,
                    preferredTime = preferredTime
                )
                slots.forEach { s ->
                    repo.addStudyPlanSlot(s.dayLabel, s.timeSlot, s.subjectName, s.taskTitle, s.sessionType, s.durationMinutes, true)
                }
                _statusBanner.value = "AI Study Schedule added (${slots.size} sessions)!"
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _statusBanner.value = "Schedule generation failed: ${e.localizedMessage}"
            } finally {
                _isGeneratingAiTool.value = false
            }
        }
    }

    fun toggleStudyPlanDone(item: StudyPlanItem) {
        viewModelScope.launch { repo.toggleStudyPlanCompleted(item.id, !item.completed) }
    }

    fun setFocusPresetMinutes(minutes: Int) {
        focusTimerJob?.cancel()
        _isFocusRunning.value = false
        val secs = minutes * 60
        _focusTotalSeconds.value = secs
        _focusRemainingSeconds.value = secs
    }

    fun toggleFocusTimer(subjectName: String) {
        if (_isFocusRunning.value) {
            focusTimerJob?.cancel()
            _isFocusRunning.value = false
        } else {
            _isFocusRunning.value = true
            focusTimerJob = viewModelScope.launch {
                while (_focusRemainingSeconds.value > 0 && _isFocusRunning.value) {
                    delay(1000L)
                    _focusRemainingSeconds.value = (_focusRemainingSeconds.value - 1).coerceAtLeast(0)
                }
                if (_focusRemainingSeconds.value == 0) {
                    _isFocusRunning.value = false
                    val mins = (_focusTotalSeconds.value / 60L).coerceAtLeast(1L)
                    repo.logStudySession(subjectName, mins, "Pomodoro Focus")
                    _statusBanner.value = "Focus session logged (+$mins min)!"
                    _focusRemainingSeconds.value = _focusTotalSeconds.value
                }
            }
        }
    }

    fun logQuickStudySession(subjectName: String, minutes: Long) {
        viewModelScope.launch {
            val res = repo.logStudySession(subjectName, minutes, "Manual Study")
            _statusBanner.value = if (res.isSuccess) "Logged $minutes min of $subjectName!" else "Failed to log study time."
        }
    }

    fun createCommunityPost(subject: String, chapter: String, title: String, body: String) {
        val profile = (profileState.value as? UiState.Success)?.data
        val firstName = (profile?.fullName ?: userDisplayName).trim().split(" ").firstOrNull().orEmpty().ifBlank { "Student" }
        val handle = "$firstName • ${profile?.studentClass ?: "Learner"}"
        viewModelScope.launch {
            val res = repo.createCommunityPost(handle, subject, chapter, title.trim(), body.trim())
            _statusBanner.value = if (res.isSuccess) "Posted to Vidyora Circle!" else "Post failed."
        }
    }

    fun upvotePost(post: CommunityPostItem) {
        viewModelScope.launch { repo.upvoteCommunityPost(post) }
    }

    fun reportPost(post: CommunityPostItem) {
        viewModelScope.launch {
            val res = repo.reportCommunityPost(post)
            _statusBanner.value = if (res.isSuccess) "Post reported for moderation review." else "Report failed."
        }
    }

    fun submitTicket(category: String, subject: String, message: String, requestDeletion: Boolean = false) {
        viewModelScope.launch {
            val res = repo.submitSupportTicket(userEmail, category, subject, message, requestDeletion)
            _statusBanner.value = if (res.isSuccess) {
                if (requestDeletion) "Account deletion request submitted to Owner." else "Ticket submitted!"
            } else {
                "Submission failed: ${res.exceptionOrNull()?.localizedMessage}"
            }
        }
    }
}
