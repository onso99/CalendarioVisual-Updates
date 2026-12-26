package com.example.calendario

import android.content.ContentProviderOperation
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.OperationApplicationException
import android.provider.CalendarContract
import android.widget.Toast
import com.example.calendario.database.AppDatabase
import java.text.Normalizer
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.TimeZone

fun createEvent(
    context: Context,
    title: String,
    calendarId: Long?,
    startDate: LocalDateTime,
    endDate: LocalDateTime,
    isAllDay: Boolean,
    repetitionRule: RepetitionRule,
    repeatUntil: LocalDate? = null,
    repeatCount: Int? = null,
    customColor: Int? = null,
    isLongPeriod: Boolean = false,
    selectedDays: Set<java.time.DayOfWeek> = emptySet(),
    description: String? = null,
    showToast: Boolean = true
): Long? {
    if (calendarId == null) {
        if (showToast) context.showToast(R.string.no_calendar_selected_error, Toast.LENGTH_LONG)
        return null
    }
    if (title.isBlank()) {
        if (showToast) context.showToast(R.string.title_empty_error)
        return null
    }

    return try {
        val operations = ArrayList<ContentProviderOperation>()
        val values = createEventValues(startDate, endDate, isAllDay, title, calendarId, repetitionRule, repeatUntil, repeatCount, customColor, isLongPeriod, selectedDays, description)
        
        val eventInsertOperation = ContentProviderOperation.newInsert(CalendarContract.Events.CONTENT_URI).withValues(values)
        operations.add(eventInsertOperation.build())

        if (isAllDay) {
            operations.add(ContentProviderOperation.newInsert(CalendarContract.Reminders.CONTENT_URI)
                .withValueBackReference(CalendarContract.Reminders.EVENT_ID, 0)
                .withValue(CalendarContract.Reminders.MINUTES, 15 * 60) // 9 AM the day before (15 hours)
                .withValue(CalendarContract.Reminders.METHOD, CalendarContract.Reminders.METHOD_DEFAULT)
                .build())
        }

        val results = context.contentResolver.applyBatch(CalendarContract.AUTHORITY, operations)

        if (results.isNotEmpty() && results[0].uri != null) {
            val eventId = ContentUris.parseId(results[0].uri!!)
            if (customColor != null) {
                val adn = Festivo.generateAdn(startDate.toLocalDate(), title, if (isAllDay) null else startDate.toLocalTime())
                SettingsManager.savePeriodColor(context, eventId, customColor, adn)
            }
            if (showToast) context.showToast(R.string.event_saved_successfully)
            eventId
        } else {
            if (showToast) context.showToast(R.string.error_saving_event, Toast.LENGTH_LONG)
            null
        }
    } catch (_: SecurityException) {
        if (showToast) context.showToast(R.string.permission_denied_calendar, Toast.LENGTH_LONG)
        null
    } catch (e: Exception) {
        if (showToast) context.showToast(context.getString(R.string.unexpected_error_create, e.message), Toast.LENGTH_LONG)
        null
    }
}

