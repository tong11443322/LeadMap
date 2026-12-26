package com.leadmap.app.presentation.detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.leadmap.app.domain.model.LeadStatus
import com.leadmap.app.domain.model.NormalizedPlace
import com.leadmap.app.domain.model.SavedLead
import com.leadmap.app.domain.repository.LeadRepository
import com.leadmap.app.domain.repository.PlaceSearchRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class PlaceDetailUiState(
    val place: NormalizedPlace? = null,
    val savedLead: SavedLead? = null,
    val selectedStatus: LeadStatus = LeadStatus.NEW,
    val notesDraft: String = "",
    val isLoading: Boolean = true,
    val isNotesDirty: Boolean = false,
    val errorMessage: String? = null
) {
    val isSaved: Boolean get() = savedLead != null
}

sealed interface PlaceDetailEvent {
    data class ShowMessage(val message: String) : PlaceDetailEvent
}

@HiltViewModel
class PlaceDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val searchRepository: PlaceSearchRepository,
    private val leadRepository: LeadRepository
) : ViewModel() {

    private val placeId: String = checkNotNull(savedStateHandle["placeId"])

    private val _uiState = MutableStateFlow(PlaceDetailUiState())
    val uiState: StateFlow<PlaceDetailUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<PlaceDetailEvent>()
    val events: SharedFlow<PlaceDetailEvent> = _events.asSharedFlow()

    init {
        loadDetails()
        observeSavedState()
    }

    private fun loadDetails() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            searchRepository.getPlaceDetails(placeId).fold(
                onSuccess = { place ->
                    _uiState.update { it.copy(place = place, isLoading = false) }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = error.message ?: "ไม่พบข้อมูลธุรกิจ"
                        )
                    }
                }
            )
        }
    }

    private fun observeSavedState() {
        viewModelScope.launch {
            leadRepository.observeLead(placeId).collect { saved ->
                _uiState.update { current ->
                    current.copy(
                        savedLead = saved,
                        place = saved?.place ?: current.place,
                        selectedStatus = saved?.status ?: current.selectedStatus,
                        notesDraft = if (!current.isNotesDirty) saved?.notes.orEmpty() else current.notesDraft
                    )
                }
            }
        }
    }

    fun onToggleSaveLead() {
        val place = _uiState.value.place ?: return
        viewModelScope.launch {
            if (_uiState.value.isSaved) {
                leadRepository.deleteLead(place.id)
                _uiState.update { it.copy(isNotesDirty = false) }
                _events.emit(PlaceDetailEvent.ShowMessage("ลบออกจากรายการ Lead แล้ว"))
            } else {
                leadRepository.saveLead(
                    place = place,
                    status = _uiState.value.selectedStatus,
                    notes = _uiState.value.notesDraft
                )
                _uiState.update { it.copy(isNotesDirty = false) }
                _events.emit(PlaceDetailEvent.ShowMessage("บันทึก ${place.name} เป็น Lead สำเร็จ"))
            }
        }
    }

    fun onSelectStatus(status: LeadStatus) {
        val place = _uiState.value.place ?: return
        _uiState.update { it.copy(selectedStatus = status) }
        viewModelScope.launch {
            if (_uiState.value.isSaved) {
                leadRepository.updateStatus(place.id, status)
            } else {
                leadRepository.saveLead(place, status = status, notes = _uiState.value.notesDraft)
            }
            _events.emit(PlaceDetailEvent.ShowMessage("อัปเดตสถานะเป็น \"${status.labelTh}\" แล้ว"))
        }
    }

    fun onNotesChanged(notes: String) {
        _uiState.update { it.copy(notesDraft = notes, isNotesDirty = true) }
    }

    fun onSaveNotes() {
        val place = _uiState.value.place ?: return
        val draft = _uiState.value.notesDraft.trim()
        viewModelScope.launch {
            if (_uiState.value.isSaved) {
                leadRepository.updateNotes(place.id, draft)
            } else {
                leadRepository.saveLead(
                    place = place,
                    status = _uiState.value.selectedStatus,
                    notes = draft
                )
            }
            _uiState.update { it.copy(notesDraft = draft, isNotesDirty = false) }
            _events.emit(PlaceDetailEvent.ShowMessage("บันทึกโน้ตการขายเรียบร้อย"))
        }
    }
}
