package com.examready.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.unit.dp
import com.examready.app.ui.components.ExamCard
import com.examready.app.ui.components.ExamReadyTopBar
import com.examready.app.ui.components.PriorityTag
import com.examready.app.ui.components.SemanticTag
import com.examready.app.ui.components.SuccessBanner
import com.examready.app.ui.theme.ExamReadyColors
import com.examready.app.ui.theme.ExamStrings
import com.examready.app.ui.viewmodel.ExamReadyUiState
import java.time.LocalTime

// Screens 7 & 8: Home Empty / First Launch & Home Active
@Composable
fun HomeScreen(
    state: ExamReadyUiState,
    onOpenNotifications: () -> Unit,
    onOpenChapter: (String) -> Unit,
    onOpenPastPapers: () -> Unit,
    onOpenGuessPaper: () -> Unit,
    onOpenStudyOrder: () -> Unit,
    onOpenProgress: () -> Unit,
    onOpenReminders: () -> Unit,
    onOpenAiTutor: () -> Unit,
    onOpenAnswerChecker: () -> Unit,
    onTriggerQuickRecall: () -> Unit,
    onOpenSocialHub: () -> Unit,
    onOpenNumericals: () -> Unit = {},
    onOpenFormulas: () -> Unit = {},
    onRefreshVerification: () -> Unit,
    onResendVerification: () -> Unit,
    onDismissFirstLaunch: () -> Unit
) {
    val firstName = state.profile.displayName.split(" ").firstOrNull().orEmpty().ifBlank { "Student" }
    val greeting = when (LocalTime.now().hour) {
        in 5..11 -> "Good morning, $firstName"
        in 12..16 -> "Good afternoon, $firstName"
        else -> "Good evening, $firstName"
    }
    val topPriority = state.topPriorityTopic
    var showWhy by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ExamReadyColors.Background)
    ) {
        ExamReadyTopBar(
            title = if (state.isFirstLaunchHome) "Welcome, $firstName" else greeting,
            subtitle = "${state.profile.board} · ${state.profile.classLevel}",
            unreadNotifications = state.unreadNotificationCount,
            onNotificationsClick = onOpenNotifications
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (state.isAuthenticated && !state.isEmailVerified && !state.isDemoMode) {
                ExamCard(highlighted = true) {
                    Text("Verify your email to unlock Cloud Sync & AI Tools", style = MaterialTheme.typography.titleSmall, color = ExamReadyColors.Primary)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "We sent a verification link to ${state.profile.email.ifBlank { "your email" }}. Verify it to enable Firestore backup, Q&A, and Gemini AI endpoints.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = onRefreshVerification,
                            colors = ButtonDefaults.buttonColors(containerColor = ExamReadyColors.Primary),
                            modifier = Modifier.weight(1f)
                        ) { Text("I've verified") }
                        OutlinedButton(
                            onClick = onResendVerification,
                            modifier = Modifier.weight(1f)
                        ) { Text("Resend link") }
                    }
                }
            }
            if (state.isFirstLaunchHome) {
                // Screen 7: Home — Empty / First Launch
                SuccessBanner(
                    title = "Your plan is ready",
                    body = "We ordered your chapters by board marks and frequency."
                )

                topPriority?.let { p ->
                    ExamCard(highlighted = true, onClick = {
                        onDismissFirstLaunch()
                        onOpenChapter(p.topic.id)
                    }) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SemanticTag("Start here", ExamReadyColors.Primary, ExamReadyColors.OnPrimary)
                            PriorityTag(p.tier)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("${p.topic.subjectName} · Ch ${p.topic.chapterNumber}: ${p.topic.name}", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(p.reason, style = MaterialTheme.typography.bodySmall)
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = {
                                onDismissFirstLaunch()
                                onOpenChapter(p.topic.id)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = ExamReadyColors.Primary),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Start Ch ${p.topic.chapterNumber} now")
                        }
                    }
                }

                ExamCard(onClick = onOpenProgress) {
                    Text("Your progress", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("0% syllabus covered · Complete your first chapter quiz to start tracking scores.", style = MaterialTheme.typography.bodySmall)
                }

                ExamCard(onClick = onOpenReminders) {
                    Text("Reminders", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Daily study reminder set for 6:00 PM · Quiet hours 10 PM – 7 AM.", style = MaterialTheme.typography.bodySmall)
                }

                ExamCard(onClick = onOpenStudyOrder) {
                    Text("Quick tour", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("1. Open Study for your priority order  2. Practise past papers  3. Track weak chapters in Progress.", style = MaterialTheme.typography.bodySmall)
                }

                OutlinedButton(
                    onClick = onDismissFirstLaunch,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Go to full dashboard")
                }
            } else {
                // Screen 8: Home — Active State
                topPriority?.let { p ->
                    ExamCard(highlighted = true) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                ExamStrings.nextUp(state.prefs.language),
                                style = MaterialTheme.typography.labelLarge,
                                color = ExamReadyColors.Primary
                            )
                            TextButton(onClick = { showWhy = !showWhy }) {
                                Text(if (showWhy) "Hide reason" else "Why this one?")
                            }
                        }
                        Text(
                            "${p.topic.subjectName} · Ch ${p.topic.chapterNumber}: ${p.topic.name}",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PriorityTag(p.tier)
                            SemanticTag("${p.topic.historicalMarks} marks")
                            SemanticTag("${p.topic.frequencyCount} of ${p.topic.totalPapersAnalyzed} papers")
                        }
                        AnimatedVisibility(visible = showWhy) {
                            Column {
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(p.reason, style = MaterialTheme.typography.bodySmall, color = ExamReadyColors.OnPrimaryContainer)
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = { onOpenChapter(p.topic.id) },
                            colors = ButtonDefaults.buttonColors(containerColor = ExamReadyColors.Primary),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(ExamStrings.startLearning(state.prefs.language))
                        }
                    }
                }

                // Countdown & Quick Paper Shortcuts
                ExamCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("${state.daysToExam} days to exam", style = MaterialTheme.typography.titleLarge, color = ExamReadyColors.Primary)
                            Text("Exam Readiness: ${state.readiness.total}%", style = MaterialTheme.typography.bodySmall)
                        }
                        SemanticTag("${state.profile.studyStreak} day streak", ExamReadyColors.SuccessBg, ExamReadyColors.SuccessText)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(onClick = onOpenPastPapers, modifier = Modifier.weight(1f)) {
                            Text(ExamStrings.pastPapers(state.prefs.language))
                        }
                        OutlinedButton(onClick = onOpenGuessPaper, modifier = Modifier.weight(1f)) {
                            Text(ExamStrings.guessPaper(state.prefs.language))
                        }
                    }
                }

                // Today's goal
                val doneMins = state.studySessions.sumOf { it.durationMinutes }
                val goalMins = (state.profile.dailyHours * 60).toInt().coerceAtLeast(60)
                ExamCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(ExamStrings.todaysGoal(state.prefs.language), style = MaterialTheme.typography.titleMedium)
                        Text("${doneMins / 60}h ${doneMins % 60}m of ${state.profile.dailyHours.toInt()}h", style = MaterialTheme.typography.labelLarge, color = ExamReadyColors.Primary)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { (doneMins.toFloat() / goalMins).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                        color = ExamReadyColors.Primary,
                        trackColor = ExamReadyColors.SurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    state.studyPlan.take(3).forEach { session ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { session.topicId?.let(onOpenChapter) }
                                .padding(vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${session.subjectName}: ${session.topicName}", style = MaterialTheme.typography.bodyMedium)
                                Text("${session.durationMinutes} min · ${session.scheduledTime}", style = MaterialTheme.typography.bodySmall)
                            }
                            SemanticTag(
                                text = when (session.status) {
                                    "done" -> "Done"
                                    "in_progress" -> "In progress"
                                    else -> "Planned"
                                },
                                bg = if (session.status == "done") ExamReadyColors.SuccessBg else ExamReadyColors.PrimaryContainer,
                                fg = if (session.status == "done") ExamReadyColors.SuccessText else ExamReadyColors.Primary
                            )
                        }
                    }
                }

                // Split stats: Syllabus covered & Average score
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    ExamCard(modifier = Modifier.weight(1f), onClick = onOpenProgress) {
                        Text(ExamStrings.syllabusCovered(state.prefs.language), style = MaterialTheme.typography.bodySmall)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("${state.syllabusCoveredPct}%", style = MaterialTheme.typography.headlineMedium, color = ExamReadyColors.Primary)
                    }
                    ExamCard(modifier = Modifier.weight(1f), onClick = onOpenProgress) {
                        Text(ExamStrings.averageScore(state.prefs.language), style = MaterialTheme.typography.bodySmall)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("${state.averageScorePct}%", style = MaterialTheme.typography.headlineMedium, color = ExamReadyColors.SuccessText)
                    }
                }

                // AI Tools & Quick Recall Ecosystem Card
                ExamCard {
                    Text("AI Study Tools & Quick Check", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = onOpenAiTutor, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Outlined.CameraAlt, contentDescription = null, modifier = Modifier.padding(end = 4.dp))
                            Text("AI Tutor")
                        }
                        OutlinedButton(onClick = onOpenAnswerChecker, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Outlined.Description, contentDescription = null, modifier = Modifier.padding(end = 4.dp))
                            Text("Checker")
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = onTriggerQuickRecall, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Outlined.Lightbulb, contentDescription = null, modifier = Modifier.padding(end = 4.dp))
                            Text("Quick Recall")
                        }
                        OutlinedButton(onClick = onOpenSocialHub, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.padding(end = 4.dp))
                            Text("Q&A & Portals")
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = onOpenNumericals, modifier = Modifier.weight(1f)) {
                            Text("Numericals")
                        }
                        OutlinedButton(onClick = onOpenFormulas, modifier = Modifier.weight(1f)) {
                            Text("Formula Cards")
                        }
                    }
                }

                // Upcoming Paper Reminder Card
                ExamCard(onClick = onOpenReminders) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Upcoming: Physics paper", style = MaterialTheme.typography.titleSmall)
                            Text("Revision checkpoints active", style = MaterialTheme.typography.bodySmall)
                        }
                        SemanticTag("Reminder on", ExamReadyColors.SuccessBg, ExamReadyColors.SuccessText)
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
