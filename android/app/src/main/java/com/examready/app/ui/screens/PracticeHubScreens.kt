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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.examready.app.ui.components.DisclaimerBanner
import com.examready.app.ui.components.ExamCard
import com.examready.app.ui.components.ExamReadyTopBar
import com.examready.app.ui.components.ProvenanceTag
import com.examready.app.ui.components.SemanticTag
import com.examready.app.ui.theme.ExamReadyColors
import com.examready.app.ui.theme.ExamStrings
import com.examready.app.ui.viewmodel.ExamReadyUiState
import com.examready.app.util.PdfExporter

// Screen 20: Practice Hub
@Composable
fun PracticeHubScreen(
    state: ExamReadyUiState,
    onOpenPastPapers: () -> Unit,
    onOpenGuessPaper: () -> Unit,
    onOpenPredictedTopics: () -> Unit,
    onOpenBuildPaper: () -> Unit,
    onOpenChapterQuizzes: () -> Unit,
    onGenerateAiQuiz: () -> Unit,
    onOpenShortLongQuestions: () -> Unit,
    onOpenResumeScreen: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ExamReadyColors.Background)
    ) {
        ExamReadyTopBar(
            title = ExamStrings.practiceTitle(state.prefs.language),
            subtitle = "${state.profile.board} · ${state.profile.classLevel}"
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ExamCard(highlighted = true) {
                SemanticTag("Recommended", ExamReadyColors.Primary, ExamReadyColors.OnPrimary)
                Spacer(modifier = Modifier.height(8.dp))
                Text("Past papers (2019–2024)", style = MaterialTheme.typography.titleLarge)
                Spacer(modifier = Modifier.height(4.dp))
                Text("Practise real board papers timed or read with full marking schemes.", style = MaterialTheme.typography.bodySmall)
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = onOpenPastPapers,
                    colors = ButtonDefaults.buttonColors(containerColor = ExamReadyColors.Primary),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Open past papers")
                }
            }

            listOf(
                Triple("Guess paper 2027", "High-probability practice set", onOpenGuessPaper),
                Triple("Predicted topics", "Weightage & frequency forecast", onOpenPredictedTopics),
                Triple("Build my own paper", "Pick subject, chapters & timer", onOpenBuildPaper),
                Triple("Chapter quizzes", "Instant feedback + hints", onOpenChapterQuizzes),
                Triple("AI practice quiz generator", "Draft fresh MCQs on your top-priority topic", onGenerateAiQuiz),
                Triple("Short and long questions", "Self-mark against board rubrics", onOpenShortLongQuestions)
            ).forEach { (title, sub, action) ->
                ExamCard(onClick = action) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(title, style = MaterialTheme.typography.titleMedium)
                            Text(sub, style = MaterialTheme.typography.bodySmall)
                        }
                        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null)
                    }
                }
            }

            val draft = state.activeMockDraft
            ExamCard(highlighted = draft != null, onClick = onOpenResumeScreen) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            if (draft != null) "Continue · ${draft.configTitle}" else "Paused papers & recent attempts",
                            style = MaterialTheme.typography.titleSmall,
                            color = ExamReadyColors.Primary
                        )
                        Text(draft?.savedAgoLabel ?: "No paused paper saved right now", style = MaterialTheme.typography.bodySmall)
                    }
                    SemanticTag(if (draft != null) "Resume" else "Open", ExamReadyColors.Primary, ExamReadyColors.OnPrimary)
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}

