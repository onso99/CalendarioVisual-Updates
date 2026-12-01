# Plan de Implementación: Sincronización del Contador de Multiselección

Este plan actualiza [CalendarioScreen.kt](file:///C:/Users/onso9/Documents/AndroidStudio/Calendario/app/src/main/java/com/example/calendario/CalendarioScreen.kt) para asegurar que el conjunto `selectedMainEvents` mantenga sincronizado el contador de la cabecera cuando se elimine un elemento seleccionado.

---

## Cambios Propuestos

### 1. Actualizar `CalendarioScreen.kt`
- Añadir `LaunchedEffect(uiState.eventsByDate)` para purgar elementos borrados de `selectedMainEvents`.
- Filtrar `selectedMainEvents` al confirmar el borrado de un evento individual u huérfano.

---

## Plan de Verificación

- Inspeccionar con `analyze_file`.
- Compilar con `gradle_build("app:assembleDebug")`.
- Verificar compilación exitosa (`BUILD SUCCESSFUL`).
