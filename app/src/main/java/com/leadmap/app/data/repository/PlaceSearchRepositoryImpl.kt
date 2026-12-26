package com.leadmap.app.data.repository

import com.leadmap.app.data.local.CachedPlaceDao
import com.leadmap.app.data.local.CachedPlaceEntity
import com.leadmap.app.data.local.SavedLeadDao
import com.leadmap.app.data.providers.MapProviderRegistry
import com.leadmap.app.data.providers.ProviderHttpHelper
import com.leadmap.app.data.providers.SamplePlacesData
import com.leadmap.app.domain.model.ConnectionTestResult
import com.leadmap.app.domain.model.DirectionsResult
import com.leadmap.app.domain.model.GeoResult
import com.leadmap.app.domain.model.LatLng
import com.leadmap.app.domain.model.NormalizedPlace
import com.leadmap.app.domain.model.ProviderType
import com.leadmap.app.domain.model.SearchFilters
import com.leadmap.app.domain.repository.PlaceSearchRepository
import com.leadmap.app.domain.repository.ProviderSettingsRepository
import com.leadmap.app.domain.repository.SearchOutcome
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PlaceSearchRepositoryImpl @Inject constructor(
    private val registry: MapProviderRegistry,
    private val settingsRepository: ProviderSettingsRepository,
    private val cachedPlaceDao: CachedPlaceDao,
    private val savedLeadDao: SavedLeadDao
) : PlaceSearchRepository {

    private fun buildQueryKey(provider: ProviderType, filters: SearchFilters): String =
        "${provider.name}|${filters.query.trim().lowercase()}|${filters.category}|${filters.radiusKm}|${filters.openNowOnly}"

    override suspend fun searchPlaces(filters: SearchFilters): Result<SearchOutcome> {
        val config = settingsRepository.getConfig()
        val providerType = config.activeProvider
        val provider = registry.get(providerType)
        val apiKey = config.keyFor(providerType)
        val queryKey = buildQueryKey(providerType, filters)

        // If provider requires an API key and none is entered, fall back cleanly to offline sample dataset
        if (providerType.requiresApiKey && apiKey.isBlank()) {
            val sampleFiltered = ProviderHttpHelper.filterPlaces(
                SamplePlacesData.placesFor(providerType),
                filters
            )
            cacheResults(sampleFiltered, queryKey)
            return Result.success(
                SearchOutcome(
                    places = sampleFiltered,
                    providerUsed = providerType,
                    usedSampleData = true,
                    notice = "ยังไม่ได้ตั้งค่า ${providerType.shortName} API Key — แสดงข้อมูลตัวอย่างในพื้นที่กรุงเทพฯ"
                )
            )
        }

        val liveResult = provider.searchPlaces(filters, apiKey)
        if (liveResult.isSuccess) {
            val places = liveResult.getOrDefault(emptyList())
            val filtered = if (places.isNotEmpty()) {
                ProviderHttpHelper.filterPlaces(places, filters).ifEmpty { places }
            } else {
                emptyList()
            }
            if (filtered.isNotEmpty()) {
                cacheResults(filtered, queryKey)
                return Result.success(
                    SearchOutcome(
                        places = filtered,
                        providerUsed = providerType,
                        fromCache = false,
                        usedSampleData = false
                    )
                )
            }
        }

        // Offline cache fallback
        val cached = cachedPlaceDao.getByQueryKey(queryKey).map { it.toDomain() }
        if (cached.isNotEmpty()) {
            return Result.success(
                SearchOutcome(
                    places = cached,
                    providerUsed = providerType,
                    fromCache = true,
                    notice = "แสดงข้อมูลจากแคชออฟไลน์ (${providerType.shortName})"
                )
            )
        }

        // Demo/sample fallback if enabled
        if (config.useDemoFallbackWhenUnavailable) {
            val sampleFiltered = ProviderHttpHelper.filterPlaces(
                SamplePlacesData.placesFor(providerType),
                filters
            )
            cacheResults(sampleFiltered, queryKey)
            val reason = liveResult.exceptionOrNull()?.message
            val q = filters.query.trim()
            val notice = when {
                reason != null -> "เชื่อมต่อ ${providerType.shortName} ไม่สำเร็จ — แสดงข้อมูลตัวอย่างภาคสนาม"
                sampleFiltered.isEmpty() && q.isNotEmpty() ->
                    "${providerType.shortName} ไม่พบข้อมูล \"$q\" — แนะนำเพิ่ม API Key ของ Google Places หรือ Longdo Map ในหน้าผู้ให้บริการ"
                else -> "ไม่พบผลลัพธ์สด — แสดงข้อมูลตัวอย่างในบริเวณใกล้เคียง"
            }
            return Result.success(
                SearchOutcome(
                    places = sampleFiltered,
                    providerUsed = providerType,
                    usedSampleData = sampleFiltered.isNotEmpty(),
                    notice = notice
                )
            )
        }

        return liveResult.map {
            SearchOutcome(places = it, providerUsed = providerType)
        }
    }

    override suspend fun getPlaceDetails(
        placeId: String,
        preferredProvider: ProviderType?
    ): Result<NormalizedPlace> {
        savedLeadDao.getById(placeId)?.let { return Result.success(it.toDomain().place) }
        cachedPlaceDao.getById(placeId)?.let { return Result.success(it.toDomain()) }
        SamplePlacesData.findById(placeId)?.let { return Result.success(it) }

        val config = settingsRepository.getConfig()
        val providerType = preferredProvider ?: config.activeProvider
        return registry.get(providerType).getPlaceDetails(placeId, config.keyFor(providerType))
    }

    override suspend fun geocode(address: String): Result<GeoResult> {
        val config = settingsRepository.getConfig()
        val providerType = config.activeProvider
        return registry.get(providerType).geocode(address, config.keyFor(providerType))
    }

    override suspend fun getDirections(
        origin: LatLng,
        destination: LatLng
    ): Result<DirectionsResult> {
        val config = settingsRepository.getConfig()
        val providerType = config.activeProvider
        val live = registry.get(providerType).getDirections(origin, destination, config.keyFor(providerType))
        return if (live.isSuccess) {
            live
        } else {
            Result.success(
                ProviderHttpHelper.buildFallbackDirections(origin, destination, providerType)
            )
        }
    }

    override suspend fun testProviderConnection(
        provider: ProviderType,
        apiKeyOverride: String?
    ): ConnectionTestResult {
        val config = settingsRepository.getConfig()
        val key = apiKeyOverride?.trim() ?: config.keyFor(provider)
        return registry.get(provider).testConnection(key)
    }

    private suspend fun cacheResults(places: List<NormalizedPlace>, queryKey: String) {
        if (places.isEmpty()) return
        val now = System.currentTimeMillis()
        cachedPlaceDao.upsertAll(
            places.map { CachedPlaceEntity.fromDomain(it, queryKey, now) }
        )
        // Purge cached entries older than 7 days
        val sevenDaysAgo = now - 7L * 24L * 60L * 60L * 1000L
        cachedPlaceDao.purgeOlderThan(sevenDaysAgo)
    }
}
