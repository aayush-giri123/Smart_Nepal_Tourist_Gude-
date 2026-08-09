package com.example.data.repository

import android.content.Context
import android.util.Log
import com.example.data.local.RealmDatabase
import com.example.data.model.*
import com.google.firebase.firestore.FirebaseFirestore
import io.realm.kotlin.MutableRealm
import io.realm.kotlin.UpdatePolicy
import io.realm.kotlin.ext.query
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.io.IOException

class TravelRepository(private val context: Context) {
    private val realm = RealmDatabase.getRealm()
    private val firestore = FirebaseFirestore.getInstance()
    private val destinationsCollection = firestore.collection("destinations")

    private data class SeedPlace(
        val name: String,
        val nameNp: String,
        val district: String,
        val province: String,
        val category: String,
        val lat: Double,
        val lng: Double,
        val elevation: String,
        val fee: String,
        val desc: String,
        val descNp: String,
        val assetPath: String,
        val hotels: String = "Hotel Everest, Himalayan Lodge, Sherpa Home",
        val restaurants: String = "Thakali Kitchen, Yak Cafe, Local Sherpa Tea House",
        val imageCsv: String = ""
    )

    private fun readAssetFile(path: String): String {
        return try {
            context.assets.open(path).bufferedReader().use { it.readText() }
        } catch (e: IOException) {
            ""
        }
    }

