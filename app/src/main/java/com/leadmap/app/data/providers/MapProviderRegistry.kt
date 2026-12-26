package com.leadmap.app.data.providers

import com.leadmap.app.domain.model.ProviderType
import com.leadmap.app.domain.provider.MapProvider
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MapProviderRegistry @Inject constructor(
    osmMapProvider: OsmMapProvider,
    googleMapsProvider: GoogleMapsProvider,
    mapboxMapProvider: MapboxMapProvider,
    longdoMapProvider: LongdoMapProvider
) {
    private val providers: Map<ProviderType, MapProvider> = mapOf(
        ProviderType.OSM to osmMapProvider,
        ProviderType.GOOGLE to googleMapsProvider,
        ProviderType.MAPBOX to mapboxMapProvider,
        ProviderType.LONGDO to longdoMapProvider
    )

    fun get(type: ProviderType): MapProvider =
        providers[type] ?: error("No MapProvider registered for $type")

    fun all(): List<MapProvider> = ProviderType.entries.map { get(it) }
}
