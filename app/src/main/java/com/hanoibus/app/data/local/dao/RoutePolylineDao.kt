package com.hanoibus.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.hanoibus.app.data.local.entity.RoutePolylineEntity

@Dao
interface RoutePolylineDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(polylines: List<RoutePolylineEntity>)

    @Query("SELECT * FROM route_polylines WHERE route_id = :routeId AND direction_id = :directionId LIMIT 1")
    suspend fun getPolyline(routeId: String, directionId: Int): RoutePolylineEntity?

    @Query("SELECT * FROM route_polylines")
    suspend fun getAll(): List<RoutePolylineEntity>
}