    suspend fun checkAndSeedData() {
        realm.write {
            // Clean up any accidentally seeded files (like readme.md)
            val filesAsDestinations = query<Destination>("name CONTAINS '.'").find()
            delete(filesAsDestinations)

            val assetManager = context.assets
            val districts = assetManager.list("") ?: emptyArray()
            var currentId = query<Destination>().find().maxOfOrNull { it.id } ?: 0

            Log.d("TravelRepo", "Found districts in assets: ${districts.joinToString()}")

            districts.forEach { districtName ->
                // Skip non-geographic folders or common system folders and any files with extensions
                if (districtName.contains(".") || districtName in listOf("webkit", "images", "fonts", "sounds", "SplashScreen2", "SplashScree2")) return@forEach
                
                val placesInDistrict = assetManager.list(districtName) ?: emptyArray()
                Log.d("TravelRepo", "Scanning district: $districtName, found places: ${placesInDistrict.joinToString()}")

                placesInDistrict.forEach { placeName ->
                    // Skip files (anything with an extension like .md, .txt, .png, etc)
                    if (placeName.contains(".")) return@forEach

                    val assetPath = "$districtName/$placeName"
                    val existing = query<Destination>("name == $0", placeName).first().find()
                    
                    // Discover files in the folder
                    val allFiles = assetManager.list(assetPath) ?: emptyArray()
                    
                    // Look for description in any .txt file or README
                    var description = readAssetFile("$assetPath/description.txt")
                    if (description.isBlank()) {
                        description = readAssetFile("$assetPath/README.txt")
                    }
                    if (description.isBlank()) {
                        // Fallback: Use the first .txt file found in the folder
                        val txtFile = allFiles.firstOrNull { it.endsWith(".txt") }
                        if (txtFile != null) description = readAssetFile("$assetPath/$txtFile")
                    }
                    
                    // Discover images dynamically (any .png, .jpg, .jpeg)
                    val imageFiles = allFiles.filter { 
                        it.endsWith(".png", ignoreCase = true) || 
                        it.endsWith(".jpg", ignoreCase = true) || 
                        it.endsWith(".jpeg", ignoreCase = true) 
                    }
                    
                    val constructedImages = if (imageFiles.isNotEmpty()) {
                        imageFiles.joinToString(",") { "file:///android_asset/$assetPath/$it" }
                    } else {
                        // Fallback
                        "file:///android_asset/$assetPath/img.png"
                    }

                    if (existing == null) {
                        currentId++
                        Log.d("TravelRepo", "Seeding new place: $placeName in $districtName (ID: $currentId)")
                        
                        // Add a tiny random offset to district coords so they don't overlap perfectly
                        val center = getDistrictCenter(districtName)
                        val jitterLat = (Math.random() - 0.5) * 0.08
                        val jitterLng = (Math.random() - 0.5) * 0.08
                        
                        copyToRealm(Destination().apply {
                            id = currentId
                            name = placeName
                            nameNp = ""
                            district = districtName
                            province = getProvinceForDistrict(districtName)
                            
                            category = when {
                                placeName.contains("Temple", true) || placeName.contains("Gompa", true) || 
                                placeName.contains("Stupa", true) || placeName.contains("Monastery", true) -> "Religious"
                                placeName.contains("Himal", true) || placeName.contains("Base Camp", true) || 
                                placeName.contains("Peak", true) || placeName.contains("Trek", true) -> "Adventure"
                                placeName.contains("Valley", true) || placeName.contains("Lake", true) || 
                                placeName.contains("Park", true) || placeName.contains("River", true) -> "Nature"
                                placeName.contains("Museum", true) || placeName.contains("Durbar", true) || 
                                placeName.contains("Square", true) || placeName.contains("Fort", true) -> "Historical"
                                else -> "Must Visit"
                            }

                            latitude = center.first + jitterLat
                            longitude = center.second + jitterLng
                            elevation = "Unknown"
                            entryFee = "Free"
                            this.description = description
                            descriptionNp = ""
                            imageGalleryCsv = constructedImages
                            hotelsCsv = "Local Lodges"
                            restaurantsCsv = "Local Eateries"
                            hospitalsCsv = "District Hospital"
                            emergencyContactsCsv = "Police: 100"
                            averageRating = 4.5
                            reviewsCount = 0
                        }, UpdatePolicy.ALL)
                    } else {
                        Log.d("TravelRepo", "Updating existing place: $placeName")
                        existing.description = description
                        existing.imageGalleryCsv = constructedImages
                        existing.district = districtName
                        existing.province = getProvinceForDistrict(districtName)
                        
                        // Force update coordinates to the correct district-wise centers
                        val center = getDistrictCenter(districtName)
                        existing.latitude = center.first + (Math.random() - 0.5) * 0.08
                        existing.longitude = center.second + (Math.random() - 0.5) * 0.08

                        // Update category for existing places
                        existing.category = when {
                            placeName.contains("Temple", true) || placeName.contains("Gompa", true) || 
                            placeName.contains("Stupa", true) || placeName.contains("Monastery", true) ||
                            placeName.contains("Church", true) || placeName.contains("Masjid", true) -> "Religious"
                            
                            placeName.contains("Himal", true) || placeName.contains("Base Camp", true) || 
                            placeName.contains("Peak", true) || placeName.contains("Trek", true) ||
                            placeName.contains("Paragliding", true) || placeName.contains("Bungee", true) -> "Adventure"
                            
                            placeName.contains("Valley", true) || placeName.contains("Lake", true) || 
                            placeName.contains("Park", true) || placeName.contains("River", true) ||
                            placeName.contains("Waterfall", true) || placeName.contains("Cave", true) -> "Nature"
                            
                            placeName.contains("Museum", true) || placeName.contains("Durbar", true) || 
                            placeName.contains("Square", true) || placeName.contains("Fort", true) ||
                            placeName.contains("Heritage", true) -> "Historical"
                            
                            else -> "Popular" // Default to Popular instead of Must Visit
                        }
                    }
                }
            }
            seedAdditionalData()
        }

        CoroutineScope(Dispatchers.IO).launch {
            syncToFirestore()
        }
    }

