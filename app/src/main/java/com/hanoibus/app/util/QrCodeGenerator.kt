package com.hanoibus.app.util

import android.graphics.Bitmap
import android.graphics.Color
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter

/**
 * Generates offline QR code bitmaps using ZXing Core for simulated transit card top-ups.
 */
object QrCodeGenerator {

    fun buildQrPayload(
        txRef: String,
        cardNumber: String,
        amountVnd: Int
    ): String {
        val cleanRef = txRef.trim()
        val cleanCard = cardNumber.trim()
        return "HANOIBUS|TOPUP|REF=$cleanRef|CARD=$cleanCard|AMOUNT=$amountVnd|DESC=Nap the HANOI $cleanCard"
    }

    fun generateQrBitmap(
        payload: String,
        sizePx: Int = 512,
        darkColor: Int = Color.parseColor("#1A2332"),
        lightColor: Int = Color.WHITE
    ): Bitmap {
        val hints = mapOf(
            EncodeHintType.CHARACTER_SET to "UTF-8",
            EncodeHintType.MARGIN to 1
        )
        val matrix = QRCodeWriter().encode(payload, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
        val width = matrix.width
        val height = matrix.height
        val pixels = IntArray(width * height)
        for (y in 0 until height) {
            val rowOffset = y * width
            for (x in 0 until width) {
                pixels[rowOffset + x] = if (matrix[x, y]) darkColor else lightColor
            }
        }
        return Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).apply {
            setPixels(pixels, 0, width, 0, 0, width, height)
        }
    }
}
