package com.tertiaryinfotech.aiexams.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.outlined.LibraryBooks
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tertiaryinfotech.aiexams.data.ApiException
import com.tertiaryinfotech.aiexams.data.ExamMode
import com.tertiaryinfotech.aiexams.ui.OwnedExam
import com.tertiaryinfotech.aiexams.ui.SessionViewModel
import com.tertiaryinfotech.aiexams.ui.theme.ExamColors
import kotlinx.coroutines.launch

/**
 * The practice exams this account owns, each with one-tap Exam mode (timed,
 * the default) and Practice mode. An unfinished attempt resumes instead of
 * starting over.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyExamsScreen(session: SessionViewModel, openAttempt: (String) -> Unit) {
    val state = session.exams
    val scope = rememberCoroutineScope()
    var confirmExam by remember { mutableStateOf<OwnedExam?>(null) }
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

    Scaffold(
        topBar = { TopAppBar(title = { Text("My Exams", fontWeight = FontWeight.Bold) }) },
        contentWindowInsets = WindowInsets(0),
    ) { padding ->
        val exams = state.ownedExams
        PullToRefreshBox(
            isRefreshing = state.isLoading && state.library != null,
            onRefresh = { scope.launch { state.refresh() } },
            modifier = Modifier.fillMaxSize().padding(padding),
        ) {
            when {
                state.library == null && state.error == null -> LoadingState()
                state.library == null -> MessageState(
                    "Couldn't load your exams", state.error ?: "Try again.",
                    actionLabel = "Try again", onAction = { scope.launch { state.refresh() } },
                )
                exams.isEmpty() -> MessageState(
                    title = "No practice exams yet",
                    description = "Practice exams on your Tertiary Exams account appear here. " +
                        "Signed in as ${session.user?.email ?: "—"}.",
                    icon = Icons.Outlined.LibraryBooks,
                    actionLabel = "Refresh",
                    onAction = { scope.launch { state.refresh() } },
                )
                else -> LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    item {
                        Text(
                            "Choose a mode. Exam mode is timed like the real test; Practice mode shows the answer and explanation after each question.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    items(exams, key = { it.examId }) { exam ->
                        ExamCard(
                            exam = exam,
                            startingMode = starting?.takeIf { it.startsWith(exam.examId + ":") }?.substringAfter(":"),
                            onExam = { if (exam.resumeExam != null) start(exam, ExamMode.EXAM) else confirmExam = exam },
                            onPractice = { start(exam, ExamMode.PRACTICE) },
                        )
                    }
                }
            }
        }
    }

    confirmExam?.let { exam ->
        AlertDialog(
            onDismissRequest = { confirmExam = null },
            icon = { Icon(Icons.Filled.Timer, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
            title = { Text("Start Exam mode?") },
            text = {
                Text(
                    "${exam.questionCount} questions · ${exam.durationMinutes} minutes.\n\n" +
                        "Like the real test: answers and explanations are shown at the end, and the exam submits " +
                        "itself when time runs out. The clock keeps running if you leave the app."
                )
            },
            confirmButton = {
                Button(onClick = { confirmExam = null; start(exam, ExamMode.EXAM) }) { Text("Start exam") }
            },
            dismissButton = { TextButton(onClick = { confirmExam = null }) { Text("Cancel") } },
        )
    }

    startError?.let {
        AlertDialog(
            onDismissRequest = { startError = null },
            title = { Text("Couldn't start") },
            text = { Text(it) },
            confirmButton = { TextButton(onClick = { startError = null }) { Text("OK") } },
        )
    }
}

@Composable
private fun ExamCard(
    exam: OwnedExam,
    startingMode: String?,
    onExam: () -> Unit,
    onPractice: () -> Unit,
) {
    AppCard(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Eyebrow(exam.code)
            Spacer(Modifier.width(8.dp))
            Text(
                exam.vendorName,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
        }
        Text(
            exam.title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(top = 4.dp),
        )
        Text(
            "${exam.questionCount} questions · ${exam.durationMinutes} min",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 2.dp),
        )

        val summary = exam.summary
        if (summary != null && (summary.best != null || summary.latest != null)) {
            Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                StatBlock("Best", pct(summary.best), valueColor = scoreColor(summary.best, summary.passingScore))
                StatBlock("Latest", pct(summary.latest), valueColor = scoreColor(summary.latest, summary.passingScore))
                StatBlock("Attempts", summary.attemptCount.toString())
            }
        } else if (exam.lastAttempt == null) {
            Text(
                "Not attempted yet",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp),
            )
        }

        Row(Modifier.padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
                onClick = onExam,
                enabled = startingMode == null,
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 12.dp),
                modifier = Modifier.weight(1f).height(52.dp),
            ) {
                if (startingMode == "EXAM") Spinner()
                else {
                    Icon(Icons.Filled.Timer, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (exam.resumeExam != null) "Resume exam" else "Exam mode", maxLines = 1)
                }
            }
            OutlinedButton(
                onClick = onPractice,
                enabled = startingMode == null,
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 12.dp),
                modifier = Modifier.weight(1f).height(52.dp),
            ) {
                if (startingMode == "PRACTICE") Spinner()
                else {
                    Icon(
                        if (exam.resumePractice != null) Icons.Filled.PlayArrow else Icons.AutoMirrored.Filled.MenuBook,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(if (exam.resumePractice != null) "Resume practice" else "Practice mode", maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun Spinner() {
    Box(Modifier.size(20.dp)) { CircularProgressIndicator(strokeWidth = 2.dp) }
}

@Composable
fun scoreColor(score: Int?, passMark: Int) = when {
    score == null -> MaterialTheme.colorScheme.onSurface
    score >= passMark -> ExamColors.pass
    else -> ExamColors.fail
}

