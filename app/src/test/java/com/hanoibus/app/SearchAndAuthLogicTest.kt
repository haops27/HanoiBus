package com.hanoibus.app

import com.hanoibus.app.data.local.entity.StopEntity
import com.hanoibus.app.data.repository.LatLngPoint
import com.hanoibus.app.ui.auth.AuthValidator
import com.hanoibus.app.ui.map.MapViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchAndAuthLogicTest {

    @Test
    fun authValidator_loginValidation() {
        assertNotNull(AuthValidator.validateLogin("", "123456"))
        assertNotNull(AuthValidator.validateLogin("demo@hanoibus.vn", ""))
        assertNull(AuthValidator.validateLogin("demo@hanoibus.vn", "123456"))
    }

    @Test
    fun authValidator_registerValidation() {
        assertNotNull(AuthValidator.validateRegister("", "test@hanoibus.vn", "123456"))
        assertNotNull(AuthValidator.validateRegister("Nguyen A", "invalid-email", "123456"))
        assertNotNull(AuthValidator.validateRegister("Nguyen A", "test@hanoibus.vn", "12345"))
        assertNull(AuthValidator.validateRegister("Nguyen A", "test@hanoibus.vn", "123456"))
        assertNull(AuthValidator.validateRegister("Nguyen A", "0912345678", "123456"))
    }

    @Test
    fun slicePolylineForLeg_extractsSegmentBetweenOriginAndDestination() {
        val full = listOf(
            LatLngPoint(21.0530, 105.7350),
            LatLngPoint(21.0450, 105.7520),
            LatLngPoint(21.0380, 105.7680),
            LatLngPoint(21.0285, 105.7785),
            LatLngPoint(21.0305, 105.8005)
        )
        val from = StopEntity("s1", "A", "addr", 21.0450, 105.7520)
        val to = StopEntity("s2", "B", "addr", 21.0285, 105.7785)
        val sliced = MapViewModel.slicePolylineForLeg(full, from, to, listOf(from, to))

        assertEquals(3, sliced.size)
        assertEquals(21.0450, sliced.first().lat, 0.0001)
        assertEquals(21.0285, sliced.last().lat, 0.0001)
    }

    @Test
    fun slicePolylineForLeg_fallsBackToStopsWhenPolylineEmpty() {
        val from = StopEntity("s1", "Nhổn", "addr", 21.0530, 105.7350)
        val to = StopEntity("s2", "Mỹ Đình", "addr", 21.0285, 105.7785)
        val sliced = MapViewModel.slicePolylineForLeg(emptyList(), from, to, listOf(from, to))

        assertEquals(2, sliced.size)
        assertTrue(sliced[0].lat == from.lat && sliced[1].lat == to.lat)
    }
}
