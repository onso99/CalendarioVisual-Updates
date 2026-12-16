# Plan de Implementación: Corrección de Visualización Completa de Logotipos en PassDetailScreen

Este plan actualiza [PassDetailScreen.kt](file:///C:/Users/onso9/Documents/AndroidStudio/Calendario/app/src/main/java/com/example/calendario/PassDetailScreen.kt) para:
1. Reemplazar `ContentScale.FillHeight` y `.width(...)` forzado por `ContentScale.Fit` y `.widthIn(max = 80.dp)` / `widthIn(max = 90.dp)` en los logotipos de los pases (viajes y tarjetas generales).
2. Asegurar que las imágenes de los logotipos se muestren de forma íntegra y sin cortes.

---

## Plan de Verificación

- Inspeccionar con `analyze_file`.
- Compilar con `gradle_build("app:assembleDebug")`.
- Verificar compilación exitosa (`BUILD SUCCESSFUL`).