// Screen 21: Past Papers Library (+ AI Paper Importer)
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PastPapersLibraryScreen(
    state: ExamReadyUiState,
    onBack: () -> Unit,
    onOpenPaperDetail: (String) -> Unit,
    onOpenTopicQuestions: () -> Unit,
    onAnalyzePaperText: (String, Int, String) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedSubject by remember { mutableStateOf("Physics") }
    var showImportSheet by remember { mutableStateOf(false) }

    val subjectNames = state.subjects.map { it.name }.ifEmpty { listOf("Physics", "Chemistry", "Mathematics") }
    val filtered = state.pastPapers.filter {
        (selectedSubject == "All" || it.subjectName == selectedSubject) &&
            (searchQuery.isBlank() || it.title.contains(searchQuery, ignoreCase = true) || it.year.toString().contains(searchQuery))
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ExamReadyColors.Background)
    ) {
        ExamReadyTopBar(
            title = "Past papers",
            subtitle = state.profile.board,
            onBack = onBack,
            trailingContent = {
                IconButton(onClick = { showImportSheet = true }) {
                    Icon(Icons.Outlined.UploadFile, contentDescription = "Analyse past paper")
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
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = { Text("Search papers by year or title") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                (listOf("All") + subjectNames).forEach { sub ->
                    FilterChip(selected = selectedSubject == sub, onClick = { selectedSubject = sub }, label = { Text(sub) })
                }
            }

            Text("${filtered.size} papers", style = MaterialTheme.typography.bodySmall)

            filtered.forEach { paper ->
                ExamCard(onClick = { onOpenPaperDetail(paper.id) }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(paper.title, style = MaterialTheme.typography.titleMedium)
                            Text("${paper.board} · ${paper.totalMarks} marks", style = MaterialTheme.typography.bodySmall)
                        }
                        val statusColor = when {
                            paper.status.startsWith("Attempted") -> ExamReadyColors.SuccessBg to ExamReadyColors.SuccessText
                            paper.status == "In progress" -> ExamReadyColors.WarningBg to ExamReadyColors.WarningText
                            else -> ExamReadyColors.SurfaceVariant to ExamReadyColors.OnSurfaceVariant
                        }
                        SemanticTag(paper.status, statusColor.first, statusColor.second)
                    }
                }
            }

            TextButton(onClick = onOpenTopicQuestions, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                Text("Browse topic-wise questions instead →")
            }
        }
    }

    if (showImportSheet) {
        var paperText by remember { mutableStateOf("") }
        var yearText by remember { mutableStateOf("2025") }
        ModalBottomSheet(onDismissRequest = { showImportSheet = false }, containerColor = ExamReadyColors.Surface) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("AI Past-Paper Extractor", style = MaterialTheme.typography.titleLarge)
                OutlinedTextField(value = yearText, onValueChange = { yearText = it }, label = { Text("Year") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = paperText, onValueChange = { paperText = it }, label = { Text("Paste past paper questions") }, minLines = 4, modifier = Modifier.fillMaxWidth())
                Button(
                    onClick = {
                        onAnalyzePaperText(if (selectedSubject == "All") "Physics" else selectedSubject, yearText.toIntOrNull() ?: 2025, paperText)
                        showImportSheet = false
                    },
                    enabled = paperText.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = ExamReadyColors.Primary),
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Extract & Classify Questions") }
            }
        }
    }
}

// Screen 22: Past Paper Detail
@Composable
fun PastPaperDetailScreen(
    state: ExamReadyUiState,
    paperId: String,
    onBack: () -> Unit,
    onReadPaper: (String) -> Unit,
    onAttemptTimed: (String) -> Unit,
    onViewMarkingScheme: (String) -> Unit
) {
    val context = LocalContext.current
    val paper = state.pastPapers.firstOrNull { it.id == paperId } ?: state.pastPapers.firstOrNull() ?: return

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ExamReadyColors.Background)
    ) {
        ExamReadyTopBar(title = paper.title, subtitle = "${paper.board} · Annual ${paper.year}", onBack = onBack)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ExamCard(highlighted = true) {
                Text("${paper.subjectName}, ${state.profile.classLevel}", style = MaterialTheme.typography.titleLarge)
                Spacer(modifier = Modifier.height(4.dp))
                Text("${paper.totalMarks} marks · 3 hours · 17 MCQs, 12 short (9), 5 long (3)", style = MaterialTheme.typography.bodySmall)
            }

            listOf(
                Triple("Read the paper", "Browse Section A, B, and C with inline answers") { onReadPaper(paper.id) },
                Triple("Attempt as a timed paper", "Full exam clock, question palette & auto-save") { onAttemptTimed(paper.id) },
                Triple("View answers and marking scheme", "Step-by-step board marking rubrics") { onViewMarkingScheme(paper.id) }
            ).forEach { (title, sub, action) ->
                ExamCard(onClick = action) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(title, style = MaterialTheme.typography.titleMedium)
                            Text(sub, style = MaterialTheme.typography.bodySmall)
                        }
                        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null)
                    }
                }
            }

            ExamCard(onClick = {
                val file = PdfExporter.exportPastPaperPdf(context, paper)
                PdfExporter.sharePdfFile(context, file)
            }) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Download PDF", style = MaterialTheme.typography.titleMedium)
                        Text("Export formatted paper to print or share", style = MaterialTheme.typography.bodySmall)
                    }
                    Icon(Icons.Outlined.Download, contentDescription = null, tint = ExamReadyColors.Primary)
                }
            }

            ExamCard {
                Text("Chapters in this paper", style = MaterialTheme.typography.titleSmall)
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    paper.topicCounts.forEach { (topic, marks) ->
                        SemanticTag("$topic · ${marks}m")
                    }
                }
            }

            DisclaimerBanner(
                title = "Sample Practice Dataset",
                body = "Questions reflect historical board exam styles and are not affiliated with BISE Lahore."
            )
        }
    }
}

