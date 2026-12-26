package com.example.calendario

import com.example.calendario.database.AppDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LibraryAddCheck
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.calendario.ui.theme.CalendarioTheme
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@Composable
fun HolidayManagerScreen(
    onBackPress: () -> Unit,
    onRefresh: () -> Unit,
    initialFestivo: Festivo? = null,
    viewModel: CalendarioViewModel
) {
    val context = LocalContext.current
    val defaultCalendarName = stringResource(id = R.string.google_calendar_default_name)
    
    val uiState by viewModel.uiState.collectAsState()
    var adjustments by remember { mutableStateOf(SettingsManager.getHolidayAdjustments(context)) }
    
    LaunchedEffect(uiState.workingDayDates, uiState.eventsByDate) {
        adjustments = SettingsManager.getHolidayAdjustments(context)
    }
    
    val initialAdjustment = remember(initialFestivo, adjustments) {
        if (initialFestivo != null) {
            adjustments.find { it.date == initialFestivo.date }
        } else null
    }

    var editingAdjustment by remember { mutableStateOf(initialAdjustment) }
    var currentOriginalEventId by remember { mutableStateOf(initialAdjustment?.originalEventId ?: initialFestivo?.id) }
    var title by remember { mutableStateOf(initialAdjustment?.title ?: initialFestivo?.title ?: "") }
    var date by remember { mutableStateOf(initialAdjustment?.date ?: initialFestivo?.date ?: LocalDate.now()) }
    var isHoliday by remember { 
        mutableStateOf(
            if (initialAdjustment != null) {
                initialAdjustment.type == HolidayAdjustmentType.HOLIDAY
            } else {
                initialFestivo?.isFromHolidaySource ?: true
            }
        ) 
    }
    
    var infoMessage by remember { mutableStateOf<String?>(null) }
    val hintMsg = stringResource(id = R.string.hint_long_press_multiselect)

    LaunchedEffect(Unit) {
        infoMessage = hintMsg
    }

    LaunchedEffect(infoMessage) {
        if (infoMessage != null) {
            delay(5000.milliseconds)
            infoMessage = null
        }
    }
    
    val isFromExistingGoogleEvent = (currentOriginalEventId != null) && (currentOriginalEventId!! >= 0L)

    var showDatePicker by remember { mutableStateOf(value = false) }
    var adjustmentToDelete by remember { mutableStateOf<HolidayAdjustment?>(null) }
    var showAgendaContextWarning by remember { mutableStateOf(false) } 
    var selectedAdjustments by remember { mutableStateOf(setOf<HolidayAdjustment>()) }
    var itemsToExport by remember { mutableStateOf(emptyList<HolidayAdjustment>()) }
    var showDeleteSelectedDialog by remember { mutableStateOf(false) }
    var showDeletePastDialog by remember { mutableStateOf(false) }
    var deletePastOption by remember { mutableStateOf("before_today") }

    val exportCvoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        uri?.let {
            CvoHelper.exportHolidaysPackageToUri(context, it, itemsToExport)
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let {
            viewModel.processExternalCvo(it, autoShowAgendaPreview = false) { success, error, isAgenda ->
                if (success) {
                    if (isAgenda) {
                        showAgendaContextWarning = true
                    }
                } else if (error != null) {
                    context.showToast(error)
                }
            }
        }
    }
    
    var refTitle by remember { mutableStateOf(initialFestivo?.title ?: "") }
    var refDate by remember { mutableStateOf(initialFestivo?.date ?: LocalDate.now()) }
    var refIsHoliday by remember { 
        mutableStateOf(
            if (initialAdjustment != null) {
                initialAdjustment.type == HolidayAdjustmentType.HOLIDAY
            } else {
                initialFestivo?.isFromHolidaySource ?: true
            }
        ) 
    }

    val hasChanges by remember(title, date, isHoliday, refTitle, refDate, refIsHoliday) {
        derivedStateOf {
            (title != refTitle) || (date != refDate) || (isHoliday != refIsHoliday)
        }
    }

    val resetForm = {
        title = ""
        date = LocalDate.now()
        isHoliday = true
        currentOriginalEventId = null
        editingAdjustment = null
        refTitle = ""
        refDate = LocalDate.now()
        refIsHoliday = true
    }

    val saveAction = {
        val currentAdjustments = SettingsManager.getHolidayAdjustments(context).toMutableList()
        currentAdjustments.removeAll { it.date == date }
        
        val shouldAdd = !isFromExistingGoogleEvent || !isHoliday
        val isManual = (currentOriginalEventId == null) && !isFromExistingGoogleEvent
        if (shouldAdd) {
            currentAdjustments.add(
                HolidayAdjustment(
                    date = date,
                    type = if (isHoliday) HolidayAdjustmentType.HOLIDAY else HolidayAdjustmentType.WORKING_DAY,
                    title = title,
                    originalEventId = if (isFromExistingGoogleEvent) currentOriginalEventId else null,
                    isManual = isManual
                )
            )
        }
        
        SettingsManager.saveHolidayAdjustments(context, currentAdjustments)
        adjustments = currentAdjustments
        resetForm()
        context.showToast(R.string.holiday_updated_successfully)
        onRefresh() 
    }

    val festivoColor = if (CalendarioTheme.colors.textSundayHoliday == Color(0xFFFF0000)) Color(0xFFD32F2F) else CalendarioTheme.colors.textSundayHoliday
    val isSelectionMode = selectedAdjustments.isNotEmpty()
    val allSelected = selectedAdjustments.size == adjustments.size && adjustments.isNotEmpty()

    val activeScrollState = rememberScrollState()
    val pastScrollState = rememberScrollState()
    val today = remember { LocalDate.now() }
    val sortedAdjustments = remember(adjustments) { adjustments.sortedByDescending { it.date } }
    val (activeAdjustments, pastAdjustments) = remember(sortedAdjustments, today) {
        sortedAdjustments.partition { !it.date.isBefore(today) }
    }

    val maxActiveHeight = 325.dp
    val maxPastHeight = 200.dp

    // Scroll to active (closest upcoming holiday at the bottom)
    LaunchedEffect(activeAdjustments) {
        if (activeAdjustments.isNotEmpty()) {
            delay(50.milliseconds)
            try {
                activeScrollState.scrollTo(activeScrollState.maxValue)
            } catch (_: Exception) {}
        }
    }

    AppScreen(
        title = stringResource(id = R.string.holiday_manager_title),
        onBackClick = onBackPress,
        selectionCount = selectedAdjustments.size,
        onClearSelection = { selectedAdjustments = emptySet() },
        bannerMessage = infoMessage,
        isBannerVisible = infoMessage != null,
        bannerIcon = Icons.Default.Info,
        bannerIconColor = CalendarioTheme.colors.cabecera,
        actions = {
            if (isSelectionMode) {
                IconButton(onClick = {
                    selectedAdjustments = if (allSelected) emptySet() else adjustments.toSet()
                }) {
                    Icon(
                        imageVector = if (allSelected) Icons.Default.LibraryAddCheck else Icons.Default.SelectAll,
                        contentDescription = stringResource(id = R.string.select_all),
                        tint = Color.White
                    )
                }
                IconButton(onClick = {
                    CvoHelper.shareHolidaysPackage(context, selectedAdjustments.toList())
                }) {
                    Icon(imageVector = Icons.Outlined.Share, contentDescription = stringResource(id = R.string.share_theme_action), tint = Color.White)
                }
                val defaultExportFilename = stringResource(id = R.string.export_filename_local_holidays)
                IconButton(onClick = {
                    itemsToExport = selectedAdjustments.toList()
                    exportCvoLauncher.launch("$defaultExportFilename.cvo")
                }) {
                    Icon(painter = painterResource(id = R.drawable.ic_save_outlined), contentDescription = stringResource(id = R.string.save), tint = Color.White)
                }
                IconButton(onClick = { showDeleteSelectedDialog = true }) {
                    Icon(painter = painterResource(id = R.drawable.ic_delete_outlined), contentDescription = stringResource(id = R.string.delete), tint = Color.White)
                }
            } else {
                if (!hasChanges) {
                    var showHolidayMenu by remember { mutableStateOf(false) }
                    Box {
                        IconButton(onClick = { showHolidayMenu = true }) {
                            Icon(
                                imageVector = Icons.Default.MoreVert,
                                contentDescription = stringResource(id = R.string.more_options),
                                tint = Color.White
                            )
                        }
                        AppOverflowMenu(
                            expanded = showHolidayMenu,
                            onDismissRequest = { showHolidayMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text(stringResource(id = R.string.import_button), color = CalendarioTheme.colors.textSystem) },
                                leadingIcon = { Icon(painter = painterResource(id = R.drawable.ic_folder_open_custom), contentDescription = null, tint = CalendarioTheme.colors.textSystem) },
                                onClick = {
                                    showHolidayMenu = false
                                    importLauncher.launch(arrayOf("*/*"))
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(id = R.string.export), color = CalendarioTheme.colors.textSystem) },
                                leadingIcon = { Icon(painter = painterResource(id = R.drawable.ic_save_outlined), contentDescription = null, tint = CalendarioTheme.colors.textSystem) },
                                onClick = {
                                    showHolidayMenu = false
                                    CvoHelper.shareHolidaysPackage(context, activeAdjustments)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(id = R.string.delete_past_holidays), color = CalendarioTheme.colors.textSystem) },
                                leadingIcon = { Icon(painter = painterResource(id = R.drawable.ic_delete_outlined), contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                                onClick = {
                                    showHolidayMenu = false
                                    showDeletePastDialog = true
                                }
                            )
                        }
                    }
                }
                if (hasChanges && (editingAdjustment != null || isFromExistingGoogleEvent)) {
                    IconButton(onClick = { resetForm() }) { Icon(Icons.Default.Close, contentDescription = stringResource(id = R.string.cancel_edit), tint = Color.White) }
                }
                if (title.isNotBlank() && hasChanges) {
                    IconButton(onClick = saveAction) { Icon(Icons.Default.Check, stringResource(id = R.string.save), tint = Color.White) }
                }
                val isLocalManualAdjustment = (editingAdjustment != null && editingAdjustment!!.originalEventId == null)
                if (isLocalManualAdjustment) {
                    IconButton(onClick = { adjustmentToDelete = editingAdjustment }) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_delete_outlined),
                            contentDescription = stringResource(id = R.string.delete),
                            tint = Color.White
                        )
                    }
                }
            }
        },
        scrollable = false 
    ) {
        Column(modifier = Modifier.fillMaxSize().padding(start = 16.dp, end = 16.dp, bottom = 16.dp)) {
            // --- Editor Section (Estilo Tarjeta Unificada AddEventForm) ---
            Column(
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .background(getThemeCardBackground())
            ) {
                TextField(
                    value = title,
                    onValueChange = { if (!isFromExistingGoogleEvent) title = it },
                    placeholder = { Text(stringResource(id = R.string.title), color = CalendarioTheme.colors.textSystem.copy(alpha = 0.5f)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    readOnly = isFromExistingGoogleEvent,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        disabledContainerColor = Color.Transparent,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                        disabledIndicatorColor = Color.Transparent,
                        errorIndicatorColor = Color.Transparent,
                        focusedTextColor = if (isFromExistingGoogleEvent) CalendarioTheme.colors.textSystem.copy(alpha = 0.5f) else CalendarioTheme.colors.textSystem,
                        unfocusedTextColor = if (isFromExistingGoogleEvent) CalendarioTheme.colors.textSystem.copy(alpha = 0.5f) else CalendarioTheme.colors.textSystem
                    ),
                    trailingIcon = {
                        if (title.isNotBlank() && !isFromExistingGoogleEvent) {
                            IconButton(onClick = { title = "" }) {
                                Icon(Icons.Default.Clear, contentDescription = stringResource(id = R.string.clear))
                            }
                        }
                    }
                )

                HorizontalDivider(color = CalendarioTheme.colors.settingsBackground, thickness = 1.dp)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .clickable(enabled = !isFromExistingGoogleEvent) { showDatePicker = true }
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val locale = LocalConfiguration.current.locales[0]
                    val dateFormatter = remember(locale) { AppFormats.dayDateAbbr(locale) }
                    val dateText = remember(date, locale) {
                        date.format(dateFormatter).replaceFirstChar { it.uppercase(locale) }
                    }
                    Text(
                        text = dateText,
                        modifier = Modifier.weight(1f),
                        color = if (isFromExistingGoogleEvent) Color.Gray else CalendarioTheme.colors.textSystem,
                        fontWeight = FontWeight.Medium,
                        fontSize = 16.sp
                    )
                }
                


                HorizontalDivider(color = CalendarioTheme.colors.settingsBackground, thickness = 1.dp)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        stringResource(id = if (isHoliday) R.string.festivo else R.string.laborable), 
                        modifier = Modifier.weight(1f), 
                        color = if (isHoliday) festivoColor else CalendarioTheme.colors.textSystem, 
                        fontWeight = FontWeight.Bold
                    )
                    Switch(
                        checked = isHoliday,
                        onCheckedChange = { isHoliday = it },
                        colors = appSwitchColors()
                    )
                }
            }

            // --- SECCIÓN 1: FESTIVOS LOCALES ---
            SectionTitle(
                text = stringResource(id = R.string.local_holidays_label), 
                modifier = Modifier.fillMaxWidth()
            )
            
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = maxActiveHeight)
                    .clip(RoundedCornerShape(16.dp))
                    .background(getThemeCardBackground())
                    .border(1.dp, CalendarioTheme.colors.textSystem.copy(alpha = 0.15f), RoundedCornerShape(16.dp))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(activeScrollState),
                    verticalArrangement = Arrangement.spacedBy(0.dp)
                ) {
                    activeAdjustments.forEachIndexed { index, adj ->
                        val isGoogleAdjustment = adj.originalEventId != null
                        val isSelected = selectedAdjustments.contains(adj)
                        val isEditing = editingAdjustment == adj

                        val calendarName = remember(adj, uiState.eventsByDate, uiState.availableCalendars, defaultCalendarName) {
                            if (adj.isManual) {
                                null
                            } else if (adj.originalEventId != null) {
                                val allEvents = uiState.eventsByDate.values.flatten()
                                val matchingEvent = allEvents.find { it.id == adj.originalEventId }
                                val cal = if (matchingEvent != null) {
                                    uiState.availableCalendars.find { it.id == matchingEvent.calendarId }
                                } else {
                                    uiState.availableCalendars.find { 
                                        it.accountName.contains("holiday", ignoreCase = true) || 
                                        it.displayName.contains("Festivo", ignoreCase = true) || 
                                        it.displayName.contains("Holiday", ignoreCase = true) 
                                    }
                                }
                                cal?.displayName ?: defaultCalendarName
                            } else {
                                null
                            }
                        }

                        HolidayAdjustmentItem(
                            adjustment = adj,
                            isSelected = isSelected,
                            isEditing = isEditing,
                            calendarName = calendarName,
                            onSelectToggle = {
                                selectedAdjustments = if (isSelected) {
                                    selectedAdjustments - adj
                                } else {
                                    selectedAdjustments + adj
                                }
                            },
                            onClick = {
                                if (isSelectionMode) {
                                    selectedAdjustments = if (isSelected) {
                                        selectedAdjustments - adj
                                    } else {
                                        selectedAdjustments + adj
                                    }
                                } else {
                                    title = adj.title
                                    val isPastYear = adj.date.year < LocalDate.now().year
                                    if (isPastYear && !isGoogleAdjustment) {
                                        date = adj.date.withYear(LocalDate.now().year)
                                        isHoliday = true
                                        currentOriginalEventId = null
                                        editingAdjustment = null
                                        showDatePicker = true
                                    } else {
                                        date = adj.date
                                        isHoliday = adj.type == HolidayAdjustmentType.HOLIDAY
                                        currentOriginalEventId = adj.originalEventId
                                        editingAdjustment = adj
                                    }
                                    refTitle = title
                                    refDate = date
                                    refIsHoliday = isHoliday
                                }
                            },
                            festivoColor = festivoColor
                        )

                        if (index < activeAdjustments.size - 1) {
                            HorizontalDivider(
                                color = CalendarioTheme.colors.settingsBackground,
                                thickness = 1.dp
                            )
                        }
                    }
                }
            }

            // --- SECCIÓN 2: PASADOS ---
            if (pastAdjustments.isNotEmpty()) {
                SectionTitle(
                    text = stringResource(id = R.string.past_holidays_label), 
                    modifier = Modifier.fillMaxWidth(),
                    topPadding = 32.dp
                )
                
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = maxPastHeight)
                        .clip(RoundedCornerShape(16.dp))
                        .background(getThemeCardBackground())
                        .border(1.dp, CalendarioTheme.colors.textSystem.copy(alpha = 0.15f), RoundedCornerShape(16.dp))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(pastScrollState),
                        verticalArrangement = Arrangement.spacedBy(0.dp)
                    ) {
                        pastAdjustments.forEachIndexed { index, adj ->
                            val isGoogleAdjustment = adj.originalEventId != null
                            val isSelected = selectedAdjustments.contains(adj)
                            val isEditing = editingAdjustment == adj

                            val calendarName = remember(adj, uiState.eventsByDate, uiState.availableCalendars, defaultCalendarName) {
                                if (adj.isManual) {
                                    null
                                } else if (adj.originalEventId != null) {
                                    val allEvents = uiState.eventsByDate.values.flatten()
                                    val matchingEvent = allEvents.find { it.id == adj.originalEventId }
                                    val cal = if (matchingEvent != null) {
                                        uiState.availableCalendars.find { it.id == matchingEvent.calendarId }
                                    } else {
                                        uiState.availableCalendars.find { 
                                            it.accountName.contains("holiday", ignoreCase = true) || 
                                            it.displayName.contains("Festivo", ignoreCase = true) || 
                                            it.displayName.contains("Holiday", ignoreCase = true) 
                                        }
                                    }
                                    cal?.displayName ?: defaultCalendarName
                                } else {
                                    null
                                }
                            }

                            HolidayAdjustmentItem(
                                adjustment = adj,
                                isSelected = isSelected,
                                isEditing = isEditing,
                                calendarName = calendarName,
                                onSelectToggle = {
                                    selectedAdjustments = if (isSelected) {
                                        selectedAdjustments - adj
                                    } else {
                                        selectedAdjustments + adj
                                    }
                                },
                                onClick = {
                                    if (isSelectionMode) {
                                        selectedAdjustments = if (isSelected) {
                                            selectedAdjustments - adj
                                        } else {
                                            selectedAdjustments + adj
                                        }
                                    } else {
                                        title = adj.title
                                        val isPastYear = adj.date.year < LocalDate.now().year
                                        if (isPastYear && !isGoogleAdjustment) {
                                            date = adj.date.withYear(LocalDate.now().year)
                                            isHoliday = true
                                            currentOriginalEventId = null
                                            editingAdjustment = null
                                            showDatePicker = true
                                        } else {
                                            date = adj.date
                                            isHoliday = adj.type == HolidayAdjustmentType.HOLIDAY
                                            currentOriginalEventId = adj.originalEventId
                                            editingAdjustment = adj
                                        }
                                        refTitle = title
                                        refDate = date
                                        refIsHoliday = isHoliday
                                    }
                                },
                                festivoColor = festivoColor
                            )

                            if (index < pastAdjustments.size - 1) {
                                HorizontalDivider(
                                    color = CalendarioTheme.colors.settingsBackground,
                                    thickness = 1.dp
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli())
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                DialogConfirmButton(text = stringResource(id = R.string.accept), onClick = {
                    datePickerState.selectedDateMillis?.let { date = Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate() }
                    showDatePicker = false
                })
            },
            dismissButton = { DialogDismissButton { showDatePicker = false } },
            colors = DatePickerDefaults.colors(containerColor = CalendarioTheme.colors.fondoDialogos)
        ) {
            DatePicker(state = datePickerState, colors = DatePickerDefaults.colors(containerColor = CalendarioTheme.colors.fondoDialogos, titleContentColor = CalendarioTheme.colors.textSystem, headlineContentColor = CalendarioTheme.colors.textSystem, weekdayContentColor = CalendarioTheme.colors.textSystem, dayContentColor = CalendarioTheme.colors.textSystem, selectedDayContentColor = CalendarioTheme.colors.cabecera.getContrastColor(CalendarioTheme.colors.fondoDialogos), selectedDayContainerColor = CalendarioTheme.colors.cabecera, todayContentColor = CalendarioTheme.colors.cabecera, todayDateBorderColor = CalendarioTheme.colors.cabecera))
        }
    }

    if (adjustmentToDelete != null) {
        val toDelete = adjustmentToDelete!!
        val dateStr = toDelete.date.format(AppFormats.dateAbbr(LocalConfiguration.current.locales[0]))
        val holidayDeletedMsg = stringResource(id = R.string.holiday_deleted_message, dateStr, toDelete.title)

        AppDialog(
            onDismissRequest = { adjustmentToDelete = null },
            title = stringResource(id = R.string.confirm_deletion_title),
            confirmButton = {
                DialogConfirmButton(
                    text = stringResource(id = R.string.delete),
                    onClick = {
                        val newList = adjustments.toMutableList()
                        newList.remove(toDelete)
                        SettingsManager.saveHolidayAdjustments(context, newList)
                        adjustments = newList
                        context.showToast(holidayDeletedMsg)
                        onRefresh()
                        resetForm()
                        adjustmentToDelete = null
                    },
                    color = MaterialTheme.colorScheme.error
                )
            },
            dismissButton = { DialogDismissButton(onDismiss = { adjustmentToDelete = null }) }
        ) {
            val deleteMessage = if (toDelete.originalEventId != null) {
                stringResource(id = R.string.confirm_delete_adjustment)
            } else {
                stringResource(id = R.string.confirm_deletion_message, toDelete.title)
            }
            Text(
                text = deleteMessage,
                color = CalendarioTheme.colors.textSystem,
                fontSize = 16.sp
            )
        }
    }

    if (showDeletePastDialog) {
        val holidaysDeletedMsg = stringResource(id = R.string.holidays_deleted_success)
        AppDialog(
            onDismissRequest = { showDeletePastDialog = false },
            title = stringResource(id = R.string.delete_holidays_title),
            confirmButton = {
                DialogConfirmButton(
                    text = stringResource(id = R.string.delete),
                    color = MaterialTheme.colorScheme.error,
                    onClick = {
                        showDeletePastDialog = false
                        val current = SettingsManager.getHolidayAdjustments(context).toMutableList()
                        val currentYear = today.year
                        val (toRemove, toKeep) = if (deletePastOption == "before_today") {
                            current.partition { it.date.isBefore(today) }
                        } else {
                            current.partition { it.date.year < currentYear }
                        }

                        val db = AppDatabase.getDatabase(context)
                        val entitiesToArchive = toRemove.filter { it.type == HolidayAdjustmentType.HOLIDAY && it.isManual }.map { adj ->
                            com.example.calendario.database.EventEntity(
                                adn = Festivo.generateAdn(adj.date, adj.title, null),
                                googleId = 0L,
                                title = adj.title,
                                description = null,
                                date = adj.date.toString(),
                                startTime = null,
                                endTime = null,
                                isAllDay = true,
                                calendarId = -1L,
                                isFromHolidaySource = true,
                                rrule = null,
                                age = null,
                                isBirthday = false,
                                originalBirthDate = null,
                                isLongPeriod = false,
                                lane = null,
                                totalDays = 1,
                                currentDay = 1,
                                customColor = null,
                                fullStartMillis = null,
                                fullEndMillis = null,
                                repeatCount = null,
                                repeatIndex = null,
                                hasIncident = false,
                                originalId = null,
                                lastModified = System.currentTimeMillis(),
                                isDeleted = false,
                                isGhost = false
                            )
                        }
                        if (entitiesToArchive.isNotEmpty()) {
                            kotlinx.coroutines.CoroutineScope(Dispatchers.IO).launch {
                                db.calendarDao().upsertEvents(entitiesToArchive)
                            }
                        }

                        SettingsManager.saveHolidayAdjustments(context, toKeep)
                        adjustments = toKeep
                        onRefresh()
                        context.showToast(holidaysDeletedMsg)
                    }
                )
            },
            dismissButton = {
                DialogDismissButton(onDismiss = { showDeletePastDialog = false })
            }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { deletePastOption = "before_today" }
                        .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = deletePastOption == "before_today",
                        onClick = { deletePastOption = "before_today" }
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(stringResource(id = R.string.delete_before_today), color = CalendarioTheme.colors.textSystem, fontSize = 14.sp)
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { deletePastOption = "previous_years" }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = deletePastOption == "previous_years",
                        onClick = { deletePastOption = "previous_years" }
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(stringResource(id = R.string.delete_previous_years), color = CalendarioTheme.colors.textSystem, fontSize = 14.sp)
                }
            }
        }
    }

    if (showAgendaContextWarning) {
        AppDialog(
            onDismissRequest = { showAgendaContextWarning = false },
            title = stringResource(R.string.agenda_file_detected_title),
            confirmButton = {
                DialogConfirmButton(
                    text = stringResource(R.string.continue_button),
                    onClick = {
                        showAgendaContextWarning = false
                        viewModel.showAgendaImportPreview()
                    }
                )
            },
            dismissButton = {
                DialogDismissButton(
                    text = stringResource(R.string.cancel),
                    onDismiss = { showAgendaContextWarning = false }
                )
            }
        ) {
            Text(stringResource(R.string.agenda_file_detected_message))
        }
    }

    if (showDeleteSelectedDialog && selectedAdjustments.isNotEmpty()) {
        ConfirmDeleteDialog(
            onDismissRequest = { showDeleteSelectedDialog = false },
            onConfirm = {
                val newList = adjustments.toMutableList()
                newList.removeAll(selectedAdjustments)
                SettingsManager.saveHolidayAdjustments(context, newList)
                adjustments = newList
                selectedAdjustments = emptySet()
                showDeleteSelectedDialog = false
                context.showToast(R.string.holiday_updated_successfully)
                onRefresh()
                resetForm()
            },
            title = if (selectedAdjustments.size == 1) selectedAdjustments.first().title else stringResource(R.string.holidays_count, selectedAdjustments.size)
        )
    }
}

