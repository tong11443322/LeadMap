package com.leadmap.app.domain.repository

import com.leadmap.app.domain.model.ConnectionTestResult
import com.leadmap.app.domain.model.DirectionsResult
import com.leadmap.app.domain.model.GeoResult
import com.leadmap.app.domain.model.LatLng
import com.leadmap.app.domain.model.NormalizedPlace
import com.leadmap.app.domain.model.ProviderType
import com.leadmap.app.domain.model.SearchFilters

data class SearchOutcome(
    val places: List<NormalizedPlace>,
    val providerUsed: ProviderType,
    val fromCache: Boolean = false,
    val usedSampleData: Boolean = false,
    val notice: String? = null
)

interface PlaceSearchRepository {
    suspend fun searchPlaces(filters: SearchFilters): Result<SearchOutcome>
    suspend fun getPlaceDetails(placeId: String, preferredProvider: ProviderType? = null): Result<NormalizedPlace>
    suspend fun geocode(address: String): Result<GeoResult>
    suspend fun getDirections(origin: LatLng, destination: LatLng): Result<DirectionsResult>
    suspend fun testProviderConnection(provider: ProviderType, apiKeyOverride: String? = null): ConnectionTestResult
}
