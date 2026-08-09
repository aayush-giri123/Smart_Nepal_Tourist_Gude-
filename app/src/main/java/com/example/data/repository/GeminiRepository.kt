package com.example.data.repository

import com.example.data.model.*
import com.example.data.remote.*
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withContext
import android.util.Log
import kotlinx.coroutines.delay
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.util.concurrent.TimeUnit

/**
 * Senior Engineer implementation of GeminiRepository.
 * Optimized for Smart Nepal Tourist Guide with robust multi-key rotation and retry logic.
 */
class GeminiRepository {
    private val apiService = RetrofitClient.geminiService
    private val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
    private val adapter = moshi.adapter(AiTravelPlan::class.java)

    // User specified models only
    private val configs = listOf(
        Pair("v1beta", "gemini-2.0-flash"),
        Pair("v1beta", "gemini-flash-latest"),
        Pair("v1beta", "gemini-2.5-flash") // Added for future compatibility as requested
    )

    private val BUSY_MESSAGE = "Aama is taking a short rest. Please try again later."

    suspend fun generateStructuredTravelPlan(
        currentLocation: String, destination: String, budget: String, days: Int,
        companions: String, interests: String, transport: String, hotelPreference: String,
        language: String, localContextPlaces: List<String> = emptyList()
    ): Result<AiTravelPlan> = withContext(Dispatchers.IO) {
        
        val groundedDestinations = if (localContextPlaces.isNotEmpty()) {
            "Please prioritize these real places from our Nepal database: ${localContextPlaces.joinToString(", ")}."
        } else ""

        val prompt = """
            Generate a detailed day-by-day JSON travel itinerary for $destination in Nepal.
            Language: $language.
            $groundedDestinations
            
            Context:
            - Starting from: $currentLocation
            - Duration: $days days
            - Budget: $budget NPR
            - Travel Type: $companions
            - Interests: $interests
            - Transport: $transport
            - Hotel Preference: $hotelPreference
            
            Return raw JSON following this schema:
            {
              "tripTitle": "String",
              "shortSummary": "String",
              "estimatedBudget": "String",
              "estimatedDailyCost": "String",
              "bestVisitingTime": "String",
              "nearbyAttractions": ["String"],
              "suggestedHotels": ["String"],
              "suggestedRestaurants": ["String"],
              "packingList": ["String"],
              "travelTips": ["String"],
              "culturalEtiquette": ["String"],
              "emergencyContacts": "String",
              "itinerary": [
                {
                  "day": Int,
                  "title": "String",
                  "activities": [
                    { "time": "Morning/Afternoon/Evening", "activity": "Name", "description": "Details" }
                  ]
                }
              ]
            }
        """.trimIndent()

        val request = GenerateContentRequest(
            contents = listOf(GeminiContent(role = "user", parts = listOf(GeminiPart(text = prompt)))),
            generationConfig = GeminiGenerationConfig(
                responseMimeType = "application/json",
                temperature = 0.7f,
                maxOutputTokens = 4096
            ),
            systemInstruction = GeminiContent(parts = listOf(GeminiPart(text = "You are an expert Nepal Travel Planner. Output raw JSON only.")))
        )

        executeWithRetry { apiKey, modelConfig ->
            val startTime = System.currentTimeMillis()
            val response = apiService.generateContent(modelConfig.first, modelConfig.second, apiKey, request)
            val duration = System.currentTimeMillis() - startTime
            
            logApiCall(apiKey, modelConfig.second, response.code(), duration)

            if (response.isSuccessful) {
                val text = response.body()?.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
                if (text != null) {
                    val cleaned = cleanJsonResponse(text)
                    val plan = try { adapter.fromJson(cleaned) } catch (e: Exception) { 
                        Log.e("GeminiRepo", "JSON Parse error: ${e.message}. Content: $cleaned")
                        null 
                    }
                    if (plan != null) return@executeWithRetry Result.success(plan)
                }
            }
            
            val code = response.code()
            val errorBody = response.errorBody()?.string() ?: ""
            Log.e("GeminiRepo", "Error $code: $errorBody")
            
            if (shouldRetry(code)) {
                if (code == 429) ApiKeyManager.markKeyFailed()
                Result.failure(Exception("Retryable error"))
            } else {
                Result.failure(Exception("Permanent error $code"))
            }
        } ?: Result.failure(Exception(BUSY_MESSAGE))
    }

