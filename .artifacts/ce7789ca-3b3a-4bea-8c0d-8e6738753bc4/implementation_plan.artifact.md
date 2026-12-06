# Plan de Implementación: Limpieza de Warnings de Cualificador y OptIn Redundante

Este plan actualiza [CommonComponents.kt](file:///C:/Users/onso9/Documents/AndroidStudio/Calendario/app/src/main/java/com/example/calendario/CommonComponents.kt#L74) y [CarteraScreen.kt](file:///C:/Users/onso9/Documents/AndroidStudio/Calendario/app/src/main/java/com/example/calendario/CarteraScreen.kt#L337) para solucionar las dos advertencias señaladas por el inspector de código.

---

## Cambios Propuestos

### 1. Actualizar `CommonComponents.kt`
- Usar `TextUnit` en lugar de `androidx.compose.ui.unit.TextUnit`.

### 2. Actualizar `CarteraScreen.kt`
- Remover `@OptIn(ExperimentalFoundationApi::class)`.

---

## Plan de Verificación

- Inspeccionar con `analyze_file`.
- Compilar con `gradle_build("app:assembleDebug")`.
- Verificar compilación exitosa (`BUILD SUCCESSFUL`).
