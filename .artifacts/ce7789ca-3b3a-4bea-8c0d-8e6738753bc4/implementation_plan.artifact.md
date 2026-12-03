# Plan de Implementación: Degradado Vertical en Chip e Icono Inversor en Opción Efecto

Este plan actualiza [BundledThemesScreen.kt](file:///C:/Users/onso9/Documents/AndroidStudio/Calendario/app/src/main/java/com/example/calendario/BundledThemesScreen.kt) y [CommonComponents.kt](file:///C:/Users/onso9/Documents/AndroidStudio/Calendario/app/src/main/java/com/example/calendario/CommonComponents.kt) para:
1. Usar `Brush.verticalGradient` en la previsualización del chip de tema activo (reflejando la dirección real del calendario).
2. Sustituir el cuadradito redundante de previsualización en la opción "Efecto" por un icono limpio de flechas inversoras (`SwapVert`).

---

## Cambios Propuestos

### 1. Actualizar `BundledThemesScreen.kt`
- Usar `Brush.verticalGradient` para `activeGradientBrush`.

### 2. Actualizar `CommonComponents.kt`
- Sustituir el `Box` de previsualización por un `IconButton` con `Icons.Default.SwapVert` en `CompactGradientEffectRow`.

---

## Plan de Verificación

- Inspeccionar con `analyze_file`.
- Compilar con `gradle_build("app:assembleDebug")`.
- Verificar compilación exitosa (`BUILD SUCCESSFUL`).
