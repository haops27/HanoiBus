package com.hanoibus.app.util

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

/**
 * Shared Vietnamese display formatters matching PRD and GEMINI.md conventions:
 * - Currency: 85.000đ, 7.000đ, +100.000đ, -7.000đ
 * - Duration: ~18 phút
 * - Distance: 7.0 km
 */
object FormatUtils {

    private val vndFormatter: DecimalFormat
        get() {
            val symbols = DecimalFormatSymbols(Locale.ROOT).apply {
                groupingSeparator = '.'
                decimalSeparator = ','
            }
            return DecimalFormat("#,##0", symbols)
        }

    fun formatVnd(amountVnd: Int): String = "${vndFormatter.format(amountVnd.toLong())}đ"

    fun formatSignedVnd(amountVnd: Int, isPositive: Boolean): String {
        val sign = if (isPositive) "+" else "-"
        return "$sign${formatVnd(abs(amountVnd))}"
    }

    fun formatDuration(minutes: Int, approximate: Boolean = true): String {
        val prefix = if (approximate) "~" else ""
        return "$prefix$minutes phút"
    }

    fun formatDistance(distanceKm: Float): String {
        return String.format(Locale.US, "%.1f km", distanceKm)
    }

    fun formatRouteCode(code: String): String = "Tuyến $code"

    fun formatDateTime(timestampMs: Long): String {
        val formatter = SimpleDateFormat("dd/MM/yyyy, HH:mm", Locale.forLanguageTag("vi-VN"))
        return formatter.format(Date(timestampMs))
    }

    fun formatShortDateTime(timestampMs: Long): String {
        val formatter = SimpleDateFormat("dd/MM, HH:mm", Locale.forLanguageTag("vi-VN"))
        return formatter.format(Date(timestampMs))
    }

    fun formatRelativeTime(timestampMs: Long, nowMs: Long = System.currentTimeMillis()): String {
        val diffMs = (nowMs - timestampMs).coerceAtLeast(0L)
        val minutes = diffMs / 60_000L
        val hours = minutes / 60L
        val days = hours / 24L
        return when {
            minutes < 1 -> "Vừa xong"
            minutes < 60 -> "$minutes phút trước"
            hours < 24 -> "$hours giờ trước"
            days == 1L -> {
                val timePart = SimpleDateFormat("HH:mm", Locale.forLanguageTag("vi-VN")).format(Date(timestampMs))
                "Hôm qua, $timePart"
            }
            else -> formatShortDateTime(timestampMs)
        }
    }

    fun getInitials(fullName: String): String {
        val parts = fullName.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        return when {
            parts.isEmpty() -> "HB"
            parts.size == 1 -> parts.first().take(2).uppercase(Locale.ROOT)
            else -> "${parts[parts.lastIndex - 1].first()}${parts.last().first()}".uppercase(Locale.ROOT)
        }
    }
}
