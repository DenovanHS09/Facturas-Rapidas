<div align="center">

  <img src="https://raw.githubusercontent.com/DenovanHS09/Facturas-Rapidas/main/app/src/main/res/drawable/ic_launcher_art.png" alt="Icono de Facturas Rápidas" width="150">

  <h1>Facturas Rápidas</h1>

  <p><strong>Facturación local, sencilla y sin conexión.</strong></p>

  <p>
    <a href="https://github.com/DenovanHS09/Facturas-Rapidas/actions/workflows/android-ci.yml"><img src="https://github.com/DenovanHS09/Facturas-Rapidas/actions/workflows/android-ci.yml/badge.svg?branch=main" alt="Validación Android"></a>
    <a href="https://github.com/DenovanHS09/Facturas-Rapidas/actions/workflows/windows-ci.yml"><img src="https://github.com/DenovanHS09/Facturas-Rapidas/actions/workflows/windows-ci.yml/badge.svg?branch=main" alt="Validación Windows x86"></a>
    <a href="https://github.com/DenovanHS09/Facturas-Rapidas/actions/workflows/codeql.yml"><img src="https://github.com/DenovanHS09/Facturas-Rapidas/actions/workflows/codeql.yml/badge.svg?branch=main" alt="Análisis CodeQL"></a>
    <a href="https://github.com/DenovanHS09/Facturas-Rapidas/releases"><img src="https://img.shields.io/github/v/release/DenovanHS09/Facturas-Rapidas?display_name=tag&label=última%20versión" alt="Última versión"></a>
    <a href="https://github.com/DenovanHS09/Facturas-Rapidas/releases"><img src="https://img.shields.io/github/downloads/DenovanHS09/Facturas-Rapidas/total?label=descargas" alt="Descargas totales"></a>
    <a href="https://github.com/DenovanHS09/Facturas-Rapidas"><img src="https://img.shields.io/github/stars/DenovanHS09/Facturas-Rapidas?style=flat&label=estrellas" alt="Estrellas del repositorio"></a>
  </p>

  <p>
    <a href="https://github.com/DenovanHS09/Facturas-Rapidas/releases">Descargar</a> ·
    <a href="docs/releases/README.md">Historial de versiones</a> ·
    <a href="windows/README.md">Edición Windows</a>
  </p>

</div>

Aplicación de facturación **local y sin conexión**, desarrollada para agilizar la gestión de facturas, ofertas y comprobantes C3. El proyecto ofrece dos ediciones: **Android** y **Windows x86**, con intercambio de respaldos de base de datos SQLite entre ambas.

> Creado por **Daniel Antonio García Gutiérrez**.

## Características principales

- **Facturas y ofertas:** creación, consulta y edición de documentos, con numeración independiente y conversión de ofertas en facturas.
- **Comprobantes C3:** creación y gestión de grupos C3, además de importación desde libros Excel; las hojas con datos se procesan como documentos independientes por bodega.
- **Clientes y productos:** catálogo local para reutilizar la información en los documentos.
- **Documentos PDF:** generación, vista previa, impresión y uso compartido de facturas y ofertas.
- **Datos de empresa:** configuración de la información institucional y de los elementos gráficos utilizados en los documentos.
- **Respaldo y restauración:** exportación e importación de la base SQLite para trasladar la información entre Android y Windows.
- **Uso sin conexión:** los datos de trabajo se mantienen localmente; no se necesita una cuenta ni sincronización en la nube.

Las funciones disponibles pueden variar ligeramente entre las ediciones Android y Windows.

## Plataformas

### Android

- Kotlin, Jetpack Compose y Material 3.
- Room sobre SQLite.
- JDK 17, Gradle 8.9 y Android SDK API 35 para compilar.
- La aplicación está orientada a dispositivos Android compatibles con la configuración del proyecto.

### Windows

- Aplicación de escritorio WinForms en C# 7.3.
- .NET Framework 4.8 y arquitectura **x86 (32 bits)**.
- Interfaz Material You mediante Material3.WinForms y Material3.Core.
- Windows 7 SP1 x86 es el objetivo de compatibilidad técnica. La compilación automatizada en Windows moderno no sustituye las pruebas en un equipo Windows 7 real.

