# Plan de Implementación: Independencia de Color en Icono de Alarma en DayEventsDialog

Este plan actualiza [DayEventsDialog.kt](file:///C:/Users/onso9/Documents/AndroidStudio/Calendario/app/src/main/java/com/example/calendario/DayEventsDialog.kt) para que el icono de alarma activo utilice siempre el color de texto de sistema (`CalendarioTheme.colors.textSystem`) en lugar de heredar el color de eventos especiales (`titleColor`).

---

## Cambios Propuestos

### 1. Actualizar `DayEventsDialog.kt`
- Cambiar `tint = titleColor.copy(alpha = 0.6f)` por `tint = CalendarioTheme.colors.textSystem.copy(alpha = 0.6f)`.

---

## Plan de Verificación

- Inspeccionar con `analyze_file`.
- Compilar con `gradle_build("app:assembleDebug")`.
- Verificar compilación exitosa (`BUILD SUCCESSFUL`).
