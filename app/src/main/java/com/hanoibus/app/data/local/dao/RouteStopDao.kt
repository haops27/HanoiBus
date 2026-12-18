package com.hanoibus.app.data.local.dao

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.hanoibus.app.data.local.entity.RouteStopEntity

data class RouteStopWithInfo(
    @ColumnInfo(name = "id") val id: String,
    @ColumnInfo(name = "route_id") val routeId: String,
    @ColumnInfo(name = "direction_id") val directionId: Int,
    @ColumnInfo(name = "stop_id") val stopId: String,
    @ColumnInfo(name = "stop_sequence") val stopSequence: Int,
    @ColumnInfo(name = "est_minutes_from_start") val estMinutesFromStart: Int,
    @ColumnInfo(name = "est_km_from_start") val estKmFromStart: Float,
    @ColumnInfo(name = "stop_name") val stopName: String,
    @ColumnInfo(name = "stop_address") val stopAddress: String,
    @ColumnInfo(name = "lat") val lat: Double,
    @ColumnInfo(name = "lng") val lng: Double
)

@Dao
interface RouteStopDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(routeStops: List<RouteStopEntity>)

    @Query(
        """
        SELECT * FROM route_stops
        WHERE route_id = :routeId AND direction_id = :directionId
        ORDER BY stop_sequence ASC
        """
    )
    suspend fun getStopsForRoute(routeId: String, directionId: Int): List<RouteStopEntity>

    @Query(
        """
        SELECT rs.id, rs.route_id, rs.direction_id, rs.stop_id, rs.stop_sequence,
               rs.est_minutes_from_start, rs.est_km_from_start,
               s.name AS stop_name, s.address AS stop_address, s.lat, s.lng
        FROM route_stops rs
        INNER JOIN stops s ON rs.stop_id = s.stop_id
        WHERE rs.route_id = :routeId AND rs.direction_id = :directionId
        ORDER BY rs.stop_sequence ASC
        """
    )
    suspend fun getStopDetailsForRoute(routeId: String, directionId: Int): List<RouteStopWithInfo>

    @Query("SELECT * FROM route_stops ORDER BY route_id ASC, direction_id ASC, stop_sequence ASC")
    suspend fun getAll(): List<RouteStopEntity>
}
