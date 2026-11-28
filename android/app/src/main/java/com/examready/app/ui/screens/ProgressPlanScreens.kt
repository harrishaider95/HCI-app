package com.examready.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.examready.app.domain.model.TopicStatus
import com.examready.app.ui.components.DisclaimerBanner
import com.examready.app.ui.components.ExamCard
import com.examready.app.ui.components.ExamReadyTopBar
import com.examready.app.ui.components.SemanticTag
import com.examready.app.ui.components.SubjectMasteryBar
import com.examready.app.ui.theme.ExamReadyColors
import com.examready.app.ui.viewmodel.ExamReadyUiState
import java.time.LocalDate

// Screens 41, 42, 43: Progress & Plan (Overview, Study Plan This Week/Month, Chapters & Papers)
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProgressPlanScreen(
    state: ExamReadyUiState,
    onOpenChapter: (String) -> Unit,
    onToggleSessionDone: (String) -> Unit,
    onMoveSessionDate: (String, String) -> Unit,
    onAddCustomSession: (String, String, String, Int, String) -> Unit,
    onRebuildPlan: (Double) -> Unit,
    onToggleChapterDone: (String, Boolean) -> Unit,
    onOpenPastPapers: () -> Unit
) {
    var topMode by remember { mutableIntStateOf(0) } // 0 = Progress, 1 = Plan
    var progressSubTab by remember { mutableIntStateOf(0) } // 0 = Overview, 1 = Chapters, 2 = Papers
    var planHorizon by remember { mutableStateOf("This week") }
    var rescheduleItemId by remember { mutableStateOf<String?>(null) }
    var showAddSessionSheet by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ExamReadyColors.Background)
    ) {
        ExamReadyTopBar(
            title = if (topMode == 0) "Progress" else "Study plan",
            subtitle = "${state.daysToExam} days to exam · ${state.profile.dailyHours.toInt()} hours a day"
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top segmented switch: Progress / Plan
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = topMode == 0, onClick = { topMode = 0 }, label = { Text("Progress") })
                FilterChip(selected = topMode == 1, onClick = { topMode = 1 }, label = { Text("Plan") })
            }

            if (topMode == 0) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = progressSubTab == 0, onClick = { progressSubTab = 0 }, label = { Text("Overview") })
                    FilterChip(selected = progressSubTab == 1, onClick = { progressSubTab = 1 }, label = { Text("Chapters") })
                    FilterChip(selected = progressSubTab == 2, onClick = { progressSubTab = 2 }, label = { Text("Papers") })
                }

                when (progressSubTab) {
                    0 -> {
                        // Screen 41: Progress & Plan — Overview
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            ExamCard(modifier = Modifier.weight(1f)) {
                                Text("Syllabus covered", style = MaterialTheme.typography.bodySmall)
                                Text("${state.syllabusCoveredPct}%", style = MaterialTheme.typography.headlineMedium, color = ExamReadyColors.Primary)
                            }
                            ExamCard(modifier = Modifier.weight(1f)) {
                                Text("Average score", style = MaterialTheme.typography.bodySmall)
                                Text("${state.averageScorePct}%", style = MaterialTheme.typography.headlineMedium, color = ExamReadyColors.SuccessText)
                            }
                        }

                        ExamCard {
                            Text("By subject", style = MaterialTheme.typography.titleMedium)
                            Spacer(modifier = Modifier.height(10.dp))
                            state.subjects.forEach { sub ->
                                val subTopics = state.topics.filter { it.subjectName == sub.name }
                                val pct = if (subTopics.isEmpty()) 0 else (subTopics.sumOf { it.masteryScore } / subTopics.size)
                                SubjectMasteryBar(
                                    subjectName = sub.name,
                                    progressPct = pct,
                                    subtitle = "${subTopics.count { it.status == TopicStatus.STUDIED.label || it.status == TopicStatus.MASTERED.label }} of ${subTopics.size} chapters"
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                            }
                        }

                        ExamCard(onClick = { topMode = 1 }) {
                            Text("This week", style = MaterialTheme.typography.titleMedium)
                            Spacer(modifier = Modifier.height(6.dp))
                            state.studyPlan.take(5).forEach { s ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("${s.scheduledDate.takeLast(5)} · ${s.topicName}", style = MaterialTheme.typography.bodySmall)
                                    SemanticTag(s.status)
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text("Missed a day? Tap it in Plan to move it.", style = MaterialTheme.typography.bodySmall, color = ExamReadyColors.Primary)
                        }

                        state.topPriorityTopic?.let { top ->
                            ExamCard(highlighted = true, onClick = { onOpenChapter(top.topic.id) }) {
                                Text("Do this next", style = MaterialTheme.typography.labelLarge, color = ExamReadyColors.Primary)
                                Text("${top.topic.subjectName} · Ch ${top.topic.chapterNumber}: ${top.topic.name}", style = MaterialTheme.typography.titleMedium)
                                Text(top.reason, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }

                    1 -> {
                        // Screen 43: Progress by Chapter
                        state.topics.forEach { t ->
                            val isDone = t.status == TopicStatus.STUDIED.label || t.status == TopicStatus.MASTERED.label
                            ExamCard(onClick = { onOpenChapter(t.id) }) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${t.subjectName} · Ch ${t.chapterNumber}: ${t.name}", style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            "${t.status}${t.lastQuizScore?.let { " · Quiz $it%" } ?: ""}",
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                    OutlinedButton(onClick = { onToggleChapterDone(t.id, isDone) }) {
                                        Text(if (isDone) "Undo" else "Mark done")
                                    }
                                }
                            }
                        }
                        Text("Tap Undo on any chapter to revert its completion status cleanly.", style = MaterialTheme.typography.bodySmall)
                    }

                    else -> {
                        // Papers sub-tab (Screen 43)
                        ExamCard {
                            Text("Practice papers summary", style = MaterialTheme.typography.titleMedium)
                            Spacer(modifier = Modifier.height(6.dp))
                            state.quizAttempts.forEach { qa ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(qa.title, style = MaterialTheme.typography.bodyMedium)
                                    SemanticTag("${qa.percentage}%", ExamReadyColors.PrimaryContainer, ExamReadyColors.Primary)
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            OutlinedButton(onClick = onOpenPastPapers, modifier = Modifier.fillMaxWidth()) {
                                Text("Open past papers library")
                            }
                        }
                    }
                }
            } else {
                // Screen 42: Study Plan (This week / Month + Feasibility + Rescheduler)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = planHorizon == "This week", onClick = { planHorizon = "This week" }, label = { Text("This week") })
                    FilterChip(selected = planHorizon == "Month", onClick = { planHorizon = "Month" }, label = { Text("Month") })
                }

                state.planSummary?.let { summary ->
                    if (!summary.feasible) {
                        DisclaimerBanner(
                            title = "Schedule load alert (${summary.requiredHours}h needed vs ${summary.availableHours}h available)",
                            body = summary.suggestions.joinToString(" ")
                        )
                    }
                    ExamCard {
                        Text("Scheduling strategy", style = MaterialTheme.typography.titleSmall)
                        Text(summary.constraintBasedNote, style = MaterialTheme.typography.bodySmall)
                    }
                }

                val shownSessions = if (planHorizon == "This week") state.studyPlan.take(7) else state.studyPlan
                shownSessions.forEach { item ->
                    ExamCard(onClick = { rescheduleItemId = item.id }) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${item.subjectName} · ${item.topicName}", style = MaterialTheme.typography.titleSmall)
                                Text("${item.scheduledDate} · ${item.scheduledTime} · ${item.durationMinutes} min", style = MaterialTheme.typography.bodySmall)
                            }
                            SemanticTag(
                                text = when (item.status) {
                                    "done" -> "Done"
                                    "in_progress" -> "Today"
                                    else -> "Planned"
                                },
                                bg = if (item.status == "done") ExamReadyColors.SuccessBg else ExamReadyColors.PrimaryContainer,
                                fg = if (item.status == "done") ExamReadyColors.SuccessText else ExamReadyColors.Primary
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { onToggleSessionDone(item.id) }) {
                                Text(if (item.status == "done") "Reopen" else "Mark done")
                            }
                            OutlinedButton(onClick = { rescheduleItemId = item.id }) {
                                Text("Move day")
                            }
                        }
                    }
                }

                Text("Tap a day to move it. Nothing is lost.", style = MaterialTheme.typography.bodySmall)

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(onClick = { showAddSessionSheet = true }, modifier = Modifier.weight(1f)) {
                        Text("Add test or session")
                    }
                    Button(
                        onClick = { onRebuildPlan(state.profile.dailyHours) },
                        colors = ButtonDefaults.buttonColors(containerColor = ExamReadyColors.Primary),
                        modifier = Modifier.weight(1f)
                    ) { Text("Rebuild my plan") }
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
        }
    }

    if (rescheduleItemId != null) {
        val targetId = rescheduleItemId!!
        ModalBottomSheet(onDismissRequest = { rescheduleItemId = null }, containerColor = ExamReadyColors.Surface) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Move session to another day", style = MaterialTheme.typography.titleLarge)
                listOf(0L to "Today", 1L to "Tomorrow", 2L to "In 2 days", 3L to "In 3 days").forEach { (offset, label) ->
                    val targetDate = LocalDate.now().plusDays(offset).toString()
                    OutlinedButton(
                        onClick = {
                            onMoveSessionDate(targetId, targetDate)
                            rescheduleItemId = null
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("$label ($targetDate)") }
                }
            }
        }
    }

    if (showAddSessionSheet) {
        var topicName by remember { mutableStateOf("") }
        var minsText by remember { mutableStateOf("45") }
        ModalBottomSheet(onDismissRequest = { showAddSessionSheet = false }, containerColor = ExamReadyColors.Surface) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Add a test or study session", style = MaterialTheme.typography.titleLarge)
                OutlinedTextField(value = topicName, onValueChange = { topicName = it }, label = { Text("Topic or test name") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = minsText, onValueChange = { minsText = it }, label = { Text("Minutes") }, modifier = Modifier.fillMaxWidth())
                Button(
                    onClick = {
                        onAddCustomSession(
                            state.selectedStudySubject,
                            topicName.trim(),
                            "quiz",
                            minsText.toIntOrNull() ?: 45,
                            LocalDate.now().toString()
                        )
                        showAddSessionSheet = false
                    },
                    enabled = topicName.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = ExamReadyColors.Primary),
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Add to plan") }
            }
        }
    }
}
