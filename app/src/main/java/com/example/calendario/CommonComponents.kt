package com.example.calendario

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.core.graphics.ColorUtils
import androidx.core.graphics.toColorInt
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.calendario.ui.theme.CalendarioTheme
import java.time.LocalDate

enum class SearchScope { MONTH, YEAR }

object AppLayout {
    val BannerHeight = 32.dp
    val ScreenHorizontalPadding = 16.dp
    val TopToSectionPadding = 0.dp 
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppScreen(
    title: String,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {},
    selectionCount: Int = 0, 
    onClearSelection: () -> Unit = {}, 
    bannerMessage: String? = null,
    isBannerVisible: Boolean = false,
    bannerIcon: ImageVector? = null,
    bannerIconColor: Color = Color.Unspecified,
    topBarExtension: @Composable (() -> Unit)? = null, 
    scrollable: Boolean = true,
    titleFontSize: TextUnit = 20.sp,
    content: @Composable (ColumnScope) -> Unit
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { 
                    if (selectionCount > 0) {
                        Text(
                            text = selectionCount.toString(),
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                            color = Color.White
                        )
                    } else {
                        Text(
                            text = title, 
                            fontWeight = FontWeight.Bold, 
                            fontSize = titleFontSize,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        ) 
                    }
                },
                navigationIcon = {
                    if (selectionCount > 0) {
                        IconButton(onClick = onClearSelection) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_close_outlined),
                                contentDescription = stringResource(id = R.string.close),
                                tint = Color.White
                            )
                        }
                    } else {
                        IconButton(onClick = onBackClick) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(id = R.string.back))
                        }
                    }
                },
                actions = actions,
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = CalendarioTheme.colors.cabecera,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White,
                    actionIconContentColor = Color.White
                )
            )
        },
        containerColor = CalendarioTheme.colors.settingsBackground
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(AppLayout.BannerHeight),
                contentAlignment = Alignment.Center
            ) {
                if (topBarExtension != null) {
                    topBarExtension()
                } else {
                    InfoBanner(
                        message = bannerMessage,
                        isVisible = isBannerVisible,
                        icon = bannerIcon,
                        iconColor = bannerIconColor
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = AppLayout.TopToSectionPadding)
                    .then(if (scrollable) Modifier.verticalScroll(rememberScrollState()) else Modifier)
            ) {
                content(this)
            }
        }
    }
}

