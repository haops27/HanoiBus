package com.hanoibus.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.hanoibus.app.data.local.entity.TripHistoryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TripHistoryDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(trip: TripHistoryEntity)

    @Query("SELECT * FROM trip_histories WHERE user_id = :userId ORDER BY completed_at DESC")
    fun observeByUserId(userId: String): Flow<List<TripHistoryEntity>>

    @Query("SELECT * FROM trip_histories WHERE user_id = :userId ORDER BY completed_at DESC")
    suspend fun getByUserId(userId: String): List<TripHistoryEntity>
}
