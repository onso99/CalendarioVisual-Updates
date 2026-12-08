package com.example.calendario

import androidx.compose.ui.graphics.Color

object AppConstants {
    // SharedPreferences
    const val APP_SETTINGS_PREFS_NAME = "app_preferences" // Sincronizado con BackupManager
    const val HOLIDAY_PREFS_NAME = "holiday_adjustments" // Nombre unificado para Backup y Gestor
    const val ALARM_PREFS_NAME = "alarm_preferences"
    const val PERIOD_COLOR_PREFS_NAME = "period_colors"
    const val HOLIDAY_ADJUSTMENTS_PREFS_NAME = "holiday_adjustments" // Antes "holiday_adjustments_prefs"

    // Preference Keys
    const val KEY_START_OF_WEEK = "start_of_week"
    const val KEY_SHOW_WEEK_NUMBER_IN_YEAR_VIEW = "show_week_number_in_year_view"
    const val KEY_SHOW_SERIES_COUNTER = "show_series_counter"
    const val KEY_THEME_SETTING = "theme_setting_key"
    const val KEY_LIGHT_THEME_NAME = "light_theme_name_key"
    const val KEY_DARK_THEME_NAME = "dark_theme_name_key"
    const val KEY_EVENT_1_KEYWORD = "event_1_keyword"
    const val KEY_EVENT_2_KEYWORD = "event_2_keyword"
    const val KEY_EVENT_3_KEYWORD = "event_3_keyword"
    const val KEY_EVENT_4_KEYWORD = "event_4_keyword"
    const val KEY_EVENT_5_KEYWORD = "event_5_keyword"
    const val KEY_EVENT_1_PULSE = "event_1_pulse"
    const val KEY_EVENT_2_PULSE = "event_2_pulse"
    const val KEY_EVENT_3_PULSE = "event_3_pulse"
    const val KEY_EVENT_4_PULSE = "event_4_pulse"
    const val KEY_EVENT_5_PULSE = "event_5_pulse"
    const val KEY_AUTO_BACKUP_DRIVE = "auto_backup_drive_key"
    const val KEY_BACKUP_FREQUENCY = "backup_frequency_key"
    const val KEY_INCLUDE_WALLET_IN_BACKUP = "include_wallet_in_backup_key"
    const val KEY_LAST_BACKUP_TIME = "last_backup_timestamp_key"
    const val KEY_LAST_BACKUP_COUNT = "last_backup_count_key"
    const val KEY_LAST_BACKUP_SIZE = "last_backup_size_key"
    const val KEY_DRIVE_CHECKED_AFTER_INSTALL = "drive_checked_after_install_key"
    const val KEY_MONTHLY_CALENDAR_EFFECT_TYPE = "monthly_calendar_effect_type"
    const val KEY_FAVORITE_CALENDAR_ID = "favorite_calendar_id"
    const val KEY_LOGGING_ENABLED = "logging_enabled_key"
    const val KEY_DEFAULT_ALARM_OFFSET = "default_alarm_offset"
    const val KEY_DEFAULT_SNOOZE_INTERVAL = "default_snooze_interval"
    const val CURRENT_THEME_VERSION = 7
    const val APP_SIGNATURE = "Calendario"

    object ColorKeys {
        // Light Theme
        const val LIGHT_CABECERA = "light_cabecera"
        const val LIGHT_SETTINGS_BACKGROUND = "light_settings_background"
        const val LIGHT_TEXT_SUNDAY_HOLIDAY = "light_text_sunday_holiday"
        const val LIGHT_TEXT_BIRTHDAY = "light_text_birthday"
        const val LIGHT_TEXT_EVENT_1 = "light_text_event_1"
        const val LIGHT_TEXT_EVENT_2 = "light_text_event_2"
        const val LIGHT_TEXT_EVENT_3 = "light_text_event_3"
        const val LIGHT_TEXT_EVENT_4 = "light_text_event_4"
        const val LIGHT_TEXT_EVENT_5 = "light_text_event_5"
        const val LIGHT_TODAY_HIGHLIGHT_COLOR = "light_today_highlight_color"
        const val LIGHT_NOTE_ICON_COLOR = "light_note_icon_color"
        const val LIGHT_MONTHLY_CALENDAR_GRID_BACKGROUND = "light_monthly_calendar_grid_background"
        const val LIGHT_MONTHLY_CALENDAR_GRID_EFFECT = "light_monthly_calendar_grid_effect"
        const val LIGHT_MONTHLY_CALENDAR_DAY_CELL_BACKGROUND = "light_monthly_calendar_day_cell_background"
        const val LIGHT_MONTHLY_CALENDAR_TODAY_CELL_BACKGROUND = "light_monthly_calendar_today_cell_background"
        const val LIGHT_TODAY_BORDER_COLOR = "light_today_border_color"

        // Dark Theme
        const val DARK_CABECERA = "dark_cabecera"
        const val DARK_SETTINGS_BACKGROUND = "dark_settings_background"
        const val DARK_TEXT_SUNDAY_HOLIDAY = "dark_text_sunday_holiday"
        const val DARK_TODAY_HIGHLIGHT_COLOR = "dark_today_highlight_color"
        const val DARK_MONTHLY_CALENDAR_GRID_BACKGROUND = "dark_monthly_calendar_grid_background"
        const val DARK_MONTHLY_CALENDAR_GRID_EFFECT = "dark_monthly_calendar_grid_effect"
        const val DARK_MONTHLY_CALENDAR_DAY_CELL_BACKGROUND = "dark_monthly_calendar_day_cell_background"
        const val DARK_MONTHLY_CALENDAR_TODAY_CELL_BACKGROUND = "dark_monthly_calendar_today_cell_background"
        const val DARK_TODAY_BORDER_COLOR = "dark_today_border_color"
    }

    object LightColors {
        val cabecera = Color(0xFF0077C2)
        val settingsBackground = Color(0xFFF0F9FE)
        val textSundayHoliday = Color(0xFFD32F2F)
        val textBirthday = Color(0xFF0000FF)
        val textEvent1 = Color(0xFF00B300)
        val textEvent2 = Color(0xFFCA0062)
        val textEvent3 = Color(0xFFC963EE)
        val textEvent4 = Color(0xFF4781FD)
        val textEvent5 = Color(0xFFD0A005)
        val todayHighlightColor = Color(0x260077C2) // 15% opacidad
        val noteIconColor = Color(0xFFFFB300)
        val monthlyCalendarGridBackground = Color(0xFF0077C2)
        val monthlyCalendarGridEffect = Color(0xFF38A391)
        val monthlyCalendarDayCellBackground = Color(0xFFFFFFFF)
        val monthlyCalendarTodayCellBackground = Color(0xFFFFFFFF)
        val todayBorderColor = Color(0xFF000000)
    }

    object DarkColors {
        val cabecera = Color(0xFF0288D1)
        val settingsBackground = Color(0xFF001F29)
        val todayHighlightColor = Color(0x4D4FC3F7) // 30% opacidad
        val monthlyCalendarGridBackground = Color(0xFF006064)
        val monthlyCalendarGridEffect = Color(0xFF01579B)
        val monthlyCalendarDayCellBackground = Color(0xFF003341)
        val monthlyCalendarTodayCellBackground = Color(0xFF003341)
        val todayBorderColor = Color(0xFFFFFFFF)
    }
}
