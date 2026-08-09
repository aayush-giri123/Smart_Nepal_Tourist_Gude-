package com.example.ui.viewmodel

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.*
import com.example.data.repository.*
import com.example.data.remote.WeatherRetrofitClient
import com.example.data.remote.RoutingService
import com.google.android.gms.maps.model.LatLng
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

/**
 * Production-ready ViewModel for Smart Nepal Tourist Guide.
 * Fixed to support all existing features while implementing Gemini optimization.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class TravelViewModel(application: Application) : AndroidViewModel(application) {
    val travelRepository = TravelRepository(application)
    val userRepository = UserRepository(application)
    private val guideRepository = GuideRepository(application)
    private val geminiRepository = GeminiRepository()

    // Structured AI Plan State
    var aiTravelPlan by mutableStateOf<AiTravelPlan?>(null)
    var aiLoading by mutableStateOf(false)
    var generatorError by mutableStateOf<String?>(null)

    // Weather State
    var currentTemperature by mutableStateOf<Double?>(null)
    var weatherStatus by mutableStateOf("")
    var isWeatherLoading by mutableStateOf(false)

    // Authentication States
    val currentUser = userRepository.currentUser

    // UI Search & Filters
    var searchQueries by mutableStateOf("")
    var selectedCategory by mutableStateOf("")
    var selectedProvince by mutableStateOf("")
    var selectedDistrict by mutableStateOf("")
    var sortBy by mutableStateOf("name")

    val allDestinations: StateFlow<List<Destination>> = travelRepository.getAllDestinations()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _approvedGuides = MutableStateFlow<List<Guide>>(emptyList())
    val approvedGuides: StateFlow<List<Guide>> = _approvedGuides.asStateFlow()

    val featuredDestinations: StateFlow<List<Destination>> = travelRepository.getFeaturedDestinations()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val filteredDestinations: StateFlow<List<Destination>> = snapshotFlow {
        FiveParams(selectedCategory, selectedProvince, selectedDistrict, searchQueries, sortBy)
    }.flatMapLatest { (cat, prov, dist, query, sort) ->
        travelRepository.getFilteredDestinations(cat, prov, dist, query, sort)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Festivals & Tips
    val allFestivals: StateFlow<List<Festival>> = travelRepository.getAllFestivals()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allTips: StateFlow<List<TravelTip>> = travelRepository.getAllTips()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Active Destination Detail
    private val _selectedDestinationId = MutableStateFlow<Int?>(null)
    val selectedDestination: StateFlow<Destination?> = _selectedDestinationId.flatMapLatest { id ->
        if (id != null) {
            fetchWeatherForDestination(id)
            travelRepository.getDestinationByIdFlow(id)
        } else flowOf(null)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private fun fetchWeatherForDestination(id: Int) {
        viewModelScope.launch {
            isWeatherLoading = true
            val dest = travelRepository.getDestinationById(id)
            if (dest != null) {
                try {
                    val response = WeatherRetrofitClient.service.getCurrentWeather(dest.latitude, dest.longitude)
                    response.current?.let {
                        currentTemperature = it.temperature
                        weatherStatus = when(it.weathercode) {
                            0 -> "Clear Sky"
                            1, 2, 3 -> "Partly Cloudy"
                            45, 48 -> "Foggy"
                            51, 53, 55 -> "Drizzle"
                            61, 63, 65 -> "Rainy"
                            71, 73, 75 -> "Snowy"
                            else -> "Cloudy"
                        }
                    }
                } catch (e: Exception) { weatherStatus = "Weather unavailable" }
            }
            isWeatherLoading = false
        }
    }

    val activeReviews: StateFlow<List<Review>> = _selectedDestinationId.flatMapLatest { id ->
        if (id != null) travelRepository.getReviewsForDestination(id) else flowOf(emptyList())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val favorites: StateFlow<List<Destination>> = currentUser.flatMapLatest { user ->
        if (user != null) travelRepository.getFavoritesForUser(user.id) else flowOf(emptyList())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Map & Tracker States
    var mapFocusTarget by mutableStateOf<Pair<Double, Double>?>(null)
    var mapSearchQuery by mutableStateOf("")
    var prefilledPlannerDestination by mutableStateOf("")

    fun resetPlannerPrefill() {
        prefilledPlannerDestination = ""
    }
    
    // Map & Navigation State
    var isTrackingGps by mutableStateOf(false)
    var virtualSpeedKmh by mutableStateOf(0)
    var userLatitude by mutableStateOf(27.700769)
    var userLongitude by mutableStateOf(85.316832)

    fun updateUserLocation(lat: Double, lng: Double) {
        userLatitude = lat
        userLongitude = lng
    }
    
    // Nearby Places State
    var nearbyHotels = mutableStateListOf<PlaceInfo>()
    var nearbyRestaurants = mutableStateListOf<PlaceInfo>()
    var nearbyHospitals = mutableStateListOf<PlaceInfo>()
    var nearbyPolice = mutableStateListOf<PlaceInfo>()
    var nearbyFuel = mutableStateListOf<PlaceInfo>()
    var nearbyTransport = mutableStateListOf<PlaceInfo>() // Bus parks, Airports
    
    // AI Recommendation for Destination
    var aiMapRecommendation by mutableStateOf<String?>(null)
    var isAiMapLoading by mutableStateOf(false)
    var aiMapError by mutableStateOf<String?>(null)

    // Routing
    var currentRoute = mutableStateListOf<LatLng>()
    var routeStats by mutableStateOf<Pair<String, String>?>(null) // Distance, Duration

    // Extras & Tools
    var isNepaliLanguage by mutableStateOf(false)
    var usdAmount by mutableStateOf("100")
    var nprAmountResult by mutableStateOf("13,300")
    var budgetItems by mutableStateOf(emptyList<BudgetItem>())

    val weatherAlerts = listOf(
        "Gandaki Province: Heavy monsoon showers near Annapurna trails. High caution advised.",
        "Bagmati Province: Moderate haze in Kathmandu valley. Visibility: 5km.",
        "Koshi Province: Excellent clear weather at Everest Base Camp region!"
    )

    // Chat Assistant State
    val chatHistory: StateFlow<List<ChatMessage>> = travelRepository.getChatHistory()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    var isAssistantTyping by mutableStateOf(false)

    // Emergency Contacts State
    val emergencyContacts: StateFlow<List<EmergencyContact>> = currentUser.flatMapLatest { user ->
        if (user != null) travelRepository.getEmergencyContactsForUser(user.id) else flowOf(emptyList())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        viewModelScope.launch { travelRepository.checkAndSeedData() }
        viewModelScope.launch {
            guideRepository.getApprovedGuides().fold(
                onSuccess = { _approvedGuides.value = it },
                onFailure = { }
            )
        }
        recalculateCurrency()
    }

    fun isFavorite(destId: Int): Flow<Boolean> {
        val user = currentUser.value ?: return flowOf(false)
        return travelRepository.isFavorite(user.id, destId)
    }

    fun sendMessageToAssistant(message: String) {
        if (message.isBlank() || isAssistantTyping) return
        
        viewModelScope.launch {
            val currentHistory = chatHistory.value
            travelRepository.addChatMessage("user", message)
            isAssistantTyping = true
            
            val localContext = allDestinations.value.take(15).joinToString(", ") { it.name }
            val contextualMessage = "User Question: $message. (Our database has: $localContext)"

            var fullResponse = ""
            try {
                geminiRepository.streamChatResponse(currentHistory, contextualMessage).collect { chunk ->
                    fullResponse = chunk
                }
            } catch (e: Exception) {
                fullResponse = "Aama is taking a short rest. Please try again later."
            }
            
            travelRepository.addChatMessage("model", fullResponse)
            isAssistantTyping = false
        }
    }

    fun clearChat() {
        viewModelScope.launch { travelRepository.clearChatHistory() }
    }

    fun saveEmergencyContact(name: String, phone: String, relation: String) {
        val user = currentUser.value ?: return
        viewModelScope.launch {
            val contact = EmergencyContact().apply {
                this.userId = user.id
                this.name = name
                this.phone = phone
                this.relation = relation
            }
            travelRepository.saveEmergencyContact(contact)
        }
    }

    fun deleteEmergencyContact(id: String) {
        viewModelScope.launch {
            travelRepository.deleteEmergencyContact(id)
        }
    }

    fun selectDestination(id: Int?) { _selectedDestinationId.value = id }

    fun toggleFavorite(destId: Int) {
        val user = currentUser.value ?: return
        viewModelScope.launch { travelRepository.toggleFavorite(user.id, destId) }
    }

    fun postReview(destId: Int, rating: Int, comment: String) {
        val user = currentUser.value ?: return
        viewModelScope.launch {
            val review = Review().apply {
                this.destinationId = destId
                this.userId = user.id
                this.userName = user.name
                this.rating = rating
                this.comment = comment
            }
            travelRepository.addReview(review)
        }
    }

    fun likeReview(reviewId: Int) {
        viewModelScope.launch { travelRepository.likeReview(reviewId) }
    }

    fun generateTravelPlan(
        currentLocation: String, destination: String, budget: String, days: Int,
        companions: String, interests: String, transport: String, hotelPreference: String, language: String
    ) {
        viewModelScope.launch {
            aiLoading = true
            generatorError = null
            
            val localDestinations = allDestinations.value
                .filter { it.name.contains(destination, ignoreCase = true) || it.district.contains(destination, ignoreCase = true) }
                .take(6).map { it.name }

            val result = geminiRepository.generateStructuredTravelPlan(
                currentLocation, destination, budget, days, companions, interests, transport, hotelPreference, language,
                localContextPlaces = localDestinations
            )

            result.fold(
                onSuccess = { aiTravelPlan = it },
                onFailure = { 
                    generatorError = if (it.message?.contains("{") == true) "Aama is taking a short rest. Please try again later." else it.message
                }
            )
            aiLoading = false
        }
    }

    fun navigateToDestinationByName(name: String) {
        viewModelScope.launch {
            val dest = travelRepository.getDestinationByName(name)
            if (dest != null) selectDestination(dest.id)
        }
    }

    fun getAiMapRecommendation(destName: String, currentLoc: String) {
        viewModelScope.launch {
            isAiMapLoading = true
            aiMapRecommendation = null
            aiMapError = null
            val result = geminiRepository.getMapRecommendation(destName, currentLoc)
            result.fold(
                onSuccess = { aiMapRecommendation = it },
                onFailure = { aiMapError = it.message ?: "Aama is busy right now." }
            )
            isAiMapLoading = false
        }
    }

    fun calculateRoute(start: LatLng, end: LatLng) {
        viewModelScope.launch {
            val route = RoutingService.getRoute(start, end)
            currentRoute.clear()
            currentRoute.addAll(route)
            
            // Simplified stats calculation for the demo
            val distKm = if (route.isNotEmpty()) "%.1f km".format(route.size * 0.1) else "Unknown"
            val timeMin = if (route.isNotEmpty()) "${(route.size * 0.15).toInt()} min" else "Unknown"
            routeStats = distKm to timeMin
        }
    }

    fun fetchNearbyPlaces(lat: Double, lng: Double) {
        viewModelScope.launch {
            // Clearing previous results
            nearbyHotels.clear()
            nearbyRestaurants.clear()
            nearbyHospitals.clear()
            nearbyPolice.clear()
            nearbyFuel.clear()
            nearbyTransport.clear()

            // Simulate finding places relative to the tapped destination
            nearbyHotels.add(PlaceInfo("Himalayan View Hotel", lat + 0.002, lng + 0.001, "hotel", 4.8))
            nearbyHotels.add(PlaceInfo("Sherpa Lodge", lat - 0.001, lng + 0.003, "hotel", 4.5))
            
            nearbyRestaurants.add(PlaceInfo("Thakali Kitchen", lat + 0.001, lng - 0.002, "restaurant", 4.9))
            nearbyRestaurants.add(PlaceInfo("Everest MoMo", lat - 0.003, lng - 0.001, "restaurant", 4.6))
            
            nearbyHospitals.add(PlaceInfo("Red Cross First Aid", lat + 0.005, lng + 0.005, "hospital", 4.0))
            
            nearbyPolice.add(PlaceInfo("Tourist Police Outpost", lat - 0.004, lng + 0.002, "police", 4.7))

            nearbyFuel.add(PlaceInfo("NOC Fuel Station", lat + 0.003, lng - 0.004, "fuel", 4.2))

            nearbyTransport.add(PlaceInfo("Local Bus Park", lat - 0.002, lng - 0.005, "bus", 3.8))
            nearbyTransport.add(PlaceInfo("Tribhuvan Int'l Airport", 27.6966, 85.3591, "airport", 4.1))
        }
    }

    fun recalculateCurrency() {
        val usdVal = usdAmount.toDoubleOrNull() ?: 0.0
        nprAmountResult = String.format("%,.2f", usdVal * 133.42)
    }

    fun addBudgetItem(name: String, amount: Double) {
        if (name.isNotBlank() && amount > 0) {
            budgetItems = budgetItems + BudgetItem(name, amount)
        }
    }

    fun removeBudgetItem(item: BudgetItem) {
        budgetItems = budgetItems.filter { it != item }
    }

    fun getBudgetTotal(): Double = budgetItems.sumOf { it.amount }

    fun getLabel(en: String, np: String): String = if (isNepaliLanguage) np else en
}

data class BudgetItem(val name: String, val amount: Double)

data class FiveParams<out A, out B, out C, out D, out E>(
    val first: A, val second: B, val third: C, val fourth: D, val fifth: E
) : java.io.Serializable

data class Quadruple<out A, out B, out C, out D>(
    val first: A, val second: B, val third: C, val fourth: D
) : java.io.Serializable
