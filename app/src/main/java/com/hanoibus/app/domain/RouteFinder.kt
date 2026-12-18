package com.hanoibus.app.domain

import com.hanoibus.app.data.local.entity.RouteEntity
import com.hanoibus.app.data.local.entity.RouteStopEntity
import com.hanoibus.app.data.local.entity.StopEntity
import com.hanoibus.app.data.repository.RouteRepository
import com.hanoibus.app.util.VietnameseTextUtils
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

data class RouteLeg(
    val route: RouteEntity,
    val directionId: Int,
    val fromStop: StopEntity,
    val toStop: StopEntity,
    val stopsInLeg: List<StopEntity>,
    val durationMin: Int,
    val distanceKm: Float,
    val fareVnd: Int
)

data class RouteOption(
    val legs: List<RouteLeg>,
    val transferStop: StopEntity? = null
) {
    val isDirect: Boolean get() = legs.size == 1
    val totalDurationMin: Int get() = legs.sumOf { it.durationMin }
    val totalDistanceKm: Float get() = ((legs.sumOf { it.distanceKm.toDouble() } * 10.0).roundToInt() / 10.0f)
    val totalFareVnd: Int get() = legs.sumOf { it.fareVnd }
    val summaryRouteCodes: String get() = legs.joinToString(" → ") { "Tuyến ${it.route.code}" }
}

sealed interface RouteSearchResult {
    data class Success(
        val origin: StopEntity,
        val destination: StopEntity,
        val options: List<RouteOption>
    ) : RouteSearchResult

    data class ValidationError(val message: String) : RouteSearchResult
    data class NotFound(val message: String) : RouteSearchResult
}

