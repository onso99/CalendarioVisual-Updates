package com.example.calendario

import androidx.activity.compose.BackHandler
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.ColorUtils
import androidx.core.net.toUri
import com.example.calendario.ui.theme.CalendarioTheme
import kotlinx.coroutines.launch

@Composable
fun EventDetailsContent(
    event: Festivo,
    calendar: CalendarInfo?,
    modifier: Modifier = Modifier,
    isHolidaySource: Boolean = event.isFromHolidaySource,
    titleOverride: String? = null,
    colorOverride: Color? = null
) {
    val context = LocalContext.current
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    val eventSettings = rememberEventKeywordSettings()
    val eventColor = colorOverride ?: event.resolveDisplayColor(eventSettings, CalendarioTheme.colors)
    val displayTitle = titleOverride ?: event.title
    val ageText = if (event.age != null && event.age > 0) " (${event.age})" else ""

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = (displayTitle.ifBlank { stringResource(id = R.string.no_title) }) + ageText,
            fontSize = 17.sp,
            color = eventColor,
            fontWeight = FontWeight.Normal
        )

        val dateStr = event.date.format(AppFormats.dateFull(LocalConfiguration.current.locales[0]))
        val timeStr = if (event.isAllDay) {
            stringResource(id = R.string.all_day_switch)
        } else if (event.startTime != null && event.endTime != null) {
            "${event.startTime} - ${event.endTime}"
        } else if (event.startTime != null) {
            event.startTime.toString()
        } else ""

        Text(
            text = "$dateStr${if (timeStr.isNotBlank()) " • $timeStr" else ""}",
            color = CalendarioTheme.colors.textSystem.copy(alpha = 0.7f),
            fontSize = 14.sp
        )

        if (calendar != null) {
            Spacer(modifier = Modifier.height(2.dp))
            val isReadOnly = !calendar.canModify
            val calendarName = calendar.displayName
            val calendarInfoText = if (isReadOnly && !isHolidaySource) {
                calendarName + " " + stringResource(id = R.string.read_only).lowercase()
            } else {
                calendarName
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (event.isGhost || (calendar.id <= 0 && isHolidaySource)) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_ghost_24),
                        contentDescription = null,
                        tint = CalendarioTheme.colors.textSystem.copy(alpha = 0.35f),
                        modifier = Modifier.size(18.dp).padding(end = 8.dp)
                    )
                }
                Text(
                    text = calendarInfoText,
                    fontSize = 12.sp,
                    color = CalendarioTheme.colors.textSystem.copy(alpha = 0.45f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (!isHolidaySource) {
            val alarmTimeStr = remember(event) { AlarmUtils.getAlarmTimeString(context, event) }
            val repetitionRule = remember(event.rrule) {
                if (event.rrule != null) {
                    RepetitionRule.entries.find { it.rrule != null && event.rrule.startsWith(it.rrule) }
                } else null
            }

            if (alarmTimeStr != null || (repetitionRule != null && repetitionRule != RepetitionRule.NONE)) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (alarmTimeStr != null) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Notifications,
                                contentDescription = null,
                                tint = CalendarioTheme.colors.textSystem.copy(alpha = 0.7f),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(id = R.string.alarm) + ": $alarmTimeStr",
                                color = CalendarioTheme.colors.textSystem.copy(alpha = 0.7f),
                                fontSize = 14.sp
                            )
                        }
                    }

                    if (repetitionRule != null && repetitionRule != RepetitionRule.NONE) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Repeat,
                                contentDescription = null,
                                tint = CalendarioTheme.colors.textSystem.copy(alpha = 0.7f),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(id = repetitionRule.displayNameRes),
                                color = CalendarioTheme.colors.textSystem.copy(alpha = 0.7f),
                                fontSize = 14.sp
                            )
                        }
                    }
                }
            }
        }

        val cleanedDesc = if (isHolidaySource) cleanHolidayDescription(event.description) else event.description
        if (!cleanedDesc.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(4.dp))
            val isLongDesc = cleanedDesc.length > 150
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 200.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 2.dp)
            ) {
                Text(
                    text = cleanedDesc,
                    color = CalendarioTheme.colors.textSystem,
                    fontSize = if (isLongDesc) 13.sp else 15.sp,
                    lineHeight = if (isLongDesc) 18.sp else 22.sp
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Start
            ) {
                IconButton(
                    onClick = {
                        scope.launch {
                            clipboard.setClipEntry(
                                androidx.compose.ui.platform.ClipEntry(
                                    android.content.ClipData.newPlainText("description", cleanedDesc)
                                )
                            )
                        }
                        context.showToast(R.string.copied_to_clipboard_msg)
                    },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.ContentCopy,
                        contentDescription = stringResource(id = R.string.copy_log_content),
                        tint = CalendarioTheme.colors.textSystem.copy(alpha = 0.7f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun ReadOnlyEventDialog(
    onDismissRequest: () -> Unit,
    festivo: Festivo,
    calendar: CalendarInfo?,
    onOpenHolidayManager: (Festivo) -> Unit,
    onRemoveFromHistory: (Festivo) -> Unit
) {
    val locale = LocalConfiguration.current.locales[0]
    val dateFormatter = remember { AppFormats.dayDateAbbr(locale) }
    val eventSettings = rememberEventKeywordSettings()
    val eventColor = festivo.resolveDisplayColor(eventSettings, CalendarioTheme.colors)

    AppDialog(
        onDismissRequest = onDismissRequest,
        title = festivo.date.format(dateFormatter).replaceFirstChar { it.titlecase(locale) },
        confirmButton = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (festivo.isFromHolidaySource) {
                    TextButton(onClick = { onDismissRequest(); onOpenHolidayManager(festivo) }, colors = ButtonDefaults.textButtonColors(contentColor = CalendarioTheme.colors.cabecera)) {
                        Text(stringResource(id = R.string.gestor_label))
                    }
                    Spacer(Modifier.width(8.dp))
                }
                DialogConfirmButton(text = stringResource(id = R.string.accept), onClick = onDismissRequest)
            }
        },
        dismissButton = {
            if (festivo.isGhost || (calendar == null && festivo.calendarId > 0)) {
                TextButton(
                    onClick = {
                        onDismissRequest()
                        onRemoveFromHistory(festivo)
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(stringResource(id = R.string.delete))
                }
            }
        }
    ) {
        SelectionContainer {
            EventDetailsContent(
                event = festivo,
                calendar = calendar,
                colorOverride = eventColor
            )
        }
    }
}

fun cleanHolidayDescription(desc: String?): String? {
    if (desc == null) return null
    return desc.lines()
        .filter { line ->
            val lower = line.lowercase()
            !lower.contains("ocultar las celebraciones") &&
            !lower.contains("hide celebrations") &&
            !lower.contains("configuración en google calendar") &&
            !lower.contains("google calendar settings")
        }
        .joinToString("\n")
        .trim()
        .takeIf { it.isNotBlank() }
}

@Composable
fun EventInfoDialog(
    event: Festivo,
    calendar: CalendarInfo?,
    canEdit: Boolean,
    onDismissRequest: () -> Unit,
    onEdit: () -> Unit,
    onConfirmDelete: () -> Unit,
    onShare: () -> Unit,
    onOpenHolidayManager: () -> Unit
) {
    val context = LocalContext.current
    val seriesPrefix = stringResource(R.string.series_prefix)
    var showDeleteConfirmation by remember(event) { mutableStateOf(false) }
    val isRecurring = event.rrule != null || event.originalId != null

    BackHandler(enabled = showDeleteConfirmation) {
        showDeleteConfirmation = false
    }

    AppDialog(
        onDismissRequest = onDismissRequest,
        title = if (showDeleteConfirmation) stringResource(id = R.string.delete_event_title) else "",
        titleTextAlign = if (showDeleteConfirmation) TextAlign.Start else null,
        titleSingleLine = showDeleteConfirmation,
        titleOffsetX = if (showDeleteConfirmation) (-24).dp else 0.dp,
        icon = if (showDeleteConfirmation) {
            {
                IconButton(
                    onClick = { showDeleteConfirmation = false },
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
        titleTrailingContent = if (!showDeleteConfirmation) {
            {
                EventInfoInlineActions(
                    event = event,
                    canEdit = canEdit,
                    onEdit = onEdit,
                    onDelete = { showDeleteConfirmation = true },
                    onShare = onShare,
                    onOpenHolidayManager = onOpenHolidayManager
                )
            }
        } else null,
        confirmButton = {
            if (showDeleteConfirmation) {
                DialogConfirmButton(
                    text = stringResource(id = R.string.delete),
                    onClick = onConfirmDelete,
                    color = MaterialTheme.colorScheme.error
                )
            } else {
                DialogConfirmButton(
                    text = stringResource(id = R.string.accept),
                    onClick = onDismissRequest,
                    isTonal = false
                )
            }
        },
        dismissButton = {}
    ) {
        if (showDeleteConfirmation) {
            val displayString = if (isRecurring) {
                buildAnnotatedString {
                    withStyle(style = SpanStyle(fontWeight = FontWeight.Bold)) { append(seriesPrefix) }
                    withStyle(style = SpanStyle(fontWeight = FontWeight.Normal)) { append(event.title) }
                }
            } else {
                buildAnnotatedString {
                    withStyle(style = SpanStyle(fontWeight = FontWeight.Normal)) { append(event.title) }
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
        } else {
            SelectionContainer {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .offset(y = (-10).dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    EventDetailsContent(
                        event = event,
                        calendar = calendar
                    )

                    if (!event.isFromHolidaySource) {
                        val detectedActions = remember(event.title, event.description) {
                            SmartActionDetector.detectActions(event.title, event.description)
                        }

                        if (detectedActions.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(2.dp))
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                detectedActions.forEach { action ->
                                    SmartActionChipRow(
                                        action = action,
                                        onExecuteAction = {
                                            try {
                                                val intent = Intent(Intent.ACTION_VIEW, action.value.toUri())
                                                context.startActivity(intent)
                                            } catch (_: Exception) {
                                                context.showToast(R.string.permission_denied_calendar)
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun EventInfoInlineActions(
    event: Festivo,
    canEdit: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onShare: () -> Unit,
    onOpenHolidayManager: () -> Unit
) {
    val isAppDark = ColorUtils.calculateLuminance(CalendarioTheme.colors.fondoDialogos.toArgb()) < 0.5
    val circleColor = CalendarioTheme.colors.cabecera.copy(alpha = if (isAppDark) 0.40f else 0.20f)
    val contentColor = CalendarioTheme.colors.textSystem

    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onShare, modifier = Modifier.size(48.dp)) {
            Box(Modifier.size(36.dp).clip(CircleShape).background(circleColor), contentAlignment = Alignment.Center) {
                Icon(Icons.Default.Share, stringResource(id = R.string.share_event), tint = contentColor, modifier = Modifier.size(20.dp))
            }
        }
        if (event.isFromHolidaySource) {
            IconButton(onClick = onOpenHolidayManager, modifier = Modifier.size(48.dp)) {
                Box(Modifier.size(36.dp).clip(CircleShape).background(circleColor), contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Celebration, stringResource(id = R.string.holiday_manager_title), tint = contentColor, modifier = Modifier.size(20.dp))
                }
            }
        } else if (canEdit) {
            IconButton(onClick = onEdit, modifier = Modifier.size(48.dp)) {
                Box(Modifier.size(36.dp).clip(CircleShape).background(circleColor), contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Edit, stringResource(id = R.string.edit_event), tint = contentColor, modifier = Modifier.size(20.dp))
                }
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(48.dp)) {
                Box(
                    Modifier.size(36.dp).clip(CircleShape).background(MaterialTheme.colorScheme.errorContainer.copy(alpha = if (isAppDark) 0.15f else 0.10f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_delete_outlined),
                        contentDescription = stringResource(id = R.string.delete_event),
                        tint = if (isAppDark) contentColor else MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun EventInfoInlineContent(
    event: Festivo,
    calendar: CalendarInfo?
) {
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 360.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        EventDetailsContent(
            event = event,
            calendar = calendar
        )

        if (!event.isFromHolidaySource) {
            val detectedActions = remember(event.title, event.description) {
                SmartActionDetector.detectActions(event.title, event.description)
            }
            if (detectedActions.isNotEmpty()) {
                Spacer(modifier = Modifier.height(2.dp))
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    detectedActions.forEach { action ->
                        SmartActionChipRow(action = action) {
                            try {
                                context.startActivity(Intent(Intent.ACTION_VIEW, action.value.toUri()))
                            } catch (_: Exception) {
                                context.showToast(R.string.permission_denied_calendar)
                            }
                        }
                    }
                }
            }
        }
    }
}

object SmartActionDetector {
    private val PHONE_REGEX = Regex("(?:\\+?\\d{1,3}[- .]?)?(?:\\(?\\d{2,4}\\)?[- .]?)?\\d{3,4}[- .]?\\d{3,4}")
    private val EMAIL_REGEX = Regex("[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}")
    private val URL_REGEX = Regex("(?:https?://|www\\.)[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}(?:/[^\\s]*)?")
    private val MAP_KEYWORDS = listOf("calle ", "c/ ", "avda ", "avenida ", "plaza ", "plza ", "paseo ", "pº ", "road ", "street ", "st. ", "ave. ")

    data class SmartAction(
        val type: ActionType,
        val value: String,
        val displayValue: String
    )

    enum class ActionType {
        PHONE,   // 1º
        EMAIL,   // 2º
        MAP,     // 3º
        WEB      // 4º
    }

    fun detectActions(title: String, description: String?): List<SmartAction> {
        val fullText = "$title ${description ?: ""}"
        val lowerText = fullText.lowercase()
        val actions = mutableListOf<SmartAction>()

        PHONE_REGEX.find(fullText)?.value?.let { raw ->
            val digits = raw.filter { it.isDigit() || it == '+' }
            if (digits.length >= 7) {
                actions.add(SmartAction(ActionType.PHONE, "tel:$digits", raw.trim()))
            }
        }

        EMAIL_REGEX.find(fullText)?.value?.let { email ->
            actions.add(SmartAction(ActionType.EMAIL, "mailto:$email", email.trim()))
        }

        val isMapLink = lowerText.contains("maps.google") ||
                        lowerText.contains("goo.gl/maps") ||
                        lowerText.contains("maps.app.goo.gl") ||
                        lowerText.contains("google.com/maps")

        if (isMapLink) {
            val mapUrl = URL_REGEX.find(fullText)?.value
            val fullMapUrl = if (mapUrl != null && !mapUrl.startsWith("http://") && !mapUrl.startsWith("https://")) "https://$mapUrl" else (mapUrl ?: "https://maps.google.com")
            actions.add(SmartAction(ActionType.MAP, fullMapUrl, mapUrl?.trim() ?: fullText.trim()))
        } else if (MAP_KEYWORDS.any { lowerText.contains(it) }) {
            val address = title.takeIf { t -> MAP_KEYWORDS.any { t.lowercase().contains(it) } }
                ?: description?.takeIf { d -> MAP_KEYWORDS.any { d.lowercase().contains(it) } }
                ?: title
            actions.add(SmartAction(ActionType.MAP, "geo:0,0?q=${Uri.encode(address)}", address.trim()))
        }

        if (!isMapLink) {
            URL_REGEX.find(fullText)?.value?.let { url ->
                val fullUrl = if (!url.startsWith("http://") && !url.startsWith("https://")) "https://$url" else url
                actions.add(SmartAction(ActionType.WEB, fullUrl, url.trim()))
            }
        }

        return actions.sortedBy { it.type.ordinal }
    }
}

@Composable
private fun SmartActionChipRow(
    action: SmartActionDetector.SmartAction,
    onExecuteAction: () -> Unit
) {
    val (iconRes, tintColor) = when (action.type) {
        SmartActionDetector.ActionType.PHONE -> Icons.Default.Phone to Color(0xFF4CAF50)
        SmartActionDetector.ActionType.EMAIL -> Icons.Default.Email to Color(0xFF2196F3)
        SmartActionDetector.ActionType.WEB -> Icons.Default.Language to Color(0xFFFF9800)
        SmartActionDetector.ActionType.MAP -> Icons.Default.Place to Color(0xFFE91E63)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, CalendarioTheme.colors.cabecera.copy(alpha = 0.70f), RoundedCornerShape(12.dp))
            .clip(RoundedCornerShape(12.dp))
            .background(CalendarioTheme.colors.cabecera.copy(alpha = 0.12f))
            .clickable(onClick = onExecuteAction)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(tintColor.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = iconRes,
                contentDescription = null,
                tint = CalendarioTheme.colors.textSystem,
                modifier = Modifier.size(18.dp)
            )
        }

        Spacer(modifier = Modifier.width(10.dp))

        Text(
            text = action.displayValue,
            color = CalendarioTheme.colors.textSystem,
            fontSize = 12.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
    }
}
