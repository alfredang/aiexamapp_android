package com.tertiaryinfotech.aiexams.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.tertiaryinfotech.aiexams.ui.theme.BrandPrimary
import com.tertiaryinfotech.aiexams.ui.theme.BrandSecondary
import com.tertiaryinfotech.aiexams.ui.theme.ExamColors
import com.tertiaryinfotech.aiexams.ui.theme.Line
import com.tertiaryinfotech.aiexams.ui.theme.MutedInk
import com.tertiaryinfotech.aiexams.ui.theme.Navy
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp

/** White card with a hairline border and soft shadow, like the website's cards (iOS `appCard`). */
@Composable
fun AppCard(
    modifier: Modifier = Modifier,
    padding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    Card(
        modifier = modifier.shadow(3.dp, RoundedCornerShape(12.dp), ambientColor = Navy.copy(alpha = 0.08f), spotColor = Navy.copy(alpha = 0.08f)),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, Line),
    ) {
        Column(Modifier.padding(padding), content = content)
    }
}

/** Full-width filled button, 50dp tall, 8dp corners (iOS PrimaryButtonStyle). */
@Composable
fun PrimaryButton(
    label: String,
    busy: Boolean = false,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
    tint: Color = BrandPrimary,
    icon: ImageVector? = null,
    trailingIcon: ImageVector? = null,
    onClick: () -> Unit,
) {
    Button(
        onClick = onClick,
        enabled = enabled && !busy,
        shape = RoundedCornerShape(8.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = tint, contentColor = Color.White,
            disabledContainerColor = tint.copy(alpha = 0.4f), disabledContentColor = Color.White,
        ),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp, pressedElevation = 1.dp, disabledElevation = 0.dp),
        contentPadding = PaddingValues(horizontal = 12.dp),
        modifier = modifier.fillMaxWidth().heightIn(min = 50.dp),
    ) {
        ButtonContent(label, busy, icon, Color.White)
        if (trailingIcon != null && !busy) {
            Spacer(Modifier.width(6.dp))
            Icon(trailingIcon, contentDescription = null, modifier = Modifier.size(18.dp))
        }
    }
}

/** Full-width outlined button on white, 50dp tall (iOS SecondaryButtonStyle). */
@Composable
fun SecondaryButton(
    label: String,
    busy: Boolean = false,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
    tint: Color = BrandPrimary,
    icon: ImageVector? = null,
    onClick: () -> Unit,
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled && !busy,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, if (enabled) Line else Line.copy(alpha = 0.5f)),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = Color.White, contentColor = tint, disabledContentColor = tint.copy(alpha = 0.4f),
        ),
        contentPadding = PaddingValues(horizontal = 12.dp),
        modifier = modifier.fillMaxWidth().heightIn(min = 50.dp),
    ) {
        ButtonContent(label, busy, icon, tint)
    }
}

@Composable
private fun RowScope.ButtonContent(label: String, busy: Boolean, icon: ImageVector?, color: Color) {
    if (busy) {
        CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = color)
        Spacer(Modifier.width(8.dp))
    } else if (icon != null) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
    }
    Text(label, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, maxLines = 1)
}

@Composable
fun LoadingState(label: String? = null) {
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        CircularProgressIndicator()
        label?.let { Text(it, color = MutedInk, modifier = Modifier.padding(top = 12.dp)) }
    }
}

/** Empty / error state with an optional action button (iOS ContentUnavailableView). */
@Composable
fun MessageState(
    title: String,
    description: String,
    icon: ImageVector? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = MutedInk, modifier = Modifier.size(48.dp))
        }
        Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 16.dp))
        Text(
            description,
            style = MaterialTheme.typography.bodyMedium,
            color = MutedInk,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 8.dp),
        )
        if (actionLabel != null && onAction != null) {
            PrimaryButton(actionLabel, modifier = Modifier.padding(top = 20.dp).widthIn(max = 220.dp), onClick = onAction)
        }
    }
}

/** Exam-code capsule, like the iOS exam card's code badge. */
@Composable
fun CodeBadge(code: String) {
    Text(
        code,
        style = MaterialTheme.typography.labelMedium,
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Bold,
        color = BrandPrimary,
        modifier = Modifier
            .background(BrandPrimary.copy(alpha = 0.12f), CircleShape)
            .padding(horizontal = 8.dp, vertical = 4.dp),
    )
}

/** Small mono label, like the website's `.eyebrow` (exam codes, section labels). */
@Composable
fun Eyebrow(text: String, color: Color = BrandPrimary, modifier: Modifier = Modifier) {
    Text(
        text.uppercase(Locale.ROOT),
        style = MaterialTheme.typography.labelMedium,
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Bold,
        color = color,
        modifier = modifier,
    )
}

/** Rounded chip label (Resume / Unfinished). */
@Composable
fun Pill(text: String, fg: Color, bg: Color, modifier: Modifier = Modifier) {
    Text(
        text,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
        color = fg,
        modifier = modifier
            .background(bg, RoundedCornerShape(50))
            .padding(horizontal = 8.dp, vertical = 4.dp),
    )
}

