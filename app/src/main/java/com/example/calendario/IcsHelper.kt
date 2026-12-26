package com.example.calendario

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.core.content.FileProvider
import java.io.BufferedReader
import java.io.File
import java.io.FileOutputStream
import java.io.InputStreamReader
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

object IcsHelper {

    /**
     * Genera un archivo .ics para uno o varios eventos y abre el selector de compartir.
     */
    fun shareEvents(
        context: Context,
        events: Collection<Festivo>,
        shareMultipleMessage: String? = null,
        calendarEventsSubject: String? = null,
        shareEventTitle: String? = null
    ) {
        if (events.isEmpty()) return
        try {
            val icsContent = generateMultipleIcsContent(events)
            val fileName = if (events.size == 1) "evento.ics" else "eventos_calendario.ics"
            val file = File(context.cacheDir, fileName)
            
            FileOutputStream(file).use { 
                it.write(icsContent.toByteArray()) 
            }

            val contentUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )

            val shareMessage = if (events.size == 1) {
                val event = events.first()
                context.getString(
                    R.string.ics_share_event_text,
                    event.title,
                    event.date.format(
                        DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL)
                            .withLocale(context.resources.configuration.locales[0])
                    )
                )
            } else {
                shareMultipleMessage ?: context.getString(R.string.events_of_calendar)
            }

            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/calendar"
                putExtra(Intent.EXTRA_STREAM, contentUri)
                putExtra(Intent.EXTRA_TEXT, shareMessage)
                val subject = if (events.size == 1) events.first().title else calendarEventsSubject ?: context.getString(R.string.calendar_default_subject)
                putExtra(Intent.EXTRA_SUBJECT, subject)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }

            val chooserTitle = shareEventTitle ?: context.getString(R.string.share_theme_action)
            context.startActivity(Intent.createChooser(shareIntent, chooserTitle))

        } catch (e: Exception) {
            Log.e("IcsHelper", "Error compartiendo eventos: ${e.message}")
        }
    }

    /**
     * Versión para un solo evento (mantiene compatibilidad)
     */
    fun shareEvent(context: Context, event: Festivo) {
        shareEvents(context, listOf(event))
    }

    /**
     * Lee un archivo .ics de una URI y lo convierte en un objeto Festivo provisional.
     */
    fun parseIcs(context: Context, uri: Uri): Festivo? {
        try {
            val inputStream = context.contentResolver.openInputStream(uri) ?: return null
            val reader = BufferedReader(InputStreamReader(inputStream))
            
            var title = ""
            var description: String? = null
            var startDate: LocalDate? = null
            var startTime: LocalTime? = null
            var endTime: LocalTime? = null
            var isAllDay = false
            var rrule: String? = null

            val dateFormatter = AppFormats.IcsDate
            val dateTimeFormatter = AppFormats.IcsDateTime

            reader.forEachLine { line ->
                val parts = line.split(":", limit = 2)
                if (parts.size < 2) return@forEachLine
                
                val key = parts[0]
                val value = unescapeIcs(parts[1])

                when {
                    key.startsWith("SUMMARY") -> title = value
                    key.startsWith("DESCRIPTION") -> description = value
                    key.startsWith("RRULE") -> rrule = value
                    key.startsWith("DTSTART") -> {
                        if (key.contains("VALUE=DATE")) {
                            isAllDay = true
                            startDate = LocalDate.parse(value, dateFormatter)
                        } else {
                            val dt = try { 
                                LocalDateTime.parse(value.take(15), dateTimeFormatter) 
                            } catch (_: Exception) {
                                // Fallback para formatos sin segundos
                                LocalDateTime.parse(value.take(13) + "00", DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmm'00'"))
                            }
                            startDate = dt.toLocalDate()
                            startTime = dt.toLocalTime()
                        }
                    }
                    key.startsWith("DTEND") -> {
                        if (!key.contains("VALUE=DATE")) {
                            val dt = try {
                                LocalDateTime.parse(value.take(15), dateTimeFormatter)
                            } catch (_: Exception) {
                                LocalDateTime.parse(value.take(13) + "00", DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmm'00'"))
                            }
                            endTime = dt.toLocalTime()
                        }
                    }
                }
            }
            
            return if (startDate != null && title.isNotBlank()) {
                Festivo(
                    id = 0L,
                    title = title,
                    description = description,
                    date = startDate,
                    startTime = startTime,
                    endTime = endTime,
                    isAllDay = isAllDay,
                    calendarId = 0L,
                    isFromHolidaySource = false,
                    rrule = rrule
                )
            } else null

        } catch (e: Exception) {
            Log.e("IcsHelper", "Error parseando ICS: ${e.message}")
            return null
        }
    }

    private fun generateMultipleIcsContent(events: Collection<Festivo>): String {
        val sb = StringBuilder()
        sb.append("BEGIN:VCALENDAR\n")
        sb.append("VERSION:2.0\n")
        sb.append("PRODID:-//Calendario//ES\n")
        sb.append("CALSCALE:GREGORIAN\n")
        
        events.forEach { event ->
            sb.append("BEGIN:VEVENT\n")
            sb.append("SUMMARY:${escapeIcs(event.title)}\n")
            if (!event.description.isNullOrBlank()) {
                sb.append("DESCRIPTION:${escapeIcs(event.description)}\n")
            }

            val dateFormatter = AppFormats.IcsDate
            val dateTimeFormatter = AppFormats.IcsDateTime

            if (event.isAllDay) {
                sb.append("DTSTART;VALUE=DATE:${event.date.format(dateFormatter)}\n")
                sb.append("DTEND;VALUE=DATE:${event.date.plusDays(1).format(dateFormatter)}\n")
            } else {
                val startTime = event.startTime ?: LocalTime.MIDNIGHT
                val endTime = event.endTime ?: startTime.plusHours(1)
                val startDateTime = event.date.atTime(startTime)
                val endDateTime = event.date.atTime(endTime)
                sb.append("DTSTART:${startDateTime.format(dateTimeFormatter)}\n")
                sb.append("DTEND:${endDateTime.format(dateTimeFormatter)}\n")
            }

            if (!event.rrule.isNullOrBlank()) {
                sb.append("RRULE:${event.rrule}\n")
            }
            sb.append("END:VEVENT\n")
        }
        
        sb.append("END:VCALENDAR")
        return sb.toString()
    }

    private fun escapeIcs(text: String): String {
        return text.replace("\\", "\\\\")
            .replace(";", "\\;")
            .replace(",", "\\,")
            .replace("\n", "\\n")
    }

    private fun unescapeIcs(text: String): String {
        return text.replace("\\n", "\n")
            .replace("\\,", ",")
            .replace("\\;", ";")
            .replace("\\\\", "\\")
    }
}
