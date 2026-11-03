package com.tertiaryinfotech.aiexams.ui

import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tertiaryinfotech.aiexams.data.AnswerResponse
import com.tertiaryinfotech.aiexams.data.ApiClient
import com.tertiaryinfotech.aiexams.data.ApiException
import com.tertiaryinfotech.aiexams.data.AttemptResponse
import com.tertiaryinfotech.aiexams.data.ExamMode
import com.tertiaryinfotech.aiexams.data.Question
import com.tertiaryinfotech.aiexams.data.QuestionType
import com.tertiaryinfotech.aiexams.ui.screens.stepsOf
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

enum class SaveState { SAVED, SAVING, ERROR }
enum class ReviewWalk { ALL, FLAGGED, INCOMPLETE }

/**
 * One attempt in the runner. Mirrors the web runner: every answer is saved to
 * the server (debounced), flags go through attempts/mark, Exam mode counts
 * down from the server's remainingSec and submits itself at zero, and the
 * score always comes from attempts/submit.
 */
class RunnerViewModel(private val api: ApiClient, val attemptId: String) : ViewModel() {
    var payload by mutableStateOf<AttemptResponse?>(null)
        private set
    var loadError by mutableStateOf<String?>(null)
        private set
    var index by mutableIntStateOf(0)
    val answers = mutableStateMapOf<String, List<String>>()
    val flags = mutableStateMapOf<String, Boolean>()
    val reveals = mutableStateMapOf<String, AnswerResponse>()
    var saveState by mutableStateOf(SaveState.SAVED)
        private set
    var remaining by mutableStateOf<Int?>(null)
        private set
    var reachedEnd by mutableStateOf(false)
        private set
    var showReview by mutableStateOf(false)
    var walk by mutableStateOf<List<Int>?>(null)
        private set
    var submitting by mutableStateOf(false)
        private set
    var submitError by mutableStateOf<String?>(null)
    var submittedId by mutableStateOf<String?>(null)
        private set
    var timeUp by mutableStateOf(false)
        private set
    var checking by mutableStateOf<String?>(null)
        private set

    private val dirty = mutableSetOf<String>()
    /** Practice answers already on the server when the attempt was opened (re-shown on resume). */
    private val resumed = mutableSetOf<String>()
    private val saveLock = Mutex()
    private var saveJob: Job? = null

    val mode: ExamMode get() = payload?.attempt?.examMode ?: ExamMode.PRACTICE
    val questions: List<Question> get() = payload?.questions.orEmpty()

    init { load() }

    fun load() {
        loadError = null
        viewModelScope.launch {
            try {
                val p = api.attempt(attemptId)
                if (p.attempt.submittedAt != null) { submittedId = p.attempt.id; return@launch }
                if (p.questions.isEmpty()) { loadError = "This attempt has no questions."; return@launch }
                p.attempt.responses.forEach { (qid, r) ->
                    answers[qid] = r.answer
                    if (r.answer.isNotEmpty()) resumed += qid
                    if (r.flagged == true) flags[qid] = true
                }
                payload = p
                // Resume at the first unanswered question.
                index = p.questions.indexOfFirst { !isAnswered(it) }.takeIf { it >= 0 } ?: 0
                reachedEnd = p.questions.all { isAnswered(it) }
                if (p.attempt.examMode == ExamMode.EXAM) startClock(p.attempt.remainingSec ?: 0)
            } catch (e: ApiException) {
                loadError = e.message
            }
        }
    }

    private fun startClock(seconds: Int) {
        val deadline = SystemClock.elapsedRealtime() + seconds * 1000L
        remaining = seconds
        viewModelScope.launch {
            while (true) {
                val left = ((deadline - SystemClock.elapsedRealtime()) / 1000L).toInt().coerceAtLeast(0)
                remaining = left
                if (left <= 0) {
                    if (submittedId == null) { timeUp = true; submit() }
                    break
                }
                delay(500)
            }
        }
    }

    fun isAnswered(q: Question): Boolean {
        val a = answers[q.id].orEmpty()
        return if (q.questionType == QuestionType.ORDERING) a.isNotEmpty() && a.size == stepsOf(q).size else a.isNotEmpty()
    }

    private fun isComplete(q: Question, a: List<String>): Boolean = when (q.questionType) {
        QuestionType.MULTI -> a.size == (q.selectCount ?: 2)
        QuestionType.ORDERING -> a.size == stepsOf(q).size
        else -> a.isNotEmpty()
    }

    val answeredCount: Int get() = questions.count { isAnswered(it) }
    val flaggedCount: Int get() = questions.count { flags[it.id] == true }
    val incompleteCount: Int get() = questions.size - answeredCount

