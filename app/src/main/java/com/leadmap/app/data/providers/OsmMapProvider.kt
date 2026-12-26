package com.leadmap.app.data.providers

import com.leadmap.app.data.providers.ProviderHttpHelper.buildFallbackDirections
import com.leadmap.app.data.providers.ProviderHttpHelper.executeGet
import com.leadmap.app.data.providers.ProviderHttpHelper.json
import com.leadmap.app.domain.model.ConnectionTestResult
import com.leadmap.app.domain.model.DirectionsResult
import com.leadmap.app.domain.model.GeoResult
import com.leadmap.app.domain.model.LatLng
import com.leadmap.app.domain.model.NormalizedPlace
import com.leadmap.app.domain.model.OpenStatus
import com.leadmap.app.domain.model.ProviderType
import com.leadmap.app.domain.model.SearchFilters
import com.leadmap.app.domain.provider.MapProvider
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import javax.inject.Inject
import javax.inject.Singleton

/**
 * OpenStreetMap / Nominatim + OSRM adapter.
 * Works without requiring an API key; obeys Nominatim User-Agent requirement.
 */
@Singleton
class OsmMapProvider @Inject constructor(
    private val httpClient: OkHttpClient
) : MapProvider {

    override val providerType: ProviderType = ProviderType.OSM

    private fun userAgentHeader(apiKey: String): Map<String, String> = mapOf(
        "User-Agent" to if (apiKey.isNotBlank()) "LeadMapApp/1.0 ($apiKey)" else "LeadMapApp/1.0 (sales-lead-finder)"
    )

    private fun categoryToKeyword(category: String): String = when (category) {
        "คาเฟ่" -> "cafe"
        "ร้านอาหาร" -> "restaurant"
        "คลินิก" -> "clinic"
        "ฟิตเนส" -> "fitness"
        "โรงแรม" -> "hotel"
        "ออฟฟิศ" -> "office"
        "ค้าปลีก" -> "shop"
        "ยานยนต์" -> "car repair"
        else -> "business"
    }

    private fun expandThaiQueryCandidates(rawQuery: String, category: String): List<String> {
        val q = rawQuery.trim()
        if (q.isEmpty()) return listOf(categoryToKeyword(category))
        val candidates = mutableListOf(q)
        val lower = q.lowercase()
        when {
            lower.contains("รถสไลด์") || lower.contains("สไลด์ออน") -> {
                candidates.add("รถยก")
                candidates.add("towing")
                candidates.add("car_repair")
            }
            lower.contains("รถยก") -> {
                candidates.add("รถสไลด์")
                candidates.add("towing")
                candidates.add("car_repair")
            }
        }
        return candidates.distinct()
    }

    override suspend fun searchPlaces(
        filters: SearchFilters,
        apiKey: String
    ): Result<List<NormalizedPlace>> = runCatching {
        val delta = (filters.radiusKm / 111.0).coerceAtLeast(0.03)
        val viewbox = "${filters.centerLng - delta},${filters.centerLat + delta},${filters.centerLng + delta},${filters.centerLat - delta}"
        val candidates = expandThaiQueryCandidates(filters.query, filters.category)

        var array = kotlinx.serialization.json.JsonArray(emptyList())
        for (candidate in candidates) {
            val encoded = URLEncoder.encode(candidate, StandardCharsets.UTF_8.name())
            val url = "https://nominatim.openstreetmap.org/search" +
                "?q=$encoded&format=jsonv2&addressdetails=1&extratags=1&limit=20" +
                "&countrycodes=th&accept-language=th&viewbox=$viewbox&bounded=0"
            val raw = httpClient.executeGet(url, userAgentHeader(apiKey))
            val parsed = json.parseToJsonElement(raw).jsonArray
            if (parsed.isNotEmpty()) {
                array = parsed
                break
            }
        }

        val mapped = array.mapNotNull { elem ->
            val obj = elem.jsonObject
            val osmId = obj["place_id"]?.jsonPrimitive?.content ?: return@mapNotNull null
            val lat = obj["lat"]?.jsonPrimitive?.content?.toDoubleOrNull() ?: return@mapNotNull null
            val lng = obj["lon"]?.jsonPrimitive?.content?.toDoubleOrNull() ?: return@mapNotNull null
            val displayName = obj["display_name"]?.jsonPrimitive?.content.orEmpty()
            val name = obj["name"]?.jsonPrimitive?.content?.takeIf { it.isNotBlank() }
                ?: displayName.substringBefore(",").trim().ifBlank { "ธุรกิจในพื้นที่" }
            val extra = obj["extratags"]?.jsonObject
            val typeTag = obj["type"]?.jsonPrimitive?.content.orEmpty()
            val mappedCategory = when {
                filters.category != SearchFilters.CATEGORY_ALL -> filters.category
                typeTag.contains("cafe") || typeTag.contains("coffee") -> "คาเฟ่"
                typeTag.contains("restaurant") || typeTag.contains("fast_food") -> "ร้านอาหาร"
                typeTag.contains("clinic") || typeTag.contains("dentist") || typeTag.contains("hospital") -> "คลินิก"
                typeTag.contains("fitness") || typeTag.contains("gym") -> "ฟิตเนส"
                typeTag.contains("hotel") || typeTag.contains("guest_house") -> "โรงแรม"
                typeTag.contains("office") || typeTag.contains("coworking") -> "ออฟฟิศ"
                typeTag.contains("car") || typeTag.contains("auto") -> "ยานยนต์"
                else -> "ค้าปลีก"
            }

            NormalizedPlace(
                id = "osm_$osmId",
                name = name,
                category = mappedCategory,
                address = displayName,
                lat = lat,
                lng = lng,
                phone = extra?.get("phone")?.jsonPrimitive?.content
                    ?: extra?.get("contact:phone")?.jsonPrimitive?.content,
                website = extra?.get("website")?.jsonPrimitive?.content
                    ?: extra?.get("contact:website")?.jsonPrimitive?.content,
                rating = null,
                reviewCount = 0,
                openStatus = if (extra?.containsKey("opening_hours") == true) OpenStatus.OPEN else OpenStatus.UNKNOWN,
                providerSource = ProviderType.OSM
            )
        }
        mapped
    }

    override suspend fun getPlaceDetails(
        placeId: String,
        apiKey: String
    ): Result<NormalizedPlace> = runCatching {
        SamplePlacesData.findById(placeId)
            ?: error("ไม่พบรายละเอียดเพิ่มเติมจาก OSM สำหรับรหัส $placeId")
    }

    override suspend fun geocode(
        address: String,
        apiKey: String
    ): Result<GeoResult> = runCatching {
        val encoded = URLEncoder.encode(address, StandardCharsets.UTF_8.name())
        val url = "https://nominatim.openstreetmap.org/search?q=$encoded&format=jsonv2&limit=1"
        val raw = httpClient.executeGet(url, userAgentHeader(apiKey))
        val first = json.parseToJsonElement(raw).jsonArray.firstOrNull()?.jsonObject
            ?: error("ไม่พบพิกัดสำหรับที่อยู่นี้")
        val lat = first["lat"]?.jsonPrimitive?.content?.toDoubleOrNull() ?: error("พิกัดไม่ถูกต้อง")
        val lng = first["lon"]?.jsonPrimitive?.content?.toDoubleOrNull() ?: error("พิกัดไม่ถูกต้อง")
        GeoResult(
            query = address,
            formattedAddress = first["display_name"]?.jsonPrimitive?.content ?: address,
            location = LatLng(lat, lng),
            providerSource = ProviderType.OSM
        )
    }

    override suspend fun getDirections(
        origin: LatLng,
        destination: LatLng,
        apiKey: String
    ): Result<DirectionsResult> = runCatching {
        val url = "https://router.project-osrm.org/route/v1/driving/" +
            "${origin.lng},${origin.lat};${destination.lng},${destination.lat}?overview=full&geometries=geojson"
        val raw = httpClient.executeGet(url, userAgentHeader(apiKey))
        val route = json.parseToJsonElement(raw).jsonObject["routes"]?.jsonArray?.firstOrNull()?.jsonObject
            ?: return@runCatching buildFallbackDirections(origin, destination, ProviderType.OSM)
        val distance = route["distance"]?.jsonPrimitive?.doubleOrNull ?: 0.0
        val duration = route["duration"]?.jsonPrimitive?.doubleOrNull?.toLong() ?: 0L
        val coords = route["geometry"]?.jsonObject?.get("coordinates")?.jsonArray?.mapNotNull { pt ->
            val arr = pt.jsonArray
            val lng = arr.getOrNull(0)?.jsonPrimitive?.doubleOrNull
            val lat = arr.getOrNull(1)?.jsonPrimitive?.doubleOrNull
            if (lat != null && lng != null) LatLng(lat, lng) else null
        }.orEmpty()

        DirectionsResult(
            origin = origin,
            destination = destination,
            distanceMeters = distance,
            durationSeconds = duration,
            polyline = if (coords.size >= 2) coords else listOf(origin, destination),
            summary = "เส้นทางขับรถผ่าน OSRM",
            providerSource = ProviderType.OSM
        )
    }

    override suspend fun testConnection(apiKey: String): ConnectionTestResult {
        val start = System.currentTimeMillis()
        return try {
            val url = "https://nominatim.openstreetmap.org/search?q=Bangkok&format=jsonv2&limit=1"
            httpClient.executeGet(url, userAgentHeader(apiKey))
            ConnectionTestResult(
                provider = providerType,
                success = true,
                latencyMs = System.currentTimeMillis() - start,
                message = "เชื่อมต่อ OpenStreetMap / Nominatim สำเร็จ พร้อมใช้งานทันที"
            )
        } catch (e: Exception) {
            ConnectionTestResult(
                provider = providerType,
                success = false,
                latencyMs = System.currentTimeMillis() - start,
                message = "ไม่สามารถเชื่อมต่อเซิร์ฟเวอร์ OSM ได้ (${e.message ?: "Network error"}) — สามารถใช้ข้อมูลจำลองออฟไลน์ได้",
                usedSampleFallback = true
            )
        }
    }
}
