package com.hanoibus.app.data.repository

import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.hanoibus.app.data.local.dao.RouteDao
import com.hanoibus.app.data.local.dao.RoutePolylineDao
import com.hanoibus.app.data.local.dao.RouteStopDao
import com.hanoibus.app.data.local.dao.RouteStopWithInfo
import com.hanoibus.app.data.local.dao.StopDao
import com.hanoibus.app.data.local.entity.RouteEntity
import com.hanoibus.app.data.local.entity.RouteStopEntity
import com.hanoibus.app.data.local.entity.StopEntity
import com.hanoibus.app.util.VietnameseTextUtils
import kotlinx.coroutines.flow.Flow

data class LatLngPoint(
    val lat: Double,
    val lng: Double
)

class RouteRepository(
    private val routeDao: RouteDao,
    private val stopDao: StopDao,
    private val routeStopDao: RouteStopDao,
    private val routePolylineDao: RoutePolylineDao,
    private val gson: Gson = Gson()
) {
    fun observeAllRoutes(): Flow<List<RouteEntity>> = routeDao.observeAll()

    suspend fun getAllRoutes(): List<RouteEntity> = routeDao.getAll()

    suspend fun getRouteById(routeId: String): RouteEntity? = routeDao.getById(routeId)

    suspend fun getRouteByCode(code: String): RouteEntity? = routeDao.getByCode(code)

    suspend fun getAllStops(): List<StopEntity> = stopDao.getAll()

    suspend fun getStopById(stopId: String): StopEntity? = stopDao.getById(stopId)

    suspend fun searchStops(query: String): List<StopEntity> {
        val trimmed = query.trim()
        val allStops = stopDao.getAll()
        if (trimmed.isEmpty()) return allStops
        return allStops.filter { stop ->
            VietnameseTextUtils.matchesQuery(stop.name, trimmed) ||
                VietnameseTextUtils.matchesQuery(stop.address, trimmed)
        }
    }

    suspend fun getRouteStops(routeId: String, directionId: Int): List<RouteStopEntity> =
        routeStopDao.getStopsForRoute(routeId, directionId)

    suspend fun getRouteStopDetails(routeId: String, directionId: Int): List<RouteStopWithInfo> =
        routeStopDao.getStopDetailsForRoute(routeId, directionId)

    suspend fun getAllRouteStops(): List<RouteStopEntity> = routeStopDao.getAll()

    suspend fun getPolylinePoints(routeId: String, directionId: Int): List<LatLngPoint> {
        val entity = routePolylineDao.getPolyline(routeId, directionId) ?: return emptyList()
        val listType = object : TypeToken<List<List<Double>>>() {}.type
        val rawPoints: List<List<Double>> = runCatching {
            gson.fromJson<List<List<Double>>>(entity.pointsJson, listType)
        }.getOrNull().orEmpty()
        return rawPoints.mapNotNull { coords ->
            if (coords.size >= 2) LatLngPoint(lat = coords[0], lng = coords[1]) else null
        }
    }
}
