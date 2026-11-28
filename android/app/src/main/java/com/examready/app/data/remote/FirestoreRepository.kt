package com.examready.app.data.remote

import android.util.Log
import com.examready.app.domain.model.AiTutorSessionRecord
import com.examready.app.domain.model.AnswerEvaluationRecord
import com.examready.app.domain.model.ChallengeQuestion
import com.examready.app.domain.model.ChallengeRecord
import com.examready.app.domain.model.CommunityAnswerRecord
import com.examready.app.domain.model.CommunityQuestionRecord
import com.examready.app.domain.model.ExtractedPaperQuestion
import com.examready.app.domain.model.FriendRequestRecord
import com.examready.app.domain.model.ModerationReportRecord
import com.examready.app.domain.model.NotificationRecord
import com.examready.app.domain.model.PastPaperRecord
import com.examready.app.domain.model.QuizAttemptRecord
import com.examready.app.domain.model.RubricCriterion
import com.examready.app.domain.model.SharedAccessRecord
import com.examready.app.domain.model.SharedPortalSnapshot
import com.examready.app.domain.model.SimilarQuestionDto
import com.examready.app.domain.model.StudyPlanItem
import com.examready.app.domain.model.StudySessionRecord
import com.examready.app.domain.model.SubjectRecord
import com.examready.app.domain.model.TopicRecord
import com.examready.app.domain.model.UserProfile
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import com.google.gson.Gson
import kotlinx.coroutines.tasks.await

enum class FirestoreOpType {
    CREATE, UPDATE, DELETE, LIST, GET, WRITE
}

