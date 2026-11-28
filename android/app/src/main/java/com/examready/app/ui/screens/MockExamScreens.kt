package com.examready.app.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.examready.app.domain.model.MockExamConfig
import com.examready.app.ui.components.DisclaimerBanner
import com.examready.app.ui.components.ExamCard
import com.examready.app.ui.components.ExamReadyTopBar
import com.examready.app.ui.components.McqOptionCard
import com.examready.app.ui.components.QuestionPaletteStrip
import com.examready.app.ui.components.SemanticTag
import com.examready.app.ui.components.SubjectMasteryBar
import com.examready.app.ui.theme.ExamReadyColors
import com.examready.app.ui.viewmodel.ExamReadyUiState

// Screen 33 & 34: Build a Paper & Choose Chapters
@Composable
fun BuildPaperScreen(
    state: ExamReadyUiState,
    onBack: () -> Unit,
    onUsePastPaper: () -> Unit,
    onUseGuessPaper: () -> Unit,
    onOpenChooseChapters: (String) -> Unit,
    selectedCustomChapters: List<String>,
    onStartPaper: (MockExamConfig) -> Unit
) {
    val subjectNames = state.subjects.map { it.name }.ifEmpty { listOf("Physics", "Chemistry", "Mathematics") }
    var subject by remember { mutableStateOf(subjectNames.first()) }
    var coverage by remember { mutableStateOf(if (selectedCustomChapters.isNotEmpty()) "Chapters I choose" else "Whole syllabus") }
    var paperType by remember { mutableStateOf("Full paper") }
    var durationMins by remember { mutableIntStateOf(180) }

    val predictedChapterNames = state.predictedTopics
        .filter { it.topic.subjectName == subject }
        .map { it.topic.name }
        .toSet()

    val matchingQuestions = state.questionBank.filter { q ->
        q.subjectName == subject &&
            when (coverage) {
                "Chapters I choose" -> selectedCustomChapters.isEmpty() || q.chapterName in selectedCustomChapters
                "Predicted topics" -> predictedChapterNames.isEmpty() || q.chapterName in predictedChapterNames
                else -> true
            } &&
            when (paperType) {
                "MCQs" -> q.type == "MCQ"
                "Short" -> q.type == "Short"
                "Long" -> q.type == "Long"
                else -> true
            }
    }.ifEmpty { state.questionBank.filter { it.subjectName == subject }.ifEmpty { state.questionBank } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ExamReadyColors.Background)
    ) {
        ExamReadyTopBar(title = "Build a paper", onBack = onBack)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = onUsePastPaper, modifier = Modifier.weight(1f)) { Text("Use a past paper") }
                OutlinedButton(onClick = onUseGuessPaper, modifier = Modifier.weight(1f)) { Text("Use guess paper") }
            }

            ExamCard {
                Text("1. Subject", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    subjectNames.forEach { s ->
                        FilterChip(selected = subject == s, onClick = { subject = s }, label = { Text(s) })
                    }
                }
            }

            ExamCard {
                Text("2. Covers", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(6.dp))
                listOf("Whole syllabus", "Chapters I choose", "Predicted topics").forEach { opt ->
                    FilterChip(
                        selected = coverage == opt,
                        onClick = {
                            coverage = opt
                            if (opt == "Chapters I choose") onOpenChooseChapters(subject)
                        },
                        label = {
                            Text(if (opt == "Chapters I choose" && selectedCustomChapters.isNotEmpty()) "Chapters (${selectedCustomChapters.size})" else opt)
                        }
                    )
                }
            }

            ExamCard {
                Text("3. Type", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("Full paper", "MCQs", "Short", "Long").forEach { t ->
                        FilterChip(selected = paperType == t, onClick = { paperType = t }, label = { Text(t) })
                    }
                }
            }

            ExamCard {
                Text("4. Time limit", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(60 to "1h", 180 to "3h (real)", 0 to "No timer").forEach { (mins, label) ->
                        FilterChip(selected = durationMins == mins, onClick = { durationMins = mins }, label = { Text(label) })
                    }
                }
            }

            ExamCard(highlighted = true) {
                Text("Paper summary", style = MaterialTheme.typography.titleSmall, color = ExamReadyColors.Primary)
                Text(
                    "$subject · $paperType · ${matchingQuestions.size} questions · ${if (durationMins == 0) "Untimed" else "${durationMins}m"}",
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            Button(
                onClick = {
                    onStartPaper(
                        MockExamConfig(
                            title = "$subject $paperType",
                            subjectName = subject,
                            sourceMode = "custom_test",
                            chapterNames = selectedCustomChapters,
                            sectionType = paperType,
                            durationMinutes = durationMins,
                            questions = matchingQuestions
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = ExamReadyColors.Primary),
                modifier = Modifier.fillMaxWidth()
            ) { Text("Start paper") }
        }
    }
}

// Screen 34: Choose Chapters Picker
@Composable
fun ChooseChaptersScreen(
    state: ExamReadyUiState,
    subjectName: String,
    initialSelected: List<String>,
    onCancel: () -> Unit,
    onConfirm: (List<String>) -> Unit
) {
    val chapters = state.topics.filter { it.subjectName == subjectName }.ifEmpty { state.topics }
    var selected by remember {
        mutableStateOf(initialSelected.toSet().ifEmpty { chapters.take(3).map { it.name }.toSet() })
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ExamReadyColors.Background)
    ) {
        ExamReadyTopBar(
            title = "Choose chapters",
            subtitle = "$subjectName · ${selected.size} selected",
            onBack = onCancel
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { selected = chapters.map { it.name }.toSet() },
                    modifier = Modifier.weight(1f)
                ) { Text("Select all") }
                OutlinedButton(
                    onClick = { selected = chapters.filter { it.historicalMarks >= 10 }.map { it.name }.toSet() },
                    modifier = Modifier.weight(1f)
                ) { Text("High priority only") }
            }

            chapters.forEach { ch ->
                val isChecked = ch.name in selected
                ExamCard(onClick = {
                    selected = if (isChecked) selected - ch.name else selected + ch.name
                }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = isChecked, onCheckedChange = {
                            selected = if (isChecked) selected - ch.name else selected + ch.name
                        })
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Ch ${ch.chapterNumber}: ${ch.name}", style = MaterialTheme.typography.titleSmall)
                            Text("${ch.historicalMarks} marks · ${ch.frequencyCount} of ${ch.totalPapersAnalyzed} papers", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = onCancel, modifier = Modifier.weight(1f)) { Text("Cancel") }
                Button(
                    onClick = { onConfirm(selected.toList()) },
                    enabled = selected.isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(containerColor = ExamReadyColors.Primary),
                    modifier = Modifier.weight(1f)
                ) { Text("Use these ${selected.size} chapters") }
            }
        }
    }
}

