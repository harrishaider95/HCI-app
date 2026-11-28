package com.examready.app.ui.screens

import android.content.Intent
import android.net.Uri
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.examready.app.domain.model.TopicStatus
import com.examready.app.ui.components.DisclaimerBanner
import com.examready.app.ui.components.ExamCard
import com.examready.app.ui.components.ExamReadyTopBar
import com.examready.app.ui.components.ProvenanceTag
import com.examready.app.ui.components.SemanticTag
import com.examready.app.ui.components.StudyTimerBottomSheet
import com.examready.app.ui.components.SuccessBanner
import com.examready.app.ui.theme.ExamReadyColors
import com.examready.app.ui.viewmodel.ExamReadyUiState

// Screens 12, 13, 19: Chapter Detail (1. Key Points, 2. Questions, 3. Quiz, 4. Done) + Completion Sheet
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChapterDetailScreen(
    state: ExamReadyUiState,
    topicId: String,
    onBack: () -> Unit,
    onStartQuiz: (String) -> Unit,
    onGenerateAiQuiz: (String) -> Unit,
    onMarkDone: (String) -> Unit,
    onOpenSelfMarkLong: () -> Unit,
    onOpenSelfMarkShort: () -> Unit,
    onStartTimer: (Int, String) -> Unit,
    onToggleTimerPause: () -> Unit,
    onCompleteTimer: () -> Unit,
    onLoadResources: (String, String) -> Unit
) {
    val context = LocalContext.current
    val topic = state.topics.firstOrNull { it.id == topicId } ?: state.topics.firstOrNull()
    var activeStep by remember { mutableIntStateOf(0) } // 0=Key points, 1=Questions, 2=Quiz, 3=Done
    var questionFilter by remember { mutableStateOf("All") }
    var showCompleteSheet by remember { mutableStateOf(false) }
    var showTimerSheet by remember { mutableStateOf(false) }
    var showResourcesSheet by remember { mutableStateOf(false) }

    if (topic == null) {
        ExamReadyTopBar(title = "Chapter detail", onBack = onBack)
        return
    }

    val isDone = topic.status == TopicStatus.STUDIED.label || topic.status == TopicStatus.MASTERED.label
    val chapterQuestions = state.questionBank.filter {
        it.chapterName.equals(topic.name, ignoreCase = true) || it.subjectName == topic.subjectName
    }
    val filteredQuestions = chapterQuestions.filter { questionFilter == "All" || it.type == questionFilter }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ExamReadyColors.Background)
    ) {
        ExamReadyTopBar(
            title = "Ch ${topic.chapterNumber}: ${topic.name}",
            subtitle = topic.subjectName,
            onBack = onBack,
            trailingContent = {
                IconButton(onClick = { showTimerSheet = true }) {
                    Icon(Icons.Outlined.Timer, contentDescription = "Study timer")
                }
            }
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SemanticTag("High priority", ExamReadyColors.PrimaryContainer, ExamReadyColors.Primary)
                SemanticTag("${topic.historicalMarks} marks")
                SemanticTag("${topic.frequencyCount} of ${topic.totalPapersAnalyzed} papers")
            }

            // 4-step segmented tabs: 1 Key points / 2 Questions / 3 Quiz / 4 Done
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    0 to "1 Key points",
                    1 to "2 Questions",
                    2 to "3 Quiz",
                    3 to if (isDone) "4 Done ✓" else "4 Done"
                ).forEach { (idx, label) ->
                    FilterChip(
                        selected = activeStep == idx,
                        onClick = {
                            if (idx == 2) onStartQuiz(topic.id)
                            else if (idx == 3) showCompleteSheet = true
                            else activeStep = idx
                        },
                        label = { Text(label) }
                    )
                }
            }

            if (activeStep == 0) {
                // Screen 12: Chapter Detail — 1. Key Points
                ExamCard {
                    Text("Key points to master", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(8.dp))
                    if (topic.keyPoints.isEmpty()) {
                        Text(topic.description, style = MaterialTheme.typography.bodyMedium)
                    } else {
                        topic.keyPoints.forEach { pt ->
                            Text("• $pt", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(vertical = 3.dp))
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = {
                            onLoadResources(topic.subjectName, topic.name)
                            showResourcesSheet = true
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Outlined.PlayCircle, contentDescription = null, modifier = Modifier.padding(end = 6.dp))
                        Text("Understand This Topic Better (Verified Guides)")
                    }
                }

                ExamCard {
                    Text("From past papers", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(8.dp))
                    chapterQuestions.take(3).forEach { q ->
                        Column(modifier = Modifier.padding(vertical = 6.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                SemanticTag(q.type)
                                q.boardYear?.let { SemanticTag(it) }
                                ProvenanceTag(q.sourceType)
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(q.questionText, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }

                Button(
                    onClick = { onStartQuiz(topic.id) },
                    colors = ButtonDefaults.buttonColors(containerColor = ExamReadyColors.Primary),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Start chapter quiz (10 questions)")
                }
                OutlinedButton(
                    onClick = { onGenerateAiQuiz(topic.id) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Generate AI practice quiz (AI-drafted)")
                }
                OutlinedButton(
                    onClick = { showCompleteSheet = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Mark chapter as done")
                }
            } else {
                // Screen 13: Chapter Detail — 2. Questions
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("All", "Short", "Long", "MCQ").forEach { f ->
                        FilterChip(selected = questionFilter == f, onClick = { questionFilter = f }, label = { Text(f) })
                    }
                }

                filteredQuestions.forEach { q ->
                    ExamCard(onClick = {
                        when (q.type) {
                            "Long" -> onOpenSelfMarkLong()
                            "Short" -> onOpenSelfMarkShort()
                            else -> onStartQuiz(topic.id)
                        }
                    }) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            SemanticTag("${q.type} · ${q.marks}m")
                            q.boardYear?.let { SemanticTag(it) }
                            ProvenanceTag(q.sourceType)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(q.questionText, style = MaterialTheme.typography.bodyMedium)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("Tap to practise & self-mark", style = MaterialTheme.typography.bodySmall, color = ExamReadyColors.Primary)
                    }
                }
            }
        }
    }

    // Screen 19: Chapter Completion Confirmation Bottom Sheet
    if (showCompleteSheet) {
        val quizScore = topic.lastQuizScore ?: 70
        ModalBottomSheet(onDismissRequest = { showCompleteSheet = false }, containerColor = ExamReadyColors.Surface) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Mark this chapter as done?", style = MaterialTheme.typography.titleLarge)
                if (quizScore < 75) {
                    DisclaimerBanner(
                        title = "Your quiz score was $quizScore%",
                        body = "Chapters under 75% stay in your spaced-repetition revision queue so you do not lose marks."
                    )
                } else {
                    SuccessBanner("Great mastery ($quizScore%)", "This chapter will move to lighter spaced revision.")
                }
                Button(
                    onClick = {
                        onMarkDone(topic.id)
                        showCompleteSheet = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ExamReadyColors.Primary),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Yes, mark as done")
                }
                OutlinedButton(onClick = { showCompleteSheet = false }, modifier = Modifier.fillMaxWidth()) {
                    Text("Not yet")
                }
                Spacer(modifier = Modifier.height(10.dp))
            }
        }
    }

    if (showTimerSheet) {
        StudyTimerBottomSheet(
            topicName = topic.name,
            secondsLeft = state.timerSecondsLeft,
            isRunning = state.timerRunning,
            onStartPreset = { mins -> onStartTimer(mins, topic.id) },
            onTogglePause = onToggleTimerPause,
            onComplete = onCompleteTimer,
            onDismiss = { showTimerSheet = false }
        )
    }

    if (showResourcesSheet) {
        ModalBottomSheet(onDismissRequest = { showResourcesSheet = false }, containerColor = ExamReadyColors.Surface) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Verified Learning Resources", style = MaterialTheme.typography.titleLarge)
                val bundle = state.learningResourcesBundle
                if (bundle == null) {
                    Text("Fetching Google Search-grounded guides & video tutorials...", style = MaterialTheme.typography.bodyMedium)
                } else {
                    Text(bundle.summary, style = MaterialTheme.typography.bodyMedium)
                    bundle.resources.forEach { res ->
                        ExamCard(onClick = {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(res.url)))
                            }
                        }) {
                            SemanticTag("${res.type} · ${res.source}", ExamReadyColors.PrimaryContainer, ExamReadyColors.Primary)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(res.title, style = MaterialTheme.typography.titleSmall)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}