class FirestoreRepository(
    internal val auth: FirebaseAuth,
    internal val db: FirebaseFirestore
) {
    internal val gson = Gson()

    internal fun logAndWrapFirestoreError(error: Throwable, op: FirestoreOpType, path: String): Exception {
        val user = auth.currentUser
        val payload = mapOf(
            "error" to (error.message ?: error.toString()),
            "operationType" to op.name.lowercase(),
            "path" to path,
            "authInfo" to mapOf(
                "userId" to user?.uid,
                "email" to user?.email,
                "emailVerified" to user?.isEmailVerified
            )
        )
        val json = gson.toJson(payload)
        Log.e("FirestoreError", json)
        return IllegalStateException(json, error)
    }

    suspend fun checkIsAdmin(uid: String, email: String?): Boolean {
        val currentUser = auth.currentUser ?: return false
        if (!currentUser.isEmailVerified) return false
        if (email.equals("harrishaider95@gmail.com", ignoreCase = true)) return true
        return try {
            val snap = db.collection("admins").document(uid).get().await()
            snap.exists()
        } catch (_: Exception) {
            false
        }
    }

    suspend fun testConnection() {
        try {
            db.collection("test").document("connection").get().await()
        } catch (e: Exception) {
            if ((e.message ?: "").contains("offline", ignoreCase = true)) {
                Log.w("FirestoreError", "Firestore offline; using local Room cache.")
            }
        }
    }

    suspend fun saveUserProfile(profile: UserProfile) {
        val path = "users/${profile.uid}"
        try {
            val docRef = db.collection("users").document(profile.uid)
            val existing = docRef.get().await()
            val updatable = hashMapOf<String, Any?>(
                "displayName" to profile.displayName.take(100),
                "examCategory" to profile.examCategory.take(80),
                "board" to profile.board.take(100),
                "classLevel" to profile.classLevel.take(60),
                "group" to profile.group.take(60),
                "examDate" to profile.examDate.take(40),
                "examYear" to profile.examYear.coerceIn(2024, 2035),
                "dailyHours" to profile.dailyHours.coerceIn(0.5, 16.0),
                "targetMarks" to profile.targetMarks.coerceIn(0, 2000),
                "language" to if (profile.language in listOf("en", "ur")) profile.language else "en",
                "textSize" to if (profile.textSize in listOf("normal", "large")) profile.textSize else "normal",
                "onboardingCompleted" to profile.onboardingCompleted,
                "socialEnabled" to profile.socialEnabled,
                "studyStreak" to profile.studyStreak.coerceIn(0, 3650),
                "reminderTime" to profile.reminderTime.take(20),
                "quietHoursEnabled" to profile.quietHoursEnabled,
                "surpriseEnabled" to profile.surpriseEnabled,
                "surpriseDailyMax" to profile.surpriseDailyMax.coerceIn(0, 20),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!existing.exists()) {
                updatable["uid"] = profile.uid
                updatable["email"] = profile.email.take(200).ifBlank { "student@examready.pk" }
                updatable["role"] = "student"
                updatable["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(updatable.filterValues { it != null }).await()
            } else {
                docRef.set(updatable.filterValues { it != null }, SetOptions.merge()).await()
            }
        } catch (e: Exception) {
            throw logAndWrapFirestoreError(e, FirestoreOpType.WRITE, path)
        }
    }

    suspend fun fetchUserProfile(uid: String): UserProfile? {
        val path = "users/$uid"
        return try {
            val snap = db.collection("users").document(uid).get().await()
            if (!snap.exists()) return null
            UserProfile(
                uid = snap.getString("uid") ?: uid,
                displayName = snap.getString("displayName") ?: "Student",
                email = snap.getString("email") ?: "",
                role = snap.getString("role") ?: "student",
                examCategory = snap.getString("examCategory") ?: "Pakistani Board",
                board = snap.getString("board") ?: "Punjab (BISE Lahore)",
                classLevel = snap.getString("classLevel") ?: "Part 2 (Class 12)",
                group = snap.getString("group") ?: "Pre-Engineering",
                examDate = snap.getString("examDate") ?: "2027-04-15",
                examYear = (snap.getLong("examYear") ?: 2027L).toInt(),
                dailyHours = snap.getDouble("dailyHours") ?: 3.0,
                targetMarks = (snap.getLong("targetMarks") ?: 520L).toInt(),
                language = snap.getString("language") ?: "en",
                textSize = snap.getString("textSize") ?: "normal",
                onboardingCompleted = snap.getBoolean("onboardingCompleted") ?: false,
                socialEnabled = snap.getBoolean("socialEnabled") ?: false,
                studyStreak = (snap.getLong("studyStreak") ?: 0L).toInt(),
                reminderTime = snap.getString("reminderTime") ?: "18:00",
                quietHoursEnabled = snap.getBoolean("quietHoursEnabled") ?: true,
                surpriseEnabled = snap.getBoolean("surpriseEnabled") ?: true,
                surpriseDailyMax = (snap.getLong("surpriseDailyMax") ?: 2L).toInt()
            )
        } catch (e: Exception) {
            throw logAndWrapFirestoreError(e, FirestoreOpType.GET, path)
        }
    }

    suspend fun saveSubject(uid: String, subject: SubjectRecord) {
        val path = "users/$uid/subjects/${subject.id}"
        try {
            val ref = db.collection("users").document(uid).collection("subjects").document(subject.id)
            val existing = ref.get().await()
            val updatable = hashMapOf<String, Any?>(
                "name" to subject.name.take(100),
                "color" to subject.colorHex,
                "examDate" to subject.examDate,
                "targetMarks" to subject.targetMarks.coerceIn(0, 1000),
                "preparationLevel" to subject.preparationLevel,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!existing.exists()) {
                updatable["id"] = subject.id
                updatable["ownerId"] = uid
                updatable["createdAt"] = FieldValue.serverTimestamp()
                ref.set(updatable.filterValues { it != null }).await()
            } else {
                ref.set(updatable.filterValues { it != null }, SetOptions.merge()).await()
            }
        } catch (e: Exception) {
            throw logAndWrapFirestoreError(e, FirestoreOpType.WRITE, path)
        }
    }

    suspend fun saveSubjectsBatch(uid: String, subjects: List<SubjectRecord>) {
        for (subject in subjects) {
            saveSubject(uid, subject)
        }
    }

    suspend fun fetchSubjects(uid: String): List<SubjectRecord> {
        val path = "users/$uid/subjects"
        return try {
            val snap = db.collection("users").document(uid).collection("subjects").get().await()
            snap.documents.mapNotNull { doc ->
                val name = doc.getString("name") ?: return@mapNotNull null
                SubjectRecord(
                    id = doc.getString("id") ?: doc.id,
                    ownerId = doc.getString("ownerId") ?: uid,
                    name = name,
                    colorHex = doc.getString("color") ?: "#0D9488",
                    examDate = doc.getString("examDate"),
                    targetMarks = (doc.getLong("targetMarks") ?: 85L).toInt(),
                    preparationLevel = doc.getString("preparationLevel") ?: "Some done"
                )
            }
        } catch (e: Exception) {
            throw logAndWrapFirestoreError(e, FirestoreOpType.LIST, path)
        }
    }

    suspend fun saveTopic(uid: String, topic: TopicRecord) {
        val path = "users/$uid/topics/${topic.id}"
        try {
            val ref = db.collection("users").document(uid).collection("topics").document(topic.id)
            val existing = ref.get().await()
            val updatable = hashMapOf<String, Any?>(
                "name" to topic.name.take(160),
                "description" to topic.description.take(1000),
                "difficulty" to topic.difficulty,
                "estimatedMinutes" to topic.estimatedMinutes.coerceIn(5, 1200),
                "actualMinutes" to topic.actualMinutes.coerceIn(0, 5000),
                "historicalMarks" to topic.historicalMarks.coerceIn(0, 200),
                "frequencyCount" to topic.frequencyCount.coerceIn(0, 100),
                "totalPapersAnalyzed" to topic.totalPapersAnalyzed.coerceIn(0, 100),
                "status" to topic.status,
                "confidenceRating" to topic.confidenceRating,
                "masteryScore" to topic.masteryScore.coerceIn(0, 100),
                "lastQuizScore" to topic.lastQuizScore,
                "lastWrittenScore" to topic.lastWrittenScore,
                "sm2Interval" to topic.sm2Interval.coerceIn(0, 3650),
                "sm2EaseFactor" to topic.sm2EaseFactor.coerceIn(1.0, 5.0),
                "sm2Repetitions" to topic.sm2Repetitions.coerceIn(0, 500),
                "nextRevisionAt" to topic.nextRevisionAt,
                "lastRevisedAt" to topic.lastRevisedAt,
                "weakConcepts" to topic.weakConcepts.take(20),
                "keyPoints" to topic.keyPoints.take(25),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!existing.exists()) {
                updatable["id"] = topic.id
                updatable["ownerId"] = uid
                updatable["subjectId"] = topic.subjectId
                updatable["subjectName"] = topic.subjectName.take(100)
                updatable["chapterNumber"] = topic.chapterNumber.coerceIn(0, 200)
                updatable["createdAt"] = FieldValue.serverTimestamp()
                ref.set(updatable.filterValues { it != null }).await()
            } else {
                ref.set(updatable.filterValues { it != null }, SetOptions.merge()).await()
            }
        } catch (e: Exception) {
            throw logAndWrapFirestoreError(e, FirestoreOpType.WRITE, path)
        }
    }

    suspend fun saveTopicsBatch(uid: String, topics: List<TopicRecord>) {
        if (topics.isEmpty()) return
        val path = "users/$uid/topics"
        try {
            val col = db.collection("users").document(uid).collection("topics")
            val existingIds = col.get().await().documents.map { it.id }.toSet()
            topics.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { topic ->
                    val ref = col.document(topic.id)
                    val updatable = hashMapOf<String, Any?>(
                        "name" to topic.name.take(160),
                        "description" to topic.description.take(1000),
                        "difficulty" to topic.difficulty,
                        "estimatedMinutes" to topic.estimatedMinutes.coerceIn(5, 1200),
                        "actualMinutes" to topic.actualMinutes.coerceIn(0, 5000),
                        "historicalMarks" to topic.historicalMarks.coerceIn(0, 200),
                        "frequencyCount" to topic.frequencyCount.coerceIn(0, 100),
                        "totalPapersAnalyzed" to topic.totalPapersAnalyzed.coerceIn(0, 100),
                        "status" to topic.status,
                        "confidenceRating" to topic.confidenceRating,
                        "masteryScore" to topic.masteryScore.coerceIn(0, 100),
                        "lastQuizScore" to topic.lastQuizScore,
                        "lastWrittenScore" to topic.lastWrittenScore,
                        "sm2Interval" to topic.sm2Interval.coerceIn(0, 3650),
                        "sm2EaseFactor" to topic.sm2EaseFactor.coerceIn(1.0, 5.0),
                        "sm2Repetitions" to topic.sm2Repetitions.coerceIn(0, 500),
                        "nextRevisionAt" to topic.nextRevisionAt,
                        "lastRevisedAt" to topic.lastRevisedAt,
                        "weakConcepts" to topic.weakConcepts.take(20),
                        "keyPoints" to topic.keyPoints.take(25),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    if (topic.id !in existingIds) {
                        updatable["id"] = topic.id
                        updatable["ownerId"] = uid
                        updatable["subjectId"] = topic.subjectId
                        updatable["subjectName"] = topic.subjectName.take(100)
                        updatable["chapterNumber"] = topic.chapterNumber.coerceIn(0, 200)
                        updatable["createdAt"] = FieldValue.serverTimestamp()
                        batch.set(ref, updatable.filterValues { it != null })
                    } else {
                        batch.set(ref, updatable.filterValues { it != null }, SetOptions.merge())
                    }
                }
                batch.commit().await()
            }
        } catch (e: Exception) {
            throw logAndWrapFirestoreError(e, FirestoreOpType.WRITE, path)
        }
    }

    suspend fun fetchTopics(uid: String): List<TopicRecord> {
        val path = "users/$uid/topics"
        return try {
            val snap = db.collection("users").document(uid).collection("topics")
                .orderBy("chapterNumber", Query.Direction.ASCENDING)
                .get()
                .await()
            snap.documents.mapNotNull { doc ->
                val name = doc.getString("name") ?: return@mapNotNull null
                @Suppress("UNCHECKED_CAST")
                TopicRecord(
                    id = doc.getString("id") ?: doc.id,
                    ownerId = doc.getString("ownerId") ?: uid,
                    subjectId = doc.getString("subjectId") ?: "",
                    subjectName = doc.getString("subjectName") ?: "Physics",
                    chapterNumber = (doc.getLong("chapterNumber") ?: 1L).toInt(),
                    name = name,
                    description = doc.getString("description") ?: "",
                    difficulty = doc.getString("difficulty") ?: "Medium",
                    estimatedMinutes = (doc.getLong("estimatedMinutes") ?: 45L).toInt(),
                    actualMinutes = (doc.getLong("actualMinutes") ?: 0L).toInt(),
                    historicalMarks = (doc.getLong("historicalMarks") ?: 8L).toInt(),
                    frequencyCount = (doc.getLong("frequencyCount") ?: 4L).toInt(),
                    totalPapersAnalyzed = (doc.getLong("totalPapersAnalyzed") ?: 6L).toInt(),
                    status = doc.getString("status") ?: "Not Started",
                    confidenceRating = doc.getLong("confidenceRating")?.toInt(),
                    masteryScore = (doc.getLong("masteryScore") ?: 0L).toInt(),
                    lastQuizScore = doc.getLong("lastQuizScore")?.toInt(),
                    lastWrittenScore = doc.getLong("lastWrittenScore")?.toInt(),
                    sm2Interval = (doc.getLong("sm2Interval") ?: 1L).toInt(),
                    sm2EaseFactor = doc.getDouble("sm2EaseFactor") ?: 2.5,
                    sm2Repetitions = (doc.getLong("sm2Repetitions") ?: 0L).toInt(),
                    nextRevisionAt = doc.getString("nextRevisionAt"),
                    lastRevisedAt = doc.getString("lastRevisedAt"),
                    weakConcepts = (doc.get("weakConcepts") as? List<*>)?.mapNotNull { it as? String } ?: emptyList(),
                    keyPoints = (doc.get("keyPoints") as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
                )
            }
        } catch (e: Exception) {
            throw logAndWrapFirestoreError(e, FirestoreOpType.LIST, path)
        }
    }

    suspend fun saveStudyPlanBatch(uid: String, items: List<StudyPlanItem>) {
        val path = "users/$uid/studyPlan"
        try {
            val col = db.collection("users").document(uid).collection("studyPlan")
            val existing = col.get().await()
            existing.documents.chunked(400).forEach { chunk ->
                val delBatch = db.batch()
                chunk.forEach { delBatch.delete(it.reference) }
                delBatch.commit().await()
            }
            items.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { item ->
                    val data = hashMapOf<String, Any?>(
                        "id" to item.id,
                        "ownerId" to uid,
                        "subjectId" to item.subjectId,
                        "subjectName" to item.subjectName.take(100),
                        "topicId" to item.topicId,
                        "topicName" to item.topicName.take(160),
                        "scheduledDate" to item.scheduledDate,
                        "scheduledTime" to item.scheduledTime,
                        "durationMinutes" to item.durationMinutes.coerceIn(5, 600),
                        "type" to item.type,
                        "status" to item.status,
                        "priorityScore" to item.priorityScore.coerceIn(0, 1000),
                        "reason" to item.reason.take(480),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    batch.set(col.document(item.id), data.filterValues { it != null })
                }
                batch.commit().await()
            }
        } catch (e: Exception) {
            throw logAndWrapFirestoreError(e, FirestoreOpType.WRITE, path)
        }
    }

    suspend fun fetchStudyPlan(uid: String): List<StudyPlanItem> {
        val path = "users/$uid/studyPlan"
        return try {
            val snap = db.collection("users").document(uid).collection("studyPlan")
                .orderBy("scheduledDate", Query.Direction.ASCENDING)
                .get()
                .await()
            snap.documents.mapNotNull { doc ->
                val topicName = doc.getString("topicName") ?: return@mapNotNull null
                StudyPlanItem(
                    id = doc.getString("id") ?: doc.id,
                    ownerId = doc.getString("ownerId") ?: uid,
                    subjectId = doc.getString("subjectId"),
                    subjectName = doc.getString("subjectName") ?: "Physics",
                    topicId = doc.getString("topicId"),
                    topicName = topicName,
                    scheduledDate = doc.getString("scheduledDate") ?: "",
                    scheduledTime = doc.getString("scheduledTime") ?: "6:00 PM",
                    durationMinutes = (doc.getLong("durationMinutes") ?: 45L).toInt(),
                    type = doc.getString("type") ?: "study",
                    status = doc.getString("status") ?: "planned",
                    priorityScore = (doc.getLong("priorityScore") ?: 0L).toInt(),
                    reason = doc.getString("reason") ?: ""
                )
            }
        } catch (e: Exception) {
            throw logAndWrapFirestoreError(e, FirestoreOpType.LIST, path)
        }
    }

    suspend fun saveQuizAttempt(uid: String, attempt: QuizAttemptRecord) {
        val path = "users/$uid/quizAttempts/${attempt.id}"
        try {
            val data = hashMapOf<String, Any?>(
                "id" to attempt.id,
                "ownerId" to uid,
                "title" to attempt.title.take(200),
                "mode" to attempt.mode,
                "subjectName" to attempt.subjectName.take(100),
                "topicId" to attempt.topicId,
                "score" to attempt.score,
                "totalMarks" to attempt.totalMarks.coerceAtLeast(1),
                "percentage" to attempt.percentage.coerceIn(0, 100),
                "correctCount" to attempt.correctCount,
                "incorrectCount" to attempt.incorrectCount,
                "unattemptedCount" to attempt.unattemptedCount,
                "timeTakenSeconds" to attempt.timeTakenSeconds,
                "weakTopics" to attempt.weakTopics.take(20),
                "createdAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(uid).collection("quizAttempts").document(attempt.id)
                .set(data.filterValues { it != null }).await()
        } catch (e: Exception) {
            throw logAndWrapFirestoreError(e, FirestoreOpType.CREATE, path)
        }
    }

    suspend fun fetchQuizAttempts(uid: String): List<QuizAttemptRecord> {
        val path = "users/$uid/quizAttempts"
        return try {
            val snap = db.collection("users").document(uid).collection("quizAttempts")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .get()
                .await()
            snap.documents.mapNotNull { doc ->
                val title = doc.getString("title") ?: return@mapNotNull null
                QuizAttemptRecord(
                    id = doc.getString("id") ?: doc.id,
                    ownerId = doc.getString("ownerId") ?: uid,
                    title = title,
                    mode = doc.getString("mode") ?: "chapter_quiz",
                    subjectName = doc.getString("subjectName") ?: "Physics",
                    topicId = doc.getString("topicId"),
                    score = (doc.getLong("score") ?: 0L).toInt(),
                    totalMarks = (doc.getLong("totalMarks") ?: 10L).toInt(),
                    percentage = (doc.getLong("percentage") ?: 0L).toInt(),
                    correctCount = (doc.getLong("correctCount") ?: 0L).toInt(),
                    incorrectCount = (doc.getLong("incorrectCount") ?: 0L).toInt(),
                    unattemptedCount = (doc.getLong("unattemptedCount") ?: 0L).toInt(),
                    timeTakenSeconds = (doc.getLong("timeTakenSeconds") ?: 0L).toInt(),
                    weakTopics = (doc.get("weakTopics") as? List<*>)?.mapNotNull { it as? String } ?: emptyList(),
                    createdAtIso = doc.getTimestamp("createdAt")?.toDate()?.toString().orEmpty()
                )
            }
        } catch (e: Exception) {
            throw logAndWrapFirestoreError(e, FirestoreOpType.LIST, path)
        }
    }

    suspend fun saveStudySession(uid: String, session: StudySessionRecord) {
        val path = "users/$uid/studySessions/${session.id}"
        try {
            val data = hashMapOf<String, Any?>(
                "id" to session.id,
                "ownerId" to uid,
                "subjectName" to session.subjectName.take(100),
                "topicId" to session.topicId,
                "topicName" to session.topicName.take(160),
                "durationMinutes" to session.durationMinutes.coerceIn(1, 480),
                "mode" to session.mode,
                "createdAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(uid).collection("studySessions").document(session.id)
                .set(data.filterValues { it != null }).await()
        } catch (e: Exception) {
            throw logAndWrapFirestoreError(e, FirestoreOpType.CREATE, path)
        }
    }

    suspend fun fetchStudySessions(uid: String): List<StudySessionRecord> {
        val path = "users/$uid/studySessions"
        return try {
            val snap = db.collection("users").document(uid).collection("studySessions")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .get()
                .await()
            snap.documents.mapNotNull { doc ->
                val topicName = doc.getString("topicName") ?: return@mapNotNull null
                StudySessionRecord(
                    id = doc.getString("id") ?: doc.id,
                    ownerId = doc.getString("ownerId") ?: uid,
                    subjectName = doc.getString("subjectName") ?: "Physics",
                    topicId = doc.getString("topicId"),
                    topicName = topicName,
                    durationMinutes = (doc.getLong("durationMinutes") ?: 25L).toInt(),
                    mode = doc.getString("mode") ?: "pomodoro",
                    createdAtIso = doc.getTimestamp("createdAt")?.toDate()?.toString().orEmpty()
                )
            }
        } catch (e: Exception) {
            throw logAndWrapFirestoreError(e, FirestoreOpType.LIST, path)
        }
    }

    suspend fun saveAiTutorSession(uid: String, session: AiTutorSessionRecord) {
        val path = "users/$uid/aiTutorSessions/${session.id}"
        try {
            val data = hashMapOf<String, Any?>(
                "id" to session.id,
                "ownerId" to uid,
                "subjectName" to session.subjectName.take(100),
                "chapterName" to session.chapterName.take(160),
                "questionType" to session.questionType,
                "extractedQuestion" to session.extractedQuestion.take(3000),
                "conceptRequired" to session.conceptRequired.take(2500),
                "steps" to session.steps.take(20),
                "finalAnswer" to session.finalAnswer.take(1500),
                "commonMistakes" to session.commonMistakes.take(15),
                "similarQuestion" to session.similarQuestion?.let { gson.toJson(it).take(1500) },
                "createdAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(uid).collection("aiTutorSessions").document(session.id)
                .set(data.filterValues { it != null }).await()
        } catch (e: Exception) {
            throw logAndWrapFirestoreError(e, FirestoreOpType.CREATE, path)
        }
    }

    suspend fun fetchAiTutorSessions(uid: String): List<AiTutorSessionRecord> {
        val path = "users/$uid/aiTutorSessions"
        return try {
            val snap = db.collection("users").document(uid).collection("aiTutorSessions")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .get()
                .await()
            snap.documents.mapNotNull { doc ->
                val extracted = doc.getString("extractedQuestion") ?: return@mapNotNull null
                val similarJson = doc.getString("similarQuestion")
                val similar = similarJson?.let { runCatching { gson.fromJson(it, SimilarQuestionDto::class.java) }.getOrNull() }
                AiTutorSessionRecord(
                    id = doc.getString("id") ?: doc.id,
                    ownerId = doc.getString("ownerId") ?: uid,
                    subjectName = doc.getString("subjectName") ?: "Physics",
                    chapterName = doc.getString("chapterName") ?: "",
                    questionType = doc.getString("questionType") ?: "Numerical",
                    extractedQuestion = extracted,
                    conceptRequired = doc.getString("conceptRequired") ?: "",
                    steps = (doc.get("steps") as? List<*>)?.mapNotNull { it as? String } ?: emptyList(),
                    finalAnswer = doc.getString("finalAnswer") ?: "",
                    commonMistakes = (doc.get("commonMistakes") as? List<*>)?.mapNotNull { it as? String } ?: emptyList(),
                    similarQuestion = similar,
                    createdAtIso = doc.getTimestamp("createdAt")?.toDate()?.toString().orEmpty()
                )
            }
        } catch (e: Exception) {
            throw logAndWrapFirestoreError(e, FirestoreOpType.LIST, path)
        }
    }

    suspend fun saveAnswerEvaluation(uid: String, eval: AnswerEvaluationRecord) {
        val path = "users/$uid/answerEvaluations/${eval.id}"
        try {
            val data = hashMapOf<String, Any?>(
                "id" to eval.id,
                "ownerId" to uid,
                "examType" to eval.examType,
                "board" to eval.board,
                "subjectName" to eval.subjectName,
                "chapterName" to eval.chapterName,
                "questionText" to eval.questionText.take(1500),
                "extractedHandwriting" to eval.extractedHandwriting.take(6000),
                "totalMarks" to eval.totalMarks.coerceIn(1, 100),
                "estimatedMarks" to eval.estimatedMarks.coerceIn(0.0, 100.0),
                "rubricBreakdown" to eval.rubricBreakdown.take(20).map {
                    mapOf(
                        "criterion" to it.criterion,
                        "maxMarks" to it.maxMarks,
                        "awardedMarks" to it.awardedMarks,
                        "comment" to it.comment
                    )
                },
                "correctPoints" to eval.correctPoints.take(20),
                "missedPoints" to eval.missedPoints.take(20),
                "incorrectPoints" to eval.incorrectPoints.take(20),
                "examinerExpectations" to eval.examinerExpectations.take(2000),
                "improvementTips" to eval.improvementTips.take(20),
                "modelAnswer" to eval.modelAnswer.take(4000),
                "createdAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(uid).collection("answerEvaluations").document(eval.id)
                .set(data.filterValues { it != null }).await()
        } catch (e: Exception) {
            throw logAndWrapFirestoreError(e, FirestoreOpType.CREATE, path)
        }
    }

    suspend fun fetchAnswerEvaluations(uid: String): List<AnswerEvaluationRecord> {
        val path = "users/$uid/answerEvaluations"
        return try {
            val snap = db.collection("users").document(uid).collection("answerEvaluations")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .get()
                .await()
            snap.documents.mapNotNull { doc ->
                val qText = doc.getString("questionText") ?: return@mapNotNull null
                val rawRubric = doc.get("rubricBreakdown") as? List<*> ?: emptyList<Any>()
                val rubric = rawRubric.mapNotNull { item ->
                    val m = item as? Map<*, *> ?: return@mapNotNull null
                    RubricCriterion(
                        criterion = m["criterion"] as? String ?: "",
                        maxMarks = (m["maxMarks"] as? Number)?.toDouble() ?: 0.0,
                        awardedMarks = (m["awardedMarks"] as? Number)?.toDouble() ?: 0.0,
                        comment = m["comment"] as? String ?: ""
                    )
                }
                AnswerEvaluationRecord(
                    id = doc.getString("id") ?: doc.id,
                    ownerId = doc.getString("ownerId") ?: uid,
                    examType = doc.getString("examType") ?: "Board Exam",
                    board = doc.getString("board") ?: "BISE Lahore",
                    subjectName = doc.getString("subjectName") ?: "Physics",
                    chapterName = doc.getString("chapterName") ?: "",
                    questionText = qText,
                    extractedHandwriting = doc.getString("extractedHandwriting") ?: "",
                    totalMarks = (doc.getLong("totalMarks") ?: 5L).toInt(),
                    estimatedMarks = doc.getDouble("estimatedMarks") ?: 0.0,
                    rubricBreakdown = rubric,
                    correctPoints = (doc.get("correctPoints") as? List<*>)?.mapNotNull { it as? String } ?: emptyList(),
                    missedPoints = (doc.get("missedPoints") as? List<*>)?.mapNotNull { it as? String } ?: emptyList(),
                    incorrectPoints = (doc.get("incorrectPoints") as? List<*>)?.mapNotNull { it as? String } ?: emptyList(),
                    examinerExpectations = doc.getString("examinerExpectations") ?: "",
                    improvementTips = (doc.get("improvementTips") as? List<*>)?.mapNotNull { it as? String } ?: emptyList(),
                    modelAnswer = doc.getString("modelAnswer") ?: "",
                    createdAtIso = doc.getTimestamp("createdAt")?.toDate()?.toString().orEmpty()
                )
            }
        } catch (e: Exception) {
            throw logAndWrapFirestoreError(e, FirestoreOpType.LIST, path)
        }
    }

    suspend fun savePastPaper(uid: String, paper: PastPaperRecord) {
        val path = "users/$uid/pastPapers/${paper.id}"
        try {
            val data = hashMapOf<String, Any?>(
                "id" to paper.id,
                "ownerId" to uid,
                "board" to paper.board.take(100),
                "examType" to paper.examType.take(80),
                "subjectName" to paper.subjectName.take(100),
                "year" to paper.year.coerceIn(2000, 2035),
                "paperType" to if (paper.paperType in listOf("Annual", "Supplementary", "Entry Test")) paper.paperType else "Annual",
                "title" to paper.title.take(200),
                "totalMarks" to paper.totalMarks.coerceIn(1, 500),
                "questionsCount" to paper.questionsCount.coerceIn(0, 300),
                "extractedQuestions" to paper.extractedQuestions.take(120).map {
                    mapOf(
                        "type" to it.type,
                        "questionText" to it.questionText,
                        "chapterOrTopic" to it.chapterOrTopic,
                        "marks" to it.marks,
                        "options" to it.options,
                        "modelAnswer" to it.modelAnswer
                    )
                },
                "topicCounts" to paper.topicCounts,
                "status" to paper.status.take(40),
                "createdAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(uid).collection("pastPapers").document(paper.id)
                .set(data.filterValues { it != null }).await()
        } catch (e: Exception) {
            throw logAndWrapFirestoreError(e, FirestoreOpType.CREATE, path)
        }
    }

    suspend fun fetchPastPapers(uid: String): List<PastPaperRecord> {
        val path = "users/$uid/pastPapers"
        return try {
            val snap = db.collection("users").document(uid).collection("pastPapers")
                .orderBy("year", Query.Direction.DESCENDING)
                .get()
                .await()
            snap.documents.mapNotNull { doc ->
                val title = doc.getString("title") ?: return@mapNotNull null
                val rawQs = doc.get("extractedQuestions") as? List<*> ?: emptyList<Any>()
                val extracted = rawQs.mapNotNull { item ->
                    val m = item as? Map<*, *> ?: return@mapNotNull null
                    ExtractedPaperQuestion(
                        type = m["type"] as? String ?: "MCQ",
                        questionText = m["questionText"] as? String ?: "",
                        chapterOrTopic = m["chapterOrTopic"] as? String ?: "",
                        marks = (m["marks"] as? Number)?.toInt() ?: 1,
                        options = (m["options"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList(),
                        modelAnswer = m["modelAnswer"] as? String ?: ""
                    )
                }
                val rawCounts = doc.get("topicCounts") as? Map<*, *> ?: emptyMap<Any, Any>()
                val topicCounts = rawCounts.entries.mapNotNull { (k, v) ->
                    val key = k as? String ?: return@mapNotNull null
                    val num = (v as? Number)?.toInt() ?: return@mapNotNull null
                    key to num
                }.toMap()
                PastPaperRecord(
                    id = doc.getString("id") ?: doc.id,
                    ownerId = doc.getString("ownerId") ?: uid,
                    board = doc.getString("board") ?: "Punjab (BISE Lahore)",
                    examType = doc.getString("examType") ?: "Part 2 (Class 12)",
                    subjectName = doc.getString("subjectName") ?: "Physics",
                    year = (doc.getLong("year") ?: 2024L).toInt(),
                    paperType = doc.getString("paperType") ?: "Annual",
                    title = title,
                    totalMarks = (doc.getLong("totalMarks") ?: 50L).toInt(),
                    questionsCount = (doc.getLong("questionsCount") ?: 34L).toInt(),
                    extractedQuestions = extracted,
                    topicCounts = topicCounts,
                    status = doc.getString("status") ?: "Not attempted"
                )
            }
        } catch (e: Exception) {
            throw logAndWrapFirestoreError(e, FirestoreOpType.LIST, path)
        }
    }

    suspend fun saveNotification(uid: String, notif: NotificationRecord) {
        val path = "users/$uid/notifications/${notif.id}"
        try {
            val ref = db.collection("users").document(uid).collection("notifications").document(notif.id)
            val existing = ref.get().await()
            if (existing.exists()) {
                ref.update("read", notif.read).await()
            } else {
                val allowedCategory = if (notif.category in listOf("lesson", "test", "revision", "recall", "challenge", "community", "progress")) {
                    notif.category
                } else "lesson"
                val data = hashMapOf<String, Any?>(
                    "id" to notif.id,
                    "ownerId" to uid,
                    "category" to allowedCategory,
                    "title" to notif.title.take(200),
                    "body" to notif.body.take(600),
                    "actionRoute" to notif.actionRoute?.take(120),
                    "read" to notif.read,
                    "createdAt" to FieldValue.serverTimestamp()
                )
                ref.set(data.filterValues { it != null }).await()
            }
        } catch (e: Exception) {
            throw logAndWrapFirestoreError(e, FirestoreOpType.WRITE, path)
        }
    }

    suspend fun saveNotificationsBatch(uid: String, notifications: List<NotificationRecord>) {
        for (notif in notifications) {
            saveNotification(uid, notif)
        }
    }

    suspend fun fetchNotifications(uid: String): List<NotificationRecord> {
        val path = "users/$uid/notifications"
        return try {
            val snap = db.collection("users").document(uid).collection("notifications")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .get()
                .await()
            snap.documents.mapNotNull { doc ->
                val title = doc.getString("title") ?: return@mapNotNull null
                NotificationRecord(
                    id = doc.getString("id") ?: doc.id,
                    ownerId = doc.getString("ownerId") ?: uid,
                    category = doc.getString("category") ?: "lesson",
                    title = title,
                    body = doc.getString("body") ?: "",
                    actionRoute = doc.getString("actionRoute"),
                    read = doc.getBoolean("read") ?: false,
                    createdAtLabel = "Synced"
                )
            }
        } catch (e: Exception) {
            throw logAndWrapFirestoreError(e, FirestoreOpType.LIST, path)
        }
    }

    suspend fun markNotificationRead(uid: String, notifId: String, read: Boolean = true) {
        val path = "users/$uid/notifications/$notifId"
        try {
            db.collection("users").document(uid).collection("notifications").document(notifId)
                .update("read", read).await()
        } catch (e: Exception) {
            throw logAndWrapFirestoreError(e, FirestoreOpType.UPDATE, path)
        }
    }

    suspend fun markAllNotificationsRead(uid: String, notifIds: List<String>) {
        if (notifIds.isEmpty()) return
        val path = "users/$uid/notifications"
        try {
            val col = db.collection("users").document(uid).collection("notifications")
            notifIds.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { id -> batch.update(col.document(id), "read", true) }
                batch.commit().await()
            }
        } catch (e: Exception) {
            throw logAndWrapFirestoreError(e, FirestoreOpType.UPDATE, path)
        }
    }

    suspend fun deleteNotification(uid: String, notifId: String) {
        val path = "users/$uid/notifications/$notifId"
        try {
            db.collection("users").document(uid).collection("notifications").document(notifId)
                .delete().await()
        } catch (e: Exception) {
            throw logAndWrapFirestoreError(e, FirestoreOpType.DELETE, path)
        }
    }

    suspend fun resetUserProgress(uid: String, resetTopics: List<TopicRecord>) {
        val path = "users/$uid"
        try {
            for (sub in listOf("quizAttempts", "studySessions")) {
                val snap = db.collection("users").document(uid).collection(sub).get().await()
                snap.documents.chunked(400).forEach { chunk ->
                    val batch = db.batch()
                    chunk.forEach { batch.delete(it.reference) }
                    batch.commit().await()
                }
            }
            val topicsCol = db.collection("users").document(uid).collection("topics")
            resetTopics.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { t ->
                    batch.update(
                        topicsCol.document(t.id),
                        mapOf(
                            "status" to t.status,
                            "masteryScore" to 0,
                            "lastQuizScore" to FieldValue.delete(),
                            "lastWrittenScore" to FieldValue.delete(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                batch.commit().await()
            }
        } catch (e: Exception) {
            throw logAndWrapFirestoreError(e, FirestoreOpType.WRITE, path)
        }
    }

    suspend fun createSharedAccess(access: SharedAccessRecord) {
        val path = "sharedAccess/${access.id}"
        try {
            val data = hashMapOf<String, Any?>(
                "id" to access.id,
                "studentId" to access.studentId,
                "studentName" to access.studentName,
                "viewerEmail" to access.viewerEmail,
                "viewerRole" to access.viewerRole,
                "shareScores" to access.shareScores,
                "shareStudyHours" to access.shareStudyHours,
                "shareWeakTopics" to access.shareWeakTopics,
                "shareSchedule" to access.shareSchedule,
                "active" to access.active,
                "snapshot" to mapOf(
                    "board" to access.snapshot.board,
                    "classLevel" to access.snapshot.classLevel,
                    "examDate" to access.snapshot.examDate,
                    "syllabusCoveredPct" to access.snapshot.syllabusCoveredPct,
                    "studyStreak" to access.snapshot.studyStreak,
                    "totalHoursThisWeek" to access.snapshot.totalHoursThisWeek,
                    "averageQuizScore" to access.snapshot.averageQuizScore,
                    "averageWrittenScore" to access.snapshot.averageWrittenScore,
                    "weakTopics" to access.snapshot.weakTopics,
                    "upcomingSessions" to access.snapshot.upcomingSessions,
                    "updatedLabel" to access.snapshot.updatedLabel
                ),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("sharedAccess").document(access.id).set(data).await()
        } catch (e: Exception) {
            throw logAndWrapFirestoreError(e, FirestoreOpType.CREATE, path)
        }
    }

    suspend fun fetchOutgoingSharedAccess(studentId: String): List<SharedAccessRecord> {
        val path = "sharedAccess"
        return try {
            val snap = db.collection("sharedAccess")
                .whereEqualTo("studentId", studentId)
                .get()
                .await()
            snap.documents.mapNotNull { parseSharedAccessDoc(it) }
        } catch (e: Exception) {
            throw logAndWrapFirestoreError(e, FirestoreOpType.LIST, path)
        }
    }

    suspend fun fetchIncomingSharedPortals(viewerEmail: String): List<SharedAccessRecord> {
        val cleanEmail = viewerEmail.trim()
        if (cleanEmail.isBlank()) return emptyList()
        val path = "sharedAccess"
        return try {
            val snap = db.collection("sharedAccess")
                .whereEqualTo("viewerEmail", cleanEmail)
                .whereEqualTo("active", true)
                .get()
                .await()
            snap.documents.mapNotNull { parseSharedAccessDoc(it) }
        } catch (e: Exception) {
            throw logAndWrapFirestoreError(e, FirestoreOpType.LIST, path)
        }
    }

    private fun parseSharedAccessDoc(doc: com.google.firebase.firestore.DocumentSnapshot): SharedAccessRecord? {
        val viewerEmail = doc.getString("viewerEmail") ?: return null
        val snapMap = doc.get("snapshot") as? Map<*, *>
        val snapshot = if (snapMap != null) {
            SharedPortalSnapshot(
                board = snapMap["board"] as? String ?: "Punjab (BISE Lahore)",
                classLevel = snapMap["classLevel"] as? String ?: "Part 2 (Class 12)",
                examDate = snapMap["examDate"] as? String ?: "",
                syllabusCoveredPct = (snapMap["syllabusCoveredPct"] as? Number)?.toInt() ?: 0,
                studyStreak = (snapMap["studyStreak"] as? Number)?.toInt() ?: 0,
                totalHoursThisWeek = (snapMap["totalHoursThisWeek"] as? Number)?.toDouble() ?: 0.0,
                averageQuizScore = (snapMap["averageQuizScore"] as? Number)?.toInt() ?: 0,
                averageWrittenScore = (snapMap["averageWrittenScore"] as? Number)?.toInt() ?: 0,
                weakTopics = (snapMap["weakTopics"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList(),
                upcomingSessions = (snapMap["upcomingSessions"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList(),
                updatedLabel = snapMap["updatedLabel"] as? String ?: "Synced"
            )
        } else SharedPortalSnapshot()
        return SharedAccessRecord(
            id = doc.getString("id") ?: doc.id,
            studentId = doc.getString("studentId") ?: "",
            studentName = doc.getString("studentName") ?: "Student",
            viewerEmail = viewerEmail,
            viewerRole = doc.getString("viewerRole") ?: "parent",
            shareScores = doc.getBoolean("shareScores") ?: true,
            shareStudyHours = doc.getBoolean("shareStudyHours") ?: true,
            shareWeakTopics = doc.getBoolean("shareWeakTopics") ?: true,
            shareSchedule = doc.getBoolean("shareSchedule") ?: false,
            active = doc.getBoolean("active") ?: true,
            snapshot = snapshot
        )
    }

    suspend fun revokeSharedAccess(shareId: String) {
        val path = "sharedAccess/$shareId"
        try {
            db.collection("sharedAccess").document(shareId).delete().await()
        } catch (e: Exception) {
            throw logAndWrapFirestoreError(e, FirestoreOpType.DELETE, path)
        }
    }

    suspend fun ensureInviteCode(uid: String, ownerName: String): String {
        val path = "inviteCodes"
        return try {
            val existing = db.collection("inviteCodes")
                .whereEqualTo("ownerId", uid)
                .get()
                .await()
            val activeDoc = existing.documents.firstOrNull { it.getBoolean("active") != false }
            if (activeDoc != null) {
                return activeDoc.id
            }
            val sanitizedUid = uid.replace(Regex("[^a-zA-Z0-9]"), "").take(6).uppercase().ifEmpty { "USER" }
            val code = "EXAM-$sanitizedUid"
            val data = hashMapOf<String, Any?>(
                "id" to code,
                "ownerId" to uid,
                "ownerName" to ownerName.take(100).ifBlank { "Student" },
                "active" to true,
                "createdAt" to FieldValue.serverTimestamp()
            )
            db.collection("inviteCodes").document(code).set(data).await()
            code
        } catch (e: Exception) {
            throw logAndWrapFirestoreError(e, FirestoreOpType.WRITE, path)
        }
    }

    suspend fun lookupInviteCode(code: String): Pair<String, String>? {
        val clean = code.trim().uppercase()
        if (!clean.matches(Regex("^[a-zA-Z0-9_\\-]+$"))) return null
        val path = "inviteCodes/$clean"
        return try {
            val snap = db.collection("inviteCodes").document(clean).get().await()
            if (!snap.exists() || snap.getBoolean("active") != true) return null
            val ownerId = snap.getString("ownerId") ?: return null
            val ownerName = snap.getString("ownerName") ?: "Study Partner"
            ownerId to ownerName
        } catch (e: Exception) {
            throw logAndWrapFirestoreError(e, FirestoreOpType.GET, path)
        }
    }

    suspend fun createFriendRequest(req: FriendRequestRecord) {
        val path = "friendRequests/${req.id}"
        try {
            val data = hashMapOf<String, Any?>(
                "id" to req.id,
                "fromUid" to req.fromUid,
                "fromName" to req.fromName.take(100).ifBlank { "Student" },
                "toUid" to req.toUid,
                "toName" to req.toName.take(100).ifBlank { "Study Partner" },
                "status" to "pending",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("friendRequests").document(req.id).set(data).await()
        } catch (e: Exception) {
            throw logAndWrapFirestoreError(e, FirestoreOpType.CREATE, path)
        }
    }

    suspend fun fetchFriendRequests(uid: String): List<FriendRequestRecord> {
        val path = "friendRequests"
        return try {
            val sent = db.collection("friendRequests").whereEqualTo("fromUid", uid).get().await().documents
            val received = db.collection("friendRequests").whereEqualTo("toUid", uid).get().await().documents
            (sent + received)
                .distinctBy { it.id }
                .mapNotNull { doc ->
                    val fromUid = doc.getString("fromUid") ?: return@mapNotNull null
                    val toUid = doc.getString("toUid") ?: return@mapNotNull null
                    FriendRequestRecord(
                        id = doc.getString("id") ?: doc.id,
                        fromUid = fromUid,
                        fromName = doc.getString("fromName") ?: "Student",
                        toUid = toUid,
                        toName = doc.getString("toName") ?: "Study Partner",
                        status = doc.getString("status") ?: "pending"
                    )
                }
        } catch (e: Exception) {
            throw logAndWrapFirestoreError(e, FirestoreOpType.LIST, path)
        }
    }

    suspend fun respondToFriendRequest(reqId: String, status: String) {
        val path = "friendRequests/$reqId"
        try {
            db.collection("friendRequests").document(reqId)
                .update(
                    mapOf(
                        "status" to status,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
        } catch (e: Exception) {
            throw logAndWrapFirestoreError(e, FirestoreOpType.UPDATE, path)
        }
    }

    suspend fun createChallenge(challenge: ChallengeRecord) {
        val path = "challenges/${challenge.id}"
        try {
            val data = hashMapOf<String, Any?>(
                "id" to challenge.id,
                "creatorId" to challenge.creatorId,
                "creatorName" to challenge.creatorName.take(100).ifBlank { "Student" },
                "opponentId" to challenge.opponentId,
                "opponentName" to challenge.opponentName.take(100).ifBlank { "Study Partner" },
                "subjectName" to challenge.subjectName.take(100),
                "topicName" to challenge.topicName.take(160),
                "questions" to challenge.questions.take(30).map {
                    mapOf(
                        "question" to it.question,
                        "options" to it.options,
                        "correctIndex" to it.correctIndex,
                        "explanation" to it.explanation
                    )
                },
                "creatorCompleted" to false,
                "opponentCompleted" to false,
                "status" to "pending",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("challenges").document(challenge.id).set(data).await()
        } catch (e: Exception) {
            throw logAndWrapFirestoreError(e, FirestoreOpType.CREATE, path)
        }
    }

    suspend fun fetchChallenges(uid: String): List<ChallengeRecord> {
        val path = "challenges"
        return try {
            val created = db.collection("challenges").whereEqualTo("creatorId", uid).get().await().documents
            val invited = db.collection("challenges").whereEqualTo("opponentId", uid).get().await().documents
            (created + invited)
                .distinctBy { it.id }
                .mapNotNull { doc ->
                    val creatorId = doc.getString("creatorId") ?: return@mapNotNull null
                    val opponentId = doc.getString("opponentId") ?: return@mapNotNull null
                    val rawQs = doc.get("questions") as? List<*> ?: emptyList<Any>()
                    val questions = rawQs.mapNotNull { item ->
                        val m = item as? Map<*, *> ?: return@mapNotNull null
                        ChallengeQuestion(
                            question = m["question"] as? String ?: "",
                            options = (m["options"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList(),
                            correctIndex = (m["correctIndex"] as? Number)?.toInt() ?: 0,
                            explanation = m["explanation"] as? String ?: ""
                        )
                    }
                    ChallengeRecord(
                        id = doc.getString("id") ?: doc.id,
                        creatorId = creatorId,
                        creatorName = doc.getString("creatorName") ?: "Student",
                        opponentId = opponentId,
                        opponentName = doc.getString("opponentName") ?: "Partner",
                        subjectName = doc.getString("subjectName") ?: "Physics",
                        topicName = doc.getString("topicName") ?: "Current Electricity",
                        questions = questions,
                        creatorScore = doc.getLong("creatorScore")?.toInt(),
                        creatorTimeSeconds = doc.getLong("creatorTimeSeconds")?.toInt(),
                        creatorCompleted = doc.getBoolean("creatorCompleted") ?: false,
                        opponentScore = doc.getLong("opponentScore")?.toInt(),
                        opponentTimeSeconds = doc.getLong("opponentTimeSeconds")?.toInt(),
                        opponentCompleted = doc.getBoolean("opponentCompleted") ?: false,
                        status = doc.getString("status") ?: "pending"
                    )
                }
        } catch (e: Exception) {
            throw logAndWrapFirestoreError(e, FirestoreOpType.LIST, path)
        }
    }

    suspend fun updateChallengeAttempt(
        challengeId: String,
        isCreator: Boolean,
        scorePct: Int,
        timeSeconds: Int,
        otherSideCompleted: Boolean
    ) {
        val path = "challenges/$challengeId"
        try {
            val nextStatus = if (otherSideCompleted) "completed" else "active"
            val updates = if (isCreator) {
                mapOf(
                    "creatorScore" to scorePct.coerceIn(0, 100),
                    "creatorTimeSeconds" to timeSeconds.coerceIn(0, 7200),
                    "creatorCompleted" to true,
                    "status" to nextStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            } else {
                mapOf(
                    "opponentScore" to scorePct.coerceIn(0, 100),
                    "opponentTimeSeconds" to timeSeconds.coerceIn(0, 7200),
                    "opponentCompleted" to true,
                    "status" to nextStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            }
            db.collection("challenges").document(challengeId).update(updates).await()
        } catch (e: Exception) {
            throw logAndWrapFirestoreError(e, FirestoreOpType.UPDATE, path)
        }
    }

    suspend fun createCommunityQuestion(q: CommunityQuestionRecord) {
        val path = "communityQuestions/${q.id}"
        try {
            val data = hashMapOf<String, Any?>(
                "id" to q.id,
                "authorId" to q.authorId,
                "authorName" to q.authorName.take(100).ifBlank { "Student" },
                "subjectName" to q.subjectName.take(100),
                "chapterName" to q.chapterName.take(160),
                "topicName" to q.topicName.take(160),
                "title" to q.title.take(240),
                "body" to q.body.take(3000),
                "status" to "open",
                "answerCount" to 0,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("communityQuestions").document(q.id).set(data).await()
        } catch (e: Exception) {
            throw logAndWrapFirestoreError(e, FirestoreOpType.CREATE, path)
        }
    }

    suspend fun fetchCommunityQuestions(): List<CommunityQuestionRecord> {
        val path = "communityQuestions"
        return try {
            val snap = db.collection("communityQuestions")
                .whereIn("status", listOf("open", "answered", "flagged"))
                .limit(50)
                .get()
                .await()
            snap.documents.mapNotNull { doc ->
                val title = doc.getString("title") ?: return@mapNotNull null
                CommunityQuestionRecord(
                    id = doc.getString("id") ?: doc.id,
                    authorId = doc.getString("authorId") ?: "",
                    authorName = doc.getString("authorName") ?: "Student",
                    subjectName = doc.getString("subjectName") ?: "Physics",
                    chapterName = doc.getString("chapterName") ?: "",
                    topicName = doc.getString("topicName") ?: "",
                    title = title,
                    body = doc.getString("body") ?: "",
                    status = doc.getString("status") ?: "open",
                    answerCount = (doc.getLong("answerCount") ?: 0L).toInt()
                )
            }
        } catch (e: Exception) {
            throw logAndWrapFirestoreError(e, FirestoreOpType.LIST, path)
        }
    }

    suspend fun fetchCommunityAnswers(questionId: String): List<CommunityAnswerRecord> {
        val path = "communityQuestions/$questionId/answers"
        return try {
            val snap = db.collection("communityQuestions").document(questionId)
                .collection("answers")
                .whereEqualTo("questionId", questionId)
                .get()
                .await()
            snap.documents.mapNotNull { doc ->
                val body = doc.getString("body") ?: return@mapNotNull null
                CommunityAnswerRecord(
                    id = doc.getString("id") ?: doc.id,
                    questionId = doc.getString("questionId") ?: questionId,
                    authorId = doc.getString("authorId") ?: "",
                    authorName = doc.getString("authorName") ?: "Student",
                    body = body,
                    verificationLabel = doc.getString("verificationLabel") ?: "Student Answer - Not Checked"
                )
            }
        } catch (e: Exception) {
            throw logAndWrapFirestoreError(e, FirestoreOpType.LIST, path)
        }
    }

    suspend fun createCommunityAnswer(questionId: String, ans: CommunityAnswerRecord) {
        val path = "communityQuestions/$questionId/answers/${ans.id}"
        try {
            val allowedBadge = if (ans.verificationLabel == "AI Suggested Answer - Not Verified") {
                "AI Suggested Answer - Not Verified"
            } else {
                "Student Answer - Not Checked"
            }
            val qRef = db.collection("communityQuestions").document(questionId)
            val qSnap = qRef.get().await()
            val currentCount = (qSnap.getLong("answerCount") ?: 0L).toInt()
            val data = hashMapOf<String, Any?>(
                "id" to ans.id,
                "questionId" to questionId,
                "authorId" to ans.authorId,
                "authorName" to ans.authorName.take(100).ifBlank { "Student" },
                "body" to ans.body.take(3000),
                "verificationLabel" to allowedBadge,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            qRef.collection("answers").document(ans.id).set(data).await()
            qRef.update(
                mapOf(
                    "answerCount" to currentCount + 1,
                    "status" to "answered",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (e: Exception) {
            throw logAndWrapFirestoreError(e, FirestoreOpType.CREATE, path)
        }
    }

    suspend fun verifyCommunityAnswer(questionId: String, answerId: String, badge: String) {
        val path = "communityQuestions/$questionId/answers/$answerId"
        try {
            db.collection("communityQuestions").document(questionId)
                .collection("answers").document(answerId)
                .update(
                    mapOf(
                        "verificationLabel" to badge,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
        } catch (e: Exception) {
            throw logAndWrapFirestoreError(e, FirestoreOpType.UPDATE, path)
        }
    }

    suspend fun createModerationReport(report: ModerationReportRecord) {
        val path = "reports/${report.id}"
        try {
            val allowedTarget = if (report.targetType in listOf("question", "answer", "user", "paper")) {
                report.targetType
            } else "paper"
            val data = hashMapOf<String, Any?>(
                "id" to report.id,
                "reporterId" to report.reporterId,
                "targetType" to allowedTarget,
                "targetId" to report.targetId.take(128).ifBlank { "app_issue" },
                "reason" to report.reason.take(500).padEnd(3, '.'),
                "status" to "open",
                "createdAt" to FieldValue.serverTimestamp()
            )
            db.collection("reports").document(report.id).set(data).await()
        } catch (e: Exception) {
            throw logAndWrapFirestoreError(e, FirestoreOpType.CREATE, path)
        }
    }

    suspend fun fetchModerationReports(): List<ModerationReportRecord> {
        val path = "reports"
        return try {
            val snap = db.collection("reports")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(50)
                .get()
                .await()
            snap.documents.mapNotNull { doc ->
                val reason = doc.getString("reason") ?: return@mapNotNull null
                ModerationReportRecord(
                    id = doc.getString("id") ?: doc.id,
                    reporterId = doc.getString("reporterId") ?: "",
                    targetType = doc.getString("targetType") ?: "paper",
                    targetId = doc.getString("targetId") ?: "",
                    reason = reason,
                    status = doc.getString("status") ?: "open"
                )
            }
        } catch (e: Exception) {
            throw logAndWrapFirestoreError(e, FirestoreOpType.LIST, path)
        }
    }

    suspend fun deleteAllUserData(uid: String) {
        val subCollections = listOf(
            "subjects", "topics", "studyPlan", "studySessions",
            "quizAttempts", "answerEvaluations", "aiTutorSessions", "pastPapers", "notifications"
        )
        for (sub in subCollections) {
            val snap = db.collection("users").document(uid).collection(sub).get().await()
            snap.documents.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { batch.delete(it.reference) }
                batch.commit().await()
            }
        }
        db.collection("users").document(uid).delete().await()
    }
}
