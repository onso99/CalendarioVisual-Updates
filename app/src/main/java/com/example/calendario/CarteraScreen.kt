package com.example.calendario

import android.app.Activity
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.ColorUtils
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.ui.res.painterResource
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
fun CarteraScreen(
    onBackPress: () -> Unit
) {
    val context = LocalContext.current
    var passes by remember { mutableStateOf(PassManager.getSavedPasses(context)) }
    var passToDelete by remember { mutableStateOf<PassItem?>(null) }
    var selectedPassToView by remember { mutableStateOf<PassItem?>(null) }
    var reorderPassId by remember { mutableStateOf<String?>(null) }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
        onResult = { result ->
            if (result.resultCode == Activity.RESULT_OK) {
                result.data?.data?.let { uri ->
                    val parsedPass = PassParser.parsePass(context, uri)
                    if (parsedPass != null) {
                        PassManager.savePass(context, parsedPass)
                        passes = PassManager.getSavedPasses(context)
                        context.showToast("Pase importado con éxito")
                    } else {
                        context.showToast("No se pudo leer el archivo de pase")
                    }
                }
            }
        }
    )

    val launchImport = {
        importLauncher.launch(Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "*/*"
        })
    }

    if (selectedPassToView != null) {
        PassDetailScreen(
            pass = selectedPassToView!!,
            onBackPress = { selectedPassToView = null },
            onDeletePass = { passId ->
                PassManager.deletePass(context, passId)
                passes = PassManager.getSavedPasses(context)
                selectedPassToView = null
                context.showToast("Pase eliminado")
            }
        )
        return
    }

    AppScreen(
        title = "Cartera",
        onBackClick = onBackPress,
        scrollable = false,
        actions = {
            IconButton(onClick = launchImport) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_folder_open_custom),
                    contentDescription = "Importar pase",
                    tint = Color.White
                )
            }
        }
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (reorderPassId != null) {
                        Modifier.clickable(
                            indication = null,
                            interactionSource = remember { MutableInteractionSource() }
                        ) {
                            reorderPassId = null
                        }
                    } else Modifier
                )
        ) {
            if (passes.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(getThemeCardBackground())
                            .padding(28.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_wallet_custom),
                                contentDescription = null,
                                tint = CalendarioTheme.colors.cabecera,
                                modifier = Modifier.size(64.dp)
                            )

                            Text(
                                text = "Tu Cartera está vacía",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = CalendarioTheme.colors.textSystem,
                                textAlign = TextAlign.Center
                            )

                            Text(
                                text = "Guarda aquí tus billetes de transporte, entradas y tarjetas digitales para tenerlos siempre accesibles en 1 toque.",
                                fontSize = 14.sp,
                                color = CalendarioTheme.colors.textSystem.copy(alpha = 0.7f),
                                textAlign = TextAlign.Center,
                                lineHeight = 20.sp
                            )

                            Spacer(modifier = Modifier.height(4.dp))

                            Button(
                                onClick = launchImport,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = CalendarioTheme.colors.cabecera,
                                    contentColor = Color.White
                                ),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_folder_open_custom),
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                    tint = Color.White
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Importar pase (.pkpass / .cvo)")
                            }
                        }
                    }
                }
            } else {
                val (trips, cards) = passes.partition { it.isTripPass() }
                val sortedTrips = trips.sortedBy { it.headerValue ?: it.title }
                var localCards by remember(passes) { mutableStateOf(cards) }
                LaunchedEffect(passes) {
                    localCards = passes.filter { !it.isTripPass() }
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (sortedTrips.isNotEmpty()) {
                        items(sortedTrips, key = { it.id }) { pass ->
                            Box(modifier = Modifier.animateItem()) {
                                PassCardItem(
                                    pass = pass,
                                    isReordering = false,
                                    onClick = {
                                        if (reorderPassId != null) {
                                            reorderPassId = null
                                        } else {
                                            selectedPassToView = pass
                                        }
                                    },
                                    onLongClick = {},
                                    onMoveUp = null,
                                    onMoveDown = null
                                )
                            }
                        }
                    }
                    if (localCards.isNotEmpty()) {
                        if (sortedTrips.isNotEmpty()) {
                            item(key = "spacer_trips_cards") {
                                Spacer(modifier = Modifier.height(4.dp))
                            }
                        }
                        itemsIndexed(localCards, key = { _, pass -> pass.id }) { index, pass ->
                            val isReordering = reorderPassId == pass.id
                            Box(modifier = Modifier.animateItem()) {
                                PassCardItem(
                                    pass = pass,
                                    isReordering = isReordering,
                                    onClick = {
                                        if (reorderPassId != null) {
                                            reorderPassId = null
                                        } else {
                                            selectedPassToView = pass
                                        }
                                    },
                                    onLongClick = {
                                        reorderPassId = if (reorderPassId == pass.id) null else pass.id
                                    },
                                    onMoveUp = if (index > 0) {
                                        {
                                            val mutable = localCards.toMutableList()
                                            val item = mutable.removeAt(index)
                                            mutable.add(index - 1, item)
                                            localCards = mutable
                                            val newPasses = sortedTrips + localCards
                                            PassManager.savePassesOrder(context, newPasses)
                                            passes = PassManager.getSavedPasses(context)
                                        }
                                    } else null,
                                    onMoveDown = if (index < localCards.size - 1) {
                                        {
                                            val mutable = localCards.toMutableList()
                                            val item = mutable.removeAt(index)
                                            mutable.add(index + 1, item)
                                            localCards = mutable
                                            val newPasses = sortedTrips + localCards
                                            PassManager.savePassesOrder(context, newPasses)
                                            passes = PassManager.getSavedPasses(context)
                                        }
                                    } else null
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (passToDelete != null) {
        DeletePassDialog(
            passTitle = passToDelete!!.title,
            onDismissRequest = { passToDelete = null },
            onConfirm = {
                PassManager.deletePass(context, passToDelete!!.id)
                passes = PassManager.getSavedPasses(context)
                passToDelete = null
                context.showToast("Pase eliminado")
            }
        )
    }
}

private fun PassItem.isTripPass(): Boolean {
    val raw = rawJsonData.lowercase()
    val titleLower = title.lowercase()
    val descLower = (description ?: "").lowercase()

    val isCardOrDiscount = titleLower.contains("tarjeta") || titleLower.contains("dorada") ||
            titleLower.contains("fideliz") || titleLower.contains("descuento") ||
            titleLower.contains("puntos") || titleLower.contains("club") ||
            descLower.contains("tarjeta") || descLower.contains("descuento") ||
            raw.contains("\"coupon\"") || raw.contains("\"generic\"")

    val isTripPattern = raw.contains("boardingpass") ||
            raw.contains("pktransittypetrain") ||
            raw.contains("pktransittypeair") ||
            raw.contains("pktransittypebus") ||
            raw.contains("renfe") || raw.contains("iryo") || raw.contains("ouigo") ||
            raw.contains("iberia") || raw.contains("vueling") || raw.contains("alsa") ||
            titleLower.contains("viaje") || titleLower.contains("tren") || titleLower.contains("vuelo") ||
            descLower.contains("billete") || descLower.contains("embarque")

    return !isCardOrDiscount && isTripPattern
}

@Composable
private fun DeletePassDialog(
    passTitle: String,
    onDismissRequest: () -> Unit,
    onConfirm: () -> Unit
) {
    AppDialog(
        onDismissRequest = onDismissRequest,
        title = "Eliminar pase",
        confirmButton = {
            DialogConfirmButton(
                text = stringResource(id = R.string.delete),
                color = Color.Red,
                onClick = onConfirm
            )
        },
        dismissButton = {
            DialogDismissButton(onDismiss = onDismissRequest)
        }
    ) {
        Text(
            text = "¿Eliminar el pase \"$passTitle\"?",
            fontSize = 15.sp,
            color = CalendarioTheme.colors.textSystem
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PassCardItem(
    pass: PassItem,
    isReordering: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onMoveUp: (() -> Unit)?,
    onMoveDown: (() -> Unit)?
) {
    val themeCardBg = getThemeCardBackground()
    val cardBg = remember(pass.id, pass.backgroundColorHex) {
        if (!pass.isTripPass() && !pass.backgroundColorHex.isNullOrBlank()) {
            parseHexOrRgbColor(pass.backgroundColorHex, themeCardBg)
        } else {
            themeCardBg
        }
    }
    val cardTextColor = cardBg.getContrastColor(Color.White)
    val isBgDark = ColorUtils.calculateLuminance(CalendarioTheme.colors.fondoSecciones.toArgb()) < 0.5
    val cardBorderColor = if (isBgDark) Color.White.copy(alpha = 0.8f) else Color.Black.copy(alpha = 0.8f)

    val bitmap = remember(pass.logoPath) {
        pass.logoPath?.let { path ->
            try {
                android.graphics.BitmapFactory.decodeFile(path)
            } catch (_: Exception) { null }
        }
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .border(
                width = 1.dp,
                color = if (isReordering) CalendarioTheme.colors.cabecera else cardBorderColor,
                shape = RoundedCornerShape(12.dp)
            )
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            ),
        colors = CardDefaults.cardColors(containerColor = cardBg),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Logo izquierdo (Altura fija 38.dp sin límite de ancho)
            if (bitmap != null) {
                val bWidth = bitmap.width.toFloat()
                val bHeight = bitmap.height.toFloat()
                val aspectRatio = if (bHeight > 0) bWidth / bHeight else 1f
                val calculatedWidth = (38f * aspectRatio).dp

                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = null,
                    contentScale = ContentScale.FillHeight,
                    modifier = Modifier
                        .width(calculatedWidth)
                        .height(38.dp)
                        .clip(RoundedCornerShape(6.dp))
                )
            } else {
                Box(
                    modifier = Modifier.size(38.dp).clip(RoundedCornerShape(6.dp)).background(CalendarioTheme.colors.cabecera),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_wallet_custom),
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            // Textos derechos
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy((-2).dp)
            ) {
                if (!pass.headerLabel.isNullOrBlank()) {
                    Text(
                        text = pass.headerLabel.uppercase(),
                        fontSize = 11.sp,
                        lineHeight = 11.sp,
                        fontWeight = FontWeight.Normal,
                        color = Color(0xFFD81B60), // Fucsia/Magenta inspirado en Renfe
                        textAlign = TextAlign.End,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                val displayValue = if (!pass.isTripPass()) {
                    pass.expiryDateText ?: pass.headerValue ?: pass.secondaryFieldValue ?: pass.primaryFieldValue
                } else {
                    pass.headerValue ?: pass.secondaryFieldValue ?: pass.primaryFieldValue
                }
                if (!displayValue.isNullOrBlank()) {
                    Text(
                        text = displayValue,
                        fontSize = 11.sp,
                        lineHeight = 11.sp,
                        fontWeight = FontWeight.Normal,
                        color = cardTextColor,
                        textAlign = TextAlign.End,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Botones inteligentes de flechas Arriba/Abajo (si isReordering es true) con color de contraste inteligente
            if (isReordering) {
                Spacer(modifier = Modifier.width(8.dp))
                val arrowTint = cardBg.getContrastColor(Color.White)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    if (onMoveUp != null) {
                        IconButton(onClick = onMoveUp, modifier = Modifier.size(32.dp)) {
                            Icon(
                                imageVector = Icons.Default.ArrowUpward,
                                contentDescription = "Mover arriba",
                                tint = arrowTint,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    if (onMoveDown != null) {
                        IconButton(onClick = onMoveDown, modifier = Modifier.size(32.dp)) {
                            Icon(
                                imageVector = Icons.Default.ArrowDownward,
                                contentDescription = "Mover abajo",
                                tint = arrowTint,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun parseHexOrRgbColor(colorStr: String?, fallback: Color): Color {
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
            Color(android.graphics.Color.parseColor(trimmed))
        }
    } catch (_: Exception) {
        fallback
    }
}
