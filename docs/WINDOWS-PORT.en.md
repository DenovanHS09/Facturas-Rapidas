# Facturas Rápidas for Windows

<p align="center"><a href="WINDOWS-PORT.md">🇪🇸 Español</a> · <strong>🇬🇧 English</strong></p>

## Purpose

A local, offline desktop application built for 32-bit Windows (x86). The project uses C# 7.3, Windows Forms, .NET Framework 4.8, SQLite, and PDFsharp GDI. Its technical compatibility target includes 32-bit Windows 7 SP1.

## Desktop features

- Home dashboard and navigation built with Material 3 components.
- Local customer and product management.
- Company profile with institutional details, logo, signature, and stamp.
- Theme, accent color, price precision, and date presentation settings.
- Invoices and quotations with multiple lines, quantities, prices, per-line surcharges, and notes.
- Independent numbering, editing, duplication, and quotation-to-invoice conversion.
- Creation and organization of C3 groups and their associated documents.
- Import of C3 XLSX workbooks.
- PDF generation, preview, printing, and export.
- SQLite backup export and import.

Feature availability and presentation may vary between Windows and Android.

## Data and Android compatibility

Android uses Room database schema version **7**, with seven functional entities: customers, products, invoices, quotations, document lines, company profile, and C3 groups.

Windows uses the same `facturas-rapidas.db` interchange file, preserves those tables, and maintains the internal Room structures required to recognize the schema. Windows also creates a local `desktop_settings` table for desktop preferences; this table is not one of Room's seven entities.

The Room schema identifier currently used by the application is:

```text
ae518b76f7f6b586c3c3b733135521be
```

Both platforms exchange backups through SQLite files. Restore validation checks SQLite integrity, table relationships, required tables, schema version, and the Room identity hash. Windows keeps a recovery copy during restore. These checks reduce the risk of accepting damaged or incompatible files, but do not replace a real round-trip test before important backups are used.

## Windows 7 compatibility

The application is built for x86 and uses .NET Framework 4.8. Running this version on Windows 7 requires **Windows 7 SP1** and the updates needed to install .NET Framework 4.8.

Windows 7 is no longer supported for security updates. If it is used, avoid unnecessary Internet exposure and keep external backups.

Builds and tests on modern GitHub Actions runners do not replace installation and execution on a real Windows 7 SP1 x86 computer.

## Automated validation

The Windows workflow restores NuGet packages, builds the Release x86 configuration, and runs internal tests through `--self-test`. It also performs a startup smoke test and publishes the portable package as a validation artifact.

These tests cover billing rules, visual components, responsive layout, PDF generation, C3 import, and SQLite structure. Final validation also requires manual testing on the target system.

## Recommended manual tests

1. Create a customer and a product; close and reopen the application and confirm they remain saved.
2. Create an invoice with multiple lines and different surcharges; review the amounts and PDF.
3. Create, edit, duplicate, and convert a quotation to an invoice; verify numbering and lines.
4. Create a C3 group and associate documents with it.
5. Export and print PDFs; review their content, pagination, and readability.
6. Restore a test Android backup and check customers, products, documents, and C3 groups.
7. Export a Windows backup and restore it on Android; verify the data on both platforms.
8. Test recovery from a damaged backup and confirm that the previous data remains intact.
9. Resize, minimize, and maximize windows and check that controls remain accessible.
