package com.hanoibus.app.ui.map

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.hanoibus.app.data.local.SessionManager
import com.hanoibus.app.data.local.dao.CardMutationResult
import com.hanoibus.app.data.local.entity.NotificationEntity
import com.hanoibus.app.data.local.entity.StopEntity
import com.hanoibus.app.data.local.entity.TransitCardEntity
import com.hanoibus.app.data.repository.CardRepository
import com.hanoibus.app.data.repository.LatLngPoint
import com.hanoibus.app.data.repository.NotificationRepository
import com.hanoibus.app.data.repository.RouteRepository
import com.hanoibus.app.data.repository.TripRepository
import com.hanoibus.app.domain.RouteFinder
import com.hanoibus.app.domain.RouteLeg
import com.hanoibus.app.domain.RouteOption
import com.hanoibus.app.domain.SimulationEvent
import com.hanoibus.app.domain.SimulationStopStep
import com.hanoibus.app.domain.TripSimulationEngine
import com.hanoibus.app.ui.navigation.JourneySelectionHolder
import com.hanoibus.app.util.FormatUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LegMapRenderData(
    val leg: RouteLeg,
    val legIndex: Int,
    val polylinePoints: List<LatLngPoint>
)

enum class SimulationStatus {
    IDLE,
    RUNNING,
    PAUSED,
    COMPLETED
}

data class SimulationAlertBanner(
    val title: String,
    val body: String,
    val isWarning: Boolean
)

data class SimulationUiState(
    val status: SimulationStatus = SimulationStatus.IDLE,
    val steps: List<SimulationStopStep> = emptyList(),
    val currentStepIndex: Int = 0,
    val farePaidVnd: Int = 0,
    val paidWithCard: Boolean = false,
    val alertBanner: SimulationAlertBanner? = null
) {
    val isActive: Boolean
        get() = status == SimulationStatus.RUNNING || status == SimulationStatus.PAUSED
    val currentStep: SimulationStopStep?
        get() = steps.getOrNull(currentStepIndex)
    val nextStep: SimulationStopStep?
        get() = steps.getOrNull(currentStepIndex + 1)
}

data class MapAlertEvent(
    val title: String,
    val body: String
)

data class MapUiState(
    val isLoading: Boolean = true,
    val routeOption: RouteOption? = null,
    val legRenderData: List<LegMapRenderData> = emptyList(),
    val errorMessage: String? = null,
    val showStartDialog: Boolean = false,
    val activeCard: TransitCardEntity? = null,
    val paymentErrorMessage: String? = null,
    val showInsufficientBalanceAction: Boolean = false,
    val simulation: SimulationUiState = SimulationUiState(),
    val showCompletedDialog: Boolean = false,
    val snackbarMessage: String? = null
) {
    val originStop: StopEntity? get() = routeOption?.legs?.firstOrNull()?.fromStop
    val destinationStop: StopEntity? get() = routeOption?.legs?.lastOrNull()?.toStop
    val transferStop: StopEntity? get() = routeOption?.transferStop
}

