package com.examready.app.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.examready.app.domain.model.PriorityTier
import com.examready.app.ui.components.DisclaimerBanner
import com.examready.app.ui.components.ExamCard
import com.examready.app.ui.components.ExamReadyTopBar
import com.examready.app.ui.components.PriorityTag
import com.examready.app.ui.components.ProvenanceTag
import com.examready.app.ui.components.SemanticTag
import com.examready.app.ui.theme.ExamReadyColors
import com.examready.app.ui.viewmodel.ExamReadyUiState
import com.examready.app.util.PdfExporter

// Screen 25: Predicted Paper / Topics
@Composable
fun PredictedTopicsScreen(
    state: ExamReadyUiState,
    onBack: () -> Unit,
    onSelectSubject: (String) -> Unit,
    onOpenPredictionMethod: (String) -> Unit,
    onBuildFromPrediction: () -> Unit,
    onOpenGuessPaper: () -> Unit
) {
    val subjectNames = state.subjects.map { it.name }.ifEmpty { listOf("Physics", "Chemistry", "Mathematics") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ExamReadyColors.Background)
    ) {
        ExamReadyTopBar(title = "Predicted topics", onBack = onBack)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            DisclaimerBanner(
                title = "Read this first",
                body = "Predictions are statistical estimates from past papers (2019–2024), not guaranteed exam leaks. Study the full syllabus."
            )

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                subjectNames.forEach { sub ->
                    FilterChip(
                        selected = state.selectedPredictionSubject == sub,
                        onClick = { onSelectSubject(sub) },
                        label = { Text(sub) }
                    )
                }
            }

            state.predictedTopics.forEach { pred ->
                ExamCard(onClick = { onOpenPredictionMethod(pred.topic.id) }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Ch ${pred.topic.chapterNumber}: ${pred.topic.name}", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        PriorityTag(pred.likelihood)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(pred.rationale, style = MaterialTheme.typography.bodySmall)
                }
            }

            ExamCard(onClick = {
                state.predictedTopics.firstOrNull()?.let { onOpenPredictionMethod(it.topic.id) }
            }) {
                Text("How we calculate predictions", style = MaterialTheme.typography.titleSmall, color = ExamReadyColors.Primary)
                Text("Tap to see 2019–2024 evidence by year and weighting steps.", style = MaterialTheme.typography.bodySmall)
            }

            Button(
                onClick = onBuildFromPrediction,
                colors = ButtonDefaults.buttonColors(containerColor = ExamReadyColors.Primary),
                modifier = Modifier.fillMaxWidth()
            ) { Text("Build paper from prediction") }
            OutlinedButton(onClick = onOpenGuessPaper, modifier = Modifier.fillMaxWidth()) {
                Text("Open guess paper 2027")
            }
        }
    }
}

// Screen 26: Prediction Evidence & Calculation Detail
@Composable
fun PredictionMethodScreen(
    state: ExamReadyUiState,
    topicId: String,
    onBack: () -> Unit,
    onStudyChapter: (String) -> Unit
) {
    val pred = state.predictedTopics.firstOrNull { it.topic.id == topicId } ?: state.predictedTopics.firstOrNull() ?: return

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ExamReadyColors.Background)
    ) {
        ExamReadyTopBar(title = "How we calculate", subtitle = pred.topic.name, onBack = onBack)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            DisclaimerBanner(
                title = "Probability estimate (${pred.confidencePct}%)",
                body = "Reflects recurring weightage across 2019–2024 annual papers."
            )

            ExamCard {
                Text("Evidence by year", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    (2019..2024).forEach { yr ->
                        val appeared = yr in pred.yearsAppeared
                        SemanticTag(
                            text = yr.toString(),
                            bg = if (appeared) ExamReadyColors.PrimaryContainer else ExamReadyColors.SurfaceVariant,
                            fg = if (appeared) ExamReadyColors.Primary else ExamReadyColors.OnSurfaceVariant
                        )
                    }
                }
            }

            ExamCard {
                Text("The steps", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(6.dp))
                pred.evidenceSteps.forEach { step ->
                    Text(step, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(vertical = 3.dp))
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text("Source: ${state.profile.board} 2019–2024 sample archive", style = MaterialTheme.typography.bodySmall)
            }

            Button(
                onClick = { onStudyChapter(pred.topic.id) },
                colors = ButtonDefaults.buttonColors(containerColor = ExamReadyColors.Primary),
                modifier = Modifier.fillMaxWidth()
            ) { Text("Study this chapter") }
        }
    }
}

