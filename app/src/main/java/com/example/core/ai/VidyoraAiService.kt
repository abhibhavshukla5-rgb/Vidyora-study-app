package com.example.core.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.core.firebase.AiConversationMessage
import com.example.core.firebase.QuizQuestionItem
import com.example.core.firebase.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "VidyoraAiService"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

enum class TutorMode(val label: String, val instruction: String) {
    BEGINNER("Explain Like I'm a Beginner", "Use ultra-simple everyday analogies and zero jargon."),
    STEP_BY_STEP("Step-by-Step Solution", "Break down the solution into numbered logical steps with clear formulas."),
    EXAM_ORIENTED("Exam-Oriented Answer", "Structure the answer for maximum board/competitive exam marks with key definitions, formula box, and conclusion."),
    EXAMPLE("Give Me an Example", "Teach through 2 clear worked-out numerical or real-world examples."),
    TEST_UNDERSTANDING("Test My Understanding", "Explain briefly, then ask 2 diagnostic check questions to test comprehension."),
    HINDI("Explain in Hindi", "Explain clearly in natural Hindi (Devanagari/Hinglish technical terms in brackets)."),
    ENGLISH("Explain in English", "Explain clearly in crisp academic English."),
    QUICK_REVISION("Quick Revision", "Provide high-yield bullet summary, formulas, and common exam traps.")
}

data class GeneratedStudySlot(
    val dayLabel: String,
    val timeSlot: String,
    val subjectName: String,
    val taskTitle: String,
    val sessionType: String,
    val durationMinutes: Long
)

data class GeneratedFlashcard(
    val front: String,
    val back: String
)

class VidyoraAiService {

