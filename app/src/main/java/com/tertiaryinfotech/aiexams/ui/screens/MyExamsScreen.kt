package com.tertiaryinfotech.aiexams.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material.icons.outlined.LibraryBooks
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tertiaryinfotech.aiexams.data.ApiException
import com.tertiaryinfotech.aiexams.data.ExamMode
import com.tertiaryinfotech.aiexams.ui.OwnedExam
import com.tertiaryinfotech.aiexams.ui.SessionViewModel
import com.tertiaryinfotech.aiexams.ui.theme.AppBackground
import com.tertiaryinfotech.aiexams.ui.theme.ExamColors
import com.tertiaryinfotech.aiexams.ui.theme.Ink
import com.tertiaryinfotech.aiexams.ui.theme.MutedInk
import kotlinx.coroutines.launch
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.ui.input.nestedscroll.nestedScroll

/**
 * My Exams: every practice exam the account owns, with best/latest score and
 * one tap into Exam mode (timed, primary) or Practice mode. An unfinished
 * attempt resumes instead of starting over — same as the iOS app.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyExamsScreen(session: SessionViewModel, openAttempt: (String) -> Unit) {
    val state = session.exams
    val scope = rememberCoroutineScope()
    var starting by remember { mutableStateOf<String?>(null) } // "$examId:$mode"
    var startError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) { state.refresh() }

    fun start(exam: OwnedExam, mode: ExamMode) {
        val resume = if (mode == ExamMode.EXAM) exam.resumeExam else exam.resumePractice
        if (resume != null) { openAttempt(resume.id); return }
        if (starting != null) return
        starting = "${exam.examId}:${mode.apiValue}"
        scope.launch {
            try {
                openAttempt(session.api.startAttempt(exam.examId, mode).attemptId)
            } catch (e: ApiException) {
                startError = e.message
            } finally {
                starting = null
            }
        }
    }

    val titleScroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    Scaffold(
        modifier = Modifier.nestedScroll(titleScroll.nestedScrollConnection),
        topBar = { LargeTitleBar("My Exams", titleScroll) },
        contentWindowInsets = WindowInsets(0),
    ) { padding ->
        val exams = state.ownedExams
        PullToRefreshBox(
            isRefreshing = state.isLoading && state.library != null,
            onRefresh = { scope.launch { state.refresh() } },
            modifier = Modifier.fillMaxSize().padding(padding),
        ) {
            when {
                state.library == null && state.error == null -> LoadingState("Loading your exams…")
                state.library == null -> MessageState(
                    "Couldn't load your exams", state.error ?: "Please try again.",
                    icon = Icons.Filled.WifiOff,
                    actionLabel = "Try again", onAction = { scope.launch { state.refresh() } },
                )
                exams.isEmpty() -> MessageState(
                    title = "No practice exams yet",
                    description = "Practice exams linked to ${session.user?.email ?: "your account"} appear here. Pull down to refresh.",
                    icon = Icons.Outlined.LibraryBooks,
                )
                else -> LazyColumn(
                    contentPadding = readableContentPadding(),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    val name = session.user?.name?.trim().orEmpty()
                    if (name.isNotEmpty()) item {
                        Text(
                            "Welcome back, ${name.substringBefore(' ')}",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    items(exams, key = { it.examId }) { exam ->
                        ExamCard(
                            exam = exam,
                            startingMode = starting?.takeIf { it.startsWith(exam.examId + ":") }?.substringAfter(":"),
                            busy = starting != null,
                            onExam = { start(exam, ExamMode.EXAM) },
                            onPractice = { start(exam, ExamMode.PRACTICE) },
                        )
                    }
                }
            }
        }
    }

    startError?.let {
        AlertDialog(
            onDismissRequest = { startError = null },
            title = { Text("Couldn't start the exam") },
            text = { Text(it) },
            confirmButton = { TextButton(onClick = { startError = null }) { Text("OK") } },
        )
    }
}

@Composable
private fun ExamCard(
    exam: OwnedExam,
    startingMode: String?,
    busy: Boolean,
    onExam: () -> Unit,
    onPractice: () -> Unit,
) {
    AppCard(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            CodeBadge(exam.code)
            Text(
                exam.vendorName,
                style = MaterialTheme.typography.labelMedium,
                color = MutedInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 8.dp).weight(1f),
            )
        }
        Text(
            exam.title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(top = 14.dp),
        )
        Text(
            "${exam.questionCount} questions · ${exam.durationMinutes} min in Exam mode",
            style = MaterialTheme.typography.bodyMedium,
            color = MutedInk,
            modifier = Modifier.padding(top = 4.dp),
        )

        val summary = exam.summary
        if (summary != null && summary.attemptCount > 0) {
            Row(Modifier.fillMaxWidth().padding(top = 14.dp)) {
                StatBlock("Best", pct(summary.best), Modifier.weight(1f), valueColor = goodColor(summary.best, summary.passingScore))
                StatBlock("Latest", pct(summary.latest), Modifier.weight(1f), valueColor = goodColor(summary.latest, summary.passingScore))
                StatBlock("Attempts", summary.attemptCount.toString(), Modifier.weight(1f))
            }
        }

        Column(Modifier.padding(top = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            PrimaryButton(
                if (exam.resumeExam != null) "Resume Exam mode" else "Start Exam mode (timed)",
                busy = startingMode == ExamMode.EXAM.apiValue,
                enabled = !busy,
                icon = Icons.Filled.Timer,
                onClick = onExam,
            )
            SecondaryButton(
                if (exam.resumePractice != null) "Resume Practice mode" else "Start Practice mode",
                busy = startingMode == ExamMode.PRACTICE.apiValue,
                enabled = !busy,
                icon = Icons.Outlined.Lightbulb,
                onClick = onPractice,
            )
        }
    }
}

/** iOS colours a score green only once it reaches the pass mark. */
fun goodColor(score: Int?, passMark: Int) = if ((score ?: -1) >= passMark) ExamColors.pass else Ink

/** iOS large title: big and left-aligned, collapsing into the bar as the list scrolls. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LargeTitleBar(title: String, scrollBehavior: TopAppBarScrollBehavior) {
    LargeTopAppBar(
        title = { Text(title, fontWeight = FontWeight.Bold) },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = AppBackground, scrolledContainerColor = AppBackground),
        scrollBehavior = scrollBehavior,
    )
}
