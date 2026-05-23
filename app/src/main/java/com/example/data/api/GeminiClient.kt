package com.example.data.api

import android.util.Log
import com.example.BuildConfig
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class GeminiPart(
    val text: String
)

@JsonClass(generateAdapter = true)
data class GeminiContent(
    val parts: List<GeminiPart>,
    val role: String? = null
)

@JsonClass(generateAdapter = true)
data class GeminiGenerationConfig(
    val temperature: Float? = null,
    val responseMimeType: String? = null
)

@JsonClass(generateAdapter = true)
data class GeminiRequest(
    val contents: List<GeminiContent>,
    val generationConfig: GeminiGenerationConfig? = null,
    val systemInstruction: GeminiContent? = null
)

@JsonClass(generateAdapter = true)
data class GeminiCandidate(
    val content: GeminiContent?
)

@JsonClass(generateAdapter = true)
data class GeminiResponse(
    val candidates: List<GeminiCandidate>?
)

// --- Secondary Models for Structured Outputs ---

@JsonClass(generateAdapter = true)
data class McqJsonModel(
    val question: String,
    val options: List<String>,
    val correctOptionIndex: Int,
    val explanation: String
)

@JsonClass(generateAdapter = true)
data class McqListJsonContainer(
    val mcqs: List<McqJsonModel>
)

@JsonClass(generateAdapter = true)
data class FlashcardJsonModel(
    val front: String,
    val back: String
)

@JsonClass(generateAdapter = true)
data class FlashcardListJsonContainer(
    val flashcards: List<FlashcardJsonModel>
)

@JsonClass(generateAdapter = true)
data class SummaryResponse(
    val summary: String,
    val highlights: List<String>
)

interface GeminiApiService {
    @POST("v1beta/models/gemini-3.5-flash:generateContent")
    suspend fun generateContent(
        @Query("key") apiKey: String,
        @Body request: GeminiRequest
    ): GeminiResponse
}

object GeminiClient {
    private const val TAG = "GeminiClient"
    private const val BASE_URL = "https://generativelanguage.googleapis.com/"

    private val moshi = Moshi.Builder()
        .add(KotlinJsonAdapterFactory())
        .build()

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    private val retrofit = Retrofit.Builder()
        .baseUrl(BASE_URL)
        .client(okHttpClient)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()

    val apiService: GeminiApiService by lazy {
        retrofit.create(GeminiApiService::class.java)
    }

    private fun getApiKey(): String {
        val key = BuildConfig.GEMINI_API_KEY
        if (key.isEmpty() || key == "MY_GEMINI_API_KEY") {
            Log.e(TAG, "Gemini API Key is missing or placeholder! Ensure it is set in user secrets.")
        }
        return key
    }

    suspend fun getChatResponse(prompt: String, history: List<GeminiContent> = emptyList()): String {
        val apiKey = getApiKey()
        
        // Assemble history + current prompt
        val contentsList = mutableListOf<GeminiContent>()
        contentsList.addAll(history)
        contentsList.add(GeminiContent(parts = listOf(GeminiPart(text = prompt)), role = "user"))

        val request = GeminiRequest(
            contents = contentsList,
            generationConfig = GeminiGenerationConfig(temperature = 0.7f),
            systemInstruction = GeminiContent(
                parts = listOf(
                    GeminiPart(
                        text = "You are MediMind AI, a world-class Medical Student Assistant. Your users are MBBS, BSN (Nursing), BS Medical Imaging, BSN, and Pharmacy students preparing for standard licenses (USMLE, PLAB, FCPS, National Licensing Exams). Always answer questions accurately, using highly structured and professional medical content. Support both English and Urdu (translated or transliterated Roman Urdu if requested, or native script). Explain difficult medical concepts with helpful analogies or clinical scenario insights. Keep it clean and concise."
                    )
                )
            )
        )

        return try {
            val response = apiService.generateContent(apiKey, request)
            response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
                ?: "No response from Gemini API. Please make sure your API key is correctly configured."
        } catch (e: Exception) {
            Log.e(TAG, "Chat API failed", e)
            "Error contacting MediMind AI service: ${e.localizedMessage}. Check internet connection or API Key."
        }
    }

