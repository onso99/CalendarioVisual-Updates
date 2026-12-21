package com.example.calendario

import android.app.Activity
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.scale
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCard
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CardMembership
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MoreVert
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds
import androidx.compose.material.icons.filled.QrCode
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.ui.res.painterResource
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.calendario.ui.theme.CalendarioTheme

@Composable
fun CarteraScreen(
    onBackPress: () -> Unit,
    initialPass: PassItem? = null,
    onConsumeInitialPass: () -> Unit = {}
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    var passes by remember { mutableStateOf(PassManager.getSavedPasses(context)) }
    var passToDelete by remember { mutableStateOf<PassItem?>(null) }
    var selectedPassToView by remember { mutableStateOf(initialPass) }
    var passToEditPresentation by remember { mutableStateOf<PassItem?>(null) }
    var passToEditManual by remember { mutableStateOf<PassItem?>(null) }
    var showCreatePassScreen by remember { mutableStateOf(false) }
    var scannedCodeForCreate by remember { mutableStateOf("") }
    var scannedIsQrForCreate by remember { mutableStateOf(false) }
    var showDeleteExpiredDialog by remember { mutableStateOf(false) }
    var showImportDuplicateDialog by remember { mutableStateOf(false) }
    var pendingImportPass by remember { mutableStateOf<PassItem?>(null) }
    var reorderPassId by remember { mutableStateOf<String?>(null) }

    var infoMessage by remember { mutableStateOf<String?>(null) }
    val hintMsg = stringResource(id = R.string.long_press_to_move_passes)

    LaunchedEffect(Unit) {
        infoMessage = hintMsg
    }

    LaunchedEffect(infoMessage) {
        if (infoMessage != null) {
            delay(5000.milliseconds)
            infoMessage = null
        }
    }

    LaunchedEffect(initialPass) {
        if (initialPass != null) {
            passes = PassManager.getSavedPasses(context)
            selectedPassToView = initialPass
            onConsumeInitialPass()
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
        onResult = { result ->
            if (result.resultCode == Activity.RESULT_OK) {
                result.data?.data?.let { uri ->
                    val parsedPass = PassParser.parsePass(context, uri)
                    if (parsedPass != null) {
                        val existingPasses = PassManager.getSavedPasses(context)
                        val duplicate = existingPasses.firstOrNull { 
                            !it.isTripPass() && it.title.trim().equals(parsedPass.title.trim(), ignoreCase = true) 
                        }
                        if (duplicate != null) {
                            pendingImportPass = parsedPass
                            showImportDuplicateDialog = true
                        } else {
                            PassManager.savePass(context, parsedPass)
                            passes = PassManager.getSavedPasses(context)
                            context.showToast(R.string.pass_imported_success)
                        }
                    } else {
                        context.showToast(R.string.error_reading_pass_file)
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

    if (showCreatePassScreen) {
        CreatePassScreen(
            initialCodeNumber = scannedCodeForCreate,
            initialIsQr = scannedIsQrForCreate,
            onBack = {
                showCreatePassScreen = false
                scannedCodeForCreate = ""
            },
            onSave = { newPass ->
                PassManager.savePass(context, newPass)
                passes = PassManager.getSavedPasses(context)
                showCreatePassScreen = false
                scannedCodeForCreate = ""
                context.showToast(R.string.pass_created_success)
            }
        )
        return
    }

    if (passToEditManual != null) {
        val pass = passToEditManual!!
        CreatePassScreen(
            editPass = pass,
            onBack = {
                passToEditManual = null
                selectedPassToView = PassManager.getSavedPasses(context).firstOrNull { it.id == pass.id } ?: pass
            },
            onSave = { updatedPass ->
                PassManager.savePass(context, updatedPass)
                passes = PassManager.getSavedPasses(context)
                passToEditManual = null
                selectedPassToView = updatedPass
                context.showToast(R.string.pass_created_success)
            }
        )
        return
    }

    if (passToEditPresentation != null) {
        val pass = passToEditPresentation!!
        PassPresentationEditorScreen(
            pass = pass,
            onBack = {
                passToEditPresentation = null
                selectedPassToView = PassManager.getSavedPasses(context).firstOrNull { it.id == pass.id } ?: pass
            },
            onSave = { updatedPass ->
                PassManager.updatePresentation(context, updatedPass)
                passes = PassManager.getSavedPasses(context)
                passToEditPresentation = null
                selectedPassToView = updatedPass
                context.showToast(R.string.wallet_presentation_saved)
            }
        )
        return
    }

    if (selectedPassToView != null) {
        PassDetailScreen(
            pass = selectedPassToView!!,
            onBackPress = { selectedPassToView = null },
            onEditPresentation = {
                if (selectedPassToView!!.isManuallyCreated()) {
                    passToEditManual = selectedPassToView
                } else {
                    passToEditPresentation = selectedPassToView
                }
                selectedPassToView = null
            },
            onDeletePass = { passId ->
                PassManager.deletePass(context, passId)
                passes = PassManager.getSavedPasses(context)
                selectedPassToView = null
                context.showToast(R.string.pass_deleted_msg)
            }
        )
        return
    }

    AppScreen(
        title = stringResource(id = R.string.wallet_title),
        onBackClick = onBackPress,
        bannerMessage = infoMessage,
        isBannerVisible = infoMessage != null,
        bannerIcon = Icons.Default.Info,
        bannerIconColor = CalendarioTheme.colors.cabecera,
        scrollable = false,
        actions = {
            var showWalletMenu by remember { mutableStateOf(false) }
            Box {
                IconButton(onClick = { showWalletMenu = true }) {
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = stringResource(id = R.string.more_options),
                        tint = Color.White
                    )
                }
                AppOverflowMenu(
                    expanded = showWalletMenu,
                    onDismissRequest = { showWalletMenu = false }
                ) {
                    DropdownMenuItem(
                        text = { Text(stringResource(id = R.string.import_file_menu_title), color = CalendarioTheme.colors.textSystem) },
                        leadingIcon = { Icon(painter = painterResource(id = R.drawable.ic_folder_open_custom), contentDescription = null, tint = CalendarioTheme.colors.textSystem) },
                        onClick = {
                            showWalletMenu = false
                            launchImport()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(id = R.string.create_pass_menu_title), color = CalendarioTheme.colors.textSystem) },
                        leadingIcon = { Icon(imageVector = Icons.Default.AddCard, contentDescription = null, tint = CalendarioTheme.colors.textSystem) },
                        onClick = {
                            showWalletMenu = false
                            showCreatePassScreen = true
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(id = R.string.scan_code_menu_title), color = CalendarioTheme.colors.textSystem) },
                        leadingIcon = { Icon(imageVector = Icons.Default.QrCodeScanner, contentDescription = null, tint = CalendarioTheme.colors.textSystem) },
                        onClick = {
                            showWalletMenu = false
                            try {
                                val scanner = com.google.mlkit.vision.codescanner.GmsBarcodeScanning.getClient(context)
                                scanner.startScan()
                                    .addOnSuccessListener { barcode ->
                                        val scannedValue = barcode.rawValue ?: ""
                                        val format = barcode.format
                                        val isQr = format == com.google.mlkit.vision.barcode.common.Barcode.FORMAT_QR_CODE
                                        scannedCodeForCreate = scannedValue
                                        scannedIsQrForCreate = isQr
                                        showCreatePassScreen = true
                                    }
                                    .addOnFailureListener { e ->
                                        context.showToast(resources.getString(R.string.error_with_message, e.localizedMessage ?: ""))
                                    }
                            } catch (e: Exception) {
                                context.showToast(resources.getString(R.string.error_with_message, e.localizedMessage ?: ""))
                            }
                        }
                    )
                    if (passes.any { it.isExpired() }) {
                        DropdownMenuItem(
                            text = { Text(stringResource(id = R.string.delete_expired_menu_title), color = CalendarioTheme.colors.textSystem) },
                            leadingIcon = { Icon(painter = painterResource(id = R.drawable.ic_delete_outlined), contentDescription = null, tint = Color.Red) },
                            onClick = {
                                showWalletMenu = false
                                showDeleteExpiredDialog = true
                            }
                        )
                    }
                }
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
                                text = stringResource(id = R.string.wallet_empty_title),
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = CalendarioTheme.colors.textSystem,
                                textAlign = TextAlign.Center
                            )

                            Text(
                                text = stringResource(id = R.string.wallet_empty_description),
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
                                Text(stringResource(id = R.string.import_pass_button))
                            }
                        }
                    }
                }
            } else {
                val (expired, active) = passes.partition { it.isExpired() }
                val (trips, cards) = active.partition { it.isTripPass() }
                val sortedTrips = trips.sortedBy { it.headerValue ?: it.title }
                val expiredPasses = remember(expired) {
                    expired.sortedByDescending { it.getParsedExpiryDate()?.toString() ?: it.title }
                }
                var localCards by remember(active) { mutableStateOf(cards) }
                LaunchedEffect(active) {
                    localCards = active.filter { !it.isTripPass() }
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(0.dp)
                ) {
                    item(key = "section_eventos") {
                        if (sortedTrips.isNotEmpty()) {
                            PassSectionGroup(
                                title = stringResource(id = R.string.category_events),
                                isFirst = true,
                                passes = sortedTrips,
                                reorderPassId = null,
                                onClick = { pass -> selectedPassToView = pass },
                                onLongClick = {},
                                onMoveUp = null,
                                onMoveDown = null,
                                maxVisibleItems = 4
                            )
                        } else {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                SectionTitle(
                                    text = stringResource(id = R.string.category_events),
                                    isFirst = true,
                                    topPadding = 32.dp
                                )
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(getThemeCardBackground())
                                        .border(1.dp, CalendarioTheme.colors.textSystem.copy(alpha = 0.15f), RoundedCornerShape(16.dp))
                                        .padding(16.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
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
                                        Text(stringResource(id = R.string.import_pass_button))
                                    }
                                }
                            }
                        }
                    }
                    if (localCards.isNotEmpty()) {
                        item(key = "section_permanentes") {
                            PassSectionGroup(
                                title = stringResource(id = R.string.category_permanent),
                                isFirst = false,
                                passes = localCards,
                                reorderPassId = reorderPassId,
                                onClick = { pass ->
                                    if (reorderPassId != null) {
                                        reorderPassId = null
                                    } else {
                                        selectedPassToView = pass
                                    }
                                },
                                onLongClick = { pass ->
                                    reorderPassId = if (reorderPassId == pass.id) null else pass.id
                                },
                                onMoveUp = { index ->
                                    val mutable = localCards.toMutableList()
                                    val item = mutable.removeAt(index)
                                    mutable.add(index - 1, item)
                                    localCards = mutable
                                    val newPasses = sortedTrips + localCards + expiredPasses
                                    PassManager.savePassesOrder(context, newPasses)
                                    passes = PassManager.getSavedPasses(context)
                                },
                                onMoveDown = { index ->
                                    val mutable = localCards.toMutableList()
                                    val item = mutable.removeAt(index)
                                    mutable.add(index + 1, item)
                                    localCards = mutable
                                    val newPasses = sortedTrips + localCards + expiredPasses
                                    PassManager.savePassesOrder(context, newPasses)
                                    passes = PassManager.getSavedPasses(context)
                                },
                                maxVisibleItems = 6
                            )
                        }
                    }
                    if (expiredPasses.isNotEmpty()) {
                        item(key = "section_caducados") {
                            PassSectionGroup(
                                title = stringResource(id = R.string.category_expired),
                                isFirst = false,
                                passes = expiredPasses,
                                reorderPassId = null,
                                onClick = { pass -> selectedPassToView = pass },
                                onLongClick = {},
                                onMoveUp = null,
                                onMoveDown = null,
                                maxVisibleItems = 3
                            )
                        }
                    }
                }
            }
        }
    }

    if (showDeleteExpiredDialog) {
        val deletedMsg = stringResource(id = R.string.expired_passes_deleted_msg)
        AppDialog(
            onDismissRequest = { showDeleteExpiredDialog = false },
            title = stringResource(id = R.string.delete_expired_dialog_title),
            confirmButton = {
                DialogConfirmButton(
                    text = stringResource(id = R.string.delete),
                    color = Color.Red,
                    onClick = {
                        showDeleteExpiredDialog = false
                        val expiredList = passes.filter { it.isExpired() }
                        expiredList.forEach { pass ->
                            PassManager.deletePass(context, pass.id)
                        }
                        passes = PassManager.getSavedPasses(context)
                        context.showToast(deletedMsg)
                    }
                )
            },
            dismissButton = {
                DialogDismissButton(onDismiss = { showDeleteExpiredDialog = false })
            }
        ) {
            Text(
                text = stringResource(id = R.string.delete_expired_confirm),
                fontSize = 15.sp,
                color = CalendarioTheme.colors.textSystem
            )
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
                context.showToast(R.string.pass_deleted_msg)
            }
        )
    }

    if (showImportDuplicateDialog && pendingImportPass != null) {
        val passToSave = pendingImportPass!!
        AppDialog(
            onDismissRequest = { showImportDuplicateDialog = false },
            title = "Pase existente",
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(
                        onClick = {
                            showImportDuplicateDialog = false
                            val newPass = passToSave.copy(id = java.util.UUID.randomUUID().toString())
                            PassManager.savePassForceNew(context, newPass)
                            passes = PassManager.getSavedPasses(context)
                            pendingImportPass = null
                            context.showToast(R.string.pass_imported_success)
                        }
                    ) {
                        Text("Crear nuevo", color = CalendarioTheme.colors.cabecera)
                    }
                    DialogConfirmButton(
                        text = "Reemplazar",
                        color = Color.Red,
                        onClick = {
                            showImportDuplicateDialog = false
                            PassManager.savePass(context, passToSave)
                            passes = PassManager.getSavedPasses(context)
                            pendingImportPass = null
                            context.showToast(R.string.pass_imported_success)
                        }
                    )
                }
            },
            dismissButton = {
                DialogDismissButton(onDismiss = { showImportDuplicateDialog = false })
            }
        ) {
            Text(
                text = "Ya existe un pase con el nombre \"${passToSave.title}\". ¿Qué deseas hacer al importar?",
                fontSize = 15.sp,
                color = CalendarioTheme.colors.textSystem
            )
        }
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
        title = stringResource(id = R.string.delete_pass_title),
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
            text = stringResource(id = R.string.delete_pass_confirm, passTitle),
            fontSize = 15.sp,
            color = CalendarioTheme.colors.textSystem
        )
    }
}

