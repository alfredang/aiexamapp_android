package com.tertiaryinfotech.aiexams.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tertiaryinfotech.aiexams.data.ExamMode
import com.tertiaryinfotech.aiexams.data.ExamSummary
import com.tertiaryinfotech.aiexams.data.HistoryAttempt
import com.tertiaryinfotech.aiexams.ui.SessionViewModel
import com.tertiaryinfotech.aiexams.ui.theme.BrandHighlight
import com.tertiaryinfotech.aiexams.ui.theme.BrandPrimary
import com.tertiaryinfotech.aiexams.ui.theme.Ink
import com.tertiaryinfotech.aiexams.ui.theme.Line
import com.tertiaryinfotech.aiexams.ui.theme.MutedInk
import com.tertiaryinfotech.aiexams.ui.theme.Navy
import kotlinx.coroutines.launch
import java.util.Locale
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.ui.input.nestedscroll.nestedScroll

/**
 * Exam history: per-certification best / average / latest and domain weak
 * spots, then every attempt. Submitted attempts open the score report;
 * unfinished ones reopen the runner (which submits an expired exam).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(session: SessionViewModel, openResults: (String) -> Unit, openAttempt: (String) -> Unit) {
    val state = session.exams
    val scope = rememberCoroutineScope()
    var filter by rememberSaveable { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) { state.refresh() }

    val titleScroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    Scaffold(
        modifier = Modifier.nestedScroll(titleScroll.nestedScrollConnection),
        topBar = { LargeTitleBar("History", titleScroll) },
        contentWindowInsets = WindowInsets(0),
    ) { padding ->
        val history = state.history
        PullToRefreshBox(
            isRefreshing = state.isLoading && history != null,
            onRefresh = { scope.launch { state.refresh() } },
            modifier = Modifier.fillMaxSize().padding(padding),
        ) {
            val attempts = history?.attempts.orEmpty().filter { !it.isTeaser }
            when {
                history == null && state.error == null -> LoadingState("Loading history…")
                history == null -> MessageState(
                    "Couldn't load history", state.error ?: "Please try again.",
                    icon = Icons.Filled.WifiOff,
                    actionLabel = "Try again", onAction = { scope.launch { state.refresh() } },
                )
                attempts.isEmpty() -> MessageState(
                    "No attempts yet",
                    "Finish a practice exam and your scores show up here.",
                    icon = Icons.AutoMirrored.Filled.ShowChart,
                )
                else -> {
                    val exams = history.exams.filter { e -> attempts.any { it.examId == e.examId } }
                    val selected = exams.firstOrNull { it.examId == filter }
                    val shown = attempts.filter { selected == null || it.examId == selected.examId }
                    LazyColumn(
                        contentPadding = readableContentPadding(),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        if (exams.size > 1) item {
                            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Chip("All · ${attempts.size}", selected == null) { filter = null }
                                exams.forEach { e -> Chip("${e.code} · ${e.attemptCount}", selected?.examId == e.examId) { filter = e.examId } }
                            }
                        }
                        items(if (selected != null) listOf(selected) else exams, key = { "s-" + it.examId }) { SummaryCard(it) }
                        item {
                            Text("Attempts", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(top = 4.dp))
                        }
                        item {
                            Card(
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(containerColor = Color.White),
                                border = BorderStroke(1.dp, Line),
                            ) {
                                shown.forEachIndexed { i, a ->
                                    if (i > 0) HorizontalDivider(color = Line, modifier = Modifier.padding(start = 16.dp))
                                    AttemptRow(a, showExam = selected == null && exams.size > 1, onClick = {
                                        if (a.inProgress) openAttempt(a.id) else openResults(a.id)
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

/** Navy when selected, white with a hairline otherwise (iOS history chips). */
@Composable
private fun Chip(title: String, selected: Boolean, onClick: () -> Unit) {
    Text(
        title,
        style = MaterialTheme.typography.bodyMedium,
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.SemiBold,
        color = if (selected) Color.White else Ink,
        modifier = Modifier
            .heightIn(min = 40.dp)
            .background(if (selected) Navy else Color.White, CircleShape)
            .border(1.dp, if (selected) Navy else Line, CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
    )
}

@Composable
private fun SummaryCard(e: ExamSummary) {
    AppCard(Modifier.fillMaxWidth()) {
        Text(e.vendorName.uppercase(Locale.ROOT), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = MutedInk)
        Text(e.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 4.dp))
        Row(Modifier.padding(top = 12.dp).fillMaxWidth()) {
            StatBlock("Best", pct(e.best), Modifier.weight(1f), valueColor = goodColor(e.best, e.passingScore))
            StatBlock("Average", pct(e.average), Modifier.weight(1f), valueColor = goodColor(e.average, e.passingScore))
            StatBlock("Latest", pct(e.latest), Modifier.weight(1f), valueColor = goodColor(e.latest, e.passingScore))
        }
        val weak = e.domains.filter { it.total > 0 && Math.round(it.correct * 100f / it.total) < e.passingScore }.take(3)
        if (weak.isNotEmpty()) {
            Text("Focus on", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 12.dp))
            weak.forEach { d -> DomainBar(d.name, d.correct, d.total, e.passingScore, Modifier.padding(top = 8.dp)) }
        }
        Text("Pass mark ${e.passingScore}%", style = MaterialTheme.typography.labelMedium, color = MutedInk, modifier = Modifier.padding(top = 12.dp))
    }
}

@Composable
fun AttemptRow(a: HistoryAttempt, showExam: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            if (showExam) {
                Text(a.examCode, style = MaterialTheme.typography.labelMedium, fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold, color = BrandPrimary)
            }
            Text(if (a.examMode == ExamMode.EXAM) "Exam mode" else "Practice mode",
                style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            formatDayTime(a.startedAt).takeIf { it.isNotEmpty() }?.let {
                Text(it, style = MaterialTheme.typography.labelMedium, color = MutedInk)
            }
        }
        if (a.inProgress) {
            Pill(if (canResume(a)) "Resume" else "Unfinished", BrandHighlight, BrandHighlight.copy(alpha = 0.18f))
        } else {
            Column(horizontalAlignment = Alignment.End) {
                Text(pct(a.score), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text("${a.correct}/${a.total}", style = MaterialTheme.typography.labelMedium, color = MutedInk)
            }
            PassBadge(a.passed == true, compact = true)
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MutedInk, modifier = Modifier.size(20.dp))
    }
}

private fun canResume(a: HistoryAttempt): Boolean =
    a.inProgress && (a.examMode == ExamMode.PRACTICE || (parseIso(a.expiresAt)?.time ?: 0L) > System.currentTimeMillis() + 5_000)
