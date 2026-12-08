# Plan de Implementación: Corrección de Alarmas en Ocurrencias Únicas de Series Recurrentes

Este plan actualiza [SettingsManager.kt](file:///C:/Users/onso9/Documents/AndroidStudio/Calendario/app/src/main/java/com/example/calendario/SettingsManager.kt#L383) y [AddEventScreen.kt](file:///C:/Users/onso9/Documents/AndroidStudio/Calendario/app/src/main/java/com/example/calendario/AddEventScreen.kt#L65) para:
1. Añadir la bandera `isSeries: Boolean` a `saveEventAlarmOffset`, de modo que modificar la alarma de una sola ocurrencia ("Solo en este evento") **no altere el ID maestro de la serie**.
2. Pasar `isSeries = false` en `SINGLE_EVENT` e `isSeries = true` en `ALL_EVENTS` al procesar alarmas.

---

## Cambios Propuestos

### 1. Actualizar `SettingsManager.kt`
- Añadir parámetro `isSeries: Boolean = false` a `saveEventAlarmOffset` e impedir la escritura en `eventId.toString()` si `isSeries == false` y `adn != null`.

### 2. Actualizar `AddEventScreen.kt`
- Actualizar `processAlarmForEvent` y sus llamadas para pasar `isSeries`.

---

## Plan de Verificación

- Inspeccionar con `analyze_file`.
- Compilar con `gradle_build("app:assembleDebug")`.
- Verificar compilación exitosa (`BUILD SUCCESSFUL`).
