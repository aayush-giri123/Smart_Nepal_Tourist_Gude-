package com.example.data.repository

import com.example.BuildConfig
import com.example.data.model.*
import com.example.data.remote.*
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withContext
import android.util.Log

class OpenAiRepository {
    private val apiService = OpenAiRetrofitClient.service
    private val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
    private val planAdapter = moshi.adapter(AiTravelPlan::class.java)

    private val apiKey: String
        get() = "Bearer ${BuildConfig.OPENAI_API_KEY}"

    suspend fun generateTravelPlan(
        destination: String,
        days: Int,
        budget: String
    ): Result<AiTravelPlan> = withContext(Dispatchers.IO) {
        val key = BuildConfig.OPENAI_API_KEY
        if (key.isBlank() || key.contains("YOUR_")) {
             return@withContext Result.failure(Exception("Missing OpenAI API Key. Please update .env and rebuild."))
        }

        val prompt = """
            Generate a detailed travel plan for $destination in Nepal for $days days with a budget of $budget.
            Return ONLY raw JSON following this structure:
            {
              "tripTitle": "Adventure to $destination",
              "itinerary": [
                {
                  "day": 1,
                  "title": "Arrival",
                  "activities": [
                    { "time": "Morning", "activity": "Check-in", "description": "Arrive and settle" }
                  ]
                }
              ],
              "estimatedBudget": "$budget",
              "suggestedHotels": ["Hotel 1"],
              "suggestedRestaurants": ["Restaurant 1"],
              "nearbyAttractions": ["Place 1"],
              "packingList": ["Item 1"],
              "travelTips": ["Tip 1"],
              "emergencyContacts": "Police: 100",
              "bestVisitingTime": "Autumn"
            }
        """.trimIndent()
        
        val request = OpenAiRequest(
            messages = listOf(
                OpenAiMessage("system", "You are a professional Nepal travel planner. Return ONLY JSON."),
                OpenAiMessage("user", prompt)
            ),
            response_format = OpenAiResponseFormat("json_object")
        )

        try {
            val response = apiService.getChatCompletion("Bearer $key", request)
            val jsonText = response.choices.firstOrNull()?.message?.content
            if (jsonText != null) {
                val plan = planAdapter.fromJson(jsonText)
                if (plan != null) return@withContext Result.success(plan)
            }
            Result.failure(Exception("Empty Response from OpenAI"))
        } catch (e: Exception) {
            Log.e("OpenAiRepo", "Error: ${e.message}")
            Result.failure(e)
        }
    }

    suspend fun getChatResponse(history: List<ChatMessage>, userMessage: String): Flow<String> = flow {
        val key = BuildConfig.OPENAI_API_KEY
        if (key.isBlank() || key.contains("YOUR_")) {
            emit("Namaste! Please add your OpenAI API Key to the .env file and Rebuild the project to talk with me.")
            return@flow
        }

        val messages = history.takeLast(10).map { 
            OpenAiMessage(if (it.role == "user") "user" else "assistant", it.content)
        } + OpenAiMessage("user", userMessage)

        val request = OpenAiRequest(
            messages = listOf(OpenAiMessage("system", "You are Aama, a wise Nepal Travel Guide. Speak with warmth and expertise about Nepal tourism, permits, and culture.")) + messages
        )

        try {
            val response = apiService.getChatCompletion("Bearer $key", request)
            val text = response.choices.firstOrNull()?.message?.content
            if (text != null) emit(text) else emit("I am lost for words, child. Try again.")
        } catch (e: Exception) {
            Log.e("OpenAiRepo", "Chat Error: ${e.message}")
            emit("Connection Error: ${e.message}. Please verify your OpenAI key is active and has credits.")
        }
    }
}