    private val primaryTutorModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.LOW
                }
            },
            systemInstruction = content {
                text(
                    "You are VIDYORA GENIUS, an elite, encouraging AI Academic Tutor. " +
                        "Be accurate, structured, and mathematically clear. Never invent false citations. " +
                        "Always adapt depth to the student's class, board, and chosen explanation mode."
                )
            }
        )
    }

    private val fallbackTutorModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.MINIMAL
                }
            },
            systemInstruction = content {
                text(
                    "You are VIDYORA GENIUS, an elite, encouraging AI Academic Tutor. " +
                        "Be accurate, structured, and mathematically clear. Never invent false citations. " +
                        "Always adapt depth to the student's class, board, and chosen explanation mode."
                )
            }
        )
    }

    private val quizSchema = Schema.obj(
        properties = mapOf(
            "questions" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "prompt" to Schema.string("Clear academic MCQ question"),
                        "options" to Schema.array(Schema.string(), "Exactly 4 answer choices"),
                        "correctIndex" to Schema.integer("0-based index of the correct option (0..3)"),
                        "explanation" to Schema.string("Concise step-by-step explanation of why the answer is right")
                    )
                ),
                description = "List of MCQ questions"
            )
        )
    )

    private val studyPlanSchema = Schema.obj(
        properties = mapOf(
            "slots" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "dayLabel" to Schema.string("e.g. Today, Tomorrow, Day 3"),
                        "timeSlot" to Schema.string("e.g. 05:00 PM - 05:45 PM"),
                        "subjectName" to Schema.string("Subject name"),
                        "taskTitle" to Schema.string("Concrete study or revision task"),
                        "sessionType" to Schema.enumeration(listOf("study", "revision", "practice", "break")),
                        "durationMinutes" to Schema.integer("Duration in minutes between 10 and 120")
                    )
                ),
                description = "Balanced study schedule slots"
            )
        )
    )

    private val flashcardSchema = Schema.obj(
        properties = mapOf(
            "cards" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "front" to Schema.string("Concise question, term, or formula prompt"),
                        "back" to Schema.string("Clear answer, definition, or formula solution")
                    )
                ),
                description = "Flashcards for spaced repetition"
            )
        )
    )

    private fun structuredConfig(schema: Schema, level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = schema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryQuizModel by lazy {
        Firebase.ai.generativeModel("gemini-4-hydrogen", generationConfig = structuredConfig(quizSchema, ThinkingLevel.LOW))
    }
    private val fallbackQuizModel by lazy {
        Firebase.ai.generativeModel("gemini-3.5-flash-lite", generationConfig = structuredConfig(quizSchema, ThinkingLevel.MINIMAL))
    }

    private val primaryPlanModel by lazy {
        Firebase.ai.generativeModel("gemini-4-hydrogen", generationConfig = structuredConfig(studyPlanSchema, ThinkingLevel.LOW))
    }
    private val fallbackPlanModel by lazy {
        Firebase.ai.generativeModel("gemini-3.5-flash-lite", generationConfig = structuredConfig(studyPlanSchema, ThinkingLevel.MINIMAL))
    }

    private val primaryFlashcardModel by lazy {
        Firebase.ai.generativeModel("gemini-4-hydrogen", generationConfig = structuredConfig(flashcardSchema, ThinkingLevel.LOW))
    }
    private val fallbackFlashcardModel by lazy {
        Firebase.ai.generativeModel("gemini-3.5-flash-lite", generationConfig = structuredConfig(flashcardSchema, ThinkingLevel.MINIMAL))
    }

    private val transientHttpStatusRegex = Regex("\\b(?:429|503|504)\\b")
    private val nonTransientHttpStatusRegex = Regex("\\b(?:400|401|403)\\b")
    private val transientPhrases = listOf(
        "unavailable", "overloaded", "high demand", "resource exhausted",
        "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
    )

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || nonTransientHttpStatusRegex.containsMatchIn(msg)) return false
            return transientHttpStatusRegex.containsMatchIn(msg) || transientPhrases.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary AI model timed out; failing over to flash-lite", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary AI model hit transient failure; failing over", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    fun streamTutorResponse(
        question: String,
        mode: TutorMode,
        subjectName: String,
        profile: UserProfile?,
        recentHistory: List<AiConversationMessage>,
        attachedImage: Bitmap? = null
    ): Flow<String> = flow {
        val studentContext = buildString {
            append("Student Class: ${profile?.studentClass ?: "Class 12"}, ")
            append("Board: ${profile?.board ?: "CBSE"}, ")
            append("Preference: ${profile?.learningPreference ?: "Step-by-step"}, ")
            append("Subject: $subjectName.\n")
            append("Explanation Mode: ${mode.label} — ${mode.instruction}\n\n")
            append("Student Question: $question")
        }

        val chatHistory: List<Content> = recentHistory.takeLast(6).map { msg ->
            content(if (msg.role == "model") "model" else "user") { text(msg.text) }
        }

        val fullBuffer = StringBuilder()
        runWithFallback(primaryTutorModel, fallbackTutorModel) { model ->
            fullBuffer.clear()
            if (attachedImage != null) {
                val promptContent = content {
                    text(studentContext)
                    image(attachedImage)
                }
                model.generateContentStream(promptContent).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        fullBuffer.append(delta)
                        emit(fullBuffer.toString())
                    }
                }
            } else {
                val chat = model.startChat(history = chatHistory)
                chat.sendMessageStream(studentContext).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        fullBuffer.append(delta)
                        emit(fullBuffer.toString())
                    }
                }
            }
        }
        if (fullBuffer.isBlank()) {
            throw IllegalStateException("AI tutor returned an empty response. Please try again.")
        }
    }

    suspend fun generateQuizQuestions(
        subject: String,
        chapter: String,
        studentClass: String,
        board: String,
        count: Int = 5
    ): List<QuizQuestionItem> {
        val prompt = "Generate $count high-quality 4-option multiple-choice questions for $studentClass ($board) " +
            "on Subject: $subject, Chapter: $chapter. Each question must have exactly 4 distinct options and a clear explanation."

        val rawJson = runWithFallback(primaryQuizModel, fallbackQuizModel) { model ->
            val sb = StringBuilder()
            model.generateContentStream(prompt).collect { chunk -> sb.append(chunk.text.orEmpty()) }
            sb.toString()
        }
        if (rawJson.isBlank()) throw IllegalStateException("Empty quiz JSON from AI.")
        val root = JSONObject(rawJson)
        val arr = root.getJSONArray("questions")
        return (0 until arr.length()).map { i ->
            val obj = arr.getJSONObject(i)
            val optsArr = obj.getJSONArray("options")
            val opts = (0 until optsArr.length()).map { optsArr.getString(it) }
            QuizQuestionItem(
                prompt = obj.getString("prompt"),
                options = opts,
                correctIndex = obj.optLong("correctIndex", 0L).coerceIn(0L, (opts.size - 1).coerceAtLeast(0).toLong()),
                explanation = obj.optString("explanation", "")
            )
        }
    }

    suspend fun generateStudySchedule(
        studentClass: String,
        board: String,
        subjects: List<String>,
        weakSubjects: List<String>,
        dailyHours: Int,
        examDateLabel: String,
        preferredTime: String
    ): List<GeneratedStudySlot> {
        val prompt = "Create a realistic 6-slot daily/weekly study plan for a $studentClass ($board) student. " +
            "Subjects: ${subjects.joinToString()}. Weak subjects needing priority: ${weakSubjects.ifEmpty { subjects }.joinToString()}. " +
            "Available daily study hours: $dailyHours. Preferred study time: $preferredTime. Target exam date: $examDateLabel. " +
            "Include study, revision, practice, and short break sessions."

        val rawJson = runWithFallback(primaryPlanModel, fallbackPlanModel) { model ->
            val sb = StringBuilder()
            model.generateContentStream(prompt).collect { chunk -> sb.append(chunk.text.orEmpty()) }
            sb.toString()
        }
        if (rawJson.isBlank()) throw IllegalStateException("Empty study schedule JSON from AI.")
        val root = JSONObject(rawJson)
        val arr = root.getJSONArray("slots")
        return (0 until arr.length()).map { i ->
            val obj = arr.getJSONObject(i)
            GeneratedStudySlot(
                dayLabel = obj.optString("dayLabel", "Today"),
                timeSlot = obj.optString("timeSlot", "06:00 PM"),
                subjectName = obj.optString("subjectName", subjects.firstOrNull() ?: "General"),
                taskTitle = obj.getString("taskTitle"),
                sessionType = obj.optString("sessionType", "study"),
                durationMinutes = obj.optLong("durationMinutes", 45L).coerceIn(10L, 240L)
            )
        }
    }

    suspend fun generateFlashcards(
        subject: String,
        chapter: String,
        studentClass: String,
        count: Int = 5
    ): List<GeneratedFlashcard> {
        val prompt = "Create $count crisp active-recall flashcards for $studentClass on $subject — $chapter. " +
            "Include key definitions, formulas, and conceptual checks."

        val rawJson = runWithFallback(primaryFlashcardModel, fallbackFlashcardModel) { model ->
            val sb = StringBuilder()
            model.generateContentStream(prompt).collect { chunk -> sb.append(chunk.text.orEmpty()) }
            sb.toString()
        }
        if (rawJson.isBlank()) throw IllegalStateException("Empty flashcard JSON from AI.")
        val root = JSONObject(rawJson)
        val arr = root.getJSONArray("cards")
        return (0 until arr.length()).map { i ->
            val obj = arr.getJSONObject(i)
            GeneratedFlashcard(
                front = obj.getString("front"),
                back = obj.getString("back")
            )
        }
    }
}
