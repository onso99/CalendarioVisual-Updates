package com.example.calendario

import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.provider.CalendarContract
import androidx.core.content.edit
import androidx.core.graphics.toColorInt
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import com.example.calendario.database.AppDatabase
import com.example.calendario.database.toFestivo

object AlarmUtils {

    private fun getUniqueRequestCode(eventId: Long, date: LocalDate): Int {
        return ((eventId.toInt() % 10000) * 1000) + date.dayOfYear
    }

    @SuppressLint("ScheduleExactAlarm")
    fun scheduleAlarm(context: Context, event: Festivo) {
        val offset = SettingsManager.getEventAlarmOffset(context, event.id, event.adn) ?: return
        
        val referenceDateTime = if ((event.isAllDay) || (event.startTime == null)) {
            event.date.atStartOfDay()
        } else {
            LocalDateTime.of(event.date, event.startTime)
        }.withSecond(0).withNano(0)

        val alarmDateTime = referenceDateTime.minusMinutes(offset.toLong())
        val alarmMillis = alarmDateTime.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val now = System.currentTimeMillis()

        if (alarmMillis <= now) return

        // VENTANA DE 7 DÍAS: Registramos la alarma en el sistema para que Android gestione el icono
        val sevenDaysOut = now + (7L * 24 * 60 * 60 * 1000)
        if (alarmMillis > sevenDaysOut) return

        try {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            
            // Si la alarma fue apagada previamente para esta fecha, la omitimos
            if (SettingsManager.isAlarmDismissed(context, event.id, event.date.toString())) {
                LogCollector.addLog("ALARMA: Omitida para '${event.title}' (Apagada previamente)")
                return
            }

            val requestCode = getUniqueRequestCode(event.id, event.date)

            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val channel = NotificationChannel(
                "event_alarms_v3",
                context.getString(R.string.notification_channel_events_name),
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                val audioAttributes = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM), audioAttributes)
            }
            notificationManager.createNotificationChannel(channel)

            // 1. Intent de disparo
            val receiverIntent = Intent(context, AlarmReceiver::class.java).apply {
                action = "com.example.calendario.ALARM_DISPARO_${event.id}_${event.date}"
                putExtra("event_id", event.id)
                putExtra("event_title", event.title)
                putExtra("event_date", event.date.toString())
                putExtra("event_adn", event.adn)
            }
            val receiverPendingIntent = PendingIntent.getBroadcast(
                context,
                requestCode,
                receiverIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )

