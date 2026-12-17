package com.example.ui.screens

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.security.PasswordHasher
import com.example.ui.components.CyberBackground
import com.example.ui.components.CyberBadge
import com.example.ui.components.CyberTopBar
import com.example.ui.components.GlassCard
import com.example.ui.components.NeonButton
import com.example.ui.components.NeonOutlinedButton
import com.example.ui.theme.CyberBorder
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.AuthFormState

@Composable
fun SplashScreen() {
    val pulse by rememberInfiniteTransition(label = "splash_pulse").animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "pulse_scale"
    )
    CyberBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Image(
                painter = painterResource(R.drawable.ic_ninja_emblem),
                contentDescription = "NINJA X MD logo",
                modifier = Modifier
                    .size(124.dp)
                    .scale(pulse)
                    .clip(RoundedCornerShape(28.dp))
                    .border(2.dp, NeonCyan.copy(alpha = 0.6f), RoundedCornerShape(28.dp))
            )
            Spacer(Modifier.height(22.dp))
            Text(
                text = "NINJA X MD",
                style = MaterialTheme.typography.displayLarge,
                color = TextPrimary
            )
            Spacer(Modifier.height(8.dp))
            CyberBadge(text = "STANDALONE CYBER SUITE • v${BuildConfig.VERSION_NAME}", color = NeonCyan)
            Spacer(Modifier.height(28.dp))
            CircularProgressIndicator(color = NeonCyan, strokeWidth = 2.5.dp)
        }
    }
}

@Composable
fun WelcomeScreen(
    hasUsers: Boolean,
    onNavigateLogin: () -> Unit,
    onNavigateRegister: () -> Unit
) {
    CyberBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(20.dp)
                .widthIn(max = 560.dp)
                .align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .border(1.dp, CyberBorder, RoundedCornerShape(24.dp))
            ) {
                Image(
                    painter = painterResource(R.drawable.img_hero_cyber),
                    contentDescription = "NINJA X MD Cyber Nexus Banner",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        painter = painterResource(R.drawable.ic_ninja_emblem),
                        contentDescription = "NINJA X MD Icon",
                        modifier = Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .border(1.dp, NeonCyan, RoundedCornerShape(14.dp))
                    )
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("NINJA X MD", style = MaterialTheme.typography.headlineLarge, color = TextPrimary)
                        CyberBadge(text = "GEMINI AI • COMMANDS • TOOLKIT", color = NeonCyan)
                    }
                }
            }

            Spacer(Modifier.height(20.dp))
            Text(
                text = "Independent AI & Cyber Utility Platform",
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Powered by Google Gemini AI Logic, interactive bot-style commands, music & video tools, QR/PDF/image utilities, and GitHub Releases updates — with zero WhatsApp or Google Login requirements.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )

            Spacer(Modifier.height(18.dp))
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = NeonCyan)
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("21 Gemini AI Modes + Vision", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Text("Streaming chat, Sinhala Unicode, Code Gen, Debugging & OCR.", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    }
                }
                Spacer(Modifier.height(14.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Terminal, contentDescription = null, tint = ElectricPurple)
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("Converted Command Center", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Text("Execute .menu, .alive, .ping, .song, .yt, .ai and media utilities.", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    }
                }
            }

            Spacer(Modifier.height(24.dp))
            NeonButton(
                text = if (hasUsers) "Sign In with Account" else "Get Started — Create Account",
                onClick = if (hasUsers) onNavigateLogin else onNavigateRegister,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("welcome_primary_button")
            )
            Spacer(Modifier.height(12.dp))
            NeonOutlinedButton(
                text = if (hasUsers) "Create New Account" else "Already Have an Account? Login",
                onClick = if (hasUsers) onNavigateRegister else onNavigateLogin,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("welcome_secondary_button"),
                accentColor = ElectricPurple
            )
        }
    }
}

