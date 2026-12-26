package com.leadmap.app.data.providers

import com.leadmap.app.data.providers.ProviderHttpHelper.buildFallbackDirections
import com.leadmap.app.data.providers.ProviderHttpHelper.executeGet
import com.leadmap.app.data.providers.ProviderHttpHelper.executePostJson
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
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject
import okhttp3.OkHttpClient
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Google Maps / Places API (New v1) adapter.
 * Plugs in cleanly alongside native Google Maps SDK Compose view when an API key is provided.
 */
@Singleton
class GoogleMapsProvider @Inject constructor(
    private val httpClient: OkHttpClient
) : MapProvider {

    override val providerType: ProviderType = ProviderType.GOOGLE

    override suspend fun searchPlaces(
        filters: SearchFilters,
        apiKey: String
    ): Result<List<NormalizedPlace>> = runCatching {
        require(apiKey.isNotBlank()) { "กรุณากรอก Google Places API Key ในหน้าตั้งค่า" }
        val textQuery = buildString {
            if (filters.query.isNotBlank()) append(filters.query.trim())
            if (filters.category != SearchFilters.CATEGORY_ALL) {
                if (isNotEmpty()) append(" ")
                append(filters.category)
            }
            if (isEmpty()) append("ธุรกิจ")
        }
        val body = buildJsonObject {
            put("textQuery", textQuery)
            put("languageCode", "th")
            put("maxResultCount", 20)
            if (filters.openNowOnly) put("openNow", true)
            putJsonObject("locationBias") {
                putJsonObject("circle") {
                    putJsonObject("center") {
                        put("latitude", filters.centerLat)
                        put("longitude", filters.centerLng)
                    }
                    put("radius", (filters.radiusKm * 1000.0).coerceAtMost(50000.0))
                }
            }
        }.toString()

        val raw = httpClient.executePostJson(
            url = "https://places.googleapis.com/v1/places:searchText",
            body = body,
            headers = mapOf(
                "X-Goog-Api-Key" to apiKey,
                "X-Goog-FieldMask" to "places.id,places.displayName,places.formattedAddress,places.location,places.nationalPhoneNumber,places.websiteUri,places.rating,places.userRatingCount,places.regularOpeningHours.openNow,places.primaryTypeDisplayName"
            )
        )

        val placesArray = json.parseToJsonElement(raw).jsonObject["places"]?.jsonArray ?: return@runCatching emptyList()
        placesArray.mapNotNull { elem ->
            val obj = elem.jsonObject
            val id = obj["id"]?.jsonPrimitive?.content ?: return@mapNotNull null
            val loc = obj["location"]?.jsonObject ?: return@mapNotNull null
            val lat = loc["latitude"]?.jsonPrimitive?.doubleOrNull ?: return@mapNotNull null
            val lng = loc["longitude"]?.jsonPrimitive?.doubleOrNull ?: return@mapNotNull null
            val openNow = obj["regularOpeningHours"]?.jsonObject?.get("openNow")?.jsonPrimitive?.booleanOrNull

            NormalizedPlace(
                id = "google_$id",
                name = obj["displayName"]?.jsonObject?.get("text")?.jsonPrimitive?.content ?: "ไม่ระบุชื่อ",
                category = obj["primaryTypeDisplayName"]?.jsonObject?.get("text")?.jsonPrimitive?.content
                    ?: if (filters.category == SearchFilters.CATEGORY_ALL) "ธุรกิจ" else filters.category,
                address = obj["formattedAddress"]?.jsonPrimitive?.content.orEmpty(),
                lat = lat,
                lng = lng,
                phone = obj["nationalPhoneNumber"]?.jsonPrimitive?.content,
                website = obj["websiteUri"]?.jsonPrimitive?.content,
                rating = obj["rating"]?.jsonPrimitive?.doubleOrNull,
                reviewCount = obj["userRatingCount"]?.jsonPrimitive?.intOrNull ?: 0,
                openStatus = when (openNow) {
                    true -> OpenStatus.OPEN
                    false -> OpenStatus.CLOSED
                    null -> OpenStatus.UNKNOWN
                },
                providerSource = ProviderType.GOOGLE
            )
        }
    }

    override suspend fun getPlaceDetails(
        placeId: String,
        apiKey: String
    ): Result<NormalizedPlace> = runCatching {
        SamplePlacesData.findById(placeId)?.let { return@runCatching it }
        require(apiKey.isNotBlank()) { "กรุณากรอก Google Places API Key" }
        val cleanId = placeId.removePrefix("google_")
        val raw = httpClient.executeGet(
            url = "https://places.googleapis.com/v1/places/$cleanId?languageCode=th",
            headers = mapOf(
                "X-Goog-Api-Key" to apiKey,
                "X-Goog-FieldMask" to "id,displayName,formattedAddress,location,nationalPhoneNumber,websiteUri,rating,userRatingCount,regularOpeningHours.openNow,primaryTypeDisplayName"
            )
        )
        val obj = json.parseToJsonElement(raw).jsonObject
        val loc = obj["location"]?.jsonObject ?: error("ไม่พบพิกัด")
        val openNow = obj["regularOpeningHours"]?.jsonObject?.get("openNow")?.jsonPrimitive?.booleanOrNull
        NormalizedPlace(
            id = placeId,
            name = obj["displayName"]?.jsonObject?.get("text")?.jsonPrimitive?.content ?: "ไม่ระบุชื่อ",
            category = obj["primaryTypeDisplayName"]?.jsonObject?.get("text")?.jsonPrimitive?.content ?: "ธุรกิจ",
            address = obj["formattedAddress"]?.jsonPrimitive?.content.orEmpty(),
            lat = loc["latitude"]?.jsonPrimitive?.doubleOrNull ?: 0.0,
            lng = loc["longitude"]?.jsonPrimitive?.doubleOrNull ?: 0.0,
            phone = obj["nationalPhoneNumber"]?.jsonPrimitive?.content,
            website = obj["websiteUri"]?.jsonPrimitive?.content,
            rating = obj["rating"]?.jsonPrimitive?.doubleOrNull,
            reviewCount = obj["userRatingCount"]?.jsonPrimitive?.intOrNull ?: 0,
            openStatus = when (openNow) {
                true -> OpenStatus.OPEN
                false -> OpenStatus.CLOSED
                null -> OpenStatus.UNKNOWN
            },
            providerSource = ProviderType.GOOGLE
        )
    }

    override suspend fun geocode(
        address: String,
        apiKey: String
    ): Result<GeoResult> = runCatching {
        require(apiKey.isNotBlank()) { "กรุณากรอก Google API Key" }
        val encoded = URLEncoder.encode(address, StandardCharsets.UTF_8.name())
        val raw = httpClient.executeGet(
            url = "https://maps.googleapis.com/maps/api/geocode/json?address=$encoded&language=th&key=$apiKey"
        )
        val first = json.parseToJsonElement(raw).jsonObject["results"]?.jsonArray?.firstOrNull()?.jsonObject
            ?: error("ไม่พบผลลัพธ์พิกัด")
        val loc = first["geometry"]?.jsonObject?.get("location")?.jsonObject ?: error("พิกัดไม่สมบูรณ์")
        GeoResult(
            query = address,
            formattedAddress = first["formatted_address"]?.jsonPrimitive?.content ?: address,
            location = LatLng(
                lat = loc["lat"]?.jsonPrimitive?.doubleOrNull ?: 0.0,
                lng = loc["lng"]?.jsonPrimitive?.doubleOrNull ?: 0.0
            ),
            providerSource = ProviderType.GOOGLE
        )
    }

    override suspend fun getDirections(
        origin: LatLng,
        destination: LatLng,
        apiKey: String
    ): Result<DirectionsResult> = runCatching {
        if (apiKey.isBlank()) {
            return@runCatching buildFallbackDirections(origin, destination, ProviderType.GOOGLE)
        }
        val url = "https://maps.googleapis.com/maps/api/directions/json" +
            "?origin=${origin.lat},${origin.lng}&destination=${destination.lat},${destination.lng}" +
            "&language=th&key=$apiKey"
        val raw = httpClient.executeGet(url)
        val route = json.parseToJsonElement(raw).jsonObject["routes"]?.jsonArray?.firstOrNull()?.jsonObject
            ?: return@runCatching buildFallbackDirections(origin, destination, ProviderType.GOOGLE)
        val leg = route["legs"]?.jsonArray?.firstOrNull()?.jsonObject
        val dist = leg?.get("distance")?.jsonObject?.get("value")?.jsonPrimitive?.doubleOrNull ?: 0.0
        val dur = leg?.get("duration")?.jsonObject?.get("value")?.jsonPrimitive?.doubleOrNull?.toLong() ?: 0L
        val summary = route["summary"]?.jsonPrimitive?.content?.takeIf { it.isNotBlank() } ?: "Google Directions"
        DirectionsResult(
            origin = origin,
            destination = destination,
            distanceMeters = dist,
            durationSeconds = dur,
            polyline = listOf(origin, destination),
            summary = summary,
            providerSource = ProviderType.GOOGLE
        )
    }

    override suspend fun testConnection(apiKey: String): ConnectionTestResult {
        if (apiKey.isBlank()) {
            return ConnectionTestResult(
                provider = providerType,
                success = false,
                latencyMs = 0,
                message = "ยังไม่ได้กรอก Google Places API Key — กรุณากรอกคีย์ก่อนทดสอบ",
                usedSampleFallback = true
            )
        }
        val start = System.currentTimeMillis()
        return try {
            val result = geocode("Siam Paragon Bangkok", apiKey)
            result.fold(
                onSuccess = {
                    ConnectionTestResult(
                        provider = providerType,
                        success = true,
                        latencyMs = System.currentTimeMillis() - start,
                        message = "เชื่อมต่อ Google Maps / Places สำเร็จ (${it.formattedAddress.take(40)})"
                    )
                },
                onFailure = { e ->
                    ConnectionTestResult(
                        provider = providerType,
                        success = false,
                        latencyMs = System.currentTimeMillis() - start,
                        message = "ทดสอบไม่สำเร็จ: ${e.message ?: "โปรดตรวจสอบ API Key และสิทธิ์การเรียกใช้"}"
                    )
                }
            )
        } catch (e: Exception) {
            ConnectionTestResult(
                provider = providerType,
                success = false,
                latencyMs = System.currentTimeMillis() - start,
                message = "เกิดข้อผิดพลาดเครือข่าย: ${e.message}"
            )
        }
    }
}
