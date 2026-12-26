package com.example.calendario

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.calendario.ui.theme.CalendarioTheme

@Composable
fun UpdateAvailableDialog(
    versionName: String?,
    changelog: String,
    isDownloading: Boolean,
    onConfirmUpdate: () -> Unit,
    onDismissRequest: () -> Unit
) {
    AppDialog(
        onDismissRequest = onDismissRequest,
        title = stringResource(id = R.string.update_available_title, versionName ?: ""),
        confirmButton = {
            if (isDownloading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(24.dp),
                    color = CalendarioTheme.colors.cabecera
                )
            } else {
                DialogConfirmButton(
                    text = stringResource(id = R.string.update_action),
                    onClick = onConfirmUpdate
                )
            }
        },
        dismissButton = {
            if (!isDownloading) {
                DialogDismissButton(onDismiss = onDismissRequest)
            }
        }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (changelog.isNotBlank()) {
                Text(
                    text = changelog,
                    fontSize = 14.sp,
                    color = CalendarioTheme.colors.textSystem
                )
            }
        }
    }
}

@Composable
fun StartupRecoveryDialog(
    lastCrashMessage: String?,
    isRepairing: Boolean,
    onConfirmRepair: () -> Unit,
    onDismissRequest: () -> Unit
) {
    AppDialog(
        onDismissRequest = onDismissRequest,
        title = stringResource(id = R.string.repair_database_title),
        confirmButton = {
            if (isRepairing) {
                CircularProgressIndicator(
                    modifier = Modifier.size(24.dp),
                    color = CalendarioTheme.colors.cabecera
                )
            } else {
                DialogConfirmButton(
                    text = stringResource(id = R.string.accept),
                    onClick = onConfirmRepair
                )
            }
        },
        dismissButton = {
            if (!isRepairing) {
                DialogDismissButton(onDismiss = onDismissRequest)
            }
        }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = stringResource(id = R.string.repair_database_message),
                fontSize = 14.sp,
                color = CalendarioTheme.colors.textSystem
            )
            if (!lastCrashMessage.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = lastCrashMessage,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.error.copy(alpha = 0.8f)
                )
            }
        }
    }
}
