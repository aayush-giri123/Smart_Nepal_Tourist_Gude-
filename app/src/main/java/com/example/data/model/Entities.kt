package com.example.data.model

import io.realm.kotlin.types.RealmObject
import io.realm.kotlin.types.annotations.PrimaryKey
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
class User() : RealmObject {
    @PrimaryKey 
    var id: String = "" // Firebase UID
    var name: String = ""
    var email: String = ""
    var phone: String = ""
    var passwordHash: String = ""
    var profilePicUrl: String = ""
    var isEmailVerified: Boolean = false
    var points: Int = 100
    var role: String = "TOURIST" // TOURIST, GUIDE, ADMIN
    var province: String = ""
    var district: String = ""
    var registrationDate: Long = System.currentTimeMillis()
    var lastLogin: Long = System.currentTimeMillis()
    var isSuspended: Boolean = false
}

@JsonClass(generateAdapter = true)
class Guide() : RealmObject {
    @PrimaryKey
    var id: String = "" // Firebase UID
    var userId: String = ""
    var fullName: String = ""
    var dob: String = ""
    var gender: String = ""
    var phoneNumber: String = ""
    var email: String = ""
    var province: String = ""
    var district: String = ""
    var municipality: String = ""
    var ward: String = ""
    var address: String = ""
    var citizenshipNumber: String = ""
    var licenseNumber: String = ""
    var languagesSpoken: String = ""
    var experienceYears: Int = 0
    var category: String = "" // Trekking, City, Cultural, Adventure, Wildlife, Religious
    var dailyPrice: Double = 0.0
    var aboutMe: String = ""
    var emergencyContact: String = ""
    var profilePhotoUrl: String = ""
    var coverPhotoUrl: String = ""
    var citizenshipFrontUrl: String = ""
    var citizenshipBackUrl: String = ""
    var licensePhotoUrl: String = ""
    var certificateUrls: String = "" // CSV
    var galleryUrls: String = "" // CSV
    var latitude: Double = 27.7
    var longitude: Double = 85.3
    var status: String = "pending" // pending, approved, rejected, suspended, correction_required
    var rejectionReason: String = ""
    var adminMessage: String = ""
    var approvedBy: String = ""
    var approvedAt: Long = 0
    var rejectedBy: String = ""
    var rejectedAt: Long = 0
    var isAvailable: Boolean = true
    var rating: Double = 5.0
    var reviewCount: Int = 0
    var toursCompleted: Int = 0
    var income: Double = 0.0
    var createdAt: Long = System.currentTimeMillis()
}

@JsonClass(generateAdapter = true)
class Booking() : RealmObject {
    @PrimaryKey
    var id: String = ""
    var touristId: String = ""
    var touristName: String = ""
    var touristPhone: String = ""
    var guideId: String = ""
    var guideName: String = ""
    var destination: String = ""
    var startDate: String = ""
    var endDate: String = ""
    var travelDate: String = "" // Keeping for compatibility
    var durationDays: Int = 1
    var numberOfTravelers: Int = 1
    var meetingLocation: String = ""
    var specialRequest: String = ""
    var budget: Double = 0.0
    var status: String = "PENDING" // PENDING, ACCEPTED, REJECTED, COMPLETED, CANCELLED
    var createdAt: Long = System.currentTimeMillis()
}

@JsonClass(generateAdapter = true)
class GuideReview() : RealmObject {
    @PrimaryKey
    var id: String = ""
    var guideId: String = ""
    var userId: String = ""
    var userName: String = ""
    var userPhotoUrl: String = ""
    var rating: Int = 0
    var comment: String = ""
    var timestamp: Long = System.currentTimeMillis()
}

@JsonClass(generateAdapter = true)
class Notification() : RealmObject {
    @PrimaryKey
    var id: String = ""
    var userId: String = "" // Recipient
    var title: String = ""
    var message: String = ""
    var type: String = "" // booking, review, system
    var timestamp: Long = System.currentTimeMillis()
    var isRead: Boolean = false
}

@JsonClass(generateAdapter = true)
class Destination() : RealmObject {
    @PrimaryKey
    var id: Int = 0
    var name: String = ""
    var nameNp: String = ""
    var description: String = ""
    var descriptionNp: String = ""
    var category: String = "" 
    var district: String = ""
    var province: String = "" 
    var elevation: String = ""
    var bestSeason: String = ""
    var entryFee: String = ""
    var openingHours: String = ""
    var imageGalleryCsv: String = "" 
    var hotelsCsv: String = ""
    var restaurantsCsv: String = ""
    var hospitalsCsv: String = ""
    var emergencyContactsCsv: String = ""
    var averageRating: Double = 4.5
    var reviewsCount: Int = 12
    var budgetLevel: String = "Medium"
    var latitude: Double = 27.7
    var longitude: Double = 85.3
}

@JsonClass(generateAdapter = true)
class Review() : RealmObject {
    @PrimaryKey
    var id: Int = 0
    var destinationId: Int = 0
    var userId: String = ""
    var userName: String = ""
    var rating: Int = 0
    var comment: String = ""
    var timestamp: Long = System.currentTimeMillis()
    var likes: Int = 0
    var imageUrl: String = ""
}

@JsonClass(generateAdapter = true)
class Favorite() : RealmObject {
    @PrimaryKey
    var id: Int = 0
    var userId: String = ""
    var destinationId: Int = 0
    var travelListName: String = "My Favorites"
}

@JsonClass(generateAdapter = true)
class Festival() : RealmObject {
    @PrimaryKey
    var id: Int = 0
    var name: String = ""
    var nameNp: String = ""
    var description: String = ""
    var descriptionNp: String = ""
    var date: String = ""
    var significance: String = ""
    var month: String = ""
    var alertEnabled: Boolean = true
}

@JsonClass(generateAdapter = true)
class TravelTip() : RealmObject {
    @PrimaryKey
    var id: Int = 0
    var title: String = ""
    var titleNp: String = ""
    var content: String = ""
    var contentNp: String = ""
    var category: String = ""
}

@JsonClass(generateAdapter = true)
class TripPlan() : RealmObject {
    @PrimaryKey
    var id: Int = 0
    var userId: String = ""
    var title: String = ""
    var destination: String = ""
    var durationDays: Int = 0
    var budget: Double = 0.0
    var travelStyle: String = ""
    var generatedItinerary: String = ""
    var estimatedCostBreakdown: String = ""
    var packingSuggestions: String = ""
    var foodRecommendations: String = ""
    var createdAt: Long = System.currentTimeMillis()
}

@JsonClass(generateAdapter = true)
class EmergencyContact() : RealmObject {
    @PrimaryKey
    var id: String = java.util.UUID.randomUUID().toString()
    var userId: String = ""
    var name: String = ""
    var phone: String = ""
    var relation: String = ""
}

data class PlaceInfo(
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val type: String,
    val rating: Double = 0.0,
    val address: String = ""
)
