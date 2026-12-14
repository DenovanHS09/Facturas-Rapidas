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
gradle :app:assembleRelease
gradle :app:testDebugUnitTest
```

## Alcance funcional

1. Perfil de empresa.
2. Clientes y catálogo de productos.
3. Ofertas: creación, edición, consulta y conversión.
4. Facturas: creación, edición, consulta y numeración.
5. PDF: plantilla institucional, vista previa, impresión y compartir.

Los manuales de Versat Facturación servirán como referencia funcional; no se copiará código propietario.

## Firma de APK

Tanto la APK Debug como la APK Release utilizan la firma debug predeterminada del Android Gradle Plugin. GitHub Actions compila ambas sin keystore personalizado, contraseñas, secretos ni variables de firma. La APK Release se publica como artefacto durante 30 días y, al crear una etiqueta `v*`, se adjunta a la GitHub Release.

**Importante:** GitHub Actions utiliza runners efímeros. La firma debug predeterminada puede regenerarse entre ejecuciones, por lo que una APK Release nueva podría no instalarse como actualización directa de una APK anterior. Si Android informa de un conflicto de firma, habrá que desinstalar la versión anterior (lo que elimina sus datos locales si no se respaldan antes) e instalar la nueva. Esta firma es para pruebas y distribución controlada, no para publicación estable en producción.
