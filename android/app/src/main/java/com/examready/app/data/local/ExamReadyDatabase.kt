package com.examready.app.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "subjects")
data class SubjectEntity(
    @PrimaryKey val id: String,
    val ownerId: String,
    val name: String,
    val colorHex: String,
    val examDate: String?,
    val targetMarks: Int,
    val preparationLevel: String
)

@Entity(tableName = "topics")
data class TopicEntity(
    @PrimaryKey val id: String,
    val ownerId: String,
    val subjectId: String,
    val subjectName: String,
    val chapterNumber: Int,
    val name: String,
    val description: String,
    val difficulty: String,
    val estimatedMinutes: Int,
    val actualMinutes: Int,
    val historicalMarks: Int,
    val frequencyCount: Int,
    val totalPapersAnalyzed: Int,
    val status: String,
    val confidenceRating: Int?,
    val masteryScore: Int,
    val lastQuizScore: Int?,
    val lastWrittenScore: Int?,
    val sm2Interval: Int,
    val sm2EaseFactor: Double,
    val sm2Repetitions: Int,
    val nextRevisionAt: String?,
    val lastRevisedAt: String?,
    val weakConceptsJson: String,
    val keyPointsJson: String
)

@Entity(tableName = "study_plan_items")
data class StudyPlanEntity(
    @PrimaryKey val id: String,
    val ownerId: String,
    val subjectId: String?,
    val subjectName: String,
    val topicId: String?,
    val topicName: String,
    val scheduledDate: String,
    val scheduledTime: String,
    val durationMinutes: Int,
    val type: String,
    val status: String,
    val priorityScore: Int,
    val reason: String
)

@Entity(tableName = "exam_drafts")
data class ExamDraftEntity(
    @PrimaryKey val draftId: String,
    val ownerId: String,
    val configTitle: String,
    val subjectName: String,
    val remainingSeconds: Int,
    val currentQuestionIndex: Int,
    val mcqAnswersJson: String,
    val textAnswersJson: String,
    val flaggedIdsJson: String,
    val savedAtMillis: Long,
    val isPaused: Boolean
)

@Entity(tableName = "notifications")
data class NotificationEntity(
    @PrimaryKey val id: String,
    val ownerId: String,
    val category: String,
    val title: String,
    val body: String,
    val actionRoute: String?,
    val read: Boolean,
    val snoozedUntilIso: String?,
    val createdAtLabel: String
)

@Entity(tableName = "paper_bundles")
data class PaperBundleEntity(
    @PrimaryKey val id: String,
    val ownerId: String,
    val board: String,
    val examType: String,
    val subjectName: String,
    val year: Int,
    val paperType: String,
    val title: String,
    val totalMarks: Int,
    val questionsCount: Int,
    val extractedQuestionsJson: String,
    val topicCountsJson: String,
    val status: String
)

@Entity(tableName = "quiz_attempts")
data class QuizAttemptEntity(
    @PrimaryKey val id: String,
    val ownerId: String,
    val title: String,
    val mode: String,
    val subjectName: String,
    val topicId: String?,
    val score: Int,
    val totalMarks: Int,
    val percentage: Int,
    val correctCount: Int,
    val incorrectCount: Int,
    val unattemptedCount: Int,
    val timeTakenSeconds: Int,
    val weakTopicsJson: String,
    val createdAtIso: String
)

@Entity(tableName = "study_sessions")
data class StudySessionEntity(
    @PrimaryKey val id: String,
    val ownerId: String,
    val subjectName: String,
    val topicId: String?,
    val topicName: String,
    val durationMinutes: Int,
    val mode: String,
    val createdAtIso: String
)

@Entity(tableName = "ai_tutor_sessions")
data class AiTutorSessionEntity(
    @PrimaryKey val id: String,
    val ownerId: String,
    val subjectName: String,
    val chapterName: String,
    val questionType: String,
    val extractedQuestion: String,
    val conceptRequired: String,
    val stepsJson: String,
    val finalAnswer: String,
    val commonMistakesJson: String,
    val similarQuestionJson: String?,
    val createdAtIso: String
)

