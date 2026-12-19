package com.hanoibus.app

import com.hanoibus.app.util.FormatUtils
import org.junit.Assert.assertEquals
import org.junit.Test

class FormatUtilsTest {

    @Test
    fun formatVnd_formatsVietnameseCurrencyWithDotSeparator() {
        assertEquals("85.000đ", FormatUtils.formatVnd(85_000))
        assertEquals("7.000đ", FormatUtils.formatVnd(7_000))
        assertEquals("1.250.000đ", FormatUtils.formatVnd(1_250_000))
        assertEquals("0đ", FormatUtils.formatVnd(0))
    }

    @Test
    fun formatSignedVnd_includesExplicitSign() {
        assertEquals("+100.000đ", FormatUtils.formatSignedVnd(100_000, isPositive = true))
        assertEquals("-7.000đ", FormatUtils.formatSignedVnd(7_000, isPositive = false))
        assertEquals("-7.000đ", FormatUtils.formatSignedVnd(-7_000, isPositive = false))
    }

    @Test
    fun formatDurationAndDistance_followProjectConventions() {
        assertEquals("~18 phút", FormatUtils.formatDuration(18))
        assertEquals("18 phút", FormatUtils.formatDuration(18, approximate = false))
        assertEquals("7.0 km", FormatUtils.formatDistance(7.0f))
        assertEquals("12.3 km", FormatUtils.formatDistance(12.34f))
        assertEquals("Tuyến 32", FormatUtils.formatRouteCode("32"))
    }
}
