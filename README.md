<div align="center">

  <img src="https://raw.githubusercontent.com/DenovanHS09/Facturas-Rapidas/main/app/src/main/res/drawable/ic_launcher_art.png" alt="Icono de Facturas Rápidas" width="150">

  <h1>Facturas Rápidas</h1>

  <p><strong>Facturación local, sencilla y sin conexión.</strong></p>

  <p>
    <a href="https://github.com/DenovanHS09/Facturas-Rapidas/actions/workflows/android-ci.yml"><img src="https://github.com/DenovanHS09/Facturas-Rapidas/actions/workflows/android-ci.yml/badge.svg?branch=main" alt="Validación Android"></a>
    <a href="https://github.com/DenovanHS09/Facturas-Rapidas/actions/workflows/windows-ci.yml"><img src="https://github.com/DenovanHS09/Facturas-Rapidas/actions/workflows/windows-ci.yml/badge.svg?branch=main" alt="Validación Windows x86"></a>
    <a href="https://github.com/DenovanHS09/Facturas-Rapidas/actions/workflows/codeql.yml"><img src="https://github.com/DenovanHS09/Facturas-Rapidas/actions/workflows/codeql.yml/badge.svg?branch=main" alt="Análisis de seguridad CodeQL"></a>
    <a href="https://github.com/DenovanHS09/Facturas-Rapidas/releases/latest"><img src="https://img.shields.io/badge/Última_versión-Ver_lanzamiento-2ea44f?style=flat&logo=github" alt="Ver última versión"></a>
    <a href="https://github.com/DenovanHS09/Facturas-Rapidas/releases/latest"><img src="https://img.shields.io/badge/Android-3DDC84?style=flat&logo=android&logoColor=white" alt="Android"></a>
    <a href="https://github.com/DenovanHS09/Facturas-Rapidas/releases/latest"><img src="./.github/assets/windows-badge.svg" alt="Windows" height="20"></a>
    <a href="https://github.com/DenovanHS09/Facturas-Rapidas"><img src="https://img.shields.io/github/stars/DenovanHS09/Facturas-Rapidas?style=flat&label=estrellas" alt="Estrellas del repositorio"></a>
  </p>

  <p>
    <a href="https://github.com/DenovanHS09/Facturas-Rapidas"><img src="https://github-readme-stats.vercel.app/api/top-langs/?username=DenovanHS09&repo=Facturas-Rapidas&layout=compact&langs_count=10&hide_border=true&card_width=420" alt="Distribución porcentual de los lenguajes de programación"></a>
  </p>

  <p>
    <a href="https://github.com/DenovanHS09/Facturas-Rapidas/releases/latest">Descargar última versión</a> ·
    <a href="docs/releases/README.md">Historial de versiones</a> ·
    <a href="windows/README.md">Edición Windows</a>
  </p>

</div>

**Facturas Rápidas** es una aplicación de facturación local y sin conexión, desarrollada para agilizar la gestión de facturas, ofertas y comprobantes C3. Ofrece dos ediciones, **Android** y **Windows x86**, que permiten intercambiar respaldos de la base de datos SQLite.

> Creado por **Daniel Antonio García Gutiérrez**.

## Características principales

- **Facturas y ofertas:** creación, consulta y edición de documentos, con numeración independiente y conversión de ofertas en facturas.
- **Comprobantes C3:** creación y gestión de grupos C3 e importación desde libros Excel; cada hoja con datos se procesa como un documento independiente por bodega.
- **Clientes y productos:** catálogos locales para reutilizar información al elaborar documentos.
- **Documentos PDF:** generación, vista previa, impresión y uso compartido de facturas y ofertas.
- **Datos de empresa:** configuración de la información institucional y de los elementos gráficos utilizados en los documentos.
- **Respaldo y restauración:** exportación e importación de la base SQLite para trasladar la información entre Android y Windows.
- **Trabajo sin conexión:** los datos se conservan localmente; no se necesita una cuenta ni sincronización en la nube.

Las funciones disponibles pueden variar ligeramente entre las ediciones Android y Windows.

## Plataformas y compatibilidad

### Android

- Kotlin, Jetpack Compose y Material 3.
- Room sobre SQLite.
- JDK 17, Gradle 8.9 y Android SDK API 35 para compilar.
- La compatibilidad depende de los requisitos de Android y de la configuración de compilación del proyecto.

