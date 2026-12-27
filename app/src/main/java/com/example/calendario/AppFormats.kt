package com.example.calendario

import android.text.format.DateFormat
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Centralización de formatos de fecha y hora para asegurar consistencia
 * en toda la aplicación (Fase 4 - Optimización v3.1.34)
 */
object AppFormats {
    // Patrones estándar
    val TimeShort: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")
    val TimeWithSeconds: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm:ss")

    private fun localizedFormatter(locale: Locale, skeleton: String): DateTimeFormatter =
        DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, skeleton), locale)

    fun dateFull(locale: Locale): DateTimeFormatter = localizedFormatter(locale, "yyyyMMdd")
    fun dateAbbr(locale: Locale): DateTimeFormatter = localizedFormatter(locale, "yyMMdd")
    fun dateDayMonth(locale: Locale): DateTimeFormatter = localizedFormatter(locale, "Md")
    fun dateDayMonthPadded(locale: Locale): DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM", locale)

    // Formatos combinados
    fun dateTimeWithMinutes(locale: Locale): DateTimeFormatter = localizedFormatter(locale, "yMMMdjm")
    fun dateTimeShort(locale: Locale): DateTimeFormatter = localizedFormatter(locale, "yyMdjm")

    // Formatos con nombre de día/mes
    fun dayDateAbbr(locale: Locale): DateTimeFormatter = localizedFormatter(locale, "EEEyMMMd")
    fun monthYear(locale: Locale): DateTimeFormatter = localizedFormatter(locale, "yMMMM")
    fun monthYearAbbr(locale: Locale): DateTimeFormatter = localizedFormatter(locale, "yMMM")

    // Formatos técnicos para ICS/Exportación
    val IcsDateTime: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'")
    val IcsDate: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyyMMdd")
}
