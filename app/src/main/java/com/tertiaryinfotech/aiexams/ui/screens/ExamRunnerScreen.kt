package com.tertiaryinfotech.aiexams.ui.screens

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.tertiaryinfotech.aiexams.data.ExamMode
import com.tertiaryinfotech.aiexams.data.Question
import com.tertiaryinfotech.aiexams.data.QuestionType
import com.tertiaryinfotech.aiexams.ui.ReviewWalk
import com.tertiaryinfotech.aiexams.ui.RunnerViewModel
import com.tertiaryinfotech.aiexams.ui.SaveState
import com.tertiaryinfotech.aiexams.ui.SessionViewModel
import com.tertiaryinfotech.aiexams.ui.theme.ExamColors
import com.tertiaryinfotech.aiexams.ui.theme.Navy
import kotlinx.coroutines.launch

/**
 * Full-screen exam runner for both modes.
 * Exam mode: countdown, no answers until the end, Review Screen only after the
 * last question, submit only when every question is answered, auto-submit at 0.
 * Practice mode: answer + explanation as soon as a question is answered,
 * finish any time.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExamRunnerScreen(
    session: SessionViewModel,
    attemptId: String,
    onExit: () -> Unit,
    onSubmitted: (String) -> Unit,
) {
    val vm: RunnerViewModel = viewModel(
        key = "runner-$attemptId",
        factory = viewModelFactory { initializer { RunnerViewModel(session.api, attemptId) } },
    )
    val scope = rememberCoroutineScope()
    var confirmExit by remember { mutableStateOf(false) }
    var confirmSubmit by remember { mutableStateOf(false) }
    var showSheet by remember { mutableStateOf(false) }

    // Practice / manual submit: go straight to the report. Time's up waits for the dialog.
    LaunchedEffect(vm.submittedId) {
        val id = vm.submittedId
        if (id != null && !vm.timeUp) onSubmitted(id)
    }

    fun exit() = scope.launch { vm.flush(); onExit() }

    // The runner's title bar is navy in both themes: light status-bar icons.
    val view = LocalView.current
    DisposableEffect(view) {
        val window = (view.context as? Activity)?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        val before = controller?.isAppearanceLightStatusBars
        controller?.isAppearanceLightStatusBars = false
        onDispose { if (before != null) controller.isAppearanceLightStatusBars = before }
    }

    BackHandler {
        when {
            vm.showReview && vm.mode == ExamMode.EXAM -> vm.showReview = false
            vm.showReview -> vm.showReview = false
            else -> confirmExit = true
        }
    }

    val payload = vm.payload
    if (payload == null) {
        Scaffold(topBar = {
            TopAppBar(title = { Text("Exam") }, navigationIcon = {
                IconButton(onClick = onExit) { Icon(Icons.Filled.Close, contentDescription = "Close") }
            })
        }) { p ->
            Box(Modifier.padding(p).fillMaxSize()) {
                val err = vm.loadError
                if (err == null) LoadingState() else MessageState("Couldn't open this attempt", err, actionLabel = "Try again", onAction = vm::load)
            }
        }
        return
    }

    val questions = vm.questions
    val q = questions[vm.index.coerceIn(0, questions.lastIndex)]
    val isExam = vm.mode == ExamMode.EXAM
    val lastStep = vm.walk?.let { it.lastOrNull() == vm.index } ?: (vm.index == questions.lastIndex)

    Scaffold(
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Navy, titleContentColor = Color.White,
                    navigationIconContentColor = Color.White, actionIconContentColor = Color.White),
                navigationIcon = {
                    IconButton(onClick = { confirmExit = true }) { Icon(Icons.Filled.Close, contentDescription = "Save and exit") }
                },
                title = {
                    Column {
                        Text(payload.exam.code.replace(Regex("-P\\d+$"), ""), style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            (if (isExam) "Exam mode" else "Practice mode") + " · " +
                                if (vm.showReview) "Review Screen" else "${vm.index + 1} of ${questions.size}",
                            style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.8f),
                            maxLines = 1, overflow = TextOverflow.Ellipsis,
                        )
                    }
                },
                actions = {
                    vm.remaining?.let { left ->
                        Row(
                            Modifier
                                .padding(end = if (!isExam || vm.reachedEnd) 0.dp else 12.dp)
                                .background(if (left < 300) ExamColors.fail else Color.White.copy(alpha = 0.14f), RoundedCornerShape(8.dp))
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Filled.Timer, contentDescription = "Time remaining", modifier = Modifier.size(16.dp), tint = Color.White)
                            Text(" " + formatClock(left), fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    }
                    if (!isExam || vm.reachedEnd) {
                        IconButton(onClick = { if (isExam) vm.openReview() else showSheet = true }) {
                            Icon(Icons.Filled.GridView, contentDescription = if (isExam) "Review Screen" else "All questions")
                        }
                    }
                },
            )
        },
        bottomBar = {
            if (!vm.showReview) {
                Surface(tonalElevation = 3.dp, shadowElevation = 6.dp) {
                    Row(
                        Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = vm::previous,
                            enabled = vm.walk?.let { it.indexOf(vm.index) > 0 } ?: (vm.index > 0),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).height(52.dp),
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
                            Text("  Previous")
                        }
                        if (!isExam && lastStep && vm.walk == null) {
                            Button(onClick = { confirmSubmit = true }, shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f).height(52.dp)) {
                                Text("Finish")
                            }
                        } else {
                            Button(onClick = vm::next, shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f).height(52.dp)) {
                                Text(if (lastStep && (isExam || vm.walk != null)) "Review Screen" else "Next")
                                if (!lastStep) Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.padding(start = 6.dp).size(18.dp))
                            }
                        }
                    }
                }
            }
        },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            LinearProgressIndicator(
                progress = { vm.answeredCount.toFloat() / questions.size },
                modifier = Modifier.fillMaxWidth(),
            )
            StatusStrip(vm)
            if (vm.showReview) {
                if (isExam) ReviewScreen(vm, onSubmit = { confirmSubmit = true })
                else PracticeSummary(vm, onSubmit = { confirmSubmit = true })
            } else {
                QuestionBody(vm, q, isExam)
            }
        }
    }

    if (showSheet) {
        ModalBottomSheet(onDismissRequest = { showSheet = false }) {
            Text("${vm.answeredCount} of ${questions.size} answered · tap a number to jump",
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp))
            Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = { showSheet = false; vm.startWalk(ReviewWalk.FLAGGED) }, enabled = vm.flaggedCount > 0,
                    modifier = Modifier.weight(1f).height(48.dp)) { Text("Review flagged (${vm.flaggedCount})") }
                Button(onClick = { showSheet = false; confirmSubmit = true }, modifier = Modifier.weight(1f).height(48.dp)) { Text("Finish") }
            }
            Column(Modifier.verticalScroll(rememberScrollState())) {
                QuestionGrid(vm, onPick = { vm.jumpTo(it); showSheet = false })
                Spacer(Modifier.navigationBarsPadding().height(16.dp))
            }
        }
    }

    if (confirmExit) {
        AlertDialog(
            onDismissRequest = { confirmExit = false },
            title = { Text("Leave this exam?") },
            text = {
                Text(
                    "Your answers are saved — resume any time from My Exams." +
                        if (isExam) "\n\nThe exam clock keeps running while you're away." else ""
                )
            },
            confirmButton = { TextButton(onClick = { confirmExit = false; exit() }) { Text("Save & exit") } },
            dismissButton = { TextButton(onClick = { confirmExit = false }) { Text("Keep going") } },
        )
    }

    if (confirmSubmit) {
        val blocked = isExam && vm.incompleteCount > 0
        AlertDialog(
            onDismissRequest = { confirmSubmit = false },
            title = { Text(if (isExam) "Submit exam?" else "Finish practice?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Answered: ${vm.answeredCount} of ${questions.size}")
                    if (vm.incompleteCount > 0) Text("Unanswered: ${vm.incompleteCount}", color = ExamColors.fail)
                    if (vm.flaggedCount > 0) Text("Flagged for review: ${vm.flaggedCount}")
                    Text(
                        if (blocked) "Answer every question before submitting."
                        else "You can't change your answers after this.",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                }
            },
            confirmButton = {
                TextButton(enabled = !blocked && !vm.submitting, onClick = { confirmSubmit = false; vm.submit() }) {
                    Text(if (isExam) "Submit Exam" else "Finish and see score")
                }
            },
            dismissButton = { TextButton(onClick = { confirmSubmit = false }) { Text("Cancel") } },
        )
    }

    vm.submitError?.takeIf { !vm.timeUp }?.let { err ->
        AlertDialog(
            onDismissRequest = { vm.submitError = null },
            title = { Text("Couldn't submit") },
            text = { Text("$err\n\nYour answers are saved. Check your connection and try again.") },
            confirmButton = { TextButton(onClick = { vm.submitError = null; vm.submit() }) { Text("Try again") } },
            dismissButton = { TextButton(onClick = { vm.submitError = null }) { Text("Cancel") } },
        )
    }

    if (vm.timeUp) {
        AlertDialog(
            onDismissRequest = {},
            icon = { Icon(Icons.Filled.Timer, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
            title = { Text("Time's up") },
            text = {
                Text(
                    when {
                        vm.submittedId != null -> "Your exam has been submitted."
                        vm.submitError != null -> "We couldn't submit your exam: ${vm.submitError}"
                        else -> "Submitting your exam…"
                    }
                )
            },
            confirmButton = {
                when {
                    vm.submittedId != null -> TextButton(onClick = { onSubmitted(vm.submittedId!!) }) { Text("See your results") }
                    vm.submitError != null -> TextButton(onClick = { vm.submit() }) { Text("Try again") }
                    else -> CircularProgressIndicator(Modifier.size(24.dp))
                }
            },
        )
    }

    if (vm.submitting && !vm.timeUp) {
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.25f)), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
    }
}

@Composable
private fun StatusStrip(vm: RunnerViewModel) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text("${vm.answeredCount} of ${vm.questions.size} answered", style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            when (vm.saveState) {
                SaveState.SAVED -> "Saved"
                SaveState.SAVING -> "Saving…"
                SaveState.ERROR -> "Not saved — will retry"
            },
            style = MaterialTheme.typography.labelMedium,
            color = if (vm.saveState == SaveState.ERROR) ExamColors.fail else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun QuestionBody(vm: RunnerViewModel, q: Question, isExam: Boolean) {
    val scroll = rememberScrollState()
    LaunchedEffect(q.id) { scroll.scrollTo(0); vm.ensureReveal(q) }
    val reveal = vm.reveals[q.id]
    val answer = vm.answers[q.id].orEmpty()
    val flagged = vm.flags[q.id] == true
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(scroll)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Question ${vm.index + 1} of ${vm.questions.size}", style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
            TextButton(onClick = { vm.toggleFlag(q) }, modifier = Modifier.heightIn(min = 48.dp)) {
                Icon(if (flagged) Icons.Filled.Flag else Icons.Outlined.Flag, contentDescription = null,
                    tint = if (flagged) ExamColors.flag else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
                Text(if (flagged) "  Flagged" else "  Flag for review",
                    color = if (flagged) ExamColors.flag else MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Text(q.stem, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium)
        selectHint(q)?.let {
            Text(it, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
        }

        val correct = reveal?.correct
        if (q.questionType == QuestionType.ORDERING) {
            OrderingInput(q, answer, enabled = reveal == null && vm.checking != q.id, correct = correct) { vm.setAnswer(q, it) }
        } else {
            q.options.forEachIndexed { i, opt ->
                val sel = opt.id in answer
                val mark = when {
                    correct == null -> Mark.NONE
                    opt.id in correct -> Mark.CORRECT
                    sel -> Mark.WRONG
                    else -> Mark.NONE
                }
                OptionRow(
                    letter = letterFor(i),
                    text = opt.text,
                    selected = sel,
                    multi = q.questionType == QuestionType.MULTI,
                    mark = mark,
                    enabled = reveal == null && vm.checking != q.id,
                ) { vm.select(q, opt.id) }
            }
        }

        if (vm.checking == q.id) {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { CircularProgressIndicator(Modifier.size(28.dp)) }
        }
        if (!isExam && reveal != null) {
            ExplanationCard(q, reveal.correct.orEmpty(), reveal.isCorrect, reveal.explanation, reveal.references)
        }
        Spacer(Modifier.height(24.dp))
    }
}

/** Exam mode's Review Screen, like the live test. */
@Composable
private fun ReviewScreen(vm: RunnerViewModel, onSubmit: () -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp).navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Review Screen", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text("Summary of reviews and completed", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            CountTile("Completed", vm.answeredCount, ExamColors.pass, Modifier.weight(1f))
            CountTile("Flagged for review", vm.flaggedCount, ExamColors.flag, Modifier.weight(1f))
            if (vm.incompleteCount > 0) CountTile("Incomplete", vm.incompleteCount, ExamColors.fail, Modifier.weight(1f))
        }
        OutlinedButton(onClick = { vm.startWalk(ReviewWalk.FLAGGED) }, enabled = vm.flaggedCount > 0,
            modifier = Modifier.fillMaxWidth().height(52.dp)) { Text("Review flagged questions (${vm.flaggedCount})") }
        if (vm.incompleteCount > 0) {
            OutlinedButton(onClick = { vm.startWalk(ReviewWalk.INCOMPLETE) }, modifier = Modifier.fillMaxWidth().height(52.dp)) {
                Text("Review incomplete (${vm.incompleteCount})")
            }
        }
        OutlinedButton(onClick = { vm.startWalk(ReviewWalk.ALL) }, modifier = Modifier.fillMaxWidth().height(52.dp)) { Text("Review all") }
        Button(onClick = onSubmit, enabled = vm.incompleteCount == 0 && !vm.submitting, modifier = Modifier.fillMaxWidth().height(52.dp)) {
            Text("Submit Exam")
        }
        if (vm.incompleteCount > 0) {
            Text("Answer every question to submit.", style = MaterialTheme.typography.bodySmall, color = ExamColors.fail)
        }
        AppCard(Modifier.fillMaxWidth()) {
            Row(Modifier.fillMaxWidth().padding(bottom = 6.dp)) {
                Text("Question", style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(1f))
                Text("Status", style = MaterialTheme.typography.labelMedium, modifier = Modifier.width(110.dp))
                Text("Flagged", style = MaterialTheme.typography.labelMedium, modifier = Modifier.width(64.dp))
            }
            vm.questions.forEachIndexed { i, q ->
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable { vm.jumpTo(i) },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Question ${i + 1}", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    val done = vm.isAnswered(q)
                    Text(if (done) "Completed" else "Incomplete", style = MaterialTheme.typography.bodyMedium,
                        color = if (done) MaterialTheme.colorScheme.onSurface else ExamColors.fail, modifier = Modifier.width(110.dp))
                    Box(Modifier.width(64.dp)) {
                        if (vm.flags[q.id] == true) Icon(Icons.Filled.Flag, contentDescription = "Flagged", tint = ExamColors.flag)
                    }
                }
            }
        }
    }
}

