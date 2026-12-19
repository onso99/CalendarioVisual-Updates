package com.example.calendario

import android.app.Activity
import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import java.io.File
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.painterResource
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CardMembership
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardDoubleArrowUp
import androidx.compose.material.icons.filled.MoreVert
import com.example.calendario.database.AppDatabase
import com.example.calendario.database.toFestivo
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.calendario.ui.theme.CalendarioTheme

@Composable
fun PassDetailScreen(
    pass: PassItem,
    onBackPress: () -> Unit,
    onEditPresentation: () -> Unit,
    onDeletePass: (String) -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    val activity = context as? Activity
    var isBarcodeExpanded by remember(pass.id) { mutableStateOf(false) }
    var showPassJson by remember(pass.id) { mutableStateOf(false) }
    var showDeleteConfirmation by remember { mutableStateOf(false) }
    val allAdditionalPassFields = remember(pass.id, pass.rawJsonData) {
        extractUsefulPassFields(context, pass)
    }
    val additionalPassFields = allAdditionalPassFields.filterNot { it.id in pass.hiddenDetailFieldIds }
    val jsonToggleRotation by animateFloatAsState(
        targetValue = if (showPassJson) 180f else 0f,
        animationSpec = tween(durationMillis = 300),
        label = "passJsonToggleRotation"
    )
    val passFieldSpacing = (-8).dp
    val scrollState = rememberScrollState()
    val shareTitle = stringResource(id = R.string.share_pass_menu_title)
    var showAddEventScreen by remember { mutableStateOf(false) }
    var editableCalendars by remember { mutableStateOf<List<CalendarInfo>>(emptyList()) }
    var initialCalendar by remember { mutableStateOf<CalendarInfo?>(null) }
    var eventsByDate by remember { mutableStateOf<Map<LocalDate, List<Festivo>>>(emptyMap()) }

    LaunchedEffect(pass.id) {
        val db = AppDatabase.getDatabase(context)
        val dao = db.calendarDao()
        val calendars = loadAvailableCalendarsSuspend(context)
        val editable = calendars.filter { it.canModify }.ifEmpty { calendars }
        editableCalendars = editable
        val favoriteId = SettingsManager.getFavoriteCalendarId(context)
        initialCalendar = (favoriteId?.let { fid -> editable.find { it.id == fid } }
            ?: findBestCalendarCandidate(context, editable)
            ?: editable.firstOrNull())
        val allFestivos = withContext(Dispatchers.IO) {
            dao.getAllEventsSync().map { it.toFestivo() }
        }
        eventsByDate = allFestivos.groupBy { it.date }
    }

    val preFilledFestivo = remember(pass.id, initialCalendar) {
        pass.toPreFilledFestivo(initialCalendar?.id ?: -1L, context)
    }

    BackHandler(enabled = isBarcodeExpanded) {
        isBarcodeExpanded = false
    }

    LaunchedEffect(isBarcodeExpanded) {
        if (isBarcodeExpanded) {
            scrollState.scrollTo(0)
        }
    }

    val window = activity?.window
    val initialBrightness = remember(window) {
        window?.attributes?.screenBrightness ?: -1f
    }

    DisposableEffect(isBarcodeExpanded, window) {
        if (window != null) {
            window.attributes = window.attributes.apply {
                screenBrightness = if (isBarcodeExpanded) 1.0f else initialBrightness
            }
        }
        onDispose {
            if (window != null) {
                window.attributes = window.attributes.apply {
                    screenBrightness = initialBrightness
                }
            }
        }
    }

    val formattedTitle = remember(pass.title) {
        pass.title.toCapitalizedWords()
    }

    val bitmap = remember(
        pass.logoPath,
        pass.logoPath?.let { path ->
            try {
                val file = File(path)
                file.takeIf { it.exists() }?.lastModified() ?: 0L
            } catch (_: Exception) { 0L }
        } ?: 0L
    ) {
        pass.logoPath?.let { path ->
            try {
                android.graphics.BitmapFactory.decodeFile(path)
            } catch (_: Exception) { null }
        }
    }

    AppScreen(
        title = formattedTitle,
        titleFontSize = 18.sp,
        onBackClick = {
            if (isBarcodeExpanded) {
                isBarcodeExpanded = false
            } else {
                onBackPress()
            }
        },
        scrollable = false,
        actions = {
            if (!isBarcodeExpanded && pass.isTripPass()) {
                // 0. Añadir al calendario
                IconButton(onClick = { showAddEventScreen = true }) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_calendar_add_on),
                        contentDescription = stringResource(id = R.string.add_to_calendar),
                        tint = Color.White
                    )
                }
            }
            if (!isBarcodeExpanded) {
                var showPassMenu by remember { mutableStateOf(false) }
                Box {
                    IconButton(onClick = { showPassMenu = true }) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = stringResource(id = R.string.more_options),
                            tint = Color.White
                        )
                    }
                    AppOverflowMenu(
                        expanded = showPassMenu,
                        onDismissRequest = { showPassMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text(stringResource(id = R.string.share_pass_menu_title), color = CalendarioTheme.colors.textSystem) },
                            leadingIcon = { Icon(painter = painterResource(id = R.drawable.ic_share_outlined), contentDescription = null, tint = CalendarioTheme.colors.textSystem) },
                            onClick = {
                                showPassMenu = false
                                val sourceFile = pass.originalFilePath?.let(::File)
                                    ?.takeIf { it.isFile }
                                    ?: File(context.cacheDir, "pass_${pass.id}.json").apply {
                                        writeText(pass.rawJsonData)
                                    }
                                val isPkpass = sourceFile.extension.equals("pkpass", ignoreCase = true)
                                val contentUri = FileProvider.getUriForFile(
                                    context,
                                    "${context.packageName}.fileprovider",
                                    sourceFile
                                )
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = if (isPkpass) "application/vnd.apple.pkpass" else "application/json"
                                    putExtra(Intent.EXTRA_STREAM, contentUri)
                                    putExtra(Intent.EXTRA_SUBJECT, pass.title)
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    clipData = android.content.ClipData.newRawUri(pass.title, contentUri)
                                }
                                context.startActivity(Intent.createChooser(intent, shareTitle))
                            }
                        )
                        if (!pass.isTripPass()) {
                            val menuTitleRes = if (pass.isManuallyCreated()) R.string.edit_pass_menu_title else R.string.customize_pass_menu_title
                            DropdownMenuItem(
                                text = { Text(stringResource(id = menuTitleRes), color = CalendarioTheme.colors.textSystem) },
                                leadingIcon = { Icon(imageVector = Icons.Default.Edit, contentDescription = null, tint = CalendarioTheme.colors.textSystem) },
                                onClick = {
                                    showPassMenu = false
                                    onEditPresentation()
                                }
                            )
                        }
                        DropdownMenuItem(
                            text = { Text(stringResource(id = R.string.delete_pass_menu_title), color = CalendarioTheme.colors.textSystem) },
                            leadingIcon = { Icon(painter = painterResource(id = R.drawable.ic_delete_outlined), contentDescription = null, tint = Color.Red) },
                            onClick = {
                                showPassMenu = false
                                showDeleteConfirmation = true
                            }
                        )
                    }
                }
            }
        },    ) {
        val isTrip = pass.isTripPass()
        val themeCardBg = getThemeCardBackground()
        val hasCustomBackground = !isTrip && !pass.backgroundColorHex.isNullOrBlank()
        val defaultTextColor = CalendarioTheme.colors.textSystem
        val cardBg = remember(pass.id, pass.backgroundColorHex) {
            if (hasCustomBackground) {
                parseHexOrRgbColor(pass.backgroundColorHex, themeCardBg)
            } else {
                themeCardBg
            }
        }
        val cardTextColor = remember(pass.id, pass.labelColorHex, cardBg, isTrip) {
            if (!isTrip && !pass.labelColorHex.isNullOrBlank()) {
                parseHexOrRgbColor(pass.labelColorHex, cardBg.getContrastColor(Color.White))
            } else if (hasCustomBackground) {
                cardBg.getContrastColor(Color.White)
            } else {
                defaultTextColor
            }
        }

        SharedTransitionLayout(modifier = Modifier.fillMaxSize()) {
            val sharedTransitionScope = this
            BoxWithConstraints(
                modifier = Modifier.fillMaxSize()
            ) {
                val maxBarcodeHeight = (maxHeight - 88.dp).coerceAtLeast(160.dp)
                val availableBarcodeWidth = (maxWidth - 32.dp).coerceAtLeast(0.dp)
                val barcodeBitmap = remember(pass.barcodeMessage, pass.barcodeFormat) {
                    pass.barcodeMessage?.takeIf { it.isNotBlank() }?.let {
                        BarcodeHelper.generateBarcodeBitmap(it, pass.barcodeFormat)
                    }
                }
                val barcodeAspect = remember(barcodeBitmap) {
                    barcodeBitmap?.let {
                        (it.width.toFloat() / it.height.toFloat()).coerceAtLeast(0.5f)
                    } ?: 3f
                }
                val compactBarcodeWidth = availableBarcodeWidth.coerceAtMost(150.dp * barcodeAspect + 16.dp)
                val expandedBarcodeWidth = availableBarcodeWidth.coerceAtMost(maxBarcodeHeight * barcodeAspect + 16.dp)

                Box(modifier = Modifier.fillMaxSize()) {
                    Column(
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (!isBarcodeExpanded) Modifier.verticalScroll(scrollState) else Modifier)
                    .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                AnimatedVisibility(
                    visible = !isBarcodeExpanded,
                    enter = fadeIn() + expandVertically(expandFrom = Alignment.Top),
                    exit = fadeOut() + shrinkVertically(shrinkTowards = Alignment.Top)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth()
                    ) {
            if (isTrip) {
                val auxList = remember(pass.rawJsonData) { pass.getAuxiliaryFieldsList() }
                val secList = remember(pass.rawJsonData) { pass.getSecondaryFieldsList() }
                val isExpired = remember(pass.id, pass.rawJsonData, pass.expiryDateText) { pass.isExpired() }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(cardBg)
                        .border(1.dp, CalendarioTheme.colors.textSystem.copy(alpha = 0.15f), RoundedCornerShape(16.dp))
                        .alpha(if (isExpired) 0.65f else 1.0f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalAlignment = Alignment.Start
                    ) {
                        // Fila 1: Logo a la izquierda + Cabecera y Fecha a la derecha
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            if (bitmap != null) {
                                Image(
                                    bitmap = bitmap.asImageBitmap(),
                                    contentDescription = null,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .widthIn(max = 90.dp)
                                        .height(42.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                )
                            } else {
                                Box(
                                    modifier = Modifier.size(42.dp).clip(RoundedCornerShape(6.dp)).background(CalendarioTheme.colors.cabecera),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        painter = painterResource(id = R.drawable.ic_wallet_custom),
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.End,
                                verticalArrangement = Arrangement.spacedBy(passFieldSpacing)
                            ) {
                                Text(
                                    text = (pass.headerLabel ?: pass.title).uppercase(),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFD81B60),
                                    textAlign = TextAlign.End,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (!pass.headerValue.isNullOrBlank()) {
                                    Text(
                                        text = pass.headerValue,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Normal,
                                        color = cardTextColor,
                                        textAlign = TextAlign.End,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        // Fila 2: Itinerario (Origen + hora salida / Destino + hora llegada) SIN NEGRITA
                        if (!pass.primaryFieldValue.isNullOrBlank() || !pass.destinationFieldValue.isNullOrBlank()) {
                            HorizontalDivider(color = cardTextColor.copy(alpha = 0.15f), thickness = 0.5.dp)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.Start,
                                    verticalArrangement = Arrangement.spacedBy(passFieldSpacing)
                                ) {
                                    if (!pass.primaryFieldLabel.isNullOrBlank()) {
                                        Text(
                                            text = pass.primaryFieldLabel.uppercase(),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Normal,
                                            color = cardTextColor.copy(alpha = 0.6f)
                                        )
                                    }
                                    if (!pass.primaryFieldValue.isNullOrBlank()) {
                                        Text(
                                            text = pass.primaryFieldValue,
                                            fontSize = 18.sp,
                                            fontWeight = FontWeight.Normal, // SIN NEGRITA
                                            color = cardTextColor
                                        )
                                    }
                                }

                                Column(
                                    horizontalAlignment = Alignment.End,
                                    verticalArrangement = Arrangement.spacedBy(passFieldSpacing)
                                ) {
                                    if (!pass.destinationFieldLabel.isNullOrBlank()) {
                                        Text(
                                            text = pass.destinationFieldLabel.uppercase(),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Normal,
                                            color = cardTextColor.copy(alpha = 0.6f),
                                            textAlign = TextAlign.End
                                        )
                                    }
                                    if (!pass.destinationFieldValue.isNullOrBlank()) {
                                        Text(
                                            text = pass.destinationFieldValue,
                                            fontSize = 18.sp,
                                            fontWeight = FontWeight.Normal, // SIN NEGRITA
                                            color = cardTextColor,
                                            textAlign = TextAlign.End
                                        )
                                    }
                                }
                            }
                        }

                        // Fila 3: Acomodación (4 columnas: Tren, Coche, Asiento, Espacio)
                        if (auxList.isNotEmpty()) {
                            HorizontalDivider(color = cardTextColor.copy(alpha = 0.15f), thickness = 0.5.dp)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                auxList.take(4).forEachIndexed { idx, pair ->
                                    val align = when (idx) {
                                        auxList.take(4).size - 1 -> Alignment.End
                                        0 -> Alignment.Start
                                        else -> Alignment.CenterHorizontally
                                    }
                                    val textAlign = when (idx) {
                                        auxList.take(4).size - 1 -> TextAlign.End
                                        0 -> TextAlign.Start
                                        else -> TextAlign.Center
                                    }
                                    Column(
                                        horizontalAlignment = align,
                                        verticalArrangement = Arrangement.spacedBy(passFieldSpacing)
                                    ) {
                                        Text(
                                            text = pair.first,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Normal,
                                            color = cardTextColor.copy(alpha = 0.6f),
                                            textAlign = textAlign,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = pair.second,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = cardTextColor,
                                            textAlign = textAlign,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }

                        // Fila 4: Pasajero (Izquierda) y Localizador (Derecha fucsia)
                        if (secList.isNotEmpty()) {
                            val pasajeroPair = secList.find { it.first.contains("pasajero", ignoreCase = true) || it.first.contains("nombre", ignoreCase = true) } ?: secList.getOrNull(0)
                            val localizadorPair = secList.find { it.first.contains("localizador", ignoreCase = true) || it.first.contains("reserva", ignoreCase = true) } ?: secList.getOrNull(1)

                            if (pasajeroPair != null || localizadorPair != null) {
                                HorizontalDivider(color = cardTextColor.copy(alpha = 0.15f), thickness = 0.5.dp)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (pasajeroPair != null) {
                                        Column(
                                            horizontalAlignment = Alignment.Start,
                                            verticalArrangement = Arrangement.spacedBy(passFieldSpacing)
                                        ) {
                                            Text(
                                                text = pasajeroPair.first.uppercase(),
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Normal,
                                                color = cardTextColor.copy(alpha = 0.6f)
                                            )
                                            Text(
                                                text = pasajeroPair.second,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = cardTextColor
                                            )
                                        }
                                    }
                                    if (localizadorPair != null) {
                                        Column(
                                            horizontalAlignment = Alignment.End,
                                            verticalArrangement = Arrangement.spacedBy(passFieldSpacing)
                                        ) {
                                            Text(
                                                text = localizadorPair.first.uppercase(),
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Normal,
                                                color = cardTextColor.copy(alpha = 0.6f),
                                                textAlign = TextAlign.End
                                            )
                                            Text(
                                                text = localizadorPair.second,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = cardTextColor,
                                                textAlign = TextAlign.End
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (!pass.barcodeMessage.isNullOrBlank()) {
                            val codeToDisplay = pass.barcodeAltText?.takeIf { it.isNotBlank() } ?: pass.barcodeMessage
                            HorizontalDivider(color = cardTextColor.copy(alpha = 0.15f), thickness = 0.5.dp)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.Start,
                                    verticalArrangement = Arrangement.spacedBy(passFieldSpacing)
                                ) {
                                    Text(
                                        text = stringResource(id = R.string.barcode_code_label).uppercase(),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Normal,
                                        color = cardTextColor.copy(alpha = 0.6f)
                                    )
                                    Text(
                                        text = codeToDisplay,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = cardTextColor
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        scope.launch {
                                            clipboard.setClipEntry(
                                                androidx.compose.ui.platform.ClipEntry(
                                                    android.content.ClipData.newPlainText("barcode", codeToDisplay)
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
                                        tint = cardTextColor,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }

                    if (isExpired) {
                        Text(
                            text = stringResource(id = R.string.pass_expired).uppercase(),
                            fontSize = 32.sp,
                            fontWeight = FontWeight.Black,
                            color = Color.Red.copy(alpha = 0.40f),
                            letterSpacing = 4.sp,
                            modifier = Modifier.rotate(-8f)
                        )
                    }
                }
            } else {
                // Tarjeta general para pases no de viaje
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(cardBg)
                        .border(1.dp, cardTextColor.copy(alpha = 0.15f), RoundedCornerShape(16.dp))
                        .padding(20.dp)
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalAlignment = Alignment.Start
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (bitmap != null) {
                                Image(
                                    bitmap = bitmap.asImageBitmap(),
                                    contentDescription = null,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .widthIn(max = 80.dp)
                                        .height(36.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(cardTextColor.copy(alpha = 0.1f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CardMembership,
                                        contentDescription = null,
                                        tint = cardTextColor,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = pass.title,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = cardTextColor,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (!pass.description.isNullOrBlank()) {
                                    Text(
                                        text = pass.description,
                                        fontSize = 13.sp,
                                        color = cardTextColor.copy(alpha = 0.7f),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        val detailVal = pass.expiryDateText ?: pass.headerValue ?: pass.primaryFieldValue
                        val showDetail = !detailVal.isNullOrBlank() && detailVal != pass.barcodeMessage
                        val showBarcode = !pass.barcodeMessage.isNullOrBlank()

                        if (showDetail || showBarcode) {
                            HorizontalDivider(color = cardTextColor.copy(alpha = 0.15f), thickness = 0.5.dp)
                        }

                        if (showDetail) {
                            PassFieldRow(label = pass.headerLabel ?: stringResource(id = R.string.pass_field_detail_default), value = detailVal, textColor = cardTextColor)
                        }

                        if (showBarcode) {
                            val codeToDisplay = pass.barcodeAltText?.takeIf { it.isNotBlank() } ?: pass.barcodeMessage
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.Start,
                                    verticalArrangement = Arrangement.spacedBy(passFieldSpacing)
                                ) {
                                    Text(
                                        text = stringResource(id = R.string.barcode_code_label).uppercase(),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Normal,
                                        color = cardTextColor.copy(alpha = 0.6f)
                                    )
                                    Text(
                                        text = codeToDisplay,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = cardTextColor
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        scope.launch {
                                            clipboard.setClipEntry(
                                                androidx.compose.ui.platform.ClipEntry(
                                                    android.content.ClipData.newPlainText("barcode", codeToDisplay)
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
                                        tint = cardTextColor,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

                        Spacer(modifier = Modifier.height(16.dp))
                    }
                }

                // Código compacto compartido con la versión ampliada centrada.
                if (!pass.barcodeMessage.isNullOrBlank()) {
                    AnimatedVisibility(
                        visible = !isBarcodeExpanded,
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        SharedBarcodeContent(
                            pass = pass,
                            barcodeBitmap = barcodeBitmap,
                            barcodeAspect = barcodeAspect,
                            width = compactBarcodeWidth,
                            isExpanded = false,
                            sharedTransitionScope = sharedTransitionScope,
                            animatedVisibilityScope = this,
                            onClick = { isBarcodeExpanded = true }
                        )
                    }

                    if (additionalPassFields.isNotEmpty()) {
                        AnimatedVisibility(
                            visible = !isBarcodeExpanded,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut()
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                IconButton(onClick = { showPassJson = !showPassJson }) {
                                    Icon(
                                        imageVector = Icons.Default.KeyboardDoubleArrowUp,
                                        contentDescription = stringResource(
                                            id = if (showPassJson) R.string.hide_pass_json else R.string.show_pass_json
                                        ),
                                        tint = CalendarioTheme.colors.textSystem.copy(alpha = 0.7f),
                                        modifier = Modifier
                                            .size(24.dp)
                                            .graphicsLayer { rotationZ = jsonToggleRotation }
                                    )
                                }

                                if (showPassJson) {
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 8.dp),
                                        color = Color.Transparent,
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        SelectionContainer {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(12.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                additionalPassFields.forEach { field ->
                                                    Text(
                                                        text = buildAnnotatedString {
                                                            if (field.label.isNotBlank()) {
                                                                withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                                                                    append("${field.label}: ")
                                                                }
                                                            }
                                                            append(field.value)
                                                        },
                                                        modifier = Modifier.fillMaxWidth(),
                                                        color = CalendarioTheme.colors.textSystem,
                                                        fontSize = 12.sp,
                                                        lineHeight = 16.sp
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
            }

            if (!pass.barcodeMessage.isNullOrBlank()) {
                AnimatedVisibility(
                    visible = isBarcodeExpanded,
                    modifier = Modifier.fillMaxSize(),
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        SharedBarcodeContent(
                            pass = pass,
                            barcodeBitmap = barcodeBitmap,
                            barcodeAspect = barcodeAspect,
                            width = expandedBarcodeWidth,
                            isExpanded = true,
                            sharedTransitionScope = sharedTransitionScope,
                            animatedVisibilityScope = this@AnimatedVisibility,
                            onClick = { isBarcodeExpanded = false }
                        )
                    }
                }
            }
        }
    }
    }
    }

    if (showAddEventScreen) {
        AddEventScreen(
            onBackPress = { showAddEventScreen = false },
            onSave = {
                showAddEventScreen = false
                context.showToast(R.string.event_added_to_calendar)
            },
            onDelete = { showAddEventScreen = false },
            editableCalendars = editableCalendars,
            initialDate = preFilledFestivo.date,
            eventToEdit = preFilledFestivo,
            initialCalendar = initialCalendar,
            eventsByDate = eventsByDate
        )
    }

    if (showDeleteConfirmation) {
        AppDialog(
            onDismissRequest = { showDeleteConfirmation = false },
            title = stringResource(id = R.string.delete_pass_title),
            confirmButton = {
                DialogConfirmButton(
                    text = stringResource(id = R.string.delete),
                    color = Color.Red,
                    onClick = {
                        showDeleteConfirmation = false
                        onDeletePass(pass.id)
                    }
                )
            },
            dismissButton = {
                DialogDismissButton(onDismiss = { showDeleteConfirmation = false })
            }
        ) {
            Text(
                text = stringResource(id = R.string.delete_pass_confirm, pass.title),
                fontSize = 15.sp,
                color = CalendarioTheme.colors.textSystem
            )
        }
    }
}

@Composable
private fun SharedBarcodeContent(
    pass: PassItem,
    barcodeBitmap: android.graphics.Bitmap?,
    barcodeAspect: Float,
    width: androidx.compose.ui.unit.Dp,
    isExpanded: Boolean,
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope,
    onClick: () -> Unit
) {
    with(sharedTransitionScope) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.width(width)
        ) {
            Box(
                modifier = Modifier
                    .sharedElement(
                        sharedContentState = rememberSharedContentState(key = "pass-barcode-${pass.id}"),
                        animatedVisibilityScope = animatedVisibilityScope
                    )
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.White)
                    .clickable(onClick = onClick)
                    .padding(8.dp),
                contentAlignment = Alignment.Center
            ) {
                if (barcodeBitmap != null) {
                    Image(
                        bitmap = barcodeBitmap.asImageBitmap(),
                        contentDescription = stringResource(id = R.string.barcode_qr_description),
                        filterQuality = FilterQuality.None,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(barcodeAspect),
                        contentScale = ContentScale.Fit
                    )
                } else {
                    Text(
                        text = "|||||| ||||||||| |||| ||||||||",
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Black,
                        color = Color.Black,
                        letterSpacing = 2.sp
                    )
                }
            }

            val barcodeDisplayText = pass.barcodeAltText
                ?.takeIf { it.isNotBlank() }
                ?: pass.barcodeMessage.orEmpty()
            if (!isExpanded && barcodeDisplayText.isNotBlank()) {
                Text(
                    text = barcodeDisplayText,
                    modifier = Modifier.fillMaxWidth(),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.DarkGray,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

internal fun extractUsefulPassFields(
    context: Context,
    pass: PassItem
): List<PassDisplayField> {
    return try {
        val root = org.json.JSONObject(pass.rawJsonData)
        val passType = listOf("boardingPass", "eventTicket", "coupon", "generic", "ticket", "storeCard")
            .firstNotNullOfOrNull { root.optJSONObject(it) }
            ?: return emptyList()

        val backFields = passType.optJSONArray("backFields")
        val fieldArrayNames = if (backFields != null && backFields.length() > 0) {
            listOf("backFields")
        } else {
            listOf("headerFields", "primaryFields", "secondaryFields", "auxiliaryFields")
        }

        val fields = mutableListOf<PassDisplayField>()
        fieldArrayNames.forEach { arrayName ->
            val array = passType.optJSONArray(arrayName) ?: return@forEach
            for (index in 0 until array.length()) {
                val field = array.optJSONObject(index) ?: continue
                val label = field.optString("label").trim()
                val key = field.optString("key").trim()
                val value = field.optString("value").trim()
                if (value.isNotBlank()) {
                    val stablePart = key.ifBlank { index.toString() }
                    fields += PassDisplayField("$arrayName:$stablePart", label, value)
                }
            }
        }

        if (!pass.organizationName.isNullOrBlank()) {
            if (fields.none { it.value.equals(pass.organizationName, ignoreCase = true) }) {
                val label = if (pass.isTripPass()) context.getString(R.string.pass_holder_label) else ""
                fields.add(0, PassDisplayField("organizationName", label, pass.organizationName))
            }
        }

        val valuesAlreadyShown = buildSet {
            listOfNotNull(
                pass.barcodeAltText,
                pass.headerValue,
                pass.primaryFieldValue,
                pass.destinationFieldValue,
                pass.secondaryFieldValue,
                pass.auxiliaryFieldValue
            ).forEach { add(it.trim().lowercase()) }

            if (pass.isTripPass()) {
                pass.getAuxiliaryFieldsList().take(4).forEach { add(it.second.trim().lowercase()) }
                pass.getSecondaryFieldsList().take(2).forEach { add(it.second.trim().lowercase()) }
            } else {
                listOfNotNull(pass.title, pass.description, pass.expiryDateText ?: pass.headerValue ?: pass.primaryFieldValue)
                    .forEach { add(it.trim().lowercase()) }
            }
        }

        fields.mapNotNull { field ->
            if (field.value.trim().lowercase() in valuesAlreadyShown) return@mapNotNull null
            if (field.label.trim().equals(pass.title.trim(), ignoreCase = true)) return@mapNotNull null
            if (!pass.barcodeMessage.isNullOrBlank() && field.value.trim().equals(pass.barcodeMessage.trim(), ignoreCase = true)) return@mapNotNull null

            val displayLabel = if (field.id == "organizationName" && field.label.isEmpty()) {
                ""
            } else {
                localizedPassFieldLabel(context, field.label, field.id.substringAfter(':'))
                    ?: return@mapNotNull null
            }
            field.copy(label = displayLabel)
        }
    } catch (_: Exception) {
        emptyList()
    }
}

private fun localizedPassFieldLabel(context: Context, label: String, key: String): String? {
    fun normalize(text: String): String =
        java.text.Normalizer.normalize(text.lowercase(), java.text.Normalizer.Form.NFD)
            .replace(Regex("\\p{Mn}+"), "")
            .replace(Regex("[^a-z0-9]+"), " ")
            .trim()

    val translations = mapOf(
        "passenger" to R.string.pass_label_passenger,
        "traveler" to R.string.pass_label_passenger,
        "passenger name" to R.string.pass_label_passenger,
        "ticket number" to R.string.pass_label_ticket_number,
        "number of ticket" to R.string.pass_label_ticket_number,
        "numbil" to R.string.pass_label_ticket_number,
        "numero de billete" to R.string.pass_label_ticket_number,
        "card number" to R.string.pass_label_card_number,
        "number of card" to R.string.pass_label_card_number,
        "numtarjeta" to R.string.pass_label_card_number,
        "numtarjetabf" to R.string.pass_label_card_number,
        "numero de tarjeta" to R.string.pass_label_card_number,
        "booking reference" to R.string.pass_label_booking_reference,
        "reservation" to R.string.pass_label_booking_reference,
        "localizador" to R.string.pass_label_booking_reference,
        "seat" to R.string.pass_label_seat,
        "asiento" to R.string.pass_label_seat,
        "carriage" to R.string.pass_label_carriage,
        "car" to R.string.pass_label_carriage,
        "coche" to R.string.pass_label_carriage,
        "train" to R.string.pass_label_train,
        "tren" to R.string.pass_label_train,
        "departure" to R.string.pass_label_departure,
        "origin" to R.string.pass_label_origin,
        "destination" to R.string.pass_label_destination,
        "date of birth" to R.string.pass_label_date_of_birth,
        "fechanac" to R.string.pass_label_date_of_birth,
        "document" to R.string.pass_label_document,
        "identity document" to R.string.pass_label_document,
        "doc" to R.string.pass_label_document,
        "price" to R.string.pass_label_price,
        "precio" to R.string.pass_label_price,
        "purchase date" to R.string.pass_label_purchase_date,
        "fechacompra" to R.string.pass_label_purchase_date,
        "fechaventa" to R.string.pass_label_purchase_date,
        "fare" to R.string.pass_label_fare,
        "tarifa" to R.string.pass_label_fare,
        "product" to R.string.pass_label_product,
        "producto" to R.string.pass_label_product,
        "conditions" to R.string.pass_label_conditions,
        "condiciones" to R.string.pass_label_conditions,
        "contact" to R.string.pass_label_contact,
        "contacto" to R.string.pass_label_contact,
        "email" to R.string.pass_label_email,
        "phone" to R.string.pass_label_phone,
        "name" to R.string.pass_label_name,
        "nombre" to R.string.pass_label_name,
        "surname" to R.string.pass_label_surname,
        "apellidos" to R.string.pass_label_surname,
        "expiration date" to R.string.pass_label_expiration_date,
        "caduca" to R.string.pass_label_expiration_date,
        "valid until" to R.string.pass_label_valid_until
    )

    val normalizedLabel = normalize(label)
    val resId = translations[normalizedLabel] ?: translations[normalize(key)]
    return resId?.let { context.getString(it) } ?: label.takeIf { it.isNotBlank() }
}

@Composable
private fun PassFieldRow(label: String, value: String, textColor: Color = CalendarioTheme.colors.textSystem) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label.uppercase(),
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = textColor.copy(alpha = 0.5f)
        )
        Text(
            text = value,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = textColor
        )
    }
}

private fun String.toCapitalizedWords(): String {
    if (this.isBlank()) return this
    return this.lowercase().split(" ").joinToString(" ") { word ->
        word.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
    }
}
