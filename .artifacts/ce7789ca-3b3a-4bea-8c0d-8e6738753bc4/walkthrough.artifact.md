# Walkthrough - Eliminación de Símbolos No Utilizados Completado

Se han aplicado los cambios en [AppConstants.kt](file:///C:/Users/onso9/Documents/AndroidStudio/Calendario/app/src/main/java/com/example/calendario/AppConstants.kt#L93) y [CalendarDataUtils.kt](file:///C:/Users/onso9/Documents/AndroidStudio/Calendario/app/src/main/java/com/example/calendario/CalendarDataUtils.kt#L18).

## Cambios Realizados

1. **Eliminación de Símbolos No Utilizados:**
   - Se removió la propiedad no utilizada `textSundayHoliday` de `DarkColors` en `AppConstants.kt`.
   - Se removió la función huérfana `removeEventFromHistory` en `CalendarDataUtils.kt`.
   - **Resultado:** Se eliminaron las dos advertencias (*Unused symbol*) reportadas por el inspector de código en Android Studio.

---

## Verificación Realizada

- **Compilación de Gradle:** Se ejecutó `gradle_build("app:assembleDebug")` obteniendo `BUILD SUCCESSFUL`.