/** Practice mode's summary (reached from the last question's Review). */
@Composable
private fun PracticeSummary(vm: RunnerViewModel, onSubmit: () -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp).navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("All questions", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        QuestionGrid(vm, onPick = vm::jumpTo)
        Button(onClick = onSubmit, modifier = Modifier.fillMaxWidth().height(52.dp)) { Text("Finish and see score") }
    }
}

@Composable
private fun CountTile(label: String, count: Int, color: Color, modifier: Modifier = Modifier) {
    AppCard(modifier) {
        Text("$count", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = color)
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** Tap-to-jump grid of question numbers (answered / flagged / current). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun QuestionGrid(vm: RunnerViewModel, onPick: (Int) -> Unit) {
    FlowRow(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        vm.questions.forEachIndexed { i, q ->
            val answered = vm.isAnswered(q)
            val reveal = vm.reveals[q.id]
            val bg = when {
                reveal?.isCorrect == true -> ExamColors.passContainer
                reveal?.isCorrect == false -> ExamColors.failContainer
                answered -> MaterialTheme.colorScheme.primaryContainer
                else -> MaterialTheme.colorScheme.surfaceVariant
            }
            Box(
                Modifier
                    .size(48.dp)
                    .background(bg, RoundedCornerShape(10.dp))
                    .clickable { onPick(i) },
                contentAlignment = Alignment.Center,
            ) {
                Text("${i + 1}", fontWeight = if (i == vm.index) FontWeight.Black else FontWeight.Medium)
                if (vm.flags[q.id] == true) {
                    Icon(Icons.Filled.Flag, contentDescription = "Flagged", tint = ExamColors.flag,
                        modifier = Modifier.size(14.dp).align(Alignment.TopEnd).padding(top = 2.dp, end = 2.dp))
                }
            }
        }
    }
}

