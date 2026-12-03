package com.example.core.firebase

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class AdminRecord(
    @DocumentId val id: String = "",
    val uid: String = "",
    val email: String = "",
    val role: String = "admin",
    val displayName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PlatformSetting(
    @DocumentId val id: String = "",
    val appName: String = "Vidyora AI",
    val tagline: String = "Learn Smarter. Think Deeper. Achieve More.",
    val supportEmail: String = "support@vidyora.ai",
    val maintenanceMode: Boolean = false,
    val communityEnabled: Boolean = true,
    val aiTutorEnabled: Boolean = true,
    val razorpayMode: String = "test",
    val boards: List<String> = listOf("CBSE", "ICSE", "State Board", "JEE / NEET"),
    val classes: List<String> = listOf("Class 9", "Class 10", "Class 11", "Class 12", "Dropper / Competitive"),
    val freeDailyAiQuota: Long = 10L,
    val proDailyAiQuota: Long = 75L,
    val premiumDailyAiQuota: Long = 250L,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SubscriptionPlan(
    @DocumentId val id: String = "",
    val planCode: String = "free",
    val title: String = "FREE",
    val priceInr: Long = 0L,
    val billingPeriod: String = "monthly",
    val description: String = "",
    val dailyAiQuota: Long = 10L,
    val features: List<String> = emptyList(),
    val active: Boolean = true,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val email: String = "",
    val studentClass: String = "Class 12",
    val board: String = "CBSE",
    val subjects: List<String> = emptyList(),
    val learningPreference: String = "Step-by-Step Visual",
    val role: String = "student",
    val accountStatus: String = "active",
    val dailyGoalMinutes: Long = 45L,
    val streakCount: Long = 1L,
    val totalStudyMinutes: Long = 0L,
    val completedChaptersCount: Long = 0L,
    val communityOptIn: Boolean = false,
    val notificationsEnabled: Boolean = true,
    val deletionRequested: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SubscriptionRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userEmail: String = "",
    val planId: String = "free",
    val status: String = "active",
    val amountInr: Long = 0L,
    val billingPeriod: String = "monthly",
    val autoRenew: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PaymentRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userEmail: String = "",
    val planId: String = "pro",
    val orderRef: String = "",
    val amountInr: Long = 99L,
    val status: String = "pending_verification",
    val settlementStatus: String = "not_settled",
    val mode: String = "test",
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SubjectItem(
    @DocumentId val id: String = "",
    val name: String = "",
    val board: String = "CBSE",
    val studentClass: String = "Class 12",
    val iconKey: String = "science",
    val published: Boolean = true,
    val chapterCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChapterItem(
    @DocumentId val id: String = "",
    val subjectId: String = "",
    val subjectName: String = "",
    val studentClass: String = "Class 12",
    val board: String = "CBSE",
    val title: String = "",
    val summary: String = "",
    val keyFormulas: List<String> = emptyList(),
    val orderIndex: Long = 1L,
    val published: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StudyNoteItem(
    @DocumentId val id: String = "",
    val subjectId: String = "",
    val subjectName: String = "",
    val chapterId: String = "",
    val chapterTitle: String = "",
    val topicTitle: String = "",
    val studentClass: String = "Class 12",
    val board: String = "CBSE",
    val contentMarkdown: String = "",
    val creatorName: String = "Vidyora Academic Board",
    val ownershipInfo: String = "Original Educational Content by Vidyora AI",
    val licenseType: String = "Vidyora Standard License",
    val sourceAttribution: String = "Vidyora Curriculum Lab",
    val copyrightNotice: String = "© 2026 Vidyora AI. Authorized for registered student study only.",
    val downloadPermitted: Boolean = true,
    val published: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class QuizQuestionItem(
    val prompt: String = "",
    val options: List<String> = emptyList(),
    val correctIndex: Long = 0L,
    val explanation: String = ""
)

@Keep
@IgnoreExtraProperties
data class QuizSetItem(
    @DocumentId val id: String = "",
    val subjectId: String = "",
    val subjectName: String = "",
    val chapterId: String = "",
    val chapterTitle: String = "",
    val title: String = "",
    val quizType: String = "chapter",
    val durationMinutes: Long = 10L,
    val questions: List<Map<String, Any>> = emptyList(),
    val published: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun parsedQuestions(): List<QuizQuestionItem> = questions.mapNotNull { raw ->
        val prompt = raw["prompt"] as? String ?: return@mapNotNull null
        val opts = (raw["options"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
        val idx = (raw["correctIndex"] as? Number)?.toLong() ?: 0L
        val exp = raw["explanation"] as? String ?: ""
        if (opts.size < 2) null else QuizQuestionItem(prompt, opts, idx, exp)
    }
}

@Keep
@IgnoreExtraProperties
data class AnnouncementItem(
    @DocumentId val id: String = "",
    val title: String = "",
    val message: String = "",
    val category: String = "Update",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SupportTicketItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userEmail: String = "",
    val category: String = "support",
    val subject: String = "",
    val message: String = "",
    val status: String = "open",
    val adminReply: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CommunityPostItem(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorHandle: String = "",
    val subjectName: String = "",
    val chapterTitle: String = "",
    val title: String = "",
    val body: String = "",
    val upvotes: Long = 0L,
    val reportCount: Long = 0L,
    val hidden: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AdminAuditLogItem(
    @DocumentId val id: String = "",
    val actorUid: String = "",
    val actorEmail: String = "",
    val action: String = "",
    val target: String = "",
    val details: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class QuizAttemptItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val quizId: String = "",
    val quizTitle: String = "",
    val subjectName: String = "",
    val chapterTitle: String = "",
    val score: Long = 0L,
    val totalQuestions: Long = 1L,
    val timeSpentSeconds: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MistakeItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val question: String = "",
    val studentAnswer: String = "",
    val correctAnswer: String = "",
    val explanation: String = "",
    val subjectName: String = "",
    val chapterTitle: String = "",
    val mistakeCount: Long = 1L,
    val mastered: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FlashcardItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val subjectName: String = "",
    val chapterTitle: String = "",
    val front: String = "",
    val back: String = "",
    val source: String = "manual",
    val confidenceLevel: Long = 1L,
    val reviewCount: Long = 0L,
    val nextReviewEpochMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StudyPlanItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dayLabel: String = "Today",
    val timeSlot: String = "06:00 PM",
    val subjectName: String = "",
    val taskTitle: String = "",
    val sessionType: String = "study",
    val durationMinutes: Long = 45L,
    val completed: Boolean = false,
    val generatedByAi: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StudySessionItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val subjectName: String = "",
    val durationMinutes: Long = 25L,
    val mode: String = "Pomodoro",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AiConversationMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val role: String = "user",
    val mode: String = "Step-by-Step Solution",
    val subjectName: String = "General",
    val text: String = "",
    val bookmarked: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BookmarkItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val itemType: String = "note",
    val refId: String = "",
    val title: String = "",
    val subtitle: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)