### Windows

- Aplicación de escritorio WinForms en C# 7.3.
- .NET Framework 4.8 y arquitectura **x86 (32 bits)**.
- Interfaz Material You mediante Material3.WinForms y Material3.Core.
- **Windows 7 SP1 x86** es el objetivo de compatibilidad técnica. La compilación automatizada en Windows moderno no sustituye las pruebas en un equipo Windows 7 real.

Consulta [windows/README.md](windows/README.md) para conocer los criterios de diseño, bibliotecas y detalles de compatibilidad de la edición de escritorio.

## Descargar

Cada lanzamiento oficial reúne los tres paquetes del proyecto:

| Paquete | Contenido |
|---|---|
| **Android APK** | Aplicación para dispositivos Android compatibles. |
| **Windows Setup** | Instalador de la edición Windows x86. |
| **Windows ZIP portable** | Aplicación Windows x86 para ejecutar sin asistente de instalación. |

- [Descargar la última versión](https://github.com/DenovanHS09/Facturas-Rapidas/releases/latest).
- [Consultar todos los lanzamientos](https://github.com/DenovanHS09/Facturas-Rapidas/releases).
- [Historial de versiones y notas archivadas](docs/releases/README.md).

Cada lanzamiento incluye también el archivo **SHA256SUMS.txt**, que permite comprobar la integridad de los tres paquetes después de descargarlos.

### Comprobar las descargas

Descarga los tres instalables y SHA256SUMS.txt en una misma carpeta.

**Windows (PowerShell):**

```powershell
Get-FileHash .\Facturas-Rapidas-Windows-Setup-1.0.0.exe -Algorithm SHA256
```

Compara el valor Hash con la línea correspondiente del manifiesto SHA256SUMS.txt. Sustituye el nombre del archivo por el paquete que quieras comprobar.

**Linux o Android (Termux):**

```bash
sha256sum -c SHA256SUMS.txt
```

En Termux puede ser necesario instalar coreutils previamente. Una suma coincidente confirma que el archivo descargado coincide con el manifiesto publicado; no sustituye una firma digital ni demuestra por sí sola la identidad del publicador.

## Estructura del proyecto

El repositorio separa la aplicación Android, la edición de escritorio Windows, la documentación y las automatizaciones de GitHub:

```text
Facturas-Rapidas/
├── .github/
│   ├── assets/                 # Recursos gráficos del repositorio
│   ├── ISSUE_TEMPLATE/         # Formularios para reportar y proponer
│   └── workflows/              # Compilación, validación y lanzamientos
├── app/
│   └── src/
│       ├── main/
│       │   ├── java/com/empa/facturasrapidas/
│       │   │   ├── data/local/ # SQLite, repositorios, respaldos e importación
│       │   │   ├── ui/theme/   # Tema visual de Android
│       │   │   └── *.kt        # Interfaz, C3, PDF y actualizaciones
│       │   └── res/            # Iconos, recursos y configuración Android
│       └── test/               # Pruebas unitarias Android
├── docs/
│   ├── releases/               # Historial y notas de versión
│   ├── WINDOWS-PORT.md         # Criterios del port Windows
│   └── OPEN_SOURCE_QUALITY_AUDIT.md
├── fonts/                      # Fuentes y sus licencias
├── windows/
│   ├── FacturasRapidas.Windows/
│   │   ├── Data/               # Acceso a la base de datos
│   │   ├── Domain/             # Reglas de negocio
│   │   ├── Assets/             # Iconos de escritorio
│   │   └── Licenses/           # Licencias de componentes
│   ├── installer/              # Script del instalador
│   └── FacturasRapidas.Windows.sln
├── build.gradle.kts
├── settings.gradle.kts
└── README.md
```

La edición Android se desarrolla principalmente en Kotlin y Jetpack Compose. La edición Windows está implementada en C# con WinForms. Ambas mantienen sus propios puntos de entrada y presentación, y comparten el objetivo de trabajar con datos locales e intercambiar respaldos compatibles.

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

La validación automatizada de Windows prepara SQLite x86 y ejecuta pruebas del núcleo y de arranque de la interfaz. Para más información, consulta [windows/README.md](windows/README.md).

## Automatización con GitHub Actions

El repositorio incluye workflows para validar y compilar las aplicaciones:

- **Validación Android:** compila APK Debug y Release y ejecuta pruebas unitarias.
- **Validación Windows x86:** compila la edición de escritorio, prepara SQLite x86, ejecuta pruebas y genera paquetes de comprobación.
- **Análisis de seguridad CodeQL:** analiza el código para detectar problemas de seguridad.
- **Generar APK para probar:** permite solicitar manualmente una APK Debug, Release o ambas.
- **Lanzamiento conjunto:** compila Android y Windows, verifica los paquetes, genera SHA-256, archiva las notas y publica una GitHub Release con los tres instalables.

### Publicar un lanzamiento conjunto

El workflow **Lanzamiento conjunto** admite dos formas de ejecución:

**Desde GitHub Actions (recomendado para una publicación manual):**

1. Abre la pestaña **Actions** del repositorio.
2. Selecciona **Lanzamiento conjunto** y pulsa **Run workflow**.
3. Introduce una versión nueva con formato MAJOR.MINOR.PATCH, por ejemplo 1.1.0.
4. Opcionalmente, introduce el título y las notas del lanzamiento en Markdown.
5. Ejecuta el workflow y espera a que finalicen las compilaciones y verificaciones.

**Mediante una etiqueta Git:**

Al publicar una etiqueta con formato vMAJOR.MINOR.PATCH, el workflow inicia automáticamente el mismo proceso de compilación y publicación.

El workflow valida el formato de la versión, compila la APK firmada, comprueba el arranque y las pruebas de Windows x86, verifica que estén presentes los tres paquetes, genera y comprueba el manifiesto SHA-256 y publica los archivos juntos. Si las notas se dejan vacías, GitHub genera notas automáticas; el resultado se archiva en docs/releases/vX.Y.Z.md y se incorpora al índice del historial.

Para firmar la APK de lanzamiento, el repositorio debe tener configurados los secretos de Actions **ANDROID_KEYSTORE_BASE64**, **ANDROID_STORE_PASSWORD**, **ANDROID_KEY_ALIAS** y **ANDROID_KEY_PASSWORD**. Contienen la información privada de la clave de firma y nunca deben incluirse en el código fuente.

No reutilices una versión ya publicada para un lanzamiento nuevo. Incrementa la versión y crea una etiqueta nueva. Antes de instalar una actualización Android, conserva la continuidad de la firma de la aplicación.

## Datos y seguridad

La aplicación trabaja con datos locales. Antes de reinstalar, cambiar de dispositivo o realizar pruebas de restauración, exporta un respaldo y comprueba que puede recuperarse correctamente. La APK Release debe instalarse respetando la continuidad de su firma; si Android indica que la firma no coincide con una versión instalada, no desinstales la aplicación sin antes respaldar los datos locales.

## Informar errores y proponer mejoras

¿Encontraste un problema o tienes una idea para mejorar Facturas Rápidas? Utiliza los formularios del repositorio para que la información llegue organizada:

- [🐞 Reportar un error](https://github.com/DenovanHS09/Facturas-Rapidas/issues/new?template=bug_report.yml)
- [💡 Proponer una mejora](https://github.com/DenovanHS09/Facturas-Rapidas/issues/new?template=feature_request.yml)
- [Ver incidencias existentes](https://github.com/DenovanHS09/Facturas-Rapidas/issues)

Antes de abrir un reporte, comprueba si ya existe una incidencia sobre el mismo asunto. Describe los pasos para reproducir el problema e indica la versión y la plataforma afectada. No adjuntes contraseñas, claves de firma, bases de datos reales ni información personal o comercial confidencial.

Las contribuciones deben mantener la separación entre Android y Windows, respetar la compatibilidad Windows x86 y evitar cambios que comprometan los datos locales o la continuidad de las copias de seguridad.

## Licencias

Facturas Rápidas incorpora bibliotecas y componentes de terceros distribuidos bajo distintas licencias, entre ellas Apache License 2.0, MIT, Eclipse Public License 1.0 y componentes de dominio público. Se mantienen los avisos y condiciones correspondientes a cada dependencia.

Consulta la sección **Acerca de** de la aplicación y los avisos incluidos en el repositorio para obtener el detalle de las bibliotecas utilizadas. Las marcas y componentes externos pertenecen a sus respectivos titulares.
