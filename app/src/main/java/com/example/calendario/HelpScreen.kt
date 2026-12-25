package com.example.calendario

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.calendario.ui.theme.CalendarioTheme

@Composable
fun HelpScreen(
    onBackPress: () -> Unit,
    onOpenPermissions: () -> Unit = {},
    onOpenCalendars: () -> Unit = {}
) {
    val context = LocalContext.current
    val hasReadCalendar = remember {
        android.content.pm.PackageManager.PERMISSION_GRANTED == androidx.core.content.ContextCompat.checkSelfPermission(
            context,
            android.Manifest.permission.READ_CALENDAR
        )
    }
    val hasCalendars = remember {
        loadAvailableCalendarsSync(context).isNotEmpty()
    }
    val needsSetup = !hasReadCalendar || !hasCalendars

    AppScreen(
        title = stringResource(id = R.string.help),
        onBackClick = onBackPress
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Inicio rápido
            HelpCard(
                title = stringResource(id = R.string.help_quick_start_title),
                icon = Icons.Default.RocketLaunch,
                initiallyExpanded = needsSetup
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    // 1. Permisos del sistema
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp, horizontal = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = buildAnnotatedString {
                                withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) {
                                    append(stringResource(id = R.string.help_quick_start_perm_title))
                                    append(": ")
                                }
                                append(stringResource(id = R.string.help_quick_start_perm_desc))
                            },
                            fontSize = 13.sp,
                            lineHeight = 18.sp,
                            color = CalendarioTheme.colors.textSystem
                        )

                        Column(
                            modifier = Modifier.padding(start = 16.dp, top = 2.dp),
                            verticalArrangement = Arrangement.spacedBy(0.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(stringResource(id = R.string.help_quick_start_perm_granted_label), fontSize = 13.sp, lineHeight = 18.sp, color = CalendarioTheme.colors.textSystem)
                                Box(modifier = Modifier.size(8.dp).background(Color(0xFF4CAF50), CircleShape))
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(stringResource(id = R.string.help_quick_start_perm_pending_label), fontSize = 13.sp, lineHeight = 18.sp, color = CalendarioTheme.colors.textSystem)
                                Box(modifier = Modifier.size(8.dp).background(Color(0xFFFF9800), CircleShape))
                                Box(modifier = Modifier.size(8.dp).background(Color(0xFFF44336), CircleShape))
                                Text(stringResource(id = R.string.help_quick_start_perm_critical_tag), fontSize = 13.sp, color = CalendarioTheme.colors.textSystem)
                            }
                        }

                        Row(
                            modifier = Modifier
                                .align(Alignment.End)
                                .offset(y = (-4).dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onOpenPermissions() }
                                .padding(horizontal = 4.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(stringResource(id = R.string.help_action_open_permissions), fontSize = 12.sp, fontWeight = FontWeight.Medium, color = CalendarioTheme.colors.cabecera)
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                contentDescription = null,
                                tint = CalendarioTheme.colors.cabecera,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }

                    // 2. Selección de calendarios
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp, horizontal = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = buildAnnotatedString {
                                withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) {
                                    append(stringResource(id = R.string.help_quick_start_cal_title))
                                    append(": ")
                                }
                                append(stringResource(id = R.string.help_quick_start_cal_desc))
                            },
                            fontSize = 13.sp,
                            lineHeight = 18.sp,
                            color = CalendarioTheme.colors.textSystem
                        )

                        Row(
                            modifier = Modifier
                                .align(Alignment.End)
                                .offset(y = (-4).dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onOpenCalendars() }
                                .padding(horizontal = 4.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(stringResource(id = R.string.help_action_open_calendars), fontSize = 12.sp, fontWeight = FontWeight.Medium, color = CalendarioTheme.colors.cabecera)
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                contentDescription = null,
                                tint = CalendarioTheme.colors.cabecera,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }

                    // 3. Verificación
                    Text(
                        text = buildAnnotatedString {
                            withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) {
                                append(stringResource(id = R.string.help_quick_start_ver_title))
                                append(": ")
                            }
                            append(stringResource(id = R.string.help_quick_start_ver_desc))
                        },
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                        color = CalendarioTheme.colors.textSystem,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                    )
                }
            }

            // 2. Ajustes y Utilidades
            HelpCard(
                title = stringResource(id = R.string.help_card_settings_title),
                icon = Icons.Default.Settings
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = buildAnnotatedString {
                            withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) {
                                append(stringResource(id = R.string.help_settings_perm_title))
                                append(": ")
                            }
                            append(stringResource(id = R.string.help_settings_perm_desc))
                        },
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                        color = CalendarioTheme.colors.textSystem,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )

                    Text(
                        text = buildAnnotatedString {
                            withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) {
                                append(stringResource(id = R.string.help_settings_week_title))
                                append(": ")
                            }
                            append(stringResource(id = R.string.help_settings_week_desc))
                        },
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                        color = CalendarioTheme.colors.textSystem,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )

                    Text(
                        text = buildAnnotatedString {
                            withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) {
                                append(stringResource(id = R.string.help_settings_alarm_title))
                                append(": ")
                            }
                            append(stringResource(id = R.string.help_settings_alarm_desc))
                        },
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                        color = CalendarioTheme.colors.textSystem,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )

                    Text(
                        text = buildAnnotatedString {
                            withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) {
                                append(stringResource(id = R.string.help_settings_series_title))
                                append(": ")
                            }
                            append(stringResource(id = R.string.help_settings_series_desc))
                        },
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                        color = CalendarioTheme.colors.textSystem,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )

                    Text(
                        text = buildAnnotatedString {
                            withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) {
                                append(stringResource(id = R.string.help_settings_special_title))
                                append(": ")
                            }
                            append(stringResource(id = R.string.help_settings_special_desc))
                        },
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                        color = CalendarioTheme.colors.textSystem,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )

                    Text(
                        text = buildAnnotatedString {
                            withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) {
                                append(stringResource(id = R.string.help_settings_backup_title))
                                append(": ")
                            }
                            append(stringResource(id = R.string.help_settings_backup_desc))
                        },
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                        color = CalendarioTheme.colors.textSystem,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )

                    Text(
                        text = buildAnnotatedString {
                            withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) {
                                append(stringResource(id = R.string.help_settings_tools_title))
                                append(": ")
                            }
                            append(stringResource(id = R.string.help_settings_tools_desc))
                        },
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                        color = CalendarioTheme.colors.textSystem,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }
            }

            // 3. Widget de Escritorio
            HelpCard(
                title = stringResource(id = R.string.help_card_widget_title),
                icon = Icons.Default.Widgets
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    // Calendarios
                    Text(
                        text = buildAnnotatedString {
                            withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) {
                                append(stringResource(id = R.string.help_widget_cal_title))
                                append(": ")
                            }
                            append(stringResource(id = R.string.help_widget_cal_desc))
                        },
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                        color = CalendarioTheme.colors.textSystem,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )

                    // Número de eventos
                    Text(
                        text = buildAnnotatedString {
                            withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) {
                                append(stringResource(id = R.string.help_widget_count_title))
                                append(": ")
                            }
                            append(stringResource(id = R.string.help_widget_count_desc))
                        },
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                        color = CalendarioTheme.colors.textSystem,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )

                    // Estilo
                    Text(
                        text = buildAnnotatedString {
                            withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) {
                                append(stringResource(id = R.string.help_widget_style_title))
                                append(": ")
                            }
                            append(stringResource(id = R.string.help_widget_style_desc))
                        },
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                        color = CalendarioTheme.colors.textSystem,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }
            }

            // 4. Eventos y Notas
            HelpCard(
                title = stringResource(id = R.string.help_card_events_title),
                icon = Icons.Default.Event
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    // Eventos
                    Text(
                        text = buildAnnotatedString {
                            withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) {
                                append(stringResource(id = R.string.help_events_event_title))
                                append(": ")
                            }
                            append(stringResource(id = R.string.help_events_event_desc))
                        },
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                        color = CalendarioTheme.colors.textSystem,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )

                    // Notas
                    Text(
                        text = buildAnnotatedString {
                            withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) {
                                append(stringResource(id = R.string.help_events_notes_title))
                                append(": ")
                            }
                            append(stringResource(id = R.string.help_events_notes_desc))
                        },
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                        color = CalendarioTheme.colors.textSystem,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )

                    // Multiselección
                    Text(
                        text = buildAnnotatedString {
                            withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) {
                                append(stringResource(id = R.string.help_events_multi_title))
                                append(": ")
                            }
                            append(stringResource(id = R.string.help_events_multi_desc))
                        },
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                        color = CalendarioTheme.colors.textSystem,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )

                    // Buscar
                    Text(
                        text = buildAnnotatedString {
                            withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) {
                                append(stringResource(id = R.string.help_events_search_title))
                                append(": ")
                            }
                            append(stringResource(id = R.string.help_events_search_desc))
                        },
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                        color = CalendarioTheme.colors.textSystem,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )

                    // Filtro de lista
                    val filterIconInline = mapOf(
                        "filter_icon" to InlineTextContent(
                            Placeholder(
                                width = 16.sp,
                                height = 16.sp,
                                placeholderVerticalAlign = PlaceholderVerticalAlign.Center
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Default.KeyboardDoubleArrowUp,
                                contentDescription = null,
                                tint = CalendarioTheme.colors.textSystem,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    )

                    Text(
                        text = buildAnnotatedString {
                            withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) {
                                append(stringResource(id = R.string.help_events_filter_title))
                                append(": ")
                            }
                            appendInlineContent("filter_icon", "[icon]")
                            append(" ")
                            append(stringResource(id = R.string.help_events_filter_desc))
                        },
                        inlineContent = filterIconInline,
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                        color = CalendarioTheme.colors.textSystem,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }
            }

            // 5. Gestor de festivos
            HelpCard(
                title = stringResource(id = R.string.help_card_holidays_title),
                icon = Icons.Default.BeachAccess
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    // Festivos locales
                    Text(
                        text = buildAnnotatedString {
                            withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) {
                                append(stringResource(id = R.string.help_holidays_local_title))
                                append(": ")
                            }
                            append(stringResource(id = R.string.help_holidays_local_desc))
                        },
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                        color = CalendarioTheme.colors.textSystem,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )

                    // Marcar laborables
                    Text(
                        text = buildAnnotatedString {
                            withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) {
                                append(stringResource(id = R.string.help_holidays_work_title))
                                append(": ")
                            }
                            append(stringResource(id = R.string.help_holidays_work_desc))
                        },
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                        color = CalendarioTheme.colors.textSystem,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )

                    // Multiselección
                    Text(
                        text = buildAnnotatedString {
                            withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) {
                                append(stringResource(id = R.string.help_holidays_multi_title))
                                append(": ")
                            }
                            append(stringResource(id = R.string.help_holidays_multi_desc))
                        },
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                        color = CalendarioTheme.colors.textSystem,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }
            }

            // 6. Generación de PDF
            HelpCard(
                title = stringResource(id = R.string.help_card_pdf_title),
                icon = Icons.Default.Description
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    // Contenido
                    Text(
                        text = buildAnnotatedString {
                            withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) {
                                append(stringResource(id = R.string.help_pdf_content_title))
                                append(": ")
                            }
                            append(stringResource(id = R.string.help_pdf_content_desc))
                        },
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                        color = CalendarioTheme.colors.textSystem,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )

                    // Formato
                    Text(
                        text = buildAnnotatedString {
                            withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) {
                                append(stringResource(id = R.string.help_pdf_format_title))
                                append(": ")
                            }
                            append(stringResource(id = R.string.help_pdf_format_desc))
                        },
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                        color = CalendarioTheme.colors.textSystem,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }
            }

            // 7. Cartera (Wallet)
            HelpCard(
                title = stringResource(id = R.string.help_card_wallet_title),
                icon = Icons.Default.CardMembership
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    // Eventos
                    Text(
                        text = buildAnnotatedString {
                            withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) {
                                append(stringResource(id = R.string.help_wallet_events_title))
                                append(": ")
                            }
                            append(stringResource(id = R.string.help_wallet_events_desc))
                        },
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                        color = CalendarioTheme.colors.textSystem,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )

                    // Permanentes
                    Text(
                        text = buildAnnotatedString {
                            withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) {
                                append(stringResource(id = R.string.help_wallet_perm_title))
                                append(": ")
                            }
                            append(stringResource(id = R.string.help_wallet_perm_desc))
                        },
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                        color = CalendarioTheme.colors.textSystem,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )

                    // Caducados
                    Text(
                        text = buildAnnotatedString {
                            withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) {
                                append(stringResource(id = R.string.help_wallet_expired_title))
                                append(": ")
                            }
                            append(stringResource(id = R.string.help_wallet_expired_desc))
                        },
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                        color = CalendarioTheme.colors.textSystem,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun HelpCard(
    title: String,
    icon: ImageVector,
    initiallyExpanded: Boolean = false,
    actionText: String? = null,
    onActionClick: () -> Unit = {},
    content: @Composable () -> Unit
) {
    var isExpanded by remember { mutableStateOf(initiallyExpanded) }
    val cardBg = getThemeCardBackground()
    val borderColor = CalendarioTheme.colors.textSystem.copy(alpha = 0.15f)
    val titleColor = lerp(
        start = CalendarioTheme.colors.cabecera,
        stop = CalendarioTheme.colors.textSystem,
        fraction = 0.3f
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(cardBg)
            .border(1.dp, borderColor, RoundedCornerShape(16.dp))
            .clickable { isExpanded = !isExpanded }
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = titleColor,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = title,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = titleColor,
                modifier = Modifier.weight(1f)
            )
            Icon(
                imageVector = Icons.Default.KeyboardArrowDown,
                contentDescription = null,
                tint = titleColor.copy(alpha = 0.7f),
                modifier = Modifier
                    .size(24.dp)
                    .rotate(if (isExpanded) 180f else 0f)
            )
        }

        AnimatedVisibility(
            visible = isExpanded,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp)
            ) {
                HorizontalDivider(
                    color = CalendarioTheme.colors.settingsBackground,
                    thickness = 1.dp,
                    modifier = Modifier.padding(bottom = 12.dp)
                )
                content()

                if (actionText != null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = onActionClick,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = CalendarioTheme.colors.cabecera),
                        border = BorderStroke(1.dp, CalendarioTheme.colors.cabecera.copy(alpha = 0.5f)),
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text(actionText, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }
    }
}
