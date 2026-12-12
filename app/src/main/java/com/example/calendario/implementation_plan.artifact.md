# Plan de Implementación: Menú de 3 Puntos en CarteraScreen

Este plan actualiza [CarteraScreen.kt](file:///C:/Users/onso9/Documents/AndroidStudio/Calendario/app/src/main/java/com/example/calendario/CarteraScreen.kt) para:
1. Reemplazar el icono suelto de importar en la cabecera por un menú de 3 puntos verticales (`AppOverflowMenu`).
2. Incluir las opciones:
   - 📂 Importar archivo
   - 💳 Crear tarjeta manual (con mensaje temporal)
   - 📷 Escanear código (con mensaje temporal)

---

## Plan de Verificación

- Inspeccionar con `analyze_file`.
- Compilar con `gradle_build("app:assembleDebug")`.
- Verificar compilación exitosa (`BUILD SUCCESSFUL`).
