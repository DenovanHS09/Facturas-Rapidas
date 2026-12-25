# Open-source and quality audit

<p align="center"><a href="OPEN_SOURCE_QUALITY_AUDIT.md">🇪🇸 Español</a> · <strong>🇬🇧 English</strong></p>

## Purpose

Document the current decisions about libraries, compatibility, and quality validation in Facturas Rápidas. The priority is to maintain a consistent experience across Android and Windows while preserving the technical Windows 7 SP1 x86 compatibility target.

## Current libraries and decisions

- **Android:** the interface is built with Kotlin, Jetpack Compose, and AndroidX Material 3.
- **Material 3 for .NET:** the Windows edition uses `Material3.WinForms 0.11.0` and `Material3.Core 0.10.0`, both licensed under MIT. The project integrates their WinForms controls for buttons, cards, tables, icons, typography, and interaction states.
- **PDFsharp GDI:** `PDFsharp-gdi 1.50.5147` remains the Windows PDF generation engine. Any replacement requires a comparison of pagination, printing, compatibility, and licensing.
- **SQLite:** Android uses Room on top of SQLite; Windows uses System.Data.SQLite. Both platforms preserve the shared backup contract described in the Windows documentation.
- **IBM Plex:** IBM Plex Sans and IBM Plex Mono fonts are distributed under the OFL license.
- **Icons:** the Windows interface uses Material Symbols included with Material3.WinForms. Tabler Icons may be used as a supplementary reference, but they are not the active icon set in this integration.
- **HyprYou / Hyprland:** a visual reference, not a project dependency. GTK, Hyprland, and a Linux desktop environment are not included in the Windows application.

The listed versions match the dependencies currently declared in the project and should be reviewed before upgrades.

## Quality and maintenance

- Android and Windows workflows validate builds and run their corresponding automated tests.
- CodeQL analyzes the supported project code.
- Dependabot checks the configured Gradle, NuGet, and GitHub Actions dependencies.
- Windows tests include billing rules, Material 3 controls, responsive layout, PDF generation, C3 import, and SQLite structure.
- Android tests include billing rules, document numbering, PDF text layout, and updater logic.

Successful CI runs do not replace manual testing on target devices and operating systems.

## Validation before integration

- Build Android and run unit tests.
- Build Windows Release for x86 and run `--self-test`.
- Check Windows startup and window resizing.
- Review CodeQL and dependency alerts.
- Test on the target Windows 7 SP1 x86 environment: startup, navigation, themes, forms, tables, resizing, printing, and PDF export.
- Test backup exchange between Android and Windows whenever the database or its contract changes.

## Acceptance criteria

An integration is not complete merely because it builds. UI changes must preserve visual consistency and the compatibility target; persistence changes must preserve existing data and pass backup and restore tests. Libraries and PDF engines must not be replaced without comparative evaluation and an explicit decision.