fun updateEvent(
    context: Context,
    eventId: Long,
    title: String,
    calendarId: Long?,
    startDate: LocalDateTime,
    endDate: LocalDateTime,
    isAllDay: Boolean,
    repetitionRule: RepetitionRule,
    repeatUntil: LocalDate? = null,
    repeatCount: Int? = null,
    customColor: Int? = null,
    isLongPeriod: Boolean = false,
    selectedDays: Set<java.time.DayOfWeek> = emptySet(),
    description: String? = null,
    previousIsAllDay: Boolean? = null
): Long? {
     if (calendarId == null) {
        context.showToast(R.string.no_calendar_selected_error, Toast.LENGTH_LONG)
        return null
    }
    if (title.isBlank()) {
        context.showToast(R.string.title_empty_error)
        return null
    }

    return try {
        SettingsManager.clearDismissedAlarm(context, eventId)
        val operations = ArrayList<ContentProviderOperation>()
        val values = createEventValues(startDate, endDate, isAllDay, title, calendarId, repetitionRule, repeatUntil, repeatCount, customColor, isLongPeriod, selectedDays, description)
        val updateUri = ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, eventId)
        operations.add(
            ContentProviderOperation.newUpdate(updateUri)
                .withValues(values)
                .withExpectedCount(1)
                .build()
        )

        val preserveAllDayReminder = previousIsAllDay == true && isAllDay
        if (!preserveAllDayReminder) {
            val reminderSelection = "${CalendarContract.Reminders.EVENT_ID} = ?"
            val reminderArgs = arrayOf(eventId.toString())
            operations.add(
                ContentProviderOperation.newDelete(CalendarContract.Reminders.CONTENT_URI)
                    .withSelection(reminderSelection, reminderArgs)
                    .build()
            )

            if (isAllDay) {
                operations.add(
                    ContentProviderOperation.newInsert(CalendarContract.Reminders.CONTENT_URI)
                        .withValue(CalendarContract.Reminders.EVENT_ID, eventId)
                        .withValue(CalendarContract.Reminders.MINUTES, 15 * 60)
                        .withValue(CalendarContract.Reminders.METHOD, CalendarContract.Reminders.METHOD_DEFAULT)
                        .build()
                )
            }
        }

        val reminderOperationDescription = when {
            preserveAllDayReminder -> "preserve reminder"
            isAllDay -> "replace reminder"
            else -> "remove reminders"
        }
        LogCollector.addLog(
            "EVENT UPDATE id=$eventId calendar=$calendarId allDay=$isAllDay start=$startDate end=$endDate ops=${operations.size} reminder=$reminderOperationDescription"
        )
        context.contentResolver.applyBatch(CalendarContract.AUTHORITY, operations)
        
        if (customColor != null) {
            val adn = Festivo.generateAdn(startDate.toLocalDate(), title, if (isAllDay) null else startDate.toLocalTime())
            SettingsManager.savePeriodColor(context, eventId, customColor, adn)
        }

        // Forzar actualización del widget para asegurar sincronización en dispositivos como Xiaomi
        WidgetStateManager.refreshWithCurrentEvents(context)
        
        context.showToast(R.string.event_updated_successfully)
        eventId

    } catch (e: OperationApplicationException) {
        val eventStillExists = try {
            context.contentResolver.query(
                ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, eventId),
                arrayOf(CalendarContract.Events._ID),
                null,
                null,
                null
            )?.use { it.moveToFirst() } == true
        } catch (_: Exception) {
            false
        }

        if (!eventStillExists) {
            LogCollector.addLog("EVENT UPDATE id=$eventId missing; recreating")
            val recreatedId = createEvent(
                context = context,
                title = title,
                calendarId = calendarId,
                startDate = startDate,
                endDate = endDate,
                isAllDay = isAllDay,
                repetitionRule = repetitionRule,
                repeatUntil = repeatUntil,
                repeatCount = repeatCount,
                customColor = customColor,
                isLongPeriod = isLongPeriod,
                selectedDays = selectedDays,
                description = description,
                showToast = false
            )
            if (recreatedId != null) {
                LogCollector.addLog("EVENT UPDATE recovered old=$eventId new=$recreatedId")
                context.showToast(R.string.event_updated_successfully)
                return recreatedId
            }
        }

        LogCollector.addLog("EVENT UPDATE ERROR id=$eventId [OperationApplicationException]: ${e.message}")
        context.showToast(context.getString(R.string.unexpected_error_update, e.message), Toast.LENGTH_LONG)
        null
    } catch (e: SecurityException) {
        LogCollector.addLog("EVENT UPDATE PERMISSION ERROR id=$eventId: ${e.message}")
        context.showToast(R.string.permission_denied_calendar, Toast.LENGTH_LONG)
        null
    } catch (e: Exception) {
        LogCollector.addLog("EVENT UPDATE ERROR id=$eventId [${e.javaClass.simpleName}]: ${e.message}")
        context.showToast(context.getString(R.string.unexpected_error_update, e.message), Toast.LENGTH_LONG)
        null
    }
}

