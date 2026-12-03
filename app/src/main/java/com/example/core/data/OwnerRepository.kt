package com.example.core.data

import com.example.core.firebase.AdminAuditLogItem
import com.example.core.firebase.AdminRecord
import com.example.core.firebase.AnnouncementItem
import com.example.core.firebase.ChapterItem
import com.example.core.firebase.CommunityPostItem
import com.example.core.firebase.OperationType
import com.example.core.firebase.PaymentRecord
import com.example.core.firebase.PlatformSetting
import com.example.core.firebase.QuizQuestionItem
import com.example.core.firebase.QuizSetItem
import com.example.core.firebase.StudyNoteItem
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

class OwnerRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireOwner(): Pair<String, String> {
        val user = auth.currentUser ?: throw IllegalStateException("Owner sign-in required.")
        return user.uid to (user.email ?: "owner@vidyora.ai")
    }

    private fun <T> safeOwnerFlow(path: String, upstream: Flow<T>): Flow<T> = flow {
        val (uid, _) = requireOwner()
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

    fun observeAllStudents(): Flow<List<UserProfile>> = safeOwnerFlow(
        "users",
        db.collection("users").snapshots()
            .map { it.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
    )

    fun observeAllSubscriptions(): Flow<List<SubscriptionRecord>> = safeOwnerFlow(
        "subscriptions",
        db.collection("subscriptions").snapshots()
            .map { it.toObjects(SubscriptionRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
    )

    fun observeAllPayments(): Flow<List<PaymentRecord>> = safeOwnerFlow(
        "payments",
        db.collection("payments").snapshots()
            .map { it.toObjects(PaymentRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
    )

    fun observeAllSubjects(): Flow<List<SubjectItem>> = safeOwnerFlow(
        "subjects",
        db.collection("subjects").snapshots()
            .map { it.toObjects(SubjectItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
    )

    fun observeAllChapters(): Flow<List<ChapterItem>> = safeOwnerFlow(
        "chapters",
        db.collection("chapters").snapshots()
            .map { it.toObjects(ChapterItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
    )

    fun observeAllNotes(): Flow<List<StudyNoteItem>> = safeOwnerFlow(
        "notes",
        db.collection("notes").snapshots()
            .map { it.toObjects(StudyNoteItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
    )

    fun observeAllQuizzes(): Flow<List<QuizSetItem>> = safeOwnerFlow(
        "quizzes",
        db.collection("quizzes").snapshots()
            .map { it.toObjects(QuizSetItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
    )

    fun observeAllAnnouncements(): Flow<List<AnnouncementItem>> = safeOwnerFlow(
        "announcements",
        db.collection("announcements").snapshots()
            .map { it.toObjects(AnnouncementItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
    )

    fun observeAllTickets(): Flow<List<SupportTicketItem>> = safeOwnerFlow(
        "supportTickets",
        db.collection("supportTickets").snapshots()
            .map { it.toObjects(SupportTicketItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
    )

    fun observeAllCommunityPosts(): Flow<List<CommunityPostItem>> = safeOwnerFlow(
        "communityPosts",
        db.collection("communityPosts").snapshots()
            .map { it.toObjects(CommunityPostItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
    )

    fun observePlans(): Flow<List<SubscriptionPlan>> = safeOwnerFlow(
        "plans",
        db.collection("plans").snapshots()
            .map { snap ->
                snap.toObjects(SubscriptionPlan::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.priceInr }
            }
    )

    fun observePlatformSettings(): Flow<PlatformSetting?> = safeOwnerFlow(
        "platformSettings/global",
        db.collection("platformSettings").document("global").snapshots()
            .map { it.toObject(PlatformSetting::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
    )

    fun observeAdmins(): Flow<List<AdminRecord>> = safeOwnerFlow(
        "admins",
        db.collection("admins").snapshots()
            .map { it.toObjects(AdminRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
    )

    fun observeAuditLogs(): Flow<List<AdminAuditLogItem>> = safeOwnerFlow(
        "adminLogs",
        db.collection("adminLogs").snapshots()
            .map { snap ->
                snap.toObjects(AdminAuditLogItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }
    )

    suspend fun logAdminAction(action: String, target: String, details: String) {
        try {
            val (uid, email) = requireOwner()
            db.collection("adminLogs").document().set(
                mapOf(
                    "actorUid" to uid,
                    "actorEmail" to email,
                    "action" to action.take(100),
                    "target" to target.take(160),
                    "details" to details.take(1000),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "adminLogs")
        }
    }

    suspend fun updateStudentStatus(userId: String, newStatus: String): Result<Unit> =
        runOwnerWrite("users/$userId") {
            db.collection("users").document(userId).update(
                mapOf("accountStatus" to newStatus, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            logAdminAction("STUDENT_STATUS_CHANGED", userId, "Account status updated to $newStatus")
        }

    suspend fun grantSubscription(
        userId: String,
        userEmail: String,
        planId: String,
        amountInr: Long
    ): Result<Unit> = runOwnerWrite("subscriptions") {
        val docId = "sub_${userId}_$planId"
        db.collection("subscriptions").document(docId).set(
            mapOf(
                "userId" to userId,
                "userEmail" to userEmail,
                "planId" to planId,
                "status" to "active",
                "amountInr" to amountInr,
                "billingPeriod" to "monthly",
                "autoRenew" to (planId != "free"),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        logAdminAction("SUBSCRIPTION_GRANTED", userId, "Activated $planId plan (₹$amountInr)")
    }

    suspend fun updateSubscriptionStatus(subId: String, newStatus: String): Result<Unit> =
        runOwnerWrite("subscriptions/$subId") {
            db.collection("subscriptions").document(subId).update(
                mapOf("status" to newStatus, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            logAdminAction("SUBSCRIPTION_UPDATED", subId, "Status set to $newStatus")
        }

    suspend fun updatePaymentState(
        payment: PaymentRecord,
        newStatus: String,
        newSettlementStatus: String,
        notes: String
    ): Result<Unit> = runOwnerWrite("payments/${payment.id}") {
        db.collection("payments").document(payment.id).update(
            mapOf(
                "status" to newStatus,
                "settlementStatus" to newSettlementStatus,
                "notes" to notes.take(500),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        if (newStatus == "captured" || newStatus == "settled") {
            grantSubscription(payment.userId, payment.userEmail, payment.planId, payment.amountInr)
        }
        logAdminAction("PAYMENT_UPDATED", payment.orderRef, "Status=$newStatus, Settlement=$newSettlementStatus")
    }

    suspend fun savePlan(plan: SubscriptionPlan): Result<Unit> =
        runOwnerWrite("plans/${plan.planCode}") {
            db.collection("plans").document(plan.planCode).set(
                mapOf(
                    "planCode" to plan.planCode,
                    "title" to plan.title.take(60),
                    "priceInr" to plan.priceInr.coerceAtLeast(0L),
                    "billingPeriod" to plan.billingPeriod.take(40),
                    "description" to plan.description.take(500),
                    "dailyAiQuota" to plan.dailyAiQuota.coerceAtLeast(0L),
                    "features" to plan.features.take(20),
                    "active" to plan.active,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            logAdminAction("PLAN_UPDATED", plan.planCode, "Price ₹${plan.priceInr}, AI Quota ${plan.dailyAiQuota}")
        }

    suspend fun savePlatformSettings(setting: PlatformSetting): Result<Unit> =
        runOwnerWrite("platformSettings/global") {
            db.collection("platformSettings").document("global").set(
                mapOf(
                    "appName" to setting.appName.take(60),
                    "tagline" to setting.tagline.take(140),
                    "supportEmail" to setting.supportEmail.take(200),
                    "maintenanceMode" to setting.maintenanceMode,
                    "communityEnabled" to setting.communityEnabled,
                    "aiTutorEnabled" to setting.aiTutorEnabled,
                    "razorpayMode" to setting.razorpayMode,
                    "boards" to setting.boards.take(20),
                    "classes" to setting.classes.take(20),
                    "freeDailyAiQuota" to setting.freeDailyAiQuota,
                    "proDailyAiQuota" to setting.proDailyAiQuota,
                    "premiumDailyAiQuota" to setting.premiumDailyAiQuota,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            logAdminAction("SETTINGS_UPDATED", "platformSettings/global", "Updated platform config")
        }

    suspend fun saveSubject(name: String, board: String, studentClass: String, published: Boolean): Result<Unit> =
        runOwnerWrite("subjects") {
            val docRef = db.collection("subjects").document()
            docRef.set(
                mapOf(
                    "name" to name.take(80),
                    "board" to board.take(50),
                    "studentClass" to studentClass.take(50),
                    "iconKey" to "science",
                    "published" to published,
                    "chapterCount" to 1L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            logAdminAction("SUBJECT_CREATED", name, "Board=$board, Class=$studentClass")
        }

    suspend fun saveNote(
        subjectId: String,
        subjectName: String,
        chapterId: String,
        chapterTitle: String,
        topicTitle: String,
        studentClass: String,
        board: String,
        contentMarkdown: String,
        creatorName: String,
        ownershipInfo: String,
        licenseType: String,
        sourceAttribution: String,
        copyrightNotice: String,
        downloadPermitted: Boolean,
        published: Boolean,
        existingId: String? = null
    ): Result<Unit> = runOwnerWrite("notes") {
        val docRef = if (existingId.isNullOrBlank()) {
            db.collection("notes").document()
        } else {
            db.collection("notes").document(existingId)
        }
        if (existingId.isNullOrBlank()) {
            docRef.set(
                mapOf(
                    "subjectId" to subjectId,
                    "subjectName" to subjectName,
                    "chapterId" to chapterId,
                    "chapterTitle" to chapterTitle,
                    "topicTitle" to topicTitle.take(160),
                    "studentClass" to studentClass,
                    "board" to board,
                    "contentMarkdown" to contentMarkdown.take(20000),
                    "creatorName" to creatorName.take(120),
                    "ownershipInfo" to ownershipInfo.take(200),
                    "licenseType" to licenseType.take(100),
                    "sourceAttribution" to sourceAttribution.take(250),
                    "copyrightNotice" to copyrightNotice.take(300),
                    "downloadPermitted" to downloadPermitted,
                    "published" to published,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } else {
            docRef.update(
                mapOf(
                    "topicTitle" to topicTitle.take(160),
                    "contentMarkdown" to contentMarkdown.take(20000),
                    "creatorName" to creatorName.take(120),
                    "ownershipInfo" to ownershipInfo.take(200),
                    "licenseType" to licenseType.take(100),
                    "sourceAttribution" to sourceAttribution.take(250),
                    "copyrightNotice" to copyrightNotice.take(300),
                    "downloadPermitted" to downloadPermitted,
                    "published" to published,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
        logAdminAction("NOTE_SAVED", topicTitle, "Published=$published, License=$licenseType")
    }

    suspend fun toggleNotePublished(note: StudyNoteItem): Result<Unit> =
        runOwnerWrite("notes/${note.id}") {
            db.collection("notes").document(note.id).update(
                mapOf("published" to !note.published, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            logAdminAction("NOTE_VISIBILITY", note.topicTitle, "Published=${!note.published}")
        }

    suspend fun saveQuiz(
        subjectId: String,
        subjectName: String,
        chapterId: String,
        chapterTitle: String,
        title: String,
        quizType: String,
        durationMinutes: Long,
        questions: List<QuizQuestionItem>,
        published: Boolean
    ): Result<Unit> = runOwnerWrite("quizzes") {
        val qMaps = questions.map { q ->
            mapOf(
                "prompt" to q.prompt,
                "options" to q.options,
                "correctIndex" to q.correctIndex,
                "explanation" to q.explanation
            )
        }
        db.collection("quizzes").document().set(
            mapOf(
                "subjectId" to subjectId,
                "subjectName" to subjectName,
                "chapterId" to chapterId,
                "chapterTitle" to chapterTitle,
                "title" to title.take(160),
                "quizType" to quizType,
                "durationMinutes" to durationMinutes.coerceIn(1L, 240L),
                "questions" to qMaps,
                "published" to published,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        logAdminAction("QUIZ_CREATED", title, "Questions=${questions.size}")
    }

    suspend fun saveAnnouncement(title: String, message: String, category: String): Result<Unit> =
        runOwnerWrite("announcements") {
            db.collection("announcements").document().set(
                mapOf(
                    "title" to title.take(140),
                    "message" to message.take(2000),
                    "category" to category.take(60),
                    "active" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            logAdminAction("ANNOUNCEMENT_PUBLISHED", title, category)
        }

    suspend fun replyToTicket(ticketId: String, newStatus: String, reply: String): Result<Unit> =
        runOwnerWrite("supportTickets/$ticketId") {
            db.collection("supportTickets").document(ticketId).update(
                mapOf(
                    "status" to newStatus,
                    "adminReply" to reply.take(2000),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            logAdminAction("TICKET_UPDATED", ticketId, "Status=$newStatus")
        }

    suspend fun moderateCommunityPost(postId: String, hidden: Boolean): Result<Unit> =
        runOwnerWrite("communityPosts/$postId") {
            db.collection("communityPosts").document(postId).update(
                mapOf("hidden" to hidden, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            logAdminAction("COMMUNITY_MODERATED", postId, "Hidden=$hidden")
        }

    suspend fun addAdmin(uid: String, email: String, role: String, displayName: String): Result<Unit> =
        runOwnerWrite("admins/$uid") {
            val cleanUid = uid.trim()
            require(cleanUid.matches(Regex("^[a-zA-Z0-9_\\-]+$"))) { "UID must be alphanumeric" }
            db.collection("admins").document(cleanUid).set(
                mapOf(
                    "uid" to cleanUid,
                    "email" to email.trim(),
                    "role" to role,
                    "displayName" to displayName.trim(),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            logAdminAction("ADMIN_ADDED", email, "Role=$role")
        }

    private suspend inline fun <T> runOwnerWrite(
        path: String,
        crossinline block: suspend () -> T
    ): Result<T> = try {
        requireOwner()
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, path)
        Result.failure(e)
    }
}
