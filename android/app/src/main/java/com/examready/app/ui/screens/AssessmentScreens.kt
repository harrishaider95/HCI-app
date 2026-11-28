package com.examready.app.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.examready.app.ui.components.ExamCard
import com.examready.app.ui.components.ExamReadyTopBar
import com.examready.app.ui.components.McqOptionCard
import com.examready.app.ui.components.ProvenanceTag
import com.examready.app.ui.components.SelfMarkRubricChecklist
import com.examready.app.ui.components.SemanticTag
import com.examready.app.ui.components.SuccessBanner
import com.examready.app.ui.theme.ExamReadyColors
import com.examready.app.ui.viewmodel.ExamReadyUiState

// Screens 14, 15, 16: Chapter Quiz (Question State, Feedback State & Results)
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChapterQuizScreen(
    state: ExamReadyUiState,
    onSelectOption: (Int) -> Unit,
    onToggleHint: () -> Unit,
    onCheckAnswer: () -> Unit,
    onNextQuestion: (Boolean) -> Unit,
    onSaveAndExit: () -> Unit,
    onRetakeQuiz: () -> Unit,
    onMarkChapterDone: (String) -> Unit
) {
    val quiz = state.activeChapterQuiz ?: return
    var showWrongReviewSheet by remember(quiz.topicId, quiz.completed) { mutableStateOf(false) }

    if (quiz.completed) {
        // Screen 16: Chapter Quiz Results
        val total = quiz.questions.size.coerceAtLeast(1)
        val pct = (quiz.correctCount * 100) / total
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(ExamReadyColors.Background)
        ) {
            ExamReadyTopBar(title = "Quiz results", onBack = onSaveAndExit)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ExamCard(highlighted = true) {
                    Text("${quiz.correctCount} / $total", style = MaterialTheme.typography.headlineMedium, color = ExamReadyColors.Primary)
                    Text("$pct% · ${if (pct >= quiz.previousBestPct) "your best so far" else "previous best ${quiz.previousBestPct}%"}", style = MaterialTheme.typography.bodyMedium)
                }

                ExamCard {
                    Text("By topic", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(8.dp))
                    val grouped = quiz.questions.groupBy { it.subtopic.ifBlank { quiz.topicName } }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        grouped.forEach { (sub, list) ->
                            val correctInSub = list.count { q -> quiz.answers[q.id] == q.correctIndex }
                            val bg = when {
                                correctInSub == list.size -> ExamReadyColors.SuccessBg
                                correctInSub > 0 -> ExamReadyColors.WarningBg
                                else -> ExamReadyColors.ErrorBg
                            }
                            val fg = when {
                                correctInSub == list.size -> ExamReadyColors.SuccessText
                                correctInSub > 0 -> ExamReadyColors.WarningText
                                else -> ExamReadyColors.ErrorText
                            }
                            SemanticTag("$sub: $correctInSub/${list.size}", bg, fg)
                        }
                    }
                }

                if (quiz.wrongItems.isNotEmpty()) {
                    ExamCard(highlighted = true) {
                        Text("Revise next", style = MaterialTheme.typography.titleMedium, color = ExamReadyColors.Primary)
                        Spacer(modifier = Modifier.height(4.dp))
                        quiz.wrongItems.forEach { w ->
                            Text("• ${w.subtopic.ifBlank { w.chapterName }}: ${w.explanation}", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }

                if (quiz.wrongItems.isNotEmpty()) {
                    OutlinedButton(onClick = { showWrongReviewSheet = true }, modifier = Modifier.fillMaxWidth()) {
                        Text("Review my ${quiz.wrongItems.size} wrong answers")
                    }
                }
                Button(
                    onClick = onRetakeQuiz,
                    colors = ButtonDefaults.buttonColors(containerColor = ExamReadyColors.Primary),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Retake quiz")
                }
                OutlinedButton(
                    onClick = {
                        onMarkChapterDone(quiz.topicId)
                        onSaveAndExit()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Mark chapter as done")
                }
            }
        }

        if (showWrongReviewSheet) {
            ModalBottomSheet(onDismissRequest = { showWrongReviewSheet = false }, containerColor = ExamReadyColors.Surface) {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Review ${quiz.wrongItems.size} wrong answers", style = MaterialTheme.typography.titleLarge)
                    quiz.wrongItems.forEach { w ->
                        val pickedIdx = quiz.answers[w.id]
                        val pickedText = pickedIdx?.let { idx -> w.options.getOrNull(idx) } ?: "Skipped"
                        val correctText = w.options.getOrNull(w.correctIndex) ?: w.modelAnswer
                        ExamCard {
                            Text(w.questionText, style = MaterialTheme.typography.titleSmall)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text("Your answer: $pickedText", style = MaterialTheme.typography.bodySmall, color = ExamReadyColors.ErrorText)
                            Text("Correct answer: $correctText", style = MaterialTheme.typography.bodySmall, color = ExamReadyColors.SuccessText)
                            if (w.explanation.isNotBlank()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(w.explanation, style = MaterialTheme.typography.bodySmall)
                            }
                            if (w.commonMistake.isNotBlank()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text("Common mistake: ${w.commonMistake}", style = MaterialTheme.typography.bodySmall, color = ExamReadyColors.WarningText)
                            }
                        }
                    }
                    Button(
                        onClick = { showWrongReviewSheet = false },
                        colors = ButtonDefaults.buttonColors(containerColor = ExamReadyColors.Primary),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Close review") }
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }
        return
    }

    val currentQ = quiz.questions.getOrNull(quiz.currentIndex) ?: return
    val progress = (quiz.currentIndex + 1).toFloat() / quiz.questions.size.coerceAtLeast(1)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ExamReadyColors.Background)
    ) {
        ExamReadyTopBar(
            title = "Question ${quiz.currentIndex + 1} of ${quiz.questions.size}",
            subtitle = quiz.topicName,
            trailingContent = {
                TextButton(onClick = onSaveAndExit) { Text("Save and exit") }
            }
        )
        LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth(), color = ExamReadyColors.Primary)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SemanticTag("MCQ")
                currentQ.boardYear?.let { SemanticTag(it) }
                ProvenanceTag(currentQ.sourceType)
            }

            ExamCard {
                Text(currentQ.questionText, style = MaterialTheme.typography.titleMedium)
            }

            currentQ.options.forEachIndexed { idx, opt ->
                McqOptionCard(
                    letter = ('A' + idx).toString(),
                    text = opt,
                    selected = quiz.selectedOptionIndex == idx,
                    isChecked = quiz.checked,
                    isCorrectOption = idx == currentQ.correctIndex,
                    onClick = { onSelectOption(idx) }
                )
            }

            if (!quiz.checked) {
                // Screen 15: Question state with Hint & Skip / Check answer
                if (currentQ.hint.isNotBlank()) {
                    ExamCard(onClick = onToggleHint) {
                        Text(
                            if (quiz.showHint) "Hint: ${currentQ.hint}" else "Need a hint? Show hint",
                            style = MaterialTheme.typography.bodySmall,
                            color = ExamReadyColors.Primary
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(onClick = { onNextQuestion(true) }, modifier = Modifier.weight(1f)) {
                        Text("Skip")
                    }
                    Button(
                        onClick = onCheckAnswer,
                        enabled = quiz.selectedOptionIndex != null,
                        colors = ButtonDefaults.buttonColors(containerColor = ExamReadyColors.Primary),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Check answer")
                    }
                }
            } else {
                // Screen 14: Feedback state with explanation & common mistake
                ExamCard(highlighted = true) {
                    Text("Why ${currentQ.modelAnswer}", style = MaterialTheme.typography.titleSmall, color = ExamReadyColors.Primary)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(currentQ.explanation, style = MaterialTheme.typography.bodyMedium)
                    if (currentQ.commonMistake.isNotBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Common mistake: ${currentQ.commonMistake}", style = MaterialTheme.typography.bodySmall, color = ExamReadyColors.WarningText)
                    }
                }
                SuccessBanner("${quiz.correctCount} correct so far · Progress saved")
                Button(
                    onClick = { onNextQuestion(false) },
                    colors = ButtonDefaults.buttonColors(containerColor = ExamReadyColors.Primary),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (quiz.currentIndex + 1 >= quiz.questions.size) "See results" else "Next question")
                }
            }
        }
    }
}