// Screen 23: Past Paper Reader
@Composable
fun PastPaperReaderScreen(
    state: ExamReadyUiState,
    paperId: String,
    onBack: () -> Unit,
    onOpenQuestionDetail: (String) -> Unit
) {
    val paper = state.pastPapers.firstOrNull { it.id == paperId } ?: state.pastPapers.firstOrNull()
    var section by remember { mutableStateOf("A: MCQs") }
    var pageIndex by remember { mutableIntStateOf(0) }
    val expandedAnswers = remember { mutableStateOf(setOf<String>()) }

    val matchingQuestions = state.questionBank.filter {
        val typeMatch = when (section) {
            "A: MCQs" -> it.type == "MCQ"
            "B: Short" -> it.type == "Short"
            else -> it.type == "Long"
        }
        typeMatch && (paper == null || it.subjectName == paper.subjectName)
    }.ifEmpty { state.questionBank }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ExamReadyColors.Background)
    ) {
        ExamReadyTopBar(title = paper?.title ?: "Past paper reader", onBack = onBack)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("A: MCQs", "B: Short", "C: Long").forEach { sec ->
                    FilterChip(selected = section == sec, onClick = { section = sec; pageIndex = 0 }, label = { Text(sec) })
                }
            }

            val pageSize = 5
            val pages = matchingQuestions.chunked(pageSize)
            val totalPages = pages.size.coerceAtLeast(1)
            val safePage = pageIndex.coerceIn(0, totalPages - 1)
            val pageItems = pages.getOrElse(safePage) { emptyList() }

            Text(
                "Page ${safePage + 1} of $totalPages · ${matchingQuestions.size} questions",
                style = MaterialTheme.typography.bodySmall
            )

            pageItems.forEachIndexed { idx, q ->
                val isShown = q.id in expandedAnswers.value
                val qNum = safePage * pageSize + idx + 1
                ExamCard(onClick = { onOpenQuestionDetail(q.id) }) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        SemanticTag("Q$qNum")
                        SemanticTag(q.chapterName, ExamReadyColors.PrimaryContainer, ExamReadyColors.Primary)
                        ProvenanceTag(q.sourceType)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(q.questionText, style = MaterialTheme.typography.bodyMedium)
                    TextButton(onClick = {
                        expandedAnswers.value = if (isShown) expandedAnswers.value - q.id else expandedAnswers.value + q.id
                    }) {
                        Text(if (isShown) "Hide answer" else "Show answer")
                    }
                    if (isShown) {
                        Text("Answer: ${q.modelAnswer}", style = MaterialTheme.typography.bodySmall, color = ExamReadyColors.SuccessText)
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = { if (safePage > 0) pageIndex = safePage - 1 },
                    enabled = safePage > 0,
                    modifier = Modifier.weight(1f)
                ) { Text("Previous") }
                Button(
                    onClick = { if (safePage + 1 < totalPages) pageIndex = safePage + 1 },
                    enabled = safePage + 1 < totalPages,
                    colors = ButtonDefaults.buttonColors(containerColor = ExamReadyColors.Primary),
                    modifier = Modifier.weight(1f)
                ) { Text("Next page") }
            }
        }
    }
}

// Screen 24: Past Paper Question Detail + Marking Scheme
@Composable
fun PastPaperQuestionDetailScreen(
    state: ExamReadyUiState,
    questionId: String,
    onBack: () -> Unit,
    onPractiseQuestion: (String) -> Unit,
    onStudyChapter: (String) -> Unit
) {
    val q = state.questionBank.firstOrNull { it.id == questionId }
        ?: state.questionBank.firstOrNull { it.type == "Long" }
        ?: state.questionBank.first()

    val matchingTopicId = state.topics.firstOrNull { it.name.equals(q.chapterName, ignoreCase = true) }?.id
        ?: state.topics.firstOrNull()?.id.orEmpty()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ExamReadyColors.Background)
    ) {
        ExamReadyTopBar(title = "Question & marking scheme", onBack = onBack)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                SemanticTag(q.type, ExamReadyColors.PrimaryContainer, ExamReadyColors.Primary)
                q.boardYear?.let { SemanticTag(it) }
                SemanticTag("${q.marks} marks")
                SemanticTag(q.chapterName)
            }

            ExamCard {
                Text(q.questionText, style = MaterialTheme.typography.titleMedium)
            }

            ExamCard(highlighted = true) {
                Text("Model answer", style = MaterialTheme.typography.titleSmall, color = ExamReadyColors.Primary)
                Spacer(modifier = Modifier.height(6.dp))
                Text(q.modelAnswer, style = MaterialTheme.typography.bodyMedium)
            }

            if (q.markingScheme.isNotEmpty()) {
                ExamCard {
                    Text("Marking scheme breakdown (${q.marks} marks)", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(8.dp))
                    q.markingScheme.forEach { pt ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(pt.point, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                            SemanticTag("${pt.marks}m", ExamReadyColors.SuccessBg, ExamReadyColors.SuccessText)
                        }
                    }
                }
            }

            if (q.yearsAsked.isNotEmpty()) {
                ExamCard {
                    Text("Also asked in: ${q.yearsAsked.joinToString(", ")}", style = MaterialTheme.typography.bodySmall)
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = { onPractiseQuestion(q.type) },
                    colors = ButtonDefaults.buttonColors(containerColor = ExamReadyColors.Primary),
                    modifier = Modifier.weight(1f)
                ) { Text("Practise this question") }
                OutlinedButton(
                    onClick = { onStudyChapter(matchingTopicId) },
                    modifier = Modifier.weight(1f)
                ) { Text("Study chapter") }
            }
        }
    }
}
