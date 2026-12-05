package com.example.calendario

import android.app.Activity
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.res.painterResource
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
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
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(passes) { pass ->
                    PassCardItem(
                        pass = pass,
                        onClick = {
                            selectedPassToView = pass
                        }
                    )
                }
            }
        }
    }

    if (selectedPassToView != null) {
        PassDetailDialog(
            pass = selectedPassToView!!,
            onDelete = {
                passToDelete = selectedPassToView
                selectedPassToView = null
            },
            onDismissRequest = { selectedPassToView = null }
        )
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

@Composable
private fun PassCardItem(
    pass: PassItem,
    onClick: () -> Unit
) {
    val cardBg = getThemeCardBackground()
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
            .clickable(onClick = onClick),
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
            // Logo izquierdo
            if (bitmap != null) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = null,
                    modifier = Modifier.size(36.dp).clip(RoundedCornerShape(6.dp))
                )
            } else {
                Box(
                    modifier = Modifier.size(36.dp).clip(RoundedCornerShape(6.dp)).background(CalendarioTheme.colors.cabecera),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_wallet_custom),
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            // Textos derechos (Header label arriba en fucsia/magenta, Header value abajo)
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
                if (!pass.headerValue.isNullOrBlank()) {
                    Text(
                        text = pass.headerValue,
                        fontSize = 13.sp,
                        lineHeight = 13.sp,
                        fontWeight = FontWeight.Normal,
                        color = CalendarioTheme.colors.textSystem,
                        textAlign = TextAlign.End,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                } else if (pass.primaryFieldValue != null) {
                    Text(
                        text = pass.primaryFieldValue,
                        fontSize = 13.sp,
                        lineHeight = 13.sp,
                        fontWeight = FontWeight.Normal,
                        color = CalendarioTheme.colors.textSystem,
                        textAlign = TextAlign.End,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