// Screen 27: Guess Paper Overview
@Composable
fun GuessPaperOverviewScreen(
    state: ExamReadyUiState,
    onBack: () -> Unit,
    onSelectSubject: (String) -> Unit,
    onOpenGuessSections: () -> Unit,
    onPractiseTimed: () -> Unit,
    onOpenActions: () -> Unit
) {
    val subjectNames = state.subjects.map { it.name }.ifEmpty { listOf("Physics", "Chemistry", "Mathematics") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ExamReadyColors.Background)
    ) {
        ExamReadyTopBar(title = "Guess paper 2027", onBack = onBack)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            DisclaimerBanner(
                title = "What this is",
                body = "A curated practice mock paper combining frequent past-paper questions and AI-drafted similar questions (clearly tagged)."
            )

            ExamCard(highlighted = true) {
                Text("${state.guessPaper.subjectName} Guess paper 2027", style = MaterialTheme.typography.titleLarge)
                Text("${state.guessPaper.generatedDateLabel} · Sections A, B, and C", style = MaterialTheme.typography.bodySmall)
            }

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                subjectNames.forEach { sub ->
                    FilterChip(
                        selected = state.selectedPredictionSubject == sub,
                        onClick = { onSelectSubject(sub) },
                        label = { Text(sub) }
                    )
                }
            }

            ExamCard {
                Text("How it is made", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(6.dp))
                listOf(
                    "1. Rank chapters by marks weightage & 6-year recurrence.",
                    "2. Pick high-frequency MCQs, Short, and Long questions.",
                    "3. Label every item as 'Past paper' or 'AI-drafted'.",
                    "4. Pair with timed practice & marking schemes."
                ).forEach { s ->
                    Text(s, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(vertical = 2.dp))
                }
            }

            Button(
                onClick = onOpenGuessSections,
                colors = ButtonDefaults.buttonColors(containerColor = ExamReadyColors.Primary),
                modifier = Modifier.fillMaxWidth()
            ) { Text("Open guess paper") }
            OutlinedButton(onClick = onPractiseTimed, modifier = Modifier.fillMaxWidth()) {
                Text("Practise it as a timed paper")
            }
            OutlinedButton(onClick = onOpenActions, modifier = Modifier.fillMaxWidth()) {
                Text("More actions & PDF download")
            }
        }
    }
}

// Screens 28, 29, 30: Guess Paper Sections A (MCQs), B (Short), C (Long)
@Composable
fun GuessPaperSectionsScreen(
    state: ExamReadyUiState,
    onBack: () -> Unit,
    onOpenQuestionEvidence: (String) -> Unit,
    onPractiseSectionC: () -> Unit
) {
    var activeSection by remember { mutableStateOf("A") }
    val guess = state.guessPaper
    val list = when (activeSection) {
        "A" -> guess.sectionAMcqs
        "B" -> guess.sectionBShort
        else -> guess.sectionCLong
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ExamReadyColors.Background)
    ) {
        ExamReadyTopBar(title = "${guess.subjectName} Guess Paper 2027", onBack = onBack)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = activeSection == "A", onClick = { activeSection = "A" }, label = { Text("Section A: MCQs") })
                FilterChip(selected = activeSection == "B", onClick = { activeSection = "B" }, label = { Text("Section B: Short") })
                FilterChip(selected = activeSection == "C", onClick = { activeSection = "C" }, label = { Text("Section C: Long") })
            }

            val headerNote = when (activeSection) {
                "A" -> "Section A · Objective MCQs (1 mark each)"
                "B" -> "Section B · Attempt 9 of 12 · 2 marks each"
                else -> "Section C · Attempt 3 of 5 · 5 marks each"
            }
            Text(headerNote, style = MaterialTheme.typography.titleSmall, color = ExamReadyColors.Primary)

            list.forEach { q ->
                ExamCard(onClick = { onOpenQuestionEvidence(q.id) }) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ProvenanceTag(q.sourceType)
                        PriorityTag(
                            when (q.likelihood) {
                                "High" -> PriorityTier.HIGH
                                "Medium" -> PriorityTier.MEDIUM
                                else -> PriorityTier.LOWER
                            }
                        )
                        if (q.yearsAsked.isNotEmpty()) {
                            SemanticTag(q.yearsAsked.joinToString(", "))
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(q.questionText, style = MaterialTheme.typography.bodyMedium)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Tap for pattern & evidence →", style = MaterialTheme.typography.bodySmall, color = ExamReadyColors.Primary)
                }
            }

            if (activeSection == "C") {
                Button(
                    onClick = onPractiseSectionC,
                    colors = ButtonDefaults.buttonColors(containerColor = ExamReadyColors.Primary),
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Practise Section C") }
            }
        }
    }
}

