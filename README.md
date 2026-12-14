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

El identificador de aplicación permanece como `com.empa.facturasrapidas`. Para instalar una versión nueva encima de otra, todas las versiones deben estar firmadas con el mismo certificado. Conserva el keystore de forma segura y no lo subas al repositorio.

1. Genera una sola vez el keystore con JDK 17:
   ```bash
   keytool -genkeypair -v -keystore facturas-rapidas-release.jks -alias facturasrapidas -keyalg RSA -keysize 2048 -validity 10000
   ```
2. En PowerShell, convierte el archivo a Base64:
   ```powershell
   [Convert]::ToBase64String([IO.File]::ReadAllBytes("facturas-rapidas-release.jks"))
   ```
3. En GitHub → Settings → Secrets and variables → Actions, crea `ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS` y `ANDROID_KEY_PASSWORD`.
4. Ejecuta **APK Release** desde Actions o publica una etiqueta `v*`.

La APK Release solo será instalable/actualizable cuando se configure la clave persistente. Si se pierde esa clave, no se podrán actualizar las instalaciones firmadas con ella.