    private fun getDistrictCenter(district: String): Pair<Double, Double> {
        return when (district.lowercase()) {
            "kathmandu" -> 27.7172 to 85.3240
            "lalitpur" -> 27.6588 to 85.3247
            "bhaktapur" -> 27.6710 to 85.4298
            "kaski" -> 28.2096 to 83.9856
            "mustang" -> 28.7847 to 83.7547
            "manang" -> 28.6667 to 84.0000
            "gorkha" -> 28.0000 to 84.6333
            "solukhumbu" -> 27.5000 to 86.7000
            "dolpa" -> 29.0000 to 82.9000
            "humla" -> 29.9667 to 81.8333
            "jumla" -> 29.2747 to 82.1838
            "mugu" -> 29.5833 to 82.1667
            "surkhet" -> 28.5906 to 81.6058
            "jhapa" -> 26.5500 to 87.9000
            "ilam" -> 26.9113 to 87.9237
            "bara" -> 27.0000 to 84.9500
            "dang" -> 28.0500 to 82.3000
            "dailekh" -> 28.8333 to 81.7083
            "jajarkot" -> 28.7500 to 82.2000
            "kalikot" -> 29.1333 to 81.6167
            "salyan" -> 28.3667 to 82.1667
            "rukum west" -> 28.6333 to 82.4667
            "lamjung" -> 28.2167 to 84.3833
            "baglung" -> 28.2718 to 83.5915
            "chitwan" -> 27.5833 to 84.5000
            "sankhuwasabha" -> 27.5000 to 87.2000
            "taplejung" -> 27.3500 to 87.6667
            "dhankuta" -> 26.9833 to 87.3333
            "sunsari" -> 26.6000 to 87.1667
            "rautahat" -> 26.8500 to 85.3167
            "sarlahi" -> 26.8667 to 85.5500
            "mahottari" -> 26.8333 to 85.8000
            "dhanusha" -> 26.7167 to 85.9500
            "siraha" -> 26.6500 to 86.2000
            "saptari" -> 26.5833 to 86.7500
            "parsa" -> 27.0167 to 84.8667
            "kapilvastu" -> 27.6000 to 83.0000
            "arghakhanchi" -> 27.9500 to 83.0833
            "gulmi" -> 28.1000 to 83.2500
            "palpa" -> 27.8667 to 83.5500
            "pyuthan" -> 28.1333 to 82.8833
            "eastern rukum" -> 28.6200 to 82.9100
            "myagdi" -> 28.3333 to 83.5000
            "parbat" -> 28.2167 to 83.6667
            "syangja" -> 28.1000 to 83.8333
            "tanahun" -> 28.0000 to 84.2833
            "nawalpur" -> 27.6167 to 84.1167
            "kavrepalanchok" -> 27.5500 to 85.5500
            "bardiya" -> 28.2167 to 81.3333
            "pansthar" -> 27.2000 to 87.8333
            "terhathum" -> 27.2167 to 87.5833
            "sankhuwasabha" -> 27.5000 to 87.2000
            "bhojpur" -> 27.1700 to 87.0500
            "khotang" -> 27.2000 to 86.8333
            "okhaldhunga" -> 27.3167 to 86.5000
            "udayapur" -> 26.9167 to 86.5000
            "morang" -> 26.6667 to 87.4167
            "palpa" -> 27.8667 to 83.5500
            "rupandehi" -> 27.5000 to 83.4500
            "jajarkot" -> 28.7500 to 82.2000
            "rukum west" -> 28.6333 to 82.4667
            "nuwakot" -> 27.9167 to 85.1667
            "dhading" -> 27.8500 to 84.9167
            "makwanpur" -> 27.4167 to 85.0333
            "ramechhap" -> 27.3333 to 86.0833
            "dolakha" -> 27.6667 to 86.1667
            "sindhupalchok" -> 27.8333 to 85.6667
            "sindhuli" -> 27.2500 to 85.9167
            "banke" -> 28.1667 to 81.6667
            "parasi" -> 27.5300 to 83.7000
            "kailali" -> 28.6667 to 80.6667
            "kanchanpur" -> 28.8333 to 80.2000
            "dadeldhura" -> 29.3000 to 80.5833
            "baitadi" -> 29.5000 to 80.5000
            "darchula" -> 29.8333 to 80.5667
            "doti" -> 29.2500 to 80.9167
            "achham" -> 29.1167 to 81.3000
            "bajhang" -> 29.5500 to 81.2000
            "bajura" -> 29.5000 to 81.5667
            else -> 27.7000 to 85.3333 // Default Kathmandu
        }
    }

