# Plan de Implementación: Reducción de Tamaño de Fuente a 11.sp en PassCardItem

Este plan actualiza [CarteraScreen.kt](file:///C:/Users/onso9/Documents/AndroidStudio/Calendario/app/src/main/java/com/example/calendario/CarteraScreen.kt#L430) para reducir el tamaño de fuente del valor inferior (`displayValue`) a `11.sp`.

---

## Cambios Propuestos

### 1. Actualizar `CarteraScreen.kt`
- Cambiar `fontSize = 13.sp` y `lineHeight = 13.sp` a `11.sp` en `displayValue`.

---

## Plan de Verificación

- Inspeccionar con `analyze_file`.
- Compilar con `gradle_build("app:assembleDebug")`.
- Verificar compilación exitosa (`BUILD SUCCESSFUL`).