Consulta [windows/README.md](windows/README.md) para conocer los criterios de diseño, bibliotecas y detalles de compatibilidad de la edición de escritorio.

## Obtener versiones

Las versiones publicadas reúnen los tres paquetes del proyecto:

| Paquete | Contenido |
|---|---|
| Android APK | Instalador para dispositivos Android |
| Windows Setup | Instalador de Windows x86 |
| Windows ZIP portable | Aplicación Windows x86 sin asistente de instalación |

Consulta [Releases](../../releases) para descargar la versión publicada más reciente.

### Historial de versiones

Las notas de cada versión se conservan también dentro del repositorio:

- [Historial completo de versiones](docs/releases/README.md)
- Cada lanzamiento tiene su propio archivo `docs/releases/vX.Y.Z.md`.

## Compilar desde el código fuente

### Android

Se requiere JDK 17, Android SDK con API 35 y Gradle 8.9.

```bash
gradle :app:assembleDebug
gradle :app:assembleRelease
gradle :app:testDebugUnitTest
```

### Windows x86

En un entorno Windows con MSBuild y NuGet:

```powershell
nuget restore windows/FacturasRapidas.Windows.sln
msbuild windows/FacturasRapidas.Windows.sln /m /p:Configuration=Release /p:Platform=x86 /verbosity:minimal
```

La validación automatizada de Windows también prepara SQLite x86 y ejecuta pruebas del núcleo y de arranque de la interfaz. Para más información, consulta [windows/README.md](windows/README.md).

## Automatización con GitHub Actions

El repositorio incluye workflows para validar y compilar las aplicaciones:

- **Validación Android:** compila APK Debug y Release y ejecuta pruebas unitarias.
- **Validación Windows x86:** compila la edición de escritorio, ejecuta pruebas y prepara paquetes de prueba.
- **Generar APK para probar:** permite solicitar manualmente una APK Debug, Release o ambas.
- **Lanzamiento conjunto:** compila Android y Windows, y publica una GitHub Release con los tres instalables.

### Publicar un lanzamiento conjunto

1. Abre la pestaña **Actions** del repositorio.
2. Selecciona **Lanzamiento conjunto** y pulsa **Run workflow**.
3. Introduce la versión con formato `MAJOR.MINOR.PATCH`, por ejemplo `0.9.0`.
4. Opcionalmente, introduce el título y las notas del lanzamiento en Markdown.
5. Ejecuta el workflow. La publicación se realiza únicamente si las compilaciones requeridas terminan correctamente.

Para firmar la APK de lanzamiento, el repositorio debe tener configurados los secretos de Actions `ANDROID_KEYSTORE_BASE64`, `ANDROID_STORE_PASSWORD`, `ANDROID_KEY_ALIAS` y `ANDROID_KEY_PASSWORD`. Estos contienen la información de la clave privada de firma y no deben incluirse en el código fuente.

Si las notas se dejan vacías, GitHub genera automáticamente las notas del lanzamiento. El workflow archiva el mismo contenido en `docs/releases/vX.Y.Z.md` y actualiza el índice del historial.

## Datos y seguridad

La aplicación trabaja con datos locales. Antes de reinstalar, cambiar de dispositivo o realizar pruebas de restauración, se recomienda exportar un respaldo y comprobar que puede recuperarse correctamente. La APK Release debe instalarse respetando la continuidad de su firma; si Android indica que la firma no coincide con una versión instalada, no desinstales la aplicación sin antes respaldar los datos locales.

## Licencias

Facturas Rápidas incorpora bibliotecas y componentes de terceros distribuidos bajo distintas licencias, entre ellas Apache License 2.0, MIT, Eclipse Public License 1.0 y componentes de dominio público. Se mantienen los avisos y condiciones correspondientes a cada dependencia.

Consulta la sección **Acerca de** de la aplicación y los avisos incluidos en el repositorio para obtener el detalle de las bibliotecas utilizadas. Las marcas y componentes externos pertenecen a sus respectivos titulares.
