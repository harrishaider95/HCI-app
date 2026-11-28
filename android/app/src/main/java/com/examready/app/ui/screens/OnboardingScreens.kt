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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.examready.app.data.remote.ExamTemplates
import com.examready.app.domain.engine.PriorityEngine
import com.examready.app.domain.model.PreparationLevel
import com.examready.app.domain.model.SubjectRecord
import com.examready.app.domain.model.UserProfile
import com.examready.app.ui.components.ExamCard
import com.examready.app.ui.components.ExamReadyTopBar
import com.examready.app.ui.components.SemanticTag
import com.examready.app.ui.theme.ExamReadyColors

// Screen 4: Onboarding Step 1/3 — Your exam
@Composable
fun OnboardingExamStep(
    profile: UserProfile,
    subjects: List<SubjectRecord>,
    onUpdateExam: (String, String, String, String, List<String>) -> Unit,
    onBack: () -> Unit,
    onContinue: () -> Unit
) {
    var selectedCategory by remember { mutableStateOf(profile.examCategory) }
    val template = ExamTemplates.CATEGORIES.firstOrNull { it.category == selectedCategory } ?: ExamTemplates.CATEGORIES.first()
    var selectedBoard by remember { mutableStateOf(profile.board) }
    var selectedClass by remember { mutableStateOf(profile.classLevel) }
    var selectedGroup by remember { mutableStateOf(profile.group) }
    var boardExpanded by remember { mutableStateOf(false) }
    var selectedSubjectNames by remember {
        mutableStateOf(
            subjects.map { it.name }.ifEmpty {
                ExamTemplates.seedSubjects("preview", profile.group).map { it.name }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ExamReadyColors.Background)
    ) {
        ExamReadyTopBar(title = "Your exam", subtitle = "Step 1 of 3", onBack = onBack)
        LinearProgressIndicator(progress = { 0.33f }, modifier = Modifier.fillMaxWidth(), color = ExamReadyColors.Primary)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            ExamCard {
                Text("Exam category", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(8.dp))
                ExamTemplates.CATEGORIES.forEach { cat ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                selectedCategory = cat.category
                                selectedBoard = cat.boards.first()
                                selectedClass = cat.classes.last()
                                selectedGroup = cat.groups.first()
                                selectedSubjectNames = ExamTemplates.seedSubjects("preview", selectedGroup).map { it.name }
                                onUpdateExam(selectedCategory, selectedBoard, selectedClass, selectedGroup, selectedSubjectNames)
                            }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = selectedCategory == cat.category, onClick = null)
                        Text(cat.name, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            ExamCard {
                Text("Board / Test Authority", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(8.dp))
                Box {
                    OutlinedButton(onClick = { boardExpanded = true }, modifier = Modifier.fillMaxWidth()) {
                        Text(selectedBoard)
                    }
                    DropdownMenu(expanded = boardExpanded, onDismissRequest = { boardExpanded = false }) {
                        template.boards.forEach { b ->
                            DropdownMenuItem(
                                text = { Text(b) },
                                onClick = {
                                    selectedBoard = b
                                    boardExpanded = false
                                    onUpdateExam(selectedCategory, selectedBoard, selectedClass, selectedGroup, selectedSubjectNames)
                                }
                            )
                        }
                    }
                }
            }

            ExamCard {
                Text("Class & Group", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(8.dp))
                template.classes.forEach { cls ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                selectedClass = cls
                                onUpdateExam(selectedCategory, selectedBoard, selectedClass, selectedGroup, selectedSubjectNames)
                            }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = selectedClass == cls, onClick = null)
                        Text(cls, style = MaterialTheme.typography.bodyMedium)
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text("Academic Group", style = MaterialTheme.typography.titleSmall)
                template.groups.forEach { grp ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                selectedGroup = grp
                                selectedSubjectNames = ExamTemplates.seedSubjects("preview", grp).map { it.name }
                                onUpdateExam(selectedCategory, selectedBoard, selectedClass, selectedGroup, selectedSubjectNames)
                            }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = selectedGroup == grp, onClick = null)
                        Text(grp, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            ExamCard {
                Text("Included Subjects", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(8.dp))
                val previewSubjects = ExamTemplates.seedSubjects("preview", selectedGroup)
                previewSubjects.forEach { sub ->
                    val isChecked = sub.name in selectedSubjectNames
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                val next = if (isChecked && selectedSubjectNames.size > 1) {
                                    selectedSubjectNames - sub.name
                                } else if (!isChecked) {
                                    selectedSubjectNames + sub.name
                                } else {
                                    selectedSubjectNames
                                }
                                selectedSubjectNames = next
                                onUpdateExam(selectedCategory, selectedBoard, selectedClass, selectedGroup, next)
                            },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = isChecked,
                            onCheckedChange = { checked ->
                                val next = if (!checked && selectedSubjectNames.size > 1) {
                                    selectedSubjectNames - sub.name
                                } else if (checked && sub.name !in selectedSubjectNames) {
                                    selectedSubjectNames + sub.name
                                } else {
                                    selectedSubjectNames
                                }
                                selectedSubjectNames = next
                                onUpdateExam(selectedCategory, selectedBoard, selectedClass, selectedGroup, next)
                            }
                        )
                        Text("${sub.name} (${sub.targetMarks} marks)", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = onBack, modifier = Modifier.weight(1f)) { Text("Back") }
                Button(
                    onClick = {
                        onUpdateExam(selectedCategory, selectedBoard, selectedClass, selectedGroup, selectedSubjectNames)
                        onContinue()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ExamReadyColors.Primary),
                    modifier = Modifier.weight(1f)
                ) { Text("Continue") }
            }
        }
    }
}

