package com.example.calendario

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.calendario.ui.theme.CalendarioTheme
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

@OptIn(ExperimentalMaterial3Api::class)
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
    var repeatCount by remember { mutableStateOf(initialRepeatCount) }
    var selectedDays by remember { mutableStateOf(initialSelectedDays) }

    var showUntilDatePicker by remember { mutableStateOf(false) }

    val showWeeklyDays = selectedRule == RepetitionRule.WEEKLY
    val showUntilOption = selectedRule != RepetitionRule.NONE

    AppDialog(
        onDismissRequest = onDismissRequest,
        title = stringResource(id = R.string.repeat_event_title),
        confirmButton = {
            DialogConfirmButton(
                text = stringResource(id = R.string.accept),
                onClick = {
                    val finalUntil = if (showUntilOption) untilDate else null
                    val finalCount = if (showUntilOption) repeatCount else null
                    val finalDays = if (showWeeklyDays) selectedDays else emptySet()
                    onConfirm(selectedRule, finalUntil, finalCount, finalDays)
                    onDismissRequest()
                }
            )
        },
        dismissButton = { DialogDismissButton(onDismiss = onDismissRequest) }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            RepetitionRule.entries.forEach { rule ->
                val isSelected = selectedRule == rule
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isSelected) CalendarioTheme.colors.cabecera.copy(alpha = 0.12f) else Color.Transparent)
                        .clickable { selectedRule = rule }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = isSelected,
                        onClick = { selectedRule = rule },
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
            }

            if (showWeeklyDays) {
                HorizontalDivider(color = CalendarioTheme.colors.textSystem.copy(alpha = 0.15f), modifier = Modifier.padding(vertical = 4.dp))
                Text(
                    text = stringResource(id = R.string.repeat_on_days),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = CalendarioTheme.colors.cabecera
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    val daysOrder = listOf(
                        DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY,
                        DayOfWeek.THURSDAY, DayOfWeek.FRIDAY, DayOfWeek.SATURDAY, DayOfWeek.SUNDAY
                    )
                    daysOrder.forEach { day ->
                        val isDaySelected = selectedDays.contains(day)
                        val dayLetter = day.getDisplayName(java.time.format.TextStyle.NARROW, locale).take(1).uppercase()
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(if (isDaySelected) CalendarioTheme.colors.cabecera else CalendarioTheme.colors.textSystem.copy(alpha = 0.08f))
                                .clickable {
                                    selectedDays = if (isDaySelected) selectedDays - day else selectedDays + day
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = dayLetter,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isDaySelected) Color.White else CalendarioTheme.colors.textSystem
                            )
                        }
                    }
                }
            }

            if (showUntilOption) {
                HorizontalDivider(color = CalendarioTheme.colors.textSystem.copy(alpha = 0.15f), modifier = Modifier.padding(vertical = 4.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showUntilDatePicker = true }
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(id = R.string.repeat_on_date),
                        fontSize = 14.sp,
                        color = CalendarioTheme.colors.textSystem
                    )
                    Text(
                        text = untilDate?.format(dateFormatter) ?: stringResource(id = R.string.repeat_indefinite),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = CalendarioTheme.colors.cabecera
                    )
                }
            }
        }
    }

    if (showUntilDatePicker) {
        val initialPickerDate = untilDate ?: LocalDate.now().plusMonths(3)
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = initialPickerDate.atStartOfDay(ZoneId.of("UTC")).toInstant().toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { showUntilDatePicker = false },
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
                    untilDate = null
                    showUntilDatePicker = false
                }) {
                    Text(stringResource(id = R.string.repeat_indefinite))
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}
