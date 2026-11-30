package com.example.calendario

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.example.calendario.ui.theme.CalendarioTheme
import com.example.calendario.ui.theme.CustomColors

/**
 * Configuración centralizada de palabras clave y colores de eventos personalizados.
 * Centraliza la detección de eventos 1 a 5, cumpleaños y festivos, así como la
 * resolución unificada de colores de texto en toda la aplicación.
 */
data class EventKeywordSettings(
    val norm1: String = "",
    val norm2: String = "",
    val norm3: String = "",
    val norm4: String = "",
    val norm5: String = "",
    val pulse1: Boolean = false,
    val pulse2: Boolean = false,
    val pulse3: Boolean = false,
    val pulse4: Boolean = false,
    val pulse5: Boolean = false,
    val raw1: String = "",
    val raw2: String = "",
    val raw3: String = "",
    val raw4: String = "",
    val raw5: String = ""
) {
    /**
     * Devuelve el índice del evento personalizado (1 a 5) si el título coincide con alguna
     * de las palabras clave configuradas, o null si no coincide con ninguna.
     */
    fun matchCustomEventIndex(title: String): Int? {
        val norm = title.unaccent().trim().lowercase()
        return when {
            norm1.isNotBlank() && norm.contains(norm1) -> 1
            norm2.isNotBlank() && norm.contains(norm2) -> 2
            norm3.isNotBlank() && norm.contains(norm3) -> 3
            norm4.isNotBlank() && norm.contains(norm4) -> 4
            norm5.isNotBlank() && norm.contains(norm5) -> 5
            else -> null
        }
    }

    fun isCustomEvent(title: String): Boolean = matchCustomEventIndex(title) != null

    fun isNormalEvent(eventTitle: String, isBirthday: Boolean): Boolean {
        return !isBirthday && matchCustomEventIndex(eventTitle) == null
    }

    fun isEventPulsing(color: Color, themeColors: CustomColors): Boolean {
        return (color == themeColors.textEvent1 && pulse1) ||
               (color == themeColors.textEvent2 && pulse2) ||
               (color == themeColors.textEvent3 && pulse3) ||
               (color == themeColors.textEvent4 && pulse4) ||
               (color == themeColors.textEvent5 && pulse5)
    }

    /**
     * Resuelve el color de texto correspondiente según el tipo de evento:
     * 1) Eventos personalizados (Evento 1 a 5)
     * 2) Cumpleaños
     * 3) Festivos (salvo si el día está forzado como laborable)
     * 4) Eventos normales (textSystem)
     */
    fun resolveEventColor(
        title: String,
        isBirthday: Boolean,
        isFromHolidaySource: Boolean,
        themeColors: CustomColors,
        isForcedWorkingDay: Boolean = false
    ): Color {
        val customIndex = matchCustomEventIndex(title)
        val esFestivo = isFromHolidaySource && title.isNotBlank() && !isForcedWorkingDay

        return when {
            customIndex == 1 -> themeColors.textEvent1
            customIndex == 2 -> themeColors.textEvent2
            customIndex == 3 -> themeColors.textEvent3
            customIndex == 4 -> themeColors.textEvent4
            customIndex == 5 -> themeColors.textEvent5
            isBirthday -> themeColors.textBirthday
            esFestivo -> themeColors.textSundayHoliday
            else -> themeColors.textSystem
        }
    }

    fun resolveEventColor(
        festivo: Festivo,
        themeColors: CustomColors,
        isForcedWorkingDay: Boolean = false
    ): Color = resolveEventColor(
        title = festivo.title,
        isBirthday = festivo.isBirthday,
        isFromHolidaySource = festivo.isFromHolidaySource,
        themeColors = themeColors,
        isForcedWorkingDay = isForcedWorkingDay
    )

    companion object {
        fun fromContext(context: Context): EventKeywordSettings {
            val r1 = SettingsManager.getEventKeyword(context, 1)
            val r2 = SettingsManager.getEventKeyword(context, 2)
            val r3 = SettingsManager.getEventKeyword(context, 3)
            val r4 = SettingsManager.getEventKeyword(context, 4)
            val r5 = SettingsManager.getEventKeyword(context, 5)
            return EventKeywordSettings(
                raw1 = r1,
                raw2 = r2,
                raw3 = r3,
                raw4 = r4,
                raw5 = r5,
                norm1 = r1.unaccent().trim().lowercase(),
                norm2 = r2.unaccent().trim().lowercase(),
                norm3 = r3.unaccent().trim().lowercase(),
                norm4 = r4.unaccent().trim().lowercase(),
                norm5 = r5.unaccent().trim().lowercase(),
                pulse1 = SettingsManager.isEventPulseEnabled(context, 1),
                pulse2 = SettingsManager.isEventPulseEnabled(context, 2),
                pulse3 = SettingsManager.isEventPulseEnabled(context, 3),
                pulse4 = SettingsManager.isEventPulseEnabled(context, 4),
                pulse5 = SettingsManager.isEventPulseEnabled(context, 5)
            )
        }
    }
}

/**
 * Extensión para resolver el color de un [Festivo] directamente.
 */
fun Festivo.resolveDisplayColor(
    eventSettings: EventKeywordSettings,
    themeColors: CustomColors,
    isForcedWorkingDay: Boolean = false
): Color = eventSettings.resolveEventColor(this, themeColors, isForcedWorkingDay)

/**
 * Helper Composable para recordar la configuración de eventos según el tema actual.
 */
@Composable
fun rememberEventKeywordSettings(): EventKeywordSettings {
    val context = LocalContext.current
    val themeColors = CalendarioTheme.colors
    return remember(themeColors) {
        EventKeywordSettings.fromContext(context)
    }
}
