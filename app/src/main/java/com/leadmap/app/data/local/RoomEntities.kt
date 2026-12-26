package com.leadmap.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.leadmap.app.domain.model.LeadStatus
import com.leadmap.app.domain.model.NormalizedPlace
import com.leadmap.app.domain.model.OpenStatus
import com.leadmap.app.domain.model.ProviderType
import com.leadmap.app.domain.model.SavedLead

@Entity(tableName = "saved_leads")
data class SavedLeadEntity(
    @PrimaryKey val id: String,
    val name: String,
    val category: String,
    val address: String,
    val lat: Double,
    val lng: Double,
    val phone: String?,
    val website: String?,
    val rating: Double?,
    val reviewCount: Int,
    val openStatus: String,
    val providerSource: String,
    val status: String,
    val notes: String,
    val savedAt: Long,
    val updatedAt: Long
) {
    fun toDomain(): SavedLead = SavedLead(
        place = NormalizedPlace(
            id = id,
            name = name,
            category = category,
            address = address,
            lat = lat,
            lng = lng,
            phone = phone,
            website = website,
            rating = rating,
            reviewCount = reviewCount,
            openStatus = runCatching { OpenStatus.valueOf(openStatus) }.getOrDefault(OpenStatus.UNKNOWN),
            providerSource = runCatching { ProviderType.valueOf(providerSource) }.getOrDefault(ProviderType.OSM)
        ),
        status = runCatching { LeadStatus.valueOf(status) }.getOrDefault(LeadStatus.NEW),
        notes = notes,
        savedAt = savedAt,
        updatedAt = updatedAt
    )

    companion object {
        fun fromDomain(lead: SavedLead): SavedLeadEntity = SavedLeadEntity(
            id = lead.place.id,
            name = lead.place.name,
            category = lead.place.category,
            address = lead.place.address,
            lat = lead.place.lat,
            lng = lead.place.lng,
            phone = lead.place.phone,
            website = lead.place.website,
            rating = lead.place.rating,
            reviewCount = lead.place.reviewCount,
            openStatus = lead.place.openStatus.name,
            providerSource = lead.place.providerSource.name,
            status = lead.status.name,
            notes = lead.notes,
            savedAt = lead.savedAt,
            updatedAt = lead.updatedAt
        )
    }
}

@Entity(tableName = "cached_places")
data class CachedPlaceEntity(
    @PrimaryKey val id: String,
    val name: String,
    val category: String,
    val address: String,
    val lat: Double,
    val lng: Double,
    val phone: String?,
    val website: String?,
    val rating: Double?,
    val reviewCount: Int,
    val openStatus: String,
    val providerSource: String,
    val queryKey: String,
    val cachedAt: Long
) {
    fun toDomain(): NormalizedPlace = NormalizedPlace(
        id = id,
        name = name,
        category = category,
        address = address,
        lat = lat,
        lng = lng,
        phone = phone,
        website = website,
        rating = rating,
        reviewCount = reviewCount,
        openStatus = runCatching { OpenStatus.valueOf(openStatus) }.getOrDefault(OpenStatus.UNKNOWN),
        providerSource = runCatching { ProviderType.valueOf(providerSource) }.getOrDefault(ProviderType.OSM)
    )

    companion object {
        fun fromDomain(place: NormalizedPlace, queryKey: String, cachedAt: Long): CachedPlaceEntity =
            CachedPlaceEntity(
                id = place.id,
                name = place.name,
                category = place.category,
                address = place.address,
                lat = place.lat,
                lng = place.lng,
                phone = place.phone,
                website = place.website,
                rating = place.rating,
                reviewCount = place.reviewCount,
                openStatus = place.openStatus.name,
                providerSource = place.providerSource.name,
                queryKey = queryKey,
                cachedAt = cachedAt
            )
    }
}
