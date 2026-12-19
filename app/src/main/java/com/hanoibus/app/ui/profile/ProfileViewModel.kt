package com.hanoibus.app.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.hanoibus.app.data.local.SessionManager
import com.hanoibus.app.data.local.entity.NotificationEntity
import com.hanoibus.app.data.local.entity.TransitCardEntity
import com.hanoibus.app.data.local.entity.UserEntity
import com.hanoibus.app.data.repository.AuthRepository
import com.hanoibus.app.data.repository.CardRepository
import com.hanoibus.app.data.repository.NotificationRepository
import com.hanoibus.app.data.repository.TripRepository
import com.hanoibus.app.ui.notification.LocalAlertTrigger
import com.hanoibus.app.ui.notification.NotificationViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ProfileUiState(
    val user: UserEntity? = null,
    val card: TransitCardEntity? = null,
    val tripCount: Int = 0,
    val demoStepSeconds: Int = SessionManager.DEFAULT_DEMO_STEP_SECONDS,
    val showLockConfirmDialog: Boolean = false,
    val pendingLockState: Boolean = false,
    val snackbarMessage: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class ProfileViewModel(
    private val sessionManager: SessionManager,
    private val authRepository: AuthRepository,
    private val cardRepository: CardRepository,
    private val tripRepository: TripRepository,
    private val notificationRepository: NotificationRepository
) : ViewModel() {

    private val _showLockDialog = MutableStateFlow(false)
    private val _pendingLockState = MutableStateFlow(false)
    private val _snackbarMessage = MutableStateFlow<String?>(null)

    private val _alertTrigger = MutableSharedFlow<LocalAlertTrigger>(extraBufferCapacity = 4)
    val alertTrigger: SharedFlow<LocalAlertTrigger> = _alertTrigger.asSharedFlow()

    private val userFlow = sessionManager.currentUserId.flatMapLatest { uid ->
        if (uid.isNullOrBlank()) flowOf(null) else authRepository.observeUser(uid)
    }
    private val cardFlow = sessionManager.currentUserId.flatMapLatest { uid ->
        if (uid.isNullOrBlank()) flowOf(null) else cardRepository.observeCard(uid)
    }
    private val tripsFlow = sessionManager.currentUserId.flatMapLatest { uid ->
        if (uid.isNullOrBlank()) flowOf(emptyList()) else tripRepository.observeTripHistories(uid)
    }

    val uiState: StateFlow<ProfileUiState> = combine(
        userFlow,
        cardFlow,
        tripsFlow,
        sessionManager.demoStepSeconds,
        combine(_showLockDialog, _pendingLockState, _snackbarMessage) { show, pending, msg ->
            Triple(show, pending, msg)
        }
    ) { user, card, trips, demoSeconds, dialogTriple ->
        ProfileUiState(
            user = user,
            card = card,
            tripCount = trips.size,
            demoStepSeconds = demoSeconds,
            showLockConfirmDialog = dialogTriple.first,
            pendingLockState = dialogTriple.second,
            snackbarMessage = dialogTriple.third
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ProfileUiState()
    )

    fun requestToggleCardLock(lock: Boolean) {
        _pendingLockState.value = lock
        _showLockDialog.value = true
    }

    fun dismissLockDialog() {
        _showLockDialog.value = false
    }

    fun confirmToggleCardLock() {
        val card = uiState.value.card ?: return
        val lock = _pendingLockState.value
        _showLockDialog.value = false
        viewModelScope.launch(Dispatchers.IO) {
            cardRepository.setCardLocked(card.cardId, lock)
            _snackbarMessage.value = if (lock) {
                "Đã khóa thẻ tạm thời."
            } else {
                "Đã mở khóa thẻ giao thông."
            }
        }
    }

    fun setDemoStepSeconds(seconds: Int) {
        sessionManager.setDemoStepSeconds(seconds)
        _snackbarMessage.value = "Đã đặt tốc độ mô phỏng: $seconds giây / trạm."
    }

    fun triggerTrafficAlertDemo() {
        val uid = sessionManager.currentUserId.value ?: return
        val title = NotificationViewModel.TRAFFIC_DEMO_TITLE
        val body = NotificationViewModel.TRAFFIC_DEMO_BODY
        viewModelScope.launch(Dispatchers.IO) {
            notificationRepository.addNotification(
                userId = uid,
                category = NotificationEntity.CATEGORY_TRAFFIC,
                title = title,
                body = body
            )
            _alertTrigger.tryEmit(LocalAlertTrigger(title = title, body = body))
            _snackbarMessage.value = "Đã gửi cảnh báo: Tuyến 57 đang chậm 5 phút."
        }
    }

    fun consumeSnackbar() {
        _snackbarMessage.update { null }
    }

    class Factory(
        private val sessionManager: SessionManager,
        private val authRepository: AuthRepository,
        private val cardRepository: CardRepository,
        private val tripRepository: TripRepository,
        private val notificationRepository: NotificationRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ProfileViewModel(
                sessionManager,
                authRepository,
                cardRepository,
                tripRepository,
                notificationRepository
            ) as T
        }
    }
}