@Entity(tableName = "answer_evaluations")
data class AnswerEvaluationEntity(
    @PrimaryKey val id: String,
    val ownerId: String,
    val examType: String,
    val board: String,
    val subjectName: String,
    val chapterName: String,
    val questionText: String,
    val extractedHandwriting: String,
    val totalMarks: Int,
    val estimatedMarks: Double,
    val rubricSourceLabel: String,
    val rubricBreakdownJson: String,
    val correctPointsJson: String,
    val missedPointsJson: String,
    val incorrectPointsJson: String,
    val examinerExpectations: String,
    val improvementTipsJson: String,
    val modelAnswer: String,
    val createdAtIso: String
)

class ExamReadyConverters {
    private val gson = Gson()

    @TypeConverter
    fun fromStringList(list: List<String>?): String = gson.toJson(list ?: emptyList<String>())

    @TypeConverter
    fun toStringList(json: String?): List<String> {
        if (json.isNullOrBlank()) return emptyList()
        return gson.fromJson(json, object : TypeToken<List<String>>() {}.type)
    }
}

@Dao
interface SubjectDao {
    @Query("SELECT * FROM subjects WHERE ownerId = :ownerId")
    suspend fun getByOwner(ownerId: String): List<SubjectEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<SubjectEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: SubjectEntity)

    @Query("DELETE FROM subjects WHERE ownerId = :ownerId")
    suspend fun clearByOwner(ownerId: String)

    @Query("DELETE FROM subjects")
    suspend fun clearAll()
}

@Dao
interface TopicDao {
    @Query("SELECT * FROM topics ORDER BY chapterNumber ASC")
    fun observeAll(): Flow<List<TopicEntity>>

    @Query("SELECT * FROM topics WHERE ownerId = :ownerId ORDER BY chapterNumber ASC")
    suspend fun getByOwner(ownerId: String): List<TopicEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<TopicEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: TopicEntity)

    @Query("DELETE FROM topics WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM topics WHERE ownerId = :ownerId")
    suspend fun clearByOwner(ownerId: String)

    @Query("DELETE FROM topics")
    suspend fun clearAll()
}

@Dao
interface StudyPlanDao {
    @Query("SELECT * FROM study_plan_items ORDER BY scheduledDate ASC")
    fun observeAll(): Flow<List<StudyPlanEntity>>

    @Query("SELECT * FROM study_plan_items WHERE ownerId = :ownerId ORDER BY scheduledDate ASC")
    suspend fun getByOwner(ownerId: String): List<StudyPlanEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<StudyPlanEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: StudyPlanEntity)

    @Query("DELETE FROM study_plan_items WHERE ownerId = :ownerId")
    suspend fun clearByOwner(ownerId: String)

    @Query("DELETE FROM study_plan_items")
    suspend fun clearAll()
}

@Dao
interface ExamDraftDao {
    @Query("SELECT * FROM exam_drafts ORDER BY savedAtMillis DESC LIMIT 1")
    fun observeLatestDraft(): Flow<ExamDraftEntity?>

    @Query("SELECT * FROM exam_drafts WHERE ownerId = :ownerId ORDER BY savedAtMillis DESC LIMIT 1")
    suspend fun getLatestByOwner(ownerId: String): ExamDraftEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveDraft(draft: ExamDraftEntity)

    @Query("DELETE FROM exam_drafts WHERE draftId = :draftId")
    suspend fun deleteDraft(draftId: String)

    @Query("DELETE FROM exam_drafts WHERE ownerId = :ownerId")
    suspend fun clearByOwner(ownerId: String)

    @Query("DELETE FROM exam_drafts")
    suspend fun clearAll()
}

@Dao
interface NotificationDao {
    @Query("SELECT * FROM notifications")
    fun observeAll(): Flow<List<NotificationEntity>>

    @Query("SELECT * FROM notifications WHERE ownerId = :ownerId")
    suspend fun getByOwner(ownerId: String): List<NotificationEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<NotificationEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: NotificationEntity)

    @Query("DELETE FROM notifications WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM notifications WHERE ownerId = :ownerId")
    suspend fun clearByOwner(ownerId: String)

    @Query("DELETE FROM notifications")
    suspend fun clearAll()
}

