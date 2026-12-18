package com.hanoibus.app.data.repository

import com.hanoibus.app.data.local.dao.CardMutationResult
import com.hanoibus.app.data.local.dao.TransactionDao
import com.hanoibus.app.data.local.dao.TransitCardDao
import com.hanoibus.app.data.local.entity.TransactionEntity
import com.hanoibus.app.data.local.entity.TransitCardEntity
import kotlinx.coroutines.flow.Flow
import java.util.UUID

class CardRepository(
    private val transitCardDao: TransitCardDao,
    private val transactionDao: TransactionDao
) {
    fun observeCard(userId: String): Flow<TransitCardEntity?> = transitCardDao.observeByUserId(userId)

    suspend fun getCardByUserId(userId: String): TransitCardEntity? = transitCardDao.getByUserId(userId)

    fun observeTransactions(cardId: String): Flow<List<TransactionEntity>> =
        transactionDao.observeByCardId(cardId)

    fun observeTransactionsByType(cardId: String, type: String): Flow<List<TransactionEntity>> =
        transactionDao.observeByCardIdAndType(cardId, type)

    suspend fun getTransactions(cardId: String): List<TransactionEntity> =
        transactionDao.getByCardId(cardId)

    fun validateTopUpAmount(amountVnd: Int): String? {
        return when {
            amountVnd < MIN_TOP_UP_VND -> "Số tiền nạp tối thiểu là 10.000đ"
            amountVnd > MAX_TOP_UP_VND -> "Số tiền nạp tối đa là 5.000.000đ"
            amountVnd % TOP_UP_STEP_VND != 0 -> "Số tiền nạp phải là bội số của 1.000đ"
            else -> null
        }
    }

    suspend fun topUp(
        cardId: String,
        amountVnd: Int,
        description: String = "Nạp tiền QR vào thẻ HANOI"
    ): CardMutationResult {
        val validationError = validateTopUpAmount(amountVnd)
        if (validationError != null) {
            return CardMutationResult.Failure(validationError)
        }
        return transitCardDao.applyBalanceTransaction(
            cardId = cardId,
            deltaVnd = amountVnd,
            txId = "tx_${UUID.randomUUID()}",
            txType = TransactionEntity.TYPE_TOP_UP,
            description = description,
            timestamp = System.currentTimeMillis()
        )
    }

    suspend fun payFare(
        cardId: String,
        fareVnd: Int,
        description: String
    ): CardMutationResult {
        if (fareVnd <= 0) {
            return CardMutationResult.Failure("Giá vé không hợp lệ")
        }
        return transitCardDao.applyBalanceTransaction(
            cardId = cardId,
            deltaVnd = -fareVnd,
            txId = "tx_${UUID.randomUUID()}",
            txType = TransactionEntity.TYPE_TICKET,
            description = description,
            timestamp = System.currentTimeMillis()
        )
    }

    suspend fun setCardLocked(cardId: String, locked: Boolean) {
        val status = if (locked) TransitCardEntity.STATUS_LOCKED else TransitCardEntity.STATUS_ACTIVE
        transitCardDao.updateStatus(
            cardId = cardId,
            status = status,
            updatedAt = System.currentTimeMillis()
        )
    }

    companion object {
        const val MIN_TOP_UP_VND = 10_000
        const val MAX_TOP_UP_VND = 5_000_000
        const val TOP_UP_STEP_VND = 1_000
    }
}