@Composable
private fun PassCardItem(
    pass: PassItem,
    isReordering: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onMoveUp: (() -> Unit)?,
    onMoveDown: (() -> Unit)?,
    onLogoClick: (() -> Unit)? = null,
    shape: Shape = RoundedCornerShape(16.dp),
    logoVersion: Long = 0L
) {
    val themeCardBg = Color.Transparent
    val hasCustomBackground = !pass.isTripPass() && !pass.backgroundColorHex.isNullOrBlank()
    val cardBg = remember(pass.id, pass.backgroundColorHex) {
        if (hasCustomBackground) {
            parseHexOrRgbColor(pass.backgroundColorHex, themeCardBg)
        } else {
            themeCardBg
        }
    }
    val isTrip = pass.isTripPass()
    val selectedCardField = remember(pass.rawJsonData, pass.cardDisplayFieldId) {
        pass.cardDisplayFieldId?.let { selectedId ->
            pass.getAvailableCardFields().firstOrNull { it.id == selectedId }
        }
    }
    val defaultTextColor = CalendarioTheme.colors.textSystem
    val cardTextColor = remember(pass.id, pass.labelColorHex, cardBg, isTrip) {
        if (!isTrip && !pass.labelColorHex.isNullOrBlank()) {
            parseHexOrRgbColor(pass.labelColorHex, cardBg.getContrastColor(Color.White))
        } else if (hasCustomBackground) {
            cardBg.getContrastColor(Color.White)
        } else {
            defaultTextColor
        }
    }
    val bitmap = remember(
        pass.logoPath,
        logoVersion,
        pass.logoPath?.let { path ->
            try {
                val file = java.io.File(path)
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

    val isExpired = remember(pass.id, pass.rawJsonData, pass.expiryDateText) { pass.isExpired() }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(shape)
            .background(cardBg)
            .then(
                if (isReordering) {
                    Modifier.border(2.dp, CalendarioTheme.colors.cabecera, shape)
                } else Modifier
            )
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .alpha(if (isExpired) 0.65f else 1.0f)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            if (bitmap != null) {
                val bWidth = bitmap.width.toFloat()
                val bHeight = bitmap.height.toFloat()
                val aspectRatio = if (bHeight > 0) bWidth / bHeight else 1f
                val calculatedWidth = (30f * aspectRatio).dp

                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = null,
                    contentScale = ContentScale.FillHeight,
                    modifier = Modifier
                        .width(calculatedWidth)
                        .height(30.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .then(if (onLogoClick != null) Modifier.clickable(onClick = onLogoClick) else Modifier)
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(CalendarioTheme.colors.cabecera)
                        .then(if (onLogoClick != null) Modifier.clickable(onClick = onLogoClick) else Modifier),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.CardMembership,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy((-2).dp)
            ) {
                if (selectedCardField != null) {
                    Text(
                        text = selectedCardField.label.uppercase(),
                        fontSize = 11.sp,
                        lineHeight = 11.sp,
                        fontWeight = FontWeight.Normal,
                        color = Color(0xFFD81B60),
                        textAlign = TextAlign.End,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = selectedCardField.value,
                        fontSize = 11.sp,
                        lineHeight = 11.sp,
                        fontWeight = FontWeight.Normal,
                        color = cardTextColor,
                        textAlign = TextAlign.End,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                } else {
                    if (!pass.headerLabel.isNullOrBlank()) {
                        Text(
                            text = pass.headerLabel.uppercase(),
                            fontSize = 11.sp,
                            lineHeight = 11.sp,
                            fontWeight = FontWeight.Normal,
                            color = Color(0xFFD81B60),
                            textAlign = TextAlign.End,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    val displayValue = if (!isTrip) {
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
                    } else {
                        Text(
                            text = pass.title,
                            fontSize = 13.sp,
                            lineHeight = 13.sp,
                            fontWeight = FontWeight.Normal,
                            color = cardTextColor,
                            textAlign = TextAlign.End,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        if (isReordering) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .align(Alignment.CenterEnd)
                    .padding(vertical = 4.dp, horizontal = 4.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            (if (cardBg == Color.Transparent) CalendarioTheme.colors.fondoSecciones else cardBg).copy(alpha = 0.90f)
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(0.dp)
                ) {
                    if (onMoveUp != null) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .width(48.dp)
                                .clickable(onClick = onMoveUp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.ArrowUpward,
                                contentDescription = stringResource(id = R.string.move_pass_up),
                                tint = cardTextColor,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    if (onMoveUp != null && onMoveDown != null) {
                        HorizontalDivider(
                            modifier = Modifier
                                .fillMaxHeight(0.6f)
                                .width(1.dp),
                            color = cardTextColor.copy(alpha = 0.2f)
                        )
                    }
                    if (onMoveDown != null) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .width(48.dp)
                                .clickable(onClick = onMoveDown),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.ArrowDownward,
                                contentDescription = stringResource(id = R.string.move_pass_down),
                                tint = cardTextColor,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }

        if (isExpired) {
            Text(
                text = stringResource(id = R.string.pass_expired).uppercase(),
                fontSize = 20.sp,
                fontWeight = FontWeight.Black,
                color = Color.Red.copy(alpha = 0.40f),
                letterSpacing = 2.sp,
                modifier = Modifier.rotate(-8f)
            )
        }
    }
}



@Composable
private fun PassPresentationEditorScreen(
    pass: PassItem,
    onBack: () -> Unit,
    onSave: (PassItem) -> Unit
) {
    var bgHex by remember(pass.id) { mutableStateOf(pass.backgroundColorHex ?: "") }
    var textHex by remember(pass.id) { mutableStateOf(pass.labelColorHex ?: "") }
    var currentLogoPath by remember(pass.id) { mutableStateOf(pass.logoPath) }
    var tempLogoPath by remember(pass.id) { mutableStateOf<String?>(null) }
    var logoVersion by remember(pass.id) { mutableLongStateOf(0L) }
    var showDiscardChangesDialog by remember { mutableStateOf(false) }

    val cancelAction = {
        tempLogoPath?.let { path ->
            try { java.io.File(path).delete() } catch (_: Exception) {}
        }
        onBack()
    }

    val hasChanges = bgHex != (pass.backgroundColorHex ?: "") ||
                     textHex != (pass.labelColorHex ?: "") ||
                     tempLogoPath != null

    val backAction = {
        if (hasChanges) {
            showDiscardChangesDialog = true
        } else {
            cancelAction()
        }
    }

    BackHandler {
        backAction()
    }

    val context = LocalContext.current
    val logoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = { uri ->
            uri?.let {
                try {
                    val inputStream = context.contentResolver.openInputStream(uri)
                    val bitmap = android.graphics.BitmapFactory.decodeStream(inputStream)
                    inputStream?.close()
                    if (bitmap != null) {
                        val maxH = 100f
                        val scale = if (bitmap.height > maxH) maxH / bitmap.height else 1f
                        val w = (bitmap.width * scale).toInt().coerceAtLeast(1)
                        val h = (bitmap.height * scale).toInt().coerceAtLeast(1)
                        val scaled = bitmap.scale(w, h, filter = true)

                        val tempFile = java.io.File(context.filesDir, "pass_logo_${pass.id}_temp.png")
                        if (tempFile.exists()) tempFile.delete()
                        java.io.FileOutputStream(tempFile).use { fos ->
                            scaled.compress(android.graphics.Bitmap.CompressFormat.PNG, 90, fos)
                        }
                        currentLogoPath = tempFile.absolutePath
                        tempLogoPath = tempFile.absolutePath
                        logoVersion = System.currentTimeMillis()
                        context.showToast(R.string.logo_updated)
                    }
                } catch (_: Exception) {
                    context.showToast(R.string.error_processing_image)
                }
            }
        }
    )

    var showColorPickerType by remember { mutableStateOf<String?>(null) } // "bg" or "text"

    val themeCardBg = getThemeCardBackground()
    val hasCustomBg = !pass.isTripPass() && bgHex.isNotBlank()
    val defaultTextColor = CalendarioTheme.colors.textSystem
    val previewBg = remember(bgHex) {
        if (hasCustomBg) parseHexOrRgbColor(bgHex, themeCardBg) else themeCardBg
    }
    val previewTextColor = remember(textHex, previewBg) {
        if (textHex.isNotBlank()) parseHexOrRgbColor(textHex, previewBg.getContrastColor(Color.White))
        else if (hasCustomBg) previewBg.getContrastColor(Color.White)
        else defaultTextColor
    }

    val previewPass = remember(pass, bgHex, textHex, currentLogoPath, logoVersion) {
        pass.copy(
            backgroundColorHex = bgHex.takeIf { it.isNotBlank() },
            labelColorHex = textHex.takeIf { it.isNotBlank() },
            logoPath = currentLogoPath
        )
    }

    val saveAction = {
        var finalLogoPath = currentLogoPath
        tempLogoPath?.let { tempPath ->
            try {
                val tempFile = java.io.File(tempPath)
                if (tempFile.exists()) {
                    val permanentFile = java.io.File(context.filesDir, "pass_logo_${pass.id}.png")
                    if (permanentFile.exists()) permanentFile.delete()
                    tempFile.copyTo(permanentFile, overwrite = true)
                    tempFile.delete()
                    finalLogoPath = permanentFile.absolutePath
                }
            } catch (_: Exception) {}
        }
        onSave(
            pass.copy(
                backgroundColorHex = bgHex.takeIf { it.isNotBlank() },
                labelColorHex = textHex.takeIf { it.isNotBlank() },
                logoPath = finalLogoPath
            )
        )
    }

    AppScreen(
        title = stringResource(id = R.string.customize_pass_title),
        onBackClick = backAction,
        scrollable = true,
        actions = {
            IconButton(
                onClick = saveAction
            ) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = stringResource(R.string.save),
                    tint = Color.White
                )
            }
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 1. Mini Ficha (Previa 1)
            PassCardItem(
                pass = previewPass,
                isReordering = false,
                onClick = {},
                onLongClick = {},
                onMoveUp = null,
                onMoveDown = null,
                logoVersion = logoVersion,
                onLogoClick = {
                    logoLauncher.launch(arrayOf("image/jpeg", "image/png"))
                }
            )

            // 2. Tarjeta Grande de Detalle (Previa 2)
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .border(1.dp, CalendarioTheme.colors.textSystem.copy(alpha = 0.15f), RoundedCornerShape(16.dp)),
                colors = CardDefaults.cardColors(containerColor = previewBg),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = previewPass.title,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = previewTextColor
                            )
                            val orgName = previewPass.organizationName
                            if (!orgName.isNullOrBlank()) {
                                Text(
                                    text = orgName,
                                    fontSize = 14.sp,
                                    color = previewTextColor.copy(alpha = 0.7f)
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = previewTextColor.copy(alpha = 0.15f), thickness = 0.5.dp)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(text = stringResource(id = R.string.pass_preview_holder_label), fontSize = 11.sp, color = previewTextColor.copy(alpha = 0.6f))
                            Text(text = stringResource(id = R.string.pass_preview_holder_name), fontSize = 15.sp, fontWeight = FontWeight.Medium, color = previewTextColor)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(text = stringResource(id = R.string.pass_preview_expiry_label), fontSize = 11.sp, color = previewTextColor.copy(alpha = 0.6f))
                            Text(text = previewPass.expiryDateText ?: stringResource(id = R.string.pass_preview_expiry_date), fontSize = 15.sp, fontWeight = FontWeight.Medium, color = previewTextColor)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(2.dp))

            // 3. Controles de Color (Texto / Fondo)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .clickable { showColorPickerType = "text" }
                        .padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(stringResource(id = R.string.preview_color_text), fontSize = 14.sp, color = CalendarioTheme.colors.textSystem, fontWeight = FontWeight.Medium)
                    ColorBox(color = if (textHex.isNotBlank()) parseHexOrRgbColor(textHex, Color.Gray) else previewTextColor, onClick = { showColorPickerType = "text" })
                }

                Spacer(modifier = Modifier.width(20.dp))

                Row(
                    modifier = Modifier
                        .clickable { showColorPickerType = "bg" }
                        .padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(stringResource(id = R.string.preview_color_background), fontSize = 14.sp, color = CalendarioTheme.colors.textSystem, fontWeight = FontWeight.Medium)
                    ColorBox(color = if (bgHex.isNotBlank()) parseHexOrRgbColor(bgHex, Color.Gray) else previewBg, onClick = { showColorPickerType = "bg" })
                }

                Spacer(modifier = Modifier.width(16.dp))

                IconButton(
                    onClick = {
                        textHex = ""
                        bgHex = ""
                    },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = stringResource(id = R.string.reset_color),
                        tint = CalendarioTheme.colors.textSystem.copy(alpha = 0.4f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }

    if (showColorPickerType != null) {
        val type = showColorPickerType!!
        val initialColor = when (type) {
            "text" -> if (textHex.isNotBlank()) parseHexOrRgbColor(textHex, previewTextColor) else previewTextColor
            else -> if (bgHex.isNotBlank()) parseHexOrRgbColor(bgHex, previewBg) else previewBg
        }
        AdvancedColorPickerDialog(
            initialColor = initialColor,
            onDismissRequest = { showColorPickerType = null },
            onColorConfirm = { selectedColor ->
                val hexString = String.format("#%06X", (0xFFFFFF and selectedColor.toArgb()))
                if (type == "text") {
                    textHex = hexString
                } else {
                    bgHex = hexString
                }
                showColorPickerType = null
            }
        )
    }

    if (showDiscardChangesDialog) {
        AppDialog(
            onDismissRequest = { showDiscardChangesDialog = false },
            title = stringResource(id = R.string.discard_changes_title),
            confirmButton = {
                DialogConfirmButton(
                    text = stringResource(id = R.string.discard),
                    color = Color.Red,
                    onClick = {
                        showDiscardChangesDialog = false
                        cancelAction()
                    }
                )
            },
            dismissButton = {
                DialogDismissButton(onDismiss = { showDiscardChangesDialog = false })
            }
        ) {
            Text(
                text = stringResource(id = R.string.discard_changes_confirmation),
                fontSize = 15.sp,
                color = CalendarioTheme.colors.textSystem
            )
        }
    }
}

@Composable
private fun PassSectionGroup(
    title: String,
    isFirst: Boolean,
    passes: List<PassItem>,
    reorderPassId: String?,
    onClick: (PassItem) -> Unit,
    onLongClick: (PassItem) -> Unit,
    onMoveUp: ((Int) -> Unit)?,
    onMoveDown: ((Int) -> Unit)?,
    maxVisibleItems: Int? = null
) {
    if (passes.isEmpty()) return

    val isScrollable = maxVisibleItems != null && passes.size > maxVisibleItems
    val maxHeight = maxVisibleItems?.takeIf { passes.size > it }?.let { count ->
        (52.dp * count) + (1.dp * (count - 1))
    }

    Column(
        modifier = Modifier.fillMaxWidth()
    ) {
        SectionTitle(
            text = title,
            isFirst = isFirst,
            topPadding = 32.dp
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(getThemeCardBackground())
                .border(
                    1.dp,
                    CalendarioTheme.colors.textSystem.copy(alpha = 0.15f),
                    RoundedCornerShape(16.dp)
                )
        ) {
            val scrollState = rememberScrollState()
            val canScrollUp by remember { derivedStateOf { scrollState.value > 0 } }
            val canScrollDown by remember { derivedStateOf { scrollState.value < scrollState.maxValue } }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (maxHeight != null) {
                            Modifier
                                .heightIn(max = maxHeight)
                                .verticalScroll(scrollState)
                        } else Modifier
                    )
            ) {
                passes.forEachIndexed { index, pass ->
                    val itemShape = when {
                        passes.size == 1 -> RoundedCornerShape(16.dp)
                        index == 0 -> RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = 0.dp, bottomEnd = 0.dp)
                        index == passes.size - 1 -> RoundedCornerShape(topStart = 0.dp, topEnd = 0.dp, bottomStart = 16.dp, bottomEnd = 16.dp)
                        else -> RoundedCornerShape(0.dp)
                    }
                    Box(modifier = Modifier.fillMaxWidth()) {
                        PassCardItem(
                            pass = pass,
                            isReordering = reorderPassId == pass.id,
                            onClick = { onClick(pass) },
                            onLongClick = { onLongClick(pass) },
                            onMoveUp = if (onMoveUp != null && index > 0) { { onMoveUp(index) } } else null,
                            onMoveDown = if (onMoveDown != null && index < passes.size - 1) { { onMoveDown(index) } } else null,
                            shape = itemShape
                        )
                    }
                    if (index < passes.size - 1) {
                        HorizontalDivider(
                            color = CalendarioTheme.colors.settingsBackground,
                            thickness = 1.dp
                        )
                    }
                }
            }

            if (isScrollable && canScrollUp) {
                ScrollShadow(isTop = true)
            }

            if (isScrollable && canScrollDown) {
                ScrollShadow(isTop = false)
            }
        }
    }
}

@Composable
private fun CreatePassScreen(
    initialCodeNumber: String = "",
    initialIsQr: Boolean = false,
    editPass: PassItem? = null,
    onBack: () -> Unit,
    onSave: (PassItem) -> Unit
) {
    val context = LocalContext.current
    val passId = remember { editPass?.id ?: java.util.UUID.randomUUID().toString() }
    var title by remember { mutableStateOf(editPass?.title ?: "") }
    var additionalText by remember { mutableStateOf(editPass?.organizationName ?: "") }
    var codeNumber by remember { mutableStateOf(editPass?.barcodeMessage ?: initialCodeNumber) }
    var isQrCode by remember { mutableStateOf(editPass?.barcodeFormat?.contains("QR", ignoreCase = true) == true || initialIsQr) }
    var bgHex by remember { mutableStateOf(editPass?.backgroundColorHex ?: "") }
    var textHex by remember { mutableStateOf(editPass?.labelColorHex ?: "") }
    var logoPath by remember { mutableStateOf(editPass?.logoPath) }
    var logoVersion by remember { mutableLongStateOf(0L) }
    var logoChanged by remember { mutableStateOf(false) }

    val logoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = { uri ->
            uri?.let {
                try {
                    val inputStream = context.contentResolver.openInputStream(uri)
                    val bitmap = android.graphics.BitmapFactory.decodeStream(inputStream)
                    inputStream?.close()
                    if (bitmap != null) {
                        val maxH = 100f
                        val scale = if (bitmap.height > maxH) maxH / bitmap.height else 1f
                        val w = (bitmap.width * scale).toInt().coerceAtLeast(1)
                        val h = (bitmap.height * scale).toInt().coerceAtLeast(1)
                        val scaled = bitmap.scale(w, h, filter = true)

                        val logoFile = java.io.File(context.filesDir, "pass_logo_$passId.png")
                        if (logoFile.exists()) logoFile.delete()
                        java.io.FileOutputStream(logoFile).use { fos ->
                            scaled.compress(android.graphics.Bitmap.CompressFormat.PNG, 90, fos)
                        }
                        logoPath = logoFile.absolutePath
                        logoVersion = System.currentTimeMillis()
                        logoChanged = true
                        context.showToast(R.string.logo_updated)
                    }
                } catch (_: Exception) {
                    context.showToast(R.string.error_processing_image)
                }
            }
        }
    )

    var showColorPickerType by remember { mutableStateOf<String?>(null) } // "bg" or "text"
    var showDiscardChangesDialog by remember { mutableStateOf(false) }
    var showDuplicatePassDialog by remember { mutableStateOf(false) }
    var pendingPassToSave by remember { mutableStateOf<PassItem?>(null) }

    val cancelAction = {
        if (logoPath != editPass?.logoPath) {
            logoPath?.let { path ->
                try { java.io.File(path).delete() } catch (_: Exception) {}
            }
        }
        onBack()
    }

    val hasChanges = if (editPass != null) {
        title != editPass.title ||
        additionalText != (editPass.organizationName ?: "") ||
        codeNumber != (editPass.barcodeMessage ?: "") ||
        isQrCode != (editPass.barcodeFormat?.contains("QR", ignoreCase = true) == true) ||
        bgHex != (editPass.backgroundColorHex ?: "") ||
        textHex != (editPass.labelColorHex ?: "") ||
        logoChanged
    } else {
        title.isNotBlank() || additionalText.isNotBlank() || codeNumber.isNotBlank() || bgHex.isNotBlank() || textHex.isNotBlank() || logoPath != null
    }

    val backAction = { if (hasChanges) showDiscardChangesDialog = true else cancelAction() }

    BackHandler {
        backAction()
    }

    val themeCardBg = getThemeCardBackground()
    val defaultTextColor = CalendarioTheme.colors.textSystem
    val previewBg = remember(bgHex) {
        if (bgHex.isNotBlank()) parseHexOrRgbColor(bgHex, themeCardBg) else themeCardBg
    }
    val previewTextColor = remember(textHex, previewBg) {
        if (textHex.isNotBlank()) parseHexOrRgbColor(textHex, previewBg.getContrastColor(Color.White))
        else defaultTextColor
    }

    val passNameErr = stringResource(R.string.error_enter_pass_name)
    val passCodeErr = stringResource(R.string.error_enter_code_number)

    AppScreen(
        title = stringResource(R.string.create_pass_title),
        onBackClick = backAction,
        scrollable = true,
        actions = {
            IconButton(
                onClick = {
                    if (title.isBlank()) {
                        context.showToast(passNameErr)
                        return@IconButton
                    }
                    if (codeNumber.isBlank()) {
                        context.showToast(passCodeErr)
                        return@IconButton
                    }
                    val jsonRaw = editPass?.rawJsonData ?: "{\"generic\": {\"primaryFields\": [{\"key\": \"code\", \"label\": \"$title\", \"value\": \"$codeNumber\"}]}}"
                    val pass = PassItem(
                        id = passId,
                        title = title,
                        organizationName = additionalText.takeIf { it.isNotBlank() },
                        description = editPass?.description,
                        barcodeMessage = codeNumber,
                        barcodeFormat = if (isQrCode) "PKBarcodeFormatQR" else "PKBarcodeFormatCode128",
                        barcodeAltText = editPass?.barcodeAltText,
                        headerLabel = editPass?.headerLabel,
                        headerValue = editPass?.headerValue,
                        primaryFieldLabel = editPass?.primaryFieldLabel,
                        primaryFieldValue = editPass?.primaryFieldValue,
                        destinationFieldLabel = editPass?.destinationFieldLabel,
                        destinationFieldValue = editPass?.destinationFieldValue,
                        secondaryFieldLabel = editPass?.secondaryFieldLabel,
                        secondaryFieldValue = editPass?.secondaryFieldValue,
                        auxiliaryFieldLabel = editPass?.auxiliaryFieldLabel,
                        auxiliaryFieldValue = editPass?.auxiliaryFieldValue,
                        expiryDateText = editPass?.expiryDateText,
                        logoPath = logoPath,
                        backgroundColorHex = bgHex.takeIf { it.isNotBlank() },
                        labelColorHex = textHex.takeIf { it.isNotBlank() },
                        rawJsonData = jsonRaw,
                        originalFilePath = editPass?.originalFilePath,
                        cardDisplayFieldId = editPass?.cardDisplayFieldId,
                        hiddenDetailFieldIds = editPass?.hiddenDetailFieldIds ?: emptySet(),
                        passTypeIdentifier = editPass?.passTypeIdentifier ?: "com.example.calendario.manual",
                        serialNumber = editPass?.serialNumber ?: "manual_$passId"
                    )
                    if (editPass == null) {
                        val existingPasses = PassManager.getSavedPasses(context)
                        val duplicate = existingPasses.firstOrNull { 
                            !it.isTripPass() && it.title.trim().equals(pass.title.trim(), ignoreCase = true) 
                        }

                        if (duplicate != null) {
                            pendingPassToSave = pass
                            showDuplicatePassDialog = true
                        } else {
                            onSave(pass)
                        }
                    } else {
                        onSave(pass)
                    }
                }
            ) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = stringResource(R.string.save),
                    tint = Color.White
                )
            }
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            // Sección 1: Información básica
            SectionTitle(text = stringResource(R.string.section_basic_info), isFirst = true, topPadding = 0.dp)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(getThemeCardBackground())
                    .border(1.dp, CalendarioTheme.colors.textSystem.copy(alpha = 0.15f), RoundedCornerShape(16.dp))
            ) {
                TextField(
                    value = title,
                    onValueChange = { title = it },
                    placeholder = { Text(stringResource(R.string.pass_name_hint), color = CalendarioTheme.colors.textSystem.copy(alpha = 0.5f)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        disabledContainerColor = Color.Transparent,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent
                    )
                )
                HorizontalDivider(color = CalendarioTheme.colors.settingsBackground, thickness = 1.dp)
                Column(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    TextField(
                        value = additionalText,
                        onValueChange = { if (it.length <= 200) additionalText = it },
                        placeholder = { Text(stringResource(R.string.pass_additional_text_hint), color = CalendarioTheme.colors.textSystem.copy(alpha = 0.5f)) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 80.dp),
                        singleLine = false,
                        maxLines = 5,
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            disabledContainerColor = Color.Transparent,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent
                        )
                    )
                    Text(
                        text = "${additionalText.length}/200",
                        fontSize = 11.sp,
                        color = CalendarioTheme.colors.textSystem.copy(alpha = 0.5f),
                        modifier = Modifier
                            .align(Alignment.End)
                            .padding(end = 12.dp, bottom = 6.dp)
                    )
                }
            }

            // Sección 2: Código de barras
            SectionTitle(text = stringResource(R.string.section_barcode), topPadding = 32.dp)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(getThemeCardBackground())
                    .border(1.dp, CalendarioTheme.colors.textSystem.copy(alpha = 0.15f), RoundedCornerShape(16.dp))
            ) {
                TextField(
                    value = codeNumber,
                    onValueChange = { codeNumber = it },
                    placeholder = { Text(stringResource(R.string.barcode_number_hint), color = CalendarioTheme.colors.textSystem.copy(alpha = 0.5f)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        disabledContainerColor = Color.Transparent,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent
                    )
                )
                HorizontalDivider(color = CalendarioTheme.colors.settingsBackground, thickness = 1.dp)

                // Fila de Chips: Barras vs QR
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val brandColor = CalendarioTheme.colors.cabecera
                    
                    // Chip 1: Barras
                    val chip1Bg = if (!isQrCode) brandColor.copy(alpha = 0.12f) else Color.Transparent
                    val chip1Border = if (!isQrCode) brandColor else CalendarioTheme.colors.textSystem.copy(alpha = 0.15f)
                    val chip1ContentColor = if (!isQrCode) brandColor else CalendarioTheme.colors.textSystem.copy(alpha = 0.7f)

                    Surface(
                        onClick = { isQrCode = false },
                        shape = RoundedCornerShape(10.dp),
                        color = chip1Bg,
                        border = androidx.compose.foundation.BorderStroke(1.dp, chip1Border),
                        modifier = Modifier
                            .weight(1f)
                            .height(36.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_barcode_outlined),
                                    contentDescription = null,
                                    tint = chip1ContentColor,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.barcode_option),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = chip1ContentColor
                                )
                            }
                        }
                    }

                    // Chip 2: QR
                    val chip2Bg = if (isQrCode) brandColor.copy(alpha = 0.12f) else Color.Transparent
                    val chip2Border = if (isQrCode) brandColor else CalendarioTheme.colors.textSystem.copy(alpha = 0.15f)
                    val chip2ContentColor = if (isQrCode) brandColor else CalendarioTheme.colors.textSystem.copy(alpha = 0.7f)

                    Surface(
                        onClick = { isQrCode = true },
                        shape = RoundedCornerShape(10.dp),
                        color = chip2Bg,
                        border = androidx.compose.foundation.BorderStroke(1.dp, chip2Border),
                        modifier = Modifier
                            .weight(1f)
                            .height(36.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.QrCode,
                                    contentDescription = null,
                                    tint = chip2ContentColor,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.qr_code_option),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = chip2ContentColor
                                )
                            }
                        }
                    }
                }
            }

            // Sección 3: Apariencia
            SectionTitle(text = stringResource(R.string.section_appearance), topPadding = 32.dp)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(getThemeCardBackground())
                    .border(1.dp, CalendarioTheme.colors.textSystem.copy(alpha = 0.15f), RoundedCornerShape(16.dp))
            ) {
                // Color de fondo
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .clickable { showColorPickerType = "bg" }
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(stringResource(R.string.color_background), color = CalendarioTheme.colors.textSystem, fontSize = 16.sp)
                    Spacer(modifier = Modifier.weight(1f))
                    if (bgHex.isNotBlank()) {
                        IconButton(
                            onClick = { bgHex = "" },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = stringResource(id = R.string.reset_color),
                                tint = CalendarioTheme.colors.cabecera,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    ColorBox(color = previewBg, onClick = { showColorPickerType = "bg" })
                }
                HorizontalDivider(color = CalendarioTheme.colors.settingsBackground, thickness = 1.dp)

                // Color de texto
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .clickable { showColorPickerType = "text" }
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(stringResource(R.string.color_text), color = CalendarioTheme.colors.textSystem, fontSize = 16.sp)
                    Spacer(modifier = Modifier.weight(1f))
                    if (textHex.isNotBlank()) {
                        IconButton(
                            onClick = { textHex = "" },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = stringResource(id = R.string.reset_color),
                                tint = CalendarioTheme.colors.cabecera,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    ColorBox(color = previewTextColor, onClick = { showColorPickerType = "text" })
                }
                HorizontalDivider(color = CalendarioTheme.colors.settingsBackground, thickness = 1.dp)

                // Logotipo
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .clickable { logoLauncher.launch(arrayOf("image/jpeg", "image/png")) }
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(stringResource(R.string.logo_option), color = CalendarioTheme.colors.textSystem, fontSize = 16.sp)
                    Spacer(modifier = Modifier.weight(1f))
                    if (logoPath != null) {
                        val bitmap = remember(logoPath, logoVersion) {
                            try {
                                android.graphics.BitmapFactory.decodeFile(logoPath)
                            } catch (_: Exception) { null }
                        }
                        if (bitmap != null) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                IconButton(
                                    onClick = {
                                        logoPath = null
                                        logoChanged = true
                                    },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        painter = painterResource(id = R.drawable.ic_delete_outlined),
                                        contentDescription = stringResource(id = R.string.delete),
                                        tint = Color.Red,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Image(
                                    bitmap = bitmap.asImageBitmap(),
                                    contentDescription = null,
                                    modifier = Modifier
                                        .height(30.dp)
                                        .clip(RoundedCornerShape(6.dp)),
                                    contentScale = ContentScale.Fit
                                )
                            }
                        }
                    } else {
                        IconButton(
                            onClick = { logoLauncher.launch(arrayOf("image/jpeg", "image/png")) },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_folder_open_custom),
                                contentDescription = stringResource(R.string.import_pass_button),
                                tint = CalendarioTheme.colors.cabecera,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showDiscardChangesDialog) {
        AppDialog(
            onDismissRequest = { showDiscardChangesDialog = false },
            title = stringResource(id = R.string.discard_changes_title),
            confirmButton = {
                DialogConfirmButton(
                    text = stringResource(id = R.string.discard),
                    color = Color.Red,
                    onClick = {
                        showDiscardChangesDialog = false
                        onBack()
                    }
                )
            },
            dismissButton = {
                DialogDismissButton(onDismiss = { showDiscardChangesDialog = false })
            }
        ) {
            Text(
                text = stringResource(id = R.string.discard_changes_confirmation),
                fontSize = 15.sp,
                color = CalendarioTheme.colors.textSystem
            )
        }
    }

    if (showColorPickerType != null) {
        val type = showColorPickerType!!
        val initialColor = when (type) {
            "text" -> if (textHex.isNotBlank()) parseHexOrRgbColor(textHex, previewTextColor) else previewTextColor
            else -> if (bgHex.isNotBlank()) parseHexOrRgbColor(bgHex, previewBg) else previewBg
        }
        AdvancedColorPickerDialog(
            initialColor = initialColor,
            onDismissRequest = { showColorPickerType = null },
            onColorConfirm = { selectedColor ->
                val hexString = String.format("#%06X", (0xFFFFFF and selectedColor.toArgb()))
                if (type == "text") {
                    textHex = hexString
                } else {
                    bgHex = hexString
                }
                showColorPickerType = null
            }
        )
    }

    if (showDuplicatePassDialog && pendingPassToSave != null) {
        val passToSave = pendingPassToSave!!
        AppDialog(
            onDismissRequest = { showDuplicatePassDialog = false },
            title = "Pase existente",
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(
                        onClick = {
                            showDuplicatePassDialog = false
                            val newPass = passToSave.copy(id = java.util.UUID.randomUUID().toString())
                            PassManager.savePassForceNew(context, newPass)
                            onBack()
                        }
                    ) {
                        Text("Crear nuevo", color = CalendarioTheme.colors.cabecera)
                    }
                    DialogConfirmButton(
                        text = "Reemplazar",
                        color = Color.Red,
                        onClick = {
                            showDuplicatePassDialog = false
                            onSave(passToSave)
                        }
                    )
                }
            },
            dismissButton = {
                DialogDismissButton(onDismiss = { showDuplicatePassDialog = false })
            }
        ) {
            Text(
                text = "Ya existe un pase con el nombre \"${passToSave.title}\". ¿Qué deseas hacer?",
                fontSize = 15.sp,
                color = CalendarioTheme.colors.textSystem
            )
        }
    }
}


