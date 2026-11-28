package com.examready.app.data.remote

import com.examready.app.BuildConfig
import com.examready.app.domain.model.LearningResourceItem
import com.examready.app.domain.model.RubricCriterion
import com.examready.app.domain.model.SimilarQuestionDto
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.tasks.await
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST
import java.util.concurrent.TimeUnit

data class SolveQuestionRequest(
    val imageBase64: String? = null,
    val mimeType: String? = null,
    val questionText: String? = null,
    val subjectName: String,
    val chapterName: String? = null,
    val questionType: String = "Numerical",
    val mode: String = "solve" // "ocr-only" | "solve"
)

data class SolveQuestionResponse(
    val isReadable: Boolean = true,
    val clarityNote: String? = null,
    val extractedQuestion: String = "",
    val detectedChapter: String? = null,
    val detectedTopic: String? = null,
    val conceptRequired: String = "",
    val steps: List<String> = emptyList(),
    val finalAnswer: String = "",
    val commonMistakes: List<String> = emptyList(),
    val similarQuestion: SimilarQuestionDto? = null
)

data class ImagePayload(
    val base64: String,
    val mimeType: String
)

data class EvaluateAnswerRequest(
    val images: List<ImagePayload> = emptyList(),
    val handwrittenTextOverride: String? = null,
    val examType: String = "Board Exam",
    val board: String = "BISE Lahore",
    val subjectName: String,
    val chapterName: String? = null,
    val questionText: String,
    val totalMarks: Int = 5,
    val mode: String = "evaluate" // "ocr-only" | "evaluate"
)

data class EvaluateAnswerResponse(
    val isReadable: Boolean = true,
    val hasDiagram: Boolean = false,
    val clarityNote: String? = null,
    val extractedHandwriting: String = "",
    val estimatedMarks: Double = 0.0,
    val rubricSourceLabel: String = "",
    val rubricBreakdown: List<RubricCriterion> = emptyList(),
    val correctPoints: List<String> = emptyList(),
    val missedPoints: List<String> = emptyList(),
    val incorrectPoints: List<String> = emptyList(),
    val examinerExpectations: String = "",
    val improvementTips: List<String> = emptyList(),
    val modelAnswer: String = ""
)

data class ExtractSyllabusRequest(
    val text: String? = null,
    val fileBase64: String? = null,
    val mimeType: String? = null,
    val subjectName: String,
    val board: String,
    val classLevel: String
)

data class ExtractedSyllabusTopicDto(
    val chapterNumber: Int = 1,
    val name: String = "",
    val description: String = "",
    val difficulty: String = "Medium",
    val estimatedMinutes: Int = 45,
    val keyPoints: List<String> = emptyList()
)

data class ExtractSyllabusResponse(
    val topics: List<ExtractedSyllabusTopicDto> = emptyList()
)

data class AnalyzePaperRequest(
    val text: String? = null,
    val fileBase64: String? = null,
    val mimeType: String? = null,
    val board: String,
    val examType: String,
    val subjectName: String,
    val year: Int,
    val paperType: String = "Annual"
)

data class ExtractedPaperQuestionDto(
    val type: String = "MCQ",
    val questionText: String = "",
    val chapterOrTopic: String = "",
    val marks: Int = 1,
    val options: List<String> = emptyList(),
    val modelAnswer: String = ""
)

data class AnalyzePaperResponse(
    val questions: List<ExtractedPaperQuestionDto> = emptyList()
)

data class GenerateQuizRequest(
    val subjectName: String,
    val topicName: String,
    val examProfile: String = "FSc Part 2",
    val count: Int = 5,
    val difficulty: String = "Medium"
)

data class GeneratedQuizQuestionDto(
    val question: String = "",
    val options: List<String> = emptyList(),
    val correctIndex: Int = 0,
    val explanation: String = "",
    val commonMistake: String = "",
    val subtopic: String = ""
)

data class GenerateQuizResponse(
    val questions: List<GeneratedQuizQuestionDto> = emptyList()
)

data class CommunityDraftRequest(
    val subjectName: String,
    val chapterName: String? = null,
    val title: String,
    val body: String
)

data class CommunityDraftResponse(
    val draftAnswer: String = ""
)

data class LearningResourcesRequest(
    val subjectName: String,
    val topicName: String,
    val classLevel: String = "FSc Part 2",
    val language: String = "en"
)

data class LearningResourcesResponse(
    val summary: String = "",
    val resources: List<LearningResourceItem> = emptyList()
)

interface ExamReadyAiApi {
    @POST("api/ai/solve-question")
    suspend fun solveQuestion(@Body request: SolveQuestionRequest): SolveQuestionResponse

    @POST("api/ai/evaluate-answer")
    suspend fun evaluateAnswer(@Body request: EvaluateAnswerRequest): EvaluateAnswerResponse

    @POST("api/ai/extract-syllabus")
    suspend fun extractSyllabus(@Body request: ExtractSyllabusRequest): ExtractSyllabusResponse

    @POST("api/ai/analyze-paper")
    suspend fun analyzePaper(@Body request: AnalyzePaperRequest): AnalyzePaperResponse

    @POST("api/ai/generate-quiz")
    suspend fun generateQuiz(@Body request: GenerateQuizRequest): GenerateQuizResponse

    @POST("api/ai/community-draft")
    suspend fun communityDraft(@Body request: CommunityDraftRequest): CommunityDraftResponse

    @POST("api/ai/learning-resources")
    suspend fun learningResources(@Body request: LearningResourcesRequest): LearningResourcesResponse
}

object AiApiClient {
    fun create(auth: FirebaseAuth): ExamReadyAiApi {
        val authInterceptor = Interceptor { chain ->
            val currentUser = auth.currentUser
            val token = try {
                if (currentUser != null) {
                    com.google.android.gms.tasks.Tasks.await(currentUser.getIdToken(false)).token
                } else null
            } catch (_: Exception) {
                null
            }
            val requestBuilder = chain.request().newBuilder()
                .addHeader("Content-Type", "application/json")
            if (!token.isNullOrBlank()) {
                requestBuilder.addHeader("Authorization", "Bearer $token")
            }
            chain.proceed(requestBuilder.build())
        }

        val logger = HttpLoggingInterceptor().apply {
            level = if (BuildConfig.DEBUG) HttpLoggingInterceptor.Level.BASIC
            else HttpLoggingInterceptor.Level.NONE
        }

        val client = OkHttpClient.Builder()
            .addInterceptor(authInterceptor)
            .addInterceptor(logger)
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(60, TimeUnit.SECONDS)
            .build()

        return Retrofit.Builder()
            .baseUrl(BuildConfig.AI_BASE_URL)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ExamReadyAiApi::class.java)
    }
}
