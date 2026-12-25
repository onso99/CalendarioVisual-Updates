@file:Suppress("DEPRECATION")

package com.example.calendario

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.PowerManager
import android.util.Log
import androidx.compose.ui.graphics.Color
import androidx.core.content.ContextCompat
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.api.services.drive.DriveScopes
import com.google.android.gms.common.api.Scope

enum class PermissionStatus {
    GRANTED,
    DENIED
}

object PermissionChecker {

    fun getGoogleDriveStatus(context: Context): PermissionStatus {
        return try {
            val account = GoogleSignIn.getLastSignedInAccount(context)
            val hasScope = account != null && GoogleSignIn.hasPermissions(account, Scope(DriveScopes.DRIVE_APPDATA))
            if (hasScope) PermissionStatus.GRANTED else PermissionStatus.DENIED
        } catch (e: Throwable) {
            Log.e("PermissionChecker", "Error checking Google Drive status", e)
            PermissionStatus.DENIED
        }
    }

    fun getCalendarStatus(context: Context): PermissionStatus {
        return try {
            val hasRead = ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED
            val hasWrite = ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_CALENDAR) == PackageManager.PERMISSION_GRANTED
            if (hasRead && hasWrite) PermissionStatus.GRANTED else PermissionStatus.DENIED
        } catch (e: Throwable) {
            Log.e("PermissionChecker", "Error checking calendar status", e)
            PermissionStatus.DENIED
        }
    }

    fun getNotificationsStatus(context: Context): PermissionStatus {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) {
                    PermissionStatus.GRANTED
                } else {
                    PermissionStatus.DENIED
                }
            } else {
                PermissionStatus.GRANTED
            }
        } catch (e: Throwable) {
            Log.e("PermissionChecker", "Error checking notifications status", e)
            PermissionStatus.DENIED
        }
    }

    fun getAlarmsStatus(context: Context): PermissionStatus {
        return try {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
            
            // 1. Check Exact Alarms (Android 12+)
            val canScheduleExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                alarmManager?.canScheduleExactAlarms() == true
            } else {
                true
            }

            // 2. Check Full Screen Intent (Android 14+)
            val canUseFullScreen = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                notificationManager?.canUseFullScreenIntent() == true
            } else {
                true
            }

            if (canScheduleExact && canUseFullScreen) PermissionStatus.GRANTED else PermissionStatus.DENIED
        } catch (e: Throwable) {
            Log.e("PermissionChecker", "Error checking alarm status", e)
            PermissionStatus.DENIED
        }
    }

    fun getBatteryOptimizationStatus(context: Context): PermissionStatus {
        return try {
            val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
            if (powerManager?.isIgnoringBatteryOptimizations(context.packageName) == true) {
                PermissionStatus.GRANTED
            } else {
                PermissionStatus.DENIED
            }
        } catch (e: Throwable) {
            Log.e("PermissionChecker", "Error checking battery optimization status", e)
            PermissionStatus.DENIED
        }
    }

    fun getInstallPackagesStatus(context: Context): PermissionStatus {
        return try {
            val canInstall = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.packageManager.canRequestPackageInstalls()
            } else {
                true
            }
            if (canInstall) PermissionStatus.GRANTED else PermissionStatus.DENIED
        } catch (e: Throwable) {
            Log.e("PermissionChecker", "Error checking install packages status", e)
            PermissionStatus.DENIED
        }
    }

    fun getOverallPermissionPointColor(context: Context): Color {
        val calStatus = getCalendarStatus(context)
        val notifStatus = getNotificationsStatus(context)
        val alarmStatus = getAlarmsStatus(context)
        val driveStatus = getGoogleDriveStatus(context)
        val batteryStatus = getBatteryOptimizationStatus(context)
        val installStatus = getInstallPackagesStatus(context)

        return when {
            calStatus == PermissionStatus.DENIED -> Color.Red
            notifStatus == PermissionStatus.DENIED ||
            alarmStatus == PermissionStatus.DENIED ||
            driveStatus == PermissionStatus.DENIED ||
            batteryStatus == PermissionStatus.DENIED ||
            installStatus == PermissionStatus.DENIED -> Color(0xFFFFA500)
            else -> Color.Green
        }
    }
}
