package com.example.calendario

import android.graphics.Bitmap
import android.graphics.Color
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.MultiFormatWriter
import java.util.EnumMap

object BarcodeHelper {

    fun generateBarcodeBitmap(contents: String, formatStr: String?, width: Int = 600, height: Int = 250): Bitmap? {
        if (contents.isBlank()) return null
        return try {
            val format = parseBarcodeFormat(formatStr)
            val hints = EnumMap<EncodeHintType, Any>(EncodeHintType::class.java).apply {
                put(EncodeHintType.CHARACTER_SET, "UTF-8")
                put(EncodeHintType.MARGIN, 1)
            }

            val writer = MultiFormatWriter()
            val bitMatrix = writer.encode(contents, format, width, height, hints)
            val matrixWidth = bitMatrix.width
            val matrixHeight = bitMatrix.height
            val pixels = IntArray(matrixWidth * matrixHeight)

            for (y in 0 until matrixHeight) {
                val offset = y * matrixWidth
                for (x in 0 until matrixWidth) {
                    pixels[offset + x] = if (bitMatrix[x, y]) Color.BLACK else Color.WHITE
                }
            }

            val bitmap = Bitmap.createBitmap(matrixWidth, matrixHeight, Bitmap.Config.RGB_565)
            bitmap.setPixels(pixels, 0, matrixWidth, 0, 0, matrixWidth, matrixHeight)
            bitmap
        } catch (e: Exception) {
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
