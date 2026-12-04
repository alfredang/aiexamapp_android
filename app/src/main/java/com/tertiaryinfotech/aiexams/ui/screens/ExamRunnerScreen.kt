package com.tertiaryinfotech.aiexams.ui.screens

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.tertiaryinfotech.aiexams.data.ExamMode
import com.tertiaryinfotech.aiexams.data.Question
import com.tertiaryinfotech.aiexams.data.QuestionType
import com.tertiaryinfotech.aiexams.ui.ReviewWalk
import com.tertiaryinfotech.aiexams.ui.RunnerViewModel
import com.tertiaryinfotech.aiexams.ui.SessionViewModel
import com.tertiaryinfotech.aiexams.ui.theme.AppBackground
import com.tertiaryinfotech.aiexams.ui.theme.BrandHighlight
import com.tertiaryinfotech.aiexams.ui.theme.BrandPrimary
import com.tertiaryinfotech.aiexams.ui.theme.BrandSecondary
import com.tertiaryinfotech.aiexams.ui.theme.ExamColors
import com.tertiaryinfotech.aiexams.ui.theme.Ink
import com.tertiaryinfotech.aiexams.ui.theme.Line
import com.tertiaryinfotech.aiexams.ui.theme.MutedInk
import com.tertiaryinfotech.aiexams.ui.theme.Navy
import kotlinx.coroutines.launch
import androidx.compose.foundation.text.selection.SelectionContainer

