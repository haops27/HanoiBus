package com.hanoibus.app.ui.card

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.hanoibus.app.data.local.SessionManager
import com.hanoibus.app.data.local.entity.TransactionEntity
import com.hanoibus.app.data.repository.CardRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn

enum class TransactionFilter(val label: String) {
    ALL("Tất cả"),
    TOP_UP("Nạp tiền"),
    TICKET("Thanh toán vé")
}

data class TransactionHistoryUiState(
    val selectedFilter: TransactionFilter = TransactionFilter.ALL,
    val transactions: List<TransactionEntity> = emptyList(),
    val totalTopUpVnd: Int = 0,
    val totalTicketSpentVnd: Int = 0
)

@OptIn(ExperimentalCoroutinesApi::class)
class TransactionHistoryViewModel(
    sessionManager: SessionManager,
    cardRepository: CardRepository
) : ViewModel() {

    private val _selectedFilter = MutableStateFlow(TransactionFilter.ALL)

    private val allTransactionsFlow = sessionManager.currentUserId
        .flatMapLatest { uid ->
            if (uid.isNullOrBlank()) flowOf(null) else cardRepository.observeCard(uid)
        }
        .flatMapLatest { card ->
            if (card == null) flowOf(emptyList()) else cardRepository.observeTransactions(card.cardId)
        }

    val uiState: StateFlow<TransactionHistoryUiState> = combine(
        _selectedFilter,
        allTransactionsFlow
    ) { filter, allTx ->
        val totalIn = allTx
            .filter { it.type == TransactionEntity.TYPE_TOP_UP || it.type == TransactionEntity.TYPE_INIT }
            .sumOf { it.amountVnd }
        val totalOut = allTx
            .filter { it.type == TransactionEntity.TYPE_TICKET }
            .sumOf { it.amountVnd }
        val filtered = when (filter) {
            TransactionFilter.ALL -> allTx
            TransactionFilter.TOP_UP -> allTx.filter {
                it.type == TransactionEntity.TYPE_TOP_UP || it.type == TransactionEntity.TYPE_INIT
            }
            TransactionFilter.TICKET -> allTx.filter { it.type == TransactionEntity.TYPE_TICKET }
        }
        TransactionHistoryUiState(
            selectedFilter = filter,
            transactions = filtered,
            totalTopUpVnd = totalIn,
            totalTicketSpentVnd = totalOut
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = TransactionHistoryUiState()
    )

    fun selectFilter(filter: TransactionFilter) {
        _selectedFilter.value = filter
    }

    class Factory(
        private val sessionManager: SessionManager,
        private val cardRepository: CardRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return TransactionHistoryViewModel(sessionManager, cardRepository) as T
        }
    }
}