    private fun getProvinceForDistrict(district: String): String {
        return when (district.lowercase()) {
            "kaski", "gorkha", "baglung", "lamjung", "manang", "myagdi", "parbat", "syangja", "tanahun", "mustang", "nawalpur" -> "Gandaki Province"
            "kathmandu", "lalitpur", "bhaktapur", "kavrepalanchok", "chitwan", "nuwakot", "dhading", "makwanpur", "ramechhap", "dolakha", "sindhupalchok", "sindhuli" -> "Bagmati Province"
            "ilam", "jhapa", "sunsari", "dhankuta", "pansthar", "taplejung", "terhathum", "solukhumbu", "sankhuwasabha", "bhojpur", "khotang", "okhaldhunga", "udayapur", "morang" -> "Koshi Province"
            "dhanusha", "mahottari", "saptari", "sarlahi", "siraha", "bara", "parsa", "rautahat" -> "Madhesh Province"
            "arghakhanchi", "bardiya", "dang", "eastern rukum", "gulmi", "kapilvastu", "pyuthan", "palpa", "rupandehi", "banke", "parasi" -> "Lumbini Province"
            "dolpa", "humla", "jumla", "mugu", "salyan", "dailekh", "kalikot", "surkhet", "jajarkot", "rukum west" -> "Karnali Province"
            "kailali", "kanchanpur", "dadeldhura", "baitadi", "darchula", "doti", "achham", "bajhang", "bajura" -> "Sudurpashchim Province"
            else -> "Nepal"
        }
    }


    private suspend fun syncToFirestore() {
        try {
            val snapshot = destinationsCollection.get().await()
            val allLocal = realm.query<Destination>().find()
            allLocal.forEach { local ->
                val data = hashMapOf(
                    "id" to local.id, "name" to local.name, "nameNp" to local.nameNp,
                    "district" to local.district, "province" to local.province, "category" to local.category,
                    "latitude" to local.latitude, "longitude" to local.longitude, "elevation" to local.elevation,
                    "entryFee" to local.entryFee, "description" to local.description, "descriptionNp" to local.descriptionNp,
                    "imageGalleryCsv" to local.imageGalleryCsv, "hotelsCsv" to local.hotelsCsv, "restaurantsCsv" to local.restaurantsCsv,
                    "averageRating" to local.averageRating, "reviewsCount" to local.reviewsCount
                )
                destinationsCollection.document(local.id.toString()).set(data).await()
            }
        } catch (e: Exception) { }
    }

