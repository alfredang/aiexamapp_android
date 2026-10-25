package com.tertiaryinfotech.aiexams.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.tertiaryinfotech.aiexams.data.ApiClient
import com.tertiaryinfotech.aiexams.data.ApiException
import com.tertiaryinfotech.aiexams.data.ExamMode
import com.tertiaryinfotech.aiexams.data.ExamSummary
import com.tertiaryinfotech.aiexams.data.HistoryAttempt
import com.tertiaryinfotech.aiexams.data.HistoryResponse
import com.tertiaryinfotech.aiexams.data.LibraryResponse
import com.tertiaryinfotech.aiexams.ui.screens.parseIso
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

/** One practice exam the customer owns, joined with their history for it. */
data class OwnedExam(
    val examId: String,
    val code: String,
    val title: String,
    val vendorName: String,
    val questionCount: Int,
    val durationMinutes: Int,
    val grantedAt: String,
    val summary: ExamSummary?,
    val lastAttempt: HistoryAttempt?,
    val resumeExam: HistoryAttempt?,      // unfinished, clock still running
    val resumePractice: HistoryAttempt?,  // unfinished practice attempt
)

/**
 * Library + exam history, shared by the My Exams and History tabs so both
 * show the same numbers. Refreshed whenever either tab appears.
 */
class ExamsState(private val api: () -> ApiClient) {
    var library by mutableStateOf<LibraryResponse?>(null)
        private set
    var history by mutableStateOf<HistoryResponse?>(null)
        private set
    var isLoading by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set

    suspend fun refresh() {
        isLoading = true
        try {
            coroutineScope {
                val lib = async { api().library() }
                val hist = async { api().history() }
                library = lib.await()
                history = hist.await()
            }
            error = null
        } catch (e: ApiException) {
            error = e.message
        } finally {
            isLoading = false
        }
    }

    fun clear() {
        library = null
        history = null
        error = null
    }

    val ownedExams: List<OwnedExam>
        get() {
            val lib = library ?: return emptyList()
            val attempts = history?.attempts.orEmpty().filter { !it.isTeaser }
            val summaries = history?.exams.orEmpty().associateBy { it.examId }
            val now = System.currentTimeMillis()
            // An exam can be owned twice (bought + granted); show it once.
            return (lib.bundles.flatMap { it.items } + lib.standalone)
                .distinctBy { it.examId }
                .map { item ->
                    val mine = attempts.filter { it.examId == item.examId } // newest first
                    OwnedExam(
                        examId = item.examId,
                        code = item.examCode.replace(Regex("-P\\d+$"), ""),
                        title = item.examTitle,
                        vendorName = item.vendorName,
                        questionCount = item.questionCount,
                        durationMinutes = item.durationMinutes,
                        grantedAt = item.grantedAt,
                        summary = summaries[item.examId],
                        lastAttempt = mine.firstOrNull(),
                        resumeExam = mine.firstOrNull {
                            it.inProgress && it.examMode == ExamMode.EXAM &&
                                (parseIso(it.expiresAt)?.time ?: 0L) > now + 5_000
                        },
                        resumePractice = mine.firstOrNull { it.inProgress && it.examMode == ExamMode.PRACTICE },
                    )
                }
                // Recently used first, then most recently granted.
                .sortedByDescending { parseIso(it.lastAttempt?.startedAt ?: it.grantedAt)?.time ?: 0L }
        }
}
