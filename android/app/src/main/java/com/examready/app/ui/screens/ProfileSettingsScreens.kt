package com.examready.app.ui.screens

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.examready.app.domain.model.TopicStatus
import com.examready.app.ui.components.DisclaimerBanner
import com.examready.app.ui.components.ExamCard
import com.examready.app.ui.components.ExamReadyTopBar
import com.examready.app.ui.components.PageLoadErrorCard
import com.examready.app.ui.components.SemanticTag
import com.examready.app.ui.components.SuccessBanner
import com.examready.app.ui.theme.ExamReadyColors
import com.examready.app.ui.theme.ExamStrings
import com.examready.app.ui.viewmodel.ExamReadyUiState

// Screen 46: Profile and Settings Hub
@Composable
fun ProfileHubScreen(
    state: ExamReadyUiState,
    onOpenOverview: () -> Unit,
    onChangeExamDetails: () -> Unit,
    onOpenReminders: () -> Unit,
    onOpenAccountSettings: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenOfflineGuide: () -> Unit,
    onOpenSocialAndPortals: () -> Unit,
    onExportProgress: () -> Unit,
    onResetProgress: () -> Unit,
    onLogOut: () -> Unit,
    onOpenDeleteAccount: () -> Unit
) {
    val initials = state.profile.displayName.split(" ").mapNotNull { it.firstOrNull()?.uppercaseChar() }.take(2).joinToString("").ifBlank { "HR" }
    var showResetConfirmDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ExamReadyColors.Background)
    ) {
        ExamReadyTopBar(title = ExamStrings.profileSettingsTitle(state.prefs.language))
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ExamCard(onClick = onOpenOverview) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(ExamReadyColors.PrimaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(initials, style = MaterialTheme.typography.titleLarge, color = ExamReadyColors.Primary)
                    }
                    Spacer(modifier = Modifier.padding(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(state.profile.displayName, style = MaterialTheme.typography.titleLarge)
                        Text(state.profile.email.ifBlank { "hamza.raza@student.pk" }, style = MaterialTheme.typography.bodySmall)
                    }
                    Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null)
                }
            }

            ExamCard(highlighted = true) {
                Text("Your exam", style = MaterialTheme.typography.titleSmall, color = ExamReadyColors.Primary)
                Text("${state.profile.board} · ${state.profile.classLevel} (${state.profile.group})", style = MaterialTheme.typography.bodyMedium)
                Text("Exam date: ${state.profile.examDate} · ${state.profile.dailyHours.toInt()}h/day", style = MaterialTheme.typography.bodySmall)
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedButton(onClick = onChangeExamDetails) { Text("Change exam details") }
            }

            listOf(
                "Reminders & quiet hours" to onOpenReminders,
                "Account, language (English · اردو) & text size" to onOpenAccountSettings,
                "Q&A, Friends, Teacher & Parent Portals" to onOpenSocialAndPortals,
                "About ExamReady" to onOpenAbout,
                "Offline & connection status" to onOpenOfflineGuide,
                "Download progress (PDF)" to onExportProgress,
                "Reset progress" to { showResetConfirmDialog = true }
            ).forEach { (label, action) ->
                ExamCard(onClick = action) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(label, style = MaterialTheme.typography.bodyMedium)
                        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null)
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = onLogOut, modifier = Modifier.weight(1f)) { Text("Log out") }
                OutlinedButton(onClick = onOpenDeleteAccount, modifier = Modifier.weight(1f)) {
                    Text("Delete account", color = ExamReadyColors.ErrorText)
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
        }
    }

    if (showResetConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showResetConfirmDialog = false },
            title = { Text("Reset all progress?") },
            text = { Text("This will clear your chapter mastery scores, quiz attempts, and logged study hours. Your exam profile and syllabus remain.") },
            confirmButton = {
                Button(
                    onClick = {
                        showResetConfirmDialog = false
                        onResetProgress()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ExamReadyColors.ErrorText)
                ) { Text("Reset progress") }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirmDialog = false }) { Text("Cancel") }
            }
        )
    }
}

