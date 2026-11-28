package com.examready.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.examready.app.domain.model.TopicRecord
import com.examready.app.domain.model.TopicStatus
import com.examready.app.ui.components.BulkSyllabusImportSheet
import com.examready.app.ui.components.ExamCard
import com.examready.app.ui.components.ExamReadyTopBar
import com.examready.app.ui.components.PriorityTag
import com.examready.app.ui.components.ProvenanceTag
import com.examready.app.ui.components.SemanticTag
import com.examready.app.ui.theme.ExamReadyColors
import com.examready.app.ui.theme.ExamStrings
import com.examready.app.ui.viewmodel.ExamReadyUiState
import com.examready.app.ui.viewmodel.StudyFilterOption
import com.examready.app.ui.viewmodel.StudySortOption
import java.util.UUID

// Screens 9 & 10: Study Order & Sort/Filter Modal Sheet
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudyOrderScreen(
    state: ExamReadyUiState,
    onSelectSubject: (String) -> Unit,
    onUpdateSortFilter: (StudySortOption, StudyFilterOption) -> Unit,
    onOpenChapter: (String) -> Unit,
    onOpenTopicQuestions: (String) -> Unit,
    onAddTopic: (TopicRecord) -> Unit,
    onExtractBulkSyllabus: (String, String) -> Unit,
    onConfirmBulkSave: (String) -> Unit
) {
    var showFilterSheet by remember { mutableStateOf(false) }
    var showAddChapterSheet by remember { mutableStateOf(false) }
    var showBulkImportSheet by remember { mutableStateOf(false) }

    val subjectNames = state.subjects.map { it.name }.ifEmpty { listOf("Physics", "Chemistry", "Mathematics") }
    val activeSubject = if (state.selectedStudySubject in subjectNames) state.selectedStudySubject else subjectNames.first()

    val rankedForSubject = state.rankedTopics
        .filter { it.topic.subjectName == activeSubject }
        .filter {
            when (state.studyFilter) {
                StudyFilterOption.ALL -> true
                StudyFilterOption.NOT_STARTED -> it.topic.status == TopicStatus.NOT_STARTED.label
                StudyFilterOption.DONE -> it.topic.status == TopicStatus.STUDIED.label || it.topic.status == TopicStatus.MASTERED.label
            }
        }
        .let { list ->
            when (state.studySort) {
                StudySortOption.STUDY_ORDER -> list
                StudySortOption.MARKS -> list.sortedByDescending { it.topic.historicalMarks }
                StudySortOption.CHAPTER_NUMBER -> list.sortedBy { it.topic.chapterNumber }
            }
        }

    val doneCount = state.topics.count {
        it.subjectName == activeSubject &&
            (it.status == TopicStatus.STUDIED.label || it.status == TopicStatus.MASTERED.label)
    }
    val totalForSub = state.topics.count { it.subjectName == activeSubject }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ExamReadyColors.Background)
    ) {
        ExamReadyTopBar(
            title = ExamStrings.studyOrderTitle(state.prefs.language),
            subtitle = "Ranked by marks & frequency",
            trailingContent = {
                IconButton(onClick = { showBulkImportSheet = true }) {
                    Icon(Icons.Outlined.UploadFile, contentDescription = "Bulk import syllabus")
                }
                IconButton(onClick = { showAddChapterSheet = true }) {
                    Icon(Icons.Outlined.Add, contentDescription = "Add chapter")
                }
                IconButton(onClick = { showFilterSheet = true }) {
                    Icon(Icons.Outlined.FilterList, contentDescription = "Sort and filter")
                }
            }
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                subjectNames.forEach { sub ->
                    FilterChip(
                        selected = sub == activeSubject,
                        onClick = { onSelectSubject(sub) },
                        label = { Text(sub) }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Sort: ${state.studySort.label} · Show: ${state.studyFilter.label}",
                    style = MaterialTheme.typography.bodySmall
                )
                OutlinedButton(onClick = {
                    val firstId = rankedForSubject.firstOrNull()?.topic?.id ?: ""
                    onOpenTopicQuestions(firstId)
                }) {
                    Text("Topic questions")
                }
            }

            rankedForSubject.forEachIndexed { idx, p ->
                val isDone = p.topic.status == TopicStatus.STUDIED.label || p.topic.status == TopicStatus.MASTERED.label
                ExamCard(onClick = { onOpenChapter(p.topic.id) }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            SemanticTag("#${idx + 1}", ExamReadyColors.PrimaryContainer, ExamReadyColors.Primary)
                            Spacer(modifier = Modifier.padding(4.dp))
                            Text(
                                "Ch ${p.topic.chapterNumber}: ${p.topic.name}",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        PriorityTag(p.tier)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SemanticTag("${p.topic.historicalMarks} marks")
                        SemanticTag("${p.topic.frequencyCount} of ${p.topic.totalPapersAnalyzed} papers")
                        SemanticTag(
                            text = if (isDone) "Done" else p.topic.status,
                            bg = if (isDone) ExamReadyColors.SuccessBg else ExamReadyColors.SurfaceVariant,
                            fg = if (isDone) ExamReadyColors.SuccessText else ExamReadyColors.OnSurfaceVariant
                        )
                    }
                }
            }

            ExamCard(highlighted = true) {
                Text(
                    "$doneCount of $totalForSub $activeSubject chapters done",
                    style = MaterialTheme.typography.titleSmall,
                    color = ExamReadyColors.Primary
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
        }
    }

    // Screen 10: Study Order — Sort & Filter Modal Sheet
    if (showFilterSheet) {
        var tempSort by remember { mutableStateOf(state.studySort) }
        var tempFilter by remember { mutableStateOf(state.studyFilter) }
        ModalBottomSheet(onDismissRequest = { showFilterSheet = false }, containerColor = ExamReadyColors.Surface) {
            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)) {
                Text("Sort & filter chapters", style = MaterialTheme.typography.titleLarge)
                Spacer(modifier = Modifier.height(12.dp))
                Text("Sort by", style = MaterialTheme.typography.titleSmall)
                StudySortOption.entries.forEach { opt ->
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { tempSort = opt },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = tempSort == opt, onClick = { tempSort = opt })
                        Text(opt.label)
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text("Show", style = MaterialTheme.typography.titleSmall)
                StudyFilterOption.entries.forEach { opt ->
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { tempFilter = opt },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = tempFilter == opt, onClick = { tempFilter = opt })
                        Text(opt.label)
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = {
                        onUpdateSortFilter(tempSort, tempFilter)
                        showFilterSheet = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ExamReadyColors.Primary),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Apply")
                }
                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }

    if (showAddChapterSheet) {
        var chTitle by remember { mutableStateOf("") }
        var chNum by remember { mutableStateOf("16") }
        var estMins by remember { mutableStateOf("45") }
        var marks by remember { mutableStateOf("10") }
        ModalBottomSheet(onDismissRequest = { showAddChapterSheet = false }, containerColor = ExamReadyColors.Surface) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Add Chapter to $activeSubject", style = MaterialTheme.typography.titleLarge)
                OutlinedTextField(value = chTitle, onValueChange = { chTitle = it }, label = { Text("Chapter name") }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = chNum, onValueChange = { chNum = it }, label = { Text("Chapter #") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = marks, onValueChange = { marks = it }, label = { Text("Marks") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = estMins, onValueChange = { estMins = it }, label = { Text("Minutes") }, modifier = Modifier.weight(1f))
                }
                Button(
                    onClick = {
                        val subId = state.subjects.firstOrNull { it.name == activeSubject }?.id ?: "sub_custom"
                        onAddTopic(
                            TopicRecord(
                                id = "top_${UUID.randomUUID().toString().take(8)}",
                                ownerId = state.profile.uid,
                                subjectId = subId,
                                subjectName = activeSubject,
                                chapterNumber = chNum.toIntOrNull() ?: 1,
                                name = chTitle.trim(),
                                estimatedMinutes = estMins.toIntOrNull() ?: 45,
                                historicalMarks = marks.toIntOrNull() ?: 8
                            )
                        )
                        showAddChapterSheet = false
                    },
                    enabled = chTitle.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = ExamReadyColors.Primary),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Save Chapter")
                }
            }
        }
    }

    if (showBulkImportSheet) {
        BulkSyllabusImportSheet(
            subjectName = activeSubject,
            previewCount = state.extractedSyllabusPreview.size,
            onExtractText = { text -> onExtractBulkSyllabus(text, activeSubject) },
            onConfirmSave = { onConfirmBulkSave(activeSubject) },
            onDismiss = { showBulkImportSheet = false }
        )
    }
}

