package com.example.calendario

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.StickyNote2
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.ColorUtils
import com.example.calendario.ui.theme.CalendarioTheme
import java.time.LocalDate
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds
import java.time.LocalTime

@Composable
fun DayEventsDialog(
    date: LocalDate,
    events: List<Festivo>,
    note: DailyNote?,
    selectedEvent: Festivo?,
    selectedEventCalendar: CalendarInfo?,
    selectedEventCanEdit: Boolean,
    onSaveNote: (String) -> Unit,
    onDeleteNote: () -> Unit,
    availableCalendars: List<CalendarInfo>,
    onDismissRequest: () -> Unit,
    onAddEventClick: (LocalDate) -> Unit,
    onEventClick: (Festivo) -> Unit,
    onBackFromEvent: () -> Unit,
    onEditEvent: (Festivo) -> Unit,
    onDeleteEvent: (Festivo) -> Unit,
    onShareEvent: (Festivo) -> Unit,
    onOpenHolidayManager: (Festivo) -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    val seriesPrefix = stringResource(R.string.series_prefix)
    val eventSettings = rememberEventKeywordSettings()
    val locale = LocalConfiguration.current.locales[0]

    // Formato: Dia dd/mm/aa (ej: Lun 22/05/26)
    val formatter = remember { AppFormats.dayDateAbbr(locale) }
    val formattedDate = remember(date) { date.format(formatter).replaceFirstChar(Char::titlecase) }
    val isToday = date == LocalDate.now()

    var showNoteField by remember(note) { mutableStateOf(note != null) }
    var noteText by remember(note) { mutableStateOf(note?.content ?: "") }
    var showDeleteNoteConfirmation by remember { mutableStateOf(false) }
    var showDeleteEventConfirmation by remember { mutableStateOf(false) }
    val charLimit = 200

    BackHandler(
        enabled = selectedEvent != null && showDeleteEventConfirmation,
        onBack = { showDeleteEventConfirmation = false }
    )
    BackHandler(
        enabled = selectedEvent != null && !showDeleteEventConfirmation,
        onBack = onBackFromEvent
    )
    BackHandler(
        enabled = selectedEvent == null && showDeleteNoteConfirmation,
        onBack = { showDeleteNoteConfirmation = false }
    )

    LaunchedEffect(noteText) {
        if (noteText != (note?.content ?: "") && noteText.isNotBlank()) {
            delay(800.milliseconds)
            onSaveNote(noteText)
        }
    }

    val isAppDark = ColorUtils.calculateLuminance(CalendarioTheme.colors.fondoDialogos.toArgb()) < 0.5
    val baseAlpha = 0.20f
    val effectiveAlpha = if (isAppDark) (baseAlpha + 0.20f).coerceAtMost(0.80f) else baseAlpha

    AppDialog(
        onDismissRequest = onDismissRequest,
        title = when {
            selectedEvent == null -> formattedDate
            showDeleteEventConfirmation -> stringResource(id = R.string.delete_event_title)
            else -> ""
        },
        titleTextAlign = if (showDeleteEventConfirmation) TextAlign.Start else null,
        titleSingleLine = showDeleteEventConfirmation,
        titleOffsetX = if (showDeleteEventConfirmation) (-24).dp else 0.dp,
        icon = if (selectedEvent != null) {
            {
                IconButton(
                    onClick = {
                        if (showDeleteEventConfirmation) showDeleteEventConfirmation = false
                        else onBackFromEvent()
                    },
                    modifier = Modifier.offset(x = (-12).dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(id = R.string.back),
                        tint = CalendarioTheme.colors.textSystem
                    )
                }
            }
        } else null,
        titleTrailingContent = if (selectedEvent != null && !showDeleteEventConfirmation) {
            {
                EventInfoInlineActions(
                    event = selectedEvent,
                    canEdit = selectedEventCanEdit,
                    onEdit = { onEditEvent(selectedEvent) },
                    onDelete = { showDeleteEventConfirmation = true },
                    onShare = { onShareEvent(selectedEvent) },
                    onOpenHolidayManager = { onOpenHolidayManager(selectedEvent) }
                )
            }
        } else null,
        titleFontWeight = FontWeight.Normal,
        confirmButton = {
            if (selectedEvent == null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val hasNote = note != null || noteText.isNotBlank()
                    val noteIconAlpha = if (showNoteField || hasNote) 1f else 0.4f

                    IconButton(
                        onClick = { showNoteField = !showNoteField },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(CalendarioTheme.colors.cabecera.copy(alpha = effectiveAlpha)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.StickyNote2,
                                contentDescription = stringResource(id = R.string.note_label),
                                tint = CalendarioTheme.colors.textSystem.copy(alpha = noteIconAlpha),
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }

                    IconButton(
                        onClick = { onAddEventClick(date) },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(CalendarioTheme.colors.cabecera.copy(alpha = effectiveAlpha)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = stringResource(id = R.string.new_event),
                                tint = CalendarioTheme.colors.textSystem,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    Spacer(Modifier.weight(1f))
                    DialogConfirmButton(
                        text = stringResource(id = R.string.accept),
                        onClick = onDismissRequest,
                        isTonal = false
                    )
                }
            } else if (showDeleteEventConfirmation && selectedEvent != null) {
                DialogConfirmButton(
                    text = stringResource(id = R.string.delete),
                    onClick = {
                        showDeleteEventConfirmation = false
                        onDeleteEvent(selectedEvent)
                    },
                    color = MaterialTheme.colorScheme.error
                )
            } else {
                DialogConfirmButton(
                    text = stringResource(id = R.string.accept),
                    onClick = onDismissRequest,
                    isTonal = false
                )
            }
        }
    ) {
        if (showDeleteEventConfirmation && selectedEvent != null) {
            val isRecurring = selectedEvent.rrule != null || selectedEvent.originalId != null
            val displayString = if (isRecurring) {
                buildAnnotatedString {
                    withStyle(style = SpanStyle(fontWeight = FontWeight.Bold)) { append(seriesPrefix) }
                    withStyle(style = SpanStyle(fontWeight = FontWeight.Normal)) { append(selectedEvent.title) }
                }
            } else {
                buildAnnotatedString {
                    withStyle(style = SpanStyle(fontWeight = FontWeight.Normal)) { append(selectedEvent.title) }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = displayString,
                    modifier = Modifier.fillMaxWidth(),
                    fontSize = 16.sp,
                    color = CalendarioTheme.colors.textSystem
                )
                if (isRecurring) {
                    Text(
                        text = stringResource(id = R.string.confirm_recurring_deletion_message),
                        color = MaterialTheme.colorScheme.error.copy(alpha = 0.85f),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        } else if (selectedEvent != null) {
            EventInfoInlineContent(
                event = selectedEvent,
                calendar = selectedEventCalendar
            )
        } else Column {
            val workingDayDates = remember(date) {
                SettingsManager.getHolidayAdjustments(context)
                    .filter { it.type == HolidayAdjustmentType.WORKING_DAY }
                    .map { it.date }
                    .toSet()
            }
            val validEvents = remember(events, workingDayDates) {
                events.filter { !(it.isFromHolidaySource && workingDayDates.contains(date)) }
            }
            if (validEvents.isNotEmpty()) {
                val sortedEvents = remember(validEvents) {
                    validEvents.sortedWith(
                        compareBy(
                            { !it.isAllDay && it.startTime != null },
                            { it.startTime ?: LocalTime.MIN },
                            { it.title.unaccent().lowercase() }
                        )
                    )
                }
                LazyColumn(Modifier.heightIn(max = 320.dp)) {
                    items(sortedEvents, key = { it.adn }) { festivo ->
                        val eventSpecificColor = festivo.resolveDisplayColor(eventSettings, CalendarioTheme.colors)

                        val neutralColor = if (isToday) CalendarioTheme.colors.todayHighlightColor.getContrastColor(CalendarioTheme.colors.fondoDialogos) else CalendarioTheme.colors.textSystem
                        val titleColor = if (isToday) {
                            eventSpecificColor.adjustForHighlightBackground(
                                highlightBackground = CalendarioTheme.colors.todayHighlightColor,
                                normalTextColor = CalendarioTheme.colors.textSystem,
                                fallbackColor = neutralColor
                            )
                        } else {
                            eventSpecificColor
                        }

                        val displayTime = when {
                            festivo.isAllDay -> null
                            festivo.currentDay == 1 -> festivo.startTime
                            festivo.currentDay == festivo.totalDays -> festivo.endTime
                            else -> null
                        }
                        val timeText = displayTime?.format(AppFormats.TimeShort)

                        val isAlarmDismissed = AlarmUtils.isAlarmPassedOrDismissed(context, festivo)

                        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).then(if (isToday) Modifier.background(CalendarioTheme.colors.todayHighlightColor) else Modifier).clickable { onEventClick(festivo) }.padding(vertical = 4.dp), verticalAlignment = Alignment.Top) {
                            Box(Modifier.padding(top = 8.dp, start = 2.dp)) {
                                val calendarForEvent = availableCalendars.find { it.id == festivo.calendarId }
                                val colorToUse = if (festivo.customColor != null) Color(festivo.customColor) else if (calendarForEvent != null) Color(calendarForEvent.color) else Color.Transparent
                                if (festivo.isLongPeriod && festivo.lane != null) Box(Modifier.size(6.dp).background(colorToUse, RoundedCornerShape(1.5.dp)))
                                else Box(Modifier.size(6.dp).background(Color.Gray.copy(alpha = 0.6f), CircleShape).border(0.5.dp, CalendarioTheme.colors.textSystem.copy(alpha = 0.4f), CircleShape))
                            }
                            Spacer(Modifier.width(4.dp))
                            Text(buildAnnotatedString {
                                if (timeText != null) withStyle(SpanStyle(color = neutralColor)) { append("$timeText ") }
                                withStyle(SpanStyle(color = titleColor)) { append(festivo.title.ifEmpty { stringResource(R.string.no_title) } + festivo.displayAge) }
                                if (festivo.isLongPeriod) withStyle(SpanStyle(color = titleColor.copy(alpha = 0.8f), fontSize = 14.sp)) { append(festivo.displayProgress) }
                            }, fontSize = 16.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (isAlarmDismissed) {
                                    Icon(
                                        imageVector = Icons.Outlined.NotificationsOff,
                                        contentDescription = stringResource(id = R.string.alarm_dismissed),
                                        tint = Color.Gray.copy(alpha = 0.6f),
                                        modifier = Modifier.size(20.dp).padding(top = 2.dp)
                                    )
                                } else if (AlarmUtils.shouldShowAlarmIcon(context, festivo)) {
                                    Icon(
                                        imageVector = Icons.Outlined.NotificationsActive,
                                        contentDescription = null,
                                        tint = CalendarioTheme.colors.textSystem.copy(alpha = 0.6f),
                                        modifier = Modifier.size(20.dp).padding(top = 2.dp)
                                    )
                                }

                                if (festivo.hasIncident) {
                                    Text(
                                        text = " *",
                                        color = MaterialTheme.colorScheme.error,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 20.sp,
                                        modifier = Modifier.padding(start = 4.dp)
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                    }
                }
                Spacer(Modifier.height(12.dp))
            }

            AnimatedVisibility(
                visible = showNoteField,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                        .border(1.dp, CalendarioTheme.colors.textSystem.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    if (showDeleteNoteConfirmation) {
                        Text(
                            text = stringResource(id = R.string.confirm_delete_note),
                            modifier = Modifier.fillMaxWidth(),
                            fontSize = 13.sp,
                            color = CalendarioTheme.colors.textSystem
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(onClick = { showDeleteNoteConfirmation = false }) {
                                Text(stringResource(id = R.string.cancel))
                            }
                            TextButton(
                                onClick = {
                                    onDeleteNote()
                                    noteText = ""
                                    showDeleteNoteConfirmation = false
                                    showNoteField = false
                                },
                                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                            ) {
                                Text(stringResource(id = R.string.delete))
                            }
                        }
                    } else {
                        BasicTextField(
                            value = noteText,
                            onValueChange = { if (it.length <= charLimit) noteText = it },
                            modifier = Modifier.fillMaxWidth(),
                            textStyle = TextStyle(fontSize = 13.sp, color = CalendarioTheme.colors.textSystem),
                            maxLines = 4,
                            decorationBox = { innerTextField ->
                                if (noteText.isEmpty()) {
                                    Text(stringResource(id = R.string.note_hint), fontSize = 13.sp, color = CalendarioTheme.colors.textSystem.copy(alpha = 0.5f))
                                }
                                innerTextField()
                            }
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = {
                                    if (noteText.isBlank()) showNoteField = false
                                    else showDeleteNoteConfirmation = true
                                },
                                modifier = Modifier.size(24.dp)
                            ) {
                                Icon(Icons.Default.Delete, stringResource(id = R.string.delete), tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp))
                            }

                            Spacer(Modifier.weight(1f))

                            IconButton(
                                onClick = {
                                    if (noteText.isNotBlank()) {
                                        scope.launch {
                                            clipboard.setClipEntry(
                                                androidx.compose.ui.platform.ClipEntry(
                                                    android.content.ClipData.newPlainText("note", noteText)
                                                )
                                            )
                                        }
                                        context.showToast(R.string.copied_to_clipboard_msg)
                                    }
                                },
                                enabled = noteText.isNotBlank(),
                                modifier = Modifier.size(24.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ContentCopy,
                                    contentDescription = stringResource(id = R.string.copy_log_content),
                                    tint = CalendarioTheme.colors.textSystem.copy(alpha = if (noteText.isNotBlank()) 0.8f else 0.35f),
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            Spacer(Modifier.width(4.dp))

                            Text(
                                text = "${noteText.length}/$charLimit",
                                fontSize = 11.sp,
                                color = CalendarioTheme.colors.textSystem.copy(alpha = 0.6f)
                            )
                        }
                    }
                }
            }
        }

    }

}
