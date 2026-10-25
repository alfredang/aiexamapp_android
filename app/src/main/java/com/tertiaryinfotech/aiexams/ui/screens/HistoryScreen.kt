package com.tertiaryinfotech.aiexams.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.History
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tertiaryinfotech.aiexams.data.ExamMode
import com.tertiaryinfotech.aiexams.data.ExamSummary
import com.tertiaryinfotech.aiexams.data.HistoryAttempt
import com.tertiaryinfotech.aiexams.ui.SessionViewModel
import com.tertiaryinfotech.aiexams.ui.theme.ExamColors
import kotlinx.coroutines.launch

/**
 * Exam history: per-exam best / average / latest and weak domains, then every
 * attempt. Submitted attempts open the score report; unfinished ones resume.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(session: SessionViewModel, openResults: (String) -> Unit, openAttempt: (String) -> Unit) {
    val state = session.exams
    val scope = rememberCoroutineScope()
    var filter by rememberSaveable { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) { state.refresh() }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Exam history", fontWeight = FontWeight.Bold) }) },
        contentWindowInsets = WindowInsets(0),
    ) { padding ->
        val history = state.history
        PullToRefreshBox(
            isRefreshing = state.isLoading && history != null,
            onRefresh = { scope.launch { state.refresh() } },
            modifier = Modifier.fillMaxSize().padding(padding),
        ) {
            when {
                history == null && state.error == null -> LoadingState()
                history == null -> MessageState(
                    "Couldn't load your history", state.error ?: "Try again.",
                    actionLabel = "Try again", onAction = { scope.launch { state.refresh() } },
                )
                history.attempts.isEmpty() -> MessageState(
                    "No attempts yet",
                    "Start an exam from My Exams — your scores and domain breakdown will appear here.",
                    icon = Icons.Outlined.History,
                )
                else -> {
                    val exams = history.exams.filter { it.attemptCount > 0 }
                    val selected = exams.firstOrNull { it.examId == filter }
                    val list = history.attempts.filter { selected == null || it.examId == selected.examId }
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        if (exams.size > 1) item {
                            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(selected = selected == null, onClick = { filter = null },
                                    label = { Text("All exams · ${history.attempts.size}") })
                                exams.forEach { e ->
                                    FilterChip(selected = selected?.examId == e.examId, onClick = { filter = e.examId },
                                        label = { Text("${e.code} · ${e.attemptCount}") })
                                }
                            }
                        }
                        val summaries = if (selected != null) listOf(selected) else exams
                        items(summaries, key = { "s-" + it.examId }) { SummaryCard(it, onClick = { filter = it.examId }) }
                        item {
                            Text(
                                if (selected != null) "${selected.code} attempts" else "All attempts",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(top = 8.dp),
                            )
                        }
                        item {
                            AppCard(Modifier.fillMaxWidth()) {
                                list.forEachIndexed { i, a ->
                                    if (i > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                    AttemptRow(a, showExam = selected == null, onClick = {
                                        if (!a.inProgress) openResults(a.id) else if (canResume(a)) openAttempt(a.id)
                                    })
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun canResume(a: HistoryAttempt): Boolean =
    a.inProgress && (a.examMode == ExamMode.PRACTICE || (parseIso(a.expiresAt)?.time ?: 0L) > System.currentTimeMillis() + 5_000)

@Composable
private fun SummaryCard(e: ExamSummary, onClick: () -> Unit) {
    AppCard(Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Eyebrow(e.code)
        Text(e.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 4.dp))
        Row(Modifier.padding(top = 12.dp).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            StatBlock("Best", pct(e.best), valueColor = scoreColor(e.best, e.passingScore))
            StatBlock("Average", pct(e.average), valueColor = scoreColor(e.average, e.passingScore))
            StatBlock("Latest", pct(e.latest), valueColor = scoreColor(e.latest, e.passingScore))
        }
        Text(
            "${e.attemptCount} ${if (e.attemptCount == 1) "attempt" else "attempts"} · pass mark ${e.passingScore}%",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp),
        )
        if (e.domains.isNotEmpty()) {
            Text("Performance by exam domain", style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 14.dp, bottom = 6.dp))
            e.domains.take(4).forEach { d ->
                val p = if (d.total == 0) 0 else Math.round(d.correct * 100f / d.total)
                val weak = p < e.passingScore
                Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(d.name, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                    Text("$p% · ${d.correct}/${d.total}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                ProgressBar(p / 100f, if (weak) ExamColors.fail else ExamColors.pass, Modifier.padding(top = 4.dp))
            }
            if (e.domains.size > 4) {
                Text("Weakest domains shown first.", style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp))
            }
        }
    }
}

@Composable
fun AttemptRow(a: HistoryAttempt, showExam: Boolean, onClick: () -> Unit) {
    val resumable = canResume(a)
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .clickable(enabled = !a.inProgress || resumable, onClick = onClick)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                (if (showExam) a.examCode + " · " else "") + when {
                    a.isTeaser -> "Free teaser"
                    a.examMode == ExamMode.EXAM -> "Exam mode"
                    else -> "Practice mode"
                },
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
            )
            Text(formatDayTime(a.startedAt), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Column(horizontalAlignment = Alignment.End) {
            when {
                a.inProgress -> Pill(
                    if (resumable) "RESUME" else "EXPIRED",
                    MaterialTheme.colorScheme.onSurfaceVariant, MaterialTheme.colorScheme.surfaceVariant,
                )
                else -> {
                    Pill(
                        if (a.passed == true) "PASS" else "FAIL",
                        if (a.passed == true) ExamColors.pass else ExamColors.fail,
                        if (a.passed == true) ExamColors.passContainer else ExamColors.failContainer,
                    )
                    Text("${pct(a.score)} · ${a.correct}/${a.total}", style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
                }
            }
        }
        if (!a.inProgress || resumable) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
