package com.examready.app.data.remote

import android.util.Base64
import com.examready.app.domain.model.LearningResourceItem
import com.google.firebase.FirebaseApp
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.Firebase
import com.google.gson.Gson
import java.net.URLEncoder

/**
 * AI features powered by Firebase AI Logic (Gemini) — runs straight from the app,
 * no separate server and no API key inside the app. Implements the same interface
 * the Retrofit server client used, so the rest of the app is unchanged.
 */
class FirebaseAiApi(private val app: FirebaseApp) : ExamReadyAiApi {

    private val gson = Gson()

    private val genConfig = generationConfig {
        responseMimeType = "application/json"
        temperature = 0.4f
    }

    private fun build(app: FirebaseApp, name: String) =
        Firebase.ai(app, backend = GenerativeBackend.googleAI())
            .generativeModel(modelName = name, generationConfig = genConfig)

    // Fast, high-quota lite model first; fall back to the bigger model if it is busy.
    private val models by lazy {
        listOf("gemini-3.5-flash-lite", "gemini-3.8-flash", "gemini-2.5-flash-lite")
            .map { build(app, it) }
    }

    // ---------------------------------------------------------------- helpers

    private fun decode(b64: String): ByteArray =
        Base64.decode(b64.substringAfter("base64,"), Base64.DEFAULT)

    private fun friendly(e: Exception): String {
        val m = (e.message ?: "").lowercase()
        return when {
            "quota" in m || "429" in m || "exhausted" in m ->
                "The free AI limit has been reached for now. Please try again later."
            "permission" in m || "403" in m || "not enabled" in m || "api has not been used" in m ->
                "AI is not enabled for this project yet. Enable Firebase AI Logic (Gemini Developer API) in the Firebase console."
            "unavailable" in m || "network" in m || "unable to resolve" in m || "timeout" in m ->
                "Could not reach the AI service. Check your internet connection and try again."
            else -> e.message ?: "AI request failed."
        }
    }

    /** If the student turned on "Explain in Urdu", the AI writes its explanations in Urdu. */
    private fun urduNote(): String =
        if (app.applicationContext.getSharedPreferences("ai_settings", 0).getBoolean("urdu", false))
            "\nWrite the explanation, steps, tips and comments in simple Urdu (Urdu script). Keep formulas, numbers and units in English."
        else ""

    // Saved answers: the same question never uses the AI limit twice.
    private val cachePrefs by lazy { app.applicationContext.getSharedPreferences("ai_cache", 0) }

    private fun keyOf(prompt: String): String =
        java.security.MessageDigest.getInstance("SHA-256")
            .digest(prompt.toByteArray()).joinToString("") { "%02x".format(it) }

    private suspend fun <T> ask(request: Content, cls: Class<T>, cacheText: String? = null): T {
        val ck = cacheText?.let { keyOf(it) }
        var raw: String? = ck?.let { cachePrefs.getString(it, null) }
        if (raw != null) return parse(raw, cls)
        var lastError: Exception? = null
        loop@ for (m in models) {
            for (attempt in 0..1) {
                try {
                    raw = m.generateContent(request).text
                    lastError = null
                    break@loop
                } catch (e: Exception) {
                    lastError = e
                    val msg = (e.message ?: "").lowercase()
                    val busy = "demand" in msg || "overload" in msg || "503" in msg ||
                        "unavailable" in msg || "no longer available" in msg || "not found" in msg || "404" in msg
                    if (!busy) throw Exception(friendly(e))
                    if (attempt == 0) kotlinx.coroutines.delay(1500)
                }
            }
        }
        if (lastError != null) {
            throw Exception("The AI is very busy right now. Please try again in a minute.")
        }
        val result = parse(raw, cls)
        if (ck != null && raw != null) {
            if (cachePrefs.all.size > 200) cachePrefs.edit().clear().apply()
            cachePrefs.edit().putString(ck, raw).apply()
        }
        return result
    }

    private fun <T> parse(raw: String?, cls: Class<T>): T {
        val cleaned = (raw ?: "{}").trim()
            .removePrefix("```json").removePrefix("```").removeSuffix("```").trim()
        return try {
            gson.fromJson(cleaned, cls) ?: throw Exception("Empty AI response.")
        } catch (e: Exception) {
            throw Exception("The AI returned an unreadable answer. Please try again.")
        }
    }

    // ---------------------------------------------------------------- 1. Solve

