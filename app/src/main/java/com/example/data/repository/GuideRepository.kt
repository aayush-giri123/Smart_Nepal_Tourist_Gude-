package com.example.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import com.example.data.local.RealmDatabase
import com.example.data.model.Guide
import com.example.data.model.GuideReview
import com.example.data.remote.CloudinaryHelper
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import io.realm.kotlin.ext.query
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await
import java.io.File
import java.io.FileOutputStream

class GuideRepository(private val context: Context) {
    private val realm = RealmDatabase.getRealm()
    private val firebaseAuth = FirebaseAuth.getInstance()
    private val firestore = FirebaseFirestore.getInstance()

    private val _currentGuide = MutableStateFlow<Guide?>(null)
    val currentGuide: StateFlow<Guide?> = _currentGuide.asStateFlow()

    private var profileListener: ListenerRegistration? = null

    init {
        CloudinaryHelper.init(context)
        firebaseAuth.currentUser?.let { fbUser ->
            startProfileListener(fbUser.uid)
        }
    }

    fun startProfileListener(uid: String) {
        profileListener?.remove()
        profileListener = firestore.collection("guides").document(uid)
            .addSnapshotListener { snapshot, error ->
                if (error != null) return@addSnapshotListener

                if (snapshot != null && snapshot.exists()) {
                    val guide = Guide().apply {
                        this.id = uid
                        this.userId = uid
                        this.fullName = snapshot.getString("fullName") ?: ""
                        this.status = snapshot.getString("status") ?: "pending"
                        this.isAvailable = snapshot.getBoolean("isAvailable") ?: true
                        this.rejectionReason = snapshot.getString("rejectionReason") ?: ""
                        this.adminMessage = snapshot.getString("adminMessage") ?: ""
                        this.phoneNumber = snapshot.getString("phoneNumber") ?: ""
                        this.email = snapshot.getString("email") ?: ""
                        this.category = snapshot.getString("category") ?: ""
                        this.dailyPrice = snapshot.getDouble("dailyPrice") ?: 0.0
                        this.experienceYears = snapshot.getLong("experienceYears")?.toInt() ?: 0
                        this.rating = snapshot.getDouble("rating") ?: 5.0
                        this.profilePhotoUrl = snapshot.getString("profilePhotoUrl") ?: ""
                        this.coverPhotoUrl = snapshot.getString("coverPhotoUrl") ?: ""
                        this.citizenshipFrontUrl = snapshot.getString("citizenshipFrontUrl") ?: ""
                        this.citizenshipBackUrl = snapshot.getString("citizenshipBackUrl") ?: ""
                        this.licensePhotoUrl = snapshot.getString("licensePhotoUrl") ?: ""
                        this.certificateUrls = snapshot.getString("certificateUrls") ?: ""
                        this.galleryUrls = snapshot.getString("galleryUrls") ?: ""
                        this.toursCompleted = snapshot.getLong("toursCompleted")?.toInt() ?: 0
                        this.income = snapshot.getDouble("income") ?: 0.0
                        this.province = snapshot.getString("province") ?: ""
                        this.district = snapshot.getString("district") ?: ""
                        this.aboutMe = snapshot.getString("aboutMe") ?: ""
                    }
                    
                    _currentGuide.value = guide
                    
                    CoroutineScope(Dispatchers.IO).launch {
                        realm.write {
                            val existing = query<Guide>("id == $0", uid).first().find()
                            if (existing == null) copyToRealm(guide)
                            else {
                                existing.status = guide.status
                                existing.isAvailable = guide.isAvailable
                                existing.rejectionReason = guide.rejectionReason
                                existing.adminMessage = guide.adminMessage
                                existing.fullName = guide.fullName
                                existing.toursCompleted = guide.toursCompleted
                                existing.income = guide.income
                                existing.rating = guide.rating
                            }
                        }
                    }
                }
            }
    }