// Screen 35: Ready to Start Mock Exam
@Composable
fun MockExamBriefingScreen(
    state: ExamReadyUiState,
    onBack: () -> Unit,
    onStartNow: () -> Unit
) {
    val config = state.activeMockConfig ?: return

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ExamReadyColors.Background)
    ) {
        ExamReadyTopBar(title = "Ready to start", subtitle = config.title, onBack = onBack)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ExamCard(highlighted = true) {
                Text(config.title, style = MaterialTheme.typography.titleLarge)
                Text("${config.questions.size} questions · ${if (config.durationMinutes == 0) "No timer" else "${config.durationMinutes} minutes"}", style = MaterialTheme.typography.bodyMedium)
            }

            ExamCard {
                Text("What to expect", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(6.dp))
                val mcqs = config.questions.count { it.type == "MCQ" }
                val shorts = config.questions.count { it.type == "Short" }
                val longs = config.questions.count { it.type == "Long" }
                Text("• Section A: $mcqs MCQs\n• Section B: $shorts Short questions\n• Section C: $longs Long questions", style = MaterialTheme.typography.bodyMedium)
            }

            ExamCard {
                Text("Good to know", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(6.dp))
                Text("• Answers save automatically to your device every few seconds.\n• You can flag questions to revisit before submitting.\n• Quick Recall popups are paused during timed papers.", style = MaterialTheme.typography.bodySmall)
            }

            DisclaimerBanner(
                title = "Find a quiet place",
                body = "Keep rough paper and a pen nearby for circuit diagrams and numericals."
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = onBack, modifier = Modifier.weight(1f)) { Text("Back") }
                Button(
                    onClick = onStartNow,
                    colors = ButtonDefaults.buttonColors(containerColor = ExamReadyColors.Primary),
                    modifier = Modifier.weight(1f)
                ) { Text("Start paper") }
            }
        }
    }
}

