# Plan de Implementación: Refinamiento Final en CarteraScreen

Este plan actualiza [CarteraScreen.kt](file:///C:/Users/onso9/Documents/AndroidStudio/Calendario/app/src/main/java/com/example/calendario/CarteraScreen.kt) para:
1. Respetar `(-2).dp` de separación vertical entre líneas.
2. Salir del modo movimiento al tocar cualquier parte fuera de los pases (`reorderPassId = null`).
3. Aplicar color de contraste inteligente (`cardBg.getContrastColor(Color.White)`) a las flechas.

---

## Cambios Propuestos

### 1. Actualizar `CarteraScreen.kt`
- Ajustar `spacedBy((-2).dp)`.
- Añadir `.clickable` global condicional para dismiss de reordenación.
- Asignar `arrowTint = cardBg.getContrastColor(Color.White)`.

---

## Plan de Verificación

- Inspeccionar con `analyze_file`.
- Compilar con `gradle_build("app:assembleDebug")`.
- Verificar compilación exitosa (`BUILD SUCCESSFUL`).
