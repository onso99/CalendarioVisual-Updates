package com.example.calendario

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.edit
import androidx.core.graphics.toColorInt
import org.json.JSONObject

object ThemePersistence {

    fun applyTheme(context: Context, parsedTheme: ParsedTheme, fileName: String) {
        val prefs = SettingsManager.getPrefs(context, AppConstants.APP_SETTINGS_PREFS_NAME)
        prefs.edit {
            // Limpiar nombres de temas anteriores para evitar inconsistencias
            remove(AppConstants.KEY_LIGHT_THEME_NAME)
            remove(AppConstants.KEY_DARK_THEME_NAME)

            val themeVersion = parsedTheme.manifest?.optInt("version", 1) ?: 1
            // Priorizamos el ID para temas predefinidos (solo si no es nulo ni vacío)
            val themeId = parsedTheme.manifest?.optString("id")?.takeIf { it.isNotBlank() }
            val themeName = parsedTheme.manifest?.optString("name")?.takeIf { it.isNotBlank() } ?: fileName

            val baseName = themeId ?: themeName
            val finalName = if (themeVersion < AppConstants.CURRENT_THEME_VERSION) {
                "$baseName (v$themeVersion)"
            } else {
                baseName
            }
            putString(AppConstants.KEY_LIGHT_THEME_NAME, finalName)
            putString(AppConstants.KEY_DARK_THEME_NAME, finalName)

            // Aplicar los temas claro y oscuro si existen
            parsedTheme.lightTheme?.let { applyThemeColors(it, "light") }
            parsedTheme.darkTheme?.let { applyThemeColors(it, "dark") }

            // Handle monthly calendar effect type
            if (parsedTheme.manifest?.has(AppConstants.KEY_MONTHLY_CALENDAR_EFFECT_TYPE) == true) {
                // For v5+ themes, read the effect type from the manifest
                val effectType = parsedTheme.manifest.optString(AppConstants.KEY_MONTHLY_CALENDAR_EFFECT_TYPE, "gradient")
                putString(AppConstants.KEY_MONTHLY_CALENDAR_EFFECT_TYPE, effectType)
            } else {
                // For older themes that don't have this key, force gradient for compatibility
                putString(AppConstants.KEY_MONTHLY_CALENDAR_EFFECT_TYPE, "gradient")
            }
        }
    }

    private fun android.content.SharedPreferences.Editor.applyThemeColors(theme: JSONObject, themeType: String) {
        val themeItems = ColorThemeConfig.colorThemeItems.filterNot { (_, _, _, _, _, _, _, isIndependent) -> isIndependent }
        val allKeys = themeItems.map { (_, lightKey, darkKey) -> if (themeType == "light") lightKey else darkKey }
        
        // 1. Limpiar colores estéticos anteriores
        allKeys.forEach { key ->
            if (key.isNotBlank()) remove(key)
        }

        // 2. Aplicar nuevos colores del tema (solo los estéticos)
        for ((_, lightKey, darkKey) in themeItems) {
            val key = if (themeType == "light") lightKey else darkKey
            if (key.isNotBlank() && theme.has(key)) {
                val colorString = theme.getString(key)
                putInt(key, colorString.toColorInt())
            }
        }
    }

    /**
     * Marca el tema actual como modificado añadiendo asteriscos al nombre.
     */
    fun markThemeAsModified(prefs: android.content.SharedPreferences) {
        val currentName = prefs.getString(AppConstants.KEY_LIGHT_THEME_NAME, "theme_1") ?: "theme_1"
        if (!currentName.endsWith("***")) {
            val modifiedName = "$currentName***"
            prefs.edit {
                putString(AppConstants.KEY_LIGHT_THEME_NAME, modifiedName)
                putString(AppConstants.KEY_DARK_THEME_NAME, modifiedName)
            }
        }
    }

    fun generateThemeJsonObject(context: Context, newName: String): JSONObject {
        val prefs = SettingsManager.getPrefs(context, AppConstants.APP_SETTINGS_PREFS_NAME)
        val themeJson = JSONObject()

        val manifest = JSONObject()
        manifest.put("version", AppConstants.CURRENT_THEME_VERSION)
        manifest.put("appName", AppConstants.APP_SIGNATURE)
        manifest.put("name", newName)
        prefs.getString(AppConstants.KEY_MONTHLY_CALENDAR_EFFECT_TYPE, "gradient")?.let {
            manifest.put(AppConstants.KEY_MONTHLY_CALENDAR_EFFECT_TYPE, it)
        }
        themeJson.put("themeManifest", manifest)

        val lightTheme = JSONObject()
        val darkTheme = JSONObject()
        val themeItems = ColorThemeConfig.colorThemeItems.filterNot { (_, _, _, _, _, _, _, isIndependent) -> isIndependent }

        themeItems.forEach { (_, lightKey, darkKey, defaultLight, defaultDark) ->
            if (lightKey.isNotBlank()) {
                val lightColor = prefs.getInt(lightKey, defaultLight.toArgb())
                lightTheme.put(lightKey, String.format(java.util.Locale.US, "#%08X", lightColor))
            }
            if (darkKey.isNotBlank()) {
                val darkColor = prefs.getInt(darkKey, defaultDark.toArgb())
                darkTheme.put(darkKey, String.format(java.util.Locale.US, "#%08X", darkColor))
            }
        }

        themeJson.put("lightTheme", lightTheme)
        themeJson.put("darkTheme", darkTheme)
        return themeJson
    }

    fun exportThemeToJson(context: Context, uri: Uri, newName: String): Boolean {
        try {
            val themeJson = generateThemeJsonObject(context, newName)
            context.contentResolver.openOutputStream(uri)?.use {
                it.write(themeJson.toString(4).toByteArray())
            }
            context.showToast(R.string.theme_exported_successfully)
            return true
        } catch (e: Exception) {
            context.showToast(context.getString(R.string.error_exporting_theme, e.message), Toast.LENGTH_LONG)
            return false
        }
    }

    fun shareCustomThemeFile(context: Context, themeName: String) {
        try {
            val jsonObject = generateThemeJsonObject(context, themeName)
            val jsonString = jsonObject.toString(4)
            val cleanFileName = themeName.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "TemaPersonalizado" }
            val file = java.io.File(context.cacheDir, "$cleanFileName.cvo")
            file.writeText(jsonString)

            val contentUri = androidx.core.content.FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )

            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/octet-stream"
                putExtra(Intent.EXTRA_STREAM, contentUri)
                putExtra(Intent.EXTRA_SUBJECT, themeName)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(shareIntent, themeName))
        } catch (_: Exception) {
            context.showToast(R.string.error)
        }
    }
}
