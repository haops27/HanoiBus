package com.hanoibus.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.hanoibus.app.data.local.entity.TransactionEntity
import com.hanoibus.app.data.local.entity.TransitCardEntity
import kotlinx.coroutines.flow.Flow

sealed interface CardMutationResult {
    data class Success(val updatedCard: TransitCardEntity, val transaction: TransactionEntity) : CardMutationResult
    data class Failure(val message: String) : CardMutationResult
}

@Dao
interface TransitCardDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(card: TransitCardEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(card: TransitCardEntity)

    @Query("SELECT * FROM transit_cards WHERE user_id = :userId LIMIT 1")
    suspend fun getByUserId(userId: String): TransitCardEntity?

    @Query("SELECT * FROM transit_cards WHERE user_id = :userId LIMIT 1")
    fun observeByUserId(userId: String): Flow<TransitCardEntity?>

    @Query("SELECT * FROM transit_cards WHERE card_id = :cardId LIMIT 1")
    suspend fun getById(cardId: String): TransitCardEntity?

    @Query("UPDATE transit_cards SET balance_vnd = :newBalanceVnd, updated_at = :updatedAt WHERE card_id = :cardId")
    suspend fun updateBalance(cardId: String, newBalanceVnd: Int, updatedAt: Long)

    @Query("UPDATE transit_cards SET status = :status, updated_at = :updatedAt WHERE card_id = :cardId")
    suspend fun updateStatus(cardId: String, status: String, updatedAt: Long)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertTransaction(transaction: TransactionEntity)

    /**
     * Atomically updates [transit_cards.balance_vnd] and inserts a [TransactionEntity]
     * inside a single SQLite @Transaction, enforcing card ACTIVE state and non-negative balance.
     */
    @Transaction
    suspend fun applyBalanceTransaction(
        cardId: String,
        deltaVnd: Int,
        txId: String,
        txType: String,
        description: String,
        timestamp: Long
    ): CardMutationResult {
        val card = getById(cardId)
            ?: return CardMutationResult.Failure("Không tìm thấy thẻ giao thông")

        if (card.status == TransitCardEntity.STATUS_LOCKED) {
            return CardMutationResult.Failure("Thẻ đang bị khóa")
        }

        val newBalance = card.balanceVnd + deltaVnd
        if (newBalance < 0) {
            return CardMutationResult.Failure("Số dư thẻ không đủ để thanh toán")
        }

        updateBalance(cardId = cardId, newBalanceVnd = newBalance, updatedAt = timestamp)
        val transaction = TransactionEntity(
            txId = txId,
            cardId = cardId,
            type = txType,
            amountVnd = kotlin.math.abs(deltaVnd),
            status = TransactionEntity.STATUS_SUCCESS,
            description = description,
            createdAt = timestamp
        )
        insertTransaction(transaction)
        val updatedCard = card.copy(balanceVnd = newBalance, updatedAt = timestamp)
        return CardMutationResult.Success(updatedCard = updatedCard, transaction = transaction)
    }
}