    suspend fun getSummaryAndHighlights(lectureNotesText: String): SummaryResponse {
        val apiKey = getApiKey()
        
        val systemPrompt = "You are a medical lecture notes synthesizer. Summarize notes concisely under relevant medical heading structure and output a json object containing a cohesive summary paragraphs under 'summary' (max 250 words) and a list of key point strings under 'highlights' (max 6 high-yield memory bullets). Output format: {\"summary\": \"...\", \"highlights\": [\"...\", \"...\"]}"
        
        val request = GeminiRequest(
            contents = listOf(
                GeminiContent(parts = listOf(GeminiPart(text = "Here are the notes: $lectureNotesText")))
            ),
            generationConfig = GeminiGenerationConfig(
                temperature = 0.2f,
                responseMimeType = "application/json"
            ),
            systemInstruction = GeminiContent(parts = listOf(GeminiPart(text = systemPrompt)))
        )

        return try {
            val response = apiService.generateContent(apiKey, request)
            val jsonText = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text ?: ""
            val adapter = moshi.adapter(SummaryResponse::class.java)
            adapter.fromJson(jsonText) ?: SummaryResponse("No summary available.", emptyList())
        } catch (e: Exception) {
            Log.e(TAG, "Summary API failed", e)
            SummaryResponse(
                "Failed to summarize notes. Error: ${e.localizedMessage}",
                listOf("Check your internet connection.", "Ensure the text is readable.", "Make sure your API key is configured.")
            )
        }
    }

    suspend fun generateMcqs(lectureNotesText: String, difficulty: String): List<McqJsonModel> {
        val apiKey = getApiKey()
        val systemPrompt = """
            You are a medical exam prep question bank designer. Create exactly 5 high-yield multiple choice questions (MCQs) based on the lecture text provided. 
            Align questions with MBBS/Nursing standard exams.
            Difficulty specified is: $difficulty.
            Each MCQ must contain:
            1. 'question' (String, must end with double question mark or standard grammar)
            2. 'options' (Array of 4 Strings)
            3. 'correctOptionIndex' (Integer, 0 to 3)
            4. 'explanation' (String, clinical logic explaining why this option is correct and why others are incorrect)
            
            Return the result inside a JSON object wrapper with a single key 'mcqs' which points to the list of MCQs.
            Format: {"mcqs": [{"question": "...", "options": ["...", "...", "...", "..."], "correctOptionIndex": 0, "explanation": "..."}]}
        """.trimIndent()

        val request = GeminiRequest(
            contents = listOf(
                GeminiContent(parts = listOf(GeminiPart(text = "Medical Topic Notes:\n$lectureNotesText")))
            ),
            generationConfig = GeminiGenerationConfig(
                temperature = 0.4f,
                responseMimeType = "application/json"
            ),
            systemInstruction = GeminiContent(parts = listOf(GeminiPart(text = systemPrompt)))
        )

        return try {
            val response = apiService.generateContent(apiKey, request)
            val jsonText = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text ?: ""
            val adapter = moshi.adapter(McqListJsonContainer::class.java)
            adapter.fromJson(jsonText)?.mcqs ?: emptyList()
        } catch (e: Exception) {
            Log.e(TAG, "MCQ generate failed", e)
            emptyList()
        }
    }

    suspend fun generateFlashcards(lectureNotesText: String): List<FlashcardJsonModel> {
        val apiKey = getApiKey()
        val systemPrompt = """
            You are a spaced-repetition medical flashcard creator. Create exactly 6 flashcards based on the clinical terms or topics in the text provided.
            Keep the front direct and short (e.g. term name, diagnosis diagnostic criteria, or symptom list), and the back concise (simple description, physiological explanation, or drug mechanism).
            
            Return the result inside a JSON object wrapper with key 'flashcards'.
            Format: {"flashcards": [{"front": "...", "back": "..."}]}
        """.trimIndent()

        val request = GeminiRequest(
            contents = listOf(
                GeminiContent(parts = listOf(GeminiPart(text = "Lecture notes content:\n$lectureNotesText")))
            ),
            generationConfig = GeminiGenerationConfig(
                temperature = 0.4f,
                responseMimeType = "application/json"
            ),
            systemInstruction = GeminiContent(parts = listOf(GeminiPart(text = systemPrompt)))
        )

        return try {
            val response = apiService.generateContent(apiKey, request)
            val jsonText = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text ?: ""
            val adapter = moshi.adapter(FlashcardListJsonContainer::class.java)
            adapter.fromJson(jsonText)?.flashcards ?: emptyList()
        } catch (e: Exception) {
            Log.e(TAG, "Flashcard generate failed", e)
            emptyList()
        }
    }
}
