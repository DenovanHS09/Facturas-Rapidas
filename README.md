<div align="center">

  <img src="https://raw.githubusercontent.com/DenovanHS09/Facturas-Rapidas/main/app/src/main/res/drawable/ic_launcher_art.png" alt="Icono de Facturas Rápidas" width="150">

  <h1>Facturas Rápidas</h1>

  <p><strong>Facturación local, sencilla y sin conexión.</strong></p>

  <p>
    <a href="https://github.com/DenovanHS09/Facturas-Rapidas/actions/workflows/android-ci.yml"><img src="https://github.com/DenovanHS09/Facturas-Rapidas/actions/workflows/android-ci.yml/badge.svg?branch=main" alt="Validación Android"></a>
    <a href="https://github.com/DenovanHS09/Facturas-Rapidas/actions/workflows/windows-ci.yml"><img src="https://github.com/DenovanHS09/Facturas-Rapidas/actions/workflows/windows-ci.yml/badge.svg?branch=main" alt="Validación Windows x86"></a>
    <a href="https://github.com/DenovanHS09/Facturas-Rapidas/actions/workflows/codeql.yml"><img src="https://github.com/DenovanHS09/Facturas-Rapidas/actions/workflows/codeql.yml/badge.svg?branch=main" alt="Análisis de seguridad"></a>
    <a href="https://github.com/DenovanHS09/Facturas-Rapidas/releases/latest"><img src="https://img.shields.io/badge/Última_versión-Ver_lanzamiento-2ea44f?style=flat&logo=github" alt="Ver última versión"></a>
    <a href="https://github.com/DenovanHS09/Facturas-Rapidas/releases/latest"><img src="https://img.shields.io/badge/Android-3DDC84?style=flat&logo=android&logoColor=white" alt="Android"></a>
    <a href="https://github.com/DenovanHS09/Facturas-Rapidas/releases/latest"><img src="./.github/assets/windows-badge.svg" alt="Windows" height="20"></a>
    <a href="https://github.com/DenovanHS09/Facturas-Rapidas"><img src="https://img.shields.io/github/stars/DenovanHS09/Facturas-Rapidas?style=flat&label=estrellas" alt="Estrellas del repositorio"></a>
  </p>

  <p>
    <a href="https://github-readme-stats.vercel.app/api/top-langs/?username=DenovanHS09&repo=Facturas-Rapidas&layout=compact&langs_count=10&hide_border=true&card_width=420"><img src="https://github-readme-stats.vercel.app/api/top-langs/?username=DenovanHS09&repo=Facturas-Rapidas&layout=compact&langs_count=10&hide_border=true&card_width=420" alt="Lenguajes de programación"></a>
  </p>

  <p>
    <a href="https://github.com/DenovanHS09/Facturas-Rapidas/releases/latest">Descargar última versión</a> ·
    <a href="docs/releases/README.md">Historial de versiones</a> ·
    <a href="windows/README.md">Edición Windows</a>
  </p>

</div>

<p align="center">
  <strong>🇪🇸 Español</strong> · <a href="README.en.md">🇬🇧 English</a>
</p>

**Facturas Rápidas** es una aplicación de facturación local y sin conexión, diseñada para facilitar la elaboración y organización de facturas, ofertas y comprobantes C3. Está disponible para **Android** y **Windows x86**, con posibilidad de intercambiar información mediante copias de seguridad compatibles.

> Creado por **Daniel Antonio García Gutiérrez**.

## ¿Qué puedes hacer con Facturas Rápidas?

- **Facturas y ofertas:** crear, consultar y editar documentos, con numeración independiente y conversión de ofertas en facturas.
- **Comprobantes C3:** organizar grupos C3 e importar información desde libros Excel.
- **Clientes y productos:** guardar catálogos para reutilizar los datos al preparar documentos.
- **Documentos PDF:** generar, previsualizar, imprimir y compartir facturas y ofertas.
- **Datos de empresa:** personalizar la información y los elementos gráficos que aparecen en los documentos.
- **Copias de seguridad:** exportar y restaurar la información para trasladarla entre dispositivos y plataformas.
- **Trabajo sin conexión:** la información se guarda localmente; no necesitas una cuenta ni depender de un servicio en la nube.

Las funciones y la presentación pueden variar ligeramente entre Android y Windows.

## Plataformas

### Android

Aplicación para dispositivos Android, con interfaz adaptada a pantallas táctiles.

### Windows

Aplicación de escritorio para Windows de 32 bits (x86). Su objetivo de compatibilidad incluye **Windows 7 SP1**.

Consulta [Edición Windows](windows/README.md) para conocer información adicional sobre esta plataforma.

## Descargar

Cada lanzamiento oficial ofrece tres paquetes:

| Paquete | Descripción |
|---|---|
| **Android APK** | Aplicación para dispositivos Android compatibles. |
| **Windows Setup** | Instalador de la edición Windows. |
| **Windows ZIP portable** | Edición Windows lista para ejecutar sin instalación. |

- [Descargar la última versión](https://github.com/DenovanHS09/Facturas-Rapidas/releases/latest).
- [Consultar todos los lanzamientos](https://github.com/DenovanHS09/Facturas-Rapidas/releases).
- [Ver el historial de versiones](docs/releases/README.md).

Los paquetes incluyen un archivo **SHA256SUMS.txt** para comprobar que las descargas no se hayan alterado.

## Estructura del proyecto

El código está organizado por plataforma y separado de la documentación:

```text
Facturas-Rapidas/
├── app/                 # Aplicación Android
├── windows/             # Aplicación de escritorio Windows
├── docs/                # Documentación e historial de versiones
├── fonts/               # Fuentes y sus licencias
├── build.gradle.kts     # Configuración general de Android
├── settings.gradle.kts
└── README.md
```

Android está desarrollado principalmente con Kotlin y Jetpack Compose. La edición Windows utiliza C# y WinForms. Ambas están orientadas al trabajo local y al intercambio de copias de seguridad compatibles.

## Datos y copias de seguridad

La información de trabajo se conserva en el dispositivo o equipo donde se utiliza la aplicación. Es recomendable crear copias de seguridad periódicas y comprobar que pueden restaurarse, especialmente antes de cambiar de dispositivo o reinstalar.

## Informar errores y proponer mejoras

Si encuentras un problema o tienes una idea para mejorar la aplicación, puedes compartirla mediante los formularios del proyecto:

- [🐞 Reportar un error](https://github.com/DenovanHS09/Facturas-Rapidas/issues/new?template=bug_report.yml)
- [💡 Proponer una mejora](https://github.com/DenovanHS09/Facturas-Rapidas/issues/new?template=feature_request.yml)
- [Ver incidencias existentes](https://github.com/DenovanHS09/Facturas-Rapidas/issues)

Antes de enviar un reporte, comprueba si ya existe uno sobre el mismo asunto. Describe el problema e indica la versión y plataforma. No incluyas contraseñas, datos personales ni información comercial confidencial.

## Licencias

Facturas Rápidas utiliza bibliotecas y componentes de terceros con sus respectivas licencias. Los avisos correspondientes se encuentran en el repositorio y en la sección **Acerca de** de la aplicación. Las marcas y componentes externos pertenecen a sus respectivos titulares.
