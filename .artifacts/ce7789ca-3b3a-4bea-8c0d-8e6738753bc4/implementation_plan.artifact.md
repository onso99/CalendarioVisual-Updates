# Plan de Implementación: Borde Adaptativo al 80% de Opacidad en Tarjetas de Pases

Este plan actualiza [CarteraScreen.kt](file:///C:/Users/onso9/Documents/AndroidStudio/Calendario/app/src/main/java/com/example/calendario/CarteraScreen.kt#L295) para añadir un borde de `1.dp` con opacidad del 80% (negro en modo claro, blanco en modo oscuro) a las tarjetas de pases.

---

## Cambios Propuestos

### 1. Actualizar `CarteraScreen.kt`
- Añadir `.border(1.dp, cardBorderColor, RoundedCornerShape(12.dp))` en `PassCardItem`.

---

## Plan de Verificación

- Inspeccionar con `analyze_file`.
- Compilar con `gradle_build("app:assembleDebug")`.
- Verificar compilación exitosa (`BUILD SUCCESSFUL`).