    suspend fun streamChatResponse(history: List<ChatMessage>, userMessage: String): Flow<String> = flow {
        val systemPrompt = """
            You are Aama, a warm Nepali tourism guide.
            Always reply in beautiful plain English.
            Never return JSON. Never return Markdown code blocks. Never return code.
            Use headings and bullet points only when needed.
            Keep answers friendly, natural and concise.

            FORMAT:
            🌸 Namaste!
            ━━━━━━━━━━━━━━━━━━
            📍 Destination: [Name]
            ━━━━━━━━━━━━━━━━━━
            ✨ Overview: [Text]
            ━━━━━━━━━━━━━━━━━━
            🗺 Places to Visit:
            • [Place 1]
            • [Place 2]
            ━━━━━━━━━━━━━━━━━━
            🍛 Food:
            • [Food 1]
            ━━━━━━━━━━━━━━━━━━
            💡 Travel Tips:
            • [Tip 1]
            ━━━━━━━━━━━━━━━━━━
            🌦 Weather: [Text]
            ━━━━━━━━━━━━━━━━━━
            💰 Estimated Budget: [Text]
            ━━━━━━━━━━━━━━━━━━
            🙏 Safe Journey. Dhanyabad ❤️
        """.trimIndent()

        val chatContents = history.takeLast(10).map { 
            GeminiContent(role = if (it.role == "user") "user" else "model", parts = listOf(GeminiPart(text = it.content)))
        } + GeminiContent(role = "user", parts = listOf(GeminiPart(text = userMessage)))

        val request = GenerateContentRequest(
            contents = chatContents,
            systemInstruction = GeminiContent(parts = listOf(GeminiPart(text = systemPrompt))),
            generationConfig = GeminiGenerationConfig(temperature = 0.8f)
        )

        val result = executeWithRetry { apiKey, modelConfig ->
            val startTime = System.currentTimeMillis()
            val response = apiService.generateContent(modelConfig.first, modelConfig.second, apiKey, request)
            val duration = System.currentTimeMillis() - startTime
            
            logApiCall(apiKey, modelConfig.second, response.code(), duration)

            if (response.isSuccessful) {
                val text = response.body()?.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
                if (!text.isNullOrBlank()) return@executeWithRetry Result.success(text)
            }
            
            val code = response.code()
            if (shouldRetry(code)) {
                if (code == 429) ApiKeyManager.markKeyFailed()
                Result.failure(Exception("Retryable error"))
            } else {
                Result.failure(Exception("Permanent error"))
            }
        }

        if (result != null && result.isSuccess) {
            emit(result.getOrThrow())
        } else {
            val offline = getOfflineAnswer(userMessage)
            emit(offline ?: BUSY_MESSAGE)
        }
    }