    private fun MutableRealm.seedAdditionalData() {
        val festivals = listOf(
            Festival().apply { id = 1; name = "Dashain"; nameNp = "दशैं"; date = "October"; description = "The biggest festival of Nepal, celebrating the victory of good over evil." },
            Festival().apply { id = 2; name = "Tihar"; nameNp = "तिहार"; date = "November"; description = "The festival of lights, honoring crows, dogs, cows, and the bond between brothers and sisters." },
            Festival().apply { id = 3; name = "Maha Shivaratri"; nameNp = "महा शिवरात्रि"; date = "February/March"; description = "A major Hindu festival in honor of Lord Shiva, celebrated at Pashupatinath Temple." },
            Festival().apply { id = 4; name = "Holi"; nameNp = "होली"; date = "March"; description = "The festival of colors, marking the arrival of spring." },
            Festival().apply { id = 5; name = "Chhath"; nameNp = "छठ"; date = "November"; description = "Dedicated to the Sun God, celebrated primarily in the Terai region." },
            Festival().apply { id = 6; name = "Buddha Jayanti"; nameNp = "बुद्ध जयन्ती"; date = "May"; description = "Celebrating the birth, enlightenment, and death of Gautama Buddha." },
            Festival().apply { id = 7; name = "Lhosar"; nameNp = "ल्होसार"; date = "February"; description = "Tibetan New Year, celebrated by many ethnic groups in the mountain regions." },
            Festival().apply { id = 8; name = "Maghe Sankranti"; nameNp = "माघे संक्रान्ति"; date = "January"; description = "Marking the transition of the sun into Capricorn, celebrated with special sweets and holy baths." }
        )
        festivals.forEach { copyToRealm(it, UpdatePolicy.ALL) }

        val tips = listOf(
            TravelTip().apply { id = 1; title = "Altitude Sickness"; titleNp = "लेक लाग्ने"; content = "Stay hydrated and ascend slowly. If you feel symptoms, descend immediately."; category = "Safety" },
            TravelTip().apply { id = 2; title = "Dress Modestly"; titleNp = "साधारण पोशाक"; content = "When visiting temples or rural areas, cover your shoulders and knees to respect local culture."; category = "Culture" },
            TravelTip().apply { id = 3; title = "Carry Cash"; titleNp = "नगद बोक्नुहोस्"; content = "ATMs are rare in remote trekking regions. Always carry enough NPR for your daily needs."; category = "Finance" },
            TravelTip().apply { id = 4; title = "Eco-Friendly Travel"; titleNp = "पर्यावरण मैत्री"; content = "Dispose of waste properly. Pack out everything you pack in to keep the mountains clean."; category = "Environment" },
            TravelTip().apply { id = 5; title = "Hire Licensed Guides"; titleNp = "लाइसेन्स प्राप्त गाइड"; content = "Always hire guides registered with the government for a safer and more informative journey."; category = "Safety" }
        )
        tips.forEach { copyToRealm(it, UpdatePolicy.ALL) }

        seedInitialReviews()
    }

    private fun MutableRealm.seedInitialReviews() {
        val existingReviews = query<Review>().find()
        if (existingReviews.isEmpty()) {
            val reviews = listOf(
                Review().apply { 
                    id = 1; destinationId = 1; userId = "demo_user"; userName = "Aarav Sharma"
                    rating = 5; comment = "Absolutely breathtaking! The water of Phoksundo Lake is like nothing I've ever seen."; likes = 12 
                },
                Review().apply { 
                    id = 2; destinationId = 1; userId = "demo_user2"; userName = "Sarah Jenkins"
                    rating = 4; comment = "The trek was challenging but every step was worth it for this view."; likes = 8 
                },
                Review().apply { 
                    id = 3; destinationId = 2; userId = "demo_user3"; userName = "Bijay Tamang"
                    rating = 5; comment = "Sinja Valley is a hidden gem. So much history and culture here."; likes = 15 
                }
            )
            reviews.forEach { copyToRealm(it) }
        }
    }