    override suspend fun solveQuestion(request: SolveQuestionRequest): SolveQuestionResponse {
        val hasFile = !request.imageBase64.isNullOrBlank() && !request.mimeType.isNullOrBlank()
        if (!hasFile && request.questionText.isNullOrBlank()) {
            throw Exception("Provide a question image, PDF, or typed question text.")
        }

        if (request.mode == "ocr-only" && hasFile) {
            val prompt = """
Read the question in this ${request.subjectName} image/document carefully. Do NOT guess unreadable words.
If it is blurry, blank or unreadable, set isReadable to false and explain what is unclear.
Return JSON: {"isReadable": boolean, "extractedQuestion": string, "clarityNote": string, "detectedChapter": string}
""".trimIndent()
            return ask(content {
                inlineData(decode(request.imageBase64!!), request.mimeType!!)
                text(prompt)
            }, SolveQuestionResponse::class.java)
        }

        val prompt = """
You are an expert Pakistani FSc/Board and Entry-Test tutor for ${request.subjectName}${request.chapterName?.let { " (Chapter: $it)" } ?: ""}.
${request.questionText?.takeIf { it.isNotBlank() }?.let { "Student's confirmed question text: \"${it.take(3000)}\"" } ?: "Read the attached question image/PDF carefully."}
Question type: ${request.questionType}.
If an attached image is unreadable and no confirmed text was given, set isReadable=false and explain what is missing instead of guessing.
Otherwise set isReadable=true and give a clear, short, student-friendly solution. Be concise: no extra text.${urduNote()}
Return JSON with exactly these fields:
{"isReadable": boolean, "clarityNote": string, "extractedQuestion": string, "detectedTopic": string,
 "conceptRequired": string (brief principle/formula),
 "steps": [4 to 6 strings: Given, Formula, Substitution, Calculation, Result with units],
 "finalAnswer": string,
 "commonMistakes": [2 to 3 strings],
 "similarQuestion": {"question": string, "options": [4 strings], "correctIndex": 0-3, "explanation": string}}
""".trimIndent()
        return ask(content {
            if (hasFile) inlineData(decode(request.imageBase64!!), request.mimeType!!)
            text(prompt)
        }, SolveQuestionResponse::class.java, if (hasFile) null else prompt)
    }

    // ---------------------------------------------------------------- 2. Evaluate

    override suspend fun evaluateAnswer(request: EvaluateAnswerRequest): EvaluateAnswerResponse {
        if (request.images.isEmpty() && request.handwrittenTextOverride.isNullOrBlank()) {
            throw Exception("Add a photo of the handwritten answer first.")
        }
        val ocrOnly = request.mode == "ocr-only"
        val prompt = if (ocrOnly) """
Transcribe the handwritten ${request.subjectName} answer in the attached image(s) exactly. Do NOT invent words.
If unreadable, set isReadable=false and explain in clarityNote.
Return JSON: {"isReadable": boolean, "hasDiagram": boolean, "clarityNote": string, "extractedHandwriting": string}
""".trimIndent() else """
You are a strict but fair ${request.board} ${request.examType} examiner for ${request.subjectName}${request.chapterName?.let { " ($it)" } ?: ""}.
Question (${request.totalMarks} marks): "${request.questionText.take(3000)}"
${request.handwrittenTextOverride?.takeIf { it.isNotBlank() }?.let { "Student's answer text: \"${it.take(6000)}\"" } ?: "Read the student's handwritten answer from the attached image(s)."}
Mark it out of ${request.totalMarks} using a typical board marking scheme. Be honest; do not inflate marks.${urduNote()}
Return JSON with exactly these fields:
{"isReadable": boolean, "hasDiagram": boolean, "clarityNote": string, "extractedHandwriting": string,
 "estimatedMarks": number, "rubricSourceLabel": string (e.g. "Estimated from ${request.board} marking pattern"),
 "rubricBreakdown": [{"criterion": string, "maxMarks": number, "awardedMarks": number, "comment": string}],
 "correctPoints": [string], "missedPoints": [string], "incorrectPoints": [string],
 "examinerExpectations": string, "improvementTips": [string], "modelAnswer": string}
""".trimIndent()
        return ask(content {
            request.images.forEach { inlineData(decode(it.base64), it.mimeType) }
            text(prompt)
        }, EvaluateAnswerResponse::class.java)
    }

    // ---------------------------------------------------------------- 3. Syllabus

    override suspend fun extractSyllabus(request: ExtractSyllabusRequest): ExtractSyllabusResponse {
        val hasFile = !request.fileBase64.isNullOrBlank() && !request.mimeType.isNullOrBlank()
        if (!hasFile && request.text.isNullOrBlank()) throw Exception("Provide syllabus text or a file.")
        val prompt = """
Extract the chapter/topic list from this ${request.board} ${request.classLevel} ${request.subjectName} syllabus.
${request.text?.takeIf { it.isNotBlank() }?.let { "Syllabus text:\n${it.take(12000)}" } ?: "Read the attached document."}
Return JSON: {"topics": [{"chapterNumber": int, "name": string, "description": string,
 "difficulty": "Easy"|"Medium"|"Hard", "estimatedMinutes": int, "keyPoints": [3 to 5 strings]}]}
Only include real topics present in the syllabus.
""".trimIndent()
        return ask(content {
            if (hasFile) inlineData(decode(request.fileBase64!!), request.mimeType!!)
            text(prompt)
        }, ExtractSyllabusResponse::class.java)
    }

