@file:Suppress("DEPRECATION")

package com.example.calendario

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.edit
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

/**
 * Gestor Centralizado de Ajustes y Preferencias (Fase 4 - Optimización v3.1.34)
 * Encapsula todo el acceso a SharedPreferences para evitar inconsistencias.
 */
object SettingsManager {

    fun getPrefs(context: Context, name: String): SharedPreferences =
        context.getSharedPreferences(name, Context.MODE_PRIVATE)

    // --- 1. AJUSTES GENERALES (App Preferences) ---
    private fun appPrefs(context: Context) = getPrefs(context, AppConstants.APP_SETTINGS_PREFS_NAME)

    private const val KEY_WALLET_PINNED_TO_TOOLBAR = "wallet_pinned_to_toolbar"

    fun isWalletPinnedToToolbar(context: Context): Boolean =
        getSafeBoolean(appPrefs(context), KEY_WALLET_PINNED_TO_TOOLBAR, true)

    fun setWalletPinnedToToolbar(context: Context, pinned: Boolean) =
        appPrefs(context).edit { putBoolean(KEY_WALLET_PINNED_TO_TOOLBAR, pinned) }

    const val KEY_OUT_OF_MONTH_OPACITY_STEP = "out_of_month_opacity_step"

    fun getOutOfMonthOpacityStep(context: Context): Int =
        appPrefs(context).getInt(KEY_OUT_OF_MONTH_OPACITY_STEP, 1)

    fun saveOutOfMonthOpacityStep(context: Context, step: Int) =
        appPrefs(context).edit { putInt(KEY_OUT_OF_MONTH_OPACITY_STEP, step) }

    private val EVENT_KEYWORD_KEYS = arrayOf(
        AppConstants.KEY_EVENT_1_KEYWORD,
        AppConstants.KEY_EVENT_2_KEYWORD,
        AppConstants.KEY_EVENT_3_KEYWORD,
        AppConstants.KEY_EVENT_4_KEYWORD,
        AppConstants.KEY_EVENT_5_KEYWORD
    )

    private val EVENT_PULSE_KEYS = arrayOf(
        AppConstants.KEY_EVENT_1_PULSE,
        AppConstants.KEY_EVENT_2_PULSE,
        AppConstants.KEY_EVENT_3_PULSE,
        AppConstants.KEY_EVENT_4_PULSE,
        AppConstants.KEY_EVENT_5_PULSE
    )

    fun getEventKeyword(context: Context, index: Int): String {
        val key = EVENT_KEYWORD_KEYS.getOrNull(index - 1) ?: return ""
        return appPrefs(context).getString(key, "") ?: ""
    }

    fun saveEventKeyword(context: Context, index: Int, keyword: String) {
        val key = EVENT_KEYWORD_KEYS.getOrNull(index - 1) ?: return
        appPrefs(context).edit { putString(key, keyword.trim()) }
    }

    fun isEventPulseEnabled(context: Context, index: Int): Boolean {
        val key = EVENT_PULSE_KEYS.getOrNull(index - 1) ?: return false
        return appPrefs(context).getBoolean(key, false)
    }

    fun saveEventPulseEnabled(context: Context, index: Int, enabled: Boolean) {
        val key = EVENT_PULSE_KEYS.getOrNull(index - 1) ?: return
        appPrefs(context).edit { putBoolean(key, enabled) }
    }

    fun getThemeSetting(context: Context): ThemeSetting {
        val name = appPrefs(context).getString(AppConstants.KEY_THEME_SETTING, ThemeSetting.SYSTEM.name)
        return try { ThemeSetting.valueOf(name!!) } catch (_: Exception) { ThemeSetting.SYSTEM }
    }

    fun getStartOfWeek(context: Context): StartOfWeekOption {
        val key = appPrefs(context).getString(AppConstants.KEY_START_OF_WEEK, StartOfWeekOption.SYSTEM.key)
        return StartOfWeekOption.fromKey(key!!)
    }

    fun isWeekNumberVisible(context: Context): Boolean =
        getSafeBoolean(appPrefs(context), AppConstants.KEY_SHOW_WEEK_NUMBER_IN_YEAR_VIEW, false)