    fun select(q: Question, optionId: String) {
        if (reveals.containsKey(q.id) || submittedId != null) return
        val current = answers[q.id].orEmpty()
        val next = when (q.questionType) {
            QuestionType.MULTI -> when {
                optionId in current -> current - optionId
                current.size >= (q.selectCount ?: 2) -> current.drop(1) + optionId // replace the oldest pick
                else -> current + optionId
            }
            else -> listOf(optionId)
        }
        setAnswer(q, next)
    }

    fun setAnswer(q: Question, answer: List<String>) {
        if (reveals.containsKey(q.id) || submittedId != null) return
        answers[q.id] = answer
        resumed -= q.id
        dirty += q.id
        // Exam mode saves every change straight away; Practice saves on Check (or when moving on).
        if (mode == ExamMode.EXAM) scheduleSave()
    }

    /** Practice mode: an answer can be checked once it is complete (both picks / every step). */
    fun canCheck(q: Question): Boolean =
        mode == ExamMode.PRACTICE && !reveals.containsKey(q.id) && checking == null && isComplete(q, answers[q.id].orEmpty())

    /** Practice mode "Check answer": save it and show whether it was right. */
    fun check(q: Question) {
        if (canCheck(q)) reveal(q, answers[q.id].orEmpty())
    }

    /** Practice mode after a resume: re-show the answer for a question answered earlier. */
    fun ensureReveal(q: Question) {
        if (mode != ExamMode.PRACTICE || reveals.containsKey(q.id) || checking == q.id || q.id !in resumed) return
        reveal(q, answers[q.id].orEmpty())
    }

    /** Practice mode: save the answer and show whether it was right. */
    private fun reveal(q: Question, answer: List<String>) {
        checking = q.id
        viewModelScope.launch {
            try {
                saveLock.withLock { reveals[q.id] = api.answer(attemptId, q.id, answer, flags[q.id]) }
                dirty -= q.id
                saveState = SaveState.SAVED
            } catch (e: ApiException) {
                dirty += q.id
                saveState = SaveState.ERROR
            } finally {
                checking = null
            }
        }
    }

    private fun scheduleSave() {
        saveJob?.cancel()
        saveJob = viewModelScope.launch {
            delay(600)
            flush()
        }
    }

    /** Sends every unsaved answer. Returns false if any failed. */
    suspend fun flush(): Boolean = saveLock.withLock {
        if (dirty.isEmpty()) return@withLock true
        saveState = SaveState.SAVING
        var ok = true
        for (qid in dirty.toList()) {
            try {
                api.answer(attemptId, qid, answers[qid].orEmpty(), flags[qid])
                dirty -= qid
            } catch (e: ApiException) {
                ok = false
            }
        }
        saveState = if (ok) SaveState.SAVED else SaveState.ERROR
        ok
    }

    fun toggleFlag(q: Question) {
        val now = !(flags[q.id] ?: false)
        flags[q.id] = now
        viewModelScope.launch {
            try { api.mark(attemptId, q.id, now) } catch (e: ApiException) { saveState = SaveState.ERROR }
        }
    }

    private fun afterMove() { viewModelScope.launch { flush() } }

    fun next() {
        val w = walk
        if (w != null) {
            val pos = w.indexOf(index)
            if (pos in 0 until w.lastIndex) index = w[pos + 1] else { walk = null; showReview = true }
        } else if (index < questions.lastIndex) {
            index++
        } else {
            reachedEnd = true
            showReview = true
        }
        afterMove()
    }

    fun previous() {
        val w = walk
        if (w != null) {
            val pos = w.indexOf(index)
            if (pos > 0) index = w[pos - 1]
        } else if (index > 0) index--
        afterMove()
    }

    fun jumpTo(i: Int) {
        walk = null
        showReview = false
        index = i.coerceIn(0, questions.lastIndex)
        afterMove()
    }

    fun startWalk(kind: ReviewWalk) {
        val list = questions.indices.filter { i ->
            val q = questions[i]
            when (kind) {
                ReviewWalk.ALL -> true
                ReviewWalk.FLAGGED -> flags[q.id] == true
                ReviewWalk.INCOMPLETE -> !isAnswered(q)
            }
        }
        if (list.isEmpty()) return
        walk = list
        index = list.first()
        showReview = false
    }

    fun openReview() {
        reachedEnd = true
        walk = null
        showReview = true
        afterMove()
    }

    fun submit() {
        if (submitting || submittedId != null) return
        submitting = true
        submitError = null
        viewModelScope.launch {
            try {
                saveJob?.cancel()
                flush()
                api.submit(attemptId)
                submittedId = attemptId
            } catch (e: ApiException) {
                submitError = e.message
            } finally {
                submitting = false
            }
        }
    }
}
