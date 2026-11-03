package com.tertiaryinfotech.aiexams.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.Link
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.tertiaryinfotech.aiexams.data.Question
import com.tertiaryinfotech.aiexams.data.QuestionOption
import com.tertiaryinfotech.aiexams.data.QuestionType
import com.tertiaryinfotech.aiexams.ui.theme.BrandPrimary
import com.tertiaryinfotech.aiexams.ui.theme.ExamColors
import com.tertiaryinfotech.aiexams.ui.theme.Ink
import com.tertiaryinfotech.aiexams.ui.theme.Line
import com.tertiaryinfotech.aiexams.ui.theme.MutedInk
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

/** How an option is drawn once the answer is known. */
enum class Mark { NONE, CORRECT, WRONG }

/**
 * An answer option, drawn like the iOS runner: radio / checkbox icon, then a
 * green tick for the key and a red cross for a wrong pick once revealed.
 */
@Composable
fun OptionRow(
    text: String,
    selected: Boolean,
    multi: Boolean,
    revealed: Boolean = false,
    isKey: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val tint = when {
        !revealed -> BrandPrimary
        isKey -> ExamColors.pass
        selected -> ExamColors.fail
        else -> MutedInk
    }
    val highlighted = selected || (revealed && isKey)
    val icon: ImageVector = when {
        revealed && isKey -> Icons.Filled.CheckCircle
        revealed && selected -> Icons.Filled.Cancel
        multi -> if (selected && !revealed) Icons.Filled.CheckBox else Icons.Filled.CheckBoxOutlineBlank
        else -> if (selected && !revealed) Icons.Filled.RadioButtonChecked else Icons.Filled.RadioButtonUnchecked
    }
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (highlighted) tint.copy(alpha = 0.10f) else Color.White,
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (highlighted) tint else Line),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .semantics { this.selected = selected }
            .clickable(enabled = enabled, role = if (multi) Role.Checkbox else Role.RadioButton, onClick = onClick),
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.Top) {
            Icon(icon, contentDescription = null, tint = if (highlighted) tint else MutedInk, modifier = Modifier.size(24.dp))
            Text(text, style = MaterialTheme.typography.bodyLarge, color = Ink, modifier = Modifier.padding(start = 12.dp).weight(1f))
        }
    }
}

/** "Select TWO answers." style hint for multiple-select and sequencing questions. */
fun selectHint(q: Question): String? = when (q.questionType) {
    QuestionType.MULTI -> "Select ${numberWord(q.selectCount ?: 2)} answers."
    QuestionType.ORDERING -> "Tap the steps in the correct order. Tap a step again to remove it."
    else -> null
}

private fun numberWord(n: Int) = listOf("ZERO", "ONE", "TWO", "THREE", "FOUR", "FIVE", "SIX").getOrElse(n) { n.toString() }

/** Steps shown as Step 1…N; for older payloads without `steps`, the options order. */
fun stepsOf(q: Question): List<QuestionOption> = q.steps ?: q.options

fun stepNumber(q: Question, id: String): Int = stepsOf(q).indexOfFirst { it.id == id } + 1

/** "3 → 1 → 2" (step numbers). */
fun sequenceText(q: Question, ids: List<String>): String =
    ids.map { stepNumber(q, it) }.filter { it > 0 }.joinToString(" → ").ifEmpty { "—" }

/**
 * Sequencing input (iOS OrderingInput): tap steps in order to build the
 * sequence; tap a step again to remove it. Clear starts over.
 */
@Composable
fun OrderingInput(q: Question, answer: List<String>, locked: Boolean, onChange: (List<String>) -> Unit) {
    val steps = stepsOf(q)
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        steps.forEachIndexed { i, step ->
            val pos = answer.indexOf(step.id)
            val on = pos >= 0
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (on) BrandPrimary.copy(alpha = 0.08f) else Color.White,
                border = BorderStroke(1.dp, if (on) BrandPrimary else Line),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .clickable(enabled = !locked) { onChange(if (on) answer - step.id else answer + step.id) },
            ) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.Top) {
                    Box(Modifier.size(30.dp).background(if (on) BrandPrimary else Line, CircleShape), contentAlignment = Alignment.Center) {
                        if (on) Text("${pos + 1}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                    Column(Modifier.padding(start = 12.dp).weight(1f)) {
                        Text("Step ${i + 1}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = MutedInk)
                        Text(step.text, style = MaterialTheme.typography.bodyLarge, color = Ink)
                    }
                }
            }
        }
        if (answer.isNotEmpty()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Your order: ${sequenceText(q, answer)}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f))
                if (!locked) TextButton(onClick = { onChange(emptyList()) }, modifier = Modifier.heightIn(min = 44.dp)) { Text("Clear") }
            }
        }
    }
}

/** Practice mode's answer box after Check (iOS revealBox). */
@Composable
fun RevealBox(q: Question, isCorrect: Boolean, correct: List<String>?, explanation: String?, references: JsonElement?) {
    AppCard(Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(if (isCorrect) Icons.Filled.CheckCircle else Icons.Filled.Cancel, null, tint = if (isCorrect) ExamColors.pass else ExamColors.fail)
                Text(if (isCorrect) "Correct" else "Not quite", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold,
                    color = if (isCorrect) ExamColors.pass else ExamColors.fail, modifier = Modifier.padding(start = 6.dp))
            }
            if (q.questionType == QuestionType.ORDERING && correct != null) {
                Text("Correct order: ${sequenceText(q, correct)}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            }
            if (q.domain.isNotBlank()) DomainChip(q.domain)
            if (!explanation.isNullOrBlank()) Text(explanation, style = MaterialTheme.typography.bodyMedium)
            References(references)
        }
    }
}

/** Tappable reference links ("link" icon + label), as on the iOS score report. */
@Composable
fun References(references: JsonElement?) {
    val context = LocalContext.current
    parseReferences(references).forEach { (label, url) ->
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 36.dp)
                .clickable { runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri())) } },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Filled.Link, contentDescription = null, tint = BrandPrimary, modifier = Modifier.size(16.dp))
            Text(label, style = MaterialTheme.typography.bodySmall, color = BrandPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 6.dp))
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
