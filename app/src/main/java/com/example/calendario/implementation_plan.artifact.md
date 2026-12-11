# Plan de Implementación: Secciones Agrupadas Estilo Ajustes en la Cartera

Este plan actualiza [CarteraScreen.kt](file:///C:/Users/onso9/Documents/AndroidStudio/Calendario/app/src/main/java/com/example/calendario/CarteraScreen.kt) para organizar las categorías **"Eventos"** y **"Permanentes"** dentro de contenedores de sección redondeados estilo Ajustes, con divisores internos y ocultación automática si están vacías.

---

## Cambios Propuestos

### 1. Actualizar `CarteraScreen.kt`
- Crear el componente `PassSectionGroup` que renderiza el título de la sección y una tarjeta contenedora redondeada (`RoundedCornerShape(16.dp)`) con los pases separados por divisores.
- Actualizar `CarteraScreen` para usar `PassSectionGroup` para "Eventos" y "Permanentes".

---

## Plan de Verificación

- Inspeccionar con `analyze_file`.
- Compilar con `gradle_build("app:assembleDebug")`.
- Verificar compilación exitosa (`BUILD SUCCESSFUL`).
