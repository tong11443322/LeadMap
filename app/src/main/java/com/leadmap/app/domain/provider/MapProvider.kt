package com.leadmap.app.domain.provider

import com.leadmap.app.domain.model.ConnectionTestResult
import com.leadmap.app.domain.model.DirectionsResult
import com.leadmap.app.domain.model.GeoResult
import com.leadmap.app.domain.model.LatLng
import com.leadmap.app.domain.model.NormalizedPlace
import com.leadmap.app.domain.model.ProviderType
import com.leadmap.app.domain.model.SearchFilters

/**
 * Unified Map Provider contract separating UI and business logic
 * from individual Map/Places SDK and REST adapters (Google, OSM, Mapbox, Longdo).
 */
interface MapProvider {
    val providerType: ProviderType

    suspend fun searchPlaces(
        filters: SearchFilters,
        apiKey: String
    ): Result<List<NormalizedPlace>>

    suspend fun getPlaceDetails(
        placeId: String,
        apiKey: String
    ): Result<NormalizedPlace>

    suspend fun geocode(
        address: String,
        apiKey: String
    ): Result<GeoResult>

    suspend fun getDirections(
        origin: LatLng,
        destination: LatLng,
        apiKey: String
    ): Result<DirectionsResult>

    suspend fun testConnection(
        apiKey: String
    ): ConnectionTestResult
}
