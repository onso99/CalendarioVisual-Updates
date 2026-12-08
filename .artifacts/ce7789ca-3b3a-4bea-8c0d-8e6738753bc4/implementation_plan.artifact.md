# Plan de Implementación: Pantalla Personalizar Pase (Icono Check y Simplificación)

Este plan actualiza [strings.xml](file:///C:/Users/onso9/Documents/AndroidStudio/Calendario/app/src/main/res/values/strings.xml#L254) y [CarteraScreen.kt](file:///C:/Users/onso9/Documents/AndroidStudio/Calendario/app/src/main/java/com/example/calendario/CarteraScreen.kt#L561) para:
1. Renombrar el título a "Personalizar pase".
2. Sustituir el botón de texto "Guardar" por el icono `Icons.Default.Check`.
3. Eliminar la gestión innecesaria de campos extendidos de la pantalla.

---

## Cambios Propuestos

### 1. Actualizar `strings.xml`
- Cambiar `wallet_edit_presentation` a "Personalizar pase".

### 2. Actualizar `CarteraScreen.kt`
- Usar `Icons.Default.Check` en la cabecera.
- Remover la sección de información extendida en `PassPresentationEditorScreen`.

---

## Plan de Verificación

- Inspeccionar con `analyze_file`.
- Compilar con `gradle_build("app:assembleDebug")`.
- Verificar compilación exitosa (`BUILD SUCCESSFUL`).
