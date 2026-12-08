# Plan de Implementación: Eliminación de Recurso de Strings No Utilizados

Este plan elimina las cadenas obsoletas `wallet_detail_fields_heading` y `wallet_no_detail_fields` de [strings.xml](file:///C:/Users/onso9/Documents/AndroidStudio/Calendario/app/src/main/res/values/strings.xml#L257) y sus archivos de localización.

---

## Cambios Propuestos

### 1. Actualizar `res/values*/strings.xml`
- Remover las dos cadenas no utilizadas de todos los archivos de valores de idiomas.

---

## Plan de Verificación

- Compilar con `gradle_build("app:assembleDebug")`.
- Verificar compilación exitosa (`BUILD SUCCESSFUL`).