    fun getAllDestinations(): Flow<List<Destination>> = realm.query<Destination>().asFlow().map { it.list }
    fun getFilteredDestinations(category: String, province: String, district: String, search: String, sortBy: String): Flow<List<Destination>> {
        val queryParts = mutableListOf<String>()
        val args = mutableListOf<Any>()

        if (search.isNotBlank()) {
            queryParts.add("(name CONTAINS[c] \$0 OR district CONTAINS[c] \$0 OR province CONTAINS[c] \$0 OR category CONTAINS[c] \$0)")
            args.add(search)
        }
        
        if (category.isNotBlank()) {
            queryParts.add("category == \$${args.size}")
            args.add(category)
        }
        
        if (province.isNotBlank()) {
            queryParts.add("province == \$${args.size}")
            args.add(province)
        }
        
        if (district.isNotBlank()) {
            queryParts.add("district == \$${args.size}")
            args.add(district)
        }

        val baseQuery = if (queryParts.isEmpty()) {
            realm.query<Destination>()
        } else {
            realm.query<Destination>(queryParts.joinToString(" AND "), *args.toTypedArray())
        }

        return when (sortBy) {
            "rating" -> baseQuery.sort("averageRating", io.realm.kotlin.query.Sort.DESCENDING)
            else -> baseQuery.sort("name", io.realm.kotlin.query.Sort.ASCENDING)
        }.asFlow().map { it.list }
    }
    fun getFeaturedDestinations(): Flow<List<Destination>> = realm.query<Destination>("averageRating >= 4.5").asFlow().map { it.list }
    fun getDestinationByIdFlow(id: Int): Flow<Destination?> = realm.query<Destination>("id == $0", id).asFlow().map { it.list.firstOrNull() }
    suspend fun getDestinationById(id: Int): Destination? = realm.query<Destination>("id == $0", id).first().find()
    fun getReviewsForDestination(id: Int): Flow<List<Review>> = realm.query<Review>("destinationId == $0", id).asFlow().map { it.list }
    suspend fun addReview(review: Review) { realm.write { val maxId = query<Review>().find().maxByOrNull { it.id }?.id ?: 0; review.id = maxId + 1; copyToRealm(review) } }
    suspend fun likeReview(id: Int) { realm.write { query<Review>("id == $0", id).first().find()?.let { it.likes++ } } }
    fun getFavoritesForUser(userId: String): Flow<List<Destination>> = realm.query<Favorite>("userId == $0", userId).asFlow().map { f -> val ids = f.list.map { it.destinationId }; realm.query<Destination>("id IN $0", ids).find() }
    fun isFavorite(userId: String, destId: Int): Flow<Boolean> = realm.query<Favorite>("userId == $0 AND destinationId == $1", userId, destId).asFlow().map { it.list.isNotEmpty() }
    suspend fun toggleFavorite(userId: String, destId: Int) { realm.write { query<Favorite>("userId == $0 AND destinationId == $1", userId, destId).first().find()?.let { delete(it) } ?: run { val maxId = query<Favorite>().find().maxOfOrNull { it.id } ?: 0; copyToRealm(Favorite().apply { id = (maxId as? Int ?: 0) + 1; this.userId = userId; this.destinationId = destId }) } } }
    suspend fun getDestinationByName(name: String): Destination? = realm.query<Destination>("name CONTAINS[c] $0", name).first().find()

    fun getAllFestivals(): Flow<List<Festival>> = realm.query<Festival>().asFlow().map { it.list }
    fun getAllTips(): Flow<List<TravelTip>> = realm.query<TravelTip>().asFlow().map { it.list }
    fun getTripPlansForUser(userId: String): Flow<List<TripPlan>> = realm.query<TripPlan>("userId == $0", userId).asFlow().map { it.list }
    suspend fun saveTripPlan(plan: TripPlan) { realm.write { copyToRealm(plan) } }
    suspend fun deleteTripPlan(id: Int) { realm.write { query<TripPlan>("id == $0", id).first().find()?.let { delete(it) } } }
    fun getChatHistory(): Flow<List<ChatMessage>> = realm.query<ChatMessage>().sort("timestamp", io.realm.kotlin.query.Sort.ASCENDING).asFlow().map { it.list }
    suspend fun addChatMessage(role: String, content: String, isVoice: Boolean = false) { realm.write { copyToRealm(ChatMessage().apply { this.role = role; this.content = content; this.isVoice = isVoice; this.timestamp = System.currentTimeMillis() }) } }
    suspend fun clearChatHistory() { realm.write { delete(query<ChatMessage>().find()) } }

    // Emergency Contacts
    fun getEmergencyContactsForUser(userId: String): Flow<List<EmergencyContact>> = 
        realm.query<EmergencyContact>("userId == $0", userId).asFlow().map { it.list }
    
    suspend fun saveEmergencyContact(contact: EmergencyContact) {
        realm.write { copyToRealm(contact, UpdatePolicy.ALL) }
    }
    
    suspend fun deleteEmergencyContact(id: String) {
        realm.write { query<EmergencyContact>("id == $0", id).first().find()?.let { delete(it) } }
    }
}
