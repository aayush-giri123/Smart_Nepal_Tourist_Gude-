package com.example.data.remote

import android.content.Context
import android.net.Uri
import android.util.Log
import com.cloudinary.android.MediaManager
import com.cloudinary.android.callback.ErrorInfo
import com.cloudinary.android.callback.UploadCallback
import com.example.BuildConfig
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

object CloudinaryHelper {
    private const val TAG = "CloudinaryHelper"
    private var isInitialized = false

    fun init(context: Context) {
        if (isInitialized) return
        
        val config = mapOf(
            "cloud_name" to BuildConfig.CLOUDINARY_CLOUD_NAME,
            "api_key" to BuildConfig.CLOUDINARY_API_KEY,
            "api_secret" to BuildConfig.CLOUDINARY_API_SECRET
        )
        
        try {
            MediaManager.init(context, config)
            isInitialized = true
        } catch (e: Exception) {
            Log.e(TAG, "Initialization failed", e)
        }
    }

    suspend fun uploadImage(uri: Uri, folder: String): String? = suspendCancellableCoroutine { continuation ->
        val requestId = MediaManager.get().upload(uri)
            .option("folder", folder)
            .option("upload_preset", BuildConfig.CLOUDINARY_UPLOAD_PRESET)
            .callback(object : UploadCallback {
                override fun onStart(requestId: String) {
                    Log.d(TAG, "Upload started: $requestId")
                }

                override fun onProgress(requestId: String, bytes: Long, totalBytes: Long) {
                    val progress = (bytes.toDouble() / totalBytes * 100).toInt()
                    Log.d(TAG, "Upload progress: $progress%")
                }

                override fun onSuccess(requestId: String, resultData: Map<*, *>) {
                    val url = resultData["secure_url"] as? String
                    Log.d(TAG, "Upload success: $url")
                    if (continuation.isActive) continuation.resume(url)
                }

                override fun onError(requestId: String, error: ErrorInfo) {
                    Log.e(TAG, "Upload error: ${error.description}")
                    if (continuation.isActive) continuation.resume(null)
                }

                override fun onReschedule(requestId: String, error: ErrorInfo) {
                    Log.d(TAG, "Upload rescheduled")
                }
            })
            .dispatch()
            
        continuation.invokeOnCancellation {
            MediaManager.get().cancelRequest(requestId)
        }
    }
}
