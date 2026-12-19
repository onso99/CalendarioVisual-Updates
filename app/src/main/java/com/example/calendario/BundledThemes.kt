package com.example.calendario

object BundledThemes {
    val themes = listOf(
        // 1. Océano
        mapOf(
            "themeManifest" to mapOf(
                "version" to AppConstants.CURRENT_THEME_VERSION.toString(),
                "appName" to AppConstants.APP_SIGNATURE,
                "id" to "theme_1",
                "nameRes" to R.string.bundled_theme_1_name,
                AppConstants.KEY_MONTHLY_CALENDAR_EFFECT_TYPE to "sweep",
            ),
            "lightTheme" to mapOf(
                AppConstants.ColorKeys.LIGHT_CABECERA to "#FF0077C2",
                AppConstants.ColorKeys.LIGHT_SETTINGS_BACKGROUND to "#FFF0F9FE",
                AppConstants.ColorKeys.LIGHT_TEXT_SUNDAY_HOLIDAY to "#FFD32F2F",
                AppConstants.ColorKeys.LIGHT_TODAY_HIGHLIGHT_COLOR to "#49EEBF09",
                AppConstants.ColorKeys.LIGHT_MONTHLY_CALENDAR_GRID_BACKGROUND to "#FF0077C2",
                AppConstants.ColorKeys.LIGHT_MONTHLY_CALENDAR_GRID_EFFECT to "#FF3DB1A7",
                AppConstants.ColorKeys.LIGHT_MONTHLY_CALENDAR_DAY_CELL_BACKGROUND to "#FFFFFFFF",
                AppConstants.ColorKeys.LIGHT_MONTHLY_CALENDAR_TODAY_CELL_BACKGROUND to "#FFF8EFBA",
                AppConstants.ColorKeys.LIGHT_TODAY_BORDER_COLOR to "#FF000000"
            ),
            "darkTheme" to mapOf(
                AppConstants.ColorKeys.DARK_CABECERA to "#FF015094",
                AppConstants.ColorKeys.DARK_SETTINGS_BACKGROUND to "#FF00005A",
                AppConstants.ColorKeys.DARK_TEXT_SUNDAY_HOLIDAY to "#FFFF8A80",
                AppConstants.ColorKeys.DARK_TODAY_HIGHLIGHT_COLOR to "#79869FB1",
                AppConstants.ColorKeys.DARK_MONTHLY_CALENDAR_GRID_BACKGROUND to "#FF015094",
                AppConstants.ColorKeys.DARK_MONTHLY_CALENDAR_GRID_EFFECT to "#FF015457",
                AppConstants.ColorKeys.DARK_MONTHLY_CALENDAR_DAY_CELL_BACKGROUND to "#FF002765",
                AppConstants.ColorKeys.DARK_MONTHLY_CALENDAR_TODAY_CELL_BACKGROUND to "#FF003341"
            )
        ),
        // 2. Bosque
        mapOf(
            "themeManifest" to mapOf(
                "version" to AppConstants.CURRENT_THEME_VERSION.toString(),
                "appName" to AppConstants.APP_SIGNATURE,
                "id" to "theme_2",
                "nameRes" to R.string.bundled_theme_2_name,
                AppConstants.KEY_MONTHLY_CALENDAR_EFFECT_TYPE to "sweep"
            ),
            "lightTheme" to mapOf(
                AppConstants.ColorKeys.LIGHT_CABECERA to "#FF5B9741",
                AppConstants.ColorKeys.LIGHT_SETTINGS_BACKGROUND to "#FFF1F8E9",
                AppConstants.ColorKeys.LIGHT_TEXT_SUNDAY_HOLIDAY to "#FFD32F2F",
                AppConstants.ColorKeys.LIGHT_TODAY_HIGHLIGHT_COLOR to "#26388E3C",
                AppConstants.ColorKeys.LIGHT_MONTHLY_CALENDAR_GRID_BACKGROUND to "#FF5B9741",
                AppConstants.ColorKeys.LIGHT_MONTHLY_CALENDAR_GRID_EFFECT to "#FFADC672",
                AppConstants.ColorKeys.LIGHT_MONTHLY_CALENDAR_DAY_CELL_BACKGROUND to "#FFFFFFFF",
                AppConstants.ColorKeys.LIGHT_TODAY_BORDER_COLOR to "#FF000000"
            ),
            "darkTheme" to mapOf(
                AppConstants.ColorKeys.DARK_CABECERA to "#FF1B5E20",
                AppConstants.ColorKeys.DARK_SETTINGS_BACKGROUND to "#FF122112",
                AppConstants.ColorKeys.DARK_TEXT_SUNDAY_HOLIDAY to "#FFFF8A80",
                AppConstants.ColorKeys.DARK_TODAY_HIGHLIGHT_COLOR to "#4D81C784",
                AppConstants.ColorKeys.DARK_MONTHLY_CALENDAR_GRID_BACKGROUND to "#FF173C17",
                AppConstants.ColorKeys.DARK_MONTHLY_CALENDAR_GRID_EFFECT to "#FF4D572A",
                AppConstants.ColorKeys.DARK_MONTHLY_CALENDAR_DAY_CELL_BACKGROUND to "#FF1A3A1A"
            )
        ),
        // 3. Volcán
        mapOf(
            "themeManifest" to mapOf(
                "version" to AppConstants.CURRENT_THEME_VERSION.toString(),
                "appName" to AppConstants.APP_SIGNATURE,
                "id" to "theme_3",
                "nameRes" to R.string.bundled_theme_3_name,
                AppConstants.KEY_MONTHLY_CALENDAR_EFFECT_TYPE to "gradient"
            ),
            "lightTheme" to mapOf(
                AppConstants.ColorKeys.LIGHT_CABECERA to "#FFE64A19",
                AppConstants.ColorKeys.LIGHT_SETTINGS_BACKGROUND to "#FFFFF3E0",
                AppConstants.ColorKeys.LIGHT_TEXT_SUNDAY_HOLIDAY to "#FFD32F2F",
                AppConstants.ColorKeys.LIGHT_TODAY_HIGHLIGHT_COLOR to "#26E64A19",
                AppConstants.ColorKeys.LIGHT_MONTHLY_CALENDAR_GRID_BACKGROUND to "#FFFFB74D",
                AppConstants.ColorKeys.LIGHT_MONTHLY_CALENDAR_GRID_EFFECT to "#FFCC4317",
                AppConstants.ColorKeys.LIGHT_MONTHLY_CALENDAR_DAY_CELL_BACKGROUND to "#FFFFFFFF",
                AppConstants.ColorKeys.LIGHT_TODAY_BORDER_COLOR to "#FF000000"
            ),
            "darkTheme" to mapOf(
                AppConstants.ColorKeys.DARK_CABECERA to "#FFBF360C",
                AppConstants.ColorKeys.DARK_SETTINGS_BACKGROUND to "#FF211A13",
                AppConstants.ColorKeys.DARK_TEXT_SUNDAY_HOLIDAY to "#FFFF8A80",
                AppConstants.ColorKeys.DARK_TODAY_HIGHLIGHT_COLOR to "#4DFF8A65",
                AppConstants.ColorKeys.DARK_MONTHLY_CALENDAR_GRID_BACKGROUND to "#FF6B220B",
                AppConstants.ColorKeys.DARK_MONTHLY_CALENDAR_GRID_EFFECT to "#FFA95800",
                AppConstants.ColorKeys.DARK_MONTHLY_CALENDAR_DAY_CELL_BACKGROUND to "#FF4E342E"
            )
        ),
        // 4. Amanecer
        mapOf(
            "themeManifest" to mapOf(
                "version" to AppConstants.CURRENT_THEME_VERSION.toString(),
                "appName" to AppConstants.APP_SIGNATURE,
                "id" to "theme_4",
                "nameRes" to R.string.bundled_theme_4_name,
                AppConstants.KEY_MONTHLY_CALENDAR_EFFECT_TYPE to "gradient",
            ),
            "lightTheme" to mapOf(
                AppConstants.ColorKeys.LIGHT_CABECERA to "#FFFF8F00",
                AppConstants.ColorKeys.LIGHT_SETTINGS_BACKGROUND to "#FFFFF8E1",
                AppConstants.ColorKeys.LIGHT_TEXT_SUNDAY_HOLIDAY to "#FFD32F2F",
                AppConstants.ColorKeys.LIGHT_TODAY_HIGHLIGHT_COLOR to "#26FF8F00",
                AppConstants.ColorKeys.LIGHT_MONTHLY_CALENDAR_GRID_BACKGROUND to "#FFFFD54F",
                AppConstants.ColorKeys.LIGHT_MONTHLY_CALENDAR_GRID_EFFECT to "#FFD17400",
                AppConstants.ColorKeys.LIGHT_MONTHLY_CALENDAR_DAY_CELL_BACKGROUND to "#FFFFFFFF",
                AppConstants.ColorKeys.LIGHT_TODAY_BORDER_COLOR to "#FF000000"
            ),
            "darkTheme" to mapOf(
                AppConstants.ColorKeys.DARK_CABECERA to "#FFC56000",
                AppConstants.ColorKeys.DARK_SETTINGS_BACKGROUND to "#FF261C00",
                AppConstants.ColorKeys.DARK_TEXT_SUNDAY_HOLIDAY to "#FFFF8A80",
                AppConstants.ColorKeys.DARK_TODAY_HIGHLIGHT_COLOR to "#4DFFB74D",
                AppConstants.ColorKeys.DARK_MONTHLY_CALENDAR_GRID_BACKGROUND to "#FF723600",
                AppConstants.ColorKeys.DARK_MONTHLY_CALENDAR_GRID_EFFECT to "#FFAE7600",
                AppConstants.ColorKeys.DARK_MONTHLY_CALENDAR_DAY_CELL_BACKGROUND to "#FF403000"
            )
        ),
        // 5. Verde Oliva
        mapOf(
            "themeManifest" to mapOf(
                "version" to AppConstants.CURRENT_THEME_VERSION.toString(),
                "appName" to AppConstants.APP_SIGNATURE,
                "id" to "theme_5",
                "nameRes" to R.string.bundled_theme_5_name,
                AppConstants.KEY_MONTHLY_CALENDAR_EFFECT_TYPE to "gradient",
            ),
            "lightTheme" to mapOf(
                AppConstants.ColorKeys.LIGHT_CABECERA to "#FF827717",
                AppConstants.ColorKeys.LIGHT_SETTINGS_BACKGROUND to "#FFF9FBE7",
                AppConstants.ColorKeys.LIGHT_TEXT_SUNDAY_HOLIDAY to "#FFD32F2F",
                AppConstants.ColorKeys.LIGHT_TODAY_HIGHLIGHT_COLOR to "#26827717",
                AppConstants.ColorKeys.LIGHT_MONTHLY_CALENDAR_GRID_BACKGROUND to "#FFB1C021",
                AppConstants.ColorKeys.LIGHT_MONTHLY_CALENDAR_GRID_EFFECT to "#FF827717",
                AppConstants.ColorKeys.LIGHT_MONTHLY_CALENDAR_DAY_CELL_BACKGROUND to "#FFFFFFFF",
                AppConstants.ColorKeys.LIGHT_TODAY_BORDER_COLOR to "#FF000000"
            ),
            "darkTheme" to mapOf(
                AppConstants.ColorKeys.DARK_CABECERA to "#FF696113",
                AppConstants.ColorKeys.DARK_SETTINGS_BACKGROUND to "#FF1A1C1A",
                AppConstants.ColorKeys.DARK_TEXT_SUNDAY_HOLIDAY to "#FFFF8A80",
                AppConstants.ColorKeys.DARK_TODAY_HIGHLIGHT_COLOR to "#4DAED581",
                AppConstants.ColorKeys.DARK_MONTHLY_CALENDAR_GRID_BACKGROUND to "#FF4A470D",
                AppConstants.ColorKeys.DARK_MONTHLY_CALENDAR_GRID_EFFECT to "#FF817617",
                AppConstants.ColorKeys.DARK_MONTHLY_CALENDAR_DAY_CELL_BACKGROUND to "#FF2E352E"
            )
        ),
        // 6. Grafito
        mapOf(
            "themeManifest" to mapOf(
                "version" to AppConstants.CURRENT_THEME_VERSION.toString(),
                "appName" to AppConstants.APP_SIGNATURE,
                "id" to "theme_6",
                "nameRes" to R.string.bundled_theme_6_name,
                AppConstants.KEY_MONTHLY_CALENDAR_EFFECT_TYPE to "gradient"
            ),
            "lightTheme" to mapOf(
                AppConstants.ColorKeys.LIGHT_CABECERA to "#FF607D8B",
                AppConstants.ColorKeys.LIGHT_SETTINGS_BACKGROUND to "#FFECEFF1",
                AppConstants.ColorKeys.LIGHT_TEXT_SUNDAY_HOLIDAY to "#FFD32F2F",
                AppConstants.ColorKeys.LIGHT_TODAY_HIGHLIGHT_COLOR to "#26607D8B",
                AppConstants.ColorKeys.LIGHT_MONTHLY_CALENDAR_GRID_BACKGROUND to "#FFB0BEC5",
                AppConstants.ColorKeys.LIGHT_MONTHLY_CALENDAR_GRID_EFFECT to "#FF607D8B",
                AppConstants.ColorKeys.LIGHT_MONTHLY_CALENDAR_DAY_CELL_BACKGROUND to "#FFFFFFFF",
                AppConstants.ColorKeys.LIGHT_TODAY_BORDER_COLOR to "#FF000000"
            ),
            "darkTheme" to mapOf(
                AppConstants.ColorKeys.DARK_CABECERA to "#FF455A64",
                AppConstants.ColorKeys.DARK_SETTINGS_BACKGROUND to "#FF263238",
                AppConstants.ColorKeys.DARK_TEXT_SUNDAY_HOLIDAY to "#FFFF8A80",
                AppConstants.ColorKeys.DARK_TODAY_HIGHLIGHT_COLOR to "#4D90A4AE",
                AppConstants.ColorKeys.DARK_MONTHLY_CALENDAR_GRID_BACKGROUND to "#FF455A64",
                AppConstants.ColorKeys.DARK_MONTHLY_CALENDAR_GRID_EFFECT to "#FF192124",
                AppConstants.ColorKeys.DARK_MONTHLY_CALENDAR_DAY_CELL_BACKGROUND to "#FF37474F"
            )
        ),
        // 7. Tierra
        mapOf(
            "themeManifest" to mapOf(
                "version" to AppConstants.CURRENT_THEME_VERSION.toString(),
                "appName" to AppConstants.APP_SIGNATURE,
                "id" to "theme_7",
                "nameRes" to R.string.bundled_theme_7_name,
                AppConstants.KEY_MONTHLY_CALENDAR_EFFECT_TYPE to "gradient"
            ),
            "lightTheme" to mapOf(
                AppConstants.ColorKeys.LIGHT_CABECERA to "#FF795548",
                AppConstants.ColorKeys.LIGHT_SETTINGS_BACKGROUND to "#FFFBE9E7",
                AppConstants.ColorKeys.LIGHT_TEXT_SUNDAY_HOLIDAY to "#FFD32F2F",
                AppConstants.ColorKeys.LIGHT_TODAY_HIGHLIGHT_COLOR to "#26795548",
                AppConstants.ColorKeys.LIGHT_MONTHLY_CALENDAR_GRID_BACKGROUND to "#FFB59080",
                AppConstants.ColorKeys.LIGHT_MONTHLY_CALENDAR_GRID_EFFECT to "#FF975548",
                AppConstants.ColorKeys.LIGHT_MONTHLY_CALENDAR_DAY_CELL_BACKGROUND to "#FFFFFFFF",
                AppConstants.ColorKeys.LIGHT_TODAY_BORDER_COLOR to "#FF000000"
            ),
            "darkTheme" to mapOf(
                AppConstants.ColorKeys.DARK_CABECERA to "#FF5D4037",
                AppConstants.ColorKeys.DARK_SETTINGS_BACKGROUND to "#FF261F1C",
                AppConstants.ColorKeys.DARK_TEXT_SUNDAY_HOLIDAY to "#FFFF8A80",
                AppConstants.ColorKeys.DARK_TODAY_HIGHLIGHT_COLOR to "#4DA1887F",
                AppConstants.ColorKeys.DARK_MONTHLY_CALENDAR_GRID_BACKGROUND to "#FF433125",
                AppConstants.ColorKeys.DARK_MONTHLY_CALENDAR_GRID_EFFECT to "#FF815A4F",
                AppConstants.ColorKeys.DARK_MONTHLY_CALENDAR_DAY_CELL_BACKGROUND to "#FF4E342E"
            )
        ),
        // 8. Lavanda
        mapOf(
            "themeManifest" to mapOf(
                "version" to AppConstants.CURRENT_THEME_VERSION.toString(),
                "appName" to AppConstants.APP_SIGNATURE,
                "id" to "theme_8",
                "nameRes" to R.string.bundled_theme_8_name,
                AppConstants.KEY_MONTHLY_CALENDAR_EFFECT_TYPE to "sweep",
            ),
            "lightTheme" to mapOf(
                AppConstants.ColorKeys.LIGHT_CABECERA to "#FF7E57C2",
                AppConstants.ColorKeys.LIGHT_SETTINGS_BACKGROUND to "#FFF3E5F5",
                AppConstants.ColorKeys.LIGHT_TEXT_SUNDAY_HOLIDAY to "#FFD32F2F",
                AppConstants.ColorKeys.LIGHT_TODAY_HIGHLIGHT_COLOR to "#267E57C2",
                AppConstants.ColorKeys.LIGHT_MONTHLY_CALENDAR_GRID_BACKGROUND to "#FF7E57C2",
                AppConstants.ColorKeys.LIGHT_MONTHLY_CALENDAR_GRID_EFFECT to "#FFCFAADE",
                AppConstants.ColorKeys.LIGHT_MONTHLY_CALENDAR_DAY_CELL_BACKGROUND to "#FFFFFFFF",
                AppConstants.ColorKeys.LIGHT_TODAY_BORDER_COLOR to "#FF000000"
            ),
            "darkTheme" to mapOf(
                AppConstants.ColorKeys.DARK_CABECERA to "#FF673AB7",
                AppConstants.ColorKeys.DARK_SETTINGS_BACKGROUND to "#FF1E122A",
                AppConstants.ColorKeys.DARK_TEXT_SUNDAY_HOLIDAY to "#FFFF8A80",
                AppConstants.ColorKeys.DARK_TODAY_HIGHLIGHT_COLOR to "#4DBA68C8",
                AppConstants.ColorKeys.DARK_MONTHLY_CALENDAR_GRID_BACKGROUND to "#FF45267B",
                AppConstants.ColorKeys.DARK_MONTHLY_CALENDAR_GRID_EFFECT to "#FF6D24AA",
                AppConstants.ColorKeys.DARK_MONTHLY_CALENDAR_DAY_CELL_BACKGROUND to "#FF311B92"
            )
        )
    )
}
