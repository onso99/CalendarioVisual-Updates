package com.example.calendario

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.core.net.toUri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.calendario.ui.theme.CalendarioTheme
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.Scope
import com.google.api.services.drive.DriveScopes

@Composable
fun PermissionsScreen(
    onBackPress: () -> Unit
) {
    val context = LocalContext.current
    var trigger by remember { mutableIntStateOf(0) }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                trigger++
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val googleSignInLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
        onResult = {
            trigger++
        }
    )

    val calStatus = remember(trigger) { PermissionChecker.getCalendarStatus(context) }
    val notifStatus = remember(trigger) { PermissionChecker.getNotificationsStatus(context) }
    val alarmStatus = remember(trigger) { PermissionChecker.getAlarmsStatus(context) }
    val driveStatus = remember(trigger) { PermissionChecker.getGoogleDriveStatus(context) }
    val batteryStatus = remember(trigger) { PermissionChecker.getBatteryOptimizationStatus(context) }
    val installStatus = remember(trigger) { PermissionChecker.getInstallPackagesStatus(context) }
    val overallColor = remember(trigger) { PermissionChecker.getOverallPermissionPointColor(context) }

    val isAllOk = calStatus == PermissionStatus.GRANTED &&
            notifStatus == PermissionStatus.GRANTED &&
            alarmStatus == PermissionStatus.GRANTED &&
            driveStatus == PermissionStatus.GRANTED &&
            batteryStatus == PermissionStatus.GRANTED &&
            installStatus == PermissionStatus.GRANTED

    val handleFix: (String) -> Unit = { type ->
        when (type) {
            "calendar", "notifications" -> {
                val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.fromParts("package", context.packageName, null)
                }
                context.startActivity(intent)
            }
            "alarms" -> {
                val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? android.app.AlarmManager
                val canScheduleExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || (alarmManager?.canScheduleExactAlarms() == true)

                if (!canScheduleExact) {
                    @SuppressLint("NewApi")
                    val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                        data = Uri.fromParts("package", context.packageName, null)
                    }
                    context.startActivity(intent)
                } else {
                    try {
                        @SuppressLint("NewApi")
                        val intent = Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT).apply {
                            data = Uri.fromParts("package", context.packageName, null)
                        }
                        context.startActivity(intent)
                    } catch (_: Exception) {
                        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                            data = Uri.fromParts("package", context.packageName, null)
                        }
                        context.startActivity(intent)
                    }
                }
            }
            "drive" -> {
                val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                    .requestEmail()
                    .requestScopes(Scope(DriveScopes.DRIVE_APPDATA))
                    .build()
                googleSignInLauncher.launch(GoogleSignIn.getClient(context, gso).signInIntent)
            }
            "battery" -> {
                val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
                if (powerManager.isIgnoringBatteryOptimizations(context.packageName)) {
                    val intent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                    context.startActivity(intent)
                } else {
                    @SuppressLint("BatteryLife")
                    val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                        data = "package:${context.packageName}".toUri()
                    }
                    context.startActivity(intent)
                }
            }
            "install" -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    val intent = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES).apply {
                        data = Uri.fromParts("package", context.packageName, null)
                    }
                    context.startActivity(intent)
                }
            }
        }
    }

    AppScreen(
        title = stringResource(id = R.string.permissions_screen_title),
        onBackClick = onBackPress
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Tarjeta de Resumen General
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = getThemeCardBackground()),
                border = BorderStroke(1.dp, CalendarioTheme.colors.textSystem.copy(alpha = 0.15f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .background(overallColor, CircleShape)
                    )
                    Text(
                        text = if (isAllOk) stringResource(id = R.string.permissions_overall_ok) else stringResource(id = R.string.permissions_overall_pending),
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        color = CalendarioTheme.colors.textSystem,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            // Grupo 1: Permisos Esenciales
            PermissionGroupCard(
                title = stringResource(id = R.string.permissions_group_essential)
            ) {
                PermissionCardItem(
                    title = stringResource(id = R.string.calendar_permission_label),
                    description = stringResource(id = R.string.permission_calendar_desc),
                    icon = Icons.Outlined.CalendarMonth,
                    status = calStatus,
                    onFix = { handleFix("calendar") }
                )
            }

            // Grupo 2: Alarmas y Notificaciones
            PermissionGroupCard(
                title = stringResource(id = R.string.permissions_group_alarms)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
                    PermissionCardItem(
                        title = stringResource(id = R.string.notifications_permission_label),
                        description = stringResource(id = R.string.permission_notifications_desc),
                        icon = Icons.Outlined.Notifications,
                        status = notifStatus,
                        onFix = { handleFix("notifications") }
                    )
                    HorizontalDivider(color = CalendarioTheme.colors.settingsBackground, thickness = 1.dp)
                    PermissionCardItem(
                        title = stringResource(id = R.string.alarms_permission_label),
                        description = stringResource(id = R.string.permission_alarms_desc),
                        icon = Icons.Outlined.AccessAlarm,
                        status = alarmStatus,
                        onFix = { handleFix("alarms") }
                    )
                    HorizontalDivider(color = CalendarioTheme.colors.settingsBackground, thickness = 1.dp)
                    PermissionCardItem(
                        title = stringResource(id = R.string.battery_optimization_label),
                        description = stringResource(id = R.string.permission_battery_desc),
                        icon = Icons.Outlined.BatterySaver,
                        status = batteryStatus,
                        onFix = { handleFix("battery") }
                    )
                }
            }

            // Grupo 3: Servicios Adicionales
            PermissionGroupCard(
                title = stringResource(id = R.string.permissions_group_services)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
                    PermissionCardItem(
                        title = stringResource(id = R.string.google_drive_permission_label),
                        description = stringResource(id = R.string.permission_drive_desc),
                        icon = Icons.Outlined.CloudSync,
                        status = driveStatus,
                        onFix = { handleFix("drive") }
                    )
                    HorizontalDivider(color = CalendarioTheme.colors.settingsBackground, thickness = 1.dp)
                    PermissionCardItem(
                        title = stringResource(id = R.string.permission_install_packages_label),
                        description = stringResource(id = R.string.permission_install_desc),
                        icon = Icons.Outlined.SystemUpdate,
                        status = installStatus,
                        onFix = { handleFix("install") }
                    )
                }
            }
        }
    }
}

@Composable
private fun PermissionGroupCard(
    title: String,
    content: @Composable () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = CalendarioTheme.colors.cabecera,
            modifier = Modifier.padding(start = 4.dp)
        )
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = getThemeCardBackground()),
            border = BorderStroke(1.dp, CalendarioTheme.colors.textSystem.copy(alpha = 0.15f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            content()
        }
    }
}

@Composable
private fun PermissionCardItem(
    title: String,
    description: String,
    icon: ImageVector,
    status: PermissionStatus,
    onFix: () -> Unit
) {
    val statusColor = if (status == PermissionStatus.GRANTED) Color(0xFF4CAF50) else Color(0xFFF44336)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable { if (status == PermissionStatus.DENIED) onFix() }
            .padding(16.dp),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = CalendarioTheme.colors.textSystem,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(24.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = CalendarioTheme.colors.textSystem,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .background(statusColor, CircleShape)
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = description,
                fontSize = 13.sp,
                lineHeight = 18.sp,
                color = CalendarioTheme.colors.textSystem.copy(alpha = 0.7f)
            )
        }
    }
}
