package com.hanoibus.app.ui.notification

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.hanoibus.app.data.local.SessionManager
import com.hanoibus.app.data.local.entity.NotificationEntity
import com.hanoibus.app.data.repository.NotificationRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class LocalAlertTrigger(
    val title: String,
    val body: String
)

@OptIn(ExperimentalCoroutinesApi::class)
class NotificationViewModel(
    private val sessionManager: SessionManager,
    private val notificationRepository: NotificationRepository
) : ViewModel() {

    val notifications: StateFlow<List<NotificationEntity>> =
        sessionManager.currentUserId
            .flatMapLatest { uid ->
                if (uid.isNullOrBlank()) flowOf(emptyList())
                else notificationRepository.observeNotifications(uid)
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = emptyList()
            )

    private val _alertTrigger = MutableSharedFlow<LocalAlertTrigger>(extraBufferCapacity = 4)
    val alertTrigger: SharedFlow<LocalAlertTrigger> = _alertTrigger.asSharedFlow()

    fun markAsRead(notifId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            notificationRepository.markAsRead(notifId)
        }
    }

    fun markAllAsRead() {
        val uid = sessionManager.currentUserId.value ?: return
        viewModelScope.launch(Dispatchers.IO) {
            notificationRepository.markAllAsRead(uid)
        }
    }

    fun triggerTrafficSimulation() {
        val uid = sessionManager.currentUserId.value ?: return
        val title = TRAFFIC_DEMO_TITLE
        val body = TRAFFIC_DEMO_BODY
        viewModelScope.launch(Dispatchers.IO) {
            notificationRepository.addNotification(
                userId = uid,
                category = NotificationEntity.CATEGORY_TRAFFIC,
                title = title,
                body = body
            )
            _alertTrigger.tryEmit(LocalAlertTrigger(title = title, body = body))
        }
    }

    companion object {
        const val TRAFFIC_DEMO_TITLE = "Thông báo giao thông"
        const val TRAFFIC_DEMO_BODY = "Tuyến 57 đang chậm 5 phút do mật độ phương tiện cao tại Phạm Hùng."
    }

    class Factory(
        private val sessionManager: SessionManager,
        private val notificationRepository: NotificationRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return NotificationViewModel(sessionManager, notificationRepository) as T
        }
    }
}