class RouteFinder(
    private val routeRepository: RouteRepository? = null
) {
    suspend fun search(originInput: String, destinationInput: String): RouteSearchResult {
        val repo = requireNotNull(routeRepository) {
            "RouteRepository is required for suspend search()"
        }
        val cleanOrigin = originInput.trim()
        val cleanDest = destinationInput.trim()
        if (cleanOrigin.isEmpty() || cleanDest.isEmpty()) {
            return RouteSearchResult.ValidationError("Vui lòng nhập đầy đủ điểm đi và điểm đến")
        }

        val allStops = repo.getAllStops()
        val originStop = resolveStop(allStops, cleanOrigin)
            ?: return RouteSearchResult.NotFound("Không tìm thấy trạm đi phù hợp với \"$cleanOrigin\"")
        val destStop = resolveStop(allStops, cleanDest)
            ?: return RouteSearchResult.NotFound("Không tìm thấy trạm đến phù hợp với \"$cleanDest\"")

        if (originStop.stopId == destStop.stopId) {
            return RouteSearchResult.ValidationError("Điểm đi và điểm đến không được trùng nhau")
        }

        val options = findRoutes(
            originStopId = originStop.stopId,
            destStopId = destStop.stopId,
            routes = repo.getAllRoutes(),
            stops = allStops,
            routeStops = repo.getAllRouteStops()
        )
        return RouteSearchResult.Success(
            origin = originStop,
            destination = destStop,
            options = options
        )
    }

    /**
     * Pure graph search over static route/stop tables:
     * 1. Direct routes (`direction_id` consistent, `stop_sequence(A) < stop_sequence(B)`).
     * 2. Single-transfer routes sharing a `stop_id` or stops within 300m.
     */
    fun findRoutes(
        originStopId: String,
        destStopId: String,
        routes: List<RouteEntity>,
        stops: List<StopEntity>,
        routeStops: List<RouteStopEntity>
    ): List<RouteOption> {
        if (originStopId == destStopId) return emptyList()

        val routeById = routes.associateBy { it.routeId }
        val stopById = stops.associateBy { it.stopId }
        val groupedDirections = routeStops
            .groupBy { it.routeId to it.directionId }
            .mapValues { (_, list) -> list.sortedBy { it.stopSequence } }

        val directOptions = mutableListOf<RouteOption>()
        for ((key, orderedStops) in groupedDirections) {
            val route = routeById[key.first] ?: continue
            val originIdx = orderedStops.indexOfFirst { it.stopId == originStopId }
            val destIdx = orderedStops.indexOfFirst { it.stopId == destStopId }
            if (originIdx != -1 && destIdx != -1 && originIdx < destIdx) {
                val leg = buildLeg(
                    route = route,
                    directionId = key.second,
                    slice = orderedStops.subList(originIdx, destIdx + 1),
                    stopById = stopById
                ) ?: continue
                directOptions += RouteOption(legs = listOf(leg), transferStop = null)
            }
        }

        // Priority 2: Single-transfer routes (Route 1 -> Route 2)
        val bestTransferByRoutePair = linkedMapOf<Pair<String, String>, RouteOption>()
        for ((key1, seq1) in groupedDirections) {
            val route1 = routeById[key1.first] ?: continue
            val originIdx = seq1.indexOfFirst { it.stopId == originStopId }
            if (originIdx == -1 || originIdx >= seq1.lastIndex) continue

            for ((key2, seq2) in groupedDirections) {
                if (key1.first == key2.first) continue
                val route2 = routeById[key2.first] ?: continue
                val destIdx = seq2.indexOfFirst { it.stopId == destStopId }
                if (destIdx <= 0) continue

                for (i in (originIdx + 1) until seq1.size) {
                    val t1 = seq1[i]
                    val stop1 = stopById[t1.stopId] ?: continue
                    if (t1.stopId == destStopId) continue

                    for (j in 0 until destIdx) {
                        val t2 = seq2[j]
                        if (t2.stopId == originStopId) continue
                        val stop2 = stopById[t2.stopId] ?: continue

                        val isSameStop = t1.stopId == t2.stopId
                        val isNearby = isSameStop || haversineMeters(
                            stop1.lat, stop1.lng, stop2.lat, stop2.lng
                        ) <= MAX_TRANSFER_WALK_METERS
                        if (!isNearby) continue

                        val leg1 = buildLeg(
                            route = route1,
                            directionId = key1.second,
                            slice = seq1.subList(originIdx, i + 1),
                            stopById = stopById
                        ) ?: continue
                        val leg2 = buildLeg(
                            route = route2,
                            directionId = key2.second,
                            slice = seq2.subList(j, destIdx + 1),
                            stopById = stopById
                        ) ?: continue

                        val candidate = RouteOption(
                            legs = listOf(leg1, leg2),
                            transferStop = stop1
                        )
                        val pairKey = route1.routeId to route2.routeId
                        val existing = bestTransferByRoutePair[pairKey]
                        if (existing == null || candidate.totalDurationMin < existing.totalDurationMin) {
                            bestTransferByRoutePair[pairKey] = candidate
                        }
                    }
                }
            }
        }

        val sortedDirect = directOptions.sortedWith(
            compareBy<RouteOption> { it.totalDurationMin }.thenBy { it.totalFareVnd }
        )
        val sortedTransfer = bestTransferByRoutePair.values.sortedWith(
            compareBy<RouteOption> { it.totalDurationMin }.thenBy { it.totalFareVnd }
        )
        return sortedDirect + sortedTransfer
    }

    private fun buildLeg(
        route: RouteEntity,
        directionId: Int,
        slice: List<RouteStopEntity>,
        stopById: Map<String, StopEntity>
    ): RouteLeg? {
        if (slice.size < 2) return null
        val stopsInLeg = slice.mapNotNull { stopById[it.stopId] }
        if (stopsInLeg.size != slice.size) return null

        val first = slice.first()
        val last = slice.last()
        val duration = max(1, last.estMinutesFromStart - first.estMinutesFromStart)
        val distanceRaw = max(0.1f, last.estKmFromStart - first.estKmFromStart)
        val distanceRounded = ((distanceRaw * 10.0).roundToInt() / 10.0f)

        return RouteLeg(
            route = route,
            directionId = directionId,
            fromStop = stopsInLeg.first(),
            toStop = stopsInLeg.last(),
            stopsInLeg = stopsInLeg,
            durationMin = duration,
            distanceKm = distanceRounded,
            fareVnd = route.fareVnd
        )
    }

    private fun resolveStop(stops: List<StopEntity>, input: String): StopEntity? {
        stops.firstOrNull { it.stopId.equals(input, ignoreCase = true) }?.let { return it }
        val normalizedInput = VietnameseTextUtils.normalizeForSearch(input)
        stops.firstOrNull {
            VietnameseTextUtils.normalizeForSearch(it.name) == normalizedInput
        }?.let { return it }
        return stops.firstOrNull {
            VietnameseTextUtils.matchesQuery(it.name, input) ||
                VietnameseTextUtils.matchesQuery(it.address, input)
        }
    }

    companion object {
        const val MAX_TRANSFER_WALK_METERS = 300.0

        fun haversineMeters(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
            val earthRadiusM = 6_371_000.0
            val dLat = Math.toRadians(lat2 - lat1)
            val dLng = Math.toRadians(lng2 - lng1)
            val a = sin(dLat / 2) * sin(dLat / 2) +
                cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
                sin(dLng / 2) * sin(dLng / 2)
            val c = 2 * atan2(sqrt(a), sqrt(1 - a))
            return earthRadiusM * c
        }
    }
}
