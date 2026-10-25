package com.tertiaryinfotech.aiexams.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tertiaryinfotech.aiexams.data.ApiException
import com.tertiaryinfotech.aiexams.data.AttemptResponse
import com.tertiaryinfotech.aiexams.data.ExamMode
import com.tertiaryinfotech.aiexams.data.Question
import com.tertiaryinfotech.aiexams.data.QuestionType
import com.tertiaryinfotech.aiexams.ui.SessionViewModel
import com.tertiaryinfotech.aiexams.ui.theme.ExamColors
import kotlinx.coroutines.launch

private enum class ReviewFilter { ALL, MISSED, FLAGGED }

/** Same scoring rule as the server: exact set match, exact sequence for ordering. */
private fun isCorrect(q: Question, answer: List<String>): Boolean {
    val correct = q.correct ?: return false
    return if (q.questionType == QuestionType.ORDERING) answer == correct
    else answer.isNotEmpty() && answer.toSet() == correct.toSet()
}

/**
 * Score report: correct / total with PASS / FAIL, domains weakest first, then
 * every question with the right answer in green and a wrong pick in red.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ResultsScreen(session: SessionViewModel, attemptId: String, onBack: () -> Unit, onRetake: (String) -> Unit) {
    val scope = rememberCoroutineScope()
    var data by remember { mutableStateOf<AttemptResponse?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var filter by rememberSaveable { mutableStateOf(ReviewFilter.ALL) }
    var retaking by remember { mutableStateOf(false) }
    var retakeError by remember { mutableStateOf<String?>(null) }

    suspend fun load() {
        error = null
        try { data = session.api.attempt(attemptId) } catch (e: ApiException) { error = e.message }
    }
    LaunchedEffect(attemptId) { load() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Score report", fontWeight = FontWeight.Bold) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") } },
            )
        },
    ) { padding ->
        val d = data
        when {
            d == null && error == null -> Column(Modifier.padding(padding)) { LoadingState() }
            d == null -> Column(Modifier.padding(padding)) {
                MessageState("Couldn't load results", error ?: "", actionLabel = "Try again", onAction = { scope.launch { load() } })
            }
            else -> {
                val mode = d.attempt.examMode
                val responses = d.attempt.responses
                val total = d.result?.total ?: d.questions.size
                val correctCount = d.result?.correctCount ?: d.questions.count { isCorrect(it, responses[it.id]?.answer.orEmpty()) }
                val score = d.result?.score?.toInt() ?: d.attempt.score?.toInt() ?: 0
                val passed = d.attempt.passed ?: (score >= d.exam.passingScore)
                val missed = d.questions.filter { !isCorrect(it, responses[it.id]?.answer.orEmpty()) }
                val flagged = d.questions.filter { responses[it.id]?.flagged == true }
                val shown = when (filter) {
                    ReviewFilter.ALL -> d.questions
                    ReviewFilter.MISSED -> missed
                    ReviewFilter.FLAGGED -> flagged
                }
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(padding),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item {
                        AppCard(Modifier.fillMaxWidth()) {
                            Eyebrow(d.exam.code.replace(Regex("-P\\d+$"), ""))
                            Text(d.exam.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(top = 2.dp))
                            Text(
                                (if (d.attempt.isTeaser) "Free teaser" else if (mode == ExamMode.EXAM) "Exam mode" else "Practice mode") +
                                    " · " + formatDayTime(d.attempt.submittedAt ?: d.attempt.startedAt),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Row(Modifier.padding(top = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text("$correctCount / $total", fontSize = 40.sp, fontWeight = FontWeight.Black)
                                    Text("$score% · pass mark ${d.exam.passingScore}%", style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Pill(
                                    if (passed) "PASS" else "FAIL",
                                    if (passed) ExamColors.pass else ExamColors.fail,
                                    if (passed) ExamColors.passContainer else ExamColors.failContainer,
                                )
                            }
                            if (!d.attempt.isTeaser) {
                                Button(
                                    onClick = {
                                        retaking = true
                                        scope.launch {
                                            try { onRetake(session.api.startAttempt(d.exam.id, mode).attemptId) }
                                            catch (e: ApiException) { retakeError = e.message }
                                            finally { retaking = false }
                                        }
                                    },
                                    enabled = !retaking,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth().padding(top = 16.dp).height(52.dp),
                                ) {
                                    if (retaking) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                                    else {
                                        Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Text("  Retake exam")
                                    }
                                }
                            }
                        }
                    }

                    val domains = d.result?.perDomain.orEmpty().entries
                        .sortedBy { (_, s) -> if (s.total == 0) 1f else s.correct.toFloat() / s.total }
                    if (domains.isNotEmpty()) item {
                        AppCard(Modifier.fillMaxWidth()) {
                            Text("Performance by exam domain", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text("Weakest first", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            var targetShown = false
                            domains.forEach { (name, s) ->
                                val p = if (s.total == 0) 0 else Math.round(s.correct * 100f / s.total)
                                val misses = s.total - s.correct
                                val target = !targetShown && misses >= 2
                                if (target) targetShown = true
                                Row(Modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(name, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                    Text("${s.correct}/${s.total}", style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                if (target) {
                                    Pill("NEXT STUDY TARGET", ExamColors.fail, ExamColors.failContainer, Modifier.padding(top = 4.dp))
                                }
                                ProgressBar(p / 100f, if (p >= d.exam.passingScore) ExamColors.pass else ExamColors.fail, Modifier.padding(top = 6.dp))
                            }
                        }
                    }

                    item {
                        Text("Review your answers", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(top = 8.dp))
                        Row(Modifier.horizontalScroll(rememberScrollState()).padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(selected = filter == ReviewFilter.ALL, onClick = { filter = ReviewFilter.ALL }, label = { Text("All (${d.questions.size})") })
                            FilterChip(selected = filter == ReviewFilter.MISSED, onClick = { filter = ReviewFilter.MISSED }, label = { Text("Missed (${missed.size})") })
                            FilterChip(selected = filter == ReviewFilter.FLAGGED, onClick = { filter = ReviewFilter.FLAGGED }, label = { Text("Flagged (${flagged.size})") })
                        }
                    }
                    if (shown.isEmpty()) item {
                        Text(if (filter == ReviewFilter.MISSED) "No missed questions — nice work." else "No flagged questions.",
                            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    itemsIndexed(shown, key = { _, q -> q.id }) { _, q ->
                        ReviewCard(d.questions.indexOf(q) + 1, q, responses[q.id]?.answer.orEmpty(), responses[q.id]?.flagged == true)
                    }
                    item { Column(Modifier.navigationBarsPadding()) {} }
                }
            }
        }
    }

    retakeError?.let {
        AlertDialog(
            onDismissRequest = { retakeError = null },
            title = { Text("Couldn't start a retake") },
            text = { Text(it) },
            confirmButton = { TextButton(onClick = { retakeError = null }) { Text("OK") } },
        )
    }
}

@Composable
private fun ReviewCard(number: Int, q: Question, answer: List<String>, flagged: Boolean) {
    val correct = q.correct.orEmpty()
    val right = isCorrect(q, answer)
    AppCard(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Question $number", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f))
            if (flagged) Icon(Icons.Filled.Flag, contentDescription = "Flagged", tint = ExamColors.flag, modifier = Modifier.size(18.dp).padding(end = 4.dp))
            Pill(
                if (answer.isEmpty()) "UNANSWERED" else if (right) "CORRECT" else "INCORRECT",
                if (right) ExamColors.pass else ExamColors.fail,
                if (right) ExamColors.passContainer else ExamColors.failContainer,
            )
        }
        Text(q.stem, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium, modifier = Modifier.padding(top = 8.dp, bottom = 10.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (q.questionType == QuestionType.ORDERING) {
                OrderingInput(q, answer, enabled = false, correct = correct) {}
            } else {
                q.options.forEachIndexed { i, opt ->
                    val sel = opt.id in answer
                    OptionRow(
                        letter = letterFor(i),
                        text = opt.text,
                        selected = sel,
                        multi = q.questionType == QuestionType.MULTI,
                        mark = when { opt.id in correct -> Mark.CORRECT; sel -> Mark.WRONG; else -> Mark.NONE },
                        enabled = false,
                    ) {}
                }
            }
        }
        Column(Modifier.padding(top = 12.dp)) {
            ExplanationCard(q, correct, isCorrect = null, explanation = q.explanation, references = q.references)
        }
    }
}