fun updateSingleEventInSeries(
    context: Context,
    originalEvent: Festivo,
    title: String,
    startDate: LocalDateTime,
    endDate: LocalDateTime,
    isAllDay: Boolean
): Long? {
    return try {
        SettingsManager.clearDismissedAlarm(context, originalEvent.id)
        val originalInstanceStartTime = if (originalEvent.isAllDay) {
            originalEvent.date.atStartOfDay(ZoneId.of("UTC")).toInstant().toEpochMilli()
        } else {
            originalEvent.date.atTime(originalEvent.startTime).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        }

        val values = createEventValues(startDate, endDate, isAllDay, title, originalEvent.calendarId, RepetitionRule.NONE, isLongPeriod = originalEvent.isLongPeriod).apply {
            put(CalendarContract.Events.ORIGINAL_ID, originalEvent.id)
            put(CalendarContract.Events.ORIGINAL_INSTANCE_TIME, originalInstanceStartTime)
        }

        val uri = context.contentResolver.insert(CalendarContract.Events.CONTENT_URI, values)
        
        if (uri != null) {
            // Marcar la instancia antigua como borrada en Room para evitar duplicados en el historial
            try {
                val database = AppDatabase.getDatabase(context)
                kotlinx.coroutines.runBlocking {
                    database.calendarDao().markEventAsDeletedByAdn(originalEvent.adn, System.currentTimeMillis())
                }
            } catch (_: Exception) {}

            // Forzar actualización del widget para asegurar sincronización en dispositivos como Xiaomi
            WidgetStateManager.refreshWithCurrentEvents(context)
            
            context.showToast(R.string.event_updated_successfully)
            ContentUris.parseId(uri)
        } else {
            context.showToast(R.string.error_saving_event, Toast.LENGTH_LONG)
            null
        }
    } catch (_: SecurityException) {
        context.showToast(R.string.permission_denied_calendar, Toast.LENGTH_LONG)
        null
    } catch (e: Exception) {
        context.showToast(context.getString(R.string.unexpected_error_update, e.message), Toast.LENGTH_LONG)
        null
    }
}

fun deleteEvent(context: Context, event: Festivo) {
    val eventId = event.id
    val eventTitle = event.title
    val eventDate = event.date
    
    try {
        val exceptionIds = mutableListOf<Long>()
        // 1. Consultar y borrar eventos de excepción/modificados de esta serie (ORIGINAL_ID = eventId)
        try {
            val exceptionSelection = "${CalendarContract.Events.ORIGINAL_ID} = ?"
            val exceptionArgs = arrayOf(eventId.toString())
            val projection = arrayOf(CalendarContract.Events._ID)
            context.contentResolver.query(
                CalendarContract.Events.CONTENT_URI,
                projection,
                exceptionSelection,
                exceptionArgs,
                null
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(CalendarContract.Events._ID)
                while (cursor.moveToNext()) {
                    val exceptionId = cursor.getLong(idCol)
                    exceptionIds.add(exceptionId)
                    val exceptionUri = ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, exceptionId)
                    context.contentResolver.delete(exceptionUri, null, null)
                }
            }
        } catch (_: Exception) {}

        // 2. Borrar el evento maestro de la serie
        val deleteUri = ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, eventId)
        val rows = context.contentResolver.delete(deleteUri, null, null)

        if (rows > 0 || eventId > 0) {
            // Registrar borrado para sincronización futura y limpieza en Room
            SettingsManager.markEventAsDeleted(context, eventId)
            exceptionIds.forEach { SettingsManager.markEventAsDeleted(context, it) }
            
            removeSeriesFromHistory(context, eventId, exceptionIds)

            WidgetStateManager.refreshWithCurrentEvents(context)
            
            AlarmUtils.cancelAlarm(context, eventId)
            SettingsManager.saveEventAlarmOffset(context, eventId, null)
            SettingsManager.savePeriodColor(context, eventId, null)

            val dateStr = eventDate.format(AppFormats.dateAbbr(context.resources.configuration.locales[0]))
            val displayTitle = if (eventTitle.length > 60) eventTitle.take(57) + "..." else eventTitle
            val message = context.getString(R.string.event_deleted_message, dateStr, displayTitle)
            context.showToast(message)
        } else {
            context.showToast(R.string.error_deleting_event)
        }
    } catch (_: SecurityException) {
        context.showToast(R.string.permission_denied_calendar, Toast.LENGTH_LONG)
    } catch (e: Exception) {
        context.showToast(context.getString(R.string.unexpected_error_delete, e.message), Toast.LENGTH_LONG)
    }
}