@Composable
fun InfoBanner(
    message: String?,
    isVisible: Boolean,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    iconColor: Color = Color.Unspecified,
    textAlign: TextAlign = TextAlign.Center,
    horizontalPadding: Dp = 16.dp 
) {
    val messageAlpha by animateFloatAsState(
        targetValue = if (isVisible) 1f else 0f,
        animationSpec = tween(durationMillis = 800),
        label = "alpha"
    )
    
    var lastKnownMessage by remember { mutableStateOf("") }
    if (message != null) lastKnownMessage = message

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(AppLayout.BannerHeight),
        contentAlignment = Alignment.Center
    ) {
        if (messageAlpha > 0.01f) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = if (textAlign == TextAlign.Start) Arrangement.Start else Arrangement.Center,
                modifier = Modifier.padding(horizontal = horizontalPadding).fillMaxWidth()
            ) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = if (iconColor == Color.Unspecified) 
                               CalendarioTheme.colors.textSystem.copy(alpha = 0.4f * messageAlpha)
                               else iconColor.copy(alpha = 0.6f * messageAlpha)
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    text = lastKnownMessage,
                    fontSize = 12.sp,
                    color = CalendarioTheme.colors.textSystem.copy(alpha = 0.7f * messageAlpha),
                    textAlign = textAlign,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun AppDialog(
    onDismissRequest: () -> Unit,
    title: String,
    icon: @Composable (() -> Unit)? = null,
    titleTrailingContent: @Composable (() -> Unit)? = null,
    confirmButton: @Composable (() -> Unit)? = null,
    dismissButton: @Composable (() -> Unit)? = null,
    bannerMessage: String? = null,
    isBannerVisible: Boolean = false,
    bannerIcon: ImageVector? = null,
    bannerIconColor: Color = Color.Unspecified,
    bannerTextAlign: TextAlign = TextAlign.Center,
    titleFontWeight: FontWeight = FontWeight.Normal,
    titleTextAlign: TextAlign? = null,
    titleSingleLine: Boolean = false,
    titleOffsetX: Dp = 0.dp,
    content: @Composable () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismissRequest,
        containerColor = CalendarioTheme.colors.fondoDialogos,
        confirmButton = {
            if (confirmButton != null) confirmButton()
        },
        dismissButton = {
            if (dismissButton != null) dismissButton()
        },
        title = null,
        icon = null,
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 0.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (icon != null) {
                        Box(modifier = Modifier.padding(end = 12.dp)) { icon() }
                    }
                    Text(
                        text = title,
                        fontWeight = titleFontWeight,
                        fontSize = 20.sp,
                        color = CalendarioTheme.colors.cabecera,
                        modifier = Modifier.weight(1f).offset(x = titleOffsetX),
                        textAlign = titleTextAlign ?: if (icon != null && titleTrailingContent == null) TextAlign.Center else TextAlign.Start,
                        maxLines = if (titleSingleLine) 1 else Int.MAX_VALUE,
                        softWrap = !titleSingleLine,
                        overflow = if (titleSingleLine) TextOverflow.Ellipsis else TextOverflow.Clip
                    )
                    if (titleTrailingContent != null) {
                        Box(modifier = Modifier.padding(start = 8.dp)) { titleTrailingContent() }
                    }
                }

                // 2. ZONA RESERVADA (32dp - LÍNEA ROJA) (v3.3.04.4)
                val hasBanner = isBannerVisible || bannerMessage != null
                if (hasBanner) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(AppLayout.BannerHeight),
                        contentAlignment = Alignment.Center
                    ) {
                        InfoBanner(
                            message = bannerMessage,
                            isVisible = isBannerVisible,
                            icon = bannerIcon,
                            iconColor = bannerIconColor,
                            textAlign = bannerTextAlign,
                            horizontalPadding = 0.dp 
                        )
                    }
                } else {
                    Spacer(Modifier.height(48.dp)) // AUMENTADO (v3.3.04.5) para dar el máximo aire respecto al título
                }

                // 3. CONTENIDO (v3.3.04.5)
                Box(modifier = Modifier.fillMaxWidth().offset(y = (-8).dp)) {
                    content()
                }
            }
        }
    )
}

@Composable
fun AdaptiveButtonText(
    text: String,
    fontSize: TextUnit,
    onOverflow: () -> Unit,
    color: Color = Color.Unspecified
) {
    Text(
        text = text,
        fontSize = fontSize,
        fontWeight = FontWeight.Medium,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Visible,
        color = color,
        onTextLayout = { textLayoutResult ->
            if (textLayoutResult.hasVisualOverflow && fontSize > 10.sp) {
                onOverflow()
            }
        }
    )
}

@Composable
fun DialogConfirmButton(
    text: String,
    fontSize: TextUnit = 14.sp,
    onOverflow: () -> Unit = {},
    onClick: () -> Unit,
    enabled: Boolean = true,
    color: Color = CalendarioTheme.colors.cabecera,
    isTonal: Boolean = false
) {
    val isAppDark = ColorUtils.calculateLuminance(CalendarioTheme.colors.fondoDialogos.toArgb()) < 0.5
    val baseAlpha = 0.20f
    val effectiveAlpha = if (isAppDark) (baseAlpha + 0.20f).coerceAtMost(0.80f) else baseAlpha

    val containerColor = if (isTonal) {
        CalendarioTheme.colors.textSystem.copy(alpha = 0.10f)
    } else {
        color.copy(alpha = effectiveAlpha)
    }

    val contentColor = CalendarioTheme.colors.textSystem

    Button(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(24.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor,
            disabledContainerColor = Color.Gray.copy(alpha = 0.3f)
        )
    ) {
        AdaptiveButtonText(
            text = text,
            fontSize = fontSize,
            onOverflow = onOverflow
        )
    }
}

