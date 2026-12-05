package com.examready.app.ui.screens

import android.Manifest
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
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
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.examready.app.ui.components.DisclaimerBanner
import com.examready.app.ui.components.ExamCard
import com.examready.app.ui.components.ExamReadyTopBar
import com.examready.app.ui.components.McqOptionCard
import com.examready.app.ui.components.ProvenanceTag
import com.examready.app.ui.components.SemanticTag
import com.examready.app.ui.components.SuccessBanner
import com.examready.app.ui.theme.ExamReadyColors
import com.examready.app.ui.viewmodel.ExamReadyUiState
import java.io.File

private fun createTempImageUri(context: Context): Uri {
    val dir = File(context.cacheDir, "images").apply { mkdirs() }
    val file = File(dir, "capture_${System.currentTimeMillis()}.jpg")
    return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
fun AiTutorScreen(
    state: ExamReadyUiState,
    onBack: () -> Unit,
    onExtractOcr: (Uri, String, Context) -> Unit,
    onSolveConfirmed: (String, String, String, String) -> Unit
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val subjectNames = state.subjects.map { it.name }.ifEmpty { listOf("Physics", "Chemistry", "Mathematics") }
    var subject by remember { mutableStateOf(subjectNames.first()) }
    var chapter by remember { mutableStateOf("") }
    var qType by remember { mutableStateOf("Numerical") }
    var confirmedText by remember { mutableStateOf(state.aiTutorOcrText) }
    var cameraUri by remember { mutableStateOf<Uri?>(null) }
    var cameraPermissionError by remember { mutableStateOf<String?>(null) }
    var cameraPermanentlyDenied by remember { mutableStateOf(false) }
    var testYourselfChoice by remember { mutableStateOf<Int?>(null) }
    var testYourselfChecked by remember { mutableStateOf(false) }

    LaunchedEffect(state.aiTutorOcrText) {
        if (state.aiTutorOcrText.isNotBlank()) confirmedText = state.aiTutorOcrText
    }

    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        if (ok && cameraUri != null) {
            cameraPermissionError = null
            onExtractOcr(cameraUri!!, subject, context)
        }
    }

    fun launchCameraCapture() {
        try {
            val uri = createTempImageUri(context)
            cameraUri = uri
            cameraPermissionError = null
            cameraLauncher.launch(uri)
        } catch (_: SecurityException) {
            cameraPermissionError = "Camera permission is required to capture a question photo. You can still upload from Gallery / PDF."
        } catch (_: ActivityNotFoundException) {
            cameraPermissionError = "No camera app is available on this device. Please use Gallery / PDF instead."
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            cameraPermanentlyDenied = false
            cameraPermissionError = null
            launchCameraCapture()
        } else {
            val canAskAgain = activity != null &&
                ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.CAMERA)
            cameraPermanentlyDenied = !canAskAgain
            cameraPermissionError = if (cameraPermanentlyDenied) {
                "Camera access was denied. Enable Camera permission in App Settings to take photos, or use Gallery / PDF."
            } else {
                "Camera permission was denied. Allow Camera access to snap a question, or upload from Gallery / PDF."
            }
        }
    }

    val fileLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            cameraPermissionError = null
            onExtractOcr(uri, subject, context)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ExamReadyColors.Background)
    ) {
        ExamReadyTopBar(title = "AI Tutor", subtitle = "Camera / PDF OCR + step-by-step", onBack = onBack)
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
                subjectNames.forEach { sub ->
                    FilterChip(selected = subject == sub, onClick = { subject = sub }, label = { Text(sub) })
                }
            }

            var urdu by remember {
                mutableStateOf(context.getSharedPreferences("ai_settings", Context.MODE_PRIVATE).getBoolean("urdu", false))
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Explain in Urdu (اردو میں سمجھائیں)", style = MaterialTheme.typography.bodyMedium)
                Switch(
                    checked = urdu,
                    onCheckedChange = {
                        urdu = it
                        context.getSharedPreferences("ai_settings", Context.MODE_PRIVATE).edit().putBoolean("urdu", it).apply()
                    }
                )
            }

            ExamCard {
                Text("1. Capture or upload question", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = {
                            val hasPermission = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.CAMERA
                            ) == PackageManager.PERMISSION_GRANTED
                            if (hasPermission) {
                                launchCameraCapture()
                            } else {
                                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Outlined.CameraAlt, contentDescription = null, modifier = Modifier.padding(end = 6.dp))
                        Text("Camera")
                    }
                    OutlinedButton(
                        onClick = { fileLauncher.launch("*/*") },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, modifier = Modifier.padding(end = 6.dp))
                        Text("Gallery / PDF")
                    }
                }
                if (!cameraPermissionError.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    DisclaimerBanner(
                        title = "Camera Permission",
                        body = cameraPermissionError!!,
                        isError = false
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (cameraPermanentlyDenied) {
                            OutlinedButton(
                                onClick = {
                                    runCatching {
                                        val intent = Intent(
                                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                            Uri.fromParts("package", context.packageName, null)
                                        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        context.startActivity(intent)
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Open Settings")
                            }
                        } else {
                            OutlinedButton(
                                onClick = { cameraPermissionLauncher.launch(Manifest.permission.CAMERA) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Allow Camera")
                            }
                        }
                        OutlinedButton(
                            onClick = { fileLauncher.launch("*/*") },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Use Gallery / PDF")
                        }
                    }
                }
            }

            if (!state.aiTutorClarityNote.isNullOrBlank()) {
                DisclaimerBanner(title = "OCR Verification", body = state.aiTutorClarityNote)
            }

            ExamCard {
                Text("2. Confirm or edit extracted question", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = confirmedText,
                    onValueChange = { confirmedText = it },
                    label = { Text("Question text") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = chapter,
                    onValueChange = { chapter = it },
                    label = { Text("Chapter (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("MCQ", "Short", "Long", "Numerical").forEach { t ->
                        FilterChip(selected = qType == t, onClick = { qType = t }, label = { Text(t) })
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = { onSolveConfirmed(confirmedText, subject, chapter, qType) },
                    enabled = confirmedText.isNotBlank() && !state.isOffline,
                    colors = ButtonDefaults.buttonColors(containerColor = ExamReadyColors.Primary),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (state.isOffline) "Internet required for AI solving" else "Confirm & solve step-by-step")
                }
            }

            state.aiTutorResult?.let { sol ->
                ExamCard(highlighted = true) {
                    ProvenanceTag("AI-drafted solution")
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Concept required", style = MaterialTheme.typography.titleSmall, color = ExamReadyColors.Primary)
                    Text(sol.conceptRequired, style = MaterialTheme.typography.bodyMedium)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Steps", style = MaterialTheme.typography.titleSmall, color = ExamReadyColors.Primary)
                    sol.steps.forEachIndexed { idx, step ->
                        Text("${idx + 1}. $step", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(vertical = 2.dp))
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    SuccessBanner("Final answer: ${sol.finalAnswer}")
                }

                if (sol.commonMistakes.isNotEmpty()) {
                    ExamCard {
                        Text("Common mistakes to avoid", style = MaterialTheme.typography.titleSmall)
                        sol.commonMistakes.forEach { m ->
                            Text("• $m", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }

                sol.similarQuestion?.let { sim ->
                    ExamCard {
                        Text("Test Yourself", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(sim.question, style = MaterialTheme.typography.bodyMedium)
                        Spacer(modifier = Modifier.height(8.dp))
                        sim.options.forEachIndexed { idx, opt ->
                            McqOptionCard(
                                letter = ('A' + idx).toString(),
                                text = opt,
                                selected = testYourselfChoice == idx,
                                isChecked = testYourselfChecked,
                                isCorrectOption = idx == sim.correctIndex,
                                onClick = { testYourselfChoice = idx }
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                        }
                        if (!testYourselfChecked) {
                            Button(
                                onClick = { testYourselfChecked = true },
                                enabled = testYourselfChoice != null,
                                colors = ButtonDefaults.buttonColors(containerColor = ExamReadyColors.Primary),
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("Check follow-up MCQ") }
                        } else {
                            Text(sim.explanation, style = MaterialTheme.typography.bodySmall, color = ExamReadyColors.Primary)
                        }
                    }
                }
            }

            if (state.aiTutorHistory.isNotEmpty()) {
                ExamCard {
                    Text("Recent AI Tutor sessions (${state.aiTutorHistory.size})", style = MaterialTheme.typography.titleSmall)
                    state.aiTutorHistory.take(3).forEach { h ->
                        Text("• ${h.subjectName}: ${h.extractedQuestion.take(65)}", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

@Composable
fun AnswerCheckerScreen(
    state: ExamReadyUiState,
    onBack: () -> Unit,
    onExtractHandwriting: (List<Uri>, String, String, Context) -> Unit,
    onEvaluateConfirmed: (String, String, String, String, Int) -> Unit
) {
    val context = LocalContext.current
    val subjectNames = state.subjects.map { it.name }.ifEmpty { listOf("Physics", "Chemistry", "Mathematics") }
    var subject by remember { mutableStateOf(subjectNames.first()) }
    var chapter by remember { mutableStateOf("Current Electricity") }
    var questionText by remember { mutableStateOf("State and explain Kirchhoff's rules.") }
    var totalMarks by remember { mutableIntStateOf(5) }
    var confirmedHandwriting by remember { mutableStateOf(state.checkerOcrText) }

    LaunchedEffect(state.checkerOcrText) {
        if (state.checkerOcrText.isNotBlank()) confirmedHandwriting = state.checkerOcrText
    }

    val multiImagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetMultipleContents()) { uris ->
        if (uris.isNotEmpty()) {
            onExtractHandwriting(uris, subject, questionText, context)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ExamReadyColors.Background)
    ) {
        ExamReadyTopBar(title = "Answer checker", subtitle = "Handwritten rubric evaluation", onBack = onBack)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            DisclaimerBanner(
                title = "Estimated Practice Score",
                body = "AI rubric grading is a practice guide aligned to board marking schemes, not an official examiner mark."
            )

            ExamCard {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    subjectNames.forEach { sub ->
                        FilterChip(selected = subject == sub, onClick = { subject = sub }, label = { Text(sub) })
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(value = chapter, onValueChange = { chapter = it }, label = { Text("Chapter") }, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(value = questionText, onValueChange = { questionText = it }, label = { Text("Question prompt") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(2, 4, 5, 8).forEach { m ->
                        FilterChip(selected = totalMarks == m, onClick = { totalMarks = m }, label = { Text("$m marks") })
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { multiImagePicker.launch("image/*") },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Upload handwritten answer photos (up to 4 pages)")
                }
            }

            ExamCard {
                Text("Confirm transcribed handwriting", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(
                    value = confirmedHandwriting,
                    onValueChange = { confirmedHandwriting = it },
                    label = { Text("Transcribed or typed answer") },
                    minLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = { onEvaluateConfirmed(subject, chapter, questionText, confirmedHandwriting, totalMarks) },
                    enabled = confirmedHandwriting.isNotBlank() && !state.isOffline,
                    colors = ButtonDefaults.buttonColors(containerColor = ExamReadyColors.Primary),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (state.isOffline) "Internet required for AI grading" else "Evaluate against rubric")
                }
            }

            state.checkerResult?.let { res ->
                ExamCard(highlighted = true) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("${res.estimatedMarks} / ${res.totalMarks}", style = MaterialTheme.typography.headlineMedium, color = ExamReadyColors.Primary)
                        SemanticTag("Estimated Practice Marks", ExamReadyColors.WarningBg, ExamReadyColors.WarningText)
                    }
                    if (res.rubricSourceLabel.isNotBlank()) {
                        Text(res.rubricSourceLabel, style = MaterialTheme.typography.bodySmall)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    res.rubricBreakdown.forEach { r ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(r.criterion, style = MaterialTheme.typography.titleSmall)
                                Text(r.comment, style = MaterialTheme.typography.bodySmall)
                            }
                            SemanticTag("${r.awardedMarks} / ${r.maxMarks}")
                        }
                    }
                }

                ExamCard {
                    Text("Feedback & Model Answer", style = MaterialTheme.typography.titleMedium)
                    if (res.missedPoints.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("Missed points:", style = MaterialTheme.typography.titleSmall, color = ExamReadyColors.ErrorText)
                        res.missedPoints.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Model answer:", style = MaterialTheme.typography.titleSmall, color = ExamReadyColors.SuccessText)
                    Text(res.modelAnswer, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}
