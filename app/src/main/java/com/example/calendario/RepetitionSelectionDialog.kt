package com.example.calendario

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.calendario.ui.theme.CalendarioTheme
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

@Composable
fun RepetitionSelectionDialog(
    initialRule: RepetitionRule,
    initialUntilDate: LocalDate?,
    initialRepeatCount: Int?,
    initialSelectedDays: Set<DayOfWeek>,
    onDismissRequest: () -> Unit,
    onConfirm: (RepetitionRule, LocalDate?, Int?, Set<DayOfWeek>) -> Unit
) {
    val locale = LocalConfiguration.current.locales[0]
    val dateFormatter = remember { AppFormats.dayDateAbbr(locale) }
    var selectedRule by remember { mutableStateOf(initialRule) }
    var untilDate by remember { mutableStateOf(initialUntilDate) }
    var repeatCountText by remember {
        mutableStateOf(initialRepeatCount?.takeIf { it in 1..365 }?.toString() ?: "")
    }
    var selectedDays by remember { mutableStateOf(initialSelectedDays) }
    var showUntilDatePicker by remember { mutableStateOf(false) }
    var endModeBeforeDatePicker by remember { mutableIntStateOf(0) }
    var endMode by remember {
        mutableIntStateOf(
            when {
                initialUntilDate != null -> 1
                initialRepeatCount != null -> 2
                initialRule != RepetitionRule.NONE -> 0
                else -> -1
            }
        )
    }

    val isRepetitionActive = selectedRule != RepetitionRule.NONE
    val density = LocalDensity.current
    val containerSize = LocalWindowInfo.current.containerSize
    val screenHeight = with(density) { containerSize.height.toDp() }
    val maxDialogContentHeight = (screenHeight - 220.dp).coerceAtLeast(320.dp)

    AppDialog(
        onDismissRequest = onDismissRequest,
        title = stringResource(id = R.string.repeat_event_title),
        confirmButton = {
            DialogConfirmButton(
                text = stringResource(id = R.string.accept),
                onClick = {
                    val finalCount = repeatCountText.toIntOrNull()
                    val hasValidEndCondition = when (endMode) {
                        0 -> true
                        1 -> untilDate != null
                        2 -> finalCount in 1..365
                        else -> false
                    }
                    val finalRule = if (isRepetitionActive && hasValidEndCondition) selectedRule else RepetitionRule.NONE
                    val finalUntil = if (finalRule != RepetitionRule.NONE && endMode == 1) untilDate else null
                    val finalRepeatCount = if (finalRule != RepetitionRule.NONE && endMode == 2) finalCount else null
                    val finalDays = if (finalRule == RepetitionRule.WEEKLY) selectedDays else emptySet()
                    onConfirm(finalRule, finalUntil, finalRepeatCount, finalDays)
                    onDismissRequest()
                }
            )
        },
        dismissButton = { DialogDismissButton(onDismiss = onDismissRequest) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = maxDialogContentHeight)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            RepetitionRule.entries.forEach { rule ->
                val isSelected = selectedRule == rule
                val selectRule = {
                    val wasRepetitionActive = selectedRule != RepetitionRule.NONE
                    selectedRule = rule
                    if ((repeatCountText.toIntOrNull() ?: 0) > 365) repeatCountText = "365"
                    if (rule == RepetitionRule.NONE) {
                        untilDate = null
                        repeatCountText = ""
                        endMode = -1
                    } else if (!wasRepetitionActive) {
                        endMode = -1
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isSelected) CalendarioTheme.colors.cabecera.copy(alpha = 0.12f) else Color.Transparent)
                        .clickable(onClick = selectRule)
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = isSelected,
                        onClick = selectRule,
                        colors = RadioButtonDefaults.colors(selectedColor = CalendarioTheme.colors.cabecera)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(id = rule.displayNameRes),
                        fontSize = 15.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                        color = CalendarioTheme.colors.textSystem
                    )
                }

                if (rule == RepetitionRule.WEEKLY && isSelected) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        val daysOrder = listOf(
                            DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY,
                            DayOfWeek.THURSDAY, DayOfWeek.FRIDAY, DayOfWeek.SATURDAY, DayOfWeek.SUNDAY
                        )
                        daysOrder.forEach { day ->
                            val isDaySelected = selectedDays.contains(day)
                            val dayLetter = day.getDisplayName(java.time.format.TextStyle.NARROW, locale).uppercase(locale)
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(if (isDaySelected) CalendarioTheme.colors.cabecera else Color.Transparent)
                                    .border(
                                        1.dp,
                                        if (isDaySelected) CalendarioTheme.colors.cabecera else CalendarioTheme.colors.textSystem.copy(alpha = 0.2f),
                                        CircleShape
                                    )
                                    .clickable {
                                        selectedDays = if (isDaySelected) {
                                            if (selectedDays.size > 1) selectedDays - day else selectedDays
                                        } else {
                                            selectedDays + day
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = dayLetter,
                                    color = if (isDaySelected) CalendarioTheme.colors.cabecera.getContrastColor(Color.White) else CalendarioTheme.colors.textSystem,
                                    fontSize = 12.sp,
                                    fontWeight = if (isDaySelected) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(4.dp))
            HorizontalDivider(color = CalendarioTheme.colors.textSystem.copy(alpha = 0.15f))
            Spacer(Modifier.height(4.dp))

            val activeAlpha = if (isRepetitionActive) 1f else 0.4f

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(enabled = isRepetitionActive) { endMode = 2 }
                    .background(if (isRepetitionActive && endMode == 2) CalendarioTheme.colors.cabecera.copy(alpha = 0.1f) else Color.Transparent)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(id = R.string.repeat_after),
                    fontSize = 15.sp,
                    color = CalendarioTheme.colors.textSystem.copy(alpha = activeAlpha)
                )
                Spacer(Modifier.width(8.dp))
                BasicTextField(
                    value = repeatCountText,
                    onValueChange = { input ->
                        val count = input.toIntOrNull()
                        if (input.isEmpty() || (input.length <= 3 && input.all(Char::isDigit) && count in 1..365)) {
                            repeatCountText = input
                        }
                    },
                    modifier = Modifier
                        .width(50.dp)
                        .height(36.dp)
                        .border(1.dp, CalendarioTheme.colors.textSystem.copy(alpha = if (isRepetitionActive) 0.35f else 0.15f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 4.dp)
                        .onFocusChanged {
                            if (it.isFocused && isRepetitionActive) endMode = 2
                        },
                    textStyle = TextStyle(
                        fontSize = 16.sp,
                        textAlign = TextAlign.Center,
                        color = CalendarioTheme.colors.textSystem.copy(alpha = activeAlpha)
                    ),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                    singleLine = true,
                    enabled = isRepetitionActive,
                    decorationBox = { innerTextField ->
                        Box(contentAlignment = Alignment.Center) { innerTextField() }
                    }
                )
                Spacer(Modifier.weight(1f))
                if (isRepetitionActive && endMode == 2) {
                    Icon(Icons.Default.Check, contentDescription = null, tint = CalendarioTheme.colors.cabecera)
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(enabled = isRepetitionActive) {
                        endModeBeforeDatePicker = endMode
                        endMode = 1
                        showUntilDatePicker = true
                    }
                    .background(if (isRepetitionActive && endMode == 1) CalendarioTheme.colors.cabecera.copy(alpha = 0.1f) else Color.Transparent)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (endMode == 1 && untilDate != null) untilDate!!.format(dateFormatter) else stringResource(id = R.string.repeat_on_date),
                    modifier = Modifier.weight(1f),
                    fontSize = 15.sp,
                    color = CalendarioTheme.colors.textSystem.copy(alpha = activeAlpha),
                    maxLines = 1
                )
                if (isRepetitionActive && endMode == 1) {
                    Icon(Icons.Default.Check, contentDescription = null, tint = CalendarioTheme.colors.cabecera)
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(enabled = isRepetitionActive) { endMode = 0 }
                    .background(if (isRepetitionActive && endMode == 0) CalendarioTheme.colors.cabecera.copy(alpha = 0.1f) else Color.Transparent)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(id = R.string.repeat_indefinite),
                    modifier = Modifier.weight(1f),
                    fontSize = 15.sp,
                    color = CalendarioTheme.colors.textSystem.copy(alpha = activeAlpha)
                )
                if (isRepetitionActive && endMode == 0) {
                    Icon(Icons.Default.Check, contentDescription = null, tint = CalendarioTheme.colors.cabecera)
                }
            }
        }
    }

    if (showUntilDatePicker) {
        val initialPickerDate = untilDate ?: LocalDate.now()
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = initialPickerDate.atStartOfDay(ZoneId.of("UTC")).toInstant().toEpochMilli()
        )
        val datePickerColors = DatePickerDefaults.colors(
            containerColor = CalendarioTheme.colors.fondoDialogos,
            titleContentColor = CalendarioTheme.colors.textSystem,
            headlineContentColor = CalendarioTheme.colors.textSystem,
            weekdayContentColor = CalendarioTheme.colors.textSystem,
            dayContentColor = CalendarioTheme.colors.textSystem,
            selectedDayContentColor = CalendarioTheme.colors.cabecera.getContrastColor(CalendarioTheme.colors.fondoDialogos),
            selectedDayContainerColor = CalendarioTheme.colors.cabecera,
            todayContentColor = CalendarioTheme.colors.cabecera,
            todayDateBorderColor = CalendarioTheme.colors.cabecera
        )
        DatePickerDialog(
            onDismissRequest = {
                showUntilDatePicker = false
                endMode = endModeBeforeDatePicker
            },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { millis ->
                        untilDate = Instant.ofEpochMilli(millis).atZone(ZoneId.of("UTC")).toLocalDate()
                    }
                    showUntilDatePicker = false
                }) {
                    Text(stringResource(id = R.string.accept))
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    showUntilDatePicker = false
                    endMode = endModeBeforeDatePicker
                }) {
                    Text(stringResource(id = R.string.cancel))
                }
            },
            colors = datePickerColors
        ) {
            DatePicker(state = datePickerState, colors = datePickerColors)
        }
    }
}
