package com.hanoibus.app.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.hanoibus.app.data.local.SessionManager
import com.hanoibus.app.data.repository.RouteRepository
import com.hanoibus.app.data.repository.TripRepository
import com.hanoibus.app.domain.RouteFinder
import com.hanoibus.app.domain.RouteOption
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch

data class TripHistoryDisplayItem(
    val tripId: String,
    val routeId: String,
    val routeCode: String,
    val originStopId: String,
    val originName: String,
    val destStopId: String,
    val destName: String,
    val durationMin: Int,
    val farePaidVnd: Int,
    val completedAt: Long
)

data class TripHistoryUiState(
    val isLoading: Boolean = true,
    val trips: List<TripHistoryDisplayItem> = emptyList(),
    val totalTrips: Int = 0,
    val totalFareVnd: Int = 0
)

@OptIn(ExperimentalCoroutinesApi::class)
class TripHistoryViewModel(
    sessionManager: SessionManager,
    private val tripRepository: TripRepository,
    private val routeRepository: RouteRepository,
    private val routeFinder: RouteFinder
) : ViewModel() {

    private val _uiState = MutableStateFlow(TripHistoryUiState())
    val uiState: StateFlow<TripHistoryUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch(Dispatchers.IO) {
            val routesMap = routeRepository.getAllRoutes().associateBy { it.routeId }
            val stopsMap = routeRepository.getAllStops().associateBy { it.stopId }

            sessionManager.currentUserId
                .flatMapLatest { uid ->
                    if (uid.isNullOrBlank()) flowOf(emptyList())
                    else tripRepository.observeTripHistories(uid)
                }
                .collectLatest { entities ->
                    val items = entities.map { trip ->
                        TripHistoryDisplayItem(
                            tripId = trip.tripId,
                            routeId = trip.routeId,
                            routeCode = routesMap[trip.routeId]?.code ?: "32",
                            originStopId = trip.originStopId,
                            originName = stopsMap[trip.originStopId]?.name ?: trip.originStopId,
                            destStopId = trip.destStopId,
                            destName = stopsMap[trip.destStopId]?.name ?: trip.destStopId,
                            durationMin = trip.durationMin,
                            farePaidVnd = trip.farePaidVnd,
                            completedAt = trip.completedAt
                        )
                    }
                    _uiState.value = TripHistoryUiState(
                        isLoading = false,
                        trips = items,
                        totalTrips = items.size,
                        totalFareVnd = items.sumOf { it.farePaidVnd }
                    )
                }
        }
    }

    fun resolveOptionForRepeat(item: TripHistoryDisplayItem, onResolved: (RouteOption?) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            val options = routeFinder.findRoutes(
                originStopId = item.originStopId,
                destStopId = item.destStopId,
                routes = routeRepository.getAllRoutes(),
                stops = routeRepository.getAllStops(),
                routeStops = routeRepository.getAllRouteStops()
            )
            val matched = options.firstOrNull { opt ->
                opt.legs.first().route.routeId == item.routeId
            } ?: options.firstOrNull()
            onResolved(matched)
        }
    }

    class Factory(
        private val sessionManager: SessionManager,
        private val tripRepository: TripRepository,
        private val routeRepository: RouteRepository,
        private val routeFinder: RouteFinder
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return TripHistoryViewModel(sessionManager, tripRepository, routeRepository, routeFinder) as T
        }
    }
}
