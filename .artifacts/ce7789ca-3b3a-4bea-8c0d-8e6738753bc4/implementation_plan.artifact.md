# Plan de Implementación: Cartera Fase 3 - Visor Nativo de Billete y Brillo 100%

Este plan implementa la **Fase 3** del módulo **Cartera**:
1. Crear el componente [PassDetailDialog.kt](file:///C:/Users/onso9/Documents/AndroidStudio/Calendario/app/src/main/java/com/example/calendario/PassDetailDialog.kt) que muestra los campos detallados del billete y el código de barras/QR en alta definición con el brillo de pantalla forzado al 100%.
2. Conectar la interacción táctil de las tarjetas en [CarteraScreen.kt](file:///C:/Users/onso9/Documents/AndroidStudio/Calendario/app/src/main/java/com/example/calendario/CarteraScreen.kt#L140) para abrir el visor.

---

## Cambios Propuestos

### 1. Crear `PassDetailDialog.kt`
- Diálogo modal con diseño estilo Wallet, campos estructurados y control de brillo de pantalla (`screenBrightness = 1.0f`).

### 2. Actualizar `CarteraScreen.kt`
- Añadir estado `selectedPassToView` e invocar `PassDetailDialog`.

---

## Plan de Verificación

- Inspeccionar con `analyze_file`.
- Compilar con `gradle_build("app:assembleDebug")`.
- Verificar compilación exitosa (`BUILD SUCCESSFUL`).
