package com.hanoibus.app.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "trip_histories",
    foreignKeys = [
        ForeignKey(
            entity = UserEntity::class,
            parentColumns = ["user_id"],
            childColumns = ["user_id"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = RouteEntity::class,
            parentColumns = ["route_id"],
            childColumns = ["route_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["user_id", "completed_at"]),
        Index(value = ["route_id"])
    ]
)
data class TripHistoryEntity(
    @PrimaryKey
    @ColumnInfo(name = "trip_id")
    val tripId: String,
    @ColumnInfo(name = "user_id")
    val userId: String,
    @ColumnInfo(name = "route_id")
    val routeId: String,
    @ColumnInfo(name = "origin_stop_id")
    val originStopId: String,
    @ColumnInfo(name = "dest_stop_id")
    val destStopId: String,
    @ColumnInfo(name = "duration_min")
    val durationMin: Int,
    @ColumnInfo(name = "fare_paid_vnd")
    val farePaidVnd: Int,
    @ColumnInfo(name = "completed_at")
    val completedAt: Long
)
