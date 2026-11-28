package com.example.calendario

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import androidx.annotation.StringRes
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.ColorUtils
import com.example.calendario.ui.theme.isColorDark

/**
 * Extensiones de utilidad para simplificar la gestión de la Interfaz de Usuario.
 * (Fase 4 - Optimización v3.1.34)
 */

/**
 * Muestra un Toast corto de forma simplificada.
 * Garantiza la ejecución en el hilo principal sin dependencias de corrutinas (v3.1.34)
 */
fun Context.showToast(@StringRes resId: Int, duration: Int = Toast.LENGTH_SHORT) {
    Handler(Looper.getMainLooper()).post {
        Toast.makeText(this, resId, duration).show()
    }
}

/**
 * Muestra un Toast corto con un texto personalizado.
 * Garantiza la ejecución en el hilo principal sin dependencias de corrutinas (v3.1.34)
 */
fun Context.showToast(message: String, duration: Int = Toast.LENGTH_SHORT) {
    if (message.isNotBlank()) {
        Handler(Looper.getMainLooper()).post {
            Toast.makeText(this, message, duration).show()
        }
    }
}

/**
 * Devuelve Color.White o Color.Black según el contraste con el fondo proporcionado.
 */
fun Color.getContrastColor(background: Color): Color {
    return if (isColorDark(this, background)) Color.White else Color.Black
}

/**
 * REGLA DE COHERENCIA (v3.1.34):
 * Intenta usar el color actual, pero si no tiene suficiente contraste contra el fondo,
 * devuelve el color de contraste (Blanco o Negro).
 */
fun Color.getCoherentColor(background: Color, threshold: Double = 1.5): Color {
    val contrast = ColorUtils.calculateContrast(this.toArgb(), background.toArgb())
    return if (contrast >= threshold) this else this.getContrastColor(background)
}

/**
 * Calcula el ratio de contraste entre dos colores forzando alpha al 100% (255)
 * para evaluar el contraste de color real independientemente de transparencias.
 */
fun Color.calculateOpaqueContrast(background: Color): Double {
    val opaqueFg = ColorUtils.setAlphaComponent(this.toArgb(), 255)
    val opaqueBg = ColorUtils.setAlphaComponent(background.toArgb(), 255)
    return ColorUtils.calculateContrast(opaqueFg, opaqueBg)
}

/**
 * Ajusta el color del texto de un evento para garantizar máxima legibilidad sobre un fondo resaltado
 * (como todayHighlightColor o fondo de selección).
 *
 * - Si es un evento con color especial (distinto de [normalTextColor]), se aplica un umbral más tolerante (1.2)
 *   para preservar la identidad visual del color. Si aún así no contrasta, se genera una variante clara y luminosa (HSL L=0.90) del mismo color.
 * - Si es un evento normal, se exige contraste estándar (1.5) y en caso de insuficiencia se devuelve [fallbackColor].
 */
fun Color.adjustForHighlightBackground(
    highlightBackground: Color,
    normalTextColor: Color,
    fallbackColor: Color
): Color {
    val isSpecial = this != normalTextColor
    val threshold = if (isSpecial) 1.2 else 1.5

    if (calculateOpaqueContrast(highlightBackground) > threshold) {
        return this
    }

    return if (isSpecial) {
        val hsl = FloatArray(3)
        ColorUtils.colorToHSL(this.toArgb(), hsl)
        hsl[2] = 0.90f
        Color(ColorUtils.HSLToColor(hsl))
    } else {
        fallbackColor
    }
}

