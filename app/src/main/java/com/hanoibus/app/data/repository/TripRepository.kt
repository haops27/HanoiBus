package com.hanoibus.app.data.repository

import com.hanoibus.app.data.local.dao.TripHistoryDao
import com.hanoibus.app.data.local.entity.TripHistoryEntity
import kotlinx.coroutines.flow.Flow
import java.util.UUID

class TripRepository(
    private val tripHistoryDao: TripHistoryDao
) {
    fun observeTripHistories(userId: String): Flow<List<TripHistoryEntity>> =
        tripHistoryDao.observeByUserId(userId)

    suspend fun getTripHistories(userId: String): List<TripHistoryEntity> =
        tripHistoryDao.getByUserId(userId)

    suspend fun recordCompletedTrip(
        userId: String,
        routeId: String,
        originStopId: String,
        destStopId: String,
        durationMin: Int,
        farePaidVnd: Int
    ): TripHistoryEntity {
        val trip = TripHistoryEntity(
            tripId = "trip_${UUID.randomUUID()}",
            userId = userId,
            routeId = routeId,
            originStopId = originStopId,
            destStopId = destStopId,
            durationMin = durationMin,
            farePaidVnd = farePaidVnd,
            completedAt = System.currentTimeMillis()
        )
        tripHistoryDao.insert(trip)
        return trip
    }
}