    fun getMonthlyEffectType(context: Context): String =
        appPrefs(context).getString(AppConstants.KEY_MONTHLY_CALENDAR_EFFECT_TYPE, "gradient") ?: "gradient"

    fun getFavoriteCalendarId(context: Context): Long? {
        val id = appPrefs(context).getLong(AppConstants.KEY_FAVORITE_CALENDAR_ID, -1L)
        return if (id == -1L) null else id
    }

    fun getAllAppPrefs(context: Context): Map<String, *> = appPrefs(context).all
    fun getAllWidgetPrefs(context: Context): Map<String, *> = widgetPrefs(context).all
    fun getAllHolidayPrefs(context: Context): Map<String, *> = holidayPrefs(context).all
    fun getAllCalendarPrefs(context: Context): Map<String, *> = calendarPrefs(context).all
    fun getAllAlarmPrefs(context: Context): Map<String, *> = alarmPrefs(context).all

    fun saveFavoriteCalendarId(context: Context, id: Long) =
        appPrefs(context).edit { putLong(AppConstants.KEY_FAVORITE_CALENDAR_ID, id) }

    fun removeFavoriteCalendarId(context: Context) =
        appPrefs(context).edit { remove(AppConstants.KEY_FAVORITE_CALENDAR_ID) }

    fun isLoggingEnabled(context: Context): Boolean =
        appPrefs(context).getBoolean(AppConstants.KEY_LOGGING_ENABLED, false)

    @Suppress("DEPRECATION")
    fun getGoogleAccountEmail(context: Context): String? {
        val account = GoogleSignIn.getLastSignedInAccount(context)
        if (!account?.email.isNullOrBlank()) {
            return account.email
        }
        return appPrefs(context).getString("google_account_email", null)
    }

    fun saveGoogleAccountEmail(context: Context, email: String?) =
        appPrefs(context).edit { putString("google_account_email", email) }

    @Suppress("DEPRECATION")
    fun getGoogleAccountPhotoUrl(context: Context): String? {
        val account = GoogleSignIn.getLastSignedInAccount(context)
        if (account?.photoUrl != null) {
            return account.photoUrl.toString()
        }
        return appPrefs(context).getString("google_account_photo_url", null)
    }

    fun saveGoogleAccountPhotoUrl(context: Context, photoUrl: String?) =
        appPrefs(context).edit { putString("google_account_photo_url", photoUrl) }

    fun saveStartOfWeek(context: Context, option: StartOfWeekOption) =
        appPrefs(context).edit { putString(AppConstants.KEY_START_OF_WEEK, option.key) }

    fun saveWeekNumberVisibility(context: Context, visible: Boolean) =
        appPrefs(context).edit { putBoolean(AppConstants.KEY_SHOW_WEEK_NUMBER_IN_YEAR_VIEW, visible) }

    fun getShowSeriesCounter(context: Context): Boolean =
        getSafeBoolean(appPrefs(context), AppConstants.KEY_SHOW_SERIES_COUNTER, true)

    fun saveShowSeriesCounter(context: Context, show: Boolean) =
        appPrefs(context).edit { putBoolean(AppConstants.KEY_SHOW_SERIES_COUNTER, show) }

    fun saveThemeSetting(context: Context, setting: ThemeSetting) =
        appPrefs(context).edit { putString(AppConstants.KEY_THEME_SETTING, setting.name) }

    fun saveDefaultAlarmOffset(context: Context, offset: Int) =
        appPrefs(context).edit { putInt(AppConstants.KEY_DEFAULT_ALARM_OFFSET, offset) }

    fun saveDefaultSnoozeInterval(context: Context, interval: Int) =
        appPrefs(context).edit { putInt(AppConstants.KEY_DEFAULT_SNOOZE_INTERVAL, interval) }

    fun saveLoggingEnabled(context: Context, enabled: Boolean) =
        appPrefs(context).edit { putBoolean(AppConstants.KEY_LOGGING_ENABLED, enabled) }

    fun getSafeInt(prefs: SharedPreferences, key: String, default: Int): Int {
        val all = prefs.all
        return try {
            if (all[key] is Int) prefs.getInt(key, default)
            else (all[key] as? Number)?.toInt() ?: all[key]?.toString()?.toIntOrNull() ?: default
        } catch (_: Exception) { default }
    }

