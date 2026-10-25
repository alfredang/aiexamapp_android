package com.tertiaryinfotech.aiexams.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.tertiaryinfotech.aiexams.data.Question
import com.tertiaryinfotech.aiexams.data.QuestionOption
import com.tertiaryinfotech.aiexams.data.QuestionType
import com.tertiaryinfotech.aiexams.ui.theme.ExamColors
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

/** How an option is drawn once the answer is known. */
enum class Mark { NONE, CORRECT, WRONG }

@Composable
fun OptionRow(
    letter: String,
    text: String,
    selected: Boolean,
    multi: Boolean,
    mark: Mark = Mark.NONE,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val (border, bg) = when (mark) {
        Mark.CORRECT -> ExamColors.pass to ExamColors.passContainer
        Mark.WRONG -> ExamColors.fail to ExamColors.failContainer
        Mark.NONE -> if (selected) scheme.primary to scheme.primaryContainer.copy(alpha = 0.55f) else scheme.outlineVariant to scheme.surfaceContainerLowest
    }
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = bg,
        border = BorderStroke(if (selected || mark != Mark.NONE) 2.dp else 1.dp, border),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .semantics { this.selected = selected }
            .clickable(enabled = enabled, role = if (multi) Role.Checkbox else Role.RadioButton, onClick = onClick),
    ) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(30.dp)
                    .background(if (selected) border else Color.Transparent, if (multi) RoundedCornerShape(6.dp) else CircleShape)
                    .border(1.5.dp, border, if (multi) RoundedCornerShape(6.dp) else CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                when {
                    mark == Mark.CORRECT && !selected -> Icon(Icons.Filled.Check, null, tint = border, modifier = Modifier.size(18.dp))
                    selected && mark == Mark.WRONG -> Icon(Icons.Filled.Close, null, tint = Color.White, modifier = Modifier.size(18.dp))
                    selected -> Icon(Icons.Filled.Check, null, tint = if (mark == Mark.NONE) scheme.onPrimary else Color.White, modifier = Modifier.size(18.dp))
                    else -> Text(letter, style = MaterialTheme.typography.labelLarge, color = scheme.onSurfaceVariant)
                }
            }
            Text(text, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(start = 14.dp).weight(1f))
        }
    }
}

/** Letter labels A, B, C… for options. */
fun letterFor(index: Int): String = ('A' + index).toString()

/** "Select TWO answers" style hint for multiple-select questions. */
fun selectHint(q: Question): String? = when (q.questionType) {
    QuestionType.MULTI -> "Select ${numberWord(q.selectCount ?: 2)} answers"
    QuestionType.ORDERING -> "Tap the steps in the correct order"
    else -> null
}

private fun numberWord(n: Int) = listOf("ZERO", "ONE", "TWO", "THREE", "FOUR", "FIVE", "SIX").getOrElse(n) { n.toString() }

/** Steps shown as Step 1…N; for older payloads without `steps`, the options order. */
fun stepsOf(q: Question): List<QuestionOption> = q.steps ?: q.options

fun stepNumber(q: Question, id: String): Int = stepsOf(q).indexOfFirst { it.id == id } + 1

/** "Step 3 → Step 1 → Step 2" */
fun sequenceText(q: Question, ids: List<String>): String = ids.joinToString(" → ") { "Step ${stepNumber(q, it)}" }

/**
 * Sequencing input: steps keep fixed Step 1…N labels; tapping a step appends
 * it to the answer sequence. Undo / Clear fix mistakes.
 */
