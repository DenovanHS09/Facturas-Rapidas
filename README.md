# Facturas Rápidas

Aplicación Android ligera para agilizar el trabajo diario de facturación de la EMPA. El proyecto se limita a **facturas, ofertas, clientes, productos y datos de la empresa**.

## Objetivos

- Crear y consultar facturas.
- Preparar ofertas y convertirlas posteriormente en facturas.
- Mantener un catálogo reutilizable de clientes y productos.
- Configurar los datos institucionales y el logotipo de la empresa.
- Generar documentos PDF listos para imprimir o compartir.
- Trabajar sin conexión y conservar los datos localmente.

## Tecnología

- Kotlin y Jetpack Compose (interfaz Android).
- Room sobre SQLite (persistencia local).
- Material 3.
- Gradle y GitHub Actions para validación continua.

La arquitectura separa presentación, datos y dominio para facilitar pruebas y mantenimiento. No depende de ContaMovil ni pretende convertirse en un sistema contable general.

## Estado

Etapa inicial: estructura Android y cimientos técnicos. Las operaciones completas de facturación, conversión de ofertas y exportación PDF se implementarán en los siguientes bloques.

## Compilar

Se requiere JDK 17 y Android SDK con API 35. Con Gradle 8.9 instalado:

```bash
gradle :app:assembleDebug
gradle :app:testDebugUnitTest
```

## Alcance funcional previsto

1. Perfil de empresa.
2. Clientes y catálogo de productos.
3. Ofertas: creación, edición, consulta y conversión.
4. Facturas: creación, edición, consulta y numeración.
5. PDF: plantilla institucional, vista previa, impresión y compartir.

Los manuales de Versat Facturación servirán como referencia funcional cuando estén disponibles; no se copiará código propietario.

## APK Release firmado para actualizaciones

El identificador de aplicación permanece como `com.empa.facturasrapidas`. Para instalar una versión nueva encima de otra, todas las versiones deben estar firmadas con el mismo certificado. La firma se genera una sola vez en GitHub Actions y se reutiliza en las compilaciones posteriores.

### Preparar la firma (solo la primera vez)

1. Abre [los secretos de Actions](https://github.com/DenovanHS09/Facturas-Rapidas/settings/secrets/actions).
2. Crea un secreto llamado `FACTURAS_KEY_PASSWORD` con una contraseña robusta de al menos 16 caracteres. Guárdala en un lugar seguro: no se puede recuperar desde GitHub.
3. Entra en **Actions → Preparar firma Android → Run workflow** y ejecuta el flujo.
4. Cuando termine, descarga el artefacto `firma-android-cifrada`. Dentro encontrarás `ANDROID_KEYSTORE_BASE64.txt`.
5. Abre ese archivo y copia todo su contenido. Regresa a los secretos de Actions y crea `ANDROID_KEYSTORE_BASE64` con ese texto.
6. Conserva la contraseña `FACTURAS_KEY_PASSWORD`. No vuelvas a ejecutar **Preparar firma Android** una vez creada la firma.

El artefacto contiene únicamente el keystore cifrado con la contraseña guardada como secreto. Aun así, descárgalo y configura el secreto cuanto antes: el artefacto se elimina automáticamente al cabo de un día.

### Compilar una APK firmada

Cuando existan los dos secretos (`FACTURAS_KEY_PASSWORD` y `ANDROID_KEYSTORE_BASE64`), ejecuta **Actions → APK Release → Run workflow** o publica una etiqueta `v*`. GitHub compilará y publicará la APK firmada como artefacto.

**Importante:** no pierdas la contraseña ni el secreto Base64. Si se pierde la clave original, no se podrán instalar actualizaciones sobre las versiones firmadas con ella. Nunca publiques la contraseña ni el contenido Base64 en incidencias, comentarios o chats.