// Screen 11: Topic-Wise Questions
@Composable
fun TopicQuestionsScreen(
    state: ExamReadyUiState,
    initialTopicId: String?,
    onBack: () -> Unit,
    onPracticeQuestionSet: (String, List<com.examready.app.domain.model.QuestionBankItem>) -> Unit,
    onOpenQuestionDetail: (String) -> Unit
) {
    val subjectNames = state.subjects.map { it.name }.ifEmpty { listOf("Physics", "Chemistry", "Mathematics") }
    val initialTopic = state.topics.firstOrNull { it.id == initialTopicId }
    var selectedSubject by remember { mutableStateOf(initialTopic?.subjectName ?: "All") }
    val availableTopics = state.topics.filter { selectedSubject == "All" || it.subjectName == selectedSubject }
    val chapterOptions = availableTopics.ifEmpty { state.topics }
    var selectedChapter by remember {
        mutableStateOf(
            initialTopic?.name
                ?: chapterOptions.firstOrNull()?.name
                ?: "Current Electricity"
        )
    }
    var chapterDropdown by remember { mutableStateOf(false) }
    var selectedType by remember { mutableStateOf("All") }
    var sortNewestFirst by remember { mutableStateOf(true) }

    val matching = state.questionBank.filter {
        (selectedSubject == "All" || it.subjectName == selectedSubject) &&
            it.chapterName.equals(selectedChapter, ignoreCase = true)
    }.filter { selectedType == "All" || it.type == selectedType }
        .let { list ->
            if (sortNewestFirst) {
                list.sortedByDescending { it.boardYear?.take(4)?.toIntOrNull() ?: it.yearsAsked.maxOrNull() ?: 0 }
            } else {
                list.sortedByDescending { it.marks }
            }
        }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ExamReadyColors.Background)
    ) {
        ExamReadyTopBar(title = "Topic-wise questions", onBack = onBack)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                (listOf("All") + subjectNames).forEach { sub ->
                    FilterChip(
                        selected = selectedSubject == sub,
                        onClick = {
                            selectedSubject = sub
                            val firstInSub = state.topics.firstOrNull { sub == "All" || it.subjectName == sub }?.name
                            if (firstInSub != null) selectedChapter = firstInSub
                        },
                        label = { Text(sub) }
                    )
                }
            }

            Box {
                OutlinedButton(onClick = { chapterDropdown = true }, modifier = Modifier.fillMaxWidth()) {
                    Text("Chapter: $selectedChapter")
                }
                DropdownMenu(expanded = chapterDropdown, onDismissRequest = { chapterDropdown = false }) {
                    chapterOptions.forEach { top ->
                        DropdownMenuItem(
                            text = { Text("Ch ${top.chapterNumber}: ${top.name} (${top.subjectName})") },
                            onClick = {
                                selectedChapter = top.name
                                chapterDropdown = false
                            }
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("${matching.size} questions across 6 years", style = MaterialTheme.typography.bodySmall)
                Text(
                    text = if (sortNewestFirst) "Sort: Newest first" else "Sort: Highest marks",
                    style = MaterialTheme.typography.bodySmall,
                    color = ExamReadyColors.Primary,
                    modifier = Modifier.clickable { sortNewestFirst = !sortNewestFirst }
                )
            }

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("All", "MCQ", "Short", "Long").forEach { t ->
                    FilterChip(selected = selectedType == t, onClick = { selectedType = t }, label = { Text(t) })
                }
            }

            matching.forEach { q ->
                ExamCard(onClick = { onOpenQuestionDetail(q.id) }) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        SemanticTag(q.type, ExamReadyColors.PrimaryContainer, ExamReadyColors.Primary)
                        SemanticTag("${q.marks} marks")
                        q.boardYear?.let { SemanticTag(it) }
                        ProvenanceTag(q.sourceType)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(q.questionText, style = MaterialTheme.typography.bodyMedium)
                }
            }

            Button(
                onClick = { onPracticeQuestionSet(selectedChapter, matching) },
                enabled = matching.isNotEmpty(),
                colors = ButtonDefaults.buttonColors(containerColor = ExamReadyColors.Primary),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Practise all ${matching.size} as a set")
            }
        }
    }
}