// Screens 36 & 37: Mock Exam Runner (Section A MCQ + Submit Modal Sheet + Section C Long Question)
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MockExamRunnerScreen(
    state: ExamReadyUiState,
    onStartTimer: () -> Unit,
    onSelectMcq: (String, Int) -> Unit,
    onUpdateText: (String, String) -> Unit,
    onToggleFlag: (String) -> Unit,
    onNavigateQuestion: (Int) -> Unit,
    onPauseAndExit: () -> Unit,
    onSubmitPaper: () -> Unit
) {
    LaunchedEffect(Unit) { onStartTimer() }

    val config = state.activeMockConfig ?: return
    val draft = state.activeMockDraft ?: return
    val currentQ = config.questions.getOrNull(draft.currentQuestionIndex) ?: return
    var showSubmitSheet by remember { mutableStateOf(false) }

    val hrs = draft.remainingSeconds / 3600
    val mins = (draft.remainingSeconds % 3600) / 60
    val secs = draft.remainingSeconds % 60
    val timerText = if (config.durationMinutes > 0) "%d:%02d:%02d left".format(hrs, mins, secs) else "Untimed"

    val answeredIndices = config.questions.mapIndexedNotNull { idx, q ->
        val hasMcq = draft.mcqAnswers.containsKey(q.id)
        val hasText = !draft.textAnswers[q.id].isNullOrBlank()
        if (hasMcq || hasText) idx else null
    }.toSet()
    val flaggedIndices = config.questions.mapIndexedNotNull { idx, q ->
        if (q.id in draft.flaggedIds) idx else null
    }.toSet()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ExamReadyColors.Background)
    ) {
        ExamReadyTopBar(
            title = "${if (currentQ.type == "Long") "Section C" else if (currentQ.type == "Short") "Section B" else "Section A"} · Q${draft.currentQuestionIndex + 1} of ${config.questions.size}",
            subtitle = "$timerText · ${draft.savedAgoLabel}",
            trailingContent = {
                TextButton(onClick = onPauseAndExit) { Text("Pause") }
                TextButton(onClick = { showSubmitSheet = true }) { Text("Submit") }
            }
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            QuestionPaletteStrip(
                totalCount = config.questions.size,
                currentIndex = draft.currentQuestionIndex,
                answeredIndices = answeredIndices,
                flaggedIndices = flaggedIndices,
                onSelect = onNavigateQuestion
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SemanticTag(currentQ.type, ExamReadyColors.PrimaryContainer, ExamReadyColors.Primary)
                SemanticTag("${currentQ.marks} marks")
                SemanticTag(draft.savedAgoLabel, ExamReadyColors.SuccessBg, ExamReadyColors.SuccessText)
            }

            ExamCard {
                Text(currentQ.questionText, style = MaterialTheme.typography.titleMedium)
            }

            if (currentQ.type == "MCQ") {
                currentQ.options.forEachIndexed { idx, opt ->
                    McqOptionCard(
                        letter = ('A' + idx).toString(),
                        text = opt,
                        selected = draft.mcqAnswers[currentQ.id] == idx,
                        isChecked = false,
                        isCorrectOption = false,
                        onClick = { onSelectMcq(currentQ.id, idx) }
                    )
                }
            } else {
                val txt = draft.textAnswers[currentQ.id].orEmpty()
                val wc = txt.trim().split(Regex("\\s+")).filter { it.isNotBlank() }.size
                ExamCard {
                    OutlinedTextField(
                        value = txt,
                        onValueChange = { onUpdateText(currentQ.id, it) },
                        label = { Text("Write your answer") },
                        minLines = 6,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("$wc words · Choose 3 of 5 long questions", style = MaterialTheme.typography.bodySmall)
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { onNavigateQuestion(draft.currentQuestionIndex - 1) },
                    enabled = draft.currentQuestionIndex > 0,
                    modifier = Modifier.weight(1f)
                ) { Text("Previous") }
                OutlinedButton(
                    onClick = { onToggleFlag(currentQ.id) },
                    border = BorderStroke(1.dp, if (currentQ.id in draft.flaggedIds) ExamReadyColors.WarningText else ExamReadyColors.OutlineVariant),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Outlined.Flag, contentDescription = null)
                    Text(if (currentQ.id in draft.flaggedIds) " Flagged" else " Flag")
                }
                Button(
                    onClick = {
                        if (draft.currentQuestionIndex + 1 < config.questions.size) {
                            onNavigateQuestion(draft.currentQuestionIndex + 1)
                        } else {
                            showSubmitSheet = true
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ExamReadyColors.Primary),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(if (draft.currentQuestionIndex + 1 < config.questions.size) "Next" else "Finish")
                }
            }
        }
    }

    // Screen 36 Submit Modal Sheet
    if (showSubmitSheet) {
        val total = config.questions.size
        val answered = answeredIndices.size
        val notAnswered = (total - answered).coerceAtLeast(0)
        ModalBottomSheet(onDismissRequest = { showSubmitSheet = false }, containerColor = ExamReadyColors.Surface) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Submit your paper?", style = MaterialTheme.typography.titleLarge)
                Text("Answered: $answered of $total\nNot answered: $notAnswered\nFlagged: ${draft.flaggedIds.size}\nTime: $timerText", style = MaterialTheme.typography.bodyMedium)
                Button(
                    onClick = {
                        showSubmitSheet = false
                        onSubmitPaper()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ExamReadyColors.Primary),
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Yes, submit paper") }
                OutlinedButton(onClick = { showSubmitSheet = false }, modifier = Modifier.fillMaxWidth()) {
                    Text("Go back")
                }
                Spacer(modifier = Modifier.height(10.dp))
            }
        }
    }
}

