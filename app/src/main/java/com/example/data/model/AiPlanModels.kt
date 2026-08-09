package com.example.data.model

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class AiTravelPlan(
    val tripTitle: String = "",
    val shortSummary: String = "",
    val itinerary: List<DayPlan> = emptyList(),
    val estimatedBudget: String = "",
    val estimatedDailyCost: String = "",
    val suggestedHotels: List<String> = emptyList(),
    val suggestedRestaurants: List<String> = emptyList(),
    val nearbyAttractions: List<String> = emptyList(),
    val packingList: List<String> = emptyList(),
    val travelTips: List<String> = emptyList(),
    val culturalEtiquette: List<String> = emptyList(),
    val emergencyContacts: String = "",
    val bestVisitingTime: String = ""
)

@JsonClass(generateAdapter = true)
data class DayPlan(
    val day: Int,
    val title: String,
    val activities: List<ActivityDetails>
)

@JsonClass(generateAdapter = true)
data class ActivityDetails(
    val time: String, // e.g. "Morning", "Afternoon", "Evening"
    val activity: String,
    val description: String
)