// Screens 17 & 18: Long & Short Question Self-Marking
@Composable
fun SelfMarkQuestionScreen(
    state: ExamReadyUiState,
    isLongMode: Boolean,
    onBack: () -> Unit,
    onSaveScore: (String, Int, Int) -> Unit
) {
    val questions = state.questionBank.filter {
        if (isLongMode) it.type == "Long" else it.type == "Short"
    }.ifEmpty { state.questionBank }

    var qIdx by remember { mutableIntStateOf(0) }
    val q = questions[qIdx % questions.size]
    var answerText by remember(q.id) { mutableStateOf("") }
    var showModel by remember(q.id) { mutableStateOf(isLongMode) }
    var checkedRubric by remember(q.id) { mutableStateOf(setOf<Int>()) }

    val wordCount = answerText.trim().split(Regex("\\s+")).filter { it.isNotBlank() }.size
    val points = q.markingScheme.ifEmpty {
        listOf(
            com.examready.app.domain.model.MarkingPoint("Core definition & formula", 1),
            com.examready.app.domain.model.MarkingPoint("Accuracy & units", q.marks - 1)
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ExamReadyColors.Background)
    ) {
        ExamReadyTopBar(
            title = if (isLongMode) "Long question ${qIdx + 1} of ${questions.size}" else "Short question ${qIdx + 1} of ${questions.size}",
            subtitle = q.chapterName,
            onBack = onBack
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SemanticTag(q.type, ExamReadyColors.PrimaryContainer, ExamReadyColors.Primary)
                q.boardYear?.let { SemanticTag(it) }
                SemanticTag("${q.marks} marks")
                if (isLongMode) SemanticTag("8 min")
            }

            ExamCard {
                Text(q.questionText, style = MaterialTheme.typography.titleMedium)
            }

            ExamCard {
                OutlinedTextField(
                    value = answerText,
                    onValueChange = { answerText = it },
                    label = { Text("Write your practice answer") },
                    minLines = if (isLongMode) 5 else 3,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Draft saved · $wordCount words", style = MaterialTheme.typography.bodySmall, color = ExamReadyColors.SuccessText)
                    TextButton(onClick = { showModel = !showModel }) {
                        Text(if (showModel) "Hide model answer" else "Show model answer")
                    }
                }
            }

            if (showModel) {
                ExamCard(highlighted = true) {
                    Text("Model answer", style = MaterialTheme.typography.titleSmall, color = ExamReadyColors.Primary)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(q.modelAnswer, style = MaterialTheme.typography.bodyMedium)
                }

                ExamCard {
                    Text("Mark your own answer (${q.marks} marks)", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(8.dp))
                    SelfMarkRubricChecklist(
                        points = points,
                        checkedIndices = checkedRubric,
                        onToggle = { idx ->
                            checkedRubric = if (idx in checkedRubric) checkedRubric - idx else checkedRubric + idx
                        }
                    )
                }
            }

            Button(
                onClick = {
                    val earned = points.mapIndexedNotNull { i, p -> if (i in checkedRubric) p.marks else null }.sum()
                    onSaveScore(q.chapterName, earned, points.sumOf { it.marks })
                    if (qIdx + 1 < questions.size) qIdx += 1 else onBack()
                },
                colors = ButtonDefaults.buttonColors(containerColor = ExamReadyColors.Primary),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (qIdx + 1 < questions.size) "Next question" else "Save & finish")
            }
        }
    }
}