// Screen 47: Profile Overview
@Composable
fun ProfileOverviewScreen(
    state: ExamReadyUiState,
    onBack: () -> Unit,
    onOpenEditAccount: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val initials = state.profile.displayName.split(" ").mapNotNull { it.firstOrNull()?.uppercaseChar() }.take(2).joinToString("").ifBlank { "HR" }
    val doneChapters = state.topics.count { it.status == TopicStatus.STUDIED.label || it.status == TopicStatus.MASTERED.label }
    val weakTopics = state.topics.filter { it.masteryScore < 60 }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ExamReadyColors.Background)
    ) {
        ExamReadyTopBar(title = "Profile overview", onBack = onBack)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ExamCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier.size(56.dp).clip(CircleShape).background(ExamReadyColors.Primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(initials, style = MaterialTheme.typography.titleLarge, color = Color.White)
                    }
                    Spacer(modifier = Modifier.padding(8.dp))
                    Column {
                        Text(state.profile.displayName, style = MaterialTheme.typography.titleLarge)
                        Text("${state.profile.board} · ${state.profile.classLevel}", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ExamCard(modifier = Modifier.weight(1f)) {
                    Text("$doneChapters of ${state.topics.size}", style = MaterialTheme.typography.titleLarge, color = ExamReadyColors.Primary)
                    Text("chapters", style = MaterialTheme.typography.bodySmall)
                }
                ExamCard(modifier = Modifier.weight(1f)) {
                    Text("${state.quizAttempts.size}", style = MaterialTheme.typography.titleLarge, color = ExamReadyColors.Primary)
                    Text("quizzes", style = MaterialTheme.typography.bodySmall)
                }
                ExamCard(modifier = Modifier.weight(1f)) {
                    Text("${state.profile.studyStreak} days", style = MaterialTheme.typography.titleLarge, color = ExamReadyColors.SuccessText)
                    Text("best streak", style = MaterialTheme.typography.bodySmall)
                }
            }

            ExamCard {
                Text("Weak chapters to focus on", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(6.dp))
                weakTopics.take(4).forEach { w ->
                    Text("• ${w.subjectName}: ${w.name} (${w.masteryScore}%)", style = MaterialTheme.typography.bodySmall)
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = onOpenEditAccount,
                    colors = ButtonDefaults.buttonColors(containerColor = ExamReadyColors.Primary),
                    modifier = Modifier.weight(1f)
                ) { Text("Edit profile") }
                OutlinedButton(onClick = onOpenSettings, modifier = Modifier.weight(1f)) { Text("Settings") }
            }
        }
    }
}

// Screen 48: Account Settings
@Composable
fun AccountSettingsScreen(
    state: ExamReadyUiState,
    onBack: () -> Unit,
    onSave: (String, String, Boolean) -> Unit,
    onSendResetPassword: () -> Unit,
    onDownloadProgress: () -> Unit,
    onResetProgress: () -> Unit,
    onOpenDeleteAccount: () -> Unit
) {
    var displayName by remember { mutableStateOf(state.profile.displayName) }
    var language by remember { mutableStateOf(state.prefs.language) }
    var largeText by remember { mutableStateOf(state.prefs.largeText) }
    var showResetConfirmDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ExamReadyColors.Background)
    ) {
        ExamReadyTopBar(title = ExamStrings.accountSettingsTitle(language), onBack = onBack)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ExamCard {
                OutlinedTextField(value = displayName, onValueChange = { displayName = it }, label = { Text("Full name") }, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(8.dp))
                Text("Email: ${state.profile.email.ifBlank { "hamza.raza@student.pk" }}", style = MaterialTheme.typography.bodySmall)
                TextButton(onClick = onSendResetPassword) { Text("Change password") }
            }

            ExamCard {
                Text("Language", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = language == "en", onClick = { language = "en" }, label = { Text("English") })
                    FilterChip(selected = language == "ur", onClick = { language = "ur" }, label = { Text("اردو") })
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text("Text size", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = !largeText, onClick = { largeText = false }, label = { Text("Normal") })
                    FilterChip(selected = largeText, onClick = { largeText = true }, label = { Text("Large text") })
                }
            }

            ExamCard {
                TextButton(onClick = onDownloadProgress) { Text("Download my progress (PDF)") }
                TextButton(onClick = { showResetConfirmDialog = true }) { Text("Reset all progress") }
                TextButton(onClick = onOpenDeleteAccount) { Text("Delete my account", color = ExamReadyColors.ErrorText) }
            }

            Button(
                onClick = {
                    onSave(displayName, language, largeText)
                    onBack()
                },
                colors = ButtonDefaults.buttonColors(containerColor = ExamReadyColors.Primary),
                modifier = Modifier.fillMaxWidth()
            ) { Text(ExamStrings.saveChanges(language)) }
        }
    }

    if (showResetConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showResetConfirmDialog = false },
            title = { Text("Reset all progress?") },
            text = { Text("This will clear your chapter mastery scores, quiz attempts, and logged study hours.") },
            confirmButton = {
                Button(
                    onClick = {
                        showResetConfirmDialog = false
                        onResetProgress()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ExamReadyColors.ErrorText)
                ) { Text("Reset progress") }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirmDialog = false }) { Text("Cancel") }
            }
        )
    }
}

