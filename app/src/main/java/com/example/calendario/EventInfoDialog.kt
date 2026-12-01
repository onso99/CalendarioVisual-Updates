package com.example.calendario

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
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.ColorUtils
import androidx.core.net.toUri
import com.example.calendario.ui.theme.CalendarioTheme

@Composable
fun ReadOnlyEventDialog(
    onDismissRequest: () -> Unit,
    festivo: Festivo,
    calendar: CalendarInfo?,
    onOpenHolidayManager: (Festivo) -> Unit,
    onRemoveFromHistory: (Festivo) -> Unit
) {
    val locale = LocalConfiguration.current.locales[0]
    val timeFormatter = remember { AppFormats.TimeShort }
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
                    colors = ButtonDefaults.textButtonColors(contentColor = Color.Red)
                ) {
                    Text(stringResource(id = R.string.delete))
                }
            }
        }
    ) {
        SelectionContainer {
            Column {
                val ageText = if (festivo.age != null && festivo.age > 0) " (${festivo.age})" else ""
                Text(
                    text = (festivo.title.ifBlank { stringResource(id = R.string.no_title) }) + ageText,
                    fontSize = 16.sp,
                    color = eventColor
                )

                Spacer(Modifier.height(8.dp))

                if (!festivo.isAllDay) {
                    Text(
                        text = "${festivo.startTime?.format(timeFormatter) ?: "--:--"} - ${festivo.endTime?.format(timeFormatter) ?: "--:--"}",
                        fontSize = 14.sp,
                        color = CalendarioTheme.colors.textSystem.copy(alpha = 0.7f)
                    )
                } else {
                    Text(
                        text = stringResource(id = R.string.all_day_switch),
                        fontSize = 14.sp,
                        color = CalendarioTheme.colors.textSystem.copy(alpha = 0.7f)
                    )
                }

                Spacer(Modifier.height(16.dp))

                val isReadOnly = calendar?.canModify == false
                val calendarName = calendar?.displayName ?: "-"
                val calendarInfoText = if (isReadOnly) {
                    stringResource(id = R.string.calendar_source, calendarName) + " " + stringResource(id = R.string.read_only).lowercase()
                } else {
                    stringResource(id = R.string.calendar_source, calendarName)
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (festivo.isGhost || (calendar == null && festivo.calendarId > 0)) {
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
    onDelete: () -> Unit,
    onShare: () -> Unit,
    onOpenHolidayManager: () -> Unit
) {
    val context = LocalContext.current
    val isAppDark = ColorUtils.calculateLuminance(CalendarioTheme.colors.fondoDialogos.toArgb()) < 0.5
    val baseAlpha = 0.20f
    val effectiveAlpha = if (isAppDark) (baseAlpha + 0.20f).coerceAtMost(0.80f) else baseAlpha

    val deleteBg = if (isAppDark) Color.Red.copy(alpha = 0.15f) else Color.Red.copy(alpha = 0.10f)
    val deleteTint = if (isAppDark) CalendarioTheme.colors.textSystem else Color(0xFFD32F2F)

    val circleColor = CalendarioTheme.colors.cabecera.copy(alpha = effectiveAlpha)
    val contentColor = CalendarioTheme.colors.textSystem

    AppDialog(
        onDismissRequest = onDismissRequest,
        title = "",
        icon = if (!event.isFromHolidaySource && canEdit) {
            {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(deleteBg)
                        .clickable(onClick = onDelete),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_delete_outlined),
                        contentDescription = stringResource(id = R.string.delete_event),
                        tint = deleteTint,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        } else null,
        titleTrailingContent = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(circleColor)
                        .clickable(onClick = onShare),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Share,
                        contentDescription = stringResource(id = R.string.share_event),
                        tint = contentColor,
                        modifier = Modifier.size(20.dp)
                    )
                }

                if (event.isFromHolidaySource) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(circleColor)
                            .clickable(onClick = onOpenHolidayManager),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Celebration,
                            contentDescription = stringResource(id = R.string.holiday_manager_title),
                            tint = contentColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                } else if (canEdit) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(circleColor)
                            .clickable(onClick = onEdit),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = stringResource(id = R.string.edit_event),
                            tint = contentColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            DialogConfirmButton(
                text = stringResource(id = R.string.accept),
                onClick = onDismissRequest,
                isTonal = false
            )
        },
        dismissButton = {}
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .offset(y = (-10).dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = event.title,
                color = CalendarioTheme.colors.textSystem,
                fontSize = 17.sp,
                fontWeight = FontWeight.Medium
            )

            val dateStr = event.date.format(AppFormats.DateFull)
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

            if (!event.isFromHolidaySource) {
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

            if (calendar != null) {
                Spacer(modifier = Modifier.height(2.dp))
                val isReadOnly = !calendar.canModify
                val calendarName = calendar.displayName
                val calendarInfoText = if (isReadOnly && !event.isFromHolidaySource) {
                    stringResource(id = R.string.calendar_source, calendarName) + " " + stringResource(id = R.string.read_only).lowercase()
                } else {
                    stringResource(id = R.string.calendar_source, calendarName)
                }
                Text(
                    text = calendarInfoText,
                    color = CalendarioTheme.colors.textSystem.copy(alpha = 0.5f),
                    fontSize = 12.sp
                )
            }

            val cleanedDesc = if (event.isFromHolidaySource) cleanHolidayDescription(event.description) else event.description
            if (!cleanedDesc.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = cleanedDesc,
                    color = CalendarioTheme.colors.textSystem,
                    fontSize = 15.sp,
                    lineHeight = 22.sp
                )
            }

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
                    Modifier.size(36.dp).clip(CircleShape).background(Color.Red.copy(alpha = if (isAppDark) 0.15f else 0.10f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_delete_outlined),
                        contentDescription = stringResource(id = R.string.delete_event),
                        tint = if (isAppDark) contentColor else Color(0xFFD32F2F),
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
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = event.title,
            color = CalendarioTheme.colors.textSystem,
            fontSize = 17.sp,
            fontWeight = FontWeight.Normal
        )

        val dateStr = event.date.format(AppFormats.DateFull)
        val timeStr = if (event.isAllDay) {
            stringResource(id = R.string.all_day_switch)
        } else if (event.startTime != null && event.endTime != null) {
            "${event.startTime} - ${event.endTime}"
        } else event.startTime?.toString().orEmpty()

        Text(
            text = "$dateStr${if (timeStr.isNotBlank()) " • $timeStr" else ""}",
            color = CalendarioTheme.colors.textSystem.copy(alpha = 0.7f),
            fontSize = 14.sp
        )

        if (!event.isFromHolidaySource) {
            val alarmTime = remember(event) { AlarmUtils.getAlarmTimeString(context, event) }
            val repetitionRule = remember(event.rrule) {
                event.rrule?.let { rule ->
                    RepetitionRule.entries.find { it.rrule != null && rule.startsWith(it.rrule) }
                }
            }
            alarmTime?.let {
                Text(
                    text = stringResource(id = R.string.alarm) + ": $it",
                    color = CalendarioTheme.colors.textSystem.copy(alpha = 0.7f),
                    fontSize = 14.sp
                )
            }
            if (repetitionRule != null && repetitionRule != RepetitionRule.NONE) {
                Text(
                    text = stringResource(id = repetitionRule.displayNameRes),
                    color = CalendarioTheme.colors.textSystem.copy(alpha = 0.7f),
                    fontSize = 14.sp
                )
            }
        }

        calendar?.let {
            val calendarInfoText = if (!it.canModify && !event.isFromHolidaySource) {
                it.displayName + " " + stringResource(id = R.string.read_only).lowercase()
            } else it.displayName
            Text(calendarInfoText, color = CalendarioTheme.colors.textSystem.copy(alpha = 0.5f), fontSize = 12.sp)
        }

        val cleanedDescription = if (event.isFromHolidaySource) cleanHolidayDescription(event.description) else event.description
        if (!cleanedDescription.isNullOrBlank()) {
            Text(cleanedDescription, color = CalendarioTheme.colors.textSystem, fontSize = 15.sp, lineHeight = 22.sp)
        }

        if (!event.isFromHolidaySource) {
            val detectedActions = remember(event.title, event.description) {
                SmartActionDetector.detectActions(event.title, event.description)
            }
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
                tint = tintColor,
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