    fun getSafeLong(prefs: SharedPreferences, key: String, default: Long): Long {
        val all = prefs.all
        return try {
            if (all[key] is Long) prefs.getLong(key, default)
            else (all[key] as? Number)?.toLong() ?: all[key]?.toString()?.toLongOrNull() ?: default
        } catch (_: Exception) { default }
    }

    fun getSafeBoolean(prefs: SharedPreferences, key: String, default: Boolean): Boolean {
        return try {
            prefs.getBoolean(key, default)
        } catch (_: ClassCastException) {
            prefs.all[key]?.toString()?.toBoolean() ?: default
        }
    }

    fun getLightThemeName(context: Context): String? =
        appPrefs(context).getString(AppConstants.KEY_LIGHT_THEME_NAME, null)

    fun saveLightThemeName(context: Context, name: String?) =
        appPrefs(context).edit { putString(AppConstants.KEY_LIGHT_THEME_NAME, name) }

    fun saveDarkThemeName(context: Context, name: String?) =
        appPrefs(context).edit { putString(AppConstants.KEY_DARK_THEME_NAME, name) }

    // --- 2. COPIA DE SEGURIDAD (Drive) ---
    fun isAutoBackupEnabled(context: Context): Boolean =
        getSafeBoolean(appPrefs(context), AppConstants.KEY_AUTO_BACKUP_DRIVE, false)

    fun getBackupFrequency(context: Context): String =
        appPrefs(context).getString(AppConstants.KEY_BACKUP_FREQUENCY, "manual") ?: "manual"

    fun isWalletIncludedInBackup(context: Context): Boolean =
        getSafeBoolean(appPrefs(context), AppConstants.KEY_INCLUDE_WALLET_IN_BACKUP, true)

    fun setWalletIncludedInBackup(context: Context, included: Boolean) {
        appPrefs(context).edit {
            putBoolean(AppConstants.KEY_INCLUDE_WALLET_IN_BACKUP, included)
        }
    }

    fun getLastBackupTime(context: Context): Long =
        getSafeLong(appPrefs(context), AppConstants.KEY_LAST_BACKUP_TIME, 0L)

    fun getLastBackupSize(context: Context): Long =
        getSafeLong(appPrefs(context), AppConstants.KEY_LAST_BACKUP_SIZE, 0L)

    fun saveLastBackupMetadata(context: Context, count: Int, sizeBytes: Long) {
        appPrefs(context).edit {
            putLong(AppConstants.KEY_LAST_BACKUP_TIME, System.currentTimeMillis())
            putInt(AppConstants.KEY_LAST_BACKUP_COUNT, count)
            putLong(AppConstants.KEY_LAST_BACKUP_SIZE, sizeBytes)
        }
    }

    fun saveLastBackupTimestamp(context: Context, timestamp: Long) {
        appPrefs(context).edit {
            putLong(AppConstants.KEY_LAST_BACKUP_TIME, timestamp)
        }
    }

    fun saveLastBackupTimestampAndSize(context: Context, timestamp: Long, sizeBytes: Long) {
        appPrefs(context).edit {
            putLong(AppConstants.KEY_LAST_BACKUP_TIME, timestamp)
            putLong(AppConstants.KEY_LAST_BACKUP_SIZE, sizeBytes)
        }
    }

    fun hasCheckedDriveAfterInstall(context: Context): Boolean =
        getSafeBoolean(appPrefs(context), AppConstants.KEY_DRIVE_CHECKED_AFTER_INSTALL, false)

    fun setCheckedDriveAfterInstall(context: Context, checked: Boolean) {
        appPrefs(context).edit {
            putBoolean(AppConstants.KEY_DRIVE_CHECKED_AFTER_INSTALL, checked)
        }
    }

    fun saveBackupFrequency(context: Context, frequency: String) {
        val isAuto = frequency != "manual"
        appPrefs(context).edit {
            putBoolean(AppConstants.KEY_AUTO_BACKUP_DRIVE, isAuto)
            putString(AppConstants.KEY_BACKUP_FREQUENCY, frequency)
        }
    }