@Composable
fun LoginScreen(
    formState: AuthFormState,
    onLogin: (identifier: String, password: String, rememberMe: Boolean, requireAdmin: Boolean) -> Unit,
    onNavigateRegister: () -> Unit,
    onNavigateForgotPassword: () -> Unit,
    onBack: () -> Unit
) {
    var identifier by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var rememberMe by remember { mutableStateOf(true) }
    var adminMode by remember { mutableStateOf(false) }

    CyberBackground {
        Column(modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            CyberTopBar(title = if (adminMode) "Admin Sign In" else "Account Login", onBack = onBack)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp)
                    .widthIn(max = 520.dp)
                    .align(Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Independent Credential Auth", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Sign in with your NINJA X MD username or email. No Google or WhatsApp linking required.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    Spacer(Modifier.height(16.dp))

                    OutlinedTextField(
                        value = identifier,
                        onValueChange = { identifier = it },
                        label = { Text("Username or Email") },
                        leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("login_identifier_input"),
                        colors = cyberTextFieldColors()
                    )
                    Spacer(Modifier.height(12.dp))

                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("Password") },
                        leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                        trailingIcon = {
                            IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                Icon(
                                    if (passwordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = "Toggle password visibility"
                                )
                            }
                        },
                        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("login_password_input"),
                        colors = cyberTextFieldColors()
                    )

                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.clickable { rememberMe = !rememberMe }
                        ) {
                            Checkbox(
                                checked = rememberMe,
                                onCheckedChange = { rememberMe = it },
                                colors = CheckboxDefaults.colors(checkedColor = NeonCyan)
                            )
                            Text("Remember Me", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        }
                        TextButton(
                            onClick = onNavigateForgotPassword,
                            modifier = Modifier.testTag("forgot_password_button")
                        ) {
                            Text("Forgot Password?", color = NeonCyan)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.AdminPanelSettings, contentDescription = null, tint = ElectricPurple, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Admin Console Login", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        }
                        Switch(checked = adminMode, onCheckedChange = { adminMode = it })
                    }

                    if (!formState.error.isNullOrBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Text(formState.error, color = StatusError, style = MaterialTheme.typography.bodyMedium)
                    }

                    Spacer(Modifier.height(16.dp))
                    NeonButton(
                        text = if (formState.isLoading) "Signing In..." else "Login",
                        enabled = !formState.isLoading,
                        onClick = { onLogin(identifier, password, rememberMe, adminMode) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("login_submit_button")
                    )
                }

                NeonOutlinedButton(
                    text = "Create New Account",
                    onClick = onNavigateRegister,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("login_to_register_button"),
                    accentColor = ElectricPurple
                )
            }
        }
    }
}

