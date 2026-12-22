# Facturas Rápidas

Aplicación Android ligera para agilizar el trabajo diario de facturación de la EMPA. El proyecto se limita a facturas, ofertas, clientes, productos y datos de la empresa.

## Tecnología

- Kotlin y Jetpack Compose.
- Room sobre SQLite.
- Material 3.
- Gradle y GitHub Actions.
- Funcionamiento local sin conexión.

## Aplicación de escritorio Windows

El proyecto incluye una edición WinForms offline para Windows 7 SP1 de 32 bits, basada en .NET Framework 4.8 y SQLite. Permite intercambiar respaldos SQLite con Android; no requiere sincronización por red. La interfaz utiliza Material3.WinForms 0.11.0 y Material3.Core 0.10.0 para controles Material You, botones compactos, tarjetas, iconografía Material Symbols y temas claro/oscuro.

Consulta [windows/README.md](windows/README.md) para los criterios de diseño, compatibilidad y evaluación de bibliotecas WinForms abiertas. La compilación CI x86 no sustituye las pruebas en el equipo Windows 7 SP1 real.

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
4. Facturas: creación, edición, consulta y numeración; recargo independiente por concepto y observaciones generales.
5. PDF: plantilla institucional, vista previa, impresión y compartir; detalle del recargo por línea.
6. Importación de libros Excel C3: cada hoja se convierte en una factura independiente por bodega, con fecha, producto, cantidad, precio, recargo y comentario; se evita repetir una referencia C3 ya importada.
7. Respaldo y restauración de la base SQLite, con comprobación de integridad antes de sustituir los datos.

La importación se ha contrastado con los libros C3 de ejemplo disponibles (hojas con campos Fecha, C3, Cuenta, Cliente, Producto, Código, Precio Unitario, Bodega, Cantidad y Comentario, así como el formato Campo/Valor). Los manuales de Versat Facturación servirán como referencia funcional; no se copiará código propietario.\n\n**Validación física pendiente:** probar la importación y separación por bodega con libros C3 actuales y completar una restauración en el teléfono. Las imágenes nuevas del perfil de empresa se guardan incrustadas como datos portables en SQLite (logotipo, firma y cuño), por lo que viajan con el respaldo entre Android y Windows. Si una instalación antigua conserva una referencia externa `content://` que ya no puede leerse, vuelve a seleccionar esa imagen antes de crear el respaldo.

## Acerca de y licencias

**Creado por:** Daniel Antonio García Gutiérrez.

Facturas Rápidas es una aplicación local y sin conexión para gestionar facturas, ofertas, comprobantes C3, clientes y productos, generar documentos PDF e intercambiar copias de seguridad entre Android y Windows.

Bibliotecas y componentes de código abierto utilizados:

- **Apache License 2.0:** Kotlin, AndroidX, Jetpack Compose, Material 3, Material Icons, Room y AndroidX Test / Espresso.
- **Eclipse Public License 1.0:** JUnit 4.
- **MIT License:** PDFsharp, Material3.WinForms y Material3.Core.
- **Apache License 2.0:** Material Symbols incluidos en Material3.WinForms.
- **Dominio público:** SQLite y System.Data.SQLite.

Se mantienen los avisos y condiciones de cada biblioteca de terceros. Las marcas y componentes externos pertenecen a sus respectivos titulares.
