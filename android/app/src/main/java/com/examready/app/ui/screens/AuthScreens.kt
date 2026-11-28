package com.examready.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.examready.app.ui.components.DisclaimerBanner
import com.examready.app.ui.components.ExamCard
import com.examready.app.ui.components.ExamReadyTopBar
import com.examready.app.ui.components.SuccessBanner
import com.examready.app.ui.theme.ExamReadyColors

// Screen 1: Sign Up / Landing
@Composable
fun SignUpScreen(
    authError: String?,
    onSignUp: (String, String, String) -> Unit,
    onGoogleSignIn: () -> Unit,
    onDemoLogin: () -> Unit,
    onGoToLogin: () -> Unit
) {
    var fullName by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var acceptedTerms by remember { mutableStateOf(false) }

    val hasLength = password.length >= 8
    val hasLetterAndNumber = password.any { it.isLetter() } && password.any { it.isDigit() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ExamReadyColors.Background)
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {
        Spacer(modifier = Modifier.height(12.dp))
        Text("ExamReady", style = MaterialTheme.typography.headlineMedium, color = ExamReadyColors.Primary)
        Text("Know what to study first", style = MaterialTheme.typography.bodyMedium, color = ExamReadyColors.OnSurfaceVariant)
        Spacer(modifier = Modifier.height(18.dp))

        // Segmented Sign up / Log in toggle
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = ExamReadyColors.SurfaceVariant,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(modifier = Modifier.padding(4.dp)) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = ExamReadyColors.Surface,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        "Sign up",
                        style = MaterialTheme.typography.labelLarge,
                        color = ExamReadyColors.Primary,
                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 16.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onGoToLogin() }
                        .padding(vertical = 10.dp, horizontal = 16.dp)
                ) {
                    Text("Log in", style = MaterialTheme.typography.labelLarge, color = ExamReadyColors.OnSurfaceVariant)
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))
        if (!authError.isNullOrBlank()) {
            DisclaimerBanner(title = "Could not create account", body = authError, isError = true)
            Spacer(modifier = Modifier.height(12.dp))
        }

        ExamCard {
            OutlinedTextField(
                value = fullName,
                onValueChange = { fullName = it },
                label = { Text("Full name") },
                placeholder = { Text("Hamza Raza") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                label = { Text("Email address") },
                placeholder = { Text("hamza@example.com") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text("Password") },
                singleLine = true,
                visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    IconButton(onClick = { showPassword = !showPassword }) {
                        Icon(
                            if (showPassword) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                            contentDescription = "Toggle password visibility"
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "• At least 8 characters: ${if (hasLength) "OK" else "Pending"}\n• Mix of letters and numbers: ${if (hasLetterAndNumber) "OK" else "Pending"}",
                style = MaterialTheme.typography.bodySmall,
                color = if (hasLength && hasLetterAndNumber) ExamReadyColors.SuccessText else ExamReadyColors.OnSurfaceVariant
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = acceptedTerms, onCheckedChange = { acceptedTerms = it })
                Text(
                    "I agree to ExamReady Terms of Use and Privacy Policy",
                    style = MaterialTheme.typography.bodySmall
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = { onSignUp(fullName, email, password) },
                enabled = fullName.isNotBlank() && email.contains("@") && hasLength && hasLetterAndNumber && acceptedTerms,
                colors = ButtonDefaults.buttonColors(containerColor = ExamReadyColors.Primary),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Create account")
            }
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedButton(
                onClick = onGoogleSignIn,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Continue with Google")
            }
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedButton(
                onClick = onDemoLogin,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Explore Demo (Hamza Raza · BISE Lahore)")
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        Text(
            "Not affiliated with any official examination board. AI-drafted study aids are clearly labelled.",
            style = MaterialTheme.typography.bodySmall
        )
    }
}

// Screen 2: Log In
@Composable
fun LoginScreen(
    authError: String?,
    onBack: () -> Unit,
    onLogin: (String, String, Boolean) -> Unit,
    onGoogleSignIn: () -> Unit,
    onForgotPassword: (String) -> Unit,
    onGoToSignUp: () -> Unit
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var keepLoggedIn by remember { mutableStateOf(true) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ExamReadyColors.Background)
    ) {
        ExamReadyTopBar(title = "Welcome back", onBack = onBack)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            if (!authError.isNullOrBlank()) {
                DisclaimerBanner(title = "Login failed", body = authError, isError = true)
                Spacer(modifier = Modifier.height(12.dp))
            }

            ExamCard {
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Email address") },
                    isError = email.isNotEmpty() && !email.contains("@"),
                    supportingText = if (email.isNotEmpty() && !email.contains("@")) {
                        { Text("Enter a valid email address") }
                    } else null,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Password") },
                    singleLine = true,
                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        TextButton(onClick = { showPassword = !showPassword }) {
                            Text(if (showPassword) "Hide" else "Show")
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = keepLoggedIn, onCheckedChange = { keepLoggedIn = it })
                        Text("Keep me logged in", style = MaterialTheme.typography.bodySmall)
                    }
                    TextButton(onClick = { onForgotPassword(email.ifBlank { "hamza.raza@student.pk" }) }) {
                        Text("Forgot password?")
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = { onLogin(email, password, keepLoggedIn) },
                    enabled = email.contains("@") && password.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = ExamReadyColors.Primary),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Log in")
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onGoogleSignIn,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Continue with Google")
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("New to ExamReady?", style = MaterialTheme.typography.bodyMedium)
                TextButton(onClick = onGoToSignUp) { Text("Create account") }
            }
        }
    }
}

// Screen 3: Reset Password
@Composable
fun ResetPasswordScreen(
    email: String,
    onBack: () -> Unit,
    onResend: (String) -> Unit,
    onUseDifferentEmail: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ExamReadyColors.Background)
    ) {
        ExamReadyTopBar(title = "Reset password", onBack = onBack)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            SuccessBanner(
                title = "Reset link sent to $email",
                body = "The password reset link will expire in 30 minutes."
            )

            ExamCard {
                Text("If you do not see the email:", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(10.dp))
                listOf(
                    "1. Check your Spam, Junk, or Promotions folder.",
                    "2. Confirm that you typed $email correctly.",
                    "3. Wait 2 minutes before requesting another link."
                ).forEach { step ->
                    Text(step, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(vertical = 4.dp))
                }
                Spacer(modifier = Modifier.height(14.dp))
                Button(
                    onClick = { onResend(email) },
                    colors = ButtonDefaults.buttonColors(containerColor = ExamReadyColors.Primary),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Send the link again")
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(onClick = onUseDifferentEmail, modifier = Modifier.fillMaxWidth()) {
                    Text("Use a different email")
                }
            }
        }
    }
}