/**
 * Full-screen attempt for both modes, laid out like the iOS runner: a navy
 * test-centre title bar and status bar (timer, answered count), the question,
 * then Previous / Next.
 * Exam mode: countdown, Review Screen after the last question, submit only
 * when every question is answered, auto-submit at 0.
 * Practice mode: "Check answer" shows right / wrong, the explanation and the
 * exam domain; jump anywhere from the question grid; finish any time.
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

    // Submitted (by the candidate or by the clock): straight to the score report.
    LaunchedEffect(vm.submittedId) { vm.submittedId?.let(onSubmitted) }

    fun exit() = scope.launch { vm.flush(); onExit() }

    // The navy title bar needs light status-bar icons.
    val view = LocalView.current
    DisposableEffect(view) {
        val window = (view.context as? Activity)?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        val before = controller?.isAppearanceLightStatusBars
        controller?.isAppearanceLightStatusBars = false
        onDispose { if (before != null) controller.isAppearanceLightStatusBars = before }
    }

    BackHandler {
        if (vm.showReview) vm.showReview = false else confirmExit = true
    }

    val payload = vm.payload
    val isExam = vm.mode == ExamMode.EXAM

    Scaffold(
        containerColor = AppBackground,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Navy, titleContentColor = Color.White),
                navigationIcon = {
                    TextButton(onClick = { if (payload == null) onExit() else confirmExit = true }, enabled = !vm.submitting) {
                        Text(if (payload == null) "Close" else "Exit", color = Color.White, style = MaterialTheme.typography.titleMedium)
                    }
                },
                title = {
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(payload?.exam?.code?.replace(Regex("-P\\d+$"), "").orEmpty(), style = MaterialTheme.typography.titleSmall,
                            fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (payload != null) {
                            Text(if (isExam) "Exam mode" else "Practice mode", style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.75f))
                        }
                    }
                },
                actions = {
                    when {
                        payload == null -> Spacer(Modifier.width(64.dp))
                        isExam && vm.reachedEnd && !vm.showReview -> TextButton(onClick = vm::openReview) {
                            Text("Review", color = Color.White, style = MaterialTheme.typography.titleMedium)
                        }
                        !isExam -> TextButton(onClick = { confirmSubmit = true }, enabled = !vm.submitting) {
                            Text("Finish", color = Color.White, style = MaterialTheme.typography.titleMedium)
                        }
                        else -> Spacer(Modifier.width(64.dp))
                    }
                },
            )
        },
        bottomBar = {
            if (payload != null && !vm.showReview) {
                val q = vm.questions[vm.index.coerceIn(0, vm.questions.lastIndex)]
                NavBar(vm, q, isExam, onFinish = { confirmSubmit = true })
            }
        },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            if (payload == null) {
                val err = vm.loadError
                if (err == null) LoadingState("Opening exam…")
                else MessageState("Couldn't open this exam", err, actionLabel = "Try again", onAction = vm::load)
                return@Column
            }
            StatusBar(vm, isExam, onGrid = { showSheet = true })
            if (vm.showReview && isExam) {
                ReviewScreen(vm, onSubmit = { confirmSubmit = true })
            } else {
                QuestionBody(vm, vm.questions[vm.index.coerceIn(0, vm.questions.lastIndex)])
            }
        }
    }

    if (showSheet) {
        ModalBottomSheet(onDismissRequest = { showSheet = false }, sheetState = rememberModalBottomSheetState(), containerColor = Color.White) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Questions", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                TextButton(onClick = { showSheet = false }) { Text("Close") }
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
            title = { Text("Save and exit?") },
            text = {
                Text(
                    if (isExam) "Your answers are saved. The exam timer keeps running while you're away."
                    else "Your answers are saved. Resume from My Exams any time."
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
            title = { Text(if (isExam) "Submit your exam?" else "Finish this practice?") },
            text = {
                Text(
                    "${vm.answeredCount} answered · ${vm.incompleteCount} unanswered · ${vm.flaggedCount} flagged" +
                        if (blocked) "\n\nAnswer every question to submit." else ""
                )
            },
            confirmButton = {
                TextButton(enabled = !blocked && !vm.submitting, onClick = { confirmSubmit = false; vm.submit() }) {
                    Text(if (isExam) "Submit Exam" else "Finish and see results")
                }
            },
            dismissButton = { TextButton(onClick = { confirmSubmit = false }) { Text("Keep going") } },
        )
    }

    // Not while locked: a dialog opened now would sit above the lock view.
    vm.submitError?.takeIf { !session.isLocked }?.let { err ->
        AlertDialog(
            onDismissRequest = { vm.submitError = null },
            title = { Text("Something went wrong") },
            text = { Text("$err\n\nYour answers are saved. Check your connection and try again.") },
            confirmButton = { TextButton(onClick = { vm.submitError = null; vm.submit() }) { Text("Try again") } },
            dismissButton = { TextButton(onClick = { vm.submitError = null }) { Text("Cancel") } },
        )
    }

    if (vm.timeUp && vm.submitError == null) TimeUpOverlay()
    else if (vm.submitting) {
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.25f)), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
    }
}

/** Navy strip under the title bar: countdown (orange in the last 5 min), answered count, question grid. */
@Composable
private fun StatusBar(vm: RunnerViewModel, isExam: Boolean, onGrid: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 44.dp).background(Navy).padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (isExam) {
            val left = vm.remaining ?: 0
            val color = if (left <= 300) BrandHighlight else Color.White
            Row(Modifier.semantics(mergeDescendants = true) { contentDescription = "Time remaining ${formatClock(left)}" },
                verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Timer, contentDescription = null, tint = color, modifier = Modifier.size(18.dp))
                Text(formatClock(left), style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = TabularDigits),
                    fontWeight = FontWeight.SemiBold, color = color, modifier = Modifier.padding(start = 6.dp))
            }
        }
        Spacer(Modifier.weight(1f))
        Text("${vm.answeredCount}/${vm.questions.size} answered", style = MaterialTheme.typography.bodyMedium,
            color = Color.White.copy(alpha = 0.85f))
        if (!isExam) {
            IconButton(onClick = onGrid) { Icon(Icons.Filled.Apps, contentDescription = "All questions", tint = Color.White) }
        }
    }
}

