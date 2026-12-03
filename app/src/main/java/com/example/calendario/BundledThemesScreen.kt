package com.example.calendario

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Share
import kotlin.math.roundToInt
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.edit
import androidx.core.graphics.ColorUtils
import androidx.core.graphics.toColorInt
import com.example.calendario.ui.theme.CalendarioTheme
import org.json.JSONObject

@Suppress("UNCHECKED_CAST")
@Composable
fun BundledThemesScreen(
    onBackPress: () -> Unit,
    currentThemeId: String?,
    importedThemeData: Pair<ParsedTheme, String>?,
    onThemeSelected: (ParsedTheme, String) -> Unit,
    onThemeImported: () -> Unit
) {
    val context = LocalContext.current
    val themeSetting = SettingsManager.getThemeSetting(context)
    val systemDark = androidx.compose.foundation.isSystemInDarkTheme()
    val isDark = when (themeSetting) {
        ThemeSetting.DARK -> true
        ThemeSetting.LIGHT -> false
        ThemeSetting.SYSTEM -> systemDark
    }
    var importedTheme by remember { mutableStateOf(importedThemeData) }
    var showExportDialog by remember { mutableStateOf(false) }
    var showPresetDialog by remember { mutableStateOf(false) }
    var updateTrigger by remember { mutableIntStateOf(0) }
    var pendingItem by remember { mutableStateOf<ColorThemeItem?>(null) }
    var showColorPicker by remember { mutableStateOf(false) }

    val prefs = remember { SettingsManager.getPrefs(context, AppConstants.APP_SETTINGS_PREFS_NAME) }
    val effectType = remember(updateTrigger) { prefs.getString(AppConstants.KEY_MONTHLY_CALENDAR_EFFECT_TYPE, "gradient") ?: "gradient" }

    val getThemeColor = { prefKey: String, default: Color ->
        val colorInt = prefs.getInt(prefKey, default.toArgb())
        Color(colorInt)
    }

    val effectiveId = currentThemeId ?: "theme_1"
    val cleanId = effectiveId.removeSuffix("***")
    val isCurrentBundled = remember(cleanId) {
        cleanId in listOf("theme_1", "theme_2", "theme_3", "theme_4", "theme_5", "theme_6", "theme_7", "theme_8")
    }

    val isCurrentImported = remember(cleanId, importedTheme) {
        importedTheme != null && (cleanId == importedTheme!!.second || !isCurrentBundled)
    }
    val initialSelectionId = if (isCurrentImported) "imported_temp" else cleanId
    var tempSelectionId by remember(cleanId, importedTheme) { mutableStateOf(initialSelectionId) }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
        onResult = { result ->
            if (result.resultCode == Activity.RESULT_OK) {
                result.data?.data?.let { uri ->
                    try {
                        val fileName = getFileName(context, uri)
                        when (val importResult = ThemeImportManager.processThemeImport(context, uri)) {
                            is ImportResult.Success -> {
                                val themeName = importResult.parsedTheme.manifest?.optString("name")?.takeIf { it.isNotBlank() } ?: fileName
                                importedTheme = importResult.parsedTheme to themeName
                                tempSelectionId = "imported_temp"
                                onThemeSelected(importResult.parsedTheme, themeName)
                                onThemeImported()
                                context.showToast(R.string.theme_imported_successfully)
                            }
                            is ImportResult.Failure -> {
                                context.showToast(importResult.errorMessage)
                            }
                        }
                    } catch (e: Exception) {
                        Log.e("BundledThemesScreen", "Error processing theme import", e)
                        context.showToast(R.string.could_not_read_file)
                    }
                }
            }
        }
    )

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
        onResult = { result ->
            if (result.resultCode == Activity.RESULT_OK) {
                result.data?.data?.let { uri ->
                    try {
                        val newName = SettingsManager.getPrefs(context, AppConstants.APP_SETTINGS_PREFS_NAME).getString("temp_export_name", "nuevo_tema") ?: "nuevo_tema"
                        if (ThemePersistence.exportThemeToJson(context, uri, newName)) {
                            SettingsManager.saveLightThemeName(context, newName)
                            SettingsManager.saveDarkThemeName(context, newName)
                            importedTheme = null
                            onThemeImported()
                        }
                    } catch (e: Exception) {
                        Log.e("BundledThemesScreen", "Error exporting theme", e)
                        context.showToast(R.string.error_saving_theme_file)
                    }
                }
            }
        }
    )

    val applyThemeAction = { targetId: String ->
        tempSelectionId = targetId
        when (targetId) {
            "imported_temp" -> {
                importedTheme?.let { onThemeSelected(it.first, it.second) }
            }
            else -> {
                BundledThemes.themes.find { (it["themeManifest"] as Map<*, *>)["id"] == targetId }?.let { theme ->
                    val manifestObj = theme["themeManifest"] as Map<*, *>
                    val manifest = JSONObject(manifestObj)
                    val light = theme["lightTheme"]?.let { JSONObject(it as Map<*, *>) }
                    val dark = theme["darkTheme"]?.let { JSONObject(it as Map<*, *>) }
                    val id = manifestObj["id"] as String
                    onThemeSelected(ParsedTheme(manifest, light, dark), id)
                }
            }
        }
    }

    // Determinar nombre y colores del tema activo para el chip principal
    val activeThemeName: String
    val activeThemeColors: List<Color>

    val currentBundledTheme = BundledThemes.themes.find { (it["themeManifest"] as Map<*, *>)["id"] == cleanId }
    if (currentBundledTheme != null) {
        val manifest = currentBundledTheme["themeManifest"] as Map<*, *>
        activeThemeName = stringResource(id = manifest["nameRes"] as Int)

        val mapKey = if (isDark && currentBundledTheme.containsKey("darkTheme")) "darkTheme" else "lightTheme"
        val colorMap = (currentBundledTheme[mapKey] as? Map<*, *>) ?: (currentBundledTheme["lightTheme"] as Map<*, *>)

        val cCabecera = if (mapKey == "darkTheme") AppConstants.ColorKeys.DARK_CABECERA else AppConstants.ColorKeys.LIGHT_CABECERA
        val cToday = if (mapKey == "darkTheme") AppConstants.ColorKeys.DARK_TODAY_HIGHLIGHT_COLOR else AppConstants.ColorKeys.LIGHT_TODAY_HIGHLIGHT_COLOR
        val cGridBg = if (mapKey == "darkTheme") AppConstants.ColorKeys.DARK_MONTHLY_CALENDAR_GRID_BACKGROUND else AppConstants.ColorKeys.LIGHT_MONTHLY_CALENDAR_GRID_BACKGROUND
        val cGridEff = if (mapKey == "darkTheme") AppConstants.ColorKeys.DARK_MONTHLY_CALENDAR_GRID_EFFECT else AppConstants.ColorKeys.LIGHT_MONTHLY_CALENDAR_GRID_EFFECT
        val cCellBg = if (mapKey == "darkTheme") AppConstants.ColorKeys.DARK_MONTHLY_CALENDAR_TODAY_CELL_BACKGROUND else AppConstants.ColorKeys.LIGHT_MONTHLY_CALENDAR_TODAY_CELL_BACKGROUND
        val cBorder = if (mapKey == "darkTheme") AppConstants.ColorKeys.DARK_TODAY_BORDER_COLOR else AppConstants.ColorKeys.LIGHT_TODAY_BORDER_COLOR

        val cabeceraHex = colorMap[cCabecera] as? String ?: (colorMap[AppConstants.ColorKeys.LIGHT_CABECERA] as? String ?: "#0288D1")
        val todayHex = colorMap[cToday] as? String ?: (colorMap[AppConstants.ColorKeys.LIGHT_TODAY_HIGHLIGHT_COLOR] as? String ?: "#260288D1")
        val gridBgHex = colorMap[cGridBg] as? String ?: (colorMap[AppConstants.ColorKeys.LIGHT_MONTHLY_CALENDAR_GRID_BACKGROUND] as? String ?: "#0288D1")
        val gridEffHex = colorMap[cGridEff] as? String ?: (colorMap[AppConstants.ColorKeys.LIGHT_MONTHLY_CALENDAR_GRID_EFFECT] as? String ?: "#38A391")
        val todayCellHex = colorMap[cCellBg] as? String ?: (colorMap[AppConstants.ColorKeys.LIGHT_MONTHLY_CALENDAR_TODAY_CELL_BACKGROUND] as? String ?: (if (isDark) "#FF003341" else "#FFFFFFFF"))
        val todayBorderHex = colorMap[cBorder] as? String ?: (colorMap[AppConstants.ColorKeys.LIGHT_TODAY_BORDER_COLOR] as? String ?: (if (isDark) "#FFFFFFFF" else "#FF000000"))

        val parsedBorder = parseHexColor(todayBorderHex, Color.Black)
        val finalBorder = if (parsedBorder == Color.White) parsedBorder.copy(alpha = 0.6f) else parsedBorder

        activeThemeColors = listOf(
            parseHexColor(cabeceraHex, Color(0xFF0288D1)),
            parseHexColor(todayHex, Color(0x260288D1)),
            parseHexColor(gridBgHex, Color(0xFF0288D1)),
            parseHexColor(gridEffHex, Color(0xFF38A391)),
            parseHexColor(todayCellHex, Color.White),
            finalBorder
        )
    } else {
        activeThemeName = importedTheme?.second ?: cleanId
        val impThemeObj = if (isDark && importedTheme?.first?.darkTheme != null) {
            importedTheme?.first?.darkTheme
        } else {
            importedTheme?.first?.lightTheme
        }
        activeThemeColors = if (impThemeObj != null) {
            val cCabecera = if (isDark) AppConstants.ColorKeys.DARK_CABECERA else AppConstants.ColorKeys.LIGHT_CABECERA
            val cToday = if (isDark) AppConstants.ColorKeys.DARK_TODAY_HIGHLIGHT_COLOR else AppConstants.ColorKeys.LIGHT_TODAY_HIGHLIGHT_COLOR
            val cGridBg = if (isDark) AppConstants.ColorKeys.DARK_MONTHLY_CALENDAR_GRID_BACKGROUND else AppConstants.ColorKeys.LIGHT_MONTHLY_CALENDAR_GRID_BACKGROUND
            val cGridEff = if (isDark) AppConstants.ColorKeys.DARK_MONTHLY_CALENDAR_GRID_EFFECT else AppConstants.ColorKeys.LIGHT_MONTHLY_CALENDAR_GRID_EFFECT
            val cCellBg = if (isDark) AppConstants.ColorKeys.DARK_MONTHLY_CALENDAR_TODAY_CELL_BACKGROUND else AppConstants.ColorKeys.LIGHT_MONTHLY_CALENDAR_TODAY_CELL_BACKGROUND
            val cBorder = if (isDark) AppConstants.ColorKeys.DARK_TODAY_BORDER_COLOR else AppConstants.ColorKeys.LIGHT_TODAY_BORDER_COLOR

            val rawBorder = parseHexColor(impThemeObj.optString(cBorder).takeIf { it.isNotBlank() } ?: impThemeObj.optString(AppConstants.ColorKeys.LIGHT_TODAY_BORDER_COLOR), CalendarioTheme.colors.todayBorderColor)
            val finalCustomBorder = if (rawBorder == Color.White) rawBorder.copy(alpha = 0.6f) else rawBorder

            listOf(
                parseHexColor(impThemeObj.optString(cCabecera).takeIf { it.isNotBlank() } ?: impThemeObj.optString(AppConstants.ColorKeys.LIGHT_CABECERA), CalendarioTheme.colors.cabecera),
                parseHexColor(impThemeObj.optString(cToday).takeIf { it.isNotBlank() } ?: impThemeObj.optString(AppConstants.ColorKeys.LIGHT_TODAY_HIGHLIGHT_COLOR), CalendarioTheme.colors.todayHighlightColor),
                parseHexColor(impThemeObj.optString(cGridBg).takeIf { it.isNotBlank() } ?: impThemeObj.optString(AppConstants.ColorKeys.LIGHT_MONTHLY_CALENDAR_GRID_BACKGROUND), CalendarioTheme.colors.monthlyCalendarGridBackground),
                parseHexColor(impThemeObj.optString(cGridEff).takeIf { it.isNotBlank() } ?: impThemeObj.optString(AppConstants.ColorKeys.LIGHT_MONTHLY_CALENDAR_GRID_EFFECT), CalendarioTheme.colors.monthlyCalendarGridEffect),
                parseHexColor(impThemeObj.optString(cCellBg).takeIf { it.isNotBlank() } ?: impThemeObj.optString(AppConstants.ColorKeys.LIGHT_MONTHLY_CALENDAR_TODAY_CELL_BACKGROUND), CalendarioTheme.colors.monthlyCalendarTodayCellBackground),
                finalCustomBorder
            )
        } else {
            val rawBorder = CalendarioTheme.colors.todayBorderColor
            val finalCustomBorder = if (rawBorder == Color.White) rawBorder.copy(alpha = 0.6f) else rawBorder
            listOf(
                CalendarioTheme.colors.cabecera,
                CalendarioTheme.colors.todayHighlightColor,
                CalendarioTheme.colors.monthlyCalendarGridBackground,
                CalendarioTheme.colors.monthlyCalendarGridEffect,
                CalendarioTheme.colors.monthlyCalendarTodayCellBackground,
                finalCustomBorder
            )
        }
    }

    val shareThemeAction = {
        ThemePersistence.shareCustomThemeFile(context, activeThemeName)
    }

    AppScreen(
        title = stringResource(id = R.string.themes_v6),
        onBackClick = onBackPress,
        scrollable = true,
        actions = {
            if (!isCurrentBundled) {
                IconButton(onClick = shareThemeAction) {
                    Icon(
                        imageVector = Icons.Outlined.Share,
                        contentDescription = "Compartir tema",
                        tint = Color.White
                    )
                }
            }
            IconButton(onClick = {
                importLauncher.launch(Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                    addCategory(Intent.CATEGORY_OPENABLE)
                    type = "application/json"
                })
            }) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_folder_open_custom),
                    contentDescription = stringResource(id = R.string.cargar_label),
                    tint = Color.White
                )
            }
            IconButton(onClick = {
                showExportDialog = true
            }) {
                Icon(
                    imageVector = Icons.Outlined.Save,
                    contentDescription = stringResource(id = R.string.guardar_label),
                    tint = Color.White
                )
            }
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.Top,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Botón Chip Alargado para seleccionar tema preestablecido
            ActiveThemeChipButton(
                themeName = activeThemeName,
                colors = activeThemeColors,
                onClick = { showPresetDialog = true }
            )

            Spacer(modifier = Modifier.height(36.dp))

            // --- LOTE 1 DE OPCIONES DE COLOR (Cabecera, Fondo calendario, Efecto) ---
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(CalendarioTheme.colors.fondoSecciones)
            ) {
                // 1. Cabecera
                val headerItem = remember { ColorThemeConfig.colorThemeItems.find { it.labelRes == R.string.header_background }!! }
                val headerKey = if (isDark) headerItem.darkThemeKey else headerItem.lightThemeKey
                val headerDefault = if (isDark) headerItem.defaultDark else headerItem.defaultLight
                val headerColor = getThemeColor(headerKey, headerDefault)

                SingleColorThemeRow(
                    label = stringResource(id = headerItem.labelRes),
                    color = headerColor,
                    onClick = {
                        pendingItem = headerItem
                        showColorPicker = true
                    }
                )

                HorizontalDivider(color = CalendarioTheme.colors.settingsBackground, thickness = 1.dp)

                // 2. Fondo calendario
                val bgItem = remember { ColorThemeConfig.colorThemeItems.find { it.labelRes == R.string.calendar_background }!! }
                val bgKey = if (isDark) bgItem.darkThemeKey else bgItem.lightThemeKey
                val bgDefault = if (isDark) bgItem.defaultDark else bgItem.defaultLight
                val bgColor = getThemeColor(bgKey, bgDefault)

                SingleColorThemeRow(
                    label = stringResource(id = bgItem.labelRes),
                    color = bgColor,
                    onClick = {
                        pendingItem = bgItem
                        showColorPicker = true
                    }
                )

                HorizontalDivider(color = CalendarioTheme.colors.settingsBackground, thickness = 1.dp)

                // 3. Efecto
                val effectItem = remember { ColorThemeConfig.colorThemeItems.find { it.labelRes == R.string.effect }!! }
                val effectKey = if (isDark) effectItem.darkThemeKey else effectItem.lightThemeKey
                val effectDefault = if (isDark) effectItem.defaultDark else effectItem.defaultLight
                val effectColor = getThemeColor(effectKey, effectDefault)

                CompactGradientEffectRow(
                    label = stringResource(id = R.string.effect),
                    color1 = bgColor,
                    color2 = effectColor,
                    effectType = effectType,
                    onEffectChange = { newType ->
                        prefs.edit { putString(AppConstants.KEY_MONTHLY_CALENDAR_EFFECT_TYPE, newType) }
                        ThemePersistence.markThemeAsModified(prefs)
                        onThemeImported()
                        updateTrigger++
                    },
                    onColor2Click = {
                        pendingItem = effectItem
                        showColorPicker = true
                    },
                    onExchange = {
                        val c1 = bgColor.toArgb()
                        val c2 = effectColor.toArgb()
                        prefs.edit {
                            putInt(bgKey, c2)
                            putInt(effectKey, c1)
                        }
                        ThemePersistence.markThemeAsModified(prefs)
                        onThemeImported()
                        updateTrigger++
                    }
                )

                // 4. Fondo de pantalla
                HorizontalDivider(color = CalendarioTheme.colors.settingsBackground, thickness = 1.dp)

                val screenBgItem = remember { ColorThemeConfig.colorThemeItems.find { it.labelRes == R.string.screen_background }!! }
                val screenBgKey = if (isDark) screenBgItem.darkThemeKey else screenBgItem.lightThemeKey
                val screenBgDefault = if (isDark) screenBgItem.defaultDark else screenBgItem.defaultLight
                val screenBgColor = getThemeColor(screenBgKey, screenBgDefault)

                SingleColorThemeRow(
                    label = stringResource(id = screenBgItem.labelRes),
                    color = screenBgColor,
                    onClick = {
                        pendingItem = screenBgItem
                        showColorPicker = true
                    }
                )

                // 5. Eventos de hoy
                HorizontalDivider(color = CalendarioTheme.colors.settingsBackground, thickness = 1.dp)

                val todayListItem = remember { ColorThemeConfig.colorThemeItems.find { it.labelRes == R.string.today_highlight_list }!! }
                val todayListKey = if (isDark) todayListItem.darkThemeKey else todayListItem.lightThemeKey
                val todayListDefault = if (isDark) todayListItem.defaultDark else todayListItem.defaultLight
                val todayListColor = getThemeColor(todayListKey, todayListDefault)

                SingleColorThemeRow(
                    label = stringResource(id = todayListItem.labelRes),
                    color = todayListColor,
                    onClick = {
                        pendingItem = todayListItem
                        showColorPicker = true
                    }
                )

                // 6. Celda de mes
                HorizontalDivider(color = CalendarioTheme.colors.settingsBackground, thickness = 1.dp)

                val monthCellItem = remember { ColorThemeConfig.colorThemeItems.find { it.labelRes == R.string.current_month_cell }!! }
                val monthCellKey = if (isDark) monthCellItem.darkThemeKey else monthCellItem.lightThemeKey
                val monthCellDefault = if (isDark) monthCellItem.defaultDark else monthCellItem.defaultLight
                val monthCellColor = getThemeColor(monthCellKey, monthCellDefault)

                SingleColorThemeRow(
                    label = stringResource(id = monthCellItem.labelRes),
                    color = monthCellColor,
                    onClick = {
                        pendingItem = monthCellItem
                        showColorPicker = true
                    }
                )

                // 7. Celda de hoy
                HorizontalDivider(color = CalendarioTheme.colors.settingsBackground, thickness = 1.dp)

                val todayCellItem = remember { ColorThemeConfig.colorThemeItems.find { it.labelRes == R.string.today_cell_background }!! }
                val todayCellKey = if (isDark) todayCellItem.darkThemeKey else todayCellItem.lightThemeKey
                val todayCellDefault = if (isDark) todayCellItem.defaultDark else todayCellItem.defaultLight
                val todayCellColor = getThemeColor(todayCellKey, todayCellDefault)

                SingleColorThemeRow(
                    label = stringResource(id = todayCellItem.labelRes),
                    color = todayCellColor,
                    onClick = {
                        pendingItem = todayCellItem
                        showColorPicker = true
                    }
                )

                // 8. Borde de hoy
                HorizontalDivider(color = CalendarioTheme.colors.settingsBackground, thickness = 1.dp)

                val todayBorderItem = remember { ColorThemeConfig.colorThemeItems.find { it.labelRes == R.string.today_border_color }!! }
                val todayBorderKey = if (isDark) todayBorderItem.darkThemeKey else todayBorderItem.lightThemeKey
                val todayBorderDefault = if (isDark) todayBorderItem.defaultDark else todayBorderItem.defaultLight
                val todayBorderColor = getThemeColor(todayBorderKey, todayBorderDefault)
                val displayBorderColor = if (todayBorderColor == Color.White) todayBorderColor.copy(alpha = 0.6f) else todayBorderColor

                SingleColorThemeRow(
                    label = stringResource(id = todayBorderItem.labelRes),
                    color = displayBorderColor,
                    onClick = {
                        pendingItem = todayBorderItem
                        showColorPicker = true
                    }
                )

                // 9. Opacidad otros meses
                HorizontalDivider(color = CalendarioTheme.colors.settingsBackground, thickness = 1.dp)

                var showOthersExpand by remember { mutableStateOf(false) }
                var pendingOthersStep by remember { mutableFloatStateOf(SettingsManager.getOutOfMonthOpacityStep(context).toFloat()) }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .clickable { showOthersExpand = !showOthersExpand }
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(id = R.string.others_cell_label),
                        color = CalendarioTheme.colors.textSystem,
                        fontSize = 16.sp,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = if (showOthersExpand) Icons.Default.KeyboardArrowDown else Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = CalendarioTheme.colors.textSystem.copy(alpha = 0.3f),
                        modifier = Modifier.size(24.dp)
                    )
                }
                if (showOthersExpand) {
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Slider(
                                value = pendingOthersStep,
                                onValueChange = { 
                                    pendingOthersStep = it
                                    SettingsManager.saveOutOfMonthOpacityStep(context, it.roundToInt())
                                    ThemePersistence.markThemeAsModified(prefs)
                                    onThemeImported()
                                    updateTrigger++
                                },
                                valueRange = 0f..5f,
                                steps = 4,
                                modifier = Modifier.weight(1f),
                                colors = appSliderColors()
                            )
                            Text(
                                text = pendingOthersStep.roundToInt().toString(),
                                modifier = Modifier.width(40.dp).padding(start = 8.dp),
                                color = CalendarioTheme.colors.textSystem,
                                textAlign = TextAlign.End,
                                fontSize = 16.sp
                            )
                        }
                    }
                }
            }
        }
    }

    if (showColorPicker && pendingItem != null) {
        val item = pendingItem!!
        val key = if (isDark) item.darkThemeKey else item.lightThemeKey
        val defaultColor = if (isDark) item.defaultDark else item.defaultLight
        val currentColor = getThemeColor(key, defaultColor)

        AdvancedColorPickerDialog(
            initialColor = currentColor,
            onDismissRequest = { showColorPicker = false },
            onColorConfirm = { newColor ->
                prefs.edit { putInt(key, newColor.toArgb()) }
                ThemePersistence.markThemeAsModified(prefs)
                onThemeImported()
                updateTrigger++
                showColorPicker = false
            }
        )
    }

    if (showPresetDialog) {
        PresetThemesDialog(
            themes = BundledThemes.themes,
            selectedId = tempSelectionId,
            isDark = isDark,
            onDismissRequest = { showPresetDialog = false },
            onConfirm = { selectedId ->
                showPresetDialog = false
                applyThemeAction(selectedId)
            }
        )
    }

    if (showExportDialog) {
        val suggestedName = when {
            importedTheme != null -> importedTheme!!.second
            !isCurrentBundled -> cleanId
            else -> BundledThemes.themes.find { (it["themeManifest"] as Map<*, *>)["id"] == tempSelectionId }?.let {
                stringResource(id = (it["themeManifest"] as Map<*, *>)["nameRes"] as Int)
            } ?: "MiTema"
        }
        ExportThemeDialog(
            initialName = suggestedName,
            onDismissRequest = { showExportDialog = false },
            onConfirm = { newName ->
                showExportDialog = false
                SettingsManager.getPrefs(context, AppConstants.APP_SETTINGS_PREFS_NAME).edit { putString("temp_export_name", newName) }
                exportLauncher.launch(Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
                    addCategory(Intent.CATEGORY_OPENABLE)
                    type = "application/json"
                    putExtra(Intent.EXTRA_TITLE, "$newName.json")
                })
            }
        )
    }
}