// Screen 38: Paused Paper / Resume
@Composable
fun PracticeResumeScreen(
    state: ExamReadyUiState,
    onBack: () -> Unit,
    onResumePaper: () -> Unit,
    onStartOver: () -> Unit,
    onBuildNewPaper: () -> Unit,
    onOpenPredicted: () -> Unit
) {
    val draft = state.activeMockDraft
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ExamReadyColors.Background)
    ) {
        ExamReadyTopBar(title = "Resume practice", onBack = onBack)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ExamCard(highlighted = draft != null) {
                Text(
                    if (draft != null) "Paused paper · Continue where you stopped?" else "No paused paper saved yet",
                    style = MaterialTheme.typography.titleMedium,
                    color = ExamReadyColors.Primary
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(draft?.configTitle ?: "Build a new paper below or open past papers", style = MaterialTheme.typography.titleLarge)
                Text(draft?.savedAgoLabel ?: "When you pause an exam, your draft appears here.", style = MaterialTheme.typography.bodySmall)
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = onResumePaper,
                    enabled = draft != null,
                    colors = ButtonDefaults.buttonColors(containerColor = ExamReadyColors.Primary),
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Resume paper") }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onStartOver,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (draft != null) "Restart from question 1" else "Configure a new paper")
                }
            }

            ExamCard {
                Text("Your recent papers", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(6.dp))
                state.quizAttempts.take(4).forEach { qa ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(qa.title, style = MaterialTheme.typography.bodyMedium)
                        SemanticTag("${qa.percentage}%")
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = onBuildNewPaper, modifier = Modifier.weight(1f)) { Text("Build a new paper") }
                OutlinedButton(onClick = onOpenPredicted, modifier = Modifier.weight(1f)) { Text("Predicted paper") }
            }
        }
    }
}

