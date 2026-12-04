package com.tertiaryinfotech.aiexams.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tertiaryinfotech.aiexams.R
import com.tertiaryinfotech.aiexams.data.ApiException
import com.tertiaryinfotech.aiexams.ui.SessionViewModel
import com.tertiaryinfotech.aiexams.ui.theme.Accent
import com.tertiaryinfotech.aiexams.ui.theme.AppBackground
import com.tertiaryinfotech.aiexams.ui.theme.ExamColors
import com.tertiaryinfotech.aiexams.ui.theme.HeadlineGradient
import com.tertiaryinfotech.aiexams.ui.theme.Ink
import com.tertiaryinfotech.aiexams.ui.theme.Line
import com.tertiaryinfotech.aiexams.ui.theme.MutedInk
import kotlinx.coroutines.launch
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember

private enum class AuthStep { EMAIL, CODE, PASSWORD }

/**
 * Sign in with a 6-digit email code (default), with a password, or create an
 * account with full name + email — same flow and layout as the iOS app.
 */
@Composable
fun AuthScreen(session: SessionViewModel) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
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
    val trimmedEmail = email.trim().lowercase()
    val emailOk = Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$").matches(trimmedEmail)
    val nameOk = isFullName(name)

    fun run(block: suspend () -> Unit) {
        if (busy) return
        busy = true
        session.googleError = null
        scope.launch {
            try { block(); error = null } catch (e: ApiException) { error = e.message } finally { busy = false }
        }
    }

    fun reset() {
        session.googleError = null
        step = AuthStep.EMAIL
        code = ""
        password = ""
        error = null
        info = null
    }

    fun sendCode() {
        if (!emailOk || (registering && !nameOk)) return
        run {
            try {
                session.api.requestCode(trimmedEmail, purpose, if (registering) normalizeName(name) else null)
                info = if (registering) "We sent a 6-digit code to $trimmedEmail. Enter it to finish creating your account."
                else "If $trimmedEmail has an account, we sent it a 6-digit code."
                code = ""
                step = AuthStep.CODE
            } catch (e: ApiException) {
                if (registering && e.message?.contains("already has an account") == true) registering = false
                throw e
            }
        }
    }

    fun verify() {
        if (code.length != 6) return
        run {
            try { session.signIn(session.api.verifyCode(trimmedEmail, code, purpose)) }
            catch (e: ApiException) { code = ""; throw e }
        }
    }

    fun passwordLogin() {
        if (!emailOk || password.isEmpty()) return
        run { session.signIn(session.api.login(trimmedEmail, password)) }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(AppBackground),
    ) {
        // Soft blue hero wash, as on the website.
        Box(
            Modifier
                .fillMaxWidth()
                .height(420.dp)
                .background(Brush.verticalGradient(listOf(Accent.copy(alpha = 0.7f), AppBackground)))
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                Modifier.widthIn(max = 520.dp).fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(24.dp),
            ) {
                Header()

                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    listOf(false to "Sign in", true to "Create account").forEachIndexed { i, (reg, label) ->
                        SegmentedButton(
                            selected = registering == reg,
                            onClick = { if (registering != reg) { registering = reg; reset() } },
                            enabled = step != AuthStep.CODE && !busy,
                            shape = SegmentedButtonDefaults.itemShape(i, 2),
                            colors = SegmentedButtonDefaults.colors(activeContainerColor = Color.White, activeContentColor = Ink, inactiveContainerColor = Accent.copy(alpha = 0.5f)),
                            icon = {},
                        ) { Text(label, fontWeight = if (registering == reg) FontWeight.SemiBold else FontWeight.Normal) }
                    }
                }

                AppCard(Modifier.fillMaxWidth(), padding = PaddingValues(20.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        when {
                            step == AuthStep.CODE -> {
                                Text(info ?: "We sent a 6-digit code to $trimmedEmail.", style = MaterialTheme.typography.bodyMedium, color = MutedInk)
                                val codeFocus = remember { FocusRequester() }
                                LaunchedEffect(Unit) { codeFocus.requestFocus() }
                                Labeled("6-digit code") {
                                    AuthField(
                                        value = code,
                                        onValueChange = { v ->
                                            code = v.filter(Char::isDigit).take(6)
                                            if (code.length == 6 && !busy) verify()
                                        },
                                        placeholder = "123456",
                                        textStyle = MaterialTheme.typography.headlineSmall.copy(letterSpacing = 6.sp, textAlign = TextAlign.Center),
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword, imeAction = ImeAction.Done),
                                        keyboardActions = KeyboardActions(onDone = { verify() }),
                                        modifier = Modifier.focusRequester(codeFocus),
                                    )
                                }
                                PrimaryButton(if (registering) "Create account" else "Sign in", busy, enabled = code.length == 6) { verify() }
                                Row(Modifier.fillMaxWidth().heightIn(min = 44.dp), verticalAlignment = Alignment.CenterVertically) {
                                    TextButton(onClick = { reset() }) { Text("Use a different email") }
                                    Spacer(Modifier.weight(1f))
                                    TextButton(onClick = { sendCode() }, enabled = !busy) { Text("Resend code") }
                                }
                            }

                            !registering && step == AuthStep.PASSWORD -> {
                                EmailField(email, { email = it }, ImeAction.Next, onGo = {})
                                Labeled("Password") {
                                    AuthField(
                                        value = password,
                                        onValueChange = { password = it },
                                        placeholder = "Password",
                                        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                                        trailingIcon = {
                                            IconButton(onClick = { showPassword = !showPassword }) {
                                                Icon(
                                                    if (showPassword) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                                    contentDescription = if (showPassword) "Hide password" else "Show password",
                                                    tint = MutedInk,
                                                )
                                            }
                                        },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Go),
                                        keyboardActions = KeyboardActions(onGo = { passwordLogin() }),
                                    )
                                }
                                PrimaryButton("Sign in", busy, enabled = emailOk && password.isNotEmpty()) { passwordLogin() }
                                TextButton(onClick = { step = AuthStep.EMAIL; error = null }, modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp)) {
                                    Text("Email me a code instead")
                                }
                            }

                            else -> {
                                if (registering) {
                                    Labeled("Full name") {
                                        AuthField(
                                            value = name,
                                            onValueChange = { name = it },
                                            placeholder = "e.g. Tan Wei Ming",
                                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next),
                                        )
                                    }
                                }
                                EmailField(email, { email = it }, ImeAction.Go, onGo = { sendCode() })
                                PrimaryButton(
                                    if (registering) "Email me a code" else "Email me a sign-in code",
                                    busy,
                                    enabled = emailOk && (!registering || nameOk),
                                ) { sendCode() }
                                if (registering && name.isNotEmpty() && !nameOk) {
                                    Text("Enter your first and last name as on your ID.", style = MaterialTheme.typography.bodySmall, color = MutedInk)
                                }
                                if (!registering) {
                                    TextButton(onClick = { step = AuthStep.PASSWORD; error = null; session.googleError = null }, modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp)) {
                                        Text("Sign in with a password instead")
                                    }
                                }
                            }
                        }

                        if (step == AuthStep.EMAIL) {
                            OrDivider()
                            GoogleButton(
                                label = if (registering) "Sign up with Google" else "Sign in with Google",
                                busy = session.googleBusy,
                                enabled = !busy && !session.googleBusy,
                            ) { error = null; session.startGoogleSignIn(context) }
                        }

                        (error ?: session.googleError)?.let {
                            Row(verticalAlignment = Alignment.Top) {
                                Icon(Icons.Filled.Warning, contentDescription = null, tint = ExamColors.fail, modifier = Modifier.size(18.dp))
                                Text(it, style = MaterialTheme.typography.bodyMedium, color = ExamColors.fail, modifier = Modifier.padding(start = 6.dp))
                            }
                        }
                    }
                }

                StaySignedInRow(session, enabled = !busy && !session.googleBusy)

                Text(
                    "Use the same account as the Tertiary Exams website. Your practice exams appear here automatically.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedInk,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun Header() {
    Column(Modifier.padding(top = 24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Image(painterResource(R.drawable.logo_mark), contentDescription = null, modifier = Modifier.size(40.dp))
            Text("Tertiary Exams", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Ink,
                modifier = Modifier.padding(start = 10.dp))
        }
        Column(Modifier.padding(top = 8.dp).semantics { heading() }, horizontalAlignment = Alignment.CenterHorizontally) {
            val headline = TextStyle(fontSize = 34.sp, lineHeight = 40.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
            Text("Certificate", style = headline, color = Ink)
            Text("Practice Exams.", style = headline.copy(brush = HeadlineGradient))
        }
        Text(
            "Take your practice exams anywhere, in Exam mode or Practice mode.",
            style = MaterialTheme.typography.bodyMedium,
            color = MutedInk,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun OrDivider() {
    Row(verticalAlignment = Alignment.CenterVertically) {
        HorizontalDivider(Modifier.weight(1f), color = Line)
        Text("or", style = MaterialTheme.typography.bodySmall, color = MutedInk, modifier = Modifier.padding(horizontal = 10.dp))
        HorizontalDivider(Modifier.weight(1f), color = Line)
    }
}

@Composable
private fun GoogleButton(label: String, busy: Boolean, enabled: Boolean, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, Line),
        colors = ButtonDefaults.outlinedButtonColors(containerColor = Color.White, contentColor = Ink),
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
    ) {
        if (busy) {
            CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
        } else {
            Image(painterResource(R.drawable.ic_google_logo), contentDescription = null, modifier = Modifier.size(20.dp))
        }
        Text(label, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 8.dp))
    }
}

@Composable
private fun EmailField(value: String, onChange: (String) -> Unit, imeAction: ImeAction, onGo: () -> Unit) {
    Labeled("Email") {
        AuthField(
            value = value,
            onValueChange = onChange,
            placeholder = "you@example.com",
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, autoCorrectEnabled = false, imeAction = imeAction),
            keyboardActions = KeyboardActions(onGo = { onGo() }),
        )
    }
}

