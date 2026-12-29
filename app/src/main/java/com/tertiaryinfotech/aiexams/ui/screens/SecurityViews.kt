package com.tertiaryinfotech.aiexams.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.tertiaryinfotech.aiexams.R
import com.tertiaryinfotech.aiexams.data.SessionPolicy
import com.tertiaryinfotech.aiexams.ui.LocalBiometricAuthenticator
import com.tertiaryinfotech.aiexams.ui.SessionViewModel
import com.tertiaryinfotech.aiexams.ui.theme.Accent
import com.tertiaryinfotech.aiexams.ui.theme.AppBackground
import com.tertiaryinfotech.aiexams.ui.theme.BrandPrimary
import com.tertiaryinfotech.aiexams.ui.theme.ExamColors
import com.tertiaryinfotech.aiexams.ui.theme.Ink
import com.tertiaryinfotech.aiexams.ui.theme.MutedInk
import java.text.DateFormat
import java.util.Date
import java.util.Locale

/**
 * The biometric lock: an opaque cover over the app (no flash of the content underneath) plus a
 * full-screen dialog window, so it also sits above any dialog or sheet that was already open.
 */
@Composable
fun LockOverlay(session: SessionViewModel, onBack: () -> Unit) {
    Box(
        Modifier
            .fillMaxSize()
            .background(AppBackground)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {},
    )
    Dialog(
        onDismissRequest = onBack, // Back leaves the app; the lock stays
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        LockScreen(session)
    }
}

/** Logo, "TIA Exams is locked", the signed-in email, Unlock and Sign out (iOS LockView). */
@Composable
private fun LockScreen(session: SessionViewModel) {
    val authenticator = LocalBiometricAuthenticator.current

    fun unlock() {
        session.lockError = null
        authenticator?.authenticate { ok, error ->
            if (ok) session.unlock() else session.lockError = error
        } ?: run { session.lockError = "This device can't confirm it's you right now." }
    }

    // Starts once when the lock view appears (and again when the app comes back while still locked).
    LaunchedEffect(session.pendingAutoPrompt) {
        if (session.pendingAutoPrompt) {
            session.pendingAutoPrompt = false
            unlock()
        }
    }

    Box(Modifier.fillMaxSize().background(AppBackground)) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(420.dp)
                .background(Brush.verticalGradient(listOf(Accent.copy(alpha = 0.7f), AppBackground)))
        )
        Column(
            Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Column(
                Modifier.widthIn(max = 420.dp).fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Image(painterResource(R.drawable.logo_mark), contentDescription = null, modifier = Modifier.size(72.dp))
                Text(
                    "TIA Exams is locked",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = Ink,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 8.dp).semantics { heading() },
                )
                session.user?.email?.let {
                    Text(it, style = MaterialTheme.typography.bodyMedium, color = MutedInk, textAlign = TextAlign.Center)
                }
                PrimaryButton("Unlock", icon = Icons.Filled.Fingerprint, modifier = Modifier.padding(top = 20.dp)) { unlock() }
                TextButton(onClick = { session.signOut() }, modifier = Modifier.heightIn(min = 44.dp)) { Text("Sign out") }
                session.lockError?.let {
                    Row(verticalAlignment = Alignment.Top) {
                        Icon(Icons.Filled.Warning, contentDescription = null, tint = ExamColors.fail, modifier = Modifier.size(18.dp))
                        Text(it, style = MaterialTheme.typography.bodyMedium, color = ExamColors.fail, modifier = Modifier.padding(start = 6.dp))
                    }
                }
            }
        }
    }
}

/** Asked once, after the first sign-in on a device with a fingerprint or face enrolled. */
@Composable
fun BiometricOfferDialog(session: SessionViewModel) {
    val authenticator = LocalBiometricAuthenticator.current
    AlertDialog(
        onDismissRequest = { session.showBiometricOffer = false },
        icon = { Icon(Icons.Filled.Fingerprint, contentDescription = null, tint = BrandPrimary) },
        title = { Text("Unlock with biometrics?") },
        text = { Text("Use your fingerprint or face to open TIA Exams, so no one else can see your exams on this device.") },
        confirmButton = {
            TextButton(onClick = {
                session.showBiometricOffer = false
                authenticator?.authenticate { ok, _ -> if (ok) session.updateBiometricEnabled(true) }
            }) { Text("Turn on") }
        },
        dismissButton = { TextButton(onClick = { session.showBiometricOffer = false }) { Text("Not now") } },
    )
}

/** "30 days ▾" with a menu of 1 day / 3 days / 7 days / 30 days. */
@Composable
fun StaySignedInMenu(days: Int, onSelect: (Int) -> Unit, enabled: Boolean = true) {
    var open by remember { mutableStateOf(false) }
    Box {
        TextButton(onClick = { open = true }, enabled = enabled) {
            Text(SessionPolicy.label(days), fontWeight = FontWeight.SemiBold)
            Icon(Icons.Filled.ArrowDropDown, contentDescription = null)
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            SessionPolicy.STAY_SIGNED_IN_DAYS.forEach { option ->
                DropdownMenuItem(
                    text = { Text(SessionPolicy.label(option)) },
                    trailingIcon = if (option == days) {
                        { Icon(Icons.Filled.Check, contentDescription = "Selected", tint = BrandPrimary) }
                    } else null,
                    onClick = {
                        open = false
                        if (option != days) onSelect(option)
                    },
                )
            }
        }
    }
}

/** Sign-in screen: "Stay signed in for: 30 days ▾" (the same device setting as Account → Security). */
@Composable
fun StaySignedInRow(session: SessionViewModel, enabled: Boolean = true) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center, modifier = Modifier.fillMaxWidth()) {
        Text("Stay signed in for:", style = MaterialTheme.typography.bodyMedium, color = MutedInk)
        StaySignedInMenu(session.stayDays, onSelect = session::updateStayDays, enabled = enabled)
    }
}

/** "4 Dec 2026, 3:05 pm" in the device's own date and time format. */
fun formatLocalDateTime(epochMs: Long): String =
    DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT, Locale.getDefault()).format(Date(epochMs))
