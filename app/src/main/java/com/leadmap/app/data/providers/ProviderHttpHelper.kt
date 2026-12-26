package com.leadmap.app.data.providers

import com.leadmap.app.domain.model.DirectionsResult
import com.leadmap.app.domain.model.LatLng
import com.leadmap.app.domain.model.NormalizedPlace
import com.leadmap.app.domain.model.OpenStatus
import com.leadmap.app.domain.model.ProviderType
import com.leadmap.app.domain.model.SearchFilters
import com.leadmap.app.domain.util.GeoMath
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.Call
import okhttp3.Callback
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import java.io.IOException
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

internal object ProviderHttpHelper {
    val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

    suspend fun OkHttpClient.executeGet(
        url: String,
        headers: Map<String, String> = emptyMap()
    ): String = withContext(Dispatchers.IO) {
        val builder = Request.Builder().url(url).get()
        headers.forEach { (k, v) -> builder.header(k, v) }
        awaitCall(newCall(builder.build()))
    }

    suspend fun OkHttpClient.executePostJson(
        url: String,
        body: String,
        headers: Map<String, String> = emptyMap()
    ): String = withContext(Dispatchers.IO) {
        val builder = Request.Builder()
            .url(url)
            .post(body.toRequestBody(JSON_MEDIA_TYPE))
        headers.forEach { (k, v) -> builder.header(k, v) }
        awaitCall(newCall(builder.build()))
    }

    private suspend fun awaitCall(call: Call): String = suspendCancellableCoroutine { cont ->
        cont.invokeOnCancellation { call.cancel() }
        call.enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                if (cont.isActive) cont.resumeWithException(e)
            }

            override fun onResponse(call: Call, response: Response) {
                response.use { res ->
                    val payload = res.body?.string().orEmpty()
                    if (!res.isSuccessful) {
                        if (cont.isActive) {
                            cont.resumeWithException(
                                IOException("HTTP ${res.code}: ${res.message}")
                            )
                        }
                        return
                    }
                    if (cont.isActive) cont.resume(payload)
                }
            }
        })
    }

    fun buildFallbackDirections(
        origin: LatLng,
        destination: LatLng,
        provider: ProviderType,
        summaryPrefix: String = "เส้นทางโดยประมาณ"
    ): DirectionsResult {
        val straightMeters = GeoMath.distanceMeters(origin, destination)
        val roadMeters = straightMeters * 1.28
        val durationSeconds = (roadMeters / 8.5).toLong().coerceAtLeast(60L)
        val mid1 = LatLng(
            lat = origin.lat + (destination.lat - origin.lat) * 0.35 + 0.0012,
            lng = origin.lng + (destination.lng - origin.lng) * 0.32
        )
        val mid2 = LatLng(
            lat = origin.lat + (destination.lat - origin.lat) * 0.72,
            lng = origin.lng + (destination.lng - origin.lng) * 0.68 - 0.0011
        )
        return DirectionsResult(
            origin = origin,
            destination = destination,
            distanceMeters = roadMeters,
            durationSeconds = durationSeconds,
            polyline = listOf(origin, mid1, mid2, destination),
            summary = "$summaryPrefix (${provider.shortName})",
            providerSource = provider
        )
    }

    fun filterPlaces(places: List<NormalizedPlace>, filters: SearchFilters): List<NormalizedPlace> {
        val q = filters.query.trim().lowercase()
        val maxMeters = filters.radiusKm * 1000.0
        return places.filter { place ->
            val matchesQuery = q.isEmpty() ||
                place.name.lowercase().contains(q) ||
                place.category.lowercase().contains(q) ||
                place.address.lowercase().contains(q)
            val matchesCategory = filters.category == SearchFilters.CATEGORY_ALL ||
                place.category.equals(filters.category, ignoreCase = true)
            val matchesOpen = !filters.openNowOnly || place.openStatus == OpenStatus.OPEN
            val dist = GeoMath.distanceMeters(filters.centerLat, filters.centerLng, place.lat, place.lng)
            val matchesRadius = dist <= maxMeters
            matchesQuery && matchesCategory && matchesOpen && matchesRadius
        }.sortedBy {
            GeoMath.distanceMeters(filters.centerLat, filters.centerLng, it.lat, it.lng)
        }
    }
}