@Composable
fun HolidayAdjustmentItem(
    adjustment: HolidayAdjustment,
    isSelected: Boolean,
    isEditing: Boolean = false,
    calendarName: String? = null,
    onSelectToggle: () -> Unit,
    onClick: () -> Unit,
    festivoColor: Color
) {
    val isPastYear = adjustment.date.year < LocalDate.now().year
    val locale = LocalConfiguration.current.locales[0]
    val dateFormatter = remember(locale) { AppFormats.dayDateAbbr(locale) }
    val formattedDate = remember(adjustment.date, locale) { 
        adjustment.date.format(dateFormatter).replaceFirstChar { it.uppercase(locale) } 
    }
    
    val itemBg = when {
        isSelected -> CalendarioTheme.colors.todayHighlightColor
        isEditing -> CalendarioTheme.colors.fondoSecciones.copy(alpha = 0.6f)
        else -> Color.Transparent
    }
    
    val itemBorder = if (isSelected) Modifier.border(1.dp, CalendarioTheme.colors.cabecera, RoundedCornerShape(12.dp)) else Modifier

    val subText = if (!calendarName.isNullOrBlank()) {
        "$formattedDate • $calendarName"
    } else {
        formattedDate
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(itemBg)
            .then(itemBorder)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onSelectToggle
            )
            .padding(vertical = 6.dp, horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy((-2).dp)
        ) {
            Text(
                text = adjustment.title,
                fontSize = 16.sp,
                color = when {
                    isPastYear -> CalendarioTheme.colors.textSystem.copy(alpha = 0.4f)
                    adjustment.type == HolidayAdjustmentType.HOLIDAY -> festivoColor
                    else -> CalendarioTheme.colors.textSystem
                },
                fontWeight = if (isSelected || isEditing) FontWeight.Bold else if (isPastYear) FontWeight.Normal else FontWeight.Medium,
                fontStyle = if (isPastYear) FontStyle.Italic else FontStyle.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subText,
                fontSize = 12.sp,
                color = CalendarioTheme.colors.textSystem.copy(alpha = 0.6f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (isSelected) {
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = null,
                tint = CalendarioTheme.colors.cabecera,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