// Screen 31: Question Evidence ("Why this question?")
@Composable
fun QuestionEvidenceScreen(
    state: ExamReadyUiState,
    questionId: String,
    onBack: () -> Unit,
    onOpenModelAnswer: (String) -> Unit,
    onStudyChapter: (String) -> Unit
) {
    val q = state.questionBank.firstOrNull { it.id == questionId } ?: state.questionBank.first()
    val topicId = state.topics.firstOrNull { it.name.equals(q.chapterName, ignoreCase = true) }?.id
        ?: state.topics.firstOrNull()?.id.orEmpty()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ExamReadyColors.Background)
    ) {
        ExamReadyTopBar(title = "Why this question?", onBack = onBack)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ExamCard {
                ProvenanceTag(q.sourceType)
                Spacer(modifier = Modifier.height(8.dp))
                Text(q.questionText, style = MaterialTheme.typography.titleMedium)
            }

            ExamCard {
                Text("Evidence by year", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    (2019..2024).forEach { yr ->
                        val asked = yr in q.yearsAsked
                        SemanticTag(
                            yr.toString(),
                            bg = if (asked) ExamReadyColors.PrimaryContainer else ExamReadyColors.SurfaceVariant,
                            fg = if (asked) ExamReadyColors.Primary else ExamReadyColors.OnSurfaceVariant
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text("Pattern", style = MaterialTheme.typography.titleSmall)
                Text(
                    "Recurring in alternating annual sessions for ${q.chapterName}. Frequently paired with numerical follow-ups.",
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = { onOpenModelAnswer(q.id) },
                    colors = ButtonDefaults.buttonColors(containerColor = ExamReadyColors.Primary),
                    modifier = Modifier.weight(1f)
                ) { Text("Model answer") }
                OutlinedButton(onClick = { onStudyChapter(topicId) }, modifier = Modifier.weight(1f)) {
                    Text("Study chapter")
                }
            }
        }
    }
}

// Screen 32: Use Guess Paper Actions
@Composable
fun GuessPaperActionsScreen(
    state: ExamReadyUiState,
    onBack: () -> Unit,
    onPractiseTimed: () -> Unit,
    onPractiseBySection: () -> Unit,
    onStudyTopicsFirst: () -> Unit,
    onToggleAutoUpdate: (Boolean) -> Unit
) {
    val context = LocalContext.current
    var autoRegenerate by remember { mutableStateOf(state.prefs.autoUpdateGuessPaper) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ExamReadyColors.Background)
    ) {
        ExamReadyTopBar(title = "${state.guessPaper.subjectName} Guess Paper 2027", onBack = onBack)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            listOf<Pair<String, () -> Unit>>(
                "Practise as a timed paper" to onPractiseTimed,
                "Practise by section" to onPractiseBySection,
                "Download as PDF to print" to {
                    val file = PdfExporter.exportGuessPaperPdf(context, state.guessPaper)
                    PdfExporter.sharePdfFile(context, file)
                    Unit
                },
                "Study the topics first" to onStudyTopicsFirst
            ).forEach { (label, action) ->
                ExamCard(onClick = action) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(label, style = MaterialTheme.typography.titleMedium)
                        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null)
                    }
                }
            }

            DisclaimerBanner(
                title = "Study all chapters",
                body = "Guess papers are high-yield practice sets, never guarantees."
            )

            ExamCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("New paper when more past papers are added", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    Switch(
                        checked = autoRegenerate,
                        onCheckedChange = {
                            autoRegenerate = it
                            onToggleAutoUpdate(it)
                        }
                    )
                }
            }
        }
    }
}