@Composable
private fun ActiveThemeChipButton(
    themeName: String,
    colors: List<Color>,
    onClick: () -> Unit
) {
    val isBgDark = ColorUtils.calculateLuminance(CalendarioTheme.colors.fondoSecciones.toArgb()) < 0.5
    val cardBg = if (isBgDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.04f)
    val borderColor = CalendarioTheme.colors.textSystem.copy(alpha = 0.2f)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .clip(RoundedCornerShape(28.dp))
            .background(cardBg)
            .border(1.dp, borderColor, RoundedCornerShape(28.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = themeName,
            fontSize = 16.sp,
            fontWeight = FontWeight.Medium,
            color = CalendarioTheme.colors.textSystem,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).padding(end = 8.dp)
        )

        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            colors.forEach { color ->
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(color)
                )
            }
        }
    }
}

@Composable
private fun PresetThemesDialog(
    themes: List<Map<String, Any>>,
    selectedId: String,
    isDark: Boolean,
    onDismissRequest: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var tempId by remember { mutableStateOf(selectedId) }

    AppDialog(
        onDismissRequest = onDismissRequest,
        title = stringResource(id = R.string.themes_v6),
        confirmButton = {
            DialogConfirmButton(
                text = stringResource(id = R.string.accept),
                onClick = { onConfirm(tempId) }
            )
        },
        dismissButton = {
            DialogDismissButton(onDismiss = onDismissRequest)
        }
    ) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.heightIn(max = 360.dp).fillMaxWidth()
        ) {
            items(themes) { theme: Map<String, Any> ->
                val themeManifest = theme["themeManifest"] as Map<*, *>
                val themeId = themeManifest["id"] as String
                val themeResId = themeManifest["nameRes"] as Int
                val isSelected = tempId == themeId

                val mapKey = if (isDark && theme.containsKey("darkTheme")) "darkTheme" else "lightTheme"
                val colorMap = (theme[mapKey] as? Map<*, *>) ?: (theme["lightTheme"] as Map<*, *>)

                val cabeceraKey = if (mapKey == "darkTheme") AppConstants.ColorKeys.DARK_CABECERA else AppConstants.ColorKeys.LIGHT_CABECERA
                val todayKey = if (mapKey == "darkTheme") AppConstants.ColorKeys.DARK_TODAY_HIGHLIGHT_COLOR else AppConstants.ColorKeys.LIGHT_TODAY_HIGHLIGHT_COLOR
                val gridBgKey = if (mapKey == "darkTheme") AppConstants.ColorKeys.DARK_MONTHLY_CALENDAR_GRID_BACKGROUND else AppConstants.ColorKeys.LIGHT_MONTHLY_CALENDAR_GRID_BACKGROUND
                val gridEffKey = if (mapKey == "darkTheme") AppConstants.ColorKeys.DARK_MONTHLY_CALENDAR_GRID_EFFECT else AppConstants.ColorKeys.LIGHT_MONTHLY_CALENDAR_GRID_EFFECT
                val todayCellKey = if (mapKey == "darkTheme") AppConstants.ColorKeys.DARK_MONTHLY_CALENDAR_TODAY_CELL_BACKGROUND else AppConstants.ColorKeys.LIGHT_MONTHLY_CALENDAR_TODAY_CELL_BACKGROUND
                val todayBorderKey = if (mapKey == "darkTheme") AppConstants.ColorKeys.DARK_TODAY_BORDER_COLOR else AppConstants.ColorKeys.LIGHT_TODAY_BORDER_COLOR

                val cabeceraHex = colorMap[cabeceraKey] as? String ?: (colorMap[AppConstants.ColorKeys.LIGHT_CABECERA] as? String ?: "#0288D1")
                val todayHex = colorMap[todayKey] as? String ?: (colorMap[AppConstants.ColorKeys.LIGHT_TODAY_HIGHLIGHT_COLOR] as? String ?: "#260288D1")
                val gridBgHex = colorMap[gridBgKey] as? String ?: (colorMap[AppConstants.ColorKeys.LIGHT_MONTHLY_CALENDAR_GRID_BACKGROUND] as? String ?: "#0288D1")
                val gridEffHex = colorMap[gridEffKey] as? String ?: (colorMap[AppConstants.ColorKeys.LIGHT_MONTHLY_CALENDAR_GRID_EFFECT] as? String ?: "#38A391")
                val todayCellHex = colorMap[todayCellKey] as? String ?: (colorMap[AppConstants.ColorKeys.LIGHT_MONTHLY_CALENDAR_TODAY_CELL_BACKGROUND] as? String ?: (if (isDark) "#FF003341" else "#FFFFFFFF"))
                val todayBorderHex = colorMap[todayBorderKey] as? String ?: (colorMap[AppConstants.ColorKeys.LIGHT_TODAY_BORDER_COLOR] as? String ?: (if (isDark) "#FFFFFFFF" else "#FF000000"))

                val parsedBorder = parseHexColor(todayBorderHex, Color.Black)
                val finalBorderColor = if (parsedBorder == Color.White) parsedBorder.copy(alpha = 0.6f) else parsedBorder

                ThemeCardItem(
                    name = stringResource(id = themeResId),
                    isSelected = isSelected,
                    colors = listOf(
                        parseHexColor(cabeceraHex, Color(0xFF0288D1)),
                        parseHexColor(todayHex, Color(0x260288D1)),
                        parseHexColor(gridBgHex, Color(0xFF0288D1)),
                        parseHexColor(gridEffHex, Color(0xFF38A391)),
                        parseHexColor(todayCellHex, Color.White),
                        finalBorderColor
                    ),
                    onClick = { tempId = themeId }
                )
            }
        }
    }
}