    // --- 2.1 ACTUALIZACIONES DE APP (GitHub Releases) ---
    fun getLastUpdateCheckTime(context: Context): Long =
        getSafeLong(appPrefs(context), "last_update_check_time", 0L)

    fun saveLastUpdateCheckTime(context: Context, timestamp: Long = System.currentTimeMillis()) =
        appPrefs(context).edit { putLong("last_update_check_time", timestamp) }

    // --- 2.2 REGISTRO DE DIAGNÓSTICO Y RESCATE (Startup Recovery) ---
    fun hasStartupCrashFlag(context: Context): Boolean =
        getSafeBoolean(appPrefs(context), "has_startup_crash_flag", false)

    fun getLastCrashMessage(context: Context): String? =
        appPrefs(context).getString("last_crash_message", null)

    fun setStartupCrashFlag(context: Context, flag: Boolean, message: String? = null) {
        appPrefs(context).edit(commit = true) {
            putBoolean("has_startup_crash_flag", flag)
            if (message != null) {
                putString("last_crash_message", message)
            } else if (!flag) {
                remove("last_crash_message")
            }
        }
    }

    fun clearStartupCrashFlag(context: Context) = setStartupCrashFlag(context, false, null)

    fun getLatestVersionCode(context: Context): Long =
        getSafeLong(appPrefs(context), "latest_version_code", 0L)

    fun isUpdateAvailable(context: Context): Boolean {
        val isAvailable = getSafeBoolean(appPrefs(context), "is_update_available", false)
        if (!isAvailable) return false

        val latestCode = getLatestVersionCode(context)
        val currentCode = try {
            @Suppress("DEPRECATION")
            val pInfo = context.packageManager.getPackageInfo(context.packageName, 0)
            pInfo.longVersionCode
        } catch (_: Exception) {
            0L
        }

        if (latestCode in 1L..currentCode) {
            setUpdateAvailable(context, false)
            return false
        }

        val latestVersion = getLatestVersionName(context) ?: return false
        val currentVersion = try {
            @Suppress("DEPRECATION")
            val pInfo = context.packageManager.getPackageInfo(context.packageName, 0)
            pInfo.versionName ?: "0.0.0"
        } catch (_: Exception) {
            "0.0.0"
        }

        if (!UpdateManager.isVersionNewer(latestVersion, currentVersion)) {
            setUpdateAvailable(context, false)
            return false
        }

        return true
    }

    fun getLatestVersionName(context: Context): String? =
        appPrefs(context).getString("latest_version_name", null)

    fun getLatestChangelog(context: Context): String? =
        appPrefs(context).getString("latest_changelog", null)

    fun getLatestDownloadUrl(context: Context): String? =
        appPrefs(context).getString("latest_download_url", null)

    fun setUpdateAvailable(
        context: Context,
        available: Boolean,
        latestVersion: String? = null,
        changelog: String? = null,
        downloadUrl: String? = null,
        latestCode: Long = 0L
    ) {
        appPrefs(context).edit {
            putBoolean("is_update_available", available)
            putString("latest_version_name", latestVersion)
            putString("latest_changelog", changelog)
            putString("latest_download_url", downloadUrl)
            putLong("latest_version_code", latestCode)
            putLong("last_update_check_time", System.currentTimeMillis())
        }
    }

    // --- 3. ALARMAS ---
    private fun alarmPrefs(context: Context) = getPrefs(context, AppConstants.ALARM_PREFS_NAME)

    fun getDefaultAlarmOffset(context: Context): Int =
        getSafeInt(appPrefs(context), AppConstants.KEY_DEFAULT_ALARM_OFFSET, 30)

    fun getDefaultSnoozeInterval(context: Context): Int =
        getSafeInt(appPrefs(context), AppConstants.KEY_DEFAULT_SNOOZE_INTERVAL, 10)

