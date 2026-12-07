package com.example.calendario

import android.graphics.Bitmap
import android.graphics.Color
import androidx.core.graphics.createBitmap
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.MultiFormatWriter
import java.util.EnumMap

object BarcodeHelper {

    fun generateBarcodeBitmap(contents: String, formatStr: String?, width: Int? = null, height: Int? = null): Bitmap? {
        if (contents.isBlank()) return null
        return try {
            val format = parseBarcodeFormat(formatStr)
            val isSquare2D = format == BarcodeFormat.QR_CODE ||
                format == BarcodeFormat.AZTEC ||
                format == BarcodeFormat.DATA_MATRIX

            val targetWidth = width ?: if (isSquare2D) 800 else 900
            val targetHeight = height ?: if (isSquare2D) 800 else 450

            val hints = EnumMap<EncodeHintType, Any>(EncodeHintType::class.java).apply {
                put(EncodeHintType.CHARACTER_SET, "UTF-8")
                put(EncodeHintType.MARGIN, 0)
            }

            val writer = MultiFormatWriter()
            val bitMatrix = writer.encode(contents, format, targetWidth, targetHeight, hints)
            val rect = bitMatrix.enclosingRectangle
            val startX = rect?.get(0) ?: 0
            val startY = rect?.get(1) ?: 0
            val cropWidth = rect?.get(2) ?: bitMatrix.width
            val cropHeight = rect?.get(3) ?: bitMatrix.height

            val pixels = IntArray(cropWidth * cropHeight)
            for (y in 0 until cropHeight) {
                val offset = y * cropWidth
                for (x in 0 until cropWidth) {
                    pixels[offset + x] = if (bitMatrix[startX + x, startY + y]) Color.BLACK else Color.WHITE
                }
            }

            val bitmap = createBitmap(cropWidth, cropHeight, Bitmap.Config.RGB_565)
            bitmap.setPixels(pixels, 0, cropWidth, 0, 0, cropWidth, cropHeight)
            bitmap
        } catch (_: Exception) {
            null
        }
    }

    private fun parseBarcodeFormat(formatStr: String?): BarcodeFormat {
        val f = (formatStr ?: "").lowercase()
        return when {
            f.contains("aztec") -> BarcodeFormat.AZTEC
            f.contains("pdf417") -> BarcodeFormat.PDF_417
            f.contains("code128") || f.contains("code_128") -> BarcodeFormat.CODE_128
            f.contains("datamatrix") -> BarcodeFormat.DATA_MATRIX
            f.contains("upc") -> BarcodeFormat.UPC_A
            f.contains("ean") -> BarcodeFormat.EAN_13
            else -> BarcodeFormat.QR_CODE
        }
    }
}
