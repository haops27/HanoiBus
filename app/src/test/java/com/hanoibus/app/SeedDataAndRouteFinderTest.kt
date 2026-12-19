package com.hanoibus.app

import com.google.gson.Gson
import com.google.gson.annotations.SerializedName
import com.hanoibus.app.data.local.entity.RouteEntity
import com.hanoibus.app.data.local.entity.RouteStopEntity
import com.hanoibus.app.data.local.entity.StopEntity
import com.hanoibus.app.domain.RouteFinder
import com.hanoibus.app.util.PasswordHasher
import com.hanoibus.app.util.VietnameseTextUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class SeedDataAndRouteFinderTest {

    private data class SeedFile(
        val routes: List<RouteJson>,
        val stops: List<StopJson>,
        @SerializedName("route_stops") val routeStops: List<RouteStopJson>,
        @SerializedName("route_polylines") val routePolylines: List<PolylineJson>,
        @SerializedName("demo_user") val demoUser: DemoUserJson,
        @SerializedName("demo_card") val demoCard: DemoCardJson,
        @SerializedName("demo_notifications") val demoNotifications: List<DemoNotifJson>
    )

    private data class RouteJson(
        @SerializedName("route_id") val routeId: String,
        val code: String,
        val name: String,
        @SerializedName("fare_vnd") val fareVnd: Int,
        @SerializedName("operating_hours") val operatingHours: String,
        @SerializedName("frequency_min") val frequencyMin: Int,
        val status: String
    )

    private data class StopJson(
        @SerializedName("stop_id") val stopId: String,
        val name: String,
        val address: String,
        val lat: Double,
        val lng: Double
    )

    private data class RouteStopJson(
        val id: String,
        @SerializedName("route_id") val routeId: String,
        @SerializedName("direction_id") val directionId: Int,
        @SerializedName("stop_id") val stopId: String,
        @SerializedName("stop_sequence") val stopSequence: Int,
        @SerializedName("est_minutes_from_start") val estMinutesFromStart: Int,
        @SerializedName("est_km_from_start") val estKmFromStart: Float
    )

    private data class PolylineJson(
        val id: String,
        @SerializedName("route_id") val routeId: String,
        @SerializedName("direction_id") val directionId: Int,
        val points: List<List<Double>>
    )

    private data class DemoUserJson(
        @SerializedName("user_id") val userId: String,
        @SerializedName("email_or_phone") val emailOrPhone: String,
        @SerializedName("password_hash") val passwordHash: String
    )

    private data class DemoCardJson(
        @SerializedName("card_id") val cardId: String,
        @SerializedName("balance_vnd") val balanceVnd: Int,
        val status: String
    )

    private data class DemoNotifJson(
        @SerializedName("notif_id") val notifId: String,
        val category: String
    )

    private fun loadSeedFile(): SeedFile {
        val candidates = listOf(
            File("src/main/assets/seed_data.json"),
            File("app/src/main/assets/seed_data.json")
        )
        val file = candidates.firstOrNull { it.exists() }
            ?: error("Could not find seed_data.json in ${candidates.map { it.absolutePath }}")
        return Gson().fromJson(file.readText(Charsets.UTF_8), SeedFile::class.java)
    }

    @Test
    fun seedData_containsAllSixRoutes_bothDirections_validHanoiCoords_andDemoData() {
        val seed = loadSeedFile()

        assertEquals(6, seed.routes.size)
        assertEquals(setOf("32", "29", "21", "57", "01", "34"), seed.routes.map { it.code }.toSet())

        // Every stop must have valid Hanoi coordinates (lat ~20.85..21.15, lng ~105.60..106.00)
        seed.stops.forEach { stop ->
            assertTrue("Invalid lat for ${stop.stopId}: ${stop.lat}", stop.lat in 20.85..21.15)
            assertTrue("Invalid lng for ${stop.stopId}: ${stop.lng}", stop.lng in 105.60..106.00)
        }

        // Each route must have 8-12 stops in BOTH directions (0 and 1) and a polyline for each
        val stopIds = seed.stops.map { it.stopId }.toSet()
        seed.routes.forEach { route ->
            listOf(0, 1).forEach { dir ->
                val stopsForDir = seed.routeStops
                    .filter { it.routeId == route.routeId && it.directionId == dir }
                    .sortedBy { it.stopSequence }
                assertTrue(
                    "Route ${route.code} dir $dir stop count ${stopsForDir.size} not in 8..12",
                    stopsForDir.size in 8..12
                )
                stopsForDir.forEach { rs ->
                    assertTrue("Unknown stop_id ${rs.stopId}", rs.stopId in stopIds)
                }
                val poly = seed.routePolylines.firstOrNull {
                    it.routeId == route.routeId && it.directionId == dir
                }
                assertTrue("Missing polyline for ${route.code} dir $dir", poly != null && poly.points.size >= 8)
            }
        }

        // Demo account, card (85.000đ ACTIVE), and 3 notifications
        assertEquals("demo@hanoibus.vn", seed.demoUser.emailOrPhone)
        assertTrue(PasswordHasher.verify("123456", seed.demoUser.passwordHash))
        assertEquals(85_000, seed.demoCard.balanceVnd)
        assertEquals("ACTIVE", seed.demoCard.status)
        assertEquals(setOf("ARRIVING", "TRANSFER", "TRAFFIC"), seed.demoNotifications.map { it.category }.toSet())
    }

    @Test
    fun routeFinder_nhonToMyDinh_returnsRoute32And29_andReversesProperly() {
        val seed = loadSeedFile()
        val routes = seed.routes.map {
            RouteEntity(it.routeId, it.code, it.name, it.fareVnd, it.operatingHours, it.frequencyMin, it.status)
        }
        val stops = seed.stops.map {
            StopEntity(it.stopId, it.name, it.address, it.lat, it.lng)
        }
        val routeStops = seed.routeStops.map {
            RouteStopEntity(it.id, it.routeId, it.directionId, it.stopId, it.stopSequence, it.estMinutesFromStart, it.estKmFromStart)
        }

        val finder = RouteFinder()

        // Forward: Nhổn -> Mỹ Đình
        val forward = finder.findRoutes("stop_nhon", "stop_my_dinh", routes, stops, routeStops)
        assertTrue("Expected direct routes for Nhổn -> Mỹ Đình", forward.isNotEmpty())
        val directForward = forward.filter { it.isDirect }
        assertEquals(listOf("32", "29"), directForward.map { it.legs.first().route.code })
        assertEquals(18, directForward[0].totalDurationMin)
        assertEquals(7.0f, directForward[0].totalDistanceKm, 0.01f)
        assertEquals(7000, directForward[0].totalFareVnd)
        assertEquals(22, directForward[1].totalDurationMin)

        // Reverse: Mỹ Đình -> Nhổn
        val reverse = finder.findRoutes("stop_my_dinh", "stop_nhon", routes, stops, routeStops)
        val directReverse = reverse.filter { it.isDirect }
        assertEquals(listOf("32", "29"), directReverse.map { it.legs.first().route.code })
        assertEquals(1, directReverse[0].legs.first().directionId)
        assertEquals(0, directReverse[1].legs.first().directionId)
    }

    @Test
    fun routeFinder_nhonToYenNghia_suggestsSingleTransfer32To21() {
        val seed = loadSeedFile()
        val routes = seed.routes.map {
            RouteEntity(it.routeId, it.code, it.name, it.fareVnd, it.operatingHours, it.frequencyMin, it.status)
        }
        val stops = seed.stops.map {
            StopEntity(it.stopId, it.name, it.address, it.lat, it.lng)
        }
        val routeStops = seed.routeStops.map {
            RouteStopEntity(it.id, it.routeId, it.directionId, it.stopId, it.stopSequence, it.estMinutesFromStart, it.estKmFromStart)
        }

        val finder = RouteFinder()
        val results = finder.findRoutes("stop_nhon", "stop_yen_nghia", routes, stops, routeStops)

        assertTrue("Expected no direct route for Nhổn -> Yên Nghĩa", results.none { it.isDirect })
        val transfer32To21 = results.firstOrNull { option ->
            option.legs.size == 2 &&
                option.legs[0].route.code == "32" &&
                option.legs[1].route.code == "21"
        }
        assertTrue("Expected transfer option Tuyến 32 -> Tuyến 21", transfer32To21 != null)
        assertEquals(14_000, transfer32To21!!.totalFareVnd)
    }

    @Test
    fun routeFinder_allSixRoutes_supportForwardAndReverseQueries() {
        val seed = loadSeedFile()
        val routes = seed.routes.map {
            RouteEntity(it.routeId, it.code, it.name, it.fareVnd, it.operatingHours, it.frequencyMin, it.status)
        }
        val stops = seed.stops.map {
            StopEntity(it.stopId, it.name, it.address, it.lat, it.lng)
        }
        val routeStops = seed.routeStops.map {
            RouteStopEntity(it.id, it.routeId, it.directionId, it.stopId, it.stopSequence, it.estMinutesFromStart, it.estKmFromStart)
        }

        val finder = RouteFinder()
        routes.forEach { route ->
            listOf(0, 1).forEach { dir ->
                val ordered = routeStops
                    .filter { it.routeId == route.routeId && it.directionId == dir }
                    .sortedBy { it.stopSequence }
                val originId = ordered.first().stopId
                val destId = ordered.last().stopId
                val options = finder.findRoutes(originId, destId, routes, stops, routeStops)
                assertTrue(
                    "Expected direct route ${route.code} dir=$dir from $originId to $destId",
                    options.any { it.isDirect && it.legs.first().route.routeId == route.routeId }
                )
            }
        }
    }

    @Test
    fun vietnameseTextUtils_matchesWithAndWithoutAccents() {
        assertTrue(VietnameseTextUtils.matchesQuery("Nhổn", "nhon"))
        assertTrue(VietnameseTextUtils.matchesQuery("Mỹ Đình", "my dinh"))
        assertTrue(VietnameseTextUtils.matchesQuery("Giáp Bát", "GIAP BAT"))
        assertTrue(VietnameseTextUtils.matchesQuery("ĐH Công nghiệp", "dh cong nghiep"))
        assertFalse(VietnameseTextUtils.matchesQuery("Yên Nghĩa", "cau giay"))
    }
}