    fun getEventAlarmOffset(context: Context, eventId: Long, adn: String? = null): Int? {
        val prefs = alarmPrefs(context)
        if (!adn.isNullOrBlank()) {
            val adnKey = "adn_$adn"
            val adnTimestampKey = "adn_time_$adn"
            if (prefs.contains(adnKey)) return getEventAlarmOffsetByAdn(context, adn)
            // Timestamp sin offset = excepción explícita que desactiva la alarma de esta ocurrencia.
            if (prefs.contains(adnTimestampKey)) return null
        }
        return if (prefs.contains(eventId.toString())) prefs.getInt(eventId.toString(), 20) else null
    }

    fun clearDismissedAlarm(context: Context, eventId: Long) {
        val prefs = dismissedAlarmsPrefs(context)
        prefs.edit {
            prefs.all.keys.filter { it.startsWith("${eventId}_") || it.startsWith("posted_pre_${eventId}_") }.forEach { remove(it) }
        }
        try {
            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
            notificationManager.cancel(((eventId.toInt() % 10000) * 1000) + 777)
            notificationManager.cancel(eventId.toInt())
        } catch (_: Exception) {}
    }

    fun saveEventAlarmOffset(context: Context, eventId: Long, offset: Int?, adn: String? = null, isSeries: Boolean = false) {
        clearDismissedAlarm(context, eventId)
        if (isSeries || adn.isNullOrBlank()) {
            alarmPrefs(context).edit {
                if (offset == null) remove(eventId.toString()) else putInt(eventId.toString(), offset)
            }
        }
        if (!adn.isNullOrBlank()) {
            saveEventAlarmOffsetByAdn(context, adn, offset)
        }
    }

    fun cleanupLegacySeriesAlarmKeys(context: Context) {
        val prefs = alarmPrefs(context)
        val allKeys = prefs.all.keys
        val adnKeys = allKeys.filter { it.startsWith("adn_") && !it.startsWith("adn_time_") }
        if (adnKeys.isEmpty()) return

        val eventIdsWithAdn = adnKeys.mapNotNull { key ->
            val content = key.removePrefix("adn_")
            val parts = content.split("_")
            parts.firstOrNull()?.toLongOrNull()
        }.toSet()

        if (eventIdsWithAdn.isEmpty()) return

        prefs.edit(commit = true) {
            eventIdsWithAdn.forEach { eventId ->
                val masterKey = eventId.toString()
                if (prefs.contains(masterKey)) {
                    remove(masterKey)
                    LogCollector.addLog("ALARMA: Limpiado residuo antiguo de clave maestra serie ID $eventId")
                }
            }
        }
    }

    fun getEventAlarmOffsetByAdn(context: Context, adn: String): Int? {
        if (adn.isBlank()) return null
        val prefs = alarmPrefs(context)
        val key = "adn_$adn"
        return if (prefs.contains(key)) prefs.getInt(key, 20) else null
    }

    fun getAlarmOffsetTimestampByAdn(context: Context, adn: String): Long {
        if (adn.isBlank()) return 0L
        val prefs = alarmPrefs(context)
        val timeKey = "adn_time_$adn"
        return if (prefs.contains(timeKey)) prefs.getLong(timeKey, 0L) else 0L
    }

    fun saveEventAlarmOffsetByAdn(context: Context, adn: String, offset: Int?, timestamp: Long = System.currentTimeMillis()) {
        if (adn.isBlank()) return
        alarmPrefs(context).edit {
            val key = "adn_$adn"
            val timeKey = "adn_time_$adn"
            if (offset == null) {
                remove(key)
                putLong(timeKey, timestamp)
            } else {
                putInt(key, offset)
                putLong(timeKey, timestamp)
            }
        }
    }

    // --- 4. CALENDARIOS Y BORRADOS ---
    private fun calendarPrefs(context: Context) = getPrefs(context, "calendar_prefs")
    private fun deletedEventsPrefs(context: Context) = getPrefs(context, "deleted_events_prefs")

    fun getSelectedCalendarIds(context: Context): Set<Long> {
        val rawSet = try {
            calendarPrefs(context).getStringSet("selected_ids", emptySet())
        } catch (_: ClassCastException) {
            val all = calendarPrefs(context).all["selected_ids"]
            if (all is String) {
                all.removeSurrounding("[", "]").split(",").map { it.trim() }.toSet()
            } else emptySet()
        } ?: emptySet()
        return rawSet.mapNotNull { it.toLongOrNull() }.toSet()
    }