// Screen 5: Onboarding Step 2/3 — Your preparation
@Composable
fun OnboardingPrepStep(
    profile: UserProfile,
    subjects: List<SubjectRecord>,
    onUpdateSubjectPrep: (String, String) -> Unit,
    onBack: () -> Unit,
    onContinue: (String, Double, Boolean) -> Unit
) {
    var examDate by remember { mutableStateOf(profile.examDate) }
    var dailyHours by remember { mutableDoubleStateOf(profile.dailyHours) }
    var reminderOn by remember { mutableStateOf(true) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ExamReadyColors.Background)
    ) {
        ExamReadyTopBar(title = "Your preparation", subtitle = "Step 2 of 3", onBack = onBack)
        LinearProgressIndicator(progress = { 0.66f }, modifier = Modifier.fillMaxWidth(), color = ExamReadyColors.Primary)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            ExamCard {
                Text("How prepared are you per subject?", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(10.dp))
                subjects.forEach { sub ->
                    Text(sub.name, style = MaterialTheme.typography.titleSmall)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        PreparationLevel.entries.forEach { lvl ->
                            val selected = sub.preparationLevel == lvl.label
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (selected) ExamReadyColors.PrimaryContainer else ExamReadyColors.SurfaceVariant,
                                border = BorderStroke(1.dp, if (selected) ExamReadyColors.Primary else ExamReadyColors.OutlineVariant),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { onUpdateSubjectPrep(sub.id, lvl.label) }
                            ) {
                                Text(
                                    lvl.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) ExamReadyColors.Primary else ExamReadyColors.OnSurface,
                                    modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }
            }

            ExamCard {
                Text("First exam date", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(
                    value = examDate,
                    onValueChange = { examDate = it },
                    label = { Text("YYYY-MM-DD") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(6.dp))
                SemanticTag("${PriorityEngine.daysUntil(examDate)} days remaining", ExamReadyColors.PrimaryContainer, ExamReadyColors.Primary)
            }

            ExamCard {
                Text("Study hours per day", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(1.0 to "1h", 2.0 to "2h", 3.0 to "3h", 4.0 to "4h+").forEach { (hrs, label) ->
                        val selected = dailyHours == hrs
                        OutlinedButton(
                            onClick = { dailyHours = hrs },
                            border = BorderStroke(1.5.dp, if (selected) ExamReadyColors.Primary else ExamReadyColors.OutlineVariant),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(label, color = if (selected) ExamReadyColors.Primary else ExamReadyColors.OnSurface)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Daily reminder", style = MaterialTheme.typography.titleSmall)
                        Text("6:00 PM every day", style = MaterialTheme.typography.bodySmall)
                    }
                    Switch(checked = reminderOn, onCheckedChange = { reminderOn = it })
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = onBack, modifier = Modifier.weight(1f)) { Text("Back") }
                Button(
                    onClick = { onContinue(examDate, dailyHours, reminderOn) },
                    colors = ButtonDefaults.buttonColors(containerColor = ExamReadyColors.Primary),
                    modifier = Modifier.weight(1f)
                ) { Text("Continue") }
            }
        }
    }
}

// Screen 6: Onboarding Step 3/3 — Goals and reminders
@Composable
fun OnboardingGoalsStep(
    examDate: String,
    dailyHours: Double,
    reminderOn: Boolean,
    onBack: () -> Unit,
    onFinish: (String, Double, Boolean, String, Boolean, Boolean) -> Unit
) {
    var selectedHours by remember { mutableDoubleStateOf(dailyHours) }
    var dailyStudyReminder by remember { mutableStateOf(reminderOn) }
    var upcomingTestReminder by remember { mutableStateOf(true) }
    var weeklyEmail by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ExamReadyColors.Background)
    ) {
        ExamReadyTopBar(title = "Goals and reminders", subtitle = "Step 3 of 3", onBack = onBack)
        LinearProgressIndicator(progress = { 1.0f }, modifier = Modifier.fillMaxWidth(), color = ExamReadyColors.Primary)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            ExamCard {
                Text("Exam countdown", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "First exam: $examDate · ${PriorityEngine.daysUntil(examDate)} days away",
                    style = MaterialTheme.typography.bodyMedium,
                    color = ExamReadyColors.Primary
                )
            }

            ExamCard {
                Text("Daily study target", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(1.0, 2.0, 3.0, 4.0, 5.0).forEach { hrs ->
                        val selected = selectedHours == hrs
                        OutlinedButton(
                            onClick = { selectedHours = hrs },
                            border = BorderStroke(1.5.dp, if (selected) ExamReadyColors.Primary else ExamReadyColors.OutlineVariant),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("${hrs.toInt()}${if (hrs >= 5) "+" else ""}")
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    "Recommended: ${(selectedHours * 60 / 45).toInt()} focused 45-minute sessions per day with short breaks.",
                    style = MaterialTheme.typography.bodySmall
                )
            }

            ExamCard {
                Text("Reminders", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Daily study reminder (6:00 PM)", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = dailyStudyReminder, onCheckedChange = { dailyStudyReminder = it })
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Upcoming test reminders", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = upcomingTestReminder, onCheckedChange = { upcomingTestReminder = it })
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Weekly progress summary email", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = weeklyEmail, onCheckedChange = { weeklyEmail = it })
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text("Quiet hours active automatically: 10 PM – 7 AM", style = MaterialTheme.typography.bodySmall)
            }

            Button(
                onClick = {
                    onFinish(
                        examDate,
                        selectedHours,
                        dailyStudyReminder,
                        "18:00",
                        upcomingTestReminder,
                        weeklyEmail
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = ExamReadyColors.Primary),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Finish and see my plan")
            }
        }
    }
}