@Composable
private fun QuestionBody(vm: RunnerViewModel, q: Question) {
    val scroll = rememberScrollState()
    LaunchedEffect(q.id) { scroll.scrollTo(0); vm.ensureReveal(q) }
    val reveal = vm.reveals[q.id]
    val answer = vm.answers[q.id].orEmpty()
    val flagged = vm.flags[q.id] == true
    val locked = reveal != null || vm.checking == q.id
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(scroll)
            .readableWidth()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Question ${vm.index + 1} of ${vm.questions.size}", style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold, color = MutedInk, modifier = Modifier.weight(1f))
            val tint = if (flagged) BrandHighlight else MutedInk
            Row(
                Modifier
                    .heightIn(min = 36.dp)
                    .background(tint.copy(alpha = 0.12f), RoundedCornerShape(50))
                    .clickable { vm.toggleFlag(q) }
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(if (flagged) Icons.Filled.Flag else Icons.Outlined.Flag, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
                Text(if (flagged) "Flagged" else "Flag for review", style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold, color = tint, modifier = Modifier.padding(start = 4.dp))
            }
        }
        SelectionContainer {
            Text(q.stem, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium, color = Ink)
        }
        selectHint(q)?.let {
            Text(it, style = MaterialTheme.typography.bodyMedium, color = BrandPrimary, fontWeight = FontWeight.SemiBold)
        }

        if (q.questionType == QuestionType.ORDERING) {
            OrderingInput(q, answer, locked = locked) { vm.setAnswer(q, it) }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                q.options.forEach { opt ->
                    OptionRow(
                        text = opt.text,
                        selected = opt.id in answer,
                        multi = q.questionType == QuestionType.MULTI,
                        revealed = reveal?.correct != null,
                        isKey = reveal?.correct?.contains(opt.id) == true,
                        enabled = !locked,
                    ) { vm.select(q, opt.id) }
                }
            }
        }

        if (reveal != null) {
            RevealBox(q, reveal.isCorrect == true, reveal.correct, reveal.explanation, reveal.references)
        }
    }
}

