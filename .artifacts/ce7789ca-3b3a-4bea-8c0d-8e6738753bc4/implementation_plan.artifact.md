# Plan de Implementación: Acciones en Cabecera de PassDetailScreen (Brillo, Compartir, Eliminar)

Este plan actualiza [PassDetailScreen.kt](file:///C:/Users/onso9/Documents/AndroidStudio/Calendario/app/src/main/java/com/example/calendario/PassDetailScreen.kt#L45) y [CarteraScreen.kt](file:///C:/Users/onso9/Documents/AndroidStudio/Calendario/app/src/main/java/com/example/calendario/CarteraScreen.kt) para incorporar los tres iconos en la cabecera del visor de pases en el orden acordado:
`[ 💡 Brillo ]` ➔ `[ 🔗 Compartir ]` ➔ `[ 🗑️ Eliminar ]`.

---

## Cambios Propuestos

### 1. Actualizar `PassDetailScreen.kt`
- Añadir los 3 iconos en la cabecera.
- Lógica de compartición `Intent.ACTION_SEND`.
- Diálogo de confirmación estándar `AppDialog` al borrar.

### 2. Actualizar `CarteraScreen.kt`
- Pasar callback `onDeletePass` a `PassDetailScreen`.

---

## Plan de Verificación

- Inspeccionar con `analyze_file`.
- Compilar con `gradle_build("app:assembleDebug")`.
- Verificar compilación exitosa (`BUILD SUCCESSFUL`).
