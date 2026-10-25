package com.tertiaryinfotech.aiexams.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.School
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tertiaryinfotech.aiexams.data.ApiException
import com.tertiaryinfotech.aiexams.ui.SessionViewModel
import kotlinx.coroutines.launch

private enum class AuthStep { EMAIL, CODE, PASSWORD }

/**
 * Sign in with a one-time email code (no password to remember). "Create
 * account" asks for a full name too. Password sign-in stays available for
 * accounts that have one.
 */
@Composable
fun AuthScreen(session: SessionViewModel) {
    val scope = rememberCoroutineScope()
    var step by rememberSaveable { mutableStateOf(AuthStep.EMAIL) }
    var registering by rememberSaveable { mutableStateOf(false) }
    var name by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var code by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var showPassword by rememberSaveable { mutableStateOf(false) }
    var busy by rememberSaveable { mutableStateOf(false) }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    var info by rememberSaveable { mutableStateOf<String?>(null) }

    val purpose = if (registering) "REGISTER" else "LOGIN"
    val emailOk = Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$").matches(email.trim())

    fun run(block: suspend () -> Unit) {
        if (busy) return
        busy = true
        error = null
        scope.launch {
            try { block() } catch (e: ApiException) { error = e.message } finally { busy = false }
        }
    }

    fun sendCode() {
        if (registering && !isFullName(name)) {
            error = "Enter your first and last name (letters only)."
            return
        }
        run {
            try {
                session.api.requestCode(email.trim(), purpose, if (registering) name.trim() else null)
                code = ""
                info = if (registering) "We sent a 6-digit code to ${email.trim()}."
                else "If ${email.trim()} has an account, we sent it a 6-digit code."
                step = AuthStep.CODE
            } catch (e: ApiException) {
                if (registering && e.message?.contains("already has an account") == true) {
                    registering = false
                }
                throw e
            }
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .imePadding(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 480.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Icon(
                Icons.Outlined.School,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(56.dp),
            )
            Text("AI Exams", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Text(
                "Take your practice exams on the go — timed Exam mode or Practice mode with explanations.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            when (step) {
                AuthStep.EMAIL -> {
                    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(top = 8.dp)) {
                        SegmentedButton(
                            selected = !registering,
                            onClick = { registering = false; error = null },
                            shape = SegmentedButtonDefaults.itemShape(0, 2),
                        ) { Text("Sign in") }
                        SegmentedButton(
                            selected = registering,
                            onClick = { registering = true; error = null },
                            shape = SegmentedButtonDefaults.itemShape(1, 2),
                        ) { Text("Create account") }
                    }
                    if (registering) {
                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it },
                            label = { Text("Full name") },
                            placeholder = { Text("e.g. Tan Wei Ming") },
                            supportingText = { Text("As on your ID — it appears on your score reports.") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("Email") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { if (emailOk) sendCode() }),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    ErrorText(error)
                    PrimaryButton(if (registering) "Create account" else "Email me a sign-in code", busy, enabled = emailOk) { sendCode() }
                    if (!registering) {
                        TextButton(
                            onClick = { step = AuthStep.PASSWORD; error = null },
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                        ) { Text("Sign in with a password instead") }
                    }
                    Text(
                        "Your practice exams and progress are shared with your Tertiary Exams account on the web.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                AuthStep.CODE -> {
                    Text("Check your email", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 8.dp))
                    info?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    OutlinedTextField(
                        value = code,
                        onValueChange = { v ->
                            code = v.filter(Char::isDigit).take(6)
                            if (code.length == 6) run { session.signIn(session.api.verifyCode(email.trim(), code, purpose)) }
                        },
                        label = { Text("6-digit code") },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.headlineSmall.copy(letterSpacing = 8.sp, textAlign = TextAlign.Center),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword, imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = {
                            if (code.length == 6) run { session.signIn(session.api.verifyCode(email.trim(), code, purpose)) }
                        }),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    ErrorText(error)
                    PrimaryButton("Verify and sign in", busy, enabled = code.length == 6) {
                        run { session.signIn(session.api.verifyCode(email.trim(), code, purpose)) }
                    }
                    TextButton(onClick = { sendCode() }, enabled = !busy, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                        Text("Send a new code")
                    }
                    TextButton(onClick = { step = AuthStep.EMAIL; error = null }, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                        Text("Use a different email")
                    }
                }

                AuthStep.PASSWORD -> {
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("Email") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    )
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("Password") },
                        singleLine = true,
                        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showPassword = !showPassword }) {
                                Icon(
                                    if (showPassword) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                    contentDescription = if (showPassword) "Hide password" else "Show password",
                                )
                            }
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = {
                            if (emailOk && password.isNotEmpty()) run { session.signIn(session.api.login(email.trim(), password)) }
                        }),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    ErrorText(error)
                    PrimaryButton("Sign in", busy, enabled = emailOk && password.isNotEmpty()) {
                        run { session.signIn(session.api.login(email.trim(), password)) }
                    }
                    TextButton(onClick = { step = AuthStep.EMAIL; error = null }, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                        Text("Use an email code instead")
                    }
                }
            }
        }
    }
}

@Composable
private fun ErrorText(error: String?) {
    if (error != null) Text(error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
}

@Composable
fun PrimaryButton(label: String, busy: Boolean = false, enabled: Boolean = true, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = enabled && !busy,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier.fillMaxWidth().height(52.dp),
    ) {
        if (busy) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
        else Text(label, style = MaterialTheme.typography.titleMedium)
    }
}

private val PLACEHOLDER_WORDS = setOf(
    "user", "test", "admin", "name", "student", "guest", "customer", "candidate",
    "na", "n/a", "none", "null", "unknown", "abc", "xyz", "asdf", "first", "last",
)

/** Mirrors the website's isFullName(): 2+ words, letters only, not a placeholder. */
fun isFullName(raw: String): Boolean {
    val n = raw.trim().replace(Regex("\\s+"), " ")
    if (n.length !in 3..120) return false
    if (!Regex("^[\\p{L}\\p{M}][\\p{L}\\p{M}'’.\\- ]*$").matches(n)) return false
    val words = n.split(" ").filter { w -> w.any { it.isLetter() } }
    if (words.size < 2) return false
    return !words.all { it.lowercase().removeSuffix(".") in PLACEHOLDER_WORDS }
}
