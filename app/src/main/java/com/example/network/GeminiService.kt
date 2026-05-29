package com.example.network

import android.util.Log
import com.example.BuildConfig
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

// --- Gemini REST Models ---

@JsonClass(generateAdapter = true)
data class Part(val text: String? = null)

@JsonClass(generateAdapter = true)
data class Content(val parts: List<Part>)

@JsonClass(generateAdapter = true)
data class GenerationConfig(
    val temperature: Float? = null,
    val maxOutputTokens: Int? = null
)

@JsonClass(generateAdapter = true)
data class GenerateContentRequest(
    val contents: List<Content>,
    val generationConfig: GenerationConfig? = null,
    val systemInstruction: Content? = null
)

@JsonClass(generateAdapter = true)
data class Candidate(val content: Content?)

@JsonClass(generateAdapter = true)
data class GenerateContentResponse(val candidates: List<Candidate>?)

// --- Retrofit API Service ---

interface GeminiApiService {
    @POST("v1beta/models/gemini-3.5-flash:generateContent")
    suspend fun generateContent(
        @Query("key") apiKey: String,
        @Body request: GenerateContentRequest
    ): GenerateContentResponse
}

object GeminiClient {
    private const val TAG = "GeminiClient"
    private const val BASE_URL = "https://generativelanguage.googleapis.com/"

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    val apiService: GeminiApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(GeminiApiService::class.java)
    }

    private fun getApiKey(): String {
        return try {
            BuildConfig.GEMINI_API_KEY
        } catch (e: Exception) {
            ""
        }
    }

    val isApiKeyAvailable: Boolean
        get() {
            val key = getApiKey()
            return key.isNotEmpty() && key != "MY_GEMINI_API_KEY"
        }

    /**
     * Generates 5 high-impact viral headline suggestions based on topic and language.
     */
    suspend fun suggestHeadlines(topic: String, lang: String = "BANGLA"): List<String> {
        if (!isApiKeyAvailable) {
            return getLocalFallbackHeadlines(topic, lang)
        }

        val prompt = if (lang == "BANGLA") {
            "Please generate 5 catchy, sensational, and professional breaking news headlines in Bengali for a digital news portal about: \"$topic\". " +
            "Ensure the headlines feel extremely authoritative, viral, and localized for Bengali audiences. " +
            "Return EXACTLY 5 lines (one headline per line). DO NOT add numbers, bullets, quotation marks, or any introductory/ending conversational text."
        } else {
            "Please generate 5 high-impact, professional, and viral-ready news headlines in English about: \"$topic\". " +
            "Return EXACTLY 5 lines (one headline per line). DO NOT add numbers, bullets, quotation marks, or any introductory/ending conversational text."
        }

        return try {
            val request = GenerateContentRequest(
                contents = listOf(Content(parts = listOf(Part(text = prompt)))),
                generationConfig = GenerationConfig(temperature = 0.7f),
                systemInstruction = Content(parts = listOf(Part(text = "You are an elite, Pulitzer-winning editor for Bay of Bengal News, specializing in high-engagement social headlines.")))
            )
            val response = apiService.generateContent(getApiKey(), request)
            val fullText = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text ?: ""
            Log.d(TAG, "Headlines generated: $fullText")
            
            val lines = fullText.split("\n")
                .map { it.trim().replace(Regex("^[0-9]+[.\\-]\\s*"), "").replace("\"", "") }
                .filter { it.isNotBlank() }
            if (lines.isNotEmpty()) lines.take(5) else getLocalFallbackHeadlines(topic, lang)
        } catch (e: Exception) {
            Log.e(TAG, "Error generating headlines", e)
            getLocalFallbackHeadlines(topic, lang)
        }
    }

    /**
     * Generates a caption and hashtags for social media based on a headline.
     */
    suspend fun generateCaption(headline: String, platform: String): String {
        if (!isApiKeyAvailable) {
            return "Breaking: $headline\n\n#BayOfBengalNews #BreakingNews #BoBNews"
        }

        val prompt = "Create an engaging social media post caption and 5 trending hashtags for $platform " +
                "based on this breaking news headline: \"$headline\". Make it interesting, authoritative, and optimized for maximum digital reach. " +
                "Output ONLY the caption text and hashtags directly. Do not include any meta explanations."

        return try {
            val request = GenerateContentRequest(
                contents = listOf(Content(parts = listOf(Part(text = prompt)))),
                generationConfig = GenerationConfig(temperature = 0.8f)
            )
            val response = apiService.generateContent(getApiKey(), request)
            response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text ?: "Breaking: $headline"
        } catch (e: Exception) {
            Log.e(TAG, "Error generating caption", e)
            "Breaking: $headline\n\n#BayOfBengalNews #BreakingNews"
        }
    }

    /**
     * Recommends color schemes for matching category palettes.
     * Returns: (BadgeBg, CategoryBg, Accent, HeadlineGradientStart) hex list
     */
    suspend fun matchColorPalette(category: String): List<String> {
        if (!isApiKeyAvailable) {
            return getLocalFallbackPalette(category)
        }

        val prompt = "Return EXACTLY 4 hex colors separated by commas based on the news category: \"$category\". " +
                "The colors should represent: 1. Badge Background, 2. Category Background, 3. Accent highlight, 4. Headline Gradient. " +
                "Example output structure: #FF5500,#1E1B29,#00F0FF,#FFAB40. Only return the hex codes and commas. Clean, no markdown, no spacing, no words."

        return try {
            val request = GenerateContentRequest(
                contents = listOf(Content(parts = listOf(Part(text = prompt)))),
                generationConfig = GenerationConfig(temperature = 0.5f)
            )
            val response = apiService.generateContent(getApiKey(), request)
            val text = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text?.trim() ?: ""
            val hexList = text.split(",").map { it.trim() }.filter { it.startsWith("#") }
            if (hexList.size >= 4) hexList.take(4) else getLocalFallbackPalette(category)
        } catch (e: Exception) {
            Log.e(TAG, "Error matching color palette", e)
            getLocalFallbackPalette(category)
        }
    }

    // --- Elegant Falbacks for Offline/Missing Key scenarios ---

    private fun getLocalFallbackHeadlines(topic: String, lang: String): List<String> {
        val t = topic.trim()
        return if (lang == "BANGLA") {
            listOf(
                "উদ্বেগজনক পরিস্থিতি: $t নিয়ে দেশজুড়ে তোলপাড়",
                "বিশেষ পরিস্থিতি: $t বিষয়ে যা জানালেন বিশেষজ্ঞরা",
                "সরাসরি রিপোর্ট: $t নিয়ে অবশেষে বড় সিদ্ধান্ত",
                "খেলা ও জনমত: $t নিয়ে সাধারণ মানুষের মতামত",
                "ব্রেকিং নিউজ: $t নিয়ে ঘনীভূত হচ্ছে জল্পনা"
            )
        } else {
            listOf(
                "Breaking Alert: Shocking revelations regarding $t",
                "EXCLUSIVE: Comprehensive report on $t released",
                "The Impact: What $t means for the country",
                "Trending Report: Inside details behind $t",
                "BENGAL PULSE: Nationwide debate heats up on $t"
            )
        }
    }

    private fun getLocalFallbackPalette(category: String): List<String> {
        return when (category.lowercase()) {
            "sports", "খেলা", "খেলার খবর" -> listOf("#00D4B2", "#0A2540", "#00FFE0", "#FFFFFF")
            "politics", "রাজনীতি" -> listOf("#3F37C9", "#11111E", "#4CC9F0", "#FFD700")
            "breaking", "জরুরি", "ব্রেকিং" -> listOf("#E50914", "#1F1F23", "#FF4C54", "#FFFFFF")
            "entertainment", "বিনোদন" -> listOf("#F72585", "#140A26", "#7209B7", "#FFB5A7")
            "crime", "অপরাধ" -> listOf("#FF9F1C", "#1B1B1B", "#E71D36", "#CFD8DC")
            else -> listOf("#FF5500", "#1E1B29", "#00F0FF", "#FFFFFF") // Cinematic Default
        }
    }
}
