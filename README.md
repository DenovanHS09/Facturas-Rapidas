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

- Kotlin y Jetpack Compose.
- Room sobre SQLite.
- Material 3.
- Gradle y GitHub Actions.

La arquitectura separa presentación, datos y dominio. No depende de ContaMovil ni pretende convertirse en un sistema contable general.

## Compilar

Se requiere JDK 17 y Android SDK con API 35. Con Gradle 8.9:

```bash
gradle :app:assembleDebug
gradle :app:testDebugUnitTest
```

## Alcance funcional

1. Perfil de empresa.
2. Clientes y catálogo de productos.
3. Ofertas: creación, edición, consulta y conversión.
4. Facturas: creación, edición, consulta y numeración.
5. PDF: plantilla institucional, vista previa, impresión y compartir.

Los manuales de Versat Facturación servirán como referencia funcional; no se copiará código propietario.

## APK Release con firma fija pública

El identificador Android es `com.empa.facturasrapidas`. El repositorio incluye un keystore fijo en `signing/facturas-release.jks.base64`. GitHub Actions lo reutiliza para que las APK Release sucesivas mantengan el mismo certificado y puedan actualizar instalaciones anteriores.

### Configuración única

1. Abre [Variables de Actions](https://github.com/DenovanHS09/Facturas-Rapidas/settings/variables/actions).
2. Crea una variable de repositorio llamada `FACTURAS_KEY_PASSWORD` con la contraseña del keystore.
3. No hacen falta secretos de firma ni JDK instalado en tu teléfono.
4. Ejecuta **Actions → APK Release → Run workflow**.

El flujo restaura el keystore, verifica el alias `facturasrapidas` y compila `assembleRelease`. La APK queda como artefacto durante 30 días. Al publicar una etiqueta `v*`, también se adjunta a la GitHub Release.

### Advertencia

Esta firma es pública y de desarrollo, no una firma privada de producción. Cualquier persona con acceso al repositorio puede obtener el keystore y la variable pública, y firmar otra APK con el mismo certificado. No reutilices esta firma en otras aplicaciones. No regeneres el keystore: cambiar el certificado impedirá actualizar instalaciones firmadas con el anterior.

Huella SHA-256 del certificado: `6E:D8:D0:A9:5B:1C:A0:1F:BA:02:00:B4:56:D9:89:E5:11:D8:85:CC:FC:4C:FB:A6:91:6A:DA:52:51:4B:A2:8A`.
