package com.example.calendario

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.calendario.ui.theme.CalendarioTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LogScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    var logText by remember { mutableStateOf(LogCollector.getLogs()) }
    val nextRefresh = LogCollector.getNextRefreshTime(context).let {
        when (it) {
            "OFF" -> stringResource(id = R.string.system_default).uppercase()
            "PENDING" -> stringResource(id = R.string.next_refresh_pending)
                .removePrefix("en ")
                .removePrefix("in ")
                .removePrefix("dans ")
                .removePrefix("tra ")
                .removePrefix("em ")
                .removePrefix("через ")
            "NOT_SCHEDULED" -> stringResource(id = R.string.not_scheduled)
            else -> it
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        stringResource(id = R.string.debug_title),
                        fontSize = 18.sp,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(id = R.string.back),
                        )
                    }
                },
                actions = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(end = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.5f),
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = nextRefresh,
                            fontSize = 13.sp,
                            color = Color.White.copy(alpha = 0.85f),
                            fontWeight = FontWeight.Medium
                        )
                    }

                    var showLogMenu by remember { mutableStateOf(false) }
                    Box {
                        IconButton(onClick = { showLogMenu = true }) {
                            Icon(
                                imageVector = Icons.Default.MoreVert,
                                contentDescription = stringResource(id = R.string.more_options),
                                tint = Color.White
                            )
                        }
                        AppOverflowMenu(
                            expanded = showLogMenu,
                            onDismissRequest = { showLogMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text(stringResource(id = R.string.copy_log_content), color = CalendarioTheme.colors.textSystem) },
                                leadingIcon = {
                                    Icon(
                                        Icons.Default.ContentCopy,
                                        contentDescription = null,
                                        tint = CalendarioTheme.colors.textSystem
                                    )
                                },
                                onClick = {
                                    showLogMenu = false
                                    scope.launch {
                                        clipboard.setClipEntry(
                                            androidx.compose.ui.platform.ClipEntry(
                                                android.content.ClipData.newPlainText("logs", logText),
                                            ),
                                        )
                                    }
                                    context.showToast(R.string.copied_to_clipboard_msg)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(id = R.string.clear_alarms_menu), color = CalendarioTheme.colors.textSystem) },
                                leadingIcon = {
                                    Icon(
                                        Icons.Default.NotificationsActive,
                                        contentDescription = null,
                                        tint = CalendarioTheme.colors.textSystem
                                    )
                                },
                                onClick = {
                                    showLogMenu = false
                                    LogCollector.addLog(">>> MANUAL: Sincronización de alarmas forzada por el usuario.")
                                    val purged = AlarmUtils.rescheduleAllAlarms(context)
                                    logText = LogCollector.getLogs()
                                    val msg = context.applicationContext.getString(R.string.sync_alarms_success, purged)
                                    context.showToast(msg, Toast.LENGTH_LONG)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(id = R.string.clear_log_menu), color = CalendarioTheme.colors.textSystem) },
                                leadingIcon = {
                                    Icon(
                                        Icons.Default.Delete,
                                        contentDescription = null,
                                        tint = Color.Red
                                    )
                                },
                                onClick = {
                                    showLogMenu = false
                                    LogCollector.clear()
                                    logText = ""
                                }
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = CalendarioTheme.colors.cabecera,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White,
                    actionIconContentColor = Color.White
                )
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize(),
        ) {
            if (logText.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        stringResource(id = R.string.no_logs_found),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    items(logText.split("\n")) { line ->
                        Text(
                            text = line,
                            fontSize = 12.sp,
                            fontFamily = FontFamily.Monospace,
                            lineHeight = 16.sp,
                        )
                    }
                }
            }
        }
    }
}
