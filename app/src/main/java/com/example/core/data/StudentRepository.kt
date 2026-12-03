package com.example.core.data

import com.example.core.firebase.AiConversationMessage
import com.example.core.firebase.AnnouncementItem
import com.example.core.firebase.BookmarkItem
import com.example.core.firebase.ChapterItem
import com.example.core.firebase.CommunityPostItem
import com.example.core.firebase.FlashcardItem
import com.example.core.firebase.MistakeItem
import com.example.core.firebase.OperationType
import com.example.core.firebase.PaymentRecord
import com.example.core.firebase.PlatformSetting
import com.example.core.firebase.QuizAttemptItem
import com.example.core.firebase.QuizSetItem
import com.example.core.firebase.StudyNoteItem
import com.example.core.firebase.StudyPlanItem
import com.example.core.firebase.StudySessionItem
import com.example.core.firebase.SubjectItem
import com.example.core.firebase.SubscriptionPlan
import com.example.core.firebase.SubscriptionRecord
import com.example.core.firebase.SupportTicketItem
import com.example.core.firebase.UserProfile
import com.example.core.firebase.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class StudentRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("Google Sign-In required.")

    private fun <T> safeSnapshotFlow(path: String, upstream: Flow<T>): Flow<T> = flow {
        val uid = requireUserId()
        emitAll(
            upstream.catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                val toLog = fsError ?: (error as? Exception)
                if (toLog != null && auth.currentUser?.uid == uid) {
                    handleFirestoreError(toLog, OperationType.LIST, path)
                }
                throw error
            }
        )
    }

    fun observePlatformSettings(): Flow<PlatformSetting?> = safeSnapshotFlow(
        "platformSettings/global",
        db.collection("platformSettings").document("global")
            .snapshots()
            .map { it.toObject(PlatformSetting::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
    )

    fun observePlans(): Flow<List<SubscriptionPlan>> = safeSnapshotFlow(
        "plans",
        db.collection("plans").snapshots()
            .map { snap ->
                snap.toObjects(SubscriptionPlan::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.priceInr }
            }
    )

    fun observeProfile(userId: String): Flow<UserProfile?> = safeSnapshotFlow(
        "users/$userId",
        db.collection("users").document(userId).snapshots()
            .map { it.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
    )

    fun observeMySubscriptions(userId: String): Flow<List<SubscriptionRecord>> = safeSnapshotFlow(
        "subscriptions",
        db.collection("subscriptions")
            .whereEqualTo("userId", userId)
            .snapshots()
            .map { snap -> snap.toObjects(SubscriptionRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
    )

    fun observeMyPayments(userId: String): Flow<List<PaymentRecord>> = safeSnapshotFlow(
        "payments",
        db.collection("payments")
            .whereEqualTo("userId", userId)
            .snapshots()
            .map { snap -> snap.toObjects(PaymentRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
    )

    fun observePublishedSubjects(): Flow<List<SubjectItem>> = safeSnapshotFlow(
        "subjects",
        db.collection("subjects")
            .whereEqualTo("published", true)
            .snapshots()
            .map { snap -> snap.toObjects(SubjectItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
    )

    fun observePublishedChapters(): Flow<List<ChapterItem>> = safeSnapshotFlow(
        "chapters",
        db.collection("chapters")
            .whereEqualTo("published", true)
            .snapshots()
            .map { snap ->
                snap.toObjects(ChapterItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.orderIndex }
            }
    )

    fun observePublishedNotes(): Flow<List<StudyNoteItem>> = safeSnapshotFlow(
        "notes",
        db.collection("notes")
            .whereEqualTo("published", true)
            .snapshots()
            .map { snap -> snap.toObjects(StudyNoteItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
    )

    fun observePublishedQuizzes(): Flow<List<QuizSetItem>> = safeSnapshotFlow(
        "quizzes",
        db.collection("quizzes")
            .whereEqualTo("published", true)
            .snapshots()
            .map { snap -> snap.toObjects(QuizSetItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
    )

    fun observeAnnouncements(): Flow<List<AnnouncementItem>> = safeSnapshotFlow(
        "announcements",
        db.collection("announcements")
            .whereEqualTo("active", true)
            .snapshots()
            .map { snap -> snap.toObjects(AnnouncementItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
    )

    fun observeQuizAttempts(userId: String): Flow<List<QuizAttemptItem>> = safeSnapshotFlow(
        "users/$userId/quizAttempts",
        db.collection("users").document(userId).collection("quizAttempts")
            .snapshots()
            .map { snap -> snap.toObjects(QuizAttemptItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
    )

    fun observeMistakes(userId: String): Flow<List<MistakeItem>> = safeSnapshotFlow(
        "users/$userId/mistakeBook",
        db.collection("users").document(userId).collection("mistakeBook")
            .snapshots()
            .map { snap -> snap.toObjects(MistakeItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
    )

    fun observeFlashcards(userId: String): Flow<List<FlashcardItem>> = safeSnapshotFlow(
        "users/$userId/flashcards",
        db.collection("users").document(userId).collection("flashcards")
            .snapshots()
            .map { snap -> snap.toObjects(FlashcardItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
    )

    fun observeStudyPlans(userId: String): Flow<List<StudyPlanItem>> = safeSnapshotFlow(
        "users/$userId/studyPlans",
        db.collection("users").document(userId).collection("studyPlans")
            .snapshots()
            .map { snap -> snap.toObjects(StudyPlanItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
    )

    fun observeStudySessions(userId: String): Flow<List<StudySessionItem>> = safeSnapshotFlow(
        "users/$userId/studySessions",
        db.collection("users").document(userId).collection("studySessions")
            .snapshots()
            .map { snap -> snap.toObjects(StudySessionItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
    )

    fun observeAiMessages(userId: String): Flow<List<AiConversationMessage>> = safeSnapshotFlow(
        "users/$userId/aiConversations",
        db.collection("users").document(userId).collection("aiConversations")
            .snapshots()
            .map { snap ->
                snap.toObjects(AiConversationMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.createdAt?.toDate()?.time ?: Long.MAX_VALUE }
            }
    )

    fun observeBookmarks(userId: String): Flow<List<BookmarkItem>> = safeSnapshotFlow(
        "users/$userId/bookmarks",
        db.collection("users").document(userId).collection("bookmarks")
            .snapshots()
            .map { snap -> snap.toObjects(BookmarkItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
    )

    fun observeCommunityPosts(): Flow<List<CommunityPostItem>> = safeSnapshotFlow(
        "communityPosts",
        db.collection("communityPosts")
            .whereEqualTo("hidden", false)
            .snapshots()
            .map { snap -> snap.toObjects(CommunityPostItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
    )

    fun observeMyTickets(userId: String): Flow<List<SupportTicketItem>> = safeSnapshotFlow(
        "supportTickets",
        db.collection("supportTickets")
            .whereEqualTo("userId", userId)
            .snapshots()
            .map { snap -> snap.toObjects(SupportTicketItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
    )

    suspend fun saveProfile(
        fullName: String,
        email: String,
        studentClass: String,
        board: String,
        subjects: List<String>,
        learningPreference: String,
        dailyGoalMinutes: Long,
        communityOptIn: Boolean,
        notificationsEnabled: Boolean,
        existingProfile: UserProfile?
    ): Result<Unit> = runCatchingWrite("users/${auth.currentUser?.uid}") {
        val uid = requireUserId()
        val ref = db.collection("users").document(uid)
        val cleanSubjects = subjects.map { it.trim() }.filter { it.isNotBlank() }.take(20)
        if (existingProfile == null) {
            val payload = mapOf(
                "userId" to uid,
                "fullName" to fullName.trim().ifBlank { "Student" }.take(100),
                "email" to email.trim().ifBlank { "student@vidyora.ai" }.take(200),
                "studentClass" to studentClass.trim().ifBlank { "Class 12" }.take(50),
                "board" to board.trim().ifBlank { "CBSE" }.take(50),
                "subjects" to cleanSubjects,
                "learningPreference" to learningPreference.take(120),
                "role" to "student",
                "accountStatus" to "active",
                "dailyGoalMinutes" to dailyGoalMinutes.coerceIn(5L, 720L),
                "streakCount" to 1L,
                "totalStudyMinutes" to 0L,
                "completedChaptersCount" to 0L,
                "communityOptIn" to communityOptIn,
                "notificationsEnabled" to notificationsEnabled,
                "deletionRequested" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
        } else {
            ref.update(
                mapOf(
                    "fullName" to fullName.trim().ifBlank { "Student" }.take(100),
                    "studentClass" to studentClass.trim().ifBlank { "Class 12" }.take(50),
                    "board" to board.trim().ifBlank { "CBSE" }.take(50),
                    "subjects" to cleanSubjects,
                    "learningPreference" to learningPreference.take(120),
                    "dailyGoalMinutes" to dailyGoalMinutes.coerceIn(5L, 720L),
                    "communityOptIn" to communityOptIn,
                    "notificationsEnabled" to notificationsEnabled,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    suspend fun enrollFreePlan(email: String): Result<Unit> = runCatchingWrite("subscriptions") {
        val uid = requireUserId()
        val subId = "sub_${uid}_free"
        db.collection("subscriptions").document(subId).set(
            mapOf(
                "userId" to uid,
                "userEmail" to email.ifBlank { "student@vidyora.ai" },
                "planId" to "free",
                "status" to "active",
                "amountInr" to 0L,
                "billingPeriod" to "monthly",
                "autoRenew" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun cancelSubscription(subId: String): Result<Unit> = runCatchingWrite("subscriptions/$subId") {
        requireUserId()
        db.collection("subscriptions").document(subId).update(
            mapOf(
                "status" to "cancelled",
                "autoRenew" to false,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun createRazorpayTestOrder(
        email: String,
        planId: String,
        amountInr: Long
    ): Result<String> = runCatchingWrite("payments") {
        val uid = requireUserId()
        val docRef = db.collection("payments").document()
        val orderRef = "order_rzp_test_${docRef.id.take(8)}"
        docRef.set(
            mapOf(
                "userId" to uid,
                "userEmail" to email.ifBlank { "student@vidyora.ai" },
                "planId" to planId,
                "orderRef" to orderRef,
                "amountInr" to amountInr.coerceAtLeast(0L),
                "status" to "pending_verification",
                "settlementStatus" to "not_settled",
                "mode" to "test",
                "notes" to "Razorpay test-mode checkout order created; awaiting backend/owner verification.",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        orderRef
    }

    suspend fun recordQuizAttempt(
        quizId: String,
        quizTitle: String,
        subjectName: String,
        chapterTitle: String,
        score: Long,
        totalQuestions: Long,
        timeSpentSeconds: Long
    ): Result<Unit> = runCatchingWrite("users/${auth.currentUser?.uid}/quizAttempts") {
        val uid = requireUserId()
        db.collection("users").document(uid).collection("quizAttempts").document().set(
            mapOf(
                "userId" to uid,
                "quizId" to quizId.take(128),
                "quizTitle" to quizTitle.take(160),
                "subjectName" to subjectName.take(80),
                "chapterTitle" to chapterTitle.take(160),
                "score" to score.coerceAtLeast(0L),
                "totalQuestions" to totalQuestions.coerceAtLeast(1L),
                "timeSpentSeconds" to timeSpentSeconds.coerceAtLeast(0L),
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun saveMistake(
        question: String,
        studentAnswer: String,
        correctAnswer: String,
        explanation: String,
        subjectName: String,
        chapterTitle: String
    ): Result<Unit> = runCatchingWrite("users/${auth.currentUser?.uid}/mistakeBook") {
        val uid = requireUserId()
        db.collection("users").document(uid).collection("mistakeBook").document().set(
            mapOf(
                "userId" to uid,
                "question" to question.take(1000),
                "studentAnswer" to studentAnswer.ifBlank { "Skipped" }.take(400),
                "correctAnswer" to correctAnswer.take(400),
                "explanation" to explanation.ifBlank { "Review chapter notes for full derivation." }.take(2000),
                "subjectName" to subjectName.take(80),
                "chapterTitle" to chapterTitle.take(160),
                "mistakeCount" to 1L,
                "mastered" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun markMistakeMastered(mistakeId: String, mastered: Boolean): Result<Unit> =
        runCatchingWrite("users/${auth.currentUser?.uid}/mistakeBook/$mistakeId") {
            val uid = requireUserId()
            db.collection("users").document(uid).collection("mistakeBook").document(mistakeId).update(
                mapOf("mastered" to mastered, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
        }

    suspend fun saveFlashcard(
        subjectName: String,
        chapterTitle: String,
        front: String,
        back: String,
        source: String
    ): Result<Unit> = runCatchingWrite("users/${auth.currentUser?.uid}/flashcards") {
        val uid = requireUserId()
        db.collection("users").document(uid).collection("flashcards").document().set(
            mapOf(
                "userId" to uid,
                "subjectName" to subjectName.take(80),
                "chapterTitle" to chapterTitle.take(160),
                "front" to front.take(800),
                "back" to back.take(1500),
                "source" to if (source == "ai") "ai" else "manual",
                "confidenceLevel" to 1L,
                "reviewCount" to 0L,
                "nextReviewEpochMs" to System.currentTimeMillis(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun reviewFlashcard(card: FlashcardItem, knewIt: Boolean): Result<Unit> =
        runCatchingWrite("users/${auth.currentUser?.uid}/flashcards/${card.id}") {
            val uid = requireUserId()
            val newConfidence = if (knewIt) (card.confidenceLevel + 1).coerceAtMost(5L) else 1L
            val intervalHours = when (newConfidence) {
                1L -> 4L
                2L -> 24L
                3L -> 72L
                4L -> 168L
                else -> 336L
            }
            val nextMs = System.currentTimeMillis() + intervalHours * 3_600_000L
            db.collection("users").document(uid).collection("flashcards").document(card.id).update(
                mapOf(
                    "confidenceLevel" to newConfidence,
                    "reviewCount" to card.reviewCount + 1L,
                    "nextReviewEpochMs" to nextMs,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    suspend fun addStudyPlanSlot(
        dayLabel: String,
        timeSlot: String,
        subjectName: String,
        taskTitle: String,
        sessionType: String,
        durationMinutes: Long,
        generatedByAi: Boolean
    ): Result<Unit> = runCatchingWrite("users/${auth.currentUser?.uid}/studyPlans") {
        val uid = requireUserId()
        db.collection("users").document(uid).collection("studyPlans").document().set(
            mapOf(
                "userId" to uid,
                "dayLabel" to dayLabel.take(40),
                "timeSlot" to timeSlot.take(50),
                "subjectName" to subjectName.take(80),
                "taskTitle" to taskTitle.take(200),
                "sessionType" to sessionType,
                "durationMinutes" to durationMinutes.coerceIn(5L, 480L),
                "completed" to false,
                "generatedByAi" to generatedByAi,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun toggleStudyPlanCompleted(planId: String, completed: Boolean): Result<Unit> =
        runCatchingWrite("users/${auth.currentUser?.uid}/studyPlans/$planId") {
            val uid = requireUserId()
            db.collection("users").document(uid).collection("studyPlans").document(planId).update(
                mapOf("completed" to completed, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
        }

    suspend fun logStudySession(subjectName: String, durationMinutes: Long, mode: String): Result<Unit> =
        runCatchingWrite("users/${auth.currentUser?.uid}/studySessions") {
            val uid = requireUserId()
            val mins = durationMinutes.coerceIn(1L, 480L)
            db.collection("users").document(uid).collection("studySessions").document().set(
                mapOf(
                    "userId" to uid,
                    "subjectName" to subjectName.take(80),
                    "durationMinutes" to mins,
                    "mode" to mode.take(50),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            db.collection("users").document(uid).update(
                mapOf(
                    "totalStudyMinutes" to FieldValue.increment(mins),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    suspend fun incrementCompletedChapters(): Result<Unit> =
        runCatchingWrite("users/${auth.currentUser?.uid}") {
            val uid = requireUserId()
            db.collection("users").document(uid).update(
                mapOf(
                    "completedChaptersCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    suspend fun saveAiMessage(
        role: String,
        mode: String,
        subjectName: String,
        text: String
    ): Result<Unit> = runCatchingWrite("users/${auth.currentUser?.uid}/aiConversations") {
        val uid = requireUserId()
        db.collection("users").document(uid).collection("aiConversations").document().set(
            mapOf(
                "userId" to uid,
                "role" to role,
                "mode" to mode.take(80),
                "subjectName" to subjectName.take(80),
                "text" to text.take(16000),
                "bookmarked" to false,
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun addBookmark(itemType: String, refId: String, title: String, subtitle: String): Result<Unit> =
        runCatchingWrite("users/${auth.currentUser?.uid}/bookmarks") {
            val uid = requireUserId()
            val docId = "${itemType}_${refId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")}".take(120)
            db.collection("users").document(uid).collection("bookmarks").document(docId).set(
                mapOf(
                    "userId" to uid,
                    "itemType" to itemType,
                    "refId" to refId.take(128),
                    "title" to title.take(160),
                    "subtitle" to subtitle.take(500),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    suspend fun removeBookmark(bookmarkId: String): Result<Unit> =
        runCatchingWrite("users/${auth.currentUser?.uid}/bookmarks/$bookmarkId") {
            val uid = requireUserId()
            db.collection("users").document(uid).collection("bookmarks").document(bookmarkId).delete().await()
        }

    suspend fun createCommunityPost(
        authorHandle: String,
        subjectName: String,
        chapterTitle: String,
        title: String,
        body: String
    ): Result<Unit> = runCatchingWrite("communityPosts") {
        val uid = requireUserId()
        db.collection("communityPosts").document().set(
            mapOf(
                "authorId" to uid,
                "authorHandle" to authorHandle.take(60),
                "subjectName" to subjectName.take(80),
                "chapterTitle" to chapterTitle.take(160),
                "title" to title.take(160),
                "body" to body.take(2500),
                "upvotes" to 0L,
                "reportCount" to 0L,
                "hidden" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun upvoteCommunityPost(post: CommunityPostItem): Result<Unit> =
        runCatchingWrite("communityPosts/${post.id}") {
            requireUserId()
            db.collection("communityPosts").document(post.id).update(
                mapOf(
                    "upvotes" to post.upvotes + 1L,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    suspend fun reportCommunityPost(post: CommunityPostItem): Result<Unit> =
        runCatchingWrite("communityPosts/${post.id}") {
            requireUserId()
            db.collection("communityPosts").document(post.id).update(
                mapOf(
                    "reportCount" to post.reportCount + 1L,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    suspend fun submitSupportTicket(
        email: String,
        category: String,
        subject: String,
        message: String,
        requestAccountDeletion: Boolean = false
    ): Result<Unit> = runCatchingWrite("supportTickets") {
        val uid = requireUserId()
        db.collection("supportTickets").document().set(
            mapOf(
                "userId" to uid,
                "userEmail" to email.ifBlank { "student@vidyora.ai" },
                "category" to category,
                "subject" to subject.take(140),
                "message" to message.take(2000),
                "status" to "open",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        if (requestAccountDeletion) {
            db.collection("users").document(uid).update(
                mapOf(
                    "deletionRequested" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    private suspend inline fun <T> runCatchingWrite(
        path: String,
        crossinline block: suspend () -> T
    ): Result<T> = try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, path)
        Result.failure(e)
    }
}
