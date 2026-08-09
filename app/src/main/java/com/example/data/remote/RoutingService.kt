package com.example.data.remote

import com.google.android.gms.maps.model.LatLng
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object RoutingService {
    private val client = OkHttpClient()

    suspend fun getRoute(start: LatLng, end: LatLng): List<LatLng> = withContext(Dispatchers.IO) {
        val url = "https://router.project-osrm.org/route/v1/driving/${start.longitude},${start.latitude};${end.longitude},${end.latitude}?overview=full&geometries=geojson"
        
        try {
            val request = Request.Builder().url(url).build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@withContext emptyList<LatLng>()
                
                val body = response.body?.string() ?: return@withContext emptyList<LatLng>()
                val json = JSONObject(body)
                val routes = json.getJSONArray("routes")
                if (routes.length() == 0) return@withContext emptyList<LatLng>()
                
                val geometry = routes.getJSONObject(0).getJSONObject("geometry")
                val coordinates = geometry.getJSONArray("coordinates")
                
                val path = mutableListOf<LatLng>()
                for (i in 0 until coordinates.length()) {
                    val coord = coordinates.getJSONArray(i)
                    // GeoJSON is [longitude, latitude]
                    path.add(LatLng(coord.getDouble(1), coord.getDouble(0)))
                }
                path
            }
        } catch (e: Exception) {
            android.util.Log.e("RoutingService", "Error fetching route: ${e.message}")
            emptyList<LatLng>()
        }
    }
}
