package com.example.calendario

import android.app.Application
import android.util.Log
import androidx.work.Configuration
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

@Suppress("Unused")
class CalendarioApplication : Application(), Configuration.Provider {

    val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setMinimumLoggingLevel(Log.DEBUG)
            .build()

    override fun onCreate() {
        super.onCreate()
        instance = this
        
        // 0. Capturador Global de Excepciones para diagnóstico de rescate
        GlobalCrashHandler.init(this)
        
        // 1. Inicialización inmediata de logs
        LogCollector.init(this)
        
        // 2. Programación diferida del Backup
        // Usamos el applicationScope para asegurar concurrencia estructurada
        applicationScope.launch(Dispatchers.Main) {
            try {
                BackupScheduler.ensureBackupScheduled(applicationContext)
            } catch (e: Exception) {
                Log.e("CalendarioApp", "Error programando backup inicial: ${e.message}")
            }
        }
    }

    companion object {
        lateinit var instance: CalendarioApplication
            private set
    }
}