// Screen 49: Delete Account Confirmation
@Composable
fun DeleteAccountScreen(
    state: ExamReadyUiState,
    onBack: () -> Unit,
    onDownloadProgress: () -> Unit,
    onConfirmDelete: () -> Unit
) {
    var emailInput by remember { mutableStateOf("") }
    var understood by remember { mutableStateOf(false) }
    val targetEmail = state.profile.email.ifBlank { "hamza.raza@student.pk" }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ExamReadyColors.Background)
    ) {
        ExamReadyTopBar(title = "Delete account", onBack = onBack)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            DisclaimerBanner(
                title = "This cannot be undone",
                body = "Your chapters, quiz history, mock exam results, and study plans will be permanently deleted.",
                isError = true
            )

            OutlinedButton(onClick = onDownloadProgress, modifier = Modifier.fillMaxWidth()) {
                Text("Download my progress first")
            }

            ExamCard {
                OutlinedTextField(
                    value = emailInput,
                    onValueChange = { emailInput = it },
                    label = { Text("Type $targetEmail to confirm") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = understood, onCheckedChange = { understood = it })
                    Text("I understand my data will be permanently deleted", style = MaterialTheme.typography.bodySmall)
                }
            }

            Button(
                onClick = onConfirmDelete,
                enabled = understood && emailInput.trim().equals(targetEmail, ignoreCase = true),
                colors = ButtonDefaults.buttonColors(containerColor = ExamReadyColors.ErrorText),
                modifier = Modifier.fillMaxWidth()
            ) { Text("Delete my account") }

            OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) {
                Text("Keep my account")
            }
        }
    }
}

