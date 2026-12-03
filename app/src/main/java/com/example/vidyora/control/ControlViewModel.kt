package com.example.vidyora.control

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.data.OwnerRepository
import com.example.core.data.VidyoraCatalogSeeder
import com.example.core.firebase.AdminAuditLogItem
import com.example.core.firebase.AdminRecord
import com.example.core.firebase.AnnouncementItem
import com.example.core.firebase.ChapterItem
import com.example.core.firebase.CommunityPostItem
import com.example.core.firebase.PaymentRecord
import com.example.core.firebase.PlatformSetting
import com.example.core.firebase.QuizQuestionItem
import com.example.core.firebase.QuizSetItem
import com.example.core.firebase.StudyNoteItem
import com.example.core.firebase.SubjectItem
import com.example.core.firebase.SubscriptionPlan
import com.example.core.firebase.SubscriptionRecord
import com.example.core.firebase.SupportTicketItem
import com.example.core.firebase.UiState
import com.example.core.firebase.UserProfile
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.json.JSONObject

private const val TAG = "ControlViewModel"
private const val STOP_TIMEOUT_MS = 5000L

class ControlViewModel(
    private val repo: OwnerRepository,
    private val db: FirebaseFirestore,
    val ownerUid: String,
    val ownerEmail: String
) : ViewModel() {

    private fun <T> Flow<T>.toUiState(): StateFlow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                val root = fsError ?: error
                Log.w(TAG, "Owner stream error", root)
                emit(UiState.Error(root.message ?: "Owner query error."))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val students: StateFlow<UiState<List<UserProfile>>> = repo.observeAllStudents().toUiState()
    val subscriptions: StateFlow<UiState<List<SubscriptionRecord>>> = repo.observeAllSubscriptions().toUiState()
    val payments: StateFlow<UiState<List<PaymentRecord>>> = repo.observeAllPayments().toUiState()
    val subjects: StateFlow<UiState<List<SubjectItem>>> = repo.observeAllSubjects().toUiState()
    val chapters: StateFlow<UiState<List<ChapterItem>>> = repo.observeAllChapters().toUiState()
    val notes: StateFlow<UiState<List<StudyNoteItem>>> = repo.observeAllNotes().toUiState()
    val quizzes: StateFlow<UiState<List<QuizSetItem>>> = repo.observeAllQuizzes().toUiState()
    val announcements: StateFlow<UiState<List<AnnouncementItem>>> = repo.observeAllAnnouncements().toUiState()
    val tickets: StateFlow<UiState<List<SupportTicketItem>>> = repo.observeAllTickets().toUiState()
    val communityPosts: StateFlow<UiState<List<CommunityPostItem>>> = repo.observeAllCommunityPosts().toUiState()
    val plans: StateFlow<UiState<List<SubscriptionPlan>>> = repo.observePlans().toUiState()
    val platformSettings: StateFlow<UiState<PlatformSetting?>> = repo.observePlatformSettings().toUiState()
    val admins: StateFlow<UiState<List<AdminRecord>>> = repo.observeAdmins().toUiState()
    val auditLogs: StateFlow<UiState<List<AdminAuditLogItem>>> = repo.observeAuditLogs().toUiState()

    private val _banner = MutableStateFlow<String?>(null)
    val banner: StateFlow<String?> = _banner.asStateFlow()

    private val _exportedJson = MutableStateFlow<String?>(null)
    val exportedJson: StateFlow<String?> = _exportedJson.asStateFlow()

    fun clearBanner() {
        _banner.value = null
    }

    fun bootstrapStarterCatalog() {
        viewModelScope.launch {
            val res = VidyoraCatalogSeeder.bootstrapInitialEcosystem(db, ownerEmail, ownerUid)
            _banner.value = if (res.isSuccess) {
                repo.logAdminAction("ECOSYSTEM_BOOTSTRAPPED", "platform", "Seeded plans, curriculum, copyrighted notes, and settings")
                "Bootstrapped Plans, Curriculum, Copyrighted Notes & Settings!"
            } else {
                "Bootstrap failed: ${res.exceptionOrNull()?.localizedMessage}"
            }
        }
    }

    fun setStudentAccountStatus(userId: String, status: String) {
        viewModelScope.launch {
            val res = repo.updateStudentStatus(userId, status)
            _banner.value = if (res.isSuccess) "Student status updated to $status." else "Update failed."
        }
    }

    fun grantPlanToStudent(userId: String, email: String, planId: String, amountInr: Long) {
        viewModelScope.launch {
            val res = repo.grantSubscription(userId, email, planId, amountInr)
            _banner.value = if (res.isSuccess) "Activated $planId for $email." else "Grant failed."
        }
    }

    fun updateSubscriptionStatus(subId: String, status: String) {
        viewModelScope.launch {
            val res = repo.updateSubscriptionStatus(subId, status)
            _banner.value = if (res.isSuccess) "Subscription marked $status." else "Update failed."
        }
    }

    fun updatePlanConfig(plan: SubscriptionPlan, newPrice: Long, newQuota: Long, newDesc: String) {
        viewModelScope.launch {
            val res = repo.savePlan(
                plan.copy(
                    priceInr = newPrice.coerceAtLeast(0L),
                    dailyAiQuota = newQuota.coerceAtLeast(0L),
                    description = newDesc
                )
            )
            _banner.value = if (res.isSuccess) "${plan.title} updated for future purchases!" else "Plan update failed."
        }
    }

    fun verifyAndUpdatePayment(payment: PaymentRecord, newStatus: String, newSettlement: String, notes: String) {
        viewModelScope.launch {
            val res = repo.updatePaymentState(payment, newStatus, newSettlement, notes)
            _banner.value = if (res.isSuccess) "Payment ${payment.orderRef} updated ($newStatus)." else "Payment update failed."
        }
    }

    fun createSubject(name: String, board: String, studentClass: String) {
        viewModelScope.launch {
            val res = repo.saveSubject(name, board, studentClass, published = true)
            _banner.value = if (res.isSuccess) "Subject '$name' published!" else "Subject creation failed."
        }
    }

    fun createOriginalNote(
        subjectName: String,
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
        downloadPermitted: Boolean
    ) {
        viewModelScope.launch {
            val res = repo.saveNote(
                subjectId = "sub_${subjectName.lowercase().replace(" ", "_")}",
                subjectName = subjectName,
                chapterId = "ch_${chapterTitle.lowercase().replace(" ", "_").take(24)}",
                chapterTitle = chapterTitle,
                topicTitle = topicTitle,
                studentClass = studentClass,
                board = board,
                contentMarkdown = contentMarkdown,
                creatorName = creatorName,
                ownershipInfo = ownershipInfo,
                licenseType = licenseType,
                sourceAttribution = sourceAttribution,
                copyrightNotice = copyrightNotice,
                downloadPermitted = downloadPermitted,
                published = true
            )
            _banner.value = if (res.isSuccess) "Note '$topicTitle' published with copyright record!" else "Note save failed."
        }
    }

    fun toggleNoteVisibility(note: StudyNoteItem) {
        viewModelScope.launch {
            val res = repo.toggleNotePublished(note)
            _banner.value = if (res.isSuccess) "Note visibility toggled." else "Toggle failed."
        }
    }

    fun createSampleOrCustomQuiz(
        subjectName: String,
        chapterTitle: String,
        title: String,
        prompt: String,
        optA: String,
        optB: String,
        optC: String,
        optD: String,
        correctIdx: Long,
        explanation: String
    ) {
        viewModelScope.launch {
            val q = QuizQuestionItem(prompt, listOf(optA, optB, optC, optD), correctIdx, explanation)
            val res = repo.saveQuiz(
                subjectId = "sub_${subjectName.lowercase().replace(" ", "_")}",
                subjectName = subjectName,
                chapterId = "ch_${chapterTitle.lowercase().replace(" ", "_").take(24)}",
                chapterTitle = chapterTitle,
                title = title,
                quizType = "chapter",
                durationMinutes = 10L,
                questions = listOf(q),
                published = true
            )
            _banner.value = if (res.isSuccess) "Quiz '$title' published!" else "Quiz save failed."
        }
    }

    fun publishAnnouncement(title: String, message: String, category: String) {
        viewModelScope.launch {
            val res = repo.saveAnnouncement(title, message, category)
            _banner.value = if (res.isSuccess) "Announcement published!" else "Announcement failed."
        }
    }

    fun replySupportTicket(ticketId: String, status: String, reply: String) {
        viewModelScope.launch {
            val res = repo.replyToTicket(ticketId, status, reply)
            _banner.value = if (res.isSuccess) "Ticket updated!" else "Reply failed."
        }
    }

    fun moderatePost(postId: String, hidden: Boolean) {
        viewModelScope.launch {
            val res = repo.moderateCommunityPost(postId, hidden)
            _banner.value = if (res.isSuccess) "Post moderation applied." else "Moderation failed."
        }
    }

    fun saveSettings(setting: PlatformSetting) {
        viewModelScope.launch {
            val res = repo.savePlatformSettings(setting)
            _banner.value = if (res.isSuccess) "Platform settings saved!" else "Settings save failed."
        }
    }

    fun addDelegatedAdmin(uid: String, email: String, role: String, displayName: String) {
        viewModelScope.launch {
            val res = repo.addAdmin(uid, email, role, displayName)
            _banner.value = if (res.isSuccess) "Admin '$email' added!" else "Failed: ${res.exceptionOrNull()?.localizedMessage}"
        }
    }

    fun generateBackupExportJson() {
        val stCount = (students.value as? UiState.Success)?.data?.size ?: 0
        val subCount = (subscriptions.value as? UiState.Success)?.data?.size ?: 0
        val payCount = (payments.value as? UiState.Success)?.data?.size ?: 0
        val noteCount = (notes.value as? UiState.Success)?.data?.size ?: 0
        val json = JSONObject().apply {
            put("ecosystem", "VIDYORA AI")
            put("exportedAtEpochMs", System.currentTimeMillis())
            put("totalStudents", stCount)
            put("totalSubscriptions", subCount)
            put("totalPayments", payCount)
            put("totalNotes", noteCount)
        }.toString(2)
        _exportedJson.value = json
        viewModelScope.launch { repo.logAdminAction("DATA_EXPORTED", "backup", "Generated platform snapshot JSON") }
    }
}
