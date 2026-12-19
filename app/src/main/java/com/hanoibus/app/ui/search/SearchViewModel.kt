package com.hanoibus.app.ui.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.hanoibus.app.data.local.entity.StopEntity
import com.hanoibus.app.data.repository.RouteRepository
import com.hanoibus.app.domain.RouteFinder
import com.hanoibus.app.domain.RouteOption
import com.hanoibus.app.domain.RouteSearchResult
import com.hanoibus.app.util.VietnameseTextUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class SearchFieldFocus {
    NONE,
    ORIGIN,
    DESTINATION
}

sealed interface SearchResultsState {
    data object Idle : SearchResultsState
    data object Loading : SearchResultsState
    data class Success(
        val origin: StopEntity,
        val destination: StopEntity,
        val options: List<RouteOption>
    ) : SearchResultsState

    data class ValidationError(val message: String) : SearchResultsState
    data class Empty(val message: String) : SearchResultsState
}

data class SearchUiState(
    val originQuery: String = "",
    val destQuery: String = "",
    val selectedOriginStop: StopEntity? = null,
    val selectedDestStop: StopEntity? = null,
    val focusedField: SearchFieldFocus = SearchFieldFocus.NONE,
    val suggestions: List<StopEntity> = emptyList(),
    val resultsState: SearchResultsState = SearchResultsState.Idle
)