            // 2. Intent de visualización (DNI absoluto para el sistema)
            val showIntent = Intent("android.intent.action.SHOW_ALARMS").apply {
                setPackage(context.packageName)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            
            val showPendingIntent = PendingIntent.getActivity(
                context,
                requestCode,
                showIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )

            val info = AlarmManager.AlarmClockInfo(alarmMillis, showPendingIntent)
            alarmManager.setAlarmClock(info, receiverPendingIntent)
            
            val timeStr = alarmDateTime.toLocalTime().toString().take(5)
            LogCollector.addLog("ALARMA: SISTEMA -> '${event.title}' ($timeStr) [Icono solicitado]")

            // 3. Programación y Publicación de Notificación Previa (Restringido estrictamente a <= 2 horas)
            val preAlarmMillis = alarmMillis - (2 * 3600 * 1000L)
            val nowMillis = System.currentTimeMillis()

            if (preAlarmMillis > nowMillis) {
                // Faltan más de 2 horas (ej. evento de mañana): Programamos AlarmManager a futuro
                val preAlarmIntent = Intent(context, AlarmReceiver::class.java).apply {
                    action = AlarmReceiver.ACTION_PRE_ALARM_NOTICE
                    putExtra("event_id", event.id)
                    putExtra("event_title", event.title)
                    putExtra("event_date", event.date.toString())
                    putExtra("event_time_str", timeStr)
                }
                val preAlarmPendingIntent = PendingIntent.getBroadcast(
                    context,
                    requestCode + 50000,
                    preAlarmIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, preAlarmMillis, preAlarmPendingIntent)
            } else if (alarmMillis > nowMillis) {
                // Estamos dentro de la ventana de las 2 horas previas a la alarma
                val notifManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                val channelId = "upcoming_alarm_channel_v8"
                val preAlarmChannel = NotificationChannel(
                    channelId,
                    context.getString(R.string.notification_channel_upcoming_name),
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    setSound(null, null)
                    enableVibration(false)
                }
                notifManager.createNotificationChannel(preAlarmChannel)

                val dismissIntent = Intent(context, AlarmReceiver::class.java).apply {
                    action = AlarmReceiver.ACTION_DISMISS_UPCOMING
                    putExtra("event_id", event.id)
                    putExtra("event_title", event.title)
                    putExtra("event_date", event.date.toString())
                }
                val dismissPendingIntent = PendingIntent.getBroadcast(
                    context,
                    ((event.id.toInt() % 10000) * 1000) + 777,
                    dismissIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )

                val contentIntent = context.packageManager.getLaunchIntentForPackage(context.packageName)?.apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    putExtra("event_id", event.id)
                }
                val contentPendingIntent = PendingIntent.getActivity(
                    context,
                    ((event.id.toInt() % 10000) * 1000) + 888,
                    contentIntent ?: Intent(),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )

                val contentTitle = if (timeStr.isNotBlank()) {
                    "${context.getString(R.string.upcoming_alarm_title)}: $timeStr"
                } else {
                    context.getString(R.string.upcoming_alarm_title)
                }

                val notification = androidx.core.app.NotificationCompat.Builder(context, channelId)
                    .setSmallIcon(R.drawable.ic_chameleon_notification)
                    .setColor("#0077C2".toColorInt())
                    .setContentTitle(contentTitle)
                    .setContentText(event.title)
                    .setContentIntent(contentPendingIntent)
                    .setPriority(androidx.core.app.NotificationCompat.PRIORITY_HIGH)
                    .setCategory(androidx.core.app.NotificationCompat.CATEGORY_ALARM)
                    .setVisibility(androidx.core.app.NotificationCompat.VISIBILITY_PUBLIC)
                    .setOngoing(true)
                    .setOnlyAlertOnce(true)
                    .addAction(0, context.getString(R.string.stop_upcoming_alarm), dismissPendingIntent)
                    .build()

                notifManager.notify(((event.id.toInt() % 10000) * 1000) + 777, notification)
            }
            
        } catch (e: Exception) {
            LogCollector.addLog("ALARMA: ERROR en ID ${event.id}: ${e.message}")
        }
    }

    @SuppressLint("ScheduleExactAlarm")
    fun scheduleSnooze(context: Context, eventId: Long, title: String) {
        try {
            val snoozeMinutes = SettingsManager.getDefaultSnoozeInterval(context)
            
            val snoozeTime = System.currentTimeMillis() + (snoozeMinutes.toLong() * 60 * 1000)
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val requestCode = ((eventId.toInt() % 10000) * 1000) + 999 // Código especial para snooze
            
            val receiverIntent = Intent(context, AlarmReceiver::class.java).apply {
                action = "com.example.calendario.ALARM_DISPARO_${eventId}_SNOOZE"
                putExtra("event_id", eventId)
                putExtra("event_title", title)
            }
            val receiverPendingIntent = PendingIntent.getBroadcast(
                context,
                requestCode,
                receiverIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )

            val showIntent = context.packageManager.getLaunchIntentForPackage(context.packageName)
            val showPendingIntent = PendingIntent.getActivity(
                context,
                requestCode,
                showIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )

            val info = AlarmManager.AlarmClockInfo(snoozeTime, showPendingIntent)
            alarmManager.setAlarmClock(info, receiverPendingIntent)
            
            LogCollector.addLog("ALARMA: Pospuesta 10 min para '$title'")
        } catch (e: Exception) {
            LogCollector.addLog("ALARMA: Error al posponer ID $eventId: ${e.message}")
        }
    }

    fun cancelAlarm(context: Context, eventId: Long, date: LocalDate? = null) {
        try {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            
            if (date != null) {
                cancelAlarmInternal(context, alarmManager, eventId, date)
            } else {
                val today = LocalDate.now()
                for (i in -1..30) {
                    cancelAlarmInternal(context, alarmManager, eventId, today.plusDays(i.toLong()))
                }
            }

            // Cancelar Snooze
            val snoozeRequestCode = (eventId.toInt() % 10000) * 1000 + 999
            val snoozeIntent = Intent(context, AlarmReceiver::class.java).apply {
                action = "com.example.calendario.ALARM_DISPARO_${eventId}_SNOOZE"
            }
            val snoozePendingIntent = PendingIntent.getBroadcast(
                context, 
                snoozeRequestCode, 
                snoozeIntent, 
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_MUTABLE
            )
            if (snoozePendingIntent != null) {
                alarmManager.cancel(snoozePendingIntent)
                snoozePendingIntent.cancel()
            }

            // Limpiar notificaciones activas en NotificationManager
            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.cancel(eventId.toInt())
            notificationManager.cancel(((eventId.toInt() % 10000) * 1000) + 777)

            // Limpiar estado de descarte
            SettingsManager.clearDismissedAlarm(context, eventId)

        } catch (_: Exception) {}
    }

    private fun cancelAlarmInternal(context: Context, alarmManager: AlarmManager, eventId: Long, date: LocalDate) {
        val requestCode = getUniqueRequestCode(eventId, date)
        
        // 1. Cancelar disparo principal
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = "com.example.calendario.ALARM_DISPARO_${eventId}_$date"
        }
        val pendingIntent = PendingIntent.getBroadcast(context, requestCode, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        alarmManager.cancel(pendingIntent)
        pendingIntent.cancel()

        // 2. Cancelar aviso previo de 2h antes
        val preAlarmIntent = Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_PRE_ALARM_NOTICE
        }
        val preAlarmPendingIntent = PendingIntent.getBroadcast(context, requestCode + 50000, preAlarmIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        alarmManager.cancel(preAlarmPendingIntent)
        preAlarmPendingIntent.cancel()
    }

    private fun isEventInSystemCalendar(context: Context, eventId: Long): Boolean {
        return eventId > 0 && try {
            val uri = ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, eventId)
            context.contentResolver.query(uri, arrayOf(CalendarContract.Events._ID), null, null, null)?.use { cursor ->
                cursor.moveToFirst()
            } == true
        } catch (_: Exception) {
            false
        }
    }

    fun rescheduleAllAlarms(context: Context, providedEvents: List<Festivo>? = null): Int {
        val allEvents = providedEvents ?: run {
            val database = AppDatabase.getDatabase(context)
            database.calendarDao().getAllEventsSync().map { it.toFestivo() }
        }
        
        // SALVAGUARDA (v3.1.34): Si la lista está vacía, no limpiamos nada para evitar borrados accidentales 
        // durante cargas intermedias o fallos de permisos.
        if (allEvents.isEmpty()) {
            LogCollector.addLog("ALARMA: Lista vacía. Abortando limpieza por seguridad.")
            return 0
        }

        // LIMPIEZA DE RESIDUOS LEGACY (v3.10.03.29)
        SettingsManager.cleanupLegacySeriesAlarmKeys(context)
        
        val prefs = SettingsManager.getPrefs(context, AppConstants.ALARM_PREFS_NAME)
        val now = LocalDateTime.now()
        val sevenDaysOutDate = now.toLocalDate().plusDays(8) // Ventana máxima de 7 días (+1 de margen de seguridad)
        var purgedCount = 0

        // Agrupamos previamente los eventos por ID: O(1) en búsquedas en vez de allEvents.filter O(N*M)
        val eventsById = allEvents.groupBy { it.id }

        // 1. LIMPIEZA DE HISTORIAL Y AUTO-APAGADO
        LogCollector.addLog("ALARMA: Sincronizando ventana...")
        prefs.edit(commit = true) {
            val keysInPrefs = prefs.all.keys.toList()
            keysInPrefs.forEach { eventIdStr ->
                val eventId = eventIdStr.toLongOrNull() ?: return@forEach
                val eventInstances = eventsById[eventId] ?: emptyList()
                
                if (eventInstances.isEmpty()) {
                    // Verificar si el evento aún existe en el calendario del sistema antes de purgar la alarma
                    val existsInSystem = isEventInSystemCalendar(context, eventId)
                    if (!existsInSystem) {
                        cancelAlarm(context, eventId)
                        remove(eventIdStr)
                        purgedCount++
                    }
                } else {
                    // El evento existe: Verificamos si el bloque completo ya ha pasado
                    val lastInstance = eventInstances.maxByOrNull { it.date }
                    if (lastInstance != null && lastInstance.rrule == null) {
                        val offset = SettingsManager.getEventAlarmOffset(context, eventId) ?: 20
                        val referenceDateTime = if (lastInstance.isAllDay || lastInstance.startTime == null) {
                            lastInstance.date.atStartOfDay()
                        } else {
                            LocalDateTime.of(lastInstance.date, lastInstance.startTime)
                        }
                        val alarmDateTime = referenceDateTime.minusMinutes(offset.toLong())
                        
                        // REGLA DE ORO (v3.1.34): Solo auto-apagamos si TODO el bloque ha quedado en el pasado
                        if (alarmDateTime.isBefore(now)) {
                            remove(eventIdStr)
                            LogCollector.addLog("ALARMA: Auto-apagado tras fin de evento $eventId")
                        }
                    }
                }
            }
        }

        // 2. SINCRONIZACIÓN DE VENTANA (7 DÍAS para lógica, 2h para Icono)
        // Optimización: evaluamos offsets solo en la ventana activa [hoy..hoy+7 días]
        // evitando leer SharedPreferences para cientos de eventos del pasado o del futuro lejano.
        LogCollector.addLog("ALARMA: Sincronizando ventana...")
        var count = 0
        allEvents.forEach { event ->
            if (event.date >= now.toLocalDate() && event.date <= sevenDaysOutDate) {
                if (SettingsManager.getEventAlarmOffset(context, event.id, event.adn) != null) {
                    val referenceDateTime = if (event.isAllDay || event.startTime == null) {
                        event.date.atStartOfDay()
                    } else {
                        LocalDateTime.of(event.date, event.startTime)
                    }
                    
                    // Solo programamos si es futuro (scheduleAlarm actualizará los temporizadores sin parpadear la notificación)
                    if (referenceDateTime.isAfter(now)) {
                        scheduleAlarm(context, event)
                        count++
                    }
                } else {
                    cancelAlarm(context, event.id, event.date)
                }
            }
        }
        LogCollector.addLog("ALARMA: Fin sincronización ($count activas)")
        return purgedCount
    }

    fun getAlarmDateTime(context: Context, event: Festivo): LocalDateTime? {
        val offset = SettingsManager.getEventAlarmOffset(context, event.id, event.adn) ?: return null
        val referenceDateTime = if (event.isAllDay || event.startTime == null) {
            event.date.atStartOfDay()
        } else {
            LocalDateTime.of(event.date, event.startTime)
        }.withSecond(0).withNano(0)
        return referenceDateTime.minusMinutes(offset.toLong())
    }

    /**
     * Determina si se debe mostrar el icono de campana.
     * Criterio: Switch ON Y (Es futuro O es serie recurrente que aún no ha pasado en el día)
     */
    fun shouldShowAlarmIcon(context: Context, event: Festivo): Boolean {
        if (event.isLongPeriod) return true
        val alarmDateTime = getAlarmDateTime(context, event) ?: return false
        return alarmDateTime.isAfter(LocalDateTime.now())
    }

    fun getAlarmTimeString(context: Context, event: Festivo): String? {
        val alarmDateTime = getAlarmDateTime(context, event) ?: return null
        return alarmDateTime.toLocalTime().format(AppFormats.TimeShort)
    }

    fun isAlarmPassedOrDismissed(context: Context, event: Festivo): Boolean {
        val isDismissed = SettingsManager.isAlarmDismissed(context, event.id, event.date.toString())
        if (isDismissed) return true
        val alarmDateTime = getAlarmDateTime(context, event) ?: return false
        return !alarmDateTime.isAfter(LocalDateTime.now())
    }
}
