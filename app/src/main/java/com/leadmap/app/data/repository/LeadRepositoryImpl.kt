package com.leadmap.app.data.repository

import com.leadmap.app.data.local.SavedLeadDao
import com.leadmap.app.data.local.SavedLeadEntity
import com.leadmap.app.domain.model.LeadStatus
import com.leadmap.app.domain.model.NormalizedPlace
import com.leadmap.app.domain.model.SavedLead
import com.leadmap.app.domain.repository.LeadRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LeadRepositoryImpl @Inject constructor(
    private val savedLeadDao: SavedLeadDao
) : LeadRepository {

    override fun observeLeads(): Flow<List<SavedLead>> =
        savedLeadDao.observeAll().map { list -> list.map { it.toDomain() } }

    override fun observeLead(placeId: String): Flow<SavedLead?> =
        savedLeadDao.observeById(placeId).map { it?.toDomain() }

    override fun observeLeadIds(): Flow<Set<String>> =
        savedLeadDao.observeIds().map { it.toSet() }

    override suspend fun saveLead(
        place: NormalizedPlace,
        status: LeadStatus,
        notes: String
    ) {
        val now = System.currentTimeMillis()
        val existing = savedLeadDao.getById(place.id)
        val merged = SavedLead(
            place = place,
            status = existing?.let { runCatching { LeadStatus.valueOf(it.status) }.getOrNull() } ?: status,
            notes = if (notes.isNotBlank()) notes else existing?.notes.orEmpty(),
            savedAt = existing?.savedAt ?: now,
            updatedAt = now
        )
        savedLeadDao.upsert(SavedLeadEntity.fromDomain(merged))
    }

    override suspend fun updateStatus(placeId: String, status: LeadStatus) {
        savedLeadDao.updateStatus(placeId, status.name, System.currentTimeMillis())
    }

    override suspend fun updateNotes(placeId: String, notes: String) {
        savedLeadDao.updateNotes(placeId, notes, System.currentTimeMillis())
    }

    override suspend fun deleteLead(placeId: String) {
        savedLeadDao.deleteById(placeId)
    }

    override suspend fun getAllLeadsSnapshot(): List<SavedLead> =
        savedLeadDao.getAllSnapshot().map { it.toDomain() }
}
