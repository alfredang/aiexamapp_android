package com.tertiaryinfotech.aiexams.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tertiaryinfotech.aiexams.data.ApiException
import com.tertiaryinfotech.aiexams.data.AttemptResponse
import com.tertiaryinfotech.aiexams.data.ExamMode
import com.tertiaryinfotech.aiexams.data.Question
import com.tertiaryinfotech.aiexams.data.QuestionType
import com.tertiaryinfotech.aiexams.ui.SessionViewModel
import com.tertiaryinfotech.aiexams.ui.theme.AppBackground
import com.tertiaryinfotech.aiexams.ui.theme.BrandHighlight
import com.tertiaryinfotech.aiexams.ui.theme.BrandPrimary
import com.tertiaryinfotech.aiexams.ui.theme.ExamColors
import com.tertiaryinfotech.aiexams.ui.theme.Ink
import com.tertiaryinfotech.aiexams.ui.theme.Line
import com.tertiaryinfotech.aiexams.ui.theme.MutedInk
import kotlinx.coroutines.launch

private enum class ReviewFilter(val label: String) { ALL("All"), MISSED("Missed"), FLAGGED("Flagged") }

/** Display only — the score itself always comes from the server. Exact set match; exact sequence for ordering. */
private fun isCorrect(q: Question, answer: List<String>): Boolean {
    val key = q.correct ?: return false
    if (answer.isEmpty()) return false
    return if (q.questionType == QuestionType.ORDERING) answer == key else answer.toSet() == key.toSet()
}

