package com.tertiaryinfotech.aiexams.data

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

/**
 * Data transfer objects for the Tertiary Exams mobile API
 * (https://exams.tertiaryinfotech.com under /api/mobile). Field names match the
 * JSON contract exactly so the same backend serves both the iOS and Android apps.
 */

@Serializable
data class User(
    val id: String,
    val email: String,
    val name: String? = null,
    val role: String,
)

@Serializable
data class AuthResponse(
    val token: String,
    val user: User,
)

@Serializable
data class ServerError(val error: String)

// ---- Email-code sign-in ----------------------------------------------------

@Serializable
data class CodeRequest(
    val email: String,
    val purpose: String,          // LOGIN | REGISTER
    val name: String? = null,
)

@Serializable
data class CodeVerifyRequest(
    val email: String,
    val code: String,
    val purpose: String,
)

@Serializable
data class GoogleExchangeRequest(
    val code: String,
    val verifier: String,
)

@Serializable
data class OkResponse(val ok: Boolean = true, val message: String? = null)

// ---- Library (owned practice exams) ----------------------------------------

@Serializable
data class LibraryResponse(
    val bundles: List<LibraryBundle> = emptyList(),
    val standalone: List<LibraryExam> = emptyList(),
)

@Serializable
data class LibraryBundle(
    val bundleId: String,
    val bundleTitle: String,
    val vendorName: String,
    val code: String,
    val items: List<LibraryExam> = emptyList(),
)

@Serializable
data class LibraryExam(
    val entitlementId: String,
    val examId: String,
    val examTitle: String,
    val examCode: String,
    val questionCount: Int,
    val durationMinutes: Int,
    val vendorName: String,
    val tier: String,
    val grantedAt: String,
)

enum class ExamMode(val apiValue: String, val title: String) {
    PRACTICE("PRACTICE", "Practice"),
    EXAM("EXAM", "Exam");

    companion object {
        fun from(value: String): ExamMode = entries.firstOrNull { it.apiValue == value } ?: PRACTICE
    }
}

// ---- Exam history ----------------------------------------------------------

@Serializable
data class HistoryResponse(
    val attempts: List<HistoryAttempt> = emptyList(),
    val exams: List<ExamSummary> = emptyList(),
)

@Serializable
data class HistoryAttempt(
    val id: String,
    val examId: String,              // pool exam — matches LibraryExam.examId
    val examCode: String,
    val examTitle: String,
    val mode: String,
    val isTeaser: Boolean = false,
    val startedAt: String,
    val inProgress: Boolean,
    val expiresAt: String? = null,
    val score: Int? = null,
    val correct: Int = 0,
    val total: Int = 0,
    val passed: Boolean? = null,
    val timeUsedSec: Int? = null,
) {
    val examMode: ExamMode get() = ExamMode.from(mode)
}

@Serializable
data class ExamSummary(
    val examId: String,
    val code: String,
    val title: String,
    val vendorName: String,
    val passingScore: Int,
    val attemptCount: Int = 0,
    val best: Int? = null,
    val average: Int? = null,
    val latest: Int? = null,
    val domains: List<DomainStat> = emptyList(),
)

@Serializable
data class DomainStat(val name: String, val correct: Int, val total: Int)

// ---- Attempts --------------------------------------------------------------

@Serializable
data class StartAttemptRequest(
    val examId: String,
    val mode: String,
)

@Serializable
data class StartAttemptResponse(val attemptId: String)

@Serializable
data class AttemptResponse(
    val attempt: Attempt,
    val exam: AttemptExam,
    val questions: List<Question> = emptyList(),
    val result: AttemptScore? = null,
)

@Serializable
data class Attempt(
    val id: String,
    val mode: String,
    val isTeaser: Boolean = false,
    val startedAt: String,
    val submittedAt: String? = null,
    val expiresAt: String? = null,
    val durationSec: Int = 0,
    val remainingSec: Int? = null,
    val score: Double? = null,
    val passed: Boolean? = null,
    val responses: Map<String, SavedResponse> = emptyMap(),
) {
    val examMode: ExamMode get() = ExamMode.from(mode)
}

@Serializable
data class AttemptExam(
    val id: String,
    val title: String,
    val code: String,
    val vendorName: String,
    val passingScore: Int,
)

enum class QuestionType { SINGLE, MULTI, TRUE_FALSE, ORDERING, HOTSPOT;
    companion object {
        fun from(value: String): QuestionType = entries.firstOrNull { it.name == value } ?: SINGLE
    }
}

@Serializable
data class Question(
    val id: String,
    val stem: String,
    val type: String,
    val domain: String = "",
    val options: List<QuestionOption> = emptyList(),
    val selectCount: Int? = null,               // MULTI: how many to pick
    val steps: List<QuestionOption>? = null,    // ORDERING: Step 1…N order
    val correct: List<String>? = null,          // only after submit
    val explanation: String? = null,
    val references: JsonElement? = null,
) {
    val questionType: QuestionType get() = QuestionType.from(type)

    /** MULTI: how many options to pick — selectCount, else the key's size, else 2 (as on iOS). */
    val pickCount: Int get() = maxOf(selectCount ?: correct?.size ?: 2, 1)
}

@Serializable
data class QuestionOption(
    val id: String,
    val text: String,
)

@Serializable
data class SavedResponse(
    val answer: List<String> = emptyList(),
    val flagged: Boolean? = null,
    val timeSpent: Int? = null,
)

@Serializable
data class AnswerRequest(
    val attemptId: String,
    val questionId: String,
    val answer: List<String>,
    val flagged: Boolean? = null,
)

@Serializable
data class AnswerResponse(
    val saved: Boolean = false,
    val isCorrect: Boolean? = null,
    val correct: List<String>? = null,
    val explanation: String? = null,
    val references: JsonElement? = null,
)

@Serializable
data class MarkRequest(
    val attemptId: String,
    val questionId: String,
    val flagged: Boolean,
)

@Serializable
data class SubmitRequest(val attemptId: String)

@Serializable
data class SubmitResponse(
    val ok: Boolean = true,
    val score: Double? = null,
    val passed: Boolean? = null,
    val correctCount: Int? = null,
    val total: Int? = null,
)

@Serializable
data class AttemptScore(
    val score: Double,
    val correctCount: Int? = null,
    val total: Int? = null,
    val perDomain: Map<String, DomainScore>? = null,
)

@Serializable
data class DomainScore(
    val correct: Int,
    val total: Int,
)

@Serializable
data class SavedFlag(val saved: Boolean = true)

@Serializable
data class DeleteAccountResponse(val ok: Boolean)
