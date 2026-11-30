package com.example.calendario

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.calendario.ui.theme.CalendarioTheme

@Composable
fun SelectCalendarsDialog(
    initialSelectedIds: Set<Long>,
    availableCalendars: List<CalendarInfo>,
    favoriteCalendarId: Long?,
    onDismissRequest: () -> Unit,
    onApplySelection: (Set<Long>) -> Unit,
    onSetFavorite: (Long) -> Unit,
    onRefreshCalendars: () -> Unit
) {
    var selectedIds by remember(initialSelectedIds) { mutableStateOf(initialSelectedIds) }
    var favoriteId by remember(favoriteCalendarId) { mutableStateOf(favoriteCalendarId) }

    AppDialog(
        onDismissRequest = onDismissRequest,
        title = stringResource(id = R.string.calendars),
        titleTrailingContent = {
            IconButton(onClick = onRefreshCalendars, modifier = Modifier.size(36.dp)) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = null,
                    tint = CalendarioTheme.colors.textSystem,
                    modifier = Modifier.size(20.dp)
                )
            }
        },
        confirmButton = {
            DialogConfirmButton(
                text = stringResource(id = R.string.accept),
                onClick = {
                    onApplySelection(selectedIds)
                    onDismissRequest()
                }
            )
        },
        dismissButton = { DialogDismissButton(onDismiss = onDismissRequest) }
    ) {
        Column {
            LazyColumn(modifier = Modifier.heightIn(max = 280.dp)) {
                items(availableCalendars) { cal ->
                    val isChecked = selectedIds.contains(cal.id)
                    val isFav = favoriteId == cal.id

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                selectedIds = if (isChecked) selectedIds - cal.id else selectedIds + cal.id
                            }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = isChecked,
                            onCheckedChange = { checked ->
                                selectedIds = if (checked) selectedIds + cal.id else selectedIds - cal.id
                            },
                            colors = CheckboxDefaults.colors(
                                checkedColor = CalendarioTheme.colors.cabecera
                            )
                        )

                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(Color(cal.color))
                        )

                        Spacer(modifier = Modifier.width(8.dp))

                        Text(
                            text = cal.displayName,
                            fontSize = 15.sp,
                            color = CalendarioTheme.colors.textSystem,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        IconButton(
                            onClick = {
                                favoriteId = cal.id
                                onSetFavorite(cal.id)
                            },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = if (isFav) Icons.Default.Star else Icons.Outlined.StarBorder,
                                contentDescription = "Favorito",
                                tint = if (isFav) Color(0xFFFFB300) else CalendarioTheme.colors.textSystem.copy(alpha = 0.4f),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SelectWidgetCalendarsDialog(
    appActiveCalendars: List<CalendarInfo>,
    initialSelectedIds: Set<Long>,
    currentFavoriteId: Long?,
    onApply: (Set<Long>) -> Unit,
    onDismissRequest: () -> Unit
) {
    var tempSelectedIds by remember(initialSelectedIds) { mutableStateOf(initialSelectedIds) }

    AppDialog(
        onDismissRequest = onDismissRequest,
        title = stringResource(id = R.string.widget_selected_calendars_label),
        confirmButton = {
            DialogConfirmButton(
                text = stringResource(id = R.string.accept),
                onClick = {
                    onApply(tempSelectedIds)
                    onDismissRequest()
                }
            )
        },
        dismissButton = { DialogDismissButton(onDismiss = onDismissRequest) }
    ) {
        Column {
            Text(
                text = stringResource(id = R.string.widget_calendars_description),
                fontSize = 13.sp,
                color = CalendarioTheme.colors.textSystem.copy(alpha = 0.7f),
                modifier = Modifier.padding(bottom = 12.dp)
            )

            LazyColumn(modifier = Modifier.heightIn(max = 260.dp)) {
                items(appActiveCalendars) { cal ->
                    val isChecked = tempSelectedIds.contains(cal.id)
                    val isFav = currentFavoriteId == cal.id

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                tempSelectedIds = if (isChecked) tempSelectedIds - cal.id else tempSelectedIds + cal.id
                            }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = isChecked,
                            onCheckedChange = { checked ->
                                tempSelectedIds = if (checked) tempSelectedIds + cal.id else tempSelectedIds - cal.id
                            },
                            colors = CheckboxDefaults.colors(
                                checkedColor = CalendarioTheme.colors.cabecera
                            )
                        )

                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(Color(cal.color))
                        )

                        Spacer(modifier = Modifier.width(8.dp))

                        Text(
                            text = cal.displayName,
                            fontSize = 15.sp,
                            color = CalendarioTheme.colors.textSystem,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        if (isFav) {
                            Icon(
                                imageVector = Icons.Default.Star,
                                contentDescription = "Favorito",
                                tint = Color(0xFFFFB300),
                                modifier = Modifier.size(18.dp).padding(end = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SelectCalendarDialog(
    calendars: List<CalendarInfo>,
    currentSelection: CalendarInfo?,
    onCalendarSelected: (CalendarInfo) -> Unit,
    onDismissRequest: () -> Unit
) {
    AppDialog(
        onDismissRequest = onDismissRequest,
        title = stringResource(id = R.string.select_calendar_title),
        confirmButton = { DialogConfirmButton(text = stringResource(id = R.string.cancel), onClick = onDismissRequest) }
    ) {
        LazyColumn(modifier = Modifier.heightIn(max = 280.dp)) {
            items(calendars) { cal ->
                val isSelected = currentSelection?.id == cal.id

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isSelected) CalendarioTheme.colors.cabecera.copy(alpha = 0.12f) else Color.Transparent)
                        .clickable {
                            onCalendarSelected(cal)
                            onDismissRequest()
                        }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(Color(cal.color))
                    )

                    Spacer(modifier = Modifier.width(12.dp))

                    Text(
                        text = cal.displayName,
                        fontSize = 15.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                        color = CalendarioTheme.colors.textSystem,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
