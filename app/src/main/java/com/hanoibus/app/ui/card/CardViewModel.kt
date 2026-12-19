package com.hanoibus.app.ui.card

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.hanoibus.app.data.local.SessionManager
import com.hanoibus.app.data.local.entity.TransitCardEntity
import com.hanoibus.app.data.local.entity.UserEntity
import com.hanoibus.app.data.repository.AuthRepository
import com.hanoibus.app.data.repository.CardRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CardUiState(
    val user: UserEntity? = null,
    val card: TransitCardEntity? = null,
    val isRefreshing: Boolean = false,
    val snackbarMessage: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class CardViewModel(
    private val sessionManager: SessionManager,
    private val authRepository: AuthRepository,
    private val cardRepository: CardRepository
) : ViewModel() {

    private val _isRefreshing = MutableStateFlow(false)
    private val _snackbarMessage = MutableStateFlow<String?>(null)

    private val userFlow = sessionManager.currentUserId.flatMapLatest { uid ->
        if (uid.isNullOrBlank()) flowOf(null) else authRepository.observeUser(uid)
    }
    private val cardFlow = sessionManager.currentUserId.flatMapLatest { uid ->
        if (uid.isNullOrBlank()) flowOf(null) else cardRepository.observeCard(uid)
    }

    val uiState: StateFlow<CardUiState> = combine(
        userFlow,
        cardFlow,
        _isRefreshing,
        _snackbarMessage
    ) { user, card, refreshing, message ->
        CardUiState(
            user = user,
            card = card,
            isRefreshing = refreshing,
            snackbarMessage = message
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = CardUiState()
    )

    fun refreshBalance() {
        val uid = sessionManager.currentUserId.value ?: return
        _isRefreshing.value = true
        viewModelScope.launch(Dispatchers.IO) {
            cardRepository.getCardByUserId(uid)
            _isRefreshing.value = false
            _snackbarMessage.value = "Đã cập nhật số dư mới nhất."
        }
    }

    fun consumeSnackbar() {
        _snackbarMessage.update { null }
    }

    class Factory(
        private val sessionManager: SessionManager,
        private val authRepository: AuthRepository,
        private val cardRepository: CardRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return CardViewModel(sessionManager, authRepository, cardRepository) as T
        }
    }
}