    suspend fun registerGuide(
        guide: Guide, 
        passwordHash: String, 
        profileUri: Uri?,
        coverUri: Uri?,
        citizenshipFrontUri: Uri, 
        citizenshipBackUri: Uri, 
        licenseUri: Uri?,
        certificateUris: List<Uri> = emptyList()
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val authResult = firebaseAuth.createUserWithEmailAndPassword(guide.email, passwordHash).await()
            val uid = authResult.user?.uid ?: throw Exception("Auth failed")
            
            val pUrl = profileUri?.let { uploadAndGetUrl(it, "profile") } ?: ""
            val cUrl = coverUri?.let { uploadAndGetUrl(it, "cover") } ?: ""
            val cfUrl = uploadAndGetUrl(citizenshipFrontUri, "citizenship_front") ?: ""
            val cbUrl = uploadAndGetUrl(citizenshipBackUri, "citizenship_back") ?: ""
            val lUrl = licenseUri?.let { uploadAndGetUrl(it, "license") } ?: ""
            
            val certUrlsList = mutableListOf<String>()
            certificateUris.forEachIndexed { index, uri ->
                uploadAndGetUrl(uri, "certificate_$index")?.let { certUrlsList.add(it) }
            }

            val guideMap = hashMapOf(
                "id" to uid,
                "userId" to uid,
                "fullName" to guide.fullName,
                "email" to guide.email,
                "phoneNumber" to guide.phoneNumber,
                "dob" to guide.dob,
                "gender" to guide.gender,
                "province" to guide.province,
                "district" to guide.district,
                "municipality" to guide.municipality,
                "ward" to guide.ward,
                "address" to guide.address,
                "citizenshipNumber" to guide.citizenshipNumber,
                "licenseNumber" to guide.licenseNumber,
                "languagesSpoken" to guide.languagesSpoken,
                "experienceYears" to guide.experienceYears,
                "category" to guide.category,
                "dailyPrice" to guide.dailyPrice,
                "aboutMe" to guide.aboutMe,
                "emergencyContact" to guide.emergencyContact,
                "profilePhotoUrl" to pUrl,
                "coverPhotoUrl" to cUrl,
                "citizenshipFrontUrl" to cfUrl,
                "citizenshipBackUrl" to cbUrl,
                "licensePhotoUrl" to lUrl,
                "certificateUrls" to certUrlsList.joinToString(","),
                "galleryUrls" to "",
                "status" to "pending",
                "isAvailable" to true,
                "rating" to 5.0,
                "reviewCount" to 0,
                "toursCompleted" to 0,
                "income" to 0.0,
                "createdAt" to System.currentTimeMillis()
            )
            
            firestore.collection("guides").document(uid).set(guideMap).await()
            firestore.collection("users").document(uid).set(mapOf(
                "id" to uid, 
                "name" to guide.fullName, 
                "email" to guide.email, 
                "role" to "GUIDE",
                "photoUrl" to pUrl
            )).await()

            startProfileListener(uid)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateGallery(guideId: String, uris: List<Uri>): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val urls = uris.mapIndexed { index, uri ->
                uploadAndGetUrl(uri, "gallery_${System.currentTimeMillis()}_$index") ?: ""
            }.filter { it.isNotEmpty() }
            
            val doc = firestore.collection("guides").document(guideId).get().await()
            val existingUrls = doc.getString("galleryUrls") ?: ""
            val newGallery = if (existingUrls.isEmpty()) urls.joinToString(",") else "$existingUrls,${urls.joinToString(",")}"
            
            firestore.collection("guides").document(guideId).update("galleryUrls", newGallery).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun uploadAndGetUrl(uri: Uri, type: String): String? {
        val compressedFile = compressImage(uri, type) ?: return null
        return CloudinaryHelper.uploadImage(Uri.fromFile(compressedFile), "guides/${firebaseAuth.currentUser?.uid ?: "anonymous"}")
    }

    private fun compressImage(uri: Uri, fileName: String): File? {
        return try {
            val inputStream = context.contentResolver.openInputStream(uri)
            val bitmap = BitmapFactory.decodeStream(inputStream)
            val file = File(context.cacheDir, "$fileName.jpg")
            val out = FileOutputStream(file)
            bitmap.compress(Bitmap.CompressFormat.JPEG, 70, out)
            out.flush()
            out.close()
            file
        } catch (e: Exception) {
            null
        }
    }

    suspend fun loginGuide(email: String, passwordHash: String): Result<Guide> = withContext(Dispatchers.IO) {
        try {
            val authResult = firebaseAuth.signInWithEmailAndPassword(email, passwordHash).await()
            val uid = authResult.user?.uid ?: throw Exception("Login failed")
            startProfileListener(uid)
            Result.success(Guide().apply { id = uid })
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getApprovedGuides(): Result<List<Guide>> = withContext(Dispatchers.IO) {
        try {
            val snapshot = firestore.collection("guides")
                .whereEqualTo("status", "approved")
                .get().await()
            val list = snapshot.documents.map { doc ->
                Guide().apply {
                    this.id = doc.id
                    this.fullName = doc.getString("fullName") ?: ""
                    this.category = doc.getString("category") ?: ""
                    this.dailyPrice = doc.getDouble("dailyPrice") ?: 0.0
                    this.rating = doc.getDouble("rating") ?: 5.0
                    this.profilePhotoUrl = doc.getString("profilePhotoUrl") ?: ""
                    this.district = doc.getString("district") ?: ""
                    this.province = doc.getString("province") ?: ""
                    this.phoneNumber = doc.getString("phoneNumber") ?: ""
                    this.email = doc.getString("email") ?: ""
                    this.aboutMe = doc.getString("aboutMe") ?: ""
                    this.experienceYears = doc.getLong("experienceYears")?.toInt() ?: 0
                    this.languagesSpoken = doc.getString("languagesSpoken") ?: ""
                    this.licenseNumber = doc.getString("licenseNumber") ?: ""
                    this.toursCompleted = doc.getLong("toursCompleted")?.toInt() ?: 0
                    this.isAvailable = doc.getBoolean("isAvailable") ?: true
                    this.galleryUrls = doc.getString("galleryUrls") ?: ""
                }
            }
            Result.success(list)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getGuideReviews(guideId: String): Result<List<GuideReview>> = withContext(Dispatchers.IO) {
        try {
            val snapshot = firestore.collection("reviews")
                .whereEqualTo("guideId", guideId)
                .get().await()
            val reviews = snapshot.toObjects(GuideReview::class.java)
            Result.success(reviews)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateAvailability(uid: String, available: Boolean): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            firestore.collection("guides").document(uid).update("isAvailable", available).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
