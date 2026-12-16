# Plan de Implementación: Número de Código con Botón Copiar en PassDetailScreen

Este plan actualiza [PassDetailScreen.kt](file:///C:/Users/onso9/Documents/AndroidStudio/Calendario/app/src/main/java/com/example/calendario/PassDetailScreen.kt) y los 12 archivos `strings.xml` para:
1. Definir e internacionalizar la etiqueta `barcode_code_label` ("Código") en los 12 idiomas del proyecto.
2. Mostrar una nueva fila en el bloque superior de información del pase (tanto para viajes como para tarjetas) con la etiqueta "CÓDIGO", el número/texto del código de barras y el icono de copiar `Icons.Default.ContentCopy` tintado con `cardTextColor`.
3. Al pulsar el icono de copiar, guardar el texto en el portapapeles y mostrar el toast internacionalizado `copied_to_clipboard_msg`.

---

## Plan de Verificación

- Inspeccionar con `analyze_file`.
- Compilar con `gradle_build("app:assembleDebug")`.
- Verificar compilación exitosa (`BUILD SUCCESSFUL`).
