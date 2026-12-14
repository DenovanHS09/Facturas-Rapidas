# Facturas Rápidas

Aplicación Android ligera para agilizar el trabajo diario de facturación de la EMPA. El proyecto se limita a facturas, ofertas, clientes, productos y datos de la empresa.

## Tecnología

- Kotlin y Jetpack Compose.
- Room sobre SQLite.
- Material 3.
- Gradle y GitHub Actions.
- Funcionamiento local sin conexión.

## Compilar

Se requiere JDK 17 y Android SDK con API 35. Con Gradle 8.9:

```bash
gradle :app:assembleDebug
gradle :app:assembleRelease
gradle :app:testDebugUnitTest
```

## APK y firma

Los workflows de GitHub Actions compilan tanto la APK Debug como la APK Release usando la firma de depuración predeterminada que Android Gradle Plugin genera automáticamente. No se necesita configurar contraseñas, secretos, variables, archivos de keystore ni instalar JDK en el teléfono.

El workflow **APK Release** se ejecuta manualmente desde Actions o al publicar una etiqueta `v*`. La APK se publica como artefacto descargable durante 30 días; con una etiqueta también se adjunta a GitHub Release.

**Importante:** GitHub Actions utiliza runners efímeros. La firma debug predeterminada puede regenerarse en cada ejecución, por lo que una APK Release nueva podría no instalarse como actualización encima de una compilación anterior. Si Android informa que la firma no coincide, desinstala la versión anterior antes de instalar la nueva; esto puede borrar los datos locales de la aplicación. Exporta o respalda los datos antes de hacerlo.

## Alcance funcional

1. Perfil de empresa.
2. Clientes y catálogo de productos.
3. Ofertas: creación, edición, consulta y conversión.
4. Facturas: creación, edición, consulta y numeración.
5. PDF: plantilla institucional, vista previa, impresión y compartir.

Los manuales de Versat Facturación servirán como referencia funcional; no se copiará código propietario.
