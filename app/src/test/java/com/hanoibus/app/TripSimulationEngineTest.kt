package com.hanoibus.app

import com.hanoibus.app.data.local.entity.RouteEntity
import com.hanoibus.app.data.local.entity.StopEntity
import com.hanoibus.app.domain.RouteLeg
import com.hanoibus.app.domain.RouteOption
import com.hanoibus.app.domain.SimulationEvent
import com.hanoibus.app.domain.TripSimulationEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TripSimulationEngineTest {

    private val route32 = RouteEntity("route_32", "32", "Nhổn - Giáp Bát", 7000, "05:00-22:00", 10, "ACTIVE")
    private val route21 = RouteEntity("route_21", "21", "Giáp Bát - Yên Nghĩa", 7000, "05:00-22:00", 12, "ACTIVE")

    private val sNhon = StopEntity("stop_nhon", "Nhổn", "Từ Liêm", 21.0530, 105.7350)
    private val sCauDien = StopEntity("stop_cau_dien", "Cầu Diễn", "Từ Liêm", 21.0410, 105.7580)
    private val sMyDinh = StopEntity("stop_my_dinh", "Bến xe Mỹ Đình", "Nam Từ Liêm", 21.0285, 105.7785)
    private val sGiapBat = StopEntity("stop_giap_bat", "Bến xe Giáp Bát", "Hoàng Mai", 20.9800, 105.8415)
    private val sHaDong = StopEntity("stop_ha_dong", "Bưu điện Hà Đông", "Hà Đông", 20.9715, 105.7785)
    private val sYenNghia = StopEntity("stop_yen_nghia", "Bến xe Yên Nghĩa", "Hà Đông", 20.9485, 105.7475)

    @Test
    fun directTrip_triggersArrivingAtPenultimateStop_andCompletedAtLast() {
        val option = RouteOption(
            legs = listOf(
                RouteLeg(
                    route = route32,
                    directionId = 0,
                    fromStop = sNhon,
                    toStop = sMyDinh,
                    stopsInLeg = listOf(sNhon, sCauDien, sMyDinh),
                    durationMin = 18,
                    distanceKm = 7.0f,
                    fareVnd = 7000
                )
            )
        )

        val steps = TripSimulationEngine.buildSteps(option)
        assertEquals(3, steps.size)
        assertEquals(2, steps[0].remainingStops)
        assertEquals(1, steps[1].remainingStops)
        assertEquals(0, steps[2].remainingStops)

        assertNull(TripSimulationEngine.evaluateEvent(option, steps, 0))
        val arriving = TripSimulationEngine.evaluateEvent(option, steps, 1)
        assertTrue(arriving is SimulationEvent.ArrivingDestination)
        assertTrue((arriving as SimulationEvent.ArrivingDestination).body.contains("Còn 1 trạm"))

        val completed = TripSimulationEngine.evaluateEvent(option, steps, 2)
        assertTrue(completed is SimulationEvent.Completed)
    }

    @Test
    fun transferTrip_deduplicatesTransferHub_andTriggersTransferThenArriving() {
        val option = RouteOption(
            legs = listOf(
                RouteLeg(
                    route = route32,
                    directionId = 0,
                    fromStop = sNhon,
                    toStop = sGiapBat,
                    stopsInLeg = listOf(sNhon, sMyDinh, sGiapBat),
                    durationMin = 30,
                    distanceKm = 12.0f,
                    fareVnd = 7000
                ),
                RouteLeg(
                    route = route21,
                    directionId = 0,
                    fromStop = sGiapBat,
                    toStop = sYenNghia,
                    stopsInLeg = listOf(sGiapBat, sHaDong, sYenNghia),
                    durationMin = 20,
                    distanceKm = 10.0f,
                    fareVnd = 7000
                )
            ),
            transferStop = sGiapBat
        )

        val steps = TripSimulationEngine.buildSteps(option)
        // sNhon(0), sMyDinh(1), sGiapBat(2), sHaDong(3), sYenNghia(4)
        assertEquals(5, steps.size)
        assertTrue(steps[2].isTransferPoint)

        assertNull(TripSimulationEngine.evaluateEvent(option, steps, 0))
        val transfer = TripSimulationEngine.evaluateEvent(option, steps, 1)
        assertTrue(transfer is SimulationEvent.TransferApproaching)
        assertTrue((transfer as SimulationEvent.TransferApproaching).body.contains("Tuyến 32 → Tuyến 21"))

        assertNull(TripSimulationEngine.evaluateEvent(option, steps, 2))
        val arriving = TripSimulationEngine.evaluateEvent(option, steps, 3)
        assertTrue(arriving is SimulationEvent.ArrivingDestination)

        val completed = TripSimulationEngine.evaluateEvent(option, steps, 4)
        assertTrue(completed is SimulationEvent.Completed)
    }
}