@Composable
private fun ExportThemeDialog(initialName: String, onDismissRequest: () -> Unit, onConfirm: (String) -> Unit) {
    var text by remember { mutableStateOf(initialName) }
    AppDialog(
        onDismissRequest = onDismissRequest,
        title = stringResource(id = R.string.export_theme_title),
        confirmButton = { DialogConfirmButton(text = stringResource(id = R.string.export), onClick = { onConfirm(text.ifBlank { "nuevo_tema" }) }, enabled = text.isNotBlank()) },
        dismissButton = { DialogDismissButton(onDismiss = onDismissRequest) }
    ) {
        OutlinedTextField(
            value = text,
            onValueChange = { text = it },
            label = { Text(stringResource(id = R.string.theme_name)) },
            singleLine = true,
            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(capitalization = androidx.compose.ui.text.input.KeyboardCapitalization.Sentences),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun ThemeCardItem(
    name: String,
    isSelected: Boolean,
    colors: List<Color>,
    onClick: () -> Unit
) {
    val isBgDark = ColorUtils.calculateLuminance(CalendarioTheme.colors.fondoSecciones.toArgb()) < 0.5
    val borderColor = if (isSelected) CalendarioTheme.colors.cabecera else CalendarioTheme.colors.textSystem.copy(alpha = 0.15f)
    val cardBg = if (isSelected) {
        if (isBgDark) Color.White.copy(alpha = 0.05f) else Color.Black.copy(alpha = 0.05f)
    } else {
        CalendarioTheme.colors.fondoSecciones
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(cardBg)
            .border(if (isSelected) 2.dp else 1.dp, borderColor, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            colors.forEach { color ->
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(color)
                )
            }
        }

        Text(
            text = name,
            fontSize = 14.sp,
            color = CalendarioTheme.colors.textSystem,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

private fun parseHexColor(hex: String?, fallback: Color): Color {
    if (hex.isNullOrBlank()) return fallback
    return try {
        Color(hex.toColorInt())
    } catch (_: Exception) {
        fallback
    }
}

private fun getFileName(context: Context, uri: Uri): String {
    var fileName = "nombre_desconocido"
    context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
        if (cursor.moveToFirst()) {
            val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (nameIndex != -1) fileName = cursor.getString(nameIndex)
        }
    }
    return fileName.substringBeforeLast('.')
}
