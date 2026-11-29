# Plan de Implementación: Inlining de Variable esCumpleanos en EventKeywordSettings

Este plan actualiza [EventKeywordSettings.kt](file:///C:/Users/onso9/Documents/AndroidStudio/Calendario/app/src/main/java/com/example/calendario/EventKeywordSettings.kt) para eliminar la variable local redundante `esCumpleanos` y usar `isBirthday` directamente en el `when`.

---

## Cambios Propuestos

### 1. Actualizar `EventKeywordSettings.kt`
- Remover `val esCumpleanos = isBirthday` y usar `isBirthday -> themeColors.textBirthday`.

---

## Plan de Verificación

- Inspeccionar con `analyze_file`.
- Compilar con `gradle_build("app:assembleDebug")`.
- Verificar compilación limpia sin warnings de variables locales innecesarias.