    fun saveSelectedCalendarIds(context: Context, ids: Set<Long>) {
        calendarPrefs(context).edit {
            putStringSet("selected_ids", ids.map { it.toString() }.toSet())
        }
    }

    fun getDeletedEventIds(context: Context): Set<Long> =
        deletedEventsPrefs(context).all.keys.mapNotNull { it.toLongOrNull() }.toSet()

    fun markEventAsDeleted(context: Context, eventId: Long) =
        deletedEventsPrefs(context).edit { putBoolean(eventId.toString(), true) }

    fun clearDeletedEventIds(context: Context) =
        deletedEventsPrefs(context).edit { clear() }

    // --- 5. COLORES DE PERIODOS ---
    private fun periodColorPrefs(context: Context) = getPrefs(context, AppConstants.PERIOD_COLOR_PREFS_NAME)

    fun getPeriodColor(context: Context, eventId: Long, adn: String? = null): Int? {
        val prefs = periodColorPrefs(context)
        val idColor = if (prefs.contains(eventId.toString())) prefs.getInt(eventId.toString(), 0) else null
        if (idColor != null) return idColor
        return if (!adn.isNullOrBlank()) getPeriodColorByAdn(context, adn) else null
    }

    fun savePeriodColor(context: Context, eventId: Long, colorInt: Int?, adn: String? = null) {
        periodColorPrefs(context).edit {
            if (colorInt == null) remove(eventId.toString()) else putInt(eventId.toString(), colorInt)
        }
        if (!adn.isNullOrBlank()) {
            savePeriodColorByAdn(context, adn, colorInt)
        }
    }

    fun getPeriodColorByAdn(context: Context, adn: String): Int? {
        if (adn.isBlank()) return null
        val prefs = periodColorPrefs(context)
        val key = "adn_$adn"
        return if (prefs.contains(key)) prefs.getInt(key, 0) else null
    }

    fun getPeriodColorTimestampByAdn(context: Context, adn: String): Long {
        if (adn.isBlank()) return 0L
        val prefs = periodColorPrefs(context)
        val timeKey = "adn_time_$adn"
        return if (prefs.contains(timeKey)) prefs.getLong(timeKey, 0L) else 0L
    }

    fun savePeriodColorByAdn(context: Context, adn: String, colorInt: Int?, timestamp: Long = System.currentTimeMillis()) {
        if (adn.isBlank()) return
        periodColorPrefs(context).edit {
            val key = "adn_$adn"
            val timeKey = "adn_time_$adn"
            if (colorInt == null) {
                remove(key)
                putLong(timeKey, timestamp)
            } else {
                putInt(key, colorInt)
                putLong(timeKey, timestamp)
            }
        }
    }

    // --- 6. FESTIVOS (Ajustes manuales) ---
    private fun holidayPrefs(context: Context) = getPrefs(context, AppConstants.HOLIDAY_ADJUSTMENTS_PREFS_NAME)

