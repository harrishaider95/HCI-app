package com.examready.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.examready.app.domain.model.MarkingPoint
import com.examready.app.domain.model.PriorityTier
import com.examready.app.domain.model.QuestionBankItem
import com.examready.app.ui.theme.ExamReadyColors
import com.examready.app.ui.theme.ExamStrings

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExamReadyTopBar(
    title: String,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    unreadNotifications: Int = 0,
    onNotificationsClick: (() -> Unit)? = null,
    trailingContent: (@Composable () -> Unit)? = null
) {
    TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = ExamReadyColors.Background,
            titleContentColor = ExamReadyColors.OnSurface
        ),
        navigationIcon = {
            if (onBack != null) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                }
            }
        },
        title = {
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        },
        actions = {
            if (trailingContent != null) {
                trailingContent()
            }
            if (onNotificationsClick != null) {
                IconButton(onClick = onNotificationsClick) {
                    BadgedBox(
                        badge = {
                            if (unreadNotifications > 0) {
                                Badge { Text(unreadNotifications.toString()) }
                            }
                        }
                    ) {
                        Icon(Icons.Outlined.Notifications, contentDescription = "Notifications")
                    }
                }
            }
        }
    )
}

@Composable
fun ExamReadyBottomBar(
    currentRoute: String,
    language: String,
    onNavigate: (String) -> Unit
) {
    val tabs = listOf(
        Triple("home", ExamStrings.tabHome(language), Icons.Outlined.Home),
        Triple("study", ExamStrings.tabStudy(language), Icons.AutoMirrored.Outlined.MenuBook),
        Triple("practice", ExamStrings.tabPractice(language), Icons.Outlined.Description),
        Triple("progress", ExamStrings.tabProgress(language), Icons.Outlined.Assessment),
        Triple("profile", ExamStrings.tabProfile(language), Icons.Outlined.Person)
    )
    NavigationBar(
        containerColor = ExamReadyColors.Surface,
        tonalElevation = 0.dp,
        modifier = Modifier.border(width = 1.dp, color = ExamReadyColors.OutlineVariant)
    ) {
        tabs.forEach { (route, label, icon) ->
            val selected = currentRoute == route
            NavigationBarItem(
                selected = selected,
                onClick = { onNavigate(route) },
                icon = { Icon(icon, contentDescription = label) },
                label = {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = ExamReadyColors.Primary,
                    selectedTextColor = ExamReadyColors.Primary,
                    indicatorColor = ExamReadyColors.PrimaryContainer,
                    unselectedIconColor = ExamReadyColors.OnSurfaceVariant,
                    unselectedTextColor = ExamReadyColors.OnSurfaceVariant
                )
            )
        }
    }
}

@Composable
fun ExamCard(
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val bg = if (highlighted) ExamReadyColors.PrimaryContainer else ExamReadyColors.Surface
    val border = if (highlighted) Color(0xFFB6CEFA) else ExamReadyColors.OutlineVariant
    Card(
        modifier = modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = bg),
        border = BorderStroke(1.dp, border),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp), content = content)
    }
}

@Composable
fun SemanticTag(
    text: String,
    bg: Color = ExamReadyColors.SurfaceVariant,
    fg: Color = ExamReadyColors.OnSurfaceVariant
) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = bg
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            maxLines = 1
        )
    }
}

@Composable
fun PriorityTag(tier: PriorityTier) {
    val (bg, fg) = when (tier) {
        PriorityTier.HIGH -> ExamReadyColors.PrimaryContainer to ExamReadyColors.Primary
        PriorityTier.MEDIUM -> ExamReadyColors.WarningBg to ExamReadyColors.WarningText
        PriorityTier.LOWER -> ExamReadyColors.SurfaceVariant to ExamReadyColors.OnSurfaceVariant
    }
    SemanticTag(text = tier.label, bg = bg, fg = fg)
}

