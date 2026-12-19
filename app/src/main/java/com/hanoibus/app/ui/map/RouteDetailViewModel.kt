package com.hanoibus.app.ui.map

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.hanoibus.app.data.local.dao.RouteStopWithInfo
import com.hanoibus.app.data.local.entity.RouteEntity
import com.hanoibus.app.data.repository.RouteRepository
import com.hanoibus.app.domain.RouteFinder
import com.hanoibus.app.domain.RouteLeg
import com.hanoibus.app.domain.RouteOption
import com.hanoibus.app.ui.navigation.JourneySelectionHolder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class StopDetailItem(
    val stop: RouteStopWithInfo,
    val isOrigin: Boolean,
    val isDestination: Boolean,
    val transferRouteCodes: List<String>
)

data class RouteDetailUiState(
    val isLoading: Boolean = true,
    val route: RouteEntity? = null,
    val directionId: Int = 0,
    val direction0Label: String = "Lượt đi",
    val direction1Label: String = "Lượt về",
    val stops: List<StopDetailItem> = emptyList(),
    val legOptions: List<RouteLeg> = emptyList(),
    val selectedLegIndex: Int = 0,
    val errorMessage: String? = null
)

class RouteDetailViewModel(
    private val routeRepository: RouteRepository,
    private val journeySelectionHolder: JourneySelectionHolder,
    initialRouteId: String,
    initialDirectionId: Int
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        RouteDetailUiState(
            isLoading = true,
            directionId = initialDirectionId
        )
    )
    val uiState: StateFlow<RouteDetailUiState> = _uiState.asStateFlow()

    private var currentRouteId: String = initialRouteId
    private var currentDirectionId: Int = initialDirectionId
    private var allRoutesMap: Map<String, RouteEntity> = emptyMap()
    private var routesPassingByStop: Map<String, Set<String>> = emptyMap()

    init {
        val currentOption = journeySelectionHolder.selectedOption.value
        val matchingLegIdx = currentOption?.legs?.indexOfFirst {
            it.route.routeId == initialRouteId
        }?.takeIf { it >= 0 } ?: 0

        _uiState.update {
            it.copy(
                legOptions = currentOption?.legs.orEmpty(),
                selectedLegIndex = matchingLegIdx
            )
        }
        loadRouteDetails(currentRouteId, currentDirectionId)
    }

    fun selectDirection(directionId: Int) {
        if (directionId == currentDirectionId && !_uiState.value.isLoading) return
        currentDirectionId = directionId
        loadRouteDetails(currentRouteId, currentDirectionId)
    }

    fun selectLeg(index: Int) {
        val legs = _uiState.value.legOptions
        if (index !in legs.indices) return
        val leg = legs[index]
        currentRouteId = leg.route.routeId
        currentDirectionId = leg.directionId
        _uiState.update { it.copy(selectedLegIndex = index) }
        loadRouteDetails(currentRouteId, currentDirectionId)
    }

    fun applyCurrentRouteToMap(onReady: () -> Unit) {
        val state = _uiState.value
        val currentOption = journeySelectionHolder.selectedOption.value
        // If user is simply viewing a leg of the already-selected route option with same direction, keep it!
        val matchesExisting = currentOption?.legs?.any {
            it.route.routeId == currentRouteId && it.directionId == currentDirectionId
        } == true
        if (matchesExisting) {
            onReady()
            return
        }

        val route = state.route ?: return onReady()
        viewModelScope.launch(Dispatchers.IO) {
            val stopEntities = routeRepository.getRouteStopDetails(route.routeId, currentDirectionId)
            val mappedStops = stopEntities.map { s ->
                com.hanoibus.app.data.local.entity.StopEntity(
                    stopId = s.stopId,
                    name = s.stopName,
                    address = s.stopAddress,
                    lat = s.lat,
                    lng = s.lng
                )
            }
            if (mappedStops.size >= 2) {
                val duration = (stopEntities.last().estMinutesFromStart - stopEntities.first().estMinutesFromStart).coerceAtLeast(1)
                val dist = (stopEntities.last().estKmFromStart - stopEntities.first().estKmFromStart).coerceAtLeast(0.1f)
                val newOption = RouteOption(
                    legs = listOf(
                        RouteLeg(
                            route = route,
                            directionId = currentDirectionId,
                            fromStop = mappedStops.first(),
                            toStop = mappedStops.last(),
                            stopsInLeg = mappedStops,
                            durationMin = duration,
                            distanceKm = dist,
                            fareVnd = route.fareVnd
                        )
                    )
                )
                journeySelectionHolder.select(newOption)
            }
            onReady()
        }
    }

    private fun loadRouteDetails(routeId: String, directionId: Int) {
        _uiState.update { it.copy(isLoading = true, directionId = directionId, errorMessage = null) }
        viewModelScope.launch(Dispatchers.IO) {
            if (allRoutesMap.isEmpty()) {
                val allRoutes = routeRepository.getAllRoutes()
                allRoutesMap = allRoutes.associateBy { it.routeId }
                val allRouteStops = routeRepository.getAllRouteStops()
                routesPassingByStop = allRouteStops
                    .groupBy { it.stopId }
                    .mapValues { (_, list) -> list.map { it.routeId }.toSet() }
            }

            val route = allRoutesMap[routeId] ?: routeRepository.getRouteById(routeId)
            if (route == null) {
                _uiState.update {
                    it.copy(isLoading = false, errorMessage = "Không tìm thấy thông tin tuyến xe.")
                }
                return@launch
            }

            val dir0Stops = routeRepository.getRouteStopDetails(routeId, 0)
            val dir1Stops = routeRepository.getRouteStopDetails(routeId, 1)
            val activeStops = if (directionId == 0) dir0Stops else dir1Stops

            val activeOption = journeySelectionHolder.selectedOption.value
            val matchingLeg = activeOption?.legs?.firstOrNull {
                it.route.routeId == routeId && it.directionId == directionId
            }

            val originId = matchingLeg?.fromStop?.stopId ?: activeStops.firstOrNull()?.stopId
            val destId = matchingLeg?.toStop?.stopId ?: activeStops.lastOrNull()?.stopId

            val items = activeStops.map { stop ->
                val transfers = routesPassingByStop[stop.stopId].orEmpty()
                    .filter { it != routeId }
                    .mapNotNull { allRoutesMap[it]?.code }
                    .sorted()
                    .map { "T$it" }
                StopDetailItem(
                    stop = stop,
                    isOrigin = stop.stopId == originId,
                    isDestination = stop.stopId == destId,
                    transferRouteCodes = transfers
                )
            }

            val dir0Label = if (dir0Stops.size >= 2) {
                "${shortStopName(dir0Stops.first().stopName)} → ${shortStopName(dir0Stops.last().stopName)}"
            } else "Lượt đi"
            val dir1Label = if (dir1Stops.size >= 2) {
                "${shortStopName(dir1Stops.first().stopName)} → ${shortStopName(dir1Stops.last().stopName)}"
            } else "Lượt về"

            _uiState.update {
                it.copy(
                    isLoading = false,
                    route = route,
                    directionId = directionId,
                    direction0Label = dir0Label,
                    direction1Label = dir1Label,
                    stops = items
                )
            }
        }
    }

    private fun shortStopName(name: String): String =
        name.removePrefix("Bến xe ").removePrefix("Trung tâm Hành chính ")

    class Factory(
        private val routeRepository: RouteRepository,
        private val journeySelectionHolder: JourneySelectionHolder,
        private val routeId: String,
        private val directionId: Int
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return RouteDetailViewModel(
                routeRepository = routeRepository,
                journeySelectionHolder = journeySelectionHolder,
                initialRouteId = routeId,
                initialDirectionId = directionId
            ) as T
        }
    }
}
