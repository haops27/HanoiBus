package com.hanoibus.app

import com.hanoibus.app.data.repository.CardRepository
import com.hanoibus.app.util.FormatUtils
import com.hanoibus.app.util.QrCodeGenerator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CardAndQrLogicTest {

    private fun validateTopUpAmount(amountVnd: Int): String? {
        return when {
            amountVnd < CardRepository.MIN_TOP_UP_VND -> "Số tiền nạp tối thiểu là 10.000đ"
            amountVnd > CardRepository.MAX_TOP_UP_VND -> "Số tiền nạp tối đa là 5.000.000đ"
            amountVnd % CardRepository.TOP_UP_STEP_VND != 0 -> "Số tiền nạp phải là bội số của 1.000đ"
            else -> null
        }
    }

    @Test
    fun topUpAmountValidation_enforcesMinMaxAndStep() {
        assertNotNull(validateTopUpAmount(0))
        assertNotNull(validateTopUpAmount(5_000))
        assertNotNull(validateTopUpAmount(5_500_000))
        assertNotNull(validateTopUpAmount(12_500))
        assertNull(validateTopUpAmount(10_000))
        assertNull(validateTopUpAmount(50_000))
        assertNull(validateTopUpAmount(100_000))
        assertNull(validateTopUpAmount(200_000))
        assertNull(validateTopUpAmount(5_000_000))
    }

    @Test
    fun buildQrPayload_containsRefCardAndAmount() {
        val payload = QrCodeGenerator.buildQrPayload(
            txRef = "GD-20261219-001",
            cardNumber = "HN-2026-0001",
            amountVnd = 100_000
        )
        assertTrue(payload.contains("REF=GD-20261219-001"))
        assertTrue(payload.contains("CARD=HN-2026-0001"))
        assertTrue(payload.contains("AMOUNT=100000"))
    }

    @Test
    fun formatRelativeTime_andInitials_returnExpectedVietnameseLabels() {
        val now = 1_700_000_000_000L
        assertEquals("Vừa xong", FormatUtils.formatRelativeTime(now - 20_000L, nowMs = now))
        assertEquals("5 phút trước", FormatUtils.formatRelativeTime(now - 5 * 60_000L, nowMs = now))
        assertEquals("2 giờ trước", FormatUtils.formatRelativeTime(now - 2 * 3_600_000L, nowMs = now))
        assertEquals("MQ", FormatUtils.getInitials("Nguyễn Minh Quân"))
        assertEquals("HB", FormatUtils.getInitials("  "))
    }
}
