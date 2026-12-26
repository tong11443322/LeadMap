package com.leadmap.app.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class ProviderType(
    val displayName: String,
    val shortName: String,
    val requiresApiKey: Boolean,
    val keyLabel: String,
    val keyPlaceholder: String,
    val description: String,
    val tileUrlTemplate: String,
    val docsHint: String
) {
    OSM(
        displayName = "OpenStreetMap / Nominatim",
        shortName = "OSM",
        requiresApiKey = false,
        keyLabel = "Custom User-Agent / Token (ไม่จำเป็น)",
        keyPlaceholder = "ไม่ต้องใส่ API Key",
        description = "ข้อมูลแผนที่เปิดฟรีทั่วโลก ไม่ต้องใช้ API Key เหมาะสำหรับทดสอบและลดต้นทุน",
        tileUrlTemplate = "https://tile.openstreetmap.org/{z}/{x}/{y}.png",
        docsHint = "ใช้งานได้ทันทีผ่าน Nominatim & Overpass API"
    ),
    GOOGLE(
        displayName = "Google Maps / Places",
        shortName = "Google",
        requiresApiKey = true,
        keyLabel = "Google Places API Key",
        keyPlaceholder = "AIzaSy...",
        description = "ข้อมูลธุรกิจละเอียดที่สุด พร้อมเบอร์โทร เวลาเปิด-ปิด รีวิว และเรตติ้ง",
        tileUrlTemplate = "https://tile.openstreetmap.org/{z}/{x}/{y}.png",
        docsHint = "เปิดใช้งาน Places API (New), Geocoding API และ Directions API"
    ),
    MAPBOX(
        displayName = "Mapbox Search & Directions",
        shortName = "Mapbox",
        requiresApiKey = true,
        keyLabel = "Mapbox Access Token",
        keyPlaceholder = "pk.eyJ1...",
        description = "แผนที่เวกเตอร์ความเร็วสูง ปรับแต่งธีมสวยงาม พร้อม Search Box และนำทางแม่นยำ",
        tileUrlTemplate = "https://api.mapbox.com/styles/v1/mapbox/streets-v12/tiles/256/{z}/{x}/{y}",
        docsHint = "ใช้ Public Token (pk.*) ที่มีสิทธิ์ Geocoding และ Directions"
    ),
    LONGDO(
        displayName = "Longdo Map (ประเทศไทย)",
        shortName = "Longdo",
        requiresApiKey = true,
        keyLabel = "Longdo Map API Key",
        keyPlaceholder = "ใส่คีย์จาก map.longdo.com",
        description = "ฐานข้อมูลสถานที่และซอยในประเทศไทยครอบคลุมสูง เหมาะกับทีมเซลล์ทั่วประเทศ",
        tileUrlTemplate = "https://ms.longdo.com/mmmap/tile.php?zoom={z}&x={x}&y={y}&mode=icons&key={key}",
        docsHint = "สมัครฟรีได้ที่ map.longdo.com/console"
    )
}

@Serializable
enum class OpenStatus(val labelTh: String) {
    OPEN("เปิดอยู่"),
    CLOSED("ปิดแล้ว"),
    UNKNOWN("ไม่ระบุเวลา")
}

@Serializable
enum class LeadStatus(val labelTh: String, val sortOrder: Int) {
    NEW("ใหม่", 0),
    CONTACTED("ติดต่อแล้ว", 1),
    CLOSED_WON("ปิดการขาย", 2)
}

@Serializable
data class LatLng(
    val lat: Double,
    val lng: Double
)

@Serializable
data class NormalizedPlace(
    val id: String,
    val name: String,
    val category: String,
    val address: String,
    val lat: Double,
    val lng: Double,
    val phone: String? = null,
    val website: String? = null,
    val rating: Double? = null,
    val reviewCount: Int = 0,
    val openStatus: OpenStatus = OpenStatus.UNKNOWN,
    val providerSource: ProviderType
)

data class SavedLead(
    val place: NormalizedPlace,
    val status: LeadStatus = LeadStatus.NEW,
    val notes: String = "",
    val savedAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

data class SearchFilters(
    val query: String = "",
    val category: String = CATEGORY_ALL,
    val radiusKm: Int = 5,
    val openNowOnly: Boolean = false,
    val centerLat: Double = DEFAULT_BANGKOK_LAT,
    val centerLng: Double = DEFAULT_BANGKOK_LNG
) {
    companion object {
        const val CATEGORY_ALL = "ทั้งหมด"
        const val DEFAULT_BANGKOK_LAT = 13.7466
        const val DEFAULT_BANGKOK_LNG = 100.5347

        val CATEGORIES = listOf(
            CATEGORY_ALL,
            "คาเฟ่",
            "ร้านอาหาร",
            "คลินิก",
            "ฟิตเนส",
            "โรงแรม",
            "ออฟฟิศ",
            "ค้าปลีก",
            "ยานยนต์"
        )

        val RADIUS_OPTIONS = listOf(1, 3, 5, 10, 20)
    }
}

data class GeoResult(
    val query: String,
    val formattedAddress: String,
    val location: LatLng,
    val providerSource: ProviderType
)

data class DirectionsResult(
    val origin: LatLng,
    val destination: LatLng,
    val distanceMeters: Double,
    val durationSeconds: Long,
    val polyline: List<LatLng>,
    val summary: String,
    val providerSource: ProviderType
)

data class ConnectionTestResult(
    val provider: ProviderType,
    val success: Boolean,
    val latencyMs: Long,
    val message: String,
    val usedSampleFallback: Boolean = false
)

data class ProviderConfig(
    val activeProvider: ProviderType = ProviderType.OSM,
    val apiKeys: Map<ProviderType, String> = emptyMap(),
    val useDemoFallbackWhenUnavailable: Boolean = true,
    val darkThemeOverride: Boolean? = null,
    val dynamicColorEnabled: Boolean = true
) {
    fun keyFor(provider: ProviderType): String = apiKeys[provider].orEmpty().trim()
}