@Composable
fun DialogDismissButton(
    text: String = stringResource(id = R.string.cancel),
    fontSize: TextUnit = 14.sp,
    onOverflow: () -> Unit = {},
    onDismiss: () -> Unit
) {
    TextButton(
        onClick = onDismiss,
        colors = ButtonDefaults.textButtonColors(contentColor = CalendarioTheme.colors.textSystem)
    ) {
        AdaptiveButtonText(
            text = text,
            fontSize = fontSize,
            onOverflow = onOverflow,
            color = CalendarioTheme.colors.textSystem
        )
    }
}

@Composable
fun AdaptiveDialogButtons(
    confirmText: String,
    onConfirm: () -> Unit,
    dismissText: String = stringResource(id = R.string.cancel),
    onDismiss: () -> Unit,
    confirmColor: Color = CalendarioTheme.colors.cabecera,
    confirmEnabled: Boolean = true
) {
    var fontSize by remember { mutableStateOf(14.sp) }
    val decreaseSize = {
        if (fontSize > 10.sp) {
            fontSize = (fontSize.value - 0.5f).sp
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically
    ) {
        DialogDismissButton(
            text = dismissText,
            fontSize = fontSize,
            onOverflow = decreaseSize,
            onDismiss = onDismiss
        )
        Spacer(modifier = Modifier.width(8.dp))
        DialogConfirmButton(
            text = confirmText,
            fontSize = fontSize,
            onOverflow = decreaseSize,
            onClick = onConfirm,
            color = confirmColor,
            enabled = confirmEnabled
        )
    }
}

@Composable
fun DialogOptionRow(
    text: String,
    isSelected: Boolean,
    fontFamily: androidx.compose.ui.text.font.FontFamily? = null,
    fontSize: TextUnit = 16.sp,
    maxLines: Int = 1,
    onClick: () -> Unit
) {
    val isAppDark = ColorUtils.calculateLuminance(CalendarioTheme.colors.fondoDialogos.toArgb()) < 0.5
    val selectedBg = if (isSelected) {
        if (isAppDark) Color.White.copy(alpha = 0.05f) else Color.Black.copy(alpha = 0.05f)
    } else {
        Color.Transparent
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(selectedBg)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = text,
            modifier = Modifier.weight(1f),
            fontSize = fontSize,
            fontFamily = fontFamily,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
            fontWeight = FontWeight.Normal,
            color = CalendarioTheme.colors.textSystem
        )
        if (isSelected) {
            val checkColor = CalendarioTheme.colors.cabecera.getCoherentColor(CalendarioTheme.colors.fondoDialogos)
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = null,
                tint = checkColor
            )
        }
    }
}

@Composable
fun appSwitchColors(): SwitchColors = SwitchDefaults.colors(
    checkedThumbColor = Color.White,
    checkedTrackColor = CalendarioTheme.colors.cabecera.copy(alpha = 0.70f),
    uncheckedThumbColor = CalendarioTheme.colors.textSystem.copy(alpha = 0.4f),
    uncheckedTrackColor = CalendarioTheme.colors.textSystem.copy(alpha = 0.12f),
    uncheckedBorderColor = CalendarioTheme.colors.textSystem.copy(alpha = 0.2f)
)

@Composable
fun appSliderColors(): SliderColors = SliderDefaults.colors(
    thumbColor = CalendarioTheme.colors.cabecera,
    activeTrackColor = CalendarioTheme.colors.cabecera.copy(alpha = 0.70f),
    inactiveTrackColor = CalendarioTheme.colors.cabecera.copy(alpha = 0.24f)
)