@Composable
private fun Labeled(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = Ink)
        content()
    }
}

@Composable
private fun AuthField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    textStyle: TextStyle = MaterialTheme.typography.bodyLarge,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    trailingIcon: (@Composable () -> Unit)? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        placeholder = { Text(placeholder, style = textStyle, color = MutedInk.copy(alpha = 0.6f), modifier = Modifier.fillMaxWidth()) },
        singleLine = true,
        textStyle = textStyle,
        visualTransformation = visualTransformation,
        trailingIcon = trailingIcon,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        shape = RoundedCornerShape(8.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = Color.White, unfocusedContainerColor = Color.White,
            unfocusedBorderColor = Line,
        ),
        modifier = modifier.fillMaxWidth().heightIn(min = 48.dp),
    )
}

private val PLACEHOLDER_WORDS = setOf(
    "user", "test", "admin", "name", "student", "guest", "customer", "candidate",
    "na", "n/a", "none", "null", "unknown", "abc", "xyz", "asdf", "first", "last",
)

private fun normalizeName(raw: String) = raw.trim().replace(Regex("\\s+"), " ")

/** Mirrors the website's isFullName(): 2+ words, letters only, not a placeholder. */
fun isFullName(raw: String): Boolean {
    val n = normalizeName(raw)
    if (n.length !in 3..120) return false
    if (!Regex("^[\\p{L}\\p{M}][\\p{L}\\p{M}'’.\\- ]*$").matches(n)) return false
    val words = n.split(" ").filter { w -> w.any { it.isLetter() } }
    if (words.size < 2) return false
    return !words.all { it.lowercase().removeSuffix(".") in PLACEHOLDER_WORDS }
}