// Screen 39: Exam Results
@Composable
fun ExamResultsScreen(
    state: ExamReadyUiState,
    onBack: () -> Unit,
    onAddRevisionToPlan: (List<String>) -> Unit,
    onReviewMissed: () -> Unit,
    onOpenGuessPaper: () -> Unit
) {
    val result = state.latestExamResult ?: return
    val delta = result.percentage - result.previousPercentage

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ExamReadyColors.Background)
    ) {
        ExamReadyTopBar(title = "Exam results", subtitle = result.title, onBack = onBack)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ExamCard(highlighted = true) {
                Text("${result.score} / ${result.totalMarks}", style = MaterialTheme.typography.headlineMedium, color = ExamReadyColors.Primary)
                Text(
                    "${result.percentage}% · last paper ${result.previousPercentage}% (${if (delta >= 0) "up $delta%" else "down ${-delta}%"})",
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            ExamCard {
                Text("By section", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(8.dp))
                result.sectionBreakdown.forEach { (sec, pair) ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(sec, style = MaterialTheme.typography.bodyMedium)
                        Text("${pair.first} / ${pair.second}", style = MaterialTheme.typography.labelLarge, color = ExamReadyColors.Primary)
                    }
                }
            }

            ExamCard {
                Text("Score by chapter", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(8.dp))
                result.chapterBreakdown.forEach { (ch, pair) ->
                    val pct = if (pair.second > 0) (pair.first * 100) / pair.second else 0
                    SubjectMasteryBar(subjectName = ch, progressPct = pct)
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }

            if (result.weakChapters.isNotEmpty()) {
                ExamCard(highlighted = true) {
                    Text("Weak chapters", style = MaterialTheme.typography.titleMedium, color = ExamReadyColors.Primary)
                    Text(result.weakChapters.joinToString(", "), style = MaterialTheme.typography.bodyMedium)
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = { onAddRevisionToPlan(result.weakChapters) },
                        colors = ButtonDefaults.buttonColors(containerColor = ExamReadyColors.Primary),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Add 3-day revision to my plan") }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = onReviewMissed,
                    colors = ButtonDefaults.buttonColors(containerColor = ExamReadyColors.Primary),
                    modifier = Modifier.weight(1f)
                ) { Text("Review missed") }
                OutlinedButton(onClick = onOpenGuessPaper, modifier = Modifier.weight(1f)) {
                    Text("Guess paper")
                }
            }
        }
    }
}

// Screen 40: Review Answers
@Composable
fun ReviewAnswersScreen(
    state: ExamReadyUiState,
    onBack: () -> Unit
) {
    val result = state.latestExamResult ?: return
    var filter by remember { mutableStateOf("All") }
    val expandedModels = remember { mutableStateOf(setOf<String>()) }

    val missedCount = result.reviews.count { !it.isCorrect }
    val correctCount = result.reviews.count { it.isCorrect }
    val shown = result.reviews.filter {
        when (filter) {
            "Missed" -> !it.isCorrect
            "Correct" -> it.isCorrect
            else -> true
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ExamReadyColors.Background)
    ) {
        ExamReadyTopBar(title = "Review answers", subtitle = result.title, onBack = onBack)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = filter == "All", onClick = { filter = "All" }, label = { Text("All ${result.reviews.size}") })
                FilterChip(selected = filter == "Missed", onClick = { filter = "Missed" }, label = { Text("Missed $missedCount") })
                FilterChip(selected = filter == "Correct", onClick = { filter = "Correct" }, label = { Text("Correct $correctCount") })
            }

            shown.forEach { item ->
                val isModelOpen = item.question.id in expandedModels.value
                ExamCard {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        SemanticTag(
                            text = if (item.isCorrect) "Correct" else if (item.question.type != "MCQ") "${item.earnedMarks} of ${item.question.marks}" else "Not correct",
                            bg = if (item.isCorrect) ExamReadyColors.SuccessBg else ExamReadyColors.ErrorBg,
                            fg = if (item.isCorrect) ExamReadyColors.SuccessText else ExamReadyColors.ErrorText
                        )
                        SemanticTag(item.question.chapterName)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(item.question.questionText, style = MaterialTheme.typography.bodyMedium)
                    if (item.question.explanation.isNotBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("Why: ${item.question.explanation}", style = MaterialTheme.typography.bodySmall, color = ExamReadyColors.Primary)
                    }
                    TextButton(onClick = {
                        expandedModels.value = if (isModelOpen) expandedModels.value - item.question.id else expandedModels.value + item.question.id
                    }) {
                        Text(if (isModelOpen) "Hide model answer" else "Show model answer")
                    }
                    if (isModelOpen) {
                        Text(item.question.modelAnswer, style = MaterialTheme.typography.bodySmall, color = ExamReadyColors.SuccessText)
                    }
                }
            }
        }
    }
}
