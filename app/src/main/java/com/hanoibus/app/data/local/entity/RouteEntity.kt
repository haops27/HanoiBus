package com.hanoibus.app.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "routes")
data class RouteEntity(
    @PrimaryKey
    @ColumnInfo(name = "route_id")
    val routeId: String,
    @ColumnInfo(name = "code")
    val code: String,
    @ColumnInfo(name = "name")
    val name: String,
    @ColumnInfo(name = "fare_vnd")
    val fareVnd: Int,
    @ColumnInfo(name = "operating_hours")
    val operatingHours: String,
    @ColumnInfo(name = "frequency_min")
    val frequencyMin: Int,
    @ColumnInfo(name = "status")
    val status: String
)