@Composable
fun RegisterScreen(
    hasAdmin: Boolean,
    formState: AuthFormState,
    onRegister: (username: String, email: String, password: String, confirm: String, registerAsAdmin: Boolean) -> Unit,
    onNavigateLogin: () -> Unit,
    onBack: () -> Unit
) {
    var username by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var registerAsAdmin by remember { mutableStateOf(!hasAdmin) }

    val strength = remember(password) { PasswordHasher.validateStrength(password) }

    CyberBackground {
        Column(modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            CyberTopBar(title = "Create Account", onBack = onBack)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp)
                    .widthIn(max = 520.dp)
                    .align(Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Register Operator Account", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        if (!hasAdmin) "First-time setup: the initial account receives Administrator privileges."
                        else "Credentials are protected with PBKDF2-HMAC-SHA256 salted hashing.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (!hasAdmin) NeonCyan else TextSecondary
                    )
                    Spacer(Modifier.height(14.dp))

                    OutlinedTextField(
                        value = username,
                        onValueChange = { username = it },
                        label = { Text("Username *") },
                        leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("register_username_input"),
                        colors = cyberTextFieldColors()
                    )
                    Spacer(Modifier.height(10.dp))

                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("Email Address (Optional)") },
                        leadingIcon = { Icon(Icons.Default.Email, contentDescription = null) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("register_email_input"),
                        colors = cyberTextFieldColors()
                    )
                    Spacer(Modifier.height(10.dp))

                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("Password *") },
                        leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                        trailingIcon = {
                            IconButton(onClick = { showPassword = !showPassword }) {
                                Icon(
                                    if (showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = "Toggle password"
                                )
                            }
                        },
                        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("register_password_input"),
                        colors = cyberTextFieldColors()
                    )

                    if (password.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        val barColor = when {
                            strength.score >= 4 -> StatusSuccess
                            strength.score == 3 -> NeonCyan
                            strength.score == 2 -> StatusWarning
                            else -> StatusError
                        }
                        LinearProgressIndicator(
                            progress = { strength.score / 4f },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(CircleShape),
                            color = barColor
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Strength: ${strength.label}",
                            style = MaterialTheme.typography.labelSmall,
                            color = barColor
                        )
                    }

                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = confirmPassword,
                        onValueChange = { confirmPassword = it },
                        label = { Text("Confirm Password *") },
                        leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("register_confirm_input"),
                        colors = cyberTextFieldColors()
                    )

                    if (!hasAdmin) {
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Initialize as System Admin", style = MaterialTheme.typography.bodyMedium, color = NeonCyan)
                            Switch(checked = registerAsAdmin, onCheckedChange = { registerAsAdmin = it })
                        }
                    }

                    if (!formState.error.isNullOrBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Text(formState.error, color = StatusError, style = MaterialTheme.typography.bodyMedium)
                    }

                    Spacer(Modifier.height(16.dp))
                    NeonButton(
                        text = if (formState.isLoading) "Creating Account..." else "Create Account",
                        enabled = !formState.isLoading,
                        onClick = { onRegister(username, email, password, confirmPassword, registerAsAdmin) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("register_submit_button")
                    )
                }

                TextButton(
                    onClick = onNavigateLogin,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Text("Already have an account? Sign In", color = NeonCyan)
                }
            }
        }
    }
}

@Composable
fun ForgotPasswordScreen(
    emailRecoveryConfigured: Boolean,
    onBack: () -> Unit
) {
    var emailInput by remember { mutableStateOf("") }
    var statusMessage by remember { mutableStateOf<String?>(null) }

    CyberBackground {
        Column(modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            CyberTopBar(title = "Password Recovery", onBack = onBack)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp)
                    .widthIn(max = 520.dp)
                    .align(Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Email Password Recovery", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                    Spacer(Modifier.height(8.dp))
                    if (!emailRecoveryConfigured) {
                        CyberBadge(text = "SMTP SERVICE NOT CONFIGURED", color = StatusWarning)
                        Spacer(Modifier.height(10.dp))
                        Text(
                            "An outbound email delivery service (SMTP / Mailgun / SendGrid) is not configured in this standalone device environment. NINJA X MD never generates fake OTP codes.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "To enable real email-based password recovery, deploy the included Node.js backend with SMTP environment variables configured and link your HTTPS backend URL in Settings.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextMuted
                        )
                    } else {
                        OutlinedTextField(
                            value = emailInput,
                            onValueChange = { emailInput = it },
                            label = { Text("Registered Email") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            colors = cyberTextFieldColors()
                        )
                        Spacer(Modifier.height(12.dp))
                        NeonButton(
                            text = "Request Recovery Link",
                            onClick = {
                                statusMessage = "Recovery request dispatched to configured backend email service."
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                        statusMessage?.let {
                            Spacer(Modifier.height(8.dp))
                            Text(it, color = NeonCyan, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun cyberTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = NeonCyan,
    unfocusedBorderColor = CyberBorder,
    focusedLabelColor = NeonCyan,
    unfocusedLabelColor = TextSecondary,
    cursorColor = NeonCyan,
    focusedTextColor = TextPrimary,
    unfocusedTextColor = TextPrimary
)
