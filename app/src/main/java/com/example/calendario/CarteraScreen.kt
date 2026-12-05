package com.example.calendario

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.FolderOpen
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
fun CarteraScreen(
    onBackPress: () -> Unit
) {
    val context = LocalContext.current

    AppScreen(
        title = "Cartera",
        onBackClick = onBackPress,
        scrollable = false,
        actions = {
            IconButton(onClick = {
                context.showToast("Importación de pases disponible en Fase 2")
            }) {
                Icon(
                    imageVector = Icons.Outlined.FolderOpen,
                    contentDescription = "Importar pase",
                    tint = Color.White
                )
            }
        }
    ) {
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
                        imageVector = Icons.Outlined.AccountBalanceWallet,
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
                        onClick = {
                            context.showToast("Importación de pases disponible en Fase 2")
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CalendarioTheme.colors.cabecera,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.FolderOpen,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Importar pase (.pkpass / .cvo)")
                    }
                }
            }
        }
    }
}
