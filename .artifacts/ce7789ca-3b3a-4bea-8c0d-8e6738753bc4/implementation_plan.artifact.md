# Plan de Implementación: Corrección de Color de Texto en Pases de Viaje

Este plan actualiza [CarteraScreen.kt](file:///C:/Users/onso9/Documents/AndroidStudio/Calendario/app/src/main/java/com/example/calendario/CarteraScreen.kt) y [PassDetailScreen.kt](file:///C:/Users/onso9/Documents/AndroidStudio/Calendario/app/src/main/java/com/example/calendario/PassDetailScreen.kt) para forzar el uso del color de texto estándar del sistema en los pases de viaje (`isTripPass()`).

---

## Cambios Propuestos

### 1. Actualizar `CarteraScreen.kt` y `PassDetailScreen.kt`
- Condicionar `cardTextColor` para que en pases de viaje (`isTrip == true`) se use siempre `CalendarioTheme.colors.textSystem`.

---

## Plan de Verificación

- Inspeccionar con `analyze_file`.
- Compilar con `gradle_build("app:assembleDebug")`.
- Verificar compilación exitosa (`BUILD SUCCESSFUL`).
