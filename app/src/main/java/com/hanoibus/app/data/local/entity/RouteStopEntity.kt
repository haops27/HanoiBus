package com.hanoibus.app.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "route_stops",
    foreignKeys = [
        ForeignKey(
            entity = RouteEntity::class,
            parentColumns = ["route_id"],
            childColumns = ["route_id"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = StopEntity::class,
            parentColumns = ["stop_id"],
            childColumns = ["stop_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["route_id", "direction_id", "stop_sequence"]),
        Index(value = ["stop_id"])
    ]
)
data class RouteStopEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "route_id")
    val routeId: String,
    @ColumnInfo(name = "direction_id")
    val directionId: Int,
    @ColumnInfo(name = "stop_id")
    val stopId: String,
    @ColumnInfo(name = "stop_sequence")
    val stopSequence: Int,
    @ColumnInfo(name = "est_minutes_from_start")
    val estMinutesFromStart: Int,
    @ColumnInfo(name = "est_km_from_start")
    val estKmFromStart: Float
)
