package com.example.data.repository

import android.content.Context
import android.util.Log
import com.example.data.local.RealmDatabase
import com.example.data.model.User
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.userProfileChangeRequest
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import io.realm.kotlin.ext.query
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await

class UserRepository(context: Context) {
    private val realm = RealmDatabase.getRealm()
    private val firebaseAuth = FirebaseAuth.getInstance()
    private val firestore = FirebaseFirestore.getInstance()

    private val _currentUser = MutableStateFlow<User?>(null)
    val currentUser: StateFlow<User?> = _currentUser.asStateFlow()

    private var userListener: ListenerRegistration? = null

    init {
        firebaseAuth.currentUser?.let { fbUser ->
            startUserListener(fbUser.uid, fbUser.email ?: "")
        }
    }

    private fun startUserListener(uid: String, email: String) {
        userListener?.remove()
        userListener = firestore.collection("users").document(uid)
            .addSnapshotListener { snapshot, error ->
                if (error != null) return@addSnapshotListener
                if (snapshot != null && snapshot.exists()) {
                    val user = User().apply {
                        this.id = uid
                        this.email = email
                        this.name = snapshot.getString("name") ?: "Traveler"
                        this.role = snapshot.getString("role") ?: "TOURIST"
                        this.phone = snapshot.getString("phone") ?: ""
                        this.profilePicUrl = snapshot.getString("profilePicUrl") ?: ""
                    }
                    _currentUser.value = user
                    
                    // Sync to Realm
                    CoroutineScope(Dispatchers.IO).launch {
                        realm.write {
                            val existing = query<User>("id == $0", uid).first().find()
                            if (existing == null) copyToRealm(user)
                            else {
                                existing.role = user.role
                                existing.name = user.name
                            }
                        }
                    }
                }
            }
    }

    suspend fun register(name: String, email: String, phone: String, passwordHash: String, role: String = "TOURIST"): Result<User> {
        return try {
            val authResult = firebaseAuth.createUserWithEmailAndPassword(email, passwordHash).await()
            val uid = authResult.user?.uid ?: throw Exception("Auth failed")
            
            val newUser = User().apply {
                this.id = uid
                this.name = name
                this.email = email
                this.role = role
            }

            val userMap = hashMapOf(
                "id" to uid,
                "name" to name,
                "email" to email,
                "phone" to phone,
                "role" to role,
                "points" to 100
            )

            firestore.collection("users").document(uid).set(userMap).await()
            startUserListener(uid, email)
            Result.success(newUser)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun login(email: String, passwordHash: String): Result<User> {
        return try {
            val authResult = firebaseAuth.signInWithEmailAndPassword(email, passwordHash).await()
            val uid = authResult.user?.uid ?: throw Exception("Login failed")
            startUserListener(uid, email)
            Result.success(User().apply { id = uid; this.email = email })
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun logout() {
        userListener?.remove()
        firebaseAuth.signOut()
        _currentUser.value = null
    }

    suspend fun updateProfile(name: String, email: String, phone: String, avatarUrl: String) {
        val current = _currentUser.value ?: return
        firebaseAuth.currentUser?.let { fbUser ->
            val userMap = hashMapOf(
                "name" to name,
                "email" to email,
                "phone" to phone,
                "profilePicUrl" to avatarUrl,
                "role" to current.role
            )
            firestore.collection("users").document(fbUser.uid).update(userMap as Map<String, Any>).await()
        }
    }

    suspend fun simulateForgotPassword(email: String): Result<String> {
        return try {
            firebaseAuth.sendPasswordResetEmail(email).await()
            Result.success("Reset link sent")
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