@Composable
fun SectionTitle(
    text: String, 
    modifier: Modifier = Modifier, 
    topPadding: Dp = 32.dp, 
    isFirst: Boolean = false 
) {
    val titleColor = lerp(
        start = CalendarioTheme.colors.cabecera,
        stop = CalendarioTheme.colors.textSystem,
        fraction = 0.4f,
    )
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        modifier = modifier
            .padding(bottom = 2.dp, top = if (isFirst) 0.dp else topPadding)
            .offset(y = (-8).dp), 
        fontWeight = FontWeight.Bold,
        color = titleColor,
    )
}

@Composable
fun SyncDriveDialog(
    isSyncing: Boolean,
    statusMessage: String?,
    onSync: () -> Unit,
    onDismiss: () -> Unit
) {
    AppDialog(
        onDismissRequest = onDismiss,
        title = stringResource(id = R.string.sincronizar_label),
        confirmButton = {
            DialogDismissButton(
                text = stringResource(id = R.string.close),
                onDismiss = onDismiss
            )
        }
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().animateContentSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 1. BOTÓN SINCRONIZAR CENTRADO (v3.3.07)
            Button(
                onClick = onSync,
                enabled = !isSyncing,
                shape = RoundedCornerShape(24.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = CalendarioTheme.colors.cabecera,
                    contentColor = Color.White
                ),
                modifier = Modifier.height(48.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val infiniteTransition = rememberInfiniteTransition(label = "sync_rotation")
                    val rotation by infiniteTransition.animateFloat(
                        initialValue = 0f,
                        targetValue = 360f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(1200, easing = LinearEasing)
                        ),
                        label = "angle"
                    )
                    
                    Icon(
                        imageVector = Icons.Default.Sync, 
                        contentDescription = null,
                        modifier = Modifier.size(20.dp).graphicsLayer {
                            if (isSyncing) rotationZ = -rotation // Sentido anti-horario (v3.3.07)
                        }
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(id = R.string.sincronizar_label), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
            }

            // 2. FILA DE MENSAJES (Altura fija 28dp para estabilidad)
            Box(modifier = Modifier.fillMaxWidth().height(28.dp), contentAlignment = Alignment.Center) {
                statusMessage?.let {
                    Text(text = it, fontSize = 12.sp, color = CalendarioTheme.colors.cabecera, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun CleaningAssistantDialog(
    uiState: CalendarioUiState,
    isScanning: Boolean,
    statusMessage: String?,
    onScan: () -> Unit,
    onDelete: (SearchItem) -> Unit,
    onDeleteAll: () -> Unit,
    onNavigateToDate: (LocalDate) -> Unit,
    onDismiss: () -> Unit
) {
    var isExpanded by remember { mutableStateOf(false) }
    val density = LocalDensity.current
    val containerSize = LocalWindowInfo.current.containerSize
    val screenHeight = with(density) { containerSize.height.toDp() }

    AppDialog(
        onDismissRequest = onDismiss,
        title = stringResource(id = R.string.optimize_title), 
        confirmButton = {
            // Botón Cerrar en modo texto (v3.3.06.6)
            DialogDismissButton(
                text = stringResource(id = R.string.close),
                onDismiss = onDismiss
            )
        },
        dismissButton = {
            if (uiState.cleaningCandidates.isNotEmpty()) {
                DialogConfirmButton(
                    text = stringResource(id = R.string.delete_all_events_option).substringBefore(" "),
                    color = Color.Red,
                    onClick = onDeleteAll
                )
            }
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .animateContentSize() 
        ) {
            // 1. ZONA SUPERIOR ESTÁTICA (v3.3.06.4)
            // Esta zona mantiene siempre la misma altura para evitar que el diálogo "baile" durante el escaneo
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // BOTÓN ESCANEAR
                Button(
                    onClick = {
                        isExpanded = false 
                        onScan()
                    },
                    enabled = !isScanning,
                    shape = RoundedCornerShape(24.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CalendarioTheme.colors.cabecera,
                        contentColor = Color.White
                    ),
                    modifier = Modifier.height(48.dp)
                ) {
                    Text(stringResource(id = R.string.scan_label), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }

                // FILA DE MENSAJES (Altura fija 28dp para estabilidad)
                Box(modifier = Modifier.fillMaxWidth().height(28.dp), contentAlignment = Alignment.Center) {
                    statusMessage?.let {
                        Text(text = it, fontSize = 12.sp, color = CalendarioTheme.colors.cabecera, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // 2. RANURA DE RESULTADOS / RESUMEN (Altura fija 56dp para acomodar 2 líneas v3.3.06.5)
            Box(
                modifier = Modifier.fillMaxWidth().height(56.dp),
                contentAlignment = Alignment.Center
            ) {
                if (isScanning) {
                    // Vacío durante el escaneo para no mover nada
                } else if (uiState.cleaningCandidates.isEmpty()) {
                    Text(
                        stringResource(id = R.string.no_cleaning_results), 
                        color = CalendarioTheme.colors.textSystem.copy(alpha = 0.5f),
                        fontSize = 14.sp,
                        textAlign = TextAlign.Center
                    )
                } else {
                    // Fila de expansión manual
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { isExpanded = !isExpanded }
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.cleaning_elements_found, uiState.cleaningCandidates.size),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = CalendarioTheme.colors.textSystem.copy(alpha = 0.7f)
                        )
                        Spacer(Modifier.width(8.dp))
                        Icon(
                            imageVector = if (isExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                            contentDescription = null,
                            tint = CalendarioTheme.colors.cabecera,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // 3. LISTA DESPLEGABLE (Solo añade altura si se solicita)
            if (isExpanded && uiState.cleaningCandidates.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = screenHeight * 0.4f)
                ) {
                    items(uiState.cleaningCandidates) { item ->
                        InternalCleaningCandidateRow(
                            item = item,
                            onClick = { onNavigateToDate(item.date) },
                            onDelete = { onDelete(item) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun InternalCleaningCandidateRow(
    item: SearchItem,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    val locale = LocalConfiguration.current.locales[0]
    val fmt = remember { AppFormats.dayDateAbbr(locale) }
    
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable { onClick() }
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painter = painterResource(id = if (item is SearchItem.Event) R.drawable.ic_ghost_24 else R.drawable.ic_all_day_24),
            contentDescription = null,
            tint = CalendarioTheme.colors.textSystem.copy(alpha = 0.4f),
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            val title = when (item) {
                is SearchItem.Event -> item.festivo.title.ifBlank { stringResource(id = R.string.no_title) }
                is SearchItem.Note -> stringResource(id = R.string.note_label)
            }
            Text(title, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = CalendarioTheme.colors.textSystem, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(item.date.format(fmt), fontSize = 11.sp, color = CalendarioTheme.colors.textSystem.copy(alpha = 0.6f))
        }
        IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
            Icon(Icons.Default.Delete, null, tint = Color.Red.copy(alpha = 0.6f), modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
fun WidgetSectionTitle() {
    SectionTitle(
        text = stringResource(id = R.string.widget),
        topPadding = 32.dp 
    )
}

@Composable
fun ActionRow(
    text: String, 
    detail: String? = null, 
    isLoading: Boolean = false, 
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clickable(enabled = !isLoading, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
            Text(
                text = text, 
                color = if (isLoading) CalendarioTheme.colors.textSystem.copy(alpha = 0.4f) else CalendarioTheme.colors.textSystem, 
                fontSize = 16.sp
            )
            detail?.let {
                Text(
                    text = it,
                    color = CalendarioTheme.colors.textSystem.copy(alpha = 0.6f),
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                color = CalendarioTheme.colors.cabecera,
                strokeWidth = 2.5.dp,
                strokeCap = StrokeCap.Round
            )
        } else {
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = CalendarioTheme.colors.textSystem.copy(alpha = 0.3f),
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

@Composable
fun AppActionChip(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(10.dp),
    containerColor: Color = Color.Transparent,
    icon: Any? = null, 
    isIconRotating: Boolean = false,
    reverseRotation: Boolean = false
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    
    val backgroundColor by animateColorAsState(
        targetValue = if (isPressed) CalendarioTheme.colors.cabecera.copy(alpha = 0.28f) else containerColor,
        animationSpec = if (isPressed) repeatable(3, tween(60)) else tween(500),
        label = "flash"
    )

    val borderColor = CalendarioTheme.colors.textSystem.copy(alpha = 0.1f)

    val infiniteTransition = rememberInfiniteTransition(label = "rotation")
    val rotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = LinearEasing)
        ),
        label = "angle"
    )

    Box(
        modifier = modifier
            .clip(shape)
            .background(backgroundColor)
            .border(1.dp, borderColor, shape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = !isIconRotating,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 8.dp)
        ) {
            if (icon != null) {
                val iconModifier = Modifier
                    .size(18.dp)
                    .graphicsLayer {
                        if (isIconRotating) rotationZ = if (reverseRotation) -rotation else rotation
                    }

                when (icon) {
                    is ImageVector -> {
                        Icon(
                            imageVector = icon, 
                            contentDescription = null, 
                            modifier = iconModifier,
                            tint = CalendarioTheme.colors.textSystem
                        )
                    }
                    is Painter -> {
                        Icon(
                            painter = icon, 
                            contentDescription = null, 
                            modifier = iconModifier,
                            tint = CalendarioTheme.colors.textSystem
                        )
                    }
                }
                Spacer(Modifier.width(4.dp))
            }
            Text(
                text = text,
                color = if (isIconRotating) CalendarioTheme.colors.textSystem.copy(alpha = 0.5f) else CalendarioTheme.colors.textSystem,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun getThemeCardBackground(): Color {
    val isBgDark = ColorUtils.calculateLuminance(CalendarioTheme.colors.fondoSecciones.toArgb()) < 0.5
    return (if (isBgDark) Color.White else Color.Black).copy(alpha = 0.08f)
}

@Composable
fun SingleColorThemeRow(
    label: String,
    color: Color,
    isPulsing: Boolean = false,
    onPulseClick: (() -> Unit)? = null,
    onLabelClick: (() -> Unit)? = null,
    onReset: (() -> Unit)? = null,
    onClick: () -> Unit
) {
    var labelFontSize by remember { mutableStateOf(16.sp) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .clickable(onClick = onLabelClick ?: onClick)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = CalendarioTheme.colors.textSystem,
            fontSize = labelFontSize,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            onTextLayout = { textLayoutResult ->
                if (textLayoutResult.hasVisualOverflow && labelFontSize > 12.sp) {
                    labelFontSize = (labelFontSize.value - 1f).sp
                }
            }
        )
        
        if (onPulseClick != null) {
            IconButton(onClick = onPulseClick, modifier = Modifier.size(32.dp)) {
                Icon(
                    imageVector = Icons.Default.WbSunny, 
                    contentDescription = stringResource(id = R.string.activate_blinking),
                    tint = if (isPulsing) CalendarioTheme.colors.cabecera else Color.Gray.copy(alpha = 0.4f),
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        if (onReset != null) {
            IconButton(onClick = onReset, modifier = Modifier.size(32.dp)) {
                Icon(
                    Icons.Default.Refresh, 
                    stringResource(id = R.string.reset_color), 
                    tint = CalendarioTheme.colors.textSystem.copy(alpha = 0.4f),
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
        } else {
            Spacer(modifier = Modifier.width(12.dp))
        }
        
        ColorBox(color = color, onClick = onClick)
    }
}

@Composable
fun CompactGradientEffectRow(
    label: String,
    color2: Color,
    effectType: String,
    onEffectChange: (String) -> Unit,
    onColor2Click: () -> Unit,
    onExchange: () -> Unit
) {
    val innerHeight = 28.dp
    val options = listOf("none" to "0", "gradient" to "1", "sweep" to "2")
    val baseColor = CalendarioTheme.colors.fondoSecciones
    val activeColor = CalendarioTheme.colors.cabecera
    var labelFontSize by remember { mutableStateOf(16.sp) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            color = CalendarioTheme.colors.textSystem,
            fontSize = labelFontSize,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            onTextLayout = { textLayoutResult ->
                if (textLayoutResult.hasVisualOverflow && labelFontSize > 12.sp) {
                    labelFontSize = (labelFontSize.value - 1f).sp
                }
            },
            modifier = Modifier.weight(1f).padding(end = 8.dp)
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // A) Selector [0 1 2]
            Row(
                modifier = Modifier
                    .height(innerHeight)
                    .clip(RoundedCornerShape(8.dp))
                    .background(baseColor.copy(alpha = 0.5f))
                    .border(1.dp, CalendarioTheme.colors.textSystem.copy(alpha = 0.2f), RoundedCornerShape(8.dp))
            ) {
                options.forEach { (type, text) ->
                    val isSelected = effectType == type
                    val containerColor = if (isSelected) activeColor else Color.Transparent
                    val textColor = if (isSelected) {
                        activeColor.getContrastColor(baseColor)
                    } else {
                        CalendarioTheme.colors.textSystem.copy(alpha = 0.6f)
                    }

                    Box(
                        modifier = Modifier
                            .height(innerHeight)
                            .clip(RoundedCornerShape(8.dp))
                            .background(containerColor)
                            .clickable { onEffectChange(type) }
                            .padding(horizontal = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text, color = textColor, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }

            // B) Botón con flechas inversoras SwapVert
            IconButton(
                onClick = onExchange,
                enabled = effectType != "none",
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.SwapVert,
                    contentDescription = stringResource(id = R.string.invert_colors),
                    tint = if (effectType != "none") CalendarioTheme.colors.textSystem else CalendarioTheme.colors.textSystem.copy(alpha = 0.3f),
                    modifier = Modifier.size(22.dp)
                )
            }

            // C) Círculo/Box del 2º color
            ColorBox(color = color2, onClick = onColor2Click)
        }
    }
}

@Composable
fun ColorBox(color: Color, onClick: () -> Unit) {
    val borderColor = CalendarioTheme.colors.fondoSecciones.getContrastColor(Color.White).copy(alpha = 0.2f)
    Box(
        modifier = Modifier
            .size(24.dp)
            .clip(CircleShape)
            .background(color)
            .border(0.5.dp, borderColor, CircleShape)
            .clickable(onClick = onClick)
    )
}

fun parseHexOrRgbColor(colorStr: String?, fallback: Color): Color {
    if (colorStr.isNullOrBlank()) return fallback
    return try {
        val trimmed = colorStr.trim()
        if (trimmed.startsWith("rgb", ignoreCase = true)) {
            val nums = trimmed.substringAfter("(").substringBefore(")").split(",")
            val r = nums[0].trim().toInt()
            val g = nums[1].trim().toInt()
            val b = nums[2].trim().toInt()
            Color(r, g, b)
        } else {
            Color(trimmed.toColorInt())
        }
    } catch (_: Exception) {
        fallback
    }
}

@Composable
fun AppOverflowMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.background(CalendarioTheme.colors.fondoDialogos),
        content = content
    )
}

@Composable
fun BoxScope.ScrollShadow(isTop: Boolean, height: Dp = 24.dp, alpha: Float = 0.7f) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .align(if (isTop) Alignment.TopCenter else Alignment.BottomCenter)
            .background(
                Brush.verticalGradient(
                    colors = if (isTop) {
                        listOf(Color.Black.copy(alpha = alpha), Color.Black.copy(alpha = alpha * 0.4f), Color.Transparent)
                    } else {
                        listOf(Color.Transparent, Color.Black.copy(alpha = alpha * 0.4f), Color.Black.copy(alpha = alpha))
                    }
                )
            )
    )
}
