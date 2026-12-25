<div align="center">

  <img src="https://raw.githubusercontent.com/DenovanHS09/Facturas-Rapidas/main/app/src/main/res/drawable/ic_launcher_art.png" alt="Facturas Rápidas app icon" width="150">

  <h1>Facturas Rápidas</h1>

  <p><strong>Simple, offline, local invoicing.</strong></p>

  <p>
    <a href="https://github.com/DenovanHS09/Facturas-Rapidas/actions/workflows/android-ci.yml"><img src="https://github.com/DenovanHS09/Facturas-Rapidas/actions/workflows/android-ci.yml/badge.svg?branch=main" alt="Android validation"></a>
    <a href="https://github.com/DenovanHS09/Facturas-Rapidas/actions/workflows/windows-ci.yml"><img src="https://github.com/DenovanHS09/Facturas-Rapidas/actions/workflows/windows-ci.yml/badge.svg?branch=main" alt="Windows x86 validation"></a>
    <a href="https://github.com/DenovanHS09/Facturas-Rapidas/actions/workflows/codeql.yml"><img src="https://github.com/DenovanHS09/Facturas-Rapidas/actions/workflows/codeql.yml/badge.svg?branch=main" alt="Security analysis"></a>
    <a href="https://github.com/DenovanHS09/Facturas-Rapidas/releases/latest"><img src="https://img.shields.io/badge/Latest_version-View_release-2ea44f?style=flat&logo=github" alt="View latest release"></a>
    <a href="https://github.com/DenovanHS09/Facturas-Rapidas/releases/latest"><img src="https://img.shields.io/badge/Android-3DDC84?style=flat&logo=android&logoColor=white" alt="Android"></a>
    <a href="https://github.com/DenovanHS09/Facturas-Rapidas/releases/latest"><img src="./.github/assets/windows-badge.svg" alt="Windows" height="20"></a>
    <a href="https://github.com/DenovanHS09/Facturas-Rapidas"><img src="https://img.shields.io/github/stars/DenovanHS09/Facturas-Rapidas?style=flat&label=stars" alt="Repository stars"></a>
  </p>

  <p>
    <a href="https://github-readme-stats.vercel.app/api/top-langs/?username=DenovanHS09&repo=Facturas-Rapidas&layout=compact&langs_count=10&hide_border=true&card_width=420"><img src="https://github-readme-stats.vercel.app/api/top-langs/?username=DenovanHS09&repo=Facturas-Rapidas&layout=compact&langs_count=10&hide_border=true&card_width=420" alt="Programming languages"></a>
  </p>

  <p>
    <a href="https://github.com/DenovanHS09/Facturas-Rapidas/releases/latest">Download latest release</a> ·
    <a href="docs/releases/README.md">Release history</a> ·
    <a href="windows/README.md">Windows edition</a>
  </p>

</div>

<p align="center">
  <a href="README.md">🇪🇸 Español</a> · <strong>🇬🇧 English</strong>
</p>

**Facturas Rápidas** is an offline, local invoicing application designed to make it easier to create and organize invoices, quotations, and C3 documents. It is available for **Android** and **Windows x86**, and supports information exchange through compatible backups.

> Created by **Daniel Antonio García Gutiérrez**.

## What can you do with Facturas Rápidas?

- **Invoices and quotations:** create, view, and edit documents, with independent numbering and quotation-to-invoice conversion.
- **C3 documents:** organize C3 groups and import information from Excel workbooks.
- **Customers and products:** save catalogs and reuse their information when preparing documents.
- **PDF documents:** generate, preview, print, and share invoices and quotations.
- **Company details:** customize the information and graphic elements displayed on documents.
- **Backups:** export and restore information to move it between devices and platforms.
- **Offline operation:** information is stored locally; no account or cloud service is required.

Features and presentation may vary slightly between Android and Windows.

## Platforms

### Android

An Android application with an interface adapted to touch-screen devices.

### Windows

A desktop application for 32-bit Windows (x86). Its compatibility target includes **Windows 7 SP1**.

See the [Windows edition](windows/README.md) for additional platform information.

## Download

Each official release provides three packages:

| Package | Description |
|---|---|
| **Android APK** | Application for compatible Android devices. |
| **Windows Setup** | Installer for the Windows edition. |
| **Windows portable ZIP** | Windows edition ready to run without installation. |

- [Download the latest release](https://github.com/DenovanHS09/Facturas-Rapidas/releases/latest).
- [Browse all releases](https://github.com/DenovanHS09/Facturas-Rapidas/releases).
- [View the release history](docs/releases/README.md).

Packages include a **SHA256SUMS.txt** file to verify that downloads have not been altered.

## Project structure

The code is organized by platform and kept separate from the documentation:

```text
Facturas-Rapidas/
├── app/                 # Android application
├── windows/             # Windows desktop application
├── docs/                # Documentation and release history
├── fonts/               # Fonts and their licenses
├── build.gradle.kts     # General Android configuration
├── settings.gradle.kts
└── README.md
```

Android is primarily developed with Kotlin and Jetpack Compose. The Windows edition uses C# and WinForms. Both are designed for local operation and the exchange of compatible backups.

## Data and backups

Work data is stored on the device or computer where the application is used. We recommend creating regular backups and checking that they can be restored, especially before switching devices or reinstalling the application.

## Report issues and suggest improvements

If you find a problem or have an idea to improve the application, you can share it through the project forms:

- [🐞 Report a bug](https://github.com/DenovanHS09/Facturas-Rapidas/issues/new?template=bug_report.yml)
- [💡 Suggest an improvement](https://github.com/DenovanHS09/Facturas-Rapidas/issues/new?template=feature_request.yml)
- [Browse existing issues](https://github.com/DenovanHS09/Facturas-Rapidas/issues)

Before submitting a report, check whether one already exists for the same issue. Describe the problem and include the version and platform. Do not include passwords, personal data, or confidential business information.

## Licenses

Facturas Rápidas uses third-party libraries and components under their respective licenses. The corresponding notices are available in the repository and in the application's **About** section. Third-party trademarks and components belong to their respective owners.
