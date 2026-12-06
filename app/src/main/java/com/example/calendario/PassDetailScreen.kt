package com.example.calendario

import android.app.Activity
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Flare
import androidx.compose.ui.res.painterResource
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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
    var isMaxBrightnessActive by remember { mutableStateOf(false) }
    var showDeleteConfirmation by remember { mutableStateOf(false) }

    DisposableEffect(isMaxBrightnessActive) {
        val window = activity?.window
        val originalBrightness = window?.attributes?.screenBrightness ?: -1f
        if (isMaxBrightnessActive && window != null) {
            window.attributes = window.attributes.apply { screenBrightness = 1.0f }
        } else if (window != null) {
            window.attributes = window.attributes.apply { screenBrightness = originalBrightness }
        }
        onDispose {
            if (window != null) {
                window.attributes = window.attributes.apply { screenBrightness = originalBrightness }
            }
        }
    }

    val rawTitle = pass.organizationName ?: pass.title
    val formattedTitle = remember(rawTitle) {
        rawTitle.toCapitalizedWords()
    }

    AppScreen(
        title = formattedTitle,
        titleFontSize = 18.sp,
        onBackClick = onBackPress,
        scrollable = true,
        actions = {
            // 1. Brillo Máximo (Flare)
            IconButton(onClick = { isMaxBrightnessActive = !isMaxBrightnessActive }) {
                Icon(
                    imageVector = Icons.Default.Flare,
                    contentDescription = "Conmutar brillo máximo",
                    tint = if (isMaxBrightnessActive) Color(0xFFFFB300) else Color.White
                )
            }
            // 2. Compartir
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
            // 3. Eliminar (Borrar)
            IconButton(onClick = { showDeleteConfirmation = true }) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_delete_outlined),
                    contentDescription = "Eliminar pase",
                    tint = Color.White
                )
            }
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Tarjeta principal del pase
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

                    if (!pass.primaryFieldLabel.isNullOrBlank() && !pass.primaryFieldValue.isNullOrBlank()) {
                        PassFieldRow(label = pass.primaryFieldLabel, value = pass.primaryFieldValue)
                    }
                    if (!pass.secondaryFieldLabel.isNullOrBlank() && !pass.secondaryFieldValue.isNullOrBlank()) {
                        PassFieldRow(label = pass.secondaryFieldLabel, value = pass.secondaryFieldValue)
                    }
                    if (!pass.auxiliaryFieldLabel.isNullOrBlank() && !pass.auxiliaryFieldValue.isNullOrBlank()) {
                        PassFieldRow(label = pass.auxiliaryFieldLabel, value = pass.auxiliaryFieldValue)
                    }
                }
            }

            // Sección de Código de Barras / QR / Localizador
            if (!pass.barcodeMessage.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.White)
                        .padding(20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "|||||| ||||||||| |||| ||||||||",
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Black,
                            color = Color.Black,
                            letterSpacing = 2.sp
                        )
                        Text(
                            text = pass.barcodeMessage,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.Black,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Formato: ${pass.barcodeFormat ?: "QR"}" + if (isMaxBrightnessActive) " (Brillo 100%)" else "",
                            fontSize = 11.sp,
                            color = Color.Gray,
                            textAlign = TextAlign.Center
                        )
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
