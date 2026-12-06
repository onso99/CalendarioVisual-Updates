# Plan de Implementación: Animación con animateContentSize y Ocultación de Serial al Expandir

Este plan actualiza [PassDetailScreen.kt](file:///C:/Users/onso9/Documents/AndroidStudio/Calendario/app/src/main/java/com/example/calendario/PassDetailScreen.kt#L410) para:
1. Añadir `.animateContentSize()` en la columna del código para que la ampliación a tamaño grande (`320.dp`) sea fluida y evidente.
2. Ocultar el número de serie (`altText`) cuando el código esté expandido y restaurarlo al volver al tamaño normal.

---

## Cambios Propuestos

### 1. Actualizar `PassDetailScreen.kt`
- Añadir `.animateContentSize()` y condición `if (!isBarcodeExpanded)` para el texto de serie.

---

## Plan de Verificación

- Inspeccionar con `analyze_file`.
- Compilar con `gradle_build("app:assembleDebug")`.
- Verificar compilación exitosa (`BUILD SUCCESSFUL`).