    fun getHolidayAdjustments(context: Context): List<HolidayAdjustment> {
        val jsonStr = holidayPrefs(context).getString("adjustments", null) ?: return emptyList()
        val result = mutableListOf<HolidayAdjustment>()
        try {
            val jsonArray = JSONArray(jsonStr)
            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.optJSONObject(i) ?: continue
                val dateStr = obj.optString("dateStr").takeIf { it.isNotBlank() } ?: obj.optString("a")
                val title = obj.optString("title").ifBlank { obj.optString("b") }
                val typeStr = obj.optString("type").ifBlank { obj.optString("c") }
                
                val originalEventId = when {
                    obj.has("originalEventId") && !obj.isNull("originalEventId") -> obj.optLong("originalEventId")
                    obj.has("d") && !obj.isNull("d") -> obj.optLong("d")
                    else -> null
                }
                
                val isManual = when {
                    obj.has("isManual") -> obj.optBoolean("isManual")
                    obj.has("e") -> obj.optBoolean("e")
                    else -> false
                }

                if (dateStr.isBlank()) continue

                val date = try { LocalDate.parse(dateStr) } catch (_: Exception) { continue }
                val type = try { HolidayAdjustmentType.valueOf(typeStr) } catch (_: Exception) { HolidayAdjustmentType.HOLIDAY }

                result.add(
                    HolidayAdjustment(
                        date = date,
                        title = title,
                        type = type,
                        originalEventId = originalEventId,
                        isManual = isManual
                    )
                )
            }
        } catch (_: Exception) {
            // Fallback a Gson si el parseo manual falla
            try {
                val type = object : TypeToken<List<HolidayAdjustmentDto>>() {}.type
                val dtoList: List<HolidayAdjustmentDto> = Gson().fromJson(jsonStr, type)
                dtoList.forEach { dto ->
                    if (dto.dateStr.isNotBlank()) {
                        result.add(
                            HolidayAdjustment(
                                date = LocalDate.parse(dto.dateStr),
                                title = dto.title,
                                type = try { HolidayAdjustmentType.valueOf(dto.type) } catch (_: Exception) { HolidayAdjustmentType.HOLIDAY },
                                originalEventId = dto.originalEventId,
                                isManual = dto.isManual
                            )
                        )
                    }
                }
            } catch (_: Exception) {}
        }
        return result
    }

    fun saveHolidayAdjustments(context: Context, adjustments: List<HolidayAdjustment>) {
        val json = Gson().toJson(adjustments.map { HolidayAdjustmentDto(it.date.toString(), it.title, it.type.name, it.originalEventId, it.isManual) })
        holidayPrefs(context).edit { putString("adjustments", json) }
    }

    fun getNextRefreshTime(context: Context): String =
        getPrefs(context, "widget_log_prefs").getString("next_refresh_time", "NOT_SCHEDULED") ?: "NOT_SCHEDULED"

    fun saveNextRefreshTime(context: Context, timeStr: String) =
        getPrefs(context, "widget_log_prefs").edit { putString("next_refresh_time", timeStr) }

    // --- 7. WIDGET ---
    private fun widgetPrefs(context: Context) = getPrefs(context, WidgetConstants.GLOBAL_WIDGET_PREFS_NAME)

    fun getWidgetEventCount(context: Context): Int =
        widgetPrefs(context).getInt(WidgetConstants.KEY_EVENT_COUNT, WidgetConstants.DEFAULT_EVENT_COUNT)

    fun getWidgetTextBoost(context: Context): Float =
        widgetPrefs(context).getFloat(WidgetConstants.KEY_WIDGET_TEXT_BOOST, 0f)

    fun saveWidgetEventCount(context: Context, count: Int) =
        widgetPrefs(context).edit { putInt(WidgetConstants.KEY_EVENT_COUNT, count) }

    fun saveWidgetTextBoost(context: Context, boost: Float) =
        widgetPrefs(context).edit { putFloat(WidgetConstants.KEY_WIDGET_TEXT_BOOST, boost) }

    fun isWidgetFontBold(context: Context): Boolean =
        widgetPrefs(context).getBoolean(WidgetConstants.KEY_WIDGET_FONT_BOLD, false)

    fun saveWidgetFontBold(context: Context, bold: Boolean) =
        widgetPrefs(context).edit { putBoolean(WidgetConstants.KEY_WIDGET_FONT_BOLD, bold) }

    fun getWidgetFontFamily(context: Context): String =
        widgetPrefs(context).getString(WidgetConstants.KEY_WIDGET_FONT_FAMILY, WidgetConstants.FONT_FAMILY_SYSTEM) ?: WidgetConstants.FONT_FAMILY_SYSTEM

    fun saveWidgetFontFamily(context: Context, family: String) =
        widgetPrefs(context).edit { putString(WidgetConstants.KEY_WIDGET_FONT_FAMILY, family) }

    fun getWidgetEventColor(context: Context): Color =
        Color(widgetPrefs(context).getInt(WidgetConstants.KEY_WIDGET_EVENT_COLOR, WidgetConstants.DEFAULT_WIDGET_EVENT_COLOR_ARGB))

    fun saveWidgetEventColor(context: Context, color: Color) =
        widgetPrefs(context).edit { putInt(WidgetConstants.KEY_WIDGET_EVENT_COLOR, color.toArgb()) }

    fun getWidgetTodayEventColor(context: Context): Color =
        Color(widgetPrefs(context).getInt(WidgetConstants.KEY_WIDGET_TODAY_EVENT_COLOR, WidgetConstants.DEFAULT_WIDGET_TODAY_EVENT_COLOR_ARGB))

    fun saveWidgetTodayEventColor(context: Context, color: Color) =
        widgetPrefs(context).edit { putInt(WidgetConstants.KEY_WIDGET_TODAY_EVENT_COLOR, color.toArgb()) }

    fun getWidgetBackgroundColor(context: Context): Color =
        Color(widgetPrefs(context).getInt(WidgetConstants.KEY_WIDGET_BACKGROUND_COLOR, WidgetConstants.DEFAULT_WIDGET_BACKGROUND_COLOR_ARGB))

    fun saveWidgetBackgroundColor(context: Context, color: Color) =
        widgetPrefs(context).edit { putInt(WidgetConstants.KEY_WIDGET_BACKGROUND_COLOR, color.toArgb()) }

    fun getWidgetSelectedCalendarIds(context: Context): Set<Long> {
        return widgetPrefs(context).getStringSet(WidgetConstants.KEY_WIDGET_SELECTED_CALENDARS, emptySet())
            ?.mapNotNull { it.toLongOrNull() }?.toSet() ?: emptySet()
    }

    fun saveWidgetSelectedCalendarIds(context: Context, ids: Set<Long>) {
        widgetPrefs(context).edit {
            putStringSet(WidgetConstants.KEY_WIDGET_SELECTED_CALENDARS, ids.map { it.toString() }.toSet())
        }
    }

    private fun dismissedAlarmsPrefs(context: Context) = getPrefs(context, "dismissed_alarms_prefs")

    fun saveDismissedAlarm(context: Context, eventId: Long, dateStr: String) {
        val key = "${eventId}_$dateStr"
        dismissedAlarmsPrefs(context).edit { putBoolean(key, true) }
    }

    fun isAlarmDismissed(context: Context, eventId: Long, dateStr: String): Boolean {
        val key = "${eventId}_$dateStr"
        return dismissedAlarmsPrefs(context).getBoolean(key, false)
    }

    // --- Persistencia de Estados de Copia/Restauración ---
    fun getLastSyncStatus(context: Context): String =
        appPrefs(context).getString("last_sync_status", "IDLE") ?: "IDLE"

    fun saveLastSyncStatus(context: Context, status: String) =
        appPrefs(context).edit { putString("last_sync_status", status) }

    fun getLastRestoreStatus(context: Context): String =
        appPrefs(context).getString("last_restore_status", "IDLE") ?: "IDLE"

    fun saveLastRestoreStatus(context: Context, status: String) =
        appPrefs(context).edit { putString("last_restore_status", status) }

    // --- Persistencia de Tema Personalizado Importado ---
    private const val KEY_CUSTOM_IMPORTED_THEME_JSON = "custom_imported_theme_json"
    private const val KEY_CUSTOM_IMPORTED_THEME_NAME = "custom_imported_theme_name"

    fun getCustomImportedTheme(context: Context): Pair<ParsedTheme, String>? {
        val prefs = appPrefs(context)
        val jsonStr = prefs.getString(KEY_CUSTOM_IMPORTED_THEME_JSON, null) ?: return null
        val name = prefs.getString(KEY_CUSTOM_IMPORTED_THEME_NAME, "CustomTheme") ?: "CustomTheme"
        return try {
            val json = JSONObject(jsonStr)
            val manifest = if (json.has("themeManifest")) json.getJSONObject("themeManifest") else null
            val light = if (json.has("lightTheme")) json.getJSONObject("lightTheme") else null
            val dark = if (json.has("darkTheme")) json.getJSONObject("darkTheme") else null
            ParsedTheme(manifest, light, dark) to name
        } catch (_: Exception) {
            null
        }
    }

    fun saveCustomImportedTheme(context: Context, jsonString: String, fileName: String) {
        appPrefs(context).edit {
            putString(KEY_CUSTOM_IMPORTED_THEME_JSON, jsonString)
            putString(KEY_CUSTOM_IMPORTED_THEME_NAME, fileName)
        }
    }
}
