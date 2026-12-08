# Plan de Implementación: Limpieza Automática de Claves Residuales de Alarma en Series Recurrentes

Este plan actualiza [SettingsManager.kt](file:///C:/Users/onso9/Documents/AndroidStudio/Calendario/app/src/main/java/com/example/calendario/SettingsManager.kt#L383) y [AlarmUtils.kt](file:///C:/Users/onso9/Documents/AndroidStudio/Calendario/app/src/main/java/com/example/calendario/AlarmUtils.kt#L340) para eliminar automáticamente los residuos antiguos donde una alarma para una ocurrencia única ("Solo en este evento") dejó grabada la clave maestra de la serie.

---

## Cambios Propuestos

### 1. Actualizar `SettingsManager.kt`
- Crear la función `cleanupLegacySeriesAlarmKeys(context)` que detecta si un `eventId` tiene tanto la clave maestra como registros individuales `adn_`, removiendo la clave maestra obsoleta.

### 2. Actualizar `AlarmUtils.kt`
- Invocar la limpieza de residuos en `rescheduleAllAlarms`.

---

## Plan de Verificación

- Inspeccionar con `analyze_file`.
- Compilar con `gradle_build("app:assembleDebug")`.
- Verificar compilación exitosa (`BUILD SUCCESSFUL`).
