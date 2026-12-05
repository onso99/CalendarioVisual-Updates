# Plan de Implementación: Reducción Extrema de Interlineado en PassCardItem

Este plan actualiza [CarteraScreen.kt](file:///C:/Users/onso9/Documents/AndroidStudio/Calendario/app/src/main/java/com/example/calendario/CarteraScreen.kt#L275) para unificar al máximo las dos líneas de texto mediante `Arrangement.spacedBy((-6).dp)` y `lineHeight` restrictivo.

---

## Cambios Propuestos

### 1. Actualizar `CarteraScreen.kt`
- Ajustar `spacedBy((-6).dp)` y `lineHeight` en `PassCardItem`.

---

## Plan de Verificación

- Inspeccionar con `analyze_file`.
- Compilar con `gradle_build("app:assembleDebug")`.
- Verificar compilación exitosa (`BUILD SUCCESSFUL`).
