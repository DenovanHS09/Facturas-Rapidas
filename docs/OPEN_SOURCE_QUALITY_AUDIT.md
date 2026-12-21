# Auditoría de código abierto y calidad

## Objetivo

Evolucionar la experiencia visual y la calidad de Facturas Rápidas sin romper la compatibilidad de escritorio con Windows 7 SP1 x86, .NET Framework 4.8 ni la aplicación Android.

## Decisiones de integración

- **HyprYou / Hyprland Material You:** referencia de diseño. No se incorpora como dependencia porque su plataforma objetivo es Linux/GTK/Hyprland.
- **Material3.Core:** candidato para una fase de integración controlada. Su motor neutral de UI y destino .NET Standard 2.0 son prometedores, pero antes de convertirlo en dependencia se debe validar la versión NuGet, el comportamiento de los roles de color y la compilación x86/.NET Framework 4.8 en CI.
- **Material3.WinForms:** no se adopta todavía. Aunque declara un destino .NET Framework 4.7.2, sus componentes y características de ventana requieren pruebas físicas en Windows 7 SP1.
- **ReaLTaiizor:** referencia opcional para controles puntuales; no se mezclan sistemas de componentes visuales sin una necesidad concreta.
- **Tabler Icons:** mantener como sistema de iconos, con semántica consistente y sin duplicar símbolos.
- **PDFsharp / MigraDoc:** conservar el motor actual de facturas hasta disponer de una comparación de fidelidad de impresión, paginación, compatibilidad y licencia. No migrar a una versión AGPL/comercial sin decisión expresa.

## Cambios de calidad incluidos

- El workflow Windows x86 valida también los pushes a `main` y ramas de trabajo, además de PR.
- Dependabot revisa semanalmente NuGet, Gradle y GitHub Actions.
- CodeQL analiza C# y Kotlin/Java con runners adecuados a cada plataforma.
- El tema WinForms reutiliza instancias de fuente para reducir asignaciones repetidas de recursos GDI durante los cambios de tema y refrescos visuales.

## Validación obligatoria

- Compilar Windows Release x86 en .NET Framework 4.8.
- Ejecutar `--self-test` y las pruebas SQLite.
- Compilar APK debug y release y ejecutar pruebas unitarias.
- Revisar resultados CodeQL y Dependabot.
- Verificar manualmente en Windows 7 SP1: inicio, navegación, cambio de tema/acento, formularios, tablas, ventanas redimensionables, impresión y exportación PDF.

## Criterio de aceptación

No se considera terminada una integración visual por el mero hecho de compilar. No se sustituye el motor de tema ni el sistema PDF sin pruebas comparativas y sin conservar el funcionamiento existente.
