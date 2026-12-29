package com.tertiaryinfotech.aiexams.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.Switch
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.tertiaryinfotech.aiexams.BuildConfig
import com.tertiaryinfotech.aiexams.data.ApiException
import com.tertiaryinfotech.aiexams.ui.LocalBiometricAuthenticator
import com.tertiaryinfotech.aiexams.ui.SessionViewModel
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.PanTool
import com.tertiaryinfotech.aiexams.ui.theme.BrandPrimary
import com.tertiaryinfotech.aiexams.ui.theme.ExamColors
import com.tertiaryinfotech.aiexams.ui.theme.Line
import com.tertiaryinfotech.aiexams.ui.theme.MutedInk
import kotlinx.coroutines.launch
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.ui.input.nestedscroll.nestedScroll

// WhatsApp business line for feature requests and bug reports.
private const val WHATSAPP_NUMBER = "6588666375"
private const val PRIVACY_URL = "https://www.tertiaryinfotech.com/privacy"
private const val TERMS_URL = "https://www.tertiaryinfotech.com/terms"
private const val DEVELOPER = "Tertiary Infotech Academy Pte Ltd"

/** Signed-in profile, privacy policy, version, sign out and in-app account deletion (iOS AccountView), plus WhatsApp feedback. */
@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun AccountScreen(session: SessionViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val biometrics = LocalBiometricAuthenticator.current
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var isDeleting by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    fun open(uri: Uri) {
        try { context.startActivity(Intent(Intent.ACTION_VIEW, uri)) }
        catch (e: Exception) { Toast.makeText(context, "No app can open this link.", Toast.LENGTH_SHORT).show() }
    }

    val titleScroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    Scaffold(
        modifier = Modifier.nestedScroll(titleScroll.nestedScrollConnection),
        topBar = { LargeTitleBar("Account", titleScroll) },
        contentWindowInsets = WindowInsets(0),
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .readableWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SectionHeader("Signed in as")
            AppCard(Modifier.fillMaxWidth(), padding = PaddingValues(horizontal = 16.dp, vertical = 4.dp)) {
                session.user?.name?.takeIf { it.isNotBlank() }?.let {
                    InfoRow(Icons.Filled.AccountCircle, it)
                    HorizontalDivider(color = Line)
                }
                InfoRow(Icons.Outlined.Email, session.user?.email.orEmpty())
            }

            Text(
                "Your practice exams and scores are shared with your Tertiary Exams account, so you can switch " +
                    "between this app and a computer at any time.",
                style = MaterialTheme.typography.bodySmall,
                color = MutedInk,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
            )

            SectionHeader("Security")
            AppCard(Modifier.fillMaxWidth(), padding = PaddingValues(horizontal = 16.dp, vertical = 4.dp)) {
                Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Icon(Icons.Outlined.Timer, contentDescription = null, tint = BrandPrimary)
                    Text("Stay signed in", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                    StaySignedInMenu(session.stayDays, onSelect = session::updateStayDays)
                }
                // Shown when the device can use biometrics (or it is on, so it can be turned off).
                if (session.biometricAvailable || session.biometricEnabled) {
                    HorizontalDivider(color = Line)
                    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        Icon(Icons.Filled.Fingerprint, contentDescription = null, tint = BrandPrimary)
                        Text("Unlock with biometrics", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                        Switch(
                            checked = session.biometricEnabled,
                            onCheckedChange = { on ->
                                if (!on) session.updateBiometricEnabled(false)
                                // Turning it on needs one successful prompt first; a failure or cancel leaves it off.
                                else biometrics?.authenticate { ok, err ->
                                    if (ok) session.updateBiometricEnabled(true)
                                    else if (err != null) Toast.makeText(context, err, Toast.LENGTH_SHORT).show()
                                }
                            },
                        )
                    }
                }
            }
            Text(
                "You'll stay signed in until ${formatLocalDateTime(session.sessionExpiresAt)}. Changing this counts from now.",
                style = MaterialTheme.typography.bodySmall,
                color = MutedInk,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
            )

            AppCard(Modifier.fillMaxWidth(), padding = PaddingValues(horizontal = 16.dp, vertical = 4.dp)) {
                ActionRow(Icons.Filled.Forum, "Send feedback on WhatsApp") {
                    val text = Uri.encode("Hi TIA Exams team, I'd like to share feedback (Android app ${BuildConfig.VERSION_NAME}):\n\n")
                    open("https://wa.me/$WHATSAPP_NUMBER?text=$text".toUri())
                }
                HorizontalDivider(color = Line)
                ActionRow(Icons.Outlined.PanTool, "Privacy policy") { open(PRIVACY_URL.toUri()) }
                HorizontalDivider(color = Line)
                ActionRow(Icons.Outlined.Description, "Terms of use") { open(TERMS_URL.toUri()) }
                HorizontalDivider(color = Line)
                Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Version", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                    Text("${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})", style = MaterialTheme.typography.bodyLarge, color = MutedInk)
                }
                HorizontalDivider(color = Line)
                Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Developer", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                    Text(DEVELOPER, style = MaterialTheme.typography.bodyMedium, color = MutedInk)
                }
            }

            Spacer(Modifier.height(16.dp))
            AppCard(Modifier.fillMaxWidth(), padding = PaddingValues(horizontal = 16.dp, vertical = 4.dp)) {
                ActionRow(Icons.AutoMirrored.Filled.Logout, "Sign out") { session.signOut() }
                HorizontalDivider(color = Line)
                ActionRow(Icons.Outlined.Delete, if (isDeleting) "Deleting…" else "Delete account",
                    tint = ExamColors.fail, enabled = !isDeleting) { showDeleteConfirm = true }
            }
            error?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = ExamColors.fail, modifier = Modifier.padding(horizontal = 4.dp)) }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete your account?") },
            text = {
                Text("Your account will be anonymized and disabled, and you will lose access to your practice exams. " +
                    "Purchase records may be retained for legal and accounting purposes.")
            },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirm = false
                    scope.launch {
                        isDeleting = true
                        try {
                            session.api.deleteAccount()
                            session.signOut()
                        } catch (e: ApiException) {
                            error = e.message
                        } finally {
                            isDeleting = false
                        }
                    }
                }) { Text("Delete account", color = ExamColors.fail) }
            },
            dismissButton = { TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun SectionHeader(text: String) {
    Text(text.uppercase(), style = MaterialTheme.typography.labelMedium, color = MutedInk, modifier = Modifier.padding(start = 4.dp, top = 4.dp))
}

@Composable
private fun InfoRow(icon: ImageVector, text: String) {
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        Icon(icon, contentDescription = null, tint = BrandPrimary)
        Text(text, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun ActionRow(
    icon: ImageVector,
    label: String,
    tint: Color = BrandPrimary,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(enabled = enabled, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Icon(icon, contentDescription = null, tint = tint)
        Text(label, style = MaterialTheme.typography.bodyLarge, color = tint)
    }
}