@Composable
fun ProvenanceTag(sourceType: String) {
    val isAi = sourceType.contains("AI", ignoreCase = true) || sourceType.contains("Not Checked", ignoreCase = true)
    val (bg, fg) = when {
        sourceType.contains("Teacher", ignoreCase = true) || sourceType.contains("Moderator", ignoreCase = true) ->
            ExamReadyColors.SuccessBg to ExamReadyColors.SuccessText
        isAi -> ExamReadyColors.WarningBg to ExamReadyColors.WarningText
        else -> ExamReadyColors.PrimaryContainer to ExamReadyColors.Primary
    }
    SemanticTag(text = sourceType, bg = bg, fg = fg)
}

@Composable
fun DisclaimerBanner(
    title: String,
    body: String,
    isError: Boolean = false
) {
    val bg = if (isError) ExamReadyColors.ErrorBg else ExamReadyColors.WarningBg
    val border = if (isError) ExamReadyColors.ErrorBorder else ExamReadyColors.WarningBorder
    val fg = if (isError) ExamReadyColors.ErrorText else ExamReadyColors.WarningText
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = bg,
        border = BorderStroke(1.dp, border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = if (isError) Icons.Outlined.ErrorOutline else Icons.Outlined.WarningAmber,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(title, style = MaterialTheme.typography.labelLarge, color = fg)
                Spacer(modifier = Modifier.height(2.dp))
                Text(body, style = MaterialTheme.typography.bodySmall, color = fg)
            }
        }
    }
}

@Composable
fun SuccessBanner(title: String, body: String? = null) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = ExamReadyColors.SuccessBg,
        border = BorderStroke(1.dp, ExamReadyColors.SuccessBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = Icons.Outlined.CheckCircle,
                contentDescription = null,
                tint = ExamReadyColors.SuccessText,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(title, style = MaterialTheme.typography.labelLarge, color = ExamReadyColors.SuccessText)
                if (!body.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(body, style = MaterialTheme.typography.bodySmall, color = ExamReadyColors.SuccessText)
                }
            }
        }
    }
}

@Composable
fun OfflineStatusBanner(onRetry: () -> Unit, onOpenOfflineGuide: () -> Unit) {
    Surface(
        color = ExamReadyColors.WarningBg,
        border = BorderStroke(1.dp, ExamReadyColors.WarningBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f).clickable { onOpenOfflineGuide() }
            ) {
                Icon(Icons.Outlined.CloudOff, contentDescription = null, tint = ExamReadyColors.WarningText, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    "You are offline · Saved chapters & mock drafts work",
                    style = MaterialTheme.typography.bodySmall,
                    color = ExamReadyColors.WarningText
                )
            }
            TextButton(onClick = onRetry) {
                Text("Try again", color = ExamReadyColors.WarningText)
            }
        }
    }
}

@Composable
fun PageLoadErrorCard(
    message: String = "We could not load this page",
    onRetry: () -> Unit,
    onGoHome: () -> Unit
) {
    ExamCard(modifier = Modifier.padding(16.dp)) {
        DisclaimerBanner(title = message, body = "Check your connection and try again, or return Home.", isError = true)
        Spacer(modifier = Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
                onClick = onRetry,
                colors = ButtonDefaults.buttonColors(containerColor = ExamReadyColors.Primary),
                modifier = Modifier.weight(1f)
            ) {
                Text("Try again")
            }
            OutlinedButton(onClick = onGoHome, modifier = Modifier.weight(1f)) {
                Text("Go to Home")
            }
        }
    }
}

@Composable
fun SubjectMasteryBar(
    subjectName: String,
    progressPct: Int,
    subtitle: String? = null
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(subjectName, style = MaterialTheme.typography.titleSmall)
            Text("$progressPct%", style = MaterialTheme.typography.labelLarge, color = ExamReadyColors.Primary)
        }
        if (!subtitle.isNullOrBlank()) {
            Text(subtitle, style = MaterialTheme.typography.bodySmall)
        }
        Spacer(modifier = Modifier.height(6.dp))
        LinearProgressIndicator(
            progress = { (progressPct / 100f).coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp)),
            color = ExamReadyColors.Primary,
            trackColor = ExamReadyColors.SurfaceVariant
        )
    }
}