@Composable
fun OrderingInput(q: Question, answer: List<String>, enabled: Boolean, correct: List<String>? = null, onChange: (List<String>) -> Unit) {
    val steps = stepsOf(q)
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        steps.forEachIndexed { i, step ->
            val pos = answer.indexOf(step.id)
            val mark = when {
                correct == null || pos < 0 -> Mark.NONE
                correct.getOrNull(pos) == step.id -> Mark.CORRECT
                else -> Mark.WRONG
            }
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = when (mark) {
                    Mark.CORRECT -> ExamColors.passContainer
                    Mark.WRONG -> ExamColors.failContainer
                    Mark.NONE -> if (pos >= 0) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f) else MaterialTheme.colorScheme.surfaceContainerLowest
                },
                border = BorderStroke(1.dp, if (pos >= 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .clickable(enabled = enabled && pos < 0) { onChange(answer + step.id) },
            ) {
                Row(Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Step ${i + 1}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                        Text(step.text, style = MaterialTheme.typography.bodyLarge)
                    }
                    if (pos >= 0) {
                        Box(
                            Modifier.size(32.dp).background(MaterialTheme.colorScheme.primary, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) { Text("${pos + 1}", color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.Bold) }
                    }
                }
            }
        }
        Text(
            if (answer.isEmpty()) "Your order: tap the first step" else "Your order: ${sequenceText(q, answer)}",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
        )
        if (enabled && answer.isNotEmpty()) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { onChange(answer.dropLast(1)) }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text("  Undo")
                }
                OutlinedButton(onClick = { onChange(emptyList()) }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Clear") }
            }
        }
    }
}

/** The answer box: exam domain chip, correct answer, explanation and references. */
@Composable
fun ExplanationCard(q: Question, correct: List<String>, isCorrect: Boolean?, explanation: String?, references: JsonElement?) {
    val context = LocalContext.current
    AppCard(Modifier.fillMaxWidth()) {
        if (isCorrect != null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(if (isCorrect) Icons.Filled.Check else Icons.Filled.Close, null, tint = if (isCorrect) ExamColors.pass else ExamColors.fail)
                Text(
                    if (isCorrect) "Correct" else "Incorrect",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (isCorrect) ExamColors.pass else ExamColors.fail,
                    modifier = Modifier.padding(start = 6.dp),
                )
            }
        }
        if (q.domain.isNotBlank()) {
            Pill("Exam domain: ${q.domain}", MaterialTheme.colorScheme.onPrimaryContainer, MaterialTheme.colorScheme.primaryContainer,
                Modifier.padding(top = 10.dp))
        }
        val answerText = if (q.questionType == QuestionType.ORDERING) sequenceText(q, correct)
        else correct.mapNotNull { id -> q.options.indexOfFirst { it.id == id }.takeIf { it >= 0 } }.sorted().joinToString(", ") { letterFor(it) }
        if (answerText.isNotEmpty()) {
            Text("Suggested answer: $answerText", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(top = 10.dp))
        }
        if (!explanation.isNullOrBlank()) {
            Text("Why", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 10.dp))
            Text(explanation, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 2.dp))
        }
        val refs = parseReferences(references)
        if (refs.isNotEmpty()) {
            Text("References", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 10.dp))
            refs.forEach { (label, url) ->
                Text(
                    label,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                    textDecoration = TextDecoration.Underline,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 40.dp)
                        .clickable { runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri())) } }
                        .padding(vertical = 8.dp),
                )
            }
        }
    }
}

/**
 * References are stored as URL strings, `{url,label}` objects, or per-option
 * metadata; only valid http(s) links are shown and a bad entry never breaks
 * the screen (same rule as the website's ExplanationView).
 */
fun parseReferences(el: JsonElement?): List<Pair<String, String>> {
    val out = mutableListOf<Pair<String, String>>()
    fun add(url: String?, label: String?) {
        if (url != null && (url.startsWith("https://") || url.startsWith("http://")) && out.none { it.second == url }) {
            out += (label?.takeIf { it.isNotBlank() } ?: url) to url
        }
    }
    fun walk(e: JsonElement?, depth: Int) {
        if (e == null || depth > 3) return
        when (e) {
            is JsonPrimitive -> add(e.contentOrNull, null)
            is JsonArray -> e.forEach { walk(it, depth + 1) }
            is JsonObject -> {
                val url = (e["url"] as? JsonPrimitive)?.contentOrNull
                if (url != null) add(url, (e["label"] as? JsonPrimitive)?.contentOrNull ?: (e["title"] as? JsonPrimitive)?.contentOrNull)
                else e.values.forEach { walk(it, depth + 1) }
            }
        }
    }
    runCatching { walk(el, 0) }
    return out
}
