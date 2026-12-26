package com.leadmap.app

import com.leadmap.app.data.providers.ProviderHttpHelper
import com.leadmap.app.data.providers.SamplePlacesData
import com.leadmap.app.domain.model.LeadStatus
import com.leadmap.app.domain.model.OpenStatus
import com.leadmap.app.domain.model.ProviderType
import com.leadmap.app.domain.model.SearchFilters
import com.leadmap.app.domain.util.GeoMath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MapProviderAndFilterTest {

    @Test
    fun distanceBetweenSamePointIsZero() {
        val d = GeoMath.distanceMeters(13.7466, 100.5347, 13.7466, 100.5347)
        assertEquals(0.0, d, 0.001)
    }

    @Test
    fun formatDistanceHandlesMetersAndKilometers() {
        assertEquals("450 ม.", GeoMath.formatDistance(450.0))
        assertEquals("2.5 กม.", GeoMath.formatDistance(2500.0))
    }

    @Test
    fun formatDurationHandlesMinutesAndHours() {
        assertEquals("15 นาที", GeoMath.formatDuration(900))
        assertEquals("1 ชม. 15 นาที", GeoMath.formatDuration(4500))
    }

    @Test
    fun samplePlacesCarryRequestedProviderSource() {
        val googlePlaces = SamplePlacesData.placesFor(ProviderType.GOOGLE)
        val longdoPlaces = SamplePlacesData.placesFor(ProviderType.LONGDO)
        assertTrue(googlePlaces.isNotEmpty())
        assertTrue(googlePlaces.all { it.providerSource == ProviderType.GOOGLE })
        assertTrue(longdoPlaces.all { it.providerSource == ProviderType.LONGDO })
    }

    @Test
    fun filterPlacesByCategoryAndOpenStatus() {
        val places = SamplePlacesData.placesFor(ProviderType.OSM)
        val filtered = ProviderHttpHelper.filterPlaces(
            places,
            SearchFilters(category = "คลินิก", radiusKm = 20, openNowOnly = true)
        )
        assertTrue(filtered.isNotEmpty())
        assertTrue(filtered.all { it.category == "คลินิก" && it.openStatus == OpenStatus.OPEN })
    }

    @Test
    fun filterPlacesByRadiusRestrictsDistantResults() {
        val places = SamplePlacesData.placesFor(ProviderType.OSM)
        val nearby = ProviderHttpHelper.filterPlaces(places, SearchFilters(radiusKm = 1))
        val wide = ProviderHttpHelper.filterPlaces(places, SearchFilters(radiusKm = 20))
        assertTrue(nearby.size < wide.size)
    }

    @Test
    fun leadStatusThaiLabelsMatchSpec() {
        assertEquals("ใหม่", LeadStatus.NEW.labelTh)
        assertEquals("ติดต่อแล้ว", LeadStatus.CONTACTED.labelTh)
        assertEquals("ปิดการขาย", LeadStatus.CLOSED_WON.labelTh)
    }
}