private fun createEventValues(
    startDate: LocalDateTime,
    endDate: LocalDateTime,
    isAllDay: Boolean,
    title: String,
    calendarId: Long,
    repetitionRule: RepetitionRule,
    repeatUntil: LocalDate? = null,
    repeatCount: Int? = null,
    customColor: Int? = null,
    isLongPeriod: Boolean = false,
    selectedDays: Set<java.time.DayOfWeek> = emptySet(),
    description: String? = null
): ContentValues {
    val timezone = if (isAllDay) TimeZone.getTimeZone("UTC").id else TimeZone.getDefault().id
    val startMillis = if (isAllDay) {
        startDate.toLocalDate().atStartOfDay(ZoneId.of(timezone)).toInstant().toEpochMilli()
    } else {
        startDate.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    }
    
    return ContentValues().apply {
        val limitedTitle = title.take(120)
        put(CalendarContract.Events.DTSTART, startMillis)
        put(CalendarContract.Events.TITLE, limitedTitle)
        put(CalendarContract.Events.CALENDAR_ID, calendarId)
        put(CalendarContract.Events.ALL_DAY, if (isAllDay) 1 else 0)
        put(CalendarContract.Events.EVENT_TIMEZONE, timezone)
        put(CalendarContract.Events.EVENT_LOCATION, "") // Limpiar ubicación para estandarizar (v3.2.06)
        
        if (!description.isNullOrBlank()) {
            put(CalendarContract.Events.DESCRIPTION, description)
        } else {
            putNull(CalendarContract.Events.DESCRIPTION)
        }

        if (customColor != null) {
            put(CalendarContract.Events.EVENT_COLOR, customColor)
        }

        if (repetitionRule == RepetitionRule.NONE) {
            val endMillis = if (isAllDay) {
                // BLINDAJE "UN DÍA": Si no es periodo largo, forzamos duración de 24h
                val finalEndDate = if (!isLongPeriod) startDate.toLocalDate() else endDate.toLocalDate()
                finalEndDate.plusDays(1).atStartOfDay(ZoneId.of(timezone)).toInstant().toEpochMilli()
            } else {
                endDate.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
            }
            put(CalendarContract.Events.DTEND, endMillis)
            putNull(CalendarContract.Events.RRULE)
            putNull(CalendarContract.Events.DURATION)
        } else {
            if (isAllDay) {
                val durationInDays = java.time.Duration.between(startDate.toLocalDate().atStartOfDay(), endDate.toLocalDate().atStartOfDay()).toDays()
                // CORRECCIÓN DURACIÓN: Sumamos 1 día para incluir el día de fin en la repetición
                val finalDurationDays = if (durationInDays < 0) 1L else durationInDays + 1
                put(CalendarContract.Events.DURATION, "P${finalDurationDays}D")
            } else {
                val durationInSeconds = java.time.Duration.between(startDate, endDate).seconds
                put(CalendarContract.Events.DURATION, "PT${durationInSeconds}S")
            }
            
            var rruleStr = repetitionRule.rrule ?: ""
            if (repetitionRule == RepetitionRule.WEEKLY && selectedDays.isNotEmpty()) {
                val byDay = selectedDays.joinToString(",") { 
                    when(it) {
                        java.time.DayOfWeek.MONDAY -> "MO"
                        java.time.DayOfWeek.TUESDAY -> "TU"
                        java.time.DayOfWeek.WEDNESDAY -> "WE"
                        java.time.DayOfWeek.THURSDAY -> "TH"
                        java.time.DayOfWeek.FRIDAY -> "FR"
                        java.time.DayOfWeek.SATURDAY -> "SA"
                        java.time.DayOfWeek.SUNDAY -> "SU"
                    }
                }
                rruleStr += ";BYDAY=$byDay"
            }

            val finalRrule = if (repeatUntil != null) {
                val untilStr = repeatUntil.format(AppFormats.IcsDateTime)
                "$rruleStr;UNTIL=$untilStr"
            } else if (repeatCount != null && repeatCount > 0) {
                "$rruleStr;COUNT=$repeatCount"
            } else {
                rruleStr
            }
            put(CalendarContract.Events.RRULE, finalRrule)
            putNull(CalendarContract.Events.DTEND)
        }
    }
}

fun findBestCalendarCandidate(context: Context, calendars: List<CalendarInfo>): CalendarInfo? {
    if (calendars.isEmpty()) return null
    val signedInEmail = SettingsManager.getGoogleAccountEmail(context)?.lowercase()

    return calendars
        .filter { it.canModify } // Solo consideramos calendarios donde se pueda escribir
        .maxByOrNull { calendar ->
            var score = 0
            val name = calendar.accountName.lowercase()
            val owner = calendar.ownerAccount.lowercase()
            
            // PRIORIDAD MÁXIMA: Coincide exactamente con el email de la cuenta de Google vinculada
            if (!signedInEmail.isNullOrBlank() && (name == signedInEmail || owner == signedInEmail)) {
                score += 50
            } else if (name.contains("@gmail.com") || name.contains("@google.com") || name.contains("com.google")) {
                score += 10
            }
            
            // PRIORIDAD 2: Es el calendario principal de la cuenta
            if (calendar.isPrimary) {
                score += 5
            }
            
            score
        }
}

private val REGEX_UNACCENT = "\\p{InCombiningDiacriticalMarks}+".toRegex()
fun CharSequence.unaccent(): String {
    val temp = Normalizer.normalize(this, Normalizer.Form.NFD)
    return REGEX_UNACCENT.replace(temp, "")
}