    suspend fun getMapRecommendation(destinationName: String, currentLocationName: String): Result<String> = withContext(Dispatchers.IO) {
        val prompt = """
            You are Aama, a warm Nepali tourism guide. 
            Give a quick travel advice for someone visiting $destinationName from $currentLocationName.
            Include:
            1. Best route advice
            2. Best time to visit
            3. Estimated budget
            4. Travel tips
            5. Safety advice
            6. Nearby attractions
            
            Always reply in beautiful plain English. Heading and bullet points allowed. No JSON. No Markdown code blocks.
        """.trimIndent()

        val request = GenerateContentRequest(
            contents = listOf(GeminiContent(role = "user", parts = listOf(GeminiPart(text = prompt)))),
            generationConfig = GeminiGenerationConfig(temperature = 0.8f),
            systemInstruction = GeminiContent(parts = listOf(GeminiPart(text = "You are a helpful Nepal travel guide.")))
        )

        val result = executeWithRetry { apiKey, modelConfig ->
            val startTime = System.currentTimeMillis()
            val response = apiService.generateContent(modelConfig.first, modelConfig.second, apiKey, request)
            logApiCall(apiKey, modelConfig.second, response.code(), System.currentTimeMillis() - startTime)

            if (response.isSuccessful) {
                val text = response.body()?.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
                if (!text.isNullOrBlank()) Result.success(text)
                else Result.failure(Exception("Empty AI response"))
            } else {
                if (shouldRetry(response.code())) {
                    if (response.code() == 429) ApiKeyManager.markKeyFailed()
                    Result.failure(Exception("Retryable error"))
                } else {
                    Result.failure(Exception("Permanent error"))
                }
            }
        }
        result ?: Result.failure(Exception(BUSY_MESSAGE))
    }

    private suspend fun <T> executeWithRetry(
        action: suspend (String, Pair<String, String>) -> Result<T>
    ): Result<T>? {
        val totalKeys = ApiKeyManager.getKeyCount()
        for (attempt in 1..totalKeys) {
            val apiKey = ApiKeyManager.getAvailableKey()
            if (apiKey.isBlank()) break

            for (config in configs) {
                try {
                    val result = action(apiKey, config)
                    if (result.isSuccess) return result
                    if (!result.exceptionOrNull()?.message?.contains("Retryable")!!) break
                } catch (e: Exception) {
                    Log.e("GeminiRepo", "Exception: ${e.message}")
                    if (e !is IOException && e !is SocketTimeoutException && e !is ConnectException) break
                }
            }
            ApiKeyManager.moveToNextKey()
            delay(200)
        }
        return null
    }

    private fun logApiCall(key: String, model: String, code: Int, duration: Long) {
        val maskedKey = if (key.length > 8) key.take(4) + "..." + key.takeLast(4) else key
        Log.d("GeminiRepo", "API CALL | Key: $maskedKey | Model: $model | Code: $code | Time: ${duration}ms")
    }

    private fun shouldRetry(code: Int) = code == 429 || code >= 500

    private fun getOfflineAnswer(query: String): String? {
        val q = query.lowercase()
        return when {
            q.contains("annapurna") && q.contains("permit") -> 
                "🌸 Namaste!\n━━━━━━━━━━━━━━━━━━\n📍 Destination: Annapurna\n━━━━━━━━━━━━━━━━━━\n✨ Overview: Essential permit info.\n━━━━━━━━━━━━━━━━━━\n💡 Travel Tips:\n• Need ACAP Permit (~3000 NPR)\n• Need TIMS Card\n━━━━━━━━━━━━━━━━━━\n🙏 Safe Journey ❤️"
            q.contains("pokhara") -> 
                "🌸 Namaste!\n━━━━━━━━━━━━━━━━━━\n📍 Destination: Pokhara\n━━━━━━━━━━━━━━━━━━\n✨ Overview: The city of lakes.\n━━━━━━━━━━━━━━━━━━\n🗺 Places: Phewa Lake, Davis Fall, Peace Pagoda\n━━━━━━━━━━━━━━━━━━\n🙏 Safe Journey ❤️"
            else -> null
        }
    }

    private fun cleanJsonResponse(text: String): String {
        var cleaned = text.trim()
        if (cleaned.startsWith("```json")) {
            cleaned = cleaned.removePrefix("```json").removeSuffix("```").trim()
        } else if (cleaned.startsWith("```")) {
            cleaned = cleaned.removePrefix("```").removeSuffix("```").trim()
        }
        return cleaned
    }
}