/** PASS / FAIL badge; large on the score report, compact in lists. */
@Composable
fun PassBadge(passed: Boolean, compact: Boolean = false) {
    val color = if (passed) ExamColors.pass else ExamColors.fail
    Text(
        if (passed) "PASS" else "FAIL",
        style = if (compact) MaterialTheme.typography.labelMedium else MaterialTheme.typography.headlineMedium,
        fontWeight = FontWeight.Black,
        color = color,
        modifier = Modifier
            .semantics { contentDescription = if (passed) "Passed" else "Failed" }
            .background(color.copy(alpha = 0.14f), RoundedCornerShape(8.dp))
            .padding(horizontal = if (compact) 8.dp else 18.dp, vertical = if (compact) 4.dp else 8.dp),
    )
}

/** iOS readableWidth(): on tablets, content stays at most 720dp wide and centred. */
fun Modifier.readableWidth(): Modifier = wrapContentWidth(Alignment.CenterHorizontally).widthIn(max = 720.dp)

/** List padding that keeps rows within [readableWidth] while the whole screen still scrolls. */
@Composable
fun readableContentPadding(all: Dp = 16.dp): PaddingValues {
    val side = maxOf(all, (LocalConfiguration.current.screenWidthDp.dp - 720.dp) / 2)
    return PaddingValues(horizontal = side, vertical = all)
}

/** Fixed-width digits for scores and counts (iOS .monospacedDigit()). */
val TabularDigits = "tnum"

@Composable
fun StatBlock(label: String, value: String, modifier: Modifier = Modifier, valueColor: Color = MaterialTheme.colorScheme.onSurface) {
    Column(modifier) {
        Text(label.uppercase(Locale.ROOT), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = MutedInk)
        Text(value, style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = TabularDigits), fontWeight = FontWeight.Bold, color = valueColor)
    }
}

/** Domain name, "75% · 6/8" and a pass/fail coloured bar (iOS DomainBar). */
@Composable
fun DomainBar(name: String, correct: Int, total: Int, passMark: Int, modifier: Modifier = Modifier) {
    val percent = if (total == 0) 0 else Math.round(correct * 100f / total)
    Column(modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.Top) {
            Text(name, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            Text("$percent% · $correct/$total", style = MaterialTheme.typography.labelMedium, color = MutedInk,
                modifier = Modifier.padding(start = 8.dp))
        }
        ProgressBar(percent / 100f, if (percent >= passMark) ExamColors.pass else ExamColors.fail, Modifier.padding(top = 4.dp))
    }
}

/** "Exam domain  <name>" capsule (iOS DomainChip). */
@Composable
fun DomainChip(domain: String, modifier: Modifier = Modifier) {
    Row(
        modifier
            .background(BrandSecondary.copy(alpha = 0.10f), CircleShape)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("Exam domain", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MutedInk)
        Text(domain, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = BrandSecondary,
            modifier = Modifier.padding(start = 6.dp))
    }
}

@Composable
fun ProgressBar(fraction: Float, color: Color, modifier: Modifier = Modifier) {
    Box(
        modifier
            .fillMaxWidth()
            .height(8.dp)
            .background(Line.copy(alpha = 0.4f), CircleShape)
    ) {
        Box(
            Modifier
                .fillMaxWidth(fraction.coerceIn(0f, 1f))
                .height(8.dp)
                .background(color, CircleShape)
        )
    }
}

// ---- Formatting ---------------------------------------------------------------

private fun isoParser(pattern: String) = SimpleDateFormat(pattern, Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }

/** Parses the API's ISO-8601 UTC timestamps (`2026-10-25T08:30:00.000Z`). */
fun parseIso(value: String?): Date? {
    if (value == null) return null
    for (p in listOf("yyyy-MM-dd'T'HH:mm:ss.SSSX", "yyyy-MM-dd'T'HH:mm:ssX")) {
        runCatching { return isoParser(p).parse(value) }
    }
    return null
}

fun formatDay(value: String?): String =
    parseIso(value)?.let { SimpleDateFormat("d MMM yyyy", Locale.getDefault()).format(it) } ?: ""

fun formatDayTime(value: String?): String =
    parseIso(value)?.let { SimpleDateFormat("d MMM yyyy, h:mm a", Locale.getDefault()).format(it) } ?: ""

/** 1:05:09 or 12:04 */
fun formatClock(totalSec: Int): String {
    val s = totalSec.coerceAtLeast(0)
    val h = s / 3600
    val m = (s % 3600) / 60
    val sec = s % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, sec) else "%d:%02d".format(m, sec)
}

fun formatDuration(sec: Int?): String {
    if (sec == null) return "—"
    val m = sec / 60
    return if (m >= 60) "${m / 60}h ${m % 60}m" else "${m}m ${sec % 60}s"
}

fun pct(value: Int?): String = value?.let { "$it%" } ?: "—"