/** Check answer (Practice), then Previous / Next — Next becomes Review Screen / Finish at the end. */
@Composable
private fun NavBar(vm: RunnerViewModel, q: Question, isExam: Boolean, onFinish: () -> Unit) {
    val walk = vm.walk
    val first = walk?.let { it.indexOf(vm.index) <= 0 } ?: (vm.index == 0)
    val last = walk?.let { it.lastOrNull() == vm.index } ?: (vm.index == vm.questions.lastIndex)
    Surface(color = Color.White, shadowElevation = 6.dp) {
        Column(
            Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (!isExam && vm.reveals[q.id] == null) {
                PrimaryButton(
                    "Check answer",
                    busy = vm.checking == q.id,
                    enabled = vm.canCheck(q),
                    tint = BrandSecondary,
                    modifier = Modifier.widthIn(max = 720.dp),
                ) { vm.check(q) }
            }
            Row(Modifier.widthIn(max = 720.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SecondaryButton("Previous", enabled = !first, icon = Icons.AutoMirrored.Filled.ArrowBack,
                    modifier = Modifier.weight(1f), onClick = vm::previous)
                PrimaryButton(
                    when {
                        !last -> "Next"
                        isExam -> "Review Screen"
                        else -> "Finish"
                    },
                    trailingIcon = if (last) null else Icons.AutoMirrored.Filled.ArrowForward,
                    modifier = Modifier.weight(1f),
                ) { if (last && !isExam) onFinish() else vm.next() }
            }
        }
    }
}

/** Exam mode's Review Screen, like the live test. */
@Composable
private fun ReviewScreen(vm: RunnerViewModel, onSubmit: () -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp).navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column {
            Text("Review Screen", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text("Summary of reviews and completed", style = MaterialTheme.typography.bodyMedium, color = MutedInk)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            CountTile("Completed", vm.answeredCount, ExamColors.pass, Modifier.weight(1f))
            CountTile("Flagged for review", vm.flaggedCount, BrandHighlight, Modifier.weight(1f))
            if (vm.incompleteCount > 0) CountTile("Incomplete", vm.incompleteCount, ExamColors.fail, Modifier.weight(1f))
        }
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (vm.flaggedCount > 0) {
                SecondaryButton("Review Flagged (${vm.flaggedCount})", tint = BrandHighlight) { vm.startWalk(ReviewWalk.FLAGGED) }
            }
            if (vm.incompleteCount > 0) {
                SecondaryButton("Review Incomplete (${vm.incompleteCount})", tint = ExamColors.fail) { vm.startWalk(ReviewWalk.INCOMPLETE) }
            }
            SecondaryButton("Review All") { vm.startWalk(ReviewWalk.ALL) }
            PrimaryButton("Submit Exam", busy = vm.submitting, enabled = vm.incompleteCount == 0, onClick = onSubmit)
            if (vm.incompleteCount > 0) {
                Text("Answer every question to submit. Time still counts down.", style = MaterialTheme.typography.bodySmall, color = MutedInk)
            }
        }
        Card(
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            border = androidx.compose.foundation.BorderStroke(1.dp, Line),
        ) {
            vm.questions.forEachIndexed { i, q ->
                if (i > 0) HorizontalDivider(color = Line, modifier = Modifier.padding(start = 16.dp))
                val done = vm.isAnswered(q)
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable { vm.jumpTo(i) }.padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Question ${i + 1}", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                    if (vm.flags[q.id] == true) {
                        Icon(Icons.Filled.Flag, contentDescription = "Flagged", tint = BrandHighlight, modifier = Modifier.padding(end = 8.dp).size(18.dp))
                    }
                    Text(if (done) "Completed" else "Incomplete", style = MaterialTheme.typography.bodyMedium,
                        color = if (done) ExamColors.pass else ExamColors.fail)
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MutedInk, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}

@Composable
private fun CountTile(label: String, count: Int, color: Color, modifier: Modifier = Modifier) {
    AppCard(modifier, padding = PaddingValues(12.dp)) {
        Text("$count", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = color)
        Text(label, style = MaterialTheme.typography.labelMedium, color = MutedInk)
    }
}

/** Practice question grid: green / red once checked, blue when answered, current outlined. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun QuestionGrid(vm: RunnerViewModel, onPick: (Int) -> Unit) {
    FlowRow(
        Modifier.fillMaxWidth().padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        vm.questions.forEachIndexed { i, q ->
            val reveal = vm.reveals[q.id]
            val tint = when {
                reveal != null -> if (reveal.isCorrect == true) ExamColors.pass else ExamColors.fail
                vm.isAnswered(q) -> BrandPrimary
                else -> MutedInk
            }
            Box(
                Modifier
                    .size(56.dp)
                    .background(tint.copy(alpha = 0.15f), RoundedCornerShape(10.dp))
                    .border(2.dp, if (i == vm.index) BrandPrimary else Color.Transparent, RoundedCornerShape(10.dp))
                    .clickable { onPick(i) },
                contentAlignment = Alignment.Center,
            ) {
                Text("${i + 1}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = Ink)
                if (vm.flags[q.id] == true) {
                    Icon(Icons.Filled.Flag, contentDescription = "Flagged", tint = BrandHighlight,
                        modifier = Modifier.align(Alignment.TopEnd).padding(4.dp).size(12.dp))
                }
            }
        }
    }
}

@Composable
private fun TimeUpOverlay() {
    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.55f)).clickable(enabled = true) {}, contentAlignment = Alignment.Center) {
        Column(
            Modifier.padding(32.dp).background(Color.White, RoundedCornerShape(16.dp)).padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Icon(Icons.Filled.Alarm, contentDescription = null, tint = BrandHighlight, modifier = Modifier.size(44.dp))
            Text("Time's up", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text("Your exam is being submitted.", color = MutedInk)
            CircularProgressIndicator()
        }
    }
}
