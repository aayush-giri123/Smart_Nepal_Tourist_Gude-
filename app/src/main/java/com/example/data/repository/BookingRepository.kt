package com.example.data.repository

import com.example.data.local.RealmDatabase
import com.example.data.model.Booking
import com.example.data.model.Guide
import com.google.firebase.firestore.FirebaseFirestore
import io.realm.kotlin.ext.query
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.util.UUID

class BookingRepository {
    private val firestore = FirebaseFirestore.getInstance()
    private val realm = RealmDatabase.getRealm()

    suspend fun createBooking(booking: Booking): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val id = UUID.randomUUID().toString()
            booking.id = id
            firestore.collection("bookings").document(id).set(booking).await()
            realm.write { copyToRealm(booking) }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getBookingsForGuide(guideId: String): Result<List<Booking>> = withContext(Dispatchers.IO) {
        try {
            val snapshot = firestore.collection("bookings").whereEqualTo("guideId", guideId).get().await()
            val bookings = snapshot.toObjects(Booking::class.java)
            Result.success(bookings)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getBookingsForTourist(touristId: String): Result<List<Booking>> = withContext(Dispatchers.IO) {
        try {
            val snapshot = firestore.collection("bookings").whereEqualTo("touristId", touristId).get().await()
            val bookings = snapshot.toObjects(Booking::class.java)
            Result.success(bookings)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateBookingStatus(bookingId: String, status: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            firestore.collection("bookings").document(bookingId).update("status", status).await()
            
            if (status == "COMPLETED") {
                val doc = firestore.collection("bookings").document(bookingId).get().await()
                val guideId = doc.getString("guideId")
                val budget = doc.getDouble("budget") ?: 0.0
                
                if (guideId != null) {
                    val guideRef = firestore.collection("guides").document(guideId)
                    firestore.runTransaction { transaction ->
                        val snapshot = transaction.get(guideRef)
                        val completed = snapshot.getLong("toursCompleted") ?: 0
                        val income = snapshot.getDouble("income") ?: 0.0
                        transaction.update(guideRef, "toursCompleted", completed + 1)
                        transaction.update(guideRef, "income", income + budget)
                    }.await()
                }
            }

            realm.write {
                val existing = query<Booking>("id == $0", bookingId).first().find()
                existing?.let { it.status = status }
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