// Screen 50: About ExamReady
@Composable
fun AboutScreen(
    onBack: () -> Unit,
    onReportProblem: (String) -> Unit
) {
    var activeLegalDialog by remember { mutableStateOf<String?>(null) }
    var showReportDialog by remember { mutableStateOf(false) }
    var issueText by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ExamReadyColors.Background)
    ) {
        ExamReadyTopBar(title = "About ExamReady", onBack = onBack)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            listOf(
                "AI-drafted questions" to "Practice items generated or checked by AI are always marked with an 'AI-drafted' badge.",
                "Predictions" to "Topic probability and Guess Paper 2027 sets are statistical estimates from past papers, never leaks.",
                "Not affiliated" to "ExamReady is an independent study companion and is not affiliated with any BISE, PMDC, or university board.",
                "Your data" to "Your syllabus, answers, and study hours are private by default. Social features are strictly opt-in."
            ).forEach { (title, body) ->
                ExamCard {
                    Text(title, style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(body, style = MaterialTheme.typography.bodySmall)
                }
            }

            ExamCard {
                TextButton(onClick = { activeLegalDialog = "terms" }) { Text("Terms of use") }
                TextButton(onClick = { activeLegalDialog = "privacy" }) { Text("Privacy policy") }
                TextButton(onClick = { showReportDialog = true }) { Text("Report a problem") }
            }
        }
    }

    activeLegalDialog?.let { kind ->
        val isTerms = kind == "terms"
        AlertDialog(
            onDismissRequest = { activeLegalDialog = null },
            title = { Text(if (isTerms) "Terms of use" else "Privacy policy") },
            text = {
                Text(
                    if (isTerms) {
                        "ExamReady provides study planning, past-paper practice, and AI-assisted study explanations for personal academic preparation. Predicted topics and guess papers are statistical practice estimates, never guaranteed exam questions."
                    } else {
                        "Your profile, study sessions, quizzes, and handwritten evaluation records belong to your account. Cloud sync and AI features require a verified account; social sharing and parent/teacher portals are opt-in and can be revoked anytime."
                    }
                )
            },
            confirmButton = {
                Button(
                    onClick = { activeLegalDialog = null },
                    colors = ButtonDefaults.buttonColors(containerColor = ExamReadyColors.Primary)
                ) { Text("Close") }
            }
        )
    }

    if (showReportDialog) {
        AlertDialog(
            onDismissRequest = { showReportDialog = false },
            title = { Text("Report a problem") },
            text = {
                OutlinedTextField(
                    value = issueText,
                    onValueChange = { issueText = it },
                    label = { Text("Describe the issue or wrong question") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (issueText.isNotBlank()) {
                            onReportProblem(issueText.trim())
                            issueText = ""
                            showReportDialog = false
                        }
                    },
                    enabled = issueText.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = ExamReadyColors.Primary)
                ) { Text("Send report") }
            },
            dismissButton = {
                TextButton(onClick = { showReportDialog = false }) { Text("Cancel") }
            }
        )
    }
}

// Screen 51: Offline & Error Resilience State
@Composable
fun OfflineErrorStateScreen(
    state: ExamReadyUiState,
    onBack: () -> Unit,
    onRetryConnection: () -> Unit,
    onGoHome: () -> Unit,
    onToggleSimulateError: (Boolean) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ExamReadyColors.Background)
    ) {
        ExamReadyTopBar(title = "Offline & resilience", onBack = onBack)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            DisclaimerBanner(
                title = if (state.isOffline) "You are offline" else "Offline readiness active",
                body = "Opened chapters, saved past papers, and timed mock-exam drafts remain available locally via Room."
            )

            ExamCard {
                Text("What still works offline", style = MaterialTheme.typography.titleMedium, color = ExamReadyColors.SuccessText)
                Spacer(modifier = Modifier.height(6.dp))
                Text("• View priority study order & key points\n• Practise saved chapter quizzes & self-marking\n• Continue paused mock papers (auto-saved)", style = MaterialTheme.typography.bodySmall)
            }

            ExamCard {
                Text("Needs internet", style = MaterialTheme.typography.titleMedium, color = ExamReadyColors.WarningText)
                Spacer(modifier = Modifier.height(6.dp))
                Text("• AI Tutor camera OCR & step-by-step solver\n• AI Handwritten Answer Checker\n• Google Search-grounded guides & Q&A sync", style = MaterialTheme.typography.bodySmall)
            }

            Button(
                onClick = onRetryConnection,
                colors = ButtonDefaults.buttonColors(containerColor = ExamReadyColors.Primary),
                modifier = Modifier.fillMaxWidth()
            ) { Text("Try again") }

            if (state.simulateErrorState) {
                PageLoadErrorCard(
                    onRetry = { onToggleSimulateError(false) },
                    onGoHome = onGoHome
                )
            } else {
                OutlinedButton(onClick = { onToggleSimulateError(true) }, modifier = Modifier.fillMaxWidth()) {
                    Text("Preview page load error fallback")
                }
            }
        }
    }
}
