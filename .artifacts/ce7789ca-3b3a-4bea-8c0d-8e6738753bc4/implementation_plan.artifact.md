# Plan de Implementación: Diálogo Lightbox de Ampliación para Código de Barras y QR

Este plan actualiza [PassDetailScreen.kt](file:///C:/Users/onso9/Documents/AndroidStudio/Calendario/app/src/main/java/com/example/calendario/PassDetailScreen.kt) para incorporar un diálogo emergente tipo *Lightbox* que muestra el código QR o de barras ampliado a gran tamaño al pulsar sobre él.

---

## Cambios Propuestos

### 1. Actualizar `PassDetailScreen.kt`
- Añadir estado `isBarcodeZoomed` y un `Dialog` que renderiza el bitmap ampliado a pantalla grande.

---

## Plan de Verificación

- Inspeccionar con `analyze_file`.
- Compilar con `gradle_build("app:assembleDebug")`.
- Verificar compilación exitosa (`BUILD SUCCESSFUL`).