@Composable
fun McqOptionCard(
    letter: String,
    text: String,
    selected: Boolean,
    isChecked: Boolean,
    isCorrectOption: Boolean,
    onClick: () -> Unit
) {
    val bg: Color
    val border: Color
    val labelColor: Color
    when {
        isChecked && isCorrectOption -> {
            bg = ExamReadyColors.SuccessBg
            border = ExamReadyColors.SuccessText
            labelColor = ExamReadyColors.SuccessText
        }
        isChecked && selected && !isCorrectOption -> {
            bg = ExamReadyColors.ErrorBg
            border = ExamReadyColors.ErrorText
            labelColor = ExamReadyColors.ErrorText
        }
        selected -> {
            bg = ExamReadyColors.PrimaryContainer
            border = ExamReadyColors.Primary
            labelColor = ExamReadyColors.Primary
        }
        else -> {
            bg = ExamReadyColors.Surface
            border = ExamReadyColors.OutlineVariant
            labelColor = ExamReadyColors.OnSurface
        }
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = bg,
        border = BorderStroke(1.5.dp, border),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = !isChecked) { onClick() }
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(if (selected || (isChecked && isCorrectOption)) border else ExamReadyColors.SurfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = letter,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (selected || (isChecked && isCorrectOption)) Color.White else ExamReadyColors.OnSurface
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Text(text = text, style = MaterialTheme.typography.bodyMedium, color = labelColor, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
fun QuestionPaletteStrip(
    totalCount: Int,
    currentIndex: Int,
    answeredIndices: Set<Int>,
    flaggedIndices: Set<Int>,
    onSelect: (Int) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        for (i in 0 until totalCount) {
            val isCurrent = i == currentIndex
            val isAnswered = i in answeredIndices
            val isFlagged = i in flaggedIndices
            val bg = when {
                isCurrent -> ExamReadyColors.Primary
                isAnswered -> ExamReadyColors.SuccessBg
                isFlagged -> ExamReadyColors.WarningBg
                else -> ExamReadyColors.Surface
            }
            val fg = when {
                isCurrent -> Color.White
                isAnswered -> ExamReadyColors.SuccessText
                isFlagged -> ExamReadyColors.WarningText
                else -> ExamReadyColors.OnSurface
            }
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(bg)
                    .border(1.dp, if (isCurrent) ExamReadyColors.Primary else ExamReadyColors.OutlineVariant, RoundedCornerShape(8.dp))
                    .clickable { onSelect(i) },
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("${i + 1}", style = MaterialTheme.typography.labelMedium, color = fg)
                    if (isFlagged && !isCurrent) {
                        Icon(Icons.Outlined.Flag, contentDescription = null, tint = ExamReadyColors.WarningText, modifier = Modifier.size(10.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun SelfMarkRubricChecklist(
    points: List<MarkingPoint>,
    checkedIndices: Set<Int>,
    onToggle: (Int) -> Unit
) {
    val total = points.sumOf { it.marks }
    val earned = points.mapIndexedNotNull { idx, pt -> if (idx in checkedIndices) pt.marks else null }.sum()

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        points.forEachIndexed { idx, pt ->
            val checked = idx in checkedIndices
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (checked) ExamReadyColors.SuccessBg else ExamReadyColors.Surface,
                border = BorderStroke(1.dp, if (checked) ExamReadyColors.SuccessBorder else ExamReadyColors.OutlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggle(idx) }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(checked = checked, onCheckedChange = { onToggle(idx) })
                    Text(pt.point, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    SemanticTag("${pt.marks}m")
                }
            }
        }

        val isLow = total > 0 && earned * 2 < total
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = if (isLow) ExamReadyColors.WarningBg else ExamReadyColors.SuccessBg,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = if (isLow) "Score $earned of $total · added to revision list" else "Score $earned of $total · good mastery",
                style = MaterialTheme.typography.labelLarge,
                color = if (isLow) ExamReadyColors.WarningText else ExamReadyColors.SuccessText,
                modifier = Modifier.padding(12.dp)
            )
        }
    }
}

@Composable
fun QuickRecallDialog(
    question: QuestionBankItem,
    onAnswer: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    var selected by remember { mutableStateOf<Int?>(null) }
    Dialog(onDismissRequest = onDismiss) {
        ExamCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SemanticTag("Quick Recall Check", ExamReadyColors.PrimaryContainer, ExamReadyColors.Primary)
                Text("${question.subjectName} · ${question.chapterName}", style = MaterialTheme.typography.bodySmall)
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(question.questionText, style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(12.dp))
            question.options.forEachIndexed { idx, opt ->
                val letter = ('A' + idx).toString()
                McqOptionCard(
                    letter = letter,
                    text = opt,
                    selected = selected == idx,
                    isChecked = false,
                    isCorrectOption = idx == question.correctIndex,
                    onClick = { selected = idx }
                )
                Spacer(modifier = Modifier.height(8.dp))
            }
            HelpLinks(topic = question.chapterName, subject = question.subjectName)
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Later") }
                Button(
                    onClick = { selected?.let(onAnswer) },
                    enabled = selected != null,
                    colors = ButtonDefaults.buttonColors(containerColor = ExamReadyColors.Primary),
                    modifier = Modifier.weight(1f)
                ) { Text("Submit") }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudyTimerBottomSheet(
    topicName: String,
    secondsLeft: Int,
    isRunning: Boolean,
    onStartPreset: (Int) -> Unit,
    onTogglePause: () -> Unit,
    onComplete: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = ExamReadyColors.Surface) {
        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Timer, contentDescription = null, tint = ExamReadyColors.Primary)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Study Timer · $topicName", style = MaterialTheme.typography.titleMedium)
            }
            Spacer(modifier = Modifier.height(14.dp))
            val mins = secondsLeft / 60
            val secs = secondsLeft % 60
            Text(
                text = "%02d:%02d".format(mins, secs),
                style = MaterialTheme.typography.headlineMedium,
                color = ExamReadyColors.Primary,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(25 to "Pomodoro 25m", 45 to "Deep 45m", 15 to "Quick 15m").forEach { (m, label) ->
                    OutlinedButton(onClick = { onStartPreset(m) }, modifier = Modifier.weight(1f)) {
                        Text(label, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = onTogglePause, modifier = Modifier.weight(1f)) {
                    Text(if (isRunning) "Pause" else "Resume")
                }
                Button(
                    onClick = {
                        onComplete()
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ExamReadyColors.Primary),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Finish & Log")
                }
            }
            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BulkSyllabusImportSheet(
    subjectName: String,
    previewCount: Int,
    onExtractText: (String) -> Unit,
    onConfirmSave: () -> Unit,
    onDismiss: () -> Unit
) {
    var syllabusText by remember { mutableStateOf("") }
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = ExamReadyColors.Surface) {
        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)) {
            Text("Bulk Syllabus Import ($subjectName)", style = MaterialTheme.typography.titleLarge)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                "Paste chapter headings or board syllabus text to extract structured topics for review.",
                style = MaterialTheme.typography.bodySmall
            )
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = syllabusText,
                onValueChange = { syllabusText = it },
                label = { Text("Paste syllabus chapters") },
                minLines = 4,
                maxLines = 6,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(12.dp))
            if (previewCount > 0) {
                SuccessBanner("Extracted $previewCount chapters ready to review & save")
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = {
                        onConfirmSave()
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ExamReadyColors.Primary),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Save $previewCount Chapters")
                }
            } else {
                Button(
                    onClick = { onExtractText(syllabusText) },
                    enabled = syllabusText.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = ExamReadyColors.Primary),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Extract Chapters with AI")
                }
            }
            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}
