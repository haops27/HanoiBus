package com.hanoibus.app.domain

import com.hanoibus.app.data.local.entity.StopEntity
import kotlin.math.max
import kotlin.math.roundToInt

data class SimulationStopStep(
    val stepIndex: Int,
    val stop: StopEntity,
    val legIndex: Int,
    val routeId: String,
    val routeCode: String,
    val isTransferPoint: Boolean,
    val remainingStops: Int,
    val remainingMinutes: Int
)

sealed interface SimulationEvent {
    data class TransferApproaching(
        val title: String,
        val body: String,
        val eventKey: String
    ) : SimulationEvent

    data class ArrivingDestination(
        val title: String,
        val body: String,
        val eventKey: String
    ) : SimulationEvent

    data class Completed(
        val title: String,
        val body: String,
        val eventKey: String
    ) : SimulationEvent
}

/**
 * Pure domain helper that flattens a 1-leg or 2-leg [RouteOption] into ordered
 * simulation steps and determines when ARRIVING, TRANSFER, and COMPLETED events fire.
 */
object TripSimulationEngine {

    fun buildSteps(option: RouteOption): List<SimulationStopStep> {
        val rawEntries = mutableListOf<Triple<StopEntity, Int, RouteLeg>>()
        option.legs.forEachIndexed { legIdx, leg ->
            leg.stopsInLeg.forEachIndexed { stopIdx, stop ->
                // Avoid duplicating the shared transfer hub between leg 0 end and leg 1 start
                if (legIdx > 0 && stopIdx == 0 && rawEntries.isNotEmpty() &&
                    rawEntries.last().first.stopId == stop.stopId
                ) {
                    return@forEachIndexed
                }
                rawEntries += Triple(stop, legIdx, leg)
            }
        }

        val totalSteps = rawEntries.size
        if (totalSteps == 0) return emptyList()
        val totalDuration = option.totalDurationMin.coerceAtLeast(1)
        val transferStopId = option.transferStop?.stopId

        return rawEntries.mapIndexed { idx, (stop, legIdx, leg) ->
            val remainingStops = (totalSteps - 1 - idx).coerceAtLeast(0)
            val remainingMinutes = if (remainingStops == 0) {
                0
            } else {
                val ratio = remainingStops.toDouble() / max(1, totalSteps - 1).toDouble()
                (totalDuration * ratio).roundToInt().coerceAtLeast(1)
            }
            SimulationStopStep(
                stepIndex = idx,
                stop = stop,
                legIndex = legIdx,
                routeId = leg.route.routeId,
                routeCode = leg.route.code,
                isTransferPoint = !option.isDirect && stop.stopId == transferStopId,
                remainingStops = remainingStops,
                remainingMinutes = remainingMinutes
            )
        }
    }

    /**
     * Evaluates whether advancing to [stepIndex] should trigger a journey notification event.
     */
    fun evaluateEvent(
        option: RouteOption,
        steps: List<SimulationStopStep>,
        stepIndex: Int
    ): SimulationEvent? {
        if (steps.size < 2 || stepIndex !in steps.indices) return null

        val lastIndex = steps.lastIndex
        val currentStep = steps[stepIndex]

        if (stepIndex == lastIndex) {
            val destName = currentStep.stop.name
            return SimulationEvent.Completed(
                title = "Đã đến điểm xuống!",
                body = "Hành trình ${option.summaryRouteCodes} đã kết thúc tại $destName.",
                eventKey = "COMPLETED"
            )
        }

        // Fire TRANSFER alert 1 stop before the transfer hub on 2-leg routes
        if (!option.isDirect && option.legs.size >= 2) {
            val transferIdx = steps.indexOfFirst { it.isTransferPoint }
            if (transferIdx > 0 && stepIndex == transferIdx - 1) {
                val transferName = steps[transferIdx].stop.name
                val firstCode = option.legs[0].route.code
                val secondCode = option.legs[1].route.code
                return SimulationEvent.TransferApproaching(
                    title = "Gợi ý chuyển tuyến",
                    body = "Tuyến $firstCode → Tuyến $secondCode · Cách 1 trạm (Xuống tại $transferName).",
                    eventKey = "TRANSFER"
                )
            }
        }

        // Fire ARRIVING alert when 1 stop remains to final destination
        if (stepIndex == lastIndex - 1) {
            val destName = steps[lastIndex].stop.name
            val approxMin = currentStep.remainingMinutes.coerceAtLeast(1)
            return SimulationEvent.ArrivingDestination(
                title = "Sắp đến điểm xuống!",
                body = "Còn 1 trạm nữa (≈ $approxMin phút) sẽ tới $destName trên Tuyến ${currentStep.routeCode}.",
                eventKey = "ARRIVING"
            )
        }

        return null
    }
}