/**
 * Score report (iOS ResultsView): correct/total with PASS/FAIL, domains weakest
 * first, and every question reviewed against the answer key (All / Missed / Flagged).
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
        containerColor = AppBackground,
        topBar = {
            TopAppBar(
                title = { Text("Results", fontWeight = FontWeight.SemiBold) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Done") } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = AppBackground),
            )
        },
    ) { padding ->
        val d = data
        when {
            d == null && error == null -> Column(Modifier.padding(padding)) { LoadingState("Scoring…") }
            d == null -> Column(Modifier.padding(padding)) {
                MessageState("Couldn't load results", error ?: "", icon = Icons.Filled.WifiOff,
                    actionLabel = "Try again", onAction = { scope.launch { load() } })
            }
            else -> {
                val mode = d.attempt.examMode
                val responses = d.attempt.responses
                val total = d.result?.total ?: d.questions.size
                val correctCount = d.result?.correctCount ?: d.questions.count { isCorrect(it, responses[it.id]?.answer.orEmpty()) }
                val score = Math.round(d.result?.score ?: d.attempt.score ?: 0.0).toInt()
                val passed = d.attempt.passed ?: (score >= d.exam.passingScore)
                val domains = d.result?.perDomain.orEmpty().entries
                    .sortedBy { (_, s) -> s.correct.toFloat() / maxOf(s.total, 1) }
                val shown = d.questions.withIndex().filter { (_, q) ->
                    when (filter) {
                        ReviewFilter.ALL -> true
                        ReviewFilter.MISSED -> !isCorrect(q, responses[q.id]?.answer.orEmpty())
                        ReviewFilter.FLAGGED -> responses[q.id]?.flagged == true
                    }
                }
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(padding),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    item {
                        AppCard(Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text(
                                    d.exam.code.replace(Regex("-P\\d+$"), "") + " · " + if (mode == ExamMode.EXAM) "Exam mode" else "Practice mode",
                                    style = MaterialTheme.typography.labelMedium, fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold, color = BrandPrimary,
                                )
                                Text(d.exam.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text("$correctCount / $total", fontSize = 44.sp, fontWeight = FontWeight.Bold)
                                        Text("$score% · pass mark ${d.exam.passingScore}%", style = MaterialTheme.typography.bodyMedium, color = MutedInk)
                                    }
                                    PassBadge(passed)
                                }
                                if (!d.attempt.isTeaser) {
                                    PrimaryButton("Retake exam", busy = retaking, icon = Icons.Filled.Refresh) {
                                        retaking = true
                                        scope.launch {
                                            try { onRetake(session.api.startAttempt(d.exam.id, mode).attemptId) }
                                            catch (e: ApiException) { retakeError = e.message }
                                            finally { retaking = false }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (domains.isNotEmpty()) item {
                        AppCard(Modifier.fillMaxWidth()) {
                            Text("By exam domain", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Text("Weakest first", style = MaterialTheme.typography.labelMedium, color = MutedInk)
                            domains.forEach { (name, s) ->
                                DomainBar(name, s.correct, s.total, d.exam.passingScore, Modifier.padding(top = 12.dp))
                                if (s.total - s.correct >= 2) {
                                    Text("NEXT STUDY TARGET", style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Black, color = ExamColors.fail, modifier = Modifier.padding(top = 4.dp))
                                }
                            }
                        }
                    }

                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("Review your answers", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(top = 4.dp))
                            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                                ReviewFilter.entries.forEachIndexed { i, f ->
                                    SegmentedButton(
                                        selected = filter == f,
                                        onClick = { filter = f },
                                        shape = SegmentedButtonDefaults.itemShape(i, ReviewFilter.entries.size),
                                        colors = SegmentedButtonDefaults.colors(activeContainerColor = Color.White, activeContentColor = Ink),
                                        icon = {},
                                    ) { Text(f.label) }
                                }
                            }
                        }
                    }
                    if (shown.isEmpty()) item {
                        Text(if (filter == ReviewFilter.MISSED) "No missed questions — nice work." else "No flagged questions.",
                            style = MaterialTheme.typography.bodyMedium, color = MutedInk, modifier = Modifier.padding(vertical = 8.dp))
                    }
                    items(shown, key = { it.value.id }) { (i, q) ->
                        val r = responses[q.id]
                        ReviewCard(i + 1, q, r?.answer.orEmpty(), r?.flagged == true)
                    }
                    item { Column(Modifier.navigationBarsPadding()) {} }
                }
            }
        }
    }

    retakeError?.let {
        AlertDialog(
            onDismissRequest = { retakeError = null },
            title = { Text("Couldn't start a new attempt") },
            text = { Text(it) },
            confirmButton = { TextButton(onClick = { retakeError = null }) { Text("OK") } },
        )
    }
}

@Composable
private fun ReviewCard(number: Int, q: Question, answer: List<String>, flagged: Boolean) {
    val key = q.correct.orEmpty()
    val right = isCorrect(q, answer)
    AppCard(Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Question $number", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = MutedInk)
                if (flagged) Icon(Icons.Filled.Flag, contentDescription = "Flagged", tint = BrandHighlight, modifier = Modifier.padding(start = 6.dp).size(18.dp))
                Row(Modifier.weight(1f), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                    val tint = if (right) ExamColors.pass else ExamColors.fail
                    Icon(if (right) Icons.Filled.CheckCircle else Icons.Filled.Cancel, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
                    Text(if (answer.isEmpty()) "Unanswered" else if (right) "Correct" else "Incorrect",
                        style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = tint, modifier = Modifier.padding(start = 4.dp))
                }
            }
            Text(q.stem, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)

            if (q.questionType == QuestionType.ORDERING) {
                stepsOf(q).forEachIndexed { i, step -> Text("Step ${i + 1}. ${step.text}", style = MaterialTheme.typography.bodyMedium) }
                Text("Your order: ${sequenceText(q, answer)}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold,
                    color = if (right) ExamColors.pass else ExamColors.fail)
                Text("Correct order: ${sequenceText(q, key)}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold,
                    color = ExamColors.pass)
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    q.options.forEach { opt ->
                        val isKey = opt.id in key
                        val picked = opt.id in answer
                        val tint = when { isKey -> ExamColors.pass; picked -> ExamColors.fail; else -> MutedInk }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isKey || picked) tint.copy(alpha = 0.08f) else Color.White,
                            border = BorderStroke(1.dp, if (isKey || picked) tint else Line.copy(alpha = 0.5f)),
                        ) {
                            Row(Modifier.fillMaxWidth().padding(10.dp), verticalAlignment = Alignment.Top) {
                                Icon(
                                    when { isKey -> Icons.Filled.CheckCircle; picked -> Icons.Filled.Cancel; else -> Icons.Filled.RadioButtonUnchecked },
                                    contentDescription = null, tint = tint, modifier = Modifier.size(20.dp),
                                )
                                Text(opt.text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(start = 10.dp).weight(1f))
                                if (picked) {
                                    Text("Your answer", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = tint,
                                        modifier = Modifier.padding(start = 6.dp))
                                }
                            }
                        }
                    }
                }
            }

            Column(
                Modifier.fillMaxWidth().background(AppBackground, RoundedCornerShape(10.dp)).padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (q.domain.isNotBlank()) DomainChip(q.domain)
                if (!q.explanation.isNullOrBlank()) {
                    Text("Why", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Black, color = MutedInk)
                    Text(q.explanation, style = MaterialTheme.typography.bodyMedium)
                }
                References(q.references)
            }
        }
    }
}