@Dao
interface PaperBundleDao {
    @Query("SELECT * FROM paper_bundles ORDER BY year DESC")
    fun observeAll(): Flow<List<PaperBundleEntity>>

    @Query("SELECT * FROM paper_bundles WHERE ownerId = :ownerId ORDER BY year DESC")
    suspend fun getByOwner(ownerId: String): List<PaperBundleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<PaperBundleEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: PaperBundleEntity)

    @Query("DELETE FROM paper_bundles WHERE ownerId = :ownerId")
    suspend fun clearByOwner(ownerId: String)

    @Query("DELETE FROM paper_bundles")
    suspend fun clearAll()
}

@Dao
interface QuizAttemptDao {
    @Query("SELECT * FROM quiz_attempts WHERE ownerId = :ownerId ORDER BY rowid DESC")
    suspend fun getByOwner(ownerId: String): List<QuizAttemptEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<QuizAttemptEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: QuizAttemptEntity)

    @Query("DELETE FROM quiz_attempts WHERE ownerId = :ownerId")
    suspend fun clearByOwner(ownerId: String)

    @Query("DELETE FROM quiz_attempts")
    suspend fun clearAll()
}

@Dao
interface StudySessionDao {
    @Query("SELECT * FROM study_sessions WHERE ownerId = :ownerId ORDER BY rowid DESC")
    suspend fun getByOwner(ownerId: String): List<StudySessionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<StudySessionEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: StudySessionEntity)

    @Query("DELETE FROM study_sessions WHERE ownerId = :ownerId")
    suspend fun clearByOwner(ownerId: String)

    @Query("DELETE FROM study_sessions")
    suspend fun clearAll()
}

@Dao
interface AiTutorSessionDao {
    @Query("SELECT * FROM ai_tutor_sessions WHERE ownerId = :ownerId ORDER BY rowid DESC")
    suspend fun getByOwner(ownerId: String): List<AiTutorSessionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<AiTutorSessionEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: AiTutorSessionEntity)

    @Query("DELETE FROM ai_tutor_sessions WHERE ownerId = :ownerId")
    suspend fun clearByOwner(ownerId: String)

    @Query("DELETE FROM ai_tutor_sessions")
    suspend fun clearAll()
}

@Dao
interface AnswerEvaluationDao {
    @Query("SELECT * FROM answer_evaluations WHERE ownerId = :ownerId ORDER BY rowid DESC")
    suspend fun getByOwner(ownerId: String): List<AnswerEvaluationEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<AnswerEvaluationEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: AnswerEvaluationEntity)

    @Query("DELETE FROM answer_evaluations WHERE ownerId = :ownerId")
    suspend fun clearByOwner(ownerId: String)

    @Query("DELETE FROM answer_evaluations")
    suspend fun clearAll()
}

@Database(
    entities = [
        SubjectEntity::class,
        TopicEntity::class,
        StudyPlanEntity::class,
        ExamDraftEntity::class,
        NotificationEntity::class,
        PaperBundleEntity::class,
        QuizAttemptEntity::class,
        StudySessionEntity::class,
        AiTutorSessionEntity::class,
        AnswerEvaluationEntity::class
    ],
    version = 2,
    exportSchema = false
)
@TypeConverters(ExamReadyConverters::class)
abstract class ExamReadyDatabase : RoomDatabase() {
    abstract fun subjectDao(): SubjectDao
    abstract fun topicDao(): TopicDao
    abstract fun studyPlanDao(): StudyPlanDao
    abstract fun examDraftDao(): ExamDraftDao
    abstract fun notificationDao(): NotificationDao
    abstract fun paperBundleDao(): PaperBundleDao
    abstract fun quizAttemptDao(): QuizAttemptDao
    abstract fun studySessionDao(): StudySessionDao
    abstract fun aiTutorSessionDao(): AiTutorSessionDao
    abstract fun answerEvaluationDao(): AnswerEvaluationDao

    companion object {
        @Volatile
        private var INSTANCE: ExamReadyDatabase? = null

        fun getInstance(context: Context): ExamReadyDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ExamReadyDatabase::class.java,
                    "examready_offline.db"
                ).fallbackToDestructiveMigration().build().also { INSTANCE = it }
            }
    }
}
