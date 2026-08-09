package com.example.data.repository

import com.example.data.model.Guide
import com.example.data.model.Booking
import com.example.data.model.User
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

class AdminRepository {
    private val firestore = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    private fun getCurrentAdminId(): String = auth.currentUser?.uid ?: "unknown_admin"

    suspend fun getPendingGuides(): Result<List<Guide>> = withContext(Dispatchers.IO) {
        try {
            val snapshot = firestore.collection("guides")
                .whereIn("status", listOf("pending", "correction_required"))
                .get().await()
            val guides = snapshot.documents.map { doc -> mapDocToGuide(doc.id, doc) }
            Result.success(guides)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getGuideById(guideId: String): Result<Guide?> = withContext(Dispatchers.IO) {
        try {
            val doc = firestore.collection("guides").document(guideId).get().await()
            if (doc.exists()) {
                Result.success(mapDocToGuide(doc.id, doc))
            } else {
                Result.success(null)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun approveGuide(guideId: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            firestore.collection("guides").document(guideId).update(
                mapOf(
                    "status" to "approved",
                    "approvedBy" to getCurrentAdminId(),
                    "approvedAt" to System.currentTimeMillis()
                )
            ).await()
            firestore.collection("users").document(guideId).update("role", "GUIDE").await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun rejectGuide(guideId: String, reason: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            firestore.collection("guides").document(guideId).update(
                mapOf(
                    "status" to "rejected",
                    "rejectionReason" to reason,
                    "rejectedBy" to getCurrentAdminId(),
                    "rejectedAt" to System.currentTimeMillis()
                )
            ).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun requestMoreInfo(guideId: String, message: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            firestore.collection("guides").document(guideId).update(
                mapOf(
                    "status" to "correction_required",
                    "adminMessage" to message
                )
            ).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun suspendGuide(guideId: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            firestore.collection("guides").document(guideId).update("status", "suspended").await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteGuide(guideId: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            firestore.collection("guides").document(guideId).delete().await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getAllTourists(): Result<List<User>> = withContext(Dispatchers.IO) {
        try {
            val snapshot = firestore.collection("users").whereEqualTo("role", "TOURIST").get().await()
            val users = snapshot.toObjects(User::class.java)
            Result.success(users)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun suspendUser(userId: String, suspend: Boolean): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            firestore.collection("users").document(userId).update("isSuspended", suspend).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getStats(): Result<Map<String, Any>> = withContext(Dispatchers.IO) {
        try {
            val tourists = firestore.collection("users").whereEqualTo("role", "TOURIST").get().await().size()
            val allGuides = firestore.collection("guides").get().await()
            val pending = allGuides.documents.count { it.getString("status") == "pending" }
            val approved = allGuides.documents.count { it.getString("status") == "approved" }
            val rejected = allGuides.documents.count { it.getString("status") == "rejected" }
            val bookings = firestore.collection("bookings").get().await().size()
            
            Result.success(mapOf(
                "tourists" to tourists,
                "pendingGuides" to pending,
                "approvedGuides" to approved,
                "rejectedGuides" to rejected,
                "totalBookings" to bookings
            ))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getAllBookings(): Result<List<Booking>> = withContext(Dispatchers.IO) {
        try {
            val snapshot = firestore.collection("bookings").get().await()
            val bookings = snapshot.toObjects(Booking::class.java)
            Result.success(bookings)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun mapDocToGuide(id: String, doc: com.google.firebase.firestore.DocumentSnapshot): Guide {
        return Guide().apply {
            this.id = id
            this.fullName = doc.getString("fullName") ?: ""
            this.email = doc.getString("email") ?: ""
            this.phoneNumber = doc.getString("phoneNumber") ?: ""
            this.province = doc.getString("province") ?: ""
            this.district = doc.getString("district") ?: ""
            this.municipality = doc.getString("municipality") ?: ""
            this.ward = doc.getString("ward") ?: ""
            this.address = doc.getString("address") ?: ""
            this.experienceYears = doc.getLong("experienceYears")?.toInt() ?: 0
            this.languagesSpoken = doc.getString("languagesSpoken") ?: ""
            this.licenseNumber = doc.getString("licenseNumber") ?: ""
            this.citizenshipNumber = doc.getString("citizenshipNumber") ?: ""
            this.category = doc.getString("category") ?: ""
            this.dailyPrice = doc.getDouble("dailyPrice") ?: 0.0
            this.aboutMe = doc.getString("aboutMe") ?: ""
            this.profilePhotoUrl = doc.getString("profilePhotoUrl") ?: ""
            this.coverPhotoUrl = doc.getString("coverPhotoUrl") ?: ""
            this.citizenshipFrontUrl = doc.getString("citizenshipFrontUrl") ?: ""
            this.citizenshipBackUrl = doc.getString("citizenshipBackUrl") ?: ""
            this.licensePhotoUrl = doc.getString("licensePhotoUrl") ?: ""
            this.certificateUrls = doc.getString("certificateUrls") ?: ""
            this.galleryUrls = doc.getString("galleryUrls") ?: ""
            this.status = doc.getString("status") ?: "pending"
            this.rejectionReason = doc.getString("rejectionReason") ?: ""
            this.createdAt = doc.getLong("createdAt") ?: 0L
            this.toursCompleted = doc.getLong("toursCompleted")?.toInt() ?: 0
            this.income = doc.getDouble("income") ?: 0.0
            this.rating = doc.getDouble("rating") ?: 5.0
        }
    }
}
