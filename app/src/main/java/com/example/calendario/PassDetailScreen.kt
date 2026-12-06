package com.example.calendario

import android.app.Activity
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Flare
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.calendario.ui.theme.CalendarioTheme

@Composable
fun PassDetailScreen(
    pass: PassItem,
    onBackPress: () -> Unit
) {
    val context = LocalContext.current
    val activity = context as? Activity
    var isMaxBrightnessActive by remember { mutableStateOf(false) }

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

    AppScreen(
        title = pass.organizationName ?: pass.title,
        onBackClick = onBackPress,
        scrollable = true,
        actions = {
            IconButton(onClick = { isMaxBrightnessActive = !isMaxBrightnessActive }) {
                Icon(
                    imageVector = Icons.Default.Flare,
                    contentDescription = "Conmutar brillo máximo",
                    tint = if (isMaxBrightnessActive) Color(0xFFFFB300) else Color.White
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
