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
                title = "Inicio rápido",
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
                                    append("Permisos del sistema: ")
                                }
                                append("necesarios para que el programa pueda leer y mostrar los eventos, así como las notificaciones de las alarmas.")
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
                                Text("Permiso concedido:", fontSize = 13.sp, lineHeight = 18.sp, color = CalendarioTheme.colors.textSystem)
                                Box(modifier = Modifier.size(8.dp).background(Color(0xFF4CAF50), CircleShape))
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text("Permiso pendiente:", fontSize = 13.sp, lineHeight = 18.sp, color = CalendarioTheme.colors.textSystem)
                                Box(modifier = Modifier.size(8.dp).background(Color(0xFFFF9800), CircleShape))
                                Box(modifier = Modifier.size(8.dp).background(Color(0xFFF44336), CircleShape))
                                Text("(crítico)", fontSize = 13.sp, color = CalendarioTheme.colors.textSystem)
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
                            Text("Abrir Estado de Permisos", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = CalendarioTheme.colors.cabecera)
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
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = buildAnnotatedString {
                                withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) {
                                    append("Selección de calendarios: ")
                                }
                                append("seleccionar el calendario principal (favorito) de google donde se almacenarán los nuevos eventos y qué otros calendarios deben ser monitorizados.")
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
                            Text("Abrir Pantalla Calendarios", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = CalendarioTheme.colors.cabecera)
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
                                append("Verificación: ")
                            }
                            append("tras conceder los permisos se mostrará en la pantalla principal la lista de eventos obtenidos desde el calendario principal de Google. Si la lista aparece vacía pueden ser debido a que falta algún permiso por conceder, no se ha seleccionado el calendario principal de google o bien no hay eventos que mostrar en el calendario.")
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
                title = "Ajustes y Utilidades",
                icon = Icons.Default.Settings
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("• Permisos del sistema: Comprueba de un vistazo los permisos de calendario y notificaciones.", fontSize = 13.sp, lineHeight = 18.sp, color = CalendarioTheme.colors.textSystem)
                    Text("• Semana y Números: Configura el día de inicio de semana y la visibilidad de los números de semana.", fontSize = 13.sp, lineHeight = 18.sp, color = CalendarioTheme.colors.textSystem)
                    Text("• Alarmas y Avisos: Define la anticipación predeterminada de las alertas y el intervalo de posponer.", fontSize = 13.sp, lineHeight = 18.sp, color = CalendarioTheme.colors.textSystem)
                    Text("• Selección de Calendarios: Elige qué calendarios del dispositivo se muestran y cuál es tu calendario favorito.", fontSize = 13.sp, lineHeight = 18.sp, color = CalendarioTheme.colors.textSystem)
                    Text("• Apariencia y Temas: Cambia entre los temas integrados o importa tus propias paletas de colores (.json).", fontSize = 13.sp, lineHeight = 18.sp, color = CalendarioTheme.colors.textSystem)
                    Text("• Google Drive y Backups: Protege tus datos con copias de seguridad en la nube o paquetes de intercambio (.cvo).", fontSize = 13.sp, lineHeight = 18.sp, color = CalendarioTheme.colors.textSystem)
                }
            }

            // 3. Widget de Escritorio
            HelpCard(
                title = "Widget de Escritorio",
                icon = Icons.Default.Widgets
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("• Añade el widget a la pantalla de inicio de tu dispositivo Android para consultar rápidamente los próximos eventos sin abrir la aplicación.", fontSize = 13.sp, lineHeight = 18.sp, color = CalendarioTheme.colors.textSystem)
                    Text("• Personaliza el número de eventos visibles, el tamaño y los colores sincronizados con tu tema actual.", fontSize = 13.sp, lineHeight = 18.sp, color = CalendarioTheme.colors.textSystem)
                }
            }

            // 4. Eventos y Notas
            HelpCard(
                title = "Eventos y Notas",
                icon = Icons.Default.Event
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("• Pulsa sobre cualquier día del calendario mensual para crear un nuevo evento o nota diaria.", fontSize = 13.sp, lineHeight = 18.sp, color = CalendarioTheme.colors.textSystem)
                    Text("• Los eventos pueden ser únicos o repetitivos, y las notas diarias te permiten añadir recordatorios rápidos con formato enriquecido.", fontSize = 13.sp, lineHeight = 18.sp, color = CalendarioTheme.colors.textSystem)
                }
            }

            // 5. Gestor de festivos
            HelpCard(
                title = "Gestor de festivos",
                icon = Icons.Default.BeachAccess
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("• Permite marcar días específicos como festivos o laborables, diferenciando entre ajustes manuales y eventos de Google.", fontSize = 13.sp, lineHeight = 18.sp, color = CalendarioTheme.colors.textSystem)
                    Text("• Cuenta con una sección de festivos pasados organizada por años para una consulta rápida.", fontSize = 13.sp, lineHeight = 18.sp, color = CalendarioTheme.colors.textSystem)
                }
            }

            // 6. Generación de PDF
            HelpCard(
                title = "Generación de PDF",
                icon = Icons.Default.Description
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("• Exporta tu agenda mensual o anual a un documento PDF limpio y estructurado.", fontSize = 13.sp, lineHeight = 18.sp, color = CalendarioTheme.colors.textSystem)
                    Text("• Ideal para imprimir tu planificación o compartirla en formato digital.", fontSize = 13.sp, lineHeight = 18.sp, color = CalendarioTheme.colors.textSystem)
                }
            }

            // 7. Cartera (Wallet)
            HelpCard(
                title = "Cartera (Wallet)",
                icon = Icons.Default.CardMembership
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("• Almacena entradas, billetes de transporte y tarjetas digitales (.pkpass o creados a mano).", fontSize = 13.sp, lineHeight = 18.sp, color = CalendarioTheme.colors.textSystem)
                    Text("• Permite personalizar colores, logotipos y reordenar las tarjetas con pulsación larga.", fontSize = 13.sp, lineHeight = 18.sp, color = CalendarioTheme.colors.textSystem)
                    Text("• Incorpora el estándar universal de deduplicación para actualizar billetes sin duplicados.", fontSize = 13.sp, lineHeight = 18.sp, color = CalendarioTheme.colors.textSystem)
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