class MapViewModel(
    private val routeRepository: RouteRepository,
    private val routeFinder: RouteFinder,
    private val journeySelectionHolder: JourneySelectionHolder,
    private val sessionManager: SessionManager,
    private val cardRepository: CardRepository,
    private val tripRepository: TripRepository,
    private val notificationRepository: NotificationRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(MapUiState())
    val uiState: StateFlow<MapUiState> = _uiState.asStateFlow()

    private val _localNotificationEvents = MutableSharedFlow<MapAlertEvent>(extraBufferCapacity = 4)
    val localNotificationEvents: SharedFlow<MapAlertEvent> = _localNotificationEvents.asSharedFlow()

    private var dbReady = false
    private var simulationJob: Job? = null
    private val triggeredEvents = mutableSetOf<String>()

    init {
        viewModelScope.launch {
            journeySelectionHolder.selectedOption.collectLatest { option ->
                if (!dbReady) return@collectLatest
                if (option != null) {
                    val currentRoute = _uiState.value.routeOption
                    if (currentRoute != option) {
                        stopSimulation(silent = true)
                        loadOption(option)
                    }
                } else {
                    loadDefaultRoute32()
                }
            }
        }
    }

    fun onDatabaseReady() {
        if (dbReady) return
        dbReady = true
        val existing = journeySelectionHolder.selectedOption.value
        if (existing != null) {
            loadOption(existing)
        } else {
            loadDefaultRoute32()
        }
    }

    fun requestStartJourney() {
        val option = _uiState.value.routeOption ?: return
        viewModelScope.launch(Dispatchers.IO) {
            val userId = sessionManager.currentUserId.value
            val card = if (!userId.isNullOrBlank()) cardRepository.getCardByUserId(userId) else null
            _uiState.update {
                it.copy(
                    showStartDialog = true,
                    activeCard = card,
                    paymentErrorMessage = null,
                    showInsufficientBalanceAction = false
                )
            }
        }
    }

    fun dismissStartDialog() {
        _uiState.update {
            it.copy(
                showStartDialog = false,
                paymentErrorMessage = null,
                showInsufficientBalanceAction = false
            )
        }
    }

    fun startWithCardPayment() {
        val option = _uiState.value.routeOption ?: return
        viewModelScope.launch(Dispatchers.IO) {
            val userId = sessionManager.currentUserId.value
            if (userId.isNullOrBlank()) {
                _uiState.update {
                    it.copy(paymentErrorMessage = "Vui lòng đăng nhập để thanh toán bằng thẻ.")
                }
                return@launch
            }
            val card = cardRepository.getCardByUserId(userId)
            if (card == null) {
                _uiState.update {
                    it.copy(paymentErrorMessage = "Không tìm thấy thẻ giao thông.")
                }
                return@launch
            }
            if (card.status == TransitCardEntity.STATUS_LOCKED) {
                _uiState.update {
                    it.copy(
                        activeCard = card,
                        paymentErrorMessage = "Thẻ đang bị khóa",
                        showInsufficientBalanceAction = false
                    )
                }
                return@launch
            }
            val fare = option.totalFareVnd
            if (card.balanceVnd < fare) {
                _uiState.update {
                    it.copy(
                        activeCard = card,
                        paymentErrorMessage = "Số dư thẻ (${FormatUtils.formatVnd(card.balanceVnd)}) không đủ để thanh toán vé ${FormatUtils.formatVnd(fare)}.",
                        showInsufficientBalanceAction = true
                    )
                }
                return@launch
            }

            val fromName = option.legs.first().fromStop.name
            val toName = option.legs.last().toStop.name
            val description = "Thanh toán vé · ${option.summaryRouteCodes} ($fromName → $toName)"
            when (val result = cardRepository.payFare(card.cardId, fare, description)) {
                is CardMutationResult.Success -> {
                    _uiState.update {
                        it.copy(
                            showStartDialog = false,
                            activeCard = result.updatedCard,
                            paymentErrorMessage = null,
                            showInsufficientBalanceAction = false,
                            snackbarMessage = "Đã trừ ${FormatUtils.formatVnd(fare)} từ thẻ HANOI."
                        )
                    }
                    beginSimulation(option, farePaidVnd = fare, paidWithCard = true)
                }
                is CardMutationResult.Failure -> {
                    _uiState.update {
                        it.copy(
                            paymentErrorMessage = result.message,
                            showInsufficientBalanceAction = result.message.contains("không đủ", ignoreCase = true)
                        )
                    }
                }
            }
        }
    }

    fun startWithoutPayment() {
        val option = _uiState.value.routeOption ?: return
        _uiState.update {
            it.copy(
                showStartDialog = false,
                paymentErrorMessage = null,
                showInsufficientBalanceAction = false
            )
        }
        beginSimulation(option, farePaidVnd = 0, paidWithCard = false)
    }

    fun togglePauseSimulation() {
        val sim = _uiState.value.simulation
        if (sim.status == SimulationStatus.RUNNING) {
            simulationJob?.cancel()
            _uiState.update {
                it.copy(simulation = it.simulation.copy(status = SimulationStatus.PAUSED))
            }
        } else if (sim.status == SimulationStatus.PAUSED) {
            val option = _uiState.value.routeOption ?: return
            _uiState.update {
                it.copy(simulation = it.simulation.copy(status = SimulationStatus.RUNNING))
            }
            launchSimulationLoop(option, sim.steps, sim.currentStepIndex)
        }
    }

    fun stopSimulation(silent: Boolean = false) {
        simulationJob?.cancel()
        simulationJob = null
        triggeredEvents.clear()
        _uiState.update {
            it.copy(
                simulation = SimulationUiState(status = SimulationStatus.IDLE),
                showCompletedDialog = false,
                snackbarMessage = if (silent) it.snackbarMessage else "Đã kết thúc hành trình mô phỏng."
            )
        }
    }

    fun dismissAlertBanner() {
        _uiState.update { it.copy(simulation = it.simulation.copy(alertBanner = null)) }
    }

    fun dismissCompletedDialog() {
        _uiState.update {
            it.copy(
                showCompletedDialog = false,
                simulation = SimulationUiState(status = SimulationStatus.IDLE)
            )
        }
    }

    fun consumeSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    private fun beginSimulation(option: RouteOption, farePaidVnd: Int, paidWithCard: Boolean) {
        simulationJob?.cancel()
        triggeredEvents.clear()
        val steps = TripSimulationEngine.buildSteps(option)
        if (steps.isEmpty()) return

        _uiState.update {
            it.copy(
                showCompletedDialog = false,
                simulation = SimulationUiState(
                    status = SimulationStatus.RUNNING,
                    steps = steps,
                    currentStepIndex = 0,
                    farePaidVnd = farePaidVnd,
                    paidWithCard = paidWithCard,
                    alertBanner = null
                )
            )
        }

        // Check if step 0 itself triggers anything (e.g., 2-stop direct trip)
        handleStepEvent(option, steps, 0)
        launchSimulationLoop(option, steps, 0)
    }

    private fun launchSimulationLoop(
        option: RouteOption,
        steps: List<SimulationStopStep>,
        startIndex: Int
    ) {
        simulationJob?.cancel()
        simulationJob = viewModelScope.launch(Dispatchers.Default) {
            var idx = startIndex
            while (idx < steps.lastIndex) {
                val delayMs = sessionManager.demoStepSeconds.value.coerceIn(1, 10) * 1000L
                delay(delayMs)
                if (_uiState.value.simulation.status != SimulationStatus.RUNNING) break
                idx += 1
                _uiState.update {
                    it.copy(
                        simulation = it.simulation.copy(currentStepIndex = idx)
                    )
                }
                handleStepEvent(option, steps, idx)
            }
        }
    }

    private fun handleStepEvent(
        option: RouteOption,
        steps: List<SimulationStopStep>,
        stepIndex: Int
    ) {
        val event = TripSimulationEngine.evaluateEvent(option, steps, stepIndex) ?: return
        val key = when (event) {
            is SimulationEvent.TransferApproaching -> event.eventKey
            is SimulationEvent.ArrivingDestination -> event.eventKey
            is SimulationEvent.Completed -> event.eventKey
        }
        if (!triggeredEvents.add(key)) return

        val userId = sessionManager.currentUserId.value
        when (event) {
            is SimulationEvent.TransferApproaching -> {
                _uiState.update {
                    it.copy(
                        simulation = it.simulation.copy(
                            alertBanner = SimulationAlertBanner(
                                title = event.title,
                                body = event.body,
                                isWarning = false
                            )
                        )
                    )
                }
                _localNotificationEvents.tryEmit(MapAlertEvent(event.title, event.body))
                if (!userId.isNullOrBlank()) {
                    viewModelScope.launch(Dispatchers.IO) {
                        notificationRepository.addNotification(
                            userId = userId,
                            category = NotificationEntity.CATEGORY_TRANSFER,
                            title = event.title,
                            body = event.body
                        )
                    }
                }
            }
            is SimulationEvent.ArrivingDestination -> {
                _uiState.update {
                    it.copy(
                        simulation = it.simulation.copy(
                            alertBanner = SimulationAlertBanner(
                                title = event.title,
                                body = event.body,
                                isWarning = true
                            )
                        )
                    )
                }
                _localNotificationEvents.tryEmit(MapAlertEvent(event.title, event.body))
                if (!userId.isNullOrBlank()) {
                    viewModelScope.launch(Dispatchers.IO) {
                        notificationRepository.addNotification(
                            userId = userId,
                            category = NotificationEntity.CATEGORY_ARRIVING,
                            title = event.title,
                            body = event.body
                        )
                    }
                }
            }
            is SimulationEvent.Completed -> {
                val farePaid = _uiState.value.simulation.farePaidVnd
                _uiState.update {
                    it.copy(
                        simulation = it.simulation.copy(
                            status = SimulationStatus.COMPLETED,
                            alertBanner = null
                        ),
                        showCompletedDialog = true
                    )
                }
                _localNotificationEvents.tryEmit(MapAlertEvent(event.title, event.body))
                if (!userId.isNullOrBlank()) {
                    viewModelScope.launch(Dispatchers.IO) {
                        val firstLeg = option.legs.first()
                        val lastLeg = option.legs.last()
                        tripRepository.recordCompletedTrip(
                            userId = userId,
                            routeId = firstLeg.route.routeId,
                            originStopId = firstLeg.fromStop.stopId,
                            destStopId = lastLeg.toStop.stopId,
                            durationMin = option.totalDurationMin,
                            farePaidVnd = farePaid
                        )
                    }
                }
            }
        }
    }

    private fun loadDefaultRoute32() {
        _uiState.value = MapUiState(isLoading = true)
        viewModelScope.launch(Dispatchers.IO) {
            val routes = routeRepository.getAllRoutes()
            val stops = routeRepository.getAllStops()
            val routeStops = routeRepository.getAllRouteStops()
            val options = routeFinder.findRoutes(
                originStopId = "stop_nhon",
                destStopId = "stop_my_dinh",
                routes = routes,
                stops = stops,
                routeStops = routeStops
            )
            val defaultOption = options.firstOrNull {
                it.isDirect && it.legs.first().route.routeId == "route_32"
            } ?: options.firstOrNull()

            if (defaultOption != null) {
                journeySelectionHolder.select(defaultOption)
            } else {
                _uiState.value = MapUiState(
                    isLoading = false,
                    errorMessage = "Chưa có dữ liệu tuyến để hiển thị trên bản đồ."
                )
            }
        }
    }

    private fun loadOption(option: RouteOption) {
        _uiState.update { it.copy(isLoading = true, routeOption = option) }
        viewModelScope.launch(Dispatchers.IO) {
            val renderList = option.legs.mapIndexed { idx, leg ->
                val fullPoints = routeRepository.getPolylinePoints(leg.route.routeId, leg.directionId)
                val sliced = slicePolylineForLeg(fullPoints, leg.fromStop, leg.toStop, leg.stopsInLeg)
                LegMapRenderData(
                    leg = leg,
                    legIndex = idx,
                    polylinePoints = sliced
                )
            }
            _uiState.update {
                it.copy(
                    isLoading = false,
                    routeOption = option,
                    legRenderData = renderList,
                    errorMessage = null
                )
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        simulationJob?.cancel()
    }

    companion object {
        /**
         * Slices the route polyline to cover only from `fromStop` to `toStop`.
         * Falls back to connecting the ordered stop coordinates if polyline data is missing.
         */
        fun slicePolylineForLeg(
            fullPolyline: List<LatLngPoint>,
            fromStop: StopEntity,
            toStop: StopEntity,
            stopsInLeg: List<StopEntity>
        ): List<LatLngPoint> {
            if (fullPolyline.size < 2) {
                return stopsInLeg.map { LatLngPoint(it.lat, it.lng) }
            }
            val startIdx = fullPolyline.indices.minByOrNull { i ->
                RouteFinder.haversineMeters(
                    fullPolyline[i].lat, fullPolyline[i].lng, fromStop.lat, fromStop.lng
                )
            } ?: 0
            val endIdx = fullPolyline.indices.minByOrNull { i ->
                RouteFinder.haversineMeters(
                    fullPolyline[i].lat, fullPolyline[i].lng, toStop.lat, toStop.lng
                )
            } ?: fullPolyline.lastIndex

            return when {
                startIdx < endIdx -> fullPolyline.subList(startIdx, endIdx + 1)
                startIdx > endIdx -> fullPolyline.subList(endIdx, startIdx + 1).reversed()
                else -> stopsInLeg.map { LatLngPoint(it.lat, it.lng) }
            }
        }
    }

    class Factory(
        private val routeRepository: RouteRepository,
        private val routeFinder: RouteFinder,
        private val journeySelectionHolder: JourneySelectionHolder,
        private val sessionManager: SessionManager,
        private val cardRepository: CardRepository,
        private val tripRepository: TripRepository,
        private val notificationRepository: NotificationRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MapViewModel(
                routeRepository = routeRepository,
                routeFinder = routeFinder,
                journeySelectionHolder = journeySelectionHolder,
                sessionManager = sessionManager,
                cardRepository = cardRepository,
                tripRepository = tripRepository,
                notificationRepository = notificationRepository
            ) as T
        }
    }
}
