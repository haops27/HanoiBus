package com.hanoibus.app.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.hanoibus.app.data.local.SessionManager
import com.hanoibus.app.data.local.entity.TransitCardEntity
import com.hanoibus.app.data.local.entity.UserEntity
import com.hanoibus.app.data.repository.AuthRepository
import com.hanoibus.app.data.repository.CardRepository
import com.hanoibus.app.data.repository.NotificationRepository
import com.hanoibus.app.data.repository.RouteRepository
import com.hanoibus.app.data.repository.TripRepository
import com.hanoibus.app.domain.RouteFinder
import com.hanoibus.app.domain.RouteOption
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class RecentTripPreview(
    val routeId: String,
    val routeCode: String,
    val originStopId: String,
    val originName: String,
    val destStopId: String,
    val destName: String,
    val durationMin: Int,
    val fareVnd: Int,
    val isFromHistory: Boolean
)

data class HomeUiState(
    val user: UserEntity? = null,
    val card: TransitCardEntity? = null,
    val routeCount: Int = 0,
    val tripCount: Int = 0,
    val unreadNotificationsCount: Int = 0,
    val recentTrip: RecentTripPreview? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModel(
    private val sessionManager: SessionManager,
    private val authRepository: AuthRepository,
    private val cardRepository: CardRepository,
    private val routeRepository: RouteRepository,
    private val tripRepository: TripRepository,
    private val notificationRepository: NotificationRepository,
    private val routeFinder: RouteFinder
) : ViewModel() {

    private val _recentTripPreview = MutableStateFlow<RecentTripPreview?>(null)

    private val userFlow = sessionManager.currentUserId.flatMapLatest { uid ->
        if (uid.isNullOrBlank()) flowOf(null) else authRepository.observeUser(uid)
    }
    private val cardFlow = sessionManager.currentUserId.flatMapLatest { uid ->
        if (uid.isNullOrBlank()) flowOf(null) else cardRepository.observeCard(uid)
    }
    private val unreadFlow = sessionManager.currentUserId.flatMapLatest { uid ->
        if (uid.isNullOrBlank()) flowOf(0) else notificationRepository.observeUnreadCount(uid)
    }
    private val tripsFlow = sessionManager.currentUserId.flatMapLatest { uid ->
        if (uid.isNullOrBlank()) flowOf(emptyList()) else tripRepository.observeTripHistories(uid)
    }

    val uiState: StateFlow<HomeUiState> = combine(
        userFlow,
        cardFlow,
        routeRepository.observeAllRoutes(),
        unreadFlow,
        tripsFlow,
        _recentTripPreview
    ) { values ->
        val user = values[0] as UserEntity?
        val card = values[1] as TransitCardEntity?
        @Suppress("UNCHECKED_CAST")
        val routes = values[2] as List<com.hanoibus.app.data.local.entity.RouteEntity>
        val unreadCount = values[3] as Int
        @Suppress("UNCHECKED_CAST")
        val trips = values[4] as List<com.hanoibus.app.data.local.entity.TripHistoryEntity>
        val preview = values[5] as RecentTripPreview?

        HomeUiState(
            user = user,
            card = card,
            routeCount = routes.size,
            tripCount = trips.size,
            unreadNotificationsCount = unreadCount,
            recentTrip = preview
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = HomeUiState()
    )

    init {
        viewModelScope.launch(Dispatchers.IO) {
            tripsFlow.collect { trips ->
                val latest = trips.firstOrNull()
                if (latest != null) {
                    val route = routeRepository.getRouteById(latest.routeId)
                    val origin = routeRepository.getStopById(latest.originStopId)
                    val dest = routeRepository.getStopById(latest.destStopId)
                    _recentTripPreview.value = RecentTripPreview(
                        routeId = latest.routeId,
                        routeCode = route?.code ?: "32",
                        originStopId = latest.originStopId,
                        originName = origin?.name ?: "Nhổn",
                        destStopId = latest.destStopId,
                        destName = dest?.name ?: "Mỹ Đình",
                        durationMin = latest.durationMin,
                        fareVnd = latest.farePaidVnd,
                        isFromHistory = true
                    )
                } else {
                    _recentTripPreview.value = RecentTripPreview(
                        routeId = "route_32",
                        routeCode = "32",
                        originStopId = "stop_nhon",
                        originName = "Nhổn",
                        destStopId = "stop_my_dinh",
                        destName = "Bến xe Mỹ Đình",
                        durationMin = 18,
                        fareVnd = 7000,
                        isFromHistory = false
                    )
                }
            }
        }
    }

    fun resolveRecentTripOption(onResolved: (RouteOption?) -> Unit) {
        val preview = _recentTripPreview.value ?: return onResolved(null)
        viewModelScope.launch(Dispatchers.IO) {
            val options = routeFinder.findRoutes(
                originStopId = preview.originStopId,
                destStopId = preview.destStopId,
                routes = routeRepository.getAllRoutes(),
                stops = routeRepository.getAllStops(),
                routeStops = routeRepository.getAllRouteStops()
            )
            val matched = options.firstOrNull { opt ->
                opt.isDirect && opt.legs.first().route.routeId == preview.routeId
            } ?: options.firstOrNull()
            onResolved(matched)
        }
    }

    class Factory(
        private val sessionManager: SessionManager,
        private val authRepository: AuthRepository,
        private val cardRepository: CardRepository,
        private val routeRepository: RouteRepository,
        private val tripRepository: TripRepository,
        private val notificationRepository: NotificationRepository,
        private val routeFinder: RouteFinder
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return HomeViewModel(
                sessionManager,
                authRepository,
                cardRepository,
                routeRepository,
                tripRepository,
                notificationRepository,
                routeFinder
            ) as T
        }
    }
}
