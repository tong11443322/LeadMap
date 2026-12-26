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
 * Longdo Map REST adapter tailored for Thailand business & soi/road discovery.
 */
@Singleton
class LongdoMapProvider @Inject constructor(
    private val httpClient: OkHttpClient
) : MapProvider {

    override val providerType: ProviderType = ProviderType.LONGDO

    override suspend fun searchPlaces(
        filters: SearchFilters,
        apiKey: String
    ): Result<List<NormalizedPlace>> = runCatching {
        require(apiKey.isNotBlank()) { "กรุณากรอก Longdo Map API Key ในหน้าตั้งค่า" }
        val keyword = buildString {
            if (filters.query.isNotBlank()) append(filters.query.trim())
            else if (filters.category != SearchFilters.CATEGORY_ALL) append(filters.category)
            else append("บริษัท")
        }
        val encoded = URLEncoder.encode(keyword, StandardCharsets.UTF_8.name())
        val span = "${(filters.radiusKm / 111.0).coerceAtLeast(0.02)}deg"
        val url = "https://search.longdo.com/mapsearch/json/search" +
            "?keyword=$encoded&lat=${filters.centerLat}&lon=${filters.centerLng}" +
            "&span=$span&limit=20&locale=th&key=$apiKey"
        val raw = httpClient.executeGet(url)
        val data = json.parseToJsonElement(raw).jsonObject["data"]?.jsonArray ?: return@runCatching emptyList()
        data.mapNotNull { elem ->
            val obj = elem.jsonObject
            val id = obj["id"]?.jsonPrimitive?.content ?: return@mapNotNull null
            val lat = obj["lat"]?.jsonPrimitive?.doubleOrNull ?: return@mapNotNull null
            val lng = obj["lon"]?.jsonPrimitive?.doubleOrNull ?: return@mapNotNull null
            val name = obj["name"]?.jsonPrimitive?.content ?: "สถานที่"
            val address = obj["address"]?.jsonPrimitive?.content.orEmpty()
            val tel = obj["tel"]?.jsonPrimitive?.content?.takeIf { it.isNotBlank() }
            val urlField = obj["url"]?.jsonPrimitive?.content?.takeIf { it.isNotBlank() }

            NormalizedPlace(
                id = "longdo_$id",
                name = name,
                category = obj["type"]?.jsonPrimitive?.content?.takeIf { it.isNotBlank() }
                    ?: if (filters.category == SearchFilters.CATEGORY_ALL) "ธุรกิจ" else filters.category,
                address = address,
                lat = lat,
                lng = lng,
                phone = tel,
                website = urlField,
                rating = null,
                reviewCount = 0,
                openStatus = OpenStatus.UNKNOWN,
                providerSource = ProviderType.LONGDO
            )
        }
    }

    override suspend fun getPlaceDetails(
        placeId: String,
        apiKey: String
    ): Result<NormalizedPlace> = runCatching {
        SamplePlacesData.findById(placeId)
            ?: error("ไม่พบรายละเอียดเพิ่มเติมจาก Longdo สำหรับรหัส $placeId")
    }

    override suspend fun geocode(
        address: String,
        apiKey: String
    ): Result<GeoResult> = runCatching {
        require(apiKey.isNotBlank()) { "กรุณากรอก Longdo Map API Key" }
        val encoded = URLEncoder.encode(address, StandardCharsets.UTF_8.name())
        val url = "https://search.longdo.com/mapsearch/json/search?keyword=$encoded&limit=1&locale=th&key=$apiKey"
        val raw = httpClient.executeGet(url)
        val first = json.parseToJsonElement(raw).jsonObject["data"]?.jsonArray?.firstOrNull()?.jsonObject
            ?: error("ไม่พบพิกัดในฐานข้อมูล Longdo")
        GeoResult(
            query = address,
            formattedAddress = first["address"]?.jsonPrimitive?.content ?: address,
            location = LatLng(
                lat = first["lat"]?.jsonPrimitive?.doubleOrNull ?: 0.0,
                lng = first["lon"]?.jsonPrimitive?.doubleOrNull ?: 0.0
            ),
            providerSource = ProviderType.LONGDO
        )
    }

    override suspend fun getDirections(
        origin: LatLng,
        destination: LatLng,
        apiKey: String
    ): Result<DirectionsResult> = runCatching {
        if (apiKey.isBlank()) {
            return@runCatching buildFallbackDirections(origin, destination, ProviderType.LONGDO)
        }
        val url = "https://api.longdo.com/RouteService/json/route/guide" +
            "?flon=${origin.lng}&flat=${origin.lat}&tlon=${destination.lng}&tlat=${destination.lat}" +
            "&mode=t&type=25&locale=th&key=$apiKey"
        val raw = httpClient.executeGet(url)
        val first = json.parseToJsonElement(raw).jsonObject["data"]?.jsonArray?.firstOrNull()?.jsonObject
            ?: return@runCatching buildFallbackDirections(origin, destination, ProviderType.LONGDO)
        val distance = first["distance"]?.jsonPrimitive?.doubleOrNull ?: 0.0
        val interval = first["interval"]?.jsonPrimitive?.doubleOrNull?.toLong() ?: 0L
        DirectionsResult(
            origin = origin,
            destination = destination,
            distanceMeters = distance,
            durationSeconds = interval,
            polyline = listOf(origin, destination),
            summary = "เส้นทางผ่าน Longdo Route Service",
            providerSource = ProviderType.LONGDO
        )
    }

    override suspend fun testConnection(apiKey: String): ConnectionTestResult {
        if (apiKey.isBlank()) {
            return ConnectionTestResult(
                provider = providerType,
                success = false,
                latencyMs = 0,
                message = "ยังไม่ได้กรอก Longdo Map API Key",
                usedSampleFallback = true
            )
        }
        val start = System.currentTimeMillis()
        return geocode("สยามพารากอน", apiKey).fold(
            onSuccess = {
                ConnectionTestResult(
                    provider = providerType,
                    success = true,
                    latencyMs = System.currentTimeMillis() - start,
                    message = "เชื่อมต่อ Longdo Map API สำเร็จ"
                )
            },
            onFailure = { e ->
                ConnectionTestResult(
                    provider = providerType,
                    success = false,
                    latencyMs = System.currentTimeMillis() - start,
                    message = "ทดสอบ Longdo Map ไม่สำเร็จ: ${e.message}"
                )
            }
        )
    }
}
