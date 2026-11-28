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
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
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
import com.examready.app.domain.model.ChallengeRecord
import com.examready.app.domain.model.CommunityQuestionRecord
import com.examready.app.ui.components.DisclaimerBanner
import com.examready.app.ui.components.ExamCard
import com.examready.app.ui.components.ExamReadyTopBar
import com.examready.app.ui.components.McqOptionCard
import com.examready.app.ui.components.ProvenanceTag
import com.examready.app.ui.components.SemanticTag
import com.examready.app.ui.theme.ExamReadyColors
import com.examready.app.ui.viewmodel.ExamReadyUiState
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SocialAndPortalsScreen(
    state: ExamReadyUiState,
    onBack: () -> Unit,
    onToggleSocial: (Boolean) -> Unit,
    onPostQuestion: (String, String, String, String) -> Unit,
    onPostAnswer: (String, String) -> Unit,
    onAiDraftAnswer: (CommunityQuestionRecord) -> Unit,
    onAddFriendCode: (String) -> Unit,
    onRespondFriendRequest: (String, Boolean) -> Unit,
    onCreateChallenge: (String, String, String, String) -> Unit,
    onCompleteChallenge: (String, Int, Int) -> Unit,
    onAddSharedViewer: (String, String, Boolean, Boolean, Boolean, Boolean) -> Unit,
    onRevokeViewer: (String) -> Unit,
    onVerifyAnswer: (String, String, String) -> Unit,
    onReport: (String, String, String) -> Unit
) {
    var activeTab by remember { mutableIntStateOf(0) } // 0=Q&A, 1=Friends & Challenges, 2=Teacher/Parent Portals, 3=Moderation
    var activePlayChallenge by remember { mutableStateOf<ChallengeRecord?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ExamReadyColors.Background)
    ) {
        ExamReadyTopBar(title = "Q&A, Friends & Portals", onBack = onBack)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(selected = activeTab == 0, onClick = { activeTab = 0 }, label = { Text("Q&A") })
                FilterChip(selected = activeTab == 1, onClick = { activeTab = 1 }, label = { Text("Friends") })
                FilterChip(selected = activeTab == 2, onClick = { activeTab = 2 }, label = { Text("Portals") })
                if (state.isAdmin) {
                    FilterChip(selected = activeTab == 3, onClick = { activeTab = 3 }, label = { Text("Admin") })
                }
            }

            if (activeTab == 3 && !state.isAdmin) {
                activeTab = 0
            }

            when (activeTab) {
                0 -> {
                    // Privacy-by-default opt-in toggle
                    ExamCard(highlighted = true) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Academic Q&A (Opt-In)", style = MaterialTheme.typography.titleMedium)
                                Text("Off by default for under-18 privacy. No private messaging.", style = MaterialTheme.typography.bodySmall)
                            }
                            Switch(checked = state.profile.socialEnabled, onCheckedChange = onToggleSocial)
                        }
                    }

                    if (!state.profile.socialEnabled) {
                        DisclaimerBanner(
                            title = "Social features are currently off",
                            body = "Turn on Academic Q&A above only if you want to ask or answer subject questions."
                        )
                    } else {
                        var title by remember { mutableStateOf("") }
                        var body by remember { mutableStateOf("") }
                        var replyMap by remember { mutableStateOf(mapOf<String, String>()) }

                        ExamCard {
                            Text("Ask an academic question", style = MaterialTheme.typography.titleMedium)
                            Spacer(modifier = Modifier.height(6.dp))
                            OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, modifier = Modifier.fillMaxWidth())
                            Spacer(modifier = Modifier.height(6.dp))
                            OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("Question details") }, modifier = Modifier.fillMaxWidth())
                            Spacer(modifier = Modifier.height(8.dp))
                            Button(
                                onClick = {
                                    onPostQuestion(state.selectedStudySubject, "General", title, body)
                                    title = ""; body = ""
                                },
                                enabled = title.trim().length >= 3 && body.trim().length >= 5,
                                colors = ButtonDefaults.buttonColors(containerColor = ExamReadyColors.Primary),
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("Post question") }
                        }

                        if (state.communityQuestions.isEmpty()) {
                            DisclaimerBanner(
                                title = "No academic questions yet",
                                body = "Post a question above to ask fellow students or generate an AI study draft."
                            )
                        }

                        state.communityQuestions.forEach { q ->
                            val answers = state.communityAnswers[q.id].orEmpty()
                            ExamCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    SemanticTag("${q.subjectName} · ${q.chapterName.ifBlank { "General" }}")
                                    TextButton(onClick = { onReport("question", q.id, "Needs moderation review") }) { Text("Report") }
                                }
                                Text(q.title, style = MaterialTheme.typography.titleMedium)
                                Text(q.body, style = MaterialTheme.typography.bodySmall)
                                Spacer(modifier = Modifier.height(8.dp))
                                answers.forEach { ans ->
                                    ExamCard(highlighted = ans.verificationLabel.contains("Teacher")) {
                                        ProvenanceTag(ans.verificationLabel)
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text("${ans.authorName}: ${ans.body}", style = MaterialTheme.typography.bodySmall)
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                }
                                val draftReply = replyMap[q.id].orEmpty()
                                OutlinedTextField(
                                    value = draftReply,
                                    onValueChange = { replyMap = replyMap + (q.id to it) },
                                    label = { Text("Write a student answer") },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = {
                                            if (draftReply.trim().length >= 2) {
                                                onPostAnswer(q.id, draftReply)
                                                replyMap = replyMap - q.id
                                            }
                                        },
                                        enabled = draftReply.trim().length >= 2,
                                        modifier = Modifier.weight(1f)
                                    ) { Text("Submit answer") }
                                    OutlinedButton(
                                        onClick = { onAiDraftAnswer(q) },
                                        modifier = Modifier.weight(1f)
                                    ) { Text("AI Draft") }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    // Private Invite-Code Friends & 1-on-1 Quiz Challenges
                    val myUid = state.profile.uid
                    val incomingPending = state.friends.filter { it.status == "pending" && it.toUid == myUid }
                    val acceptedFriends = state.friends.filter { it.status == "accepted" }
                    val outgoingPending = state.friends.filter { it.status == "pending" && it.fromUid == myUid }

                    var friendCodeInput by remember { mutableStateOf("") }
                    var selectedFriendUid by remember(acceptedFriends) {
                        mutableStateOf(
                            acceptedFriends.firstOrNull()?.let { fr ->
                                if (fr.fromUid == myUid) fr.toUid else fr.fromUid
                            } ?: ""
                        )
                    }

                    ExamCard(highlighted = true) {
                        Text("Your private invite code: ${state.inviteCode}", style = MaterialTheme.typography.titleMedium, color = ExamReadyColors.Primary)
                        Text("No public user search — share only with classmates you trust.", style = MaterialTheme.typography.bodySmall)
                    }

                    ExamCard {
                        OutlinedTextField(
                            value = friendCodeInput,
                            onValueChange = { friendCodeInput = it },
                            label = { Text("Enter friend invite code") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(
                            onClick = { onAddFriendCode(friendCodeInput); friendCodeInput = "" },
                            enabled = friendCodeInput.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(containerColor = ExamReadyColors.Primary),
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Send friend request") }
                    }

                    if (incomingPending.isNotEmpty()) {
                        ExamCard(highlighted = true) {
                            Text("Incoming Friend Requests (${incomingPending.size})", style = MaterialTheme.typography.titleMedium)
                            Spacer(modifier = Modifier.height(6.dp))
                            incomingPending.forEach { req ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(req.fromName, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        OutlinedButton(onClick = { onRespondFriendRequest(req.id, false) }) { Text("Decline") }
                                        Button(
                                            onClick = { onRespondFriendRequest(req.id, true) },
                                            colors = ButtonDefaults.buttonColors(containerColor = ExamReadyColors.Primary)
                                        ) { Text("Accept") }
                                    }
                                }
                            }
                        }
                    }

                    if (outgoingPending.isNotEmpty()) {
                        ExamCard {
                            Text("Sent Requests", style = MaterialTheme.typography.titleSmall)
                            outgoingPending.forEach { req ->
                                Text("• Waiting for ${req.toName}", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }

                    ExamCard {
                        Text("1-on-1 Quiz Challenges", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(6.dp))
                        val challengeTarget = acceptedFriends.firstOrNull { fr ->
                            val otherUid = if (fr.fromUid == myUid) fr.toUid else fr.fromUid
                            otherUid == selectedFriendUid
                        } ?: acceptedFriends.firstOrNull()

                        if (acceptedFriends.isNotEmpty()) {
                            Text("Select study partner:", style = MaterialTheme.typography.bodySmall)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                acceptedFriends.forEach { fr ->
                                    val otherUid = if (fr.fromUid == myUid) fr.toUid else fr.fromUid
                                    val otherName = if (fr.fromUid == myUid) fr.toName else fr.fromName
                                    FilterChip(
                                        selected = otherUid == (challengeTarget?.let { if (it.fromUid == myUid) it.toUid else it.fromUid }),
                                        onClick = { selectedFriendUid = otherUid },
                                        label = { Text(otherName) }
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                        }

                        val topicName = state.topPriorityTopic?.topic?.name ?: "Current Electricity"
                        val subjectName = state.selectedStudySubject
                        val targetUid = challengeTarget?.let { if (it.fromUid == myUid) it.toUid else it.fromUid }
                            ?: if (state.isDemoMode) "demo_partner" else ""
                        val targetName = challengeTarget?.let { if (it.fromUid == myUid) it.toName else it.fromName }
                            ?: if (state.isDemoMode) "Demo Study Partner" else ""

                        Button(
                            onClick = { onCreateChallenge(targetUid, targetName, subjectName, topicName) },
                            enabled = state.isDemoMode || targetUid.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(containerColor = ExamReadyColors.Primary),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                if (targetName.isNotBlank()) "Challenge $targetName on $topicName"
                                else "Add & accept a friend to challenge"
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        state.challenges.forEach { ch ->
                            val amCreator = state.isDemoMode || ch.creatorId == myUid
                            val myCompleted = if (amCreator) ch.creatorCompleted else ch.opponentCompleted
                            val myScore = if (amCreator) ch.creatorScore else ch.opponentScore
                            val otherName = if (amCreator) ch.opponentName else ch.creatorName
                            val otherScore = if (amCreator) ch.opponentScore else ch.creatorScore
                            val revealBoth = ch.creatorCompleted && ch.opponentCompleted

                            ExamCard {
                                Text("${ch.subjectName}: ${ch.topicName}", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    when {
                                        revealBoth -> "Your score: ${myScore ?: 0}% · $otherName: ${otherScore ?: 0}%"
                                        myCompleted -> "Your score: ${myScore ?: 0}% · Waiting for $otherName"
                                        else -> "$otherName's score stays hidden until you both finish."
                                    },
                                    style = MaterialTheme.typography.bodySmall
                                )
                                if (!myCompleted) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    OutlinedButton(onClick = { activePlayChallenge = ch }) {
                                        Text("Start my turn (${ch.questions.size.coerceAtLeast(1)} MCQs)")
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                        }
                    }
                }

                2 -> {
                    // Read-Only Teacher & Parent Portals
                    var viewerEmail by remember { mutableStateOf("") }
                    var viewerRole by remember { mutableStateOf("parent") }
                    var shareScores by remember { mutableStateOf(true) }
                    var shareHours by remember { mutableStateOf(true) }
                    var shareWeak by remember { mutableStateOf(true) }
                    var sharePlan by remember { mutableStateOf(false) }

                    ExamCard {
                        Text("Grant Read-Only Portal Access", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(selected = viewerRole == "parent", onClick = { viewerRole = "parent" }, label = { Text("Parent") })
                            FilterChip(selected = viewerRole == "teacher", onClick = { viewerRole = "teacher" }, label = { Text("Teacher") })
                        }
                        OutlinedTextField(value = viewerEmail, onValueChange = { viewerEmail = it }, label = { Text("Parent or Teacher email") }, modifier = Modifier.fillMaxWidth())
                        Row(verticalAlignment = Alignment.CenterVertically) { Checkbox(checked = shareScores, onCheckedChange = { shareScores = it }); Text("Share quiz & paper scores") }
                        Row(verticalAlignment = Alignment.CenterVertically) { Checkbox(checked = shareHours, onCheckedChange = { shareHours = it }); Text("Share weekly study hours") }
                        Row(verticalAlignment = Alignment.CenterVertically) { Checkbox(checked = shareWeak, onCheckedChange = { shareWeak = it }); Text("Share weak chapters") }
                        Row(verticalAlignment = Alignment.CenterVertically) { Checkbox(checked = sharePlan, onCheckedChange = { sharePlan = it }); Text("Share upcoming schedule") }
                        Button(
                            onClick = { onAddSharedViewer(viewerEmail, viewerRole, shareScores, shareHours, shareWeak, sharePlan); viewerEmail = "" },
                            enabled = viewerEmail.contains("@"),
                            colors = ButtonDefaults.buttonColors(containerColor = ExamReadyColors.Primary),
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Create read-only portal link") }
                    }

                    state.sharedAccessList.forEach { access ->
                        ExamCard(highlighted = true) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SemanticTag("${access.viewerRole.uppercase()} PORTAL · READ ONLY", ExamReadyColors.Primary, ExamReadyColors.OnPrimary)
                                TextButton(onClick = { onRevokeViewer(access.id) }) { Text("Revoke") }
                            }
                            Text("Viewer: ${access.viewerEmail}", style = MaterialTheme.typography.bodySmall)
                            Text("Syllabus covered: ${access.snapshot.syllabusCoveredPct}% · Streak: ${access.snapshot.studyStreak}d", style = MaterialTheme.typography.bodyMedium)
                            if (access.shareScores) {
                                Text("Average quiz score: ${access.snapshot.averageQuizScore}%", style = MaterialTheme.typography.bodySmall)
                            }
                            if (access.shareStudyHours) {
                                Text("Study hours logged: ${"%.1f".format(access.snapshot.totalHoursThisWeek)}h", style = MaterialTheme.typography.bodySmall)
                            }
                            if (access.shareWeakTopics && access.snapshot.weakTopics.isNotEmpty()) {
                                Text("Weak chapters: ${access.snapshot.weakTopics.joinToString(", ")}", style = MaterialTheme.typography.bodySmall)
                            }
                            if (access.shareSchedule && access.snapshot.upcomingSessions.isNotEmpty()) {
                                Text("Upcoming: ${access.snapshot.upcomingSessions.joinToString(" · ")}", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }

                    if (state.incomingSharedPortals.isNotEmpty()) {
                        Text("Student Portals Shared With Me", style = MaterialTheme.typography.titleMedium)
                        state.incomingSharedPortals.forEach { access ->
                            ExamCard(highlighted = true) {
                                SemanticTag("${access.viewerRole.uppercase()} VIEW · ${access.studentName}", ExamReadyColors.PrimaryContainer, ExamReadyColors.Primary)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text("${access.snapshot.board} · ${access.snapshot.classLevel}", style = MaterialTheme.typography.bodySmall)
                                Text("Syllabus covered: ${access.snapshot.syllabusCoveredPct}% · Streak: ${access.snapshot.studyStreak}d", style = MaterialTheme.typography.bodyMedium)
                                if (access.shareScores) {
                                    Text("Average quiz score: ${access.snapshot.averageQuizScore}%", style = MaterialTheme.typography.bodySmall)
                                }
                                if (access.shareStudyHours) {
                                    Text("Study hours logged: ${"%.1f".format(access.snapshot.totalHoursThisWeek)}h", style = MaterialTheme.typography.bodySmall)
                                }
                                if (access.shareWeakTopics && access.snapshot.weakTopics.isNotEmpty()) {
                                    Text("Weak chapters: ${access.snapshot.weakTopics.joinToString(", ")}", style = MaterialTheme.typography.bodySmall)
                                }
                                if (access.shareSchedule && access.snapshot.upcomingSessions.isNotEmpty()) {
                                    Text("Upcoming: ${access.snapshot.upcomingSessions.joinToString(" · ")}", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }

                else -> {
                    if (state.isAdmin) {
                        ExamCard {
                            Text("Moderation Queue (${state.moderationReports.size} reports)", style = MaterialTheme.typography.titleMedium)
                            state.moderationReports.forEach { rep ->
                                Text("• [${rep.targetType}] ${rep.reason} (${rep.status})", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        ExamCard {
                            Text("Verify Community Answers", style = MaterialTheme.typography.titleMedium)
                            state.communityQuestions.forEach { q ->
                                state.communityAnswers[q.id].orEmpty().forEach { ans ->
                                    Text("${ans.authorName}: ${ans.body.take(80)}", style = MaterialTheme.typography.bodySmall)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(onClick = { onVerifyAnswer(q.id, ans.id, "Checked by Teacher") }) {
                                            Text("Mark Teacher Checked")
                                        }
                                        OutlinedButton(onClick = { onVerifyAnswer(q.id, ans.id, "Checked by Moderator") }) {
                                            Text("Mark Mod Checked")
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val playing = activePlayChallenge
    if (playing != null) {
        val questions = playing.questions
        var qIdx by remember(playing.id) { mutableIntStateOf(0) }
        var correctCount by remember(playing.id) { mutableIntStateOf(0) }
        var selectedIdx by remember(playing.id) { mutableStateOf<Int?>(null) }
        val startMillis = remember(playing.id) { System.currentTimeMillis() }

        ModalBottomSheet(onDismissRequest = { activePlayChallenge = null }, containerColor = ExamReadyColors.Surface) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (questions.isEmpty()) {
                    Text("No questions in this challenge.", style = MaterialTheme.typography.titleMedium)
                    Button(onClick = { activePlayChallenge = null }, modifier = Modifier.fillMaxWidth()) {
                        Text("Close")
                    }
                } else {
                    val q = questions[qIdx]
                    Text("Challenge ${qIdx + 1} of ${questions.size} · ${playing.topicName}", style = MaterialTheme.typography.titleMedium)
                    Text(q.question, style = MaterialTheme.typography.bodyLarge)
                    q.options.forEachIndexed { idx, opt ->
                        McqOptionCard(
                            letter = ('A' + idx).toString(),
                            text = opt,
                            selected = selectedIdx == idx,
                            isChecked = false,
                            isCorrectOption = false,
                            onClick = { selectedIdx = idx }
                        )
                    }
                    Button(
                        onClick = {
                            val newCorrect = if (selectedIdx == q.correctIndex) correctCount + 1 else correctCount
                            if (qIdx + 1 >= questions.size) {
                                val pct = ((newCorrect.toDouble() / questions.size) * 100).roundToInt()
                                val secs = ((System.currentTimeMillis() - startMillis) / 1000L).toInt().coerceAtLeast(1)
                                onCompleteChallenge(playing.id, pct, secs)
                                activePlayChallenge = null
                            } else {
                                correctCount = newCorrect
                                qIdx += 1
                                selectedIdx = null
                            }
                        },
                        enabled = selectedIdx != null,
                        colors = ButtonDefaults.buttonColors(containerColor = ExamReadyColors.Primary),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (qIdx + 1 >= questions.size) "Submit challenge score" else "Next question")
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}
