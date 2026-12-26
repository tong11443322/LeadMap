package com.leadmap.app.presentation.discover

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.leadmap.app.domain.model.DirectionsResult
import com.leadmap.app.domain.model.LatLng
import com.leadmap.app.domain.model.NormalizedPlace
import com.leadmap.app.domain.model.ProviderConfig
import com.leadmap.app.domain.model.ProviderType
import com.leadmap.app.domain.model.SearchFilters
import com.leadmap.app.domain.repository.LeadRepository
import com.leadmap.app.domain.repository.PlaceSearchRepository
import com.leadmap.app.domain.repository.ProviderSettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class MapDiscoveryUiState(
    val filters: SearchFilters = SearchFilters(),
    val places: List<NormalizedPlace> = emptyList(),
    val selectedPlace: NormalizedPlace? = null,
    val savedLeadIds: Set<String> = emptySet(),
    val activeProvider: ProviderType = ProviderType.OSM,
    val activeApiKey: String = "",
    val isLoading: Boolean = true,
    val isPreviewSheetOpen: Boolean = false,
    val routePreview: DirectionsResult? = null,
    val noticeBanner: String? = null,
    val errorMessage: String? = null,
    val fromCache: Boolean = false,
    val usedSampleData: Boolean = false
)

sealed interface MapDiscoveryEvent {
    data class ShowMessage(val message: String) : MapDiscoveryEvent
}

@HiltViewModel
class MapDiscoveryViewModel @Inject constructor(
    private val searchRepository: PlaceSearchRepository,
    private val leadRepository: LeadRepository,
    private val settingsRepository: ProviderSettingsRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(MapDiscoveryUiState())
    val uiState: StateFlow<MapDiscoveryUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<MapDiscoveryEvent>()
    val events: SharedFlow<MapDiscoveryEvent> = _events.asSharedFlow()

    private var searchJob: Job? = null
    private var lastObservedProvider: ProviderType? = null

    init {
        viewModelScope.launch {
            leadRepository.observeLeadIds().collect { ids ->
                _uiState.update { it.copy(savedLeadIds = ids) }
            }
        }

        viewModelScope.launch {
            settingsRepository.configFlow
                .map { Triple(it.activeProvider, it.keyFor(it.activeProvider), it.useDemoFallbackWhenUnavailable) }
                .distinctUntilChanged()
                .collect { (provider, apiKey, _) ->
                    val providerChanged = lastObservedProvider != null && lastObservedProvider != provider
                    lastObservedProvider = provider
                    _uiState.update {
                        it.copy(
                            activeProvider = provider,
                            activeApiKey = apiKey,
                            routePreview = if (providerChanged) null else it.routePreview
                        )
                    }
                    if (providerChanged) {
                        _events.emit(MapDiscoveryEvent.ShowMessage("สลับแผนที่เป็น ${provider.displayName} แล้ว"))
                    }
                    executeSearch(immediate = true)
                }
        }
    }

    fun onQueryChanged(query: String) {
        _uiState.update { it.copy(filters = it.filters.copy(query = query)) }
        executeSearch(immediate = false)
    }

    fun onSubmitSearch() {
        executeSearch(immediate = true)
    }

    fun onClearQuery() {
        _uiState.update { it.copy(filters = it.filters.copy(query = "")) }
        executeSearch(immediate = true)
    }

    fun onCategorySelected(category: String) {
        _uiState.update { it.copy(filters = it.filters.copy(category = category)) }
        executeSearch(immediate = true)
    }

    fun onRadiusSelected(radiusKm: Int) {
        _uiState.update { it.copy(filters = it.filters.copy(radiusKm = radiusKm)) }
        executeSearch(immediate = true)
    }

    fun onToggleOpenNow() {
        _uiState.update {
            it.copy(filters = it.filters.copy(openNowOnly = !it.filters.openNowOnly))
        }
        executeSearch(immediate = true)
    }

    fun onPlaceSelected(place: NormalizedPlace) {
        _uiState.update {
            it.copy(
                selectedPlace = place,
                isPreviewSheetOpen = true,
                routePreview = null
            )
        }
    }

    fun onDismissPreview() {
        _uiState.update { it.copy(isPreviewSheetOpen = false) }
    }

    fun onResetFilters() {
        _uiState.update {
            it.copy(
                filters = SearchFilters(
                    centerLat = it.filters.centerLat,
                    centerLng = it.filters.centerLng
                )
            )
        }
        executeSearch(immediate = true)
    }

    fun onRecenterCenter(lat: Double, lng: Double) {
        _uiState.update {
            it.copy(filters = it.filters.copy(centerLat = lat, centerLng = lng))
        }
        executeSearch(immediate = true)
    }

    fun onQuickToggleSaveLead(place: NormalizedPlace) {
        viewModelScope.launch {
            val isSaved = place.id in _uiState.value.savedLeadIds
            if (isSaved) {
                leadRepository.deleteLead(place.id)
                _events.emit(MapDiscoveryEvent.ShowMessage("ลบ ${place.name} ออกจากรายการ Lead แล้ว"))
            } else {
                leadRepository.saveLead(place)
                _events.emit(MapDiscoveryEvent.ShowMessage("บันทึก ${place.name} เป็น Lead ใหม่เรียบร้อย"))
            }
        }
    }

    fun onRequestDirections(place: NormalizedPlace) {
        viewModelScope.launch {
            val filters = _uiState.value.filters
            val origin = LatLng(filters.centerLat, filters.centerLng)
            val destination = LatLng(place.lat, place.lng)
            searchRepository.getDirections(origin, destination).onSuccess { route ->
                _uiState.update { it.copy(routePreview = route, selectedPlace = place) }
                _events.emit(MapDiscoveryEvent.ShowMessage("แสดงเส้นทางไปยัง ${place.name}"))
            }.onFailure { err ->
                _events.emit(MapDiscoveryEvent.ShowMessage("คำนวณเส้นทางไม่สำเร็จ: ${err.message}"))
            }
        }
    }

    fun onClearRoute() {
        _uiState.update { it.copy(routePreview = null) }
    }

    fun onQuickSwitchProvider(provider: ProviderType) {
        viewModelScope.launch {
            settingsRepository.setActiveProvider(provider)
        }
    }

    private fun executeSearch(immediate: Boolean) {
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            if (!immediate) delay(350)
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val result = searchRepository.searchPlaces(_uiState.value.filters)
            result.fold(
                onSuccess = { outcome ->
                    _uiState.update { current ->
                        val refreshedSelected = current.selectedPlace?.let { sel ->
                            outcome.places.firstOrNull { it.id == sel.id }
                        }
                        current.copy(
                            places = outcome.places,
                            selectedPlace = refreshedSelected ?: outcome.places.firstOrNull(),
                            isLoading = false,
                            fromCache = outcome.fromCache,
                            usedSampleData = outcome.usedSampleData,
                            noticeBanner = outcome.notice,
                            errorMessage = null
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            places = emptyList(),
                            isLoading = false,
                            errorMessage = error.message ?: "ไม่สามารถค้นหาข้อมูลธุรกิจได้"
                        )
                    }
                }
            )
        }
    }
}
