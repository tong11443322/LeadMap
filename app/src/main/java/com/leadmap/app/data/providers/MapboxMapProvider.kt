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
 * Mapbox Search / Geocoding v6 + Directions v5 adapter.
 */
@Singleton
class MapboxMapProvider @Inject constructor(
    private val httpClient: OkHttpClient
) : MapProvider {

    override val providerType: ProviderType = ProviderType.MAPBOX

    override suspend fun searchPlaces(
        filters: SearchFilters,
        apiKey: String
    ): Result<List<NormalizedPlace>> = runCatching {
        require(apiKey.isNotBlank()) { "กรุณากรอก Mapbox Access Token ในหน้าตั้งค่า" }
        val query = buildString {
            if (filters.query.isNotBlank()) append(filters.query.trim())
            else if (filters.category != SearchFilters.CATEGORY_ALL) append(filters.category)
            else append("coffee")
        }
        val encoded = URLEncoder.encode(query, StandardCharsets.UTF_8.name())
        val url = "https://api.mapbox.com/search/geocode/v6/forward" +
            "?q=$encoded&proximity=${filters.centerLng},${filters.centerLat}&language=th&limit=15&access_token=$apiKey"
        val raw = httpClient.executeGet(url)
        val features = json.parseToJsonElement(raw).jsonObject["features"]?.jsonArray ?: return@runCatching emptyList()
        features.mapNotNull { elem ->
            val obj = elem.jsonObject
            val id = obj["id"]?.jsonPrimitive?.content ?: return@mapNotNull null
            val coords = obj["geometry"]?.jsonObject?.get("coordinates")?.jsonArray ?: return@mapNotNull null
            val lng = coords.getOrNull(0)?.jsonPrimitive?.doubleOrNull ?: return@mapNotNull null
            val lat = coords.getOrNull(1)?.jsonPrimitive?.doubleOrNull ?: return@mapNotNull null
            val props = obj["properties"]?.jsonObject
            val name = props?.get("name")?.jsonPrimitive?.content ?: "ธุรกิจ"
            val fullAddress = props?.get("full_address")?.jsonPrimitive?.content
                ?: props?.get("place_formatted")?.jsonPrimitive?.content.orEmpty()

            NormalizedPlace(
                id = "mapbox_$id",
                name = name,
                category = if (filters.category == SearchFilters.CATEGORY_ALL) "ธุรกิจ" else filters.category,
                address = fullAddress,
                lat = lat,
                lng = lng,
                phone = null,
                website = null,
                rating = null,
                reviewCount = 0,
                openStatus = OpenStatus.UNKNOWN,
                providerSource = ProviderType.MAPBOX
            )
        }
    }

    override suspend fun getPlaceDetails(
        placeId: String,
        apiKey: String
    ): Result<NormalizedPlace> = runCatching {
        SamplePlacesData.findById(placeId)
            ?: error("ไม่พบรายละเอียดเพิ่มเติมจาก Mapbox สำหรับรหัส $placeId")
    }

    override suspend fun geocode(
        address: String,
        apiKey: String
    ): Result<GeoResult> = runCatching {
        require(apiKey.isNotBlank()) { "กรุณากรอก Mapbox Access Token" }
        val encoded = URLEncoder.encode(address, StandardCharsets.UTF_8.name())
        val url = "https://api.mapbox.com/search/geocode/v6/forward?q=$encoded&limit=1&access_token=$apiKey"
        val raw = httpClient.executeGet(url)
        val first = json.parseToJsonElement(raw).jsonObject["features"]?.jsonArray?.firstOrNull()?.jsonObject
            ?: error("ไม่พบพิกัดสำหรับที่อยู่นี้")
        val coords = first["geometry"]?.jsonObject?.get("coordinates")?.jsonArray ?: error("พิกัดไม่สมบูรณ์")
        val lng = coords[0].jsonPrimitive.doubleOrNull ?: error("พิกัดไม่ถูกต้อง")
        val lat = coords[1].jsonPrimitive.doubleOrNull ?: error("พิกัดไม่ถูกต้อง")
        val formatted = first["properties"]?.jsonObject?.get("full_address")?.jsonPrimitive?.content ?: address
        GeoResult(
            query = address,
            formattedAddress = formatted,
            location = LatLng(lat, lng),
            providerSource = ProviderType.MAPBOX
        )
    }

    override suspend fun getDirections(
        origin: LatLng,
        destination: LatLng,
        apiKey: String
    ): Result<DirectionsResult> = runCatching {
        if (apiKey.isBlank()) {
            return@runCatching buildFallbackDirections(origin, destination, ProviderType.MAPBOX)
        }
        val url = "https://api.mapbox.com/directions/v5/mapbox/driving/" +
            "${origin.lng},${origin.lat};${destination.lng},${destination.lat}" +
            "?geometries=geojson&overview=full&access_token=$apiKey"
        val raw = httpClient.executeGet(url)
        val route = json.parseToJsonElement(raw).jsonObject["routes"]?.jsonArray?.firstOrNull()?.jsonObject
            ?: return@runCatching buildFallbackDirections(origin, destination, ProviderType.MAPBOX)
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
            summary = "เส้นทางผ่าน Mapbox Directions",
            providerSource = ProviderType.MAPBOX
        )
    }

    override suspend fun testConnection(apiKey: String): ConnectionTestResult {
        if (apiKey.isBlank()) {
            return ConnectionTestResult(
                provider = providerType,
                success = false,
                latencyMs = 0,
                message = "ยังไม่ได้กรอก Mapbox Access Token (pk.*)",
                usedSampleFallback = true
            )
        }
        val start = System.currentTimeMillis()
        return geocode("Bangkok Thailand", apiKey).fold(
            onSuccess = {
                ConnectionTestResult(
                    provider = providerType,
                    success = true,
                    latencyMs = System.currentTimeMillis() - start,
                    message = "เชื่อมต่อ Mapbox API สำเร็จ"
                )
            },
            onFailure = { e ->
                ConnectionTestResult(
                    provider = providerType,
                    success = false,
                    latencyMs = System.currentTimeMillis() - start,
                    message = "ทดสอบ Mapbox ไม่สำเร็จ: ${e.message}"
                )
            }
        )
    }
}
