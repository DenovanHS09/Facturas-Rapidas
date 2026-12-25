# Windows interface — Material You Desktop

<p align="center"><a href="README.md">🇪🇸 Español</a> · <strong>🇬🇧 English</strong></p>

## Visual approach

The desktop edition retains WinForms, C# 7.3, .NET Framework 4.8, and x86 architecture. Its visual layer uses **Material3.WinForms 0.11.0** and **Material3.Core 0.10.0** (MIT), providing Material 3 components for buttons, cards, typography, interaction states, focus, selection, and integrated icons.

The theme is generated from the selected accent color (cyan, violet, blue, green, orange, or pink) and supports light and dark modes. Action buttons are compact, primary actions have stronger visual emphasis, and cards and controls use moderate corner radii.

## Responsive layout and C3 workflow

- The side navigation automatically collapses in narrow windows; destinations retain accessible names and tooltips.
- Home dashboard card widths are recalculated when the window is resized.
- C3 XLSX workbook import is available from Home and the C3 module. Each worksheet containing product data can create a separate invoice and preserve the imported data available in the workbook, such as date, product, code, unit, quantity, price, warehouse, comment, and surcharge.
- The importer attempts to match customers and products with local records and avoids duplicating C3 references that have already been imported.
- Records without a matching customer are reported separately so they can be corrected before importing again. Imported documents remain editable.

## PDF document consistency

- Windows PDF summary amounts are taken from the saved invoice or quotation header, as on Android.
- Amounts are recalculated from document lines only when the header does not contain a valid value.
- Automated tests verify that saved amounts take priority and that fallback calculations are used when values are missing.

## Window behavior

- The main window and editors support minimize, maximize, and resize.
- Minimum sizes are kept deliberately small; wide tables retain horizontal scrolling.
- Company and Settings are displayed as persistent pages in the main content area.
- The invoice and quotation editor reserves space for Notes and places auxiliary fields in a scrollable panel.
- The theme is also applied to controls added dynamically, and control references are released when forms close.

## UI library and compatibility

The project uses [Material 3 for .NET](https://github.com/dary1337/material3-dotnet), specifically its WinForms implementation. The project uses `Material3.WinForms 0.11.0` and `Material3.Core 0.10.0`; the WinForms assembly targets .NET Framework 4.7.2, which is framework-compatible with the application's .NET Framework 4.8 target. Both packages are MIT-licensed. Material Symbols included with the library are distributed under Apache 2.0.

The library recommends Windows 10 or later for DWM title-bar theming and modern native rounded corners. Those operating-system enhancements are unavailable on earlier systems, but the WinForms controls continue to use GDI+ and do not require WPF or modern .NET. The application does not depend on Windows 10-only DWM features.

Windows 7 SP1 x86 remains the technical compatibility target, subject to testing on the target computer. Windows 7 is no longer supported for security updates. CI builds on modern Windows do not replace real-device verification.

- [Material 3 for .NET repository](https://github.com/dary1337/material3-dotnet)
- [Material3.WinForms 0.11.0 on NuGet](https://www.nuget.org/packages/Material3.WinForms/0.11.0)
- [Material3.Core 0.10.0 on NuGet](https://www.nuget.org/packages/Material3.Core/0.10.0)
- [.NET Framework 4.8 system requirements](https://learn.microsoft.com/dotnet/framework/get-started/system-requirements)

## About

The Windows navigation includes an **About** section with a project description, authorship credited to Daniel Antonio García Gutiérrez, and a summary of the open-source licenses used.
