package com.hanoibus.app.ui.card

import android.graphics.Bitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.hanoibus.app.data.local.SessionManager
import com.hanoibus.app.data.local.dao.CardMutationResult
import com.hanoibus.app.data.local.entity.NotificationEntity
import com.hanoibus.app.data.local.entity.TransitCardEntity
import com.hanoibus.app.data.repository.CardRepository
import com.hanoibus.app.data.repository.NotificationRepository
import com.hanoibus.app.util.FormatUtils
import com.hanoibus.app.util.QrCodeGenerator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class TopUpReceipt(
    val txRef: String,
    val amountVnd: Int,
    val newBalanceVnd: Int,
    val cardNumber: String
)

data class TopUpUiState(
    val card: TransitCardEntity? = null,
    val amountDigits: String = DEFAULT_AMOUNT.toString(),
    val parsedAmountVnd: Int = DEFAULT_AMOUNT,
    val validationError: String? = null,
    val txRef: String = "",
    val qrBitmap: Bitmap? = null,
    val isGeneratingQr: Boolean = false,
    val isSubmitting: Boolean = false,
    val receipt: TopUpReceipt? = null,
    val errorMessage: String? = null
) {
    val isCardLocked: Boolean
        get() = card?.status == TransitCardEntity.STATUS_LOCKED

    val canConfirm: Boolean
        get() = card != null && !isCardLocked && validationError == null && parsedAmountVnd > 0 && !isSubmitting

    companion object {
        const val DEFAULT_AMOUNT = 100_000
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class TopUpViewModel(
    private val sessionManager: SessionManager,
    private val cardRepository: CardRepository,
    private val notificationRepository: NotificationRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        TopUpUiState(txRef = generateTxRef())
    )
    val uiState: StateFlow<TopUpUiState> = _uiState.asStateFlow()

    private var qrJob: Job? = null

    init {
        viewModelScope.launch {
            sessionManager.currentUserId
                .flatMapLatest { uid ->
                    if (uid.isNullOrBlank()) flowOf(null) else cardRepository.observeCard(uid)
                }
                .collectLatest { card ->
                    _uiState.update { it.copy(card = card) }
                    if (card != null && _uiState.value.validationError == null) {
                        regenerateQr(card.cardNumber, _uiState.value.parsedAmountVnd, _uiState.value.txRef)
                    }
                }
        }
    }

    fun selectPreset(amountVnd: Int) {
        updateAmountInternal(amountVnd.toString())
    }

    fun onAmountInputChange(rawInput: String) {
        val digitsOnly = rawInput.filter { it.isDigit() }.take(8)
        updateAmountInternal(digitsOnly)
    }

    private fun updateAmountInternal(digits: String) {
        val amount = digits.toIntOrNull() ?: 0
        val error = if (digits.isEmpty()) {
            "Vui lòng nhập số tiền cần nạp"
        } else {
            cardRepository.validateTopUpAmount(amount)
        }
        val newRef = generateTxRef()
        _uiState.update {
            it.copy(
                amountDigits = digits,
                parsedAmountVnd = amount,
                validationError = error,
                txRef = newRef,
                errorMessage = null,
                qrBitmap = if (error != null) null else it.qrBitmap
            )
        }
        val cardNumber = _uiState.value.card?.cardNumber
        if (error == null && cardNumber != null) {
            regenerateQr(cardNumber, amount, newRef)
        }
    }

    private fun regenerateQr(cardNumber: String, amountVnd: Int, txRef: String) {
        qrJob?.cancel()
        qrJob = viewModelScope.launch {
            _uiState.update { it.copy(isGeneratingQr = true) }
            val payload = QrCodeGenerator.buildQrPayload(txRef, cardNumber, amountVnd)
            val bitmap = withContext(Dispatchers.Default) {
                runCatching { QrCodeGenerator.generateQrBitmap(payload, sizePx = 512) }.getOrNull()
            }
            _uiState.update { it.copy(qrBitmap = bitmap, isGeneratingQr = false) }
        }
    }

    fun confirmTopUp() {
        val state = _uiState.value
        val card = state.card ?: return
        if (card.status == TransitCardEntity.STATUS_LOCKED) {
            _uiState.update { it.copy(errorMessage = "Thẻ đang bị khóa") }
            return
        }
        val validation = cardRepository.validateTopUpAmount(state.parsedAmountVnd)
        if (validation != null) {
            _uiState.update { it.copy(validationError = validation) }
            return
        }
        if (state.isSubmitting) return

        _uiState.update { it.copy(isSubmitting = true, errorMessage = null) }
        viewModelScope.launch(Dispatchers.IO) {
            val amount = state.parsedAmountVnd
            val txRef = state.txRef
            when (
                val result = cardRepository.topUp(
                    cardId = card.cardId,
                    amountVnd = amount,
                    description = "Nạp tiền QR · $txRef"
                )
            ) {
                is CardMutationResult.Success -> {
                    val uid = sessionManager.currentUserId.value
                    if (!uid.isNullOrBlank()) {
                        notificationRepository.addNotification(
                            userId = uid,
                            category = NotificationEntity.CATEGORY_TRANSFER,
                            title = "Nạp tiền QR thành công",
                            body = "Thẻ HANOI đã được cộng ${FormatUtils.formatSignedVnd(amount, true)}. Số dư mới: ${FormatUtils.formatVnd(result.updatedCard.balanceVnd)}."
                        )
                    }
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            card = result.updatedCard,
                            receipt = TopUpReceipt(
                                txRef = txRef,
                                amountVnd = amount,
                                newBalanceVnd = result.updatedCard.balanceVnd,
                                cardNumber = result.updatedCard.cardNumber
                            )
                        )
                    }
                }
                is CardMutationResult.Failure -> {
                    _uiState.update {
                        it.copy(isSubmitting = false, errorMessage = result.message)
                    }
                }
            }
        }
    }

    fun dismissReceipt() {
        _uiState.update { it.copy(receipt = null) }
    }

    private fun generateTxRef(): String {
        val stamp = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.ROOT).format(Date())
        return "GD-$stamp"
    }

    class Factory(
        private val sessionManager: SessionManager,
        private val cardRepository: CardRepository,
        private val notificationRepository: NotificationRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return TopUpViewModel(sessionManager, cardRepository, notificationRepository) as T
        }
    }
}
