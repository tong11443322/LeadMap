package com.leadmap.app.domain.repository

import com.leadmap.app.domain.model.LeadStatus
import com.leadmap.app.domain.model.NormalizedPlace
import com.leadmap.app.domain.model.SavedLead
import kotlinx.coroutines.flow.Flow

interface LeadRepository {
    fun observeLeads(): Flow<List<SavedLead>>
    fun observeLead(placeId: String): Flow<SavedLead?>
    fun observeLeadIds(): Flow<Set<String>>
    suspend fun saveLead(place: NormalizedPlace, status: LeadStatus = LeadStatus.NEW, notes: String = "")
    suspend fun updateStatus(placeId: String, status: LeadStatus)
    suspend fun updateNotes(placeId: String, notes: String)
    suspend fun deleteLead(placeId: String)
    suspend fun getAllLeadsSnapshot(): List<SavedLead>
}