    // ---------------------------------------------------------------- 4. Past paper

    override suspend fun analyzePaper(request: AnalyzePaperRequest): AnalyzePaperResponse {
        val hasFile = !request.fileBase64.isNullOrBlank() && !request.mimeType.isNullOrBlank()
        if (!hasFile && request.text.isNullOrBlank()) throw Exception("Provide paper text or a file.")
        val prompt = """
Extract every question from this ${request.board} ${request.examType} ${request.subjectName} ${request.paperType} paper (${request.year}).
${request.text?.takeIf { it.isNotBlank() }?.let { "Paper text:\n${it.take(14000)}" } ?: "Read the attached document."}
Return JSON: {"questions": [{"type": "MCQ"|"Short"|"Long"|"Numerical", "questionText": string,
 "chapterOrTopic": string, "marks": int, "options": [strings, only for MCQ], "modelAnswer": string (brief)}]}
""".trimIndent()
        return ask(content {
            if (hasFile) inlineData(decode(request.fileBase64!!), request.mimeType!!)
            text(prompt)
        }, AnalyzePaperResponse::class.java)
    }

    // ---------------------------------------------------------------- 5. Quiz

    override suspend fun generateQuiz(request: GenerateQuizRequest): GenerateQuizResponse {
        val count = request.count.coerceIn(1, 15)
        val prompt = """
Create $count ${request.difficulty}-difficulty multiple-choice questions for Pakistani ${request.examProfile} students on "${request.topicName}" in ${request.subjectName}.
Each question needs exactly 4 plausible options and one correct answer.
Return JSON: {"questions": [{"question": string, "options": [4 strings], "correctIndex": 0-3,
 "explanation": string, "commonMistake": string, "subtopic": string}]}
""".trimIndent()
        return ask(content { text(prompt) }, GenerateQuizResponse::class.java)
    }

    // ---------------------------------------------------------------- 6. Community

    override suspend fun communityDraft(request: CommunityDraftRequest): CommunityDraftResponse {
        val prompt = """
A student asked this in a study community for ${request.subjectName}${request.chapterName?.let { " ($it)" } ?: ""}.
Title: "${request.title.take(300)}"
Details: "${request.body.take(3000)}"
Write a clear, helpful, step-by-step draft answer a fellow student could post. Keep it under 250 words.
Return JSON: {"draftAnswer": string}
""".trimIndent()
        return ask(content { text(prompt) }, CommunityDraftResponse::class.java, prompt)
    }

    // ---------------------------------------------------------------- 7. Resources

    override suspend fun learningResources(request: LearningResourcesRequest): LearningResourcesResponse {
        val prompt = """
Write 4 short key learning takeaways for Pakistani ${request.classLevel} students studying "${request.topicName}" in ${request.subjectName},
and say what kind of video or article helps master it${if (request.language == "ur") " (mention Urdu/Hindi lectures)" else ""}.
Return JSON: {"summary": string}
""".trimIndent()
        val s = ask(content { text(prompt) }, CommunityDraftResponse2::class.java, prompt)

        val q = URLEncoder.encode("${request.topicName} ${request.subjectName} ${request.classLevel}", "UTF-8")
        val urduQ = URLEncoder.encode("${request.topicName} ${request.subjectName} urdu lecture", "UTF-8")
        val resources = buildList {
            add(LearningResourceItem("Video lectures: ${request.topicName}", "https://www.youtube.com/results?search_query=$q", "youtube.com", "Video Lecture"))
            if (request.language == "ur") {
                add(LearningResourceItem("Urdu lectures: ${request.topicName}", "https://www.youtube.com/results?search_query=$urduQ", "youtube.com", "Video Lecture"))
            }
            add(LearningResourceItem("Khan Academy: ${request.topicName}", "https://www.khanacademy.org/search?page_search_query=${URLEncoder.encode(request.topicName, "UTF-8")}", "khanacademy.org", "Article & Guide"))
            add(LearningResourceItem("Articles & guides: ${request.topicName}", "https://www.google.com/search?q=$q", "google.com", "Article & Guide"))
        }
        return LearningResourcesResponse(summary = s.summary, resources = resources)
    }
}

private data class CommunityDraftResponse2(val summary: String = "")