class SearchViewModel(
    private val routeRepository: RouteRepository,
    private val routeFinder: RouteFinder
) : ViewModel() {

    private val _uiState = MutableStateFlow(SearchUiState())
    val uiState: StateFlow<SearchUiState> = _uiState.asStateFlow()

    private var cachedStops: List<StopEntity> = emptyList()

    init {
        viewModelScope.launch(Dispatchers.IO) {
            cachedStops = routeRepository.getAllStops()
            val currentFocus = _uiState.value.focusedField
            if (currentFocus != SearchFieldFocus.NONE) {
                updateSuggestions(currentFocus)
            }
        }
    }

    fun onFieldFocused(field: SearchFieldFocus) {
        _uiState.update { it.copy(focusedField = field) }
        updateSuggestions(field)
    }

    fun onOriginQueryChange(value: String) {
        _uiState.update {
            it.copy(
                originQuery = value,
                selectedOriginStop = null,
                focusedField = SearchFieldFocus.ORIGIN,
                resultsState = if (it.resultsState is SearchResultsState.ValidationError) {
                    SearchResultsState.Idle
                } else {
                    it.resultsState
                }
            )
        }
        updateSuggestions(SearchFieldFocus.ORIGIN)
    }

    fun onDestQueryChange(value: String) {
        _uiState.update {
            it.copy(
                destQuery = value,
                selectedDestStop = null,
                focusedField = SearchFieldFocus.DESTINATION,
                resultsState = if (it.resultsState is SearchResultsState.ValidationError) {
                    SearchResultsState.Idle
                } else {
                    it.resultsState
                }
            )
        }
        updateSuggestions(SearchFieldFocus.DESTINATION)
    }

    fun selectSuggestion(stop: StopEntity) {
        val currentFocus = _uiState.value.focusedField
        _uiState.update { state ->
            when (currentFocus) {
                SearchFieldFocus.ORIGIN -> state.copy(
                    originQuery = stop.name,
                    selectedOriginStop = stop,
                    focusedField = SearchFieldFocus.NONE,
                    suggestions = emptyList()
                )
                SearchFieldFocus.DESTINATION -> state.copy(
                    destQuery = stop.name,
                    selectedDestStop = stop,
                    focusedField = SearchFieldFocus.NONE,
                    suggestions = emptyList()
                )
                SearchFieldFocus.NONE -> state
            }
        }
    }

    fun clearSuggestions() {
        _uiState.update { it.copy(focusedField = SearchFieldFocus.NONE, suggestions = emptyList()) }
    }

    fun swapPoints() {
        val current = _uiState.value
        val newOriginQuery = current.destQuery
        val newDestQuery = current.originQuery
        val newOriginStop = current.selectedDestStop
        val newDestStop = current.selectedOriginStop

        _uiState.update {
            it.copy(
                originQuery = newOriginQuery,
                destQuery = newDestQuery,
                selectedOriginStop = newOriginStop,
                selectedDestStop = newDestStop,
                focusedField = SearchFieldFocus.NONE,
                suggestions = emptyList()
            )
        }
        if (newOriginQuery.isNotBlank() && newDestQuery.isNotBlank()) {
            performSearch()
        }
    }

    fun applyQuickQuery(origin: String, destination: String) {
        val originStop = cachedStops.firstOrNull {
            VietnameseTextUtils.matchesQuery(it.name, origin)
        }
        val destStop = cachedStops.firstOrNull {
            VietnameseTextUtils.matchesQuery(it.name, destination)
        }
        _uiState.update {
            it.copy(
                originQuery = originStop?.name ?: origin,
                destQuery = destStop?.name ?: destination,
                selectedOriginStop = originStop,
                selectedDestStop = destStop,
                focusedField = SearchFieldFocus.NONE,
                suggestions = emptyList()
            )
        }
        performSearch()
    }

    fun performSearch() {
        val state = _uiState.value
        val originInput = state.selectedOriginStop?.stopId ?: state.originQuery.trim()
        val destInput = state.selectedDestStop?.stopId ?: state.destQuery.trim()

        _uiState.update {
            it.copy(
                focusedField = SearchFieldFocus.NONE,
                suggestions = emptyList(),
                resultsState = SearchResultsState.Loading
            )
        }

        viewModelScope.launch(Dispatchers.IO) {
            if (cachedStops.isEmpty()) {
                cachedStops = routeRepository.getAllStops()
            }
            when (val result = routeFinder.search(originInput, destInput)) {
                is RouteSearchResult.Success -> {
                    _uiState.update {
                        it.copy(
                            originQuery = result.origin.name,
                            destQuery = result.destination.name,
                            selectedOriginStop = result.origin,
                            selectedDestStop = result.destination,
                            resultsState = if (result.options.isEmpty()) {
                                SearchResultsState.Empty(
                                    "Chưa tìm thấy lộ trình phù hợp từ ${result.origin.name} đến ${result.destination.name}."
                                )
                            } else {
                                SearchResultsState.Success(
                                    origin = result.origin,
                                    destination = result.destination,
                                    options = result.options
                                )
                            }
                        )
                    }
                }
                is RouteSearchResult.ValidationError -> {
                    _uiState.update {
                        it.copy(resultsState = SearchResultsState.ValidationError(result.message))
                    }
                }
                is RouteSearchResult.NotFound -> {
                    _uiState.update {
                        it.copy(resultsState = SearchResultsState.Empty(result.message))
                    }
                }
            }
        }
    }

    private fun updateSuggestions(field: SearchFieldFocus) {
        val state = _uiState.value
        val query = when (field) {
            SearchFieldFocus.ORIGIN -> state.originQuery
            SearchFieldFocus.DESTINATION -> state.destQuery
            SearchFieldFocus.NONE -> {
                _uiState.update { it.copy(suggestions = emptyList()) }
                return
            }
        }.trim()

        val filtered = if (query.isEmpty()) {
            cachedStops.take(6)
        } else {
            cachedStops.filter { stop ->
                VietnameseTextUtils.matchesQuery(stop.name, query) ||
                    VietnameseTextUtils.matchesQuery(stop.address, query)
            }.take(6)
        }
        _uiState.update { it.copy(suggestions = filtered) }
    }

    class Factory(
        private val routeRepository: RouteRepository,
        private val routeFinder: RouteFinder
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SearchViewModel(routeRepository, routeFinder) as T
        }
    }
}
