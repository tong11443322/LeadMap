package com.leadmap.app.presentation.leads

import android.content.Intent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.leadmap.app.data.export.LeadCsvExporter
import com.leadmap.app.domain.model.LeadStatus
import com.leadmap.app.domain.model.SavedLead
import com.leadmap.app.domain.repository.LeadRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SavedLeadsUiState(
    val allLeads: List<SavedLead> = emptyList(),
    val filteredLeads: List<SavedLead> = emptyList(),
    val searchQuery: String = "",
    val selectedStatusFilter: LeadStatus? = null,
    val newCount: Int = 0,
    val contactedCount: Int = 0,
    val closedWonCount: Int = 0,
    val isExporting: Boolean = false
)

sealed interface SavedLeadsEvent {
    data class ShowMessage(val message: String) : SavedLeadsEvent
    data class ShareCsv(val intent: Intent) : SavedLeadsEvent
}

@HiltViewModel
class SavedLeadsViewModel @Inject constructor(
    private val leadRepository: LeadRepository,
    private val csvExporter: LeadCsvExporter
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val statusFilter = MutableStateFlow<LeadStatus?>(null)
    private val isExporting = MutableStateFlow(false)

    private val _events = MutableSharedFlow<SavedLeadsEvent>()
    val events: SharedFlow<SavedLeadsEvent> = _events.asSharedFlow()

    val uiState: StateFlow<SavedLeadsUiState> = combine(
        leadRepository.observeLeads(),
        searchQuery,
        statusFilter,
        isExporting
    ) { leads, query, filter, exporting ->
        val q = query.trim().lowercase()
        val filtered = leads.filter { lead ->
            val matchesStatus = filter == null || lead.status == filter
            val matchesQuery = q.isEmpty() ||
                lead.place.name.lowercase().contains(q) ||
                lead.place.category.lowercase().contains(q) ||
                lead.place.address.lowercase().contains(q) ||
                lead.notes.lowercase().contains(q)
            matchesStatus && matchesQuery
        }

        SavedLeadsUiState(
            allLeads = leads,
            filteredLeads = filtered,
            searchQuery = query,
            selectedStatusFilter = filter,
            newCount = leads.count { it.status == LeadStatus.NEW },
            contactedCount = leads.count { it.status == LeadStatus.CONTACTED },
            closedWonCount = leads.count { it.status == LeadStatus.CLOSED_WON },
            isExporting = exporting
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SavedLeadsUiState()
    )

    fun onQueryChanged(query: String) {
        searchQuery.value = query
    }

    fun onStatusFilterSelected(status: LeadStatus?) {
        statusFilter.value = status
    }

    fun onUpdateLeadStatus(placeId: String, status: LeadStatus) {
        viewModelScope.launch {
            leadRepository.updateStatus(placeId, status)
            _events.emit(SavedLeadsEvent.ShowMessage("เปลี่ยนสถานะเป็น \"${status.labelTh}\" แล้ว"))
        }
    }

    fun onDeleteLead(lead: SavedLead) {
        viewModelScope.launch {
            leadRepository.deleteLead(lead.place.id)
            _events.emit(SavedLeadsEvent.ShowMessage("ลบ ${lead.place.name} เรียบร้อย"))
        }
    }

    fun onExportCsv() {
        val target = uiState.value.filteredLeads.ifEmpty { uiState.value.allLeads }
        if (target.isEmpty()) {
            viewModelScope.launch {
                _events.emit(SavedLeadsEvent.ShowMessage("ยังไม่มีรายชื่อ Lead สำหรับส่งออก"))
            }
            return
        }
        viewModelScope.launch {
            isExporting.value = true
            runCatching {
                csvExporter.exportAndCreateShareIntent(target)
            }.onSuccess { intent ->
                _events.emit(SavedLeadsEvent.ShareCsv(intent))
                _events.emit(SavedLeadsEvent.ShowMessage("สร้างไฟล์ CSV (${target.size} รายการ) พร้อมเปิดใน Excel แล้ว"))
            }.onFailure { err ->
                _events.emit(SavedLeadsEvent.ShowMessage("ส่งออกไม่สำเร็จ: ${err.message}"))
            }
            isExporting.value = false
        }
    }
}
