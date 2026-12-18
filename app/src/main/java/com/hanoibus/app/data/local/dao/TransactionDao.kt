package com.hanoibus.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.hanoibus.app.data.local.entity.TransactionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TransactionDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(transaction: TransactionEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllIgnore(transactions: List<TransactionEntity>)

    @Query("SELECT * FROM transactions WHERE card_id = :cardId ORDER BY created_at DESC")
    fun observeByCardId(cardId: String): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions WHERE card_id = :cardId ORDER BY created_at DESC")
    suspend fun getByCardId(cardId: String): List<TransactionEntity>

    @Query("SELECT * FROM transactions WHERE card_id = :cardId AND type = :type ORDER BY created_at DESC")
    fun observeByCardIdAndType(cardId: String, type: String): Flow<List<TransactionEntity>>
}
