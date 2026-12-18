package com.hanoibus.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.hanoibus.app.data.local.entity.StopEntity

@Dao
interface StopDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(stops: List<StopEntity>)

    @Query("SELECT * FROM stops ORDER BY name ASC")
    suspend fun getAll(): List<StopEntity>

    @Query("SELECT * FROM stops WHERE stop_id = :stopId LIMIT 1")
    suspend fun getById(stopId: String): StopEntity?

    @Query(
        """
        SELECT * FROM stops
        WHERE lower(name) LIKE '%' || lower(:query) || '%'
           OR lower(address) LIKE '%' || lower(:query) || '%'
        ORDER BY name ASC
        """
    )
    suspend fun searchByName(query: String): List<StopEntity>
}
