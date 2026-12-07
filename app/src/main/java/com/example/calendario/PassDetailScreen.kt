package com.example.calendario

import android.app.Activity
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.res.painterResource
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.calendario.ui.theme.CalendarioTheme

@Composable
fun PassDetailScreen(
    pass: PassItem,
    onBackPress: () -> Unit,
    onDeletePass: (String) -> Unit
) {
    val context = LocalContext.current
    val activity = context as? Activity
    var isBarcodeExpanded by remember(pass.id) { mutableStateOf(false) }
    var showDeleteConfirmation by remember { mutableStateOf(false) }
    val passFieldSpacing = (-8).dp
    val scrollState = rememberScrollState()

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

    val rawTitle = pass.organizationName ?: pass.title
    val formattedTitle = remember(rawTitle) {
        rawTitle.toCapitalizedWords()
    }

    val bitmap = remember(pass.logoPath) {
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
            if (!isBarcodeExpanded) {
                // 1. Compartir
                IconButton(onClick = {
                    val shareText = buildString {
                        append(pass.title)
                        if (!pass.organizationName.isNullOrBlank()) append("\n${pass.organizationName}")
                        if (!pass.primaryFieldValue.isNullOrBlank()) append("\n${pass.primaryFieldLabel ?: ""}: ${pass.primaryFieldValue}")
                        if (!pass.barcodeMessage.isNullOrBlank()) append("\nCódigo: ${pass.barcodeMessage}")
                    }
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_SUBJECT, pass.title)
                        putExtra(Intent.EXTRA_TEXT, shareText)
                    }
                    context.startActivity(Intent.createChooser(intent, "Compartir pase"))
                }) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_share_outlined),
                        contentDescription = "Compartir pase",
                        tint = Color.White
                    )
                }
                // 2. Eliminar (Borrar)
                IconButton(onClick = { showDeleteConfirmation = true }) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_delete_outlined),
                        contentDescription = "Eliminar pase",
                        tint = Color.White
                    )
                }
            }
        }
    ) {
        val isTrip = pass.isTripPass()
        val cardBg = getThemeCardBackground()
        val cardTextColor = CalendarioTheme.colors.textSystem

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

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(cardBg)
                        .border(1.dp, CalendarioTheme.colors.textSystem.copy(alpha = 0.15f), RoundedCornerShape(16.dp))
                        .padding(20.dp)
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalAlignment = Alignment.Start
                    ) {
                        // Fila 1: Logo a la izquierda + Cabecera y Fecha a la derecha
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            if (bitmap != null) {
                                val bWidth = bitmap.width.toFloat()
                                val bHeight = bitmap.height.toFloat()
                                val aspectRatio = if (bHeight > 0) bWidth / bHeight else 1f
                                val calculatedWidth = (42f * aspectRatio).dp

                                Image(
                                    bitmap = bitmap.asImageBitmap(),
                                    contentDescription = null,
                                    contentScale = ContentScale.FillHeight,
                                    modifier = Modifier
                                        .width(calculatedWidth)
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
                    }
                }
            } else {
                // Tarjeta general para pases no de viaje
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(getThemeCardBackground())
                        .border(1.dp, CalendarioTheme.colors.textSystem.copy(alpha = 0.15f), RoundedCornerShape(16.dp))
                        .padding(20.dp)
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalAlignment = Alignment.Start
                    ) {
                        Text(
                            text = pass.title,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = CalendarioTheme.colors.textSystem
                        )

                        if (!pass.description.isNullOrBlank()) {
                            Text(
                                text = pass.description,
                                fontSize = 14.sp,
                                color = CalendarioTheme.colors.textSystem.copy(alpha = 0.7f)
                            )
                        }

                        HorizontalDivider(color = CalendarioTheme.colors.settingsBackground, thickness = 1.dp)

                        val detailVal = pass.expiryDateText ?: pass.headerValue ?: pass.primaryFieldValue
                        if (!detailVal.isNullOrBlank()) {
                            PassFieldRow(label = pass.headerLabel ?: "Detalle", value = detailVal)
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

    if (showDeleteConfirmation) {
        AppDialog(
            onDismissRequest = { showDeleteConfirmation = false },
            title = "Eliminar pase",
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
                text = "¿Eliminar el pase \"${pass.title}\"?",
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
                        contentDescription = "Código de barras / QR",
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

@Composable
private fun PassFieldRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label.uppercase(),
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = CalendarioTheme.colors.textSystem.copy(alpha = 0.5f)
        )
        Text(
            text = value,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = CalendarioTheme.colors.textSystem
        )
    }
}

private fun String.toCapitalizedWords(): String {
    if (this.isBlank()) return this
    return this.lowercase().split(" ").joinToString(" ") { word ->
        word.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
    }
}
