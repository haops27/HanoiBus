package com.hanoibus.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.hanoibus.app.data.local.entity.RouteEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface RouteDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(routes: List<RouteEntity>)

    @Query("SELECT * FROM routes ORDER BY code ASC")
    suspend fun getAll(): List<RouteEntity>

    @Query("SELECT * FROM routes ORDER BY code ASC")
    fun observeAll(): Flow<List<RouteEntity>>

    @Query("SELECT * FROM routes WHERE route_id = :routeId LIMIT 1")
    suspend fun getById(routeId: String): RouteEntity?

    @Query("SELECT * FROM routes WHERE code = :code LIMIT 1")
    suspend fun getByCode(code: String): RouteEntity?

    @Query("SELECT COUNT(*) FROM routes")
    suspend fun count(): Int
}
