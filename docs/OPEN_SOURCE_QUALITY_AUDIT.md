# Auditoría de código abierto y calidad

<p align="center"><strong>🇪🇸 Español</strong> · <a href="OPEN_SOURCE_QUALITY_AUDIT.en.md">🇬🇧 English</a></p>

## Objetivo

Documentar las decisiones actuales sobre bibliotecas, compatibilidad y validación de calidad de Facturas Rápidas. La prioridad es conservar una experiencia coherente entre Android y Windows sin perder el objetivo técnico de Windows 7 SP1 x86.

## Bibliotecas y decisiones actuales

- **Android:** interfaz desarrollada con Kotlin, Jetpack Compose y Material 3 de AndroidX.
- **Material 3 for .NET:** la edición Windows utiliza `Material3.WinForms 0.11.0` y `Material3.Core 0.10.0`, ambos con licencia MIT. El proyecto integra sus controles WinForms para botones, tarjetas, tablas, iconos, tipografía y estados de interacción.
- **PDFsharp GDI:** se mantiene `PDFsharp-gdi 1.50.5147` para la generación de documentos PDF en Windows. Cualquier sustitución requiere comparar paginación, impresión, compatibilidad y licencia.
- **SQLite:** Android utiliza Room sobre SQLite; Windows utiliza System.Data.SQLite. Ambas plataformas conservan el contrato de respaldo compartido descrito en la documentación de Windows.
- **IBM Plex:** las fuentes IBM Plex Sans y IBM Plex Mono se distribuyen con su licencia OFL.
- **Iconos:** la interfaz Windows utiliza Material Symbols incluidos en Material3.WinForms. Tabler Icons puede servir como referencia complementaria, pero no es el conjunto activo de iconos de esa integración.
- **HyprYou / Hyprland:** referencia visual, no dependencia del proyecto. No se incorpora GTK, Hyprland ni un entorno Linux a la aplicación Windows.

Las versiones indicadas corresponden a las dependencias declaradas actualmente en el proyecto; deben revisarse antes de actualizarlas.

## Calidad y mantenimiento

- Los workflows de Android y Windows validan las compilaciones y ejecutan las pruebas automatizadas correspondientes.
- CodeQL analiza el código compatible del proyecto.
- Dependabot revisa las dependencias configuradas para Gradle, NuGet y GitHub Actions.
- Las pruebas Windows incluyen comprobaciones de reglas monetarias, componentes Material 3, adaptación de la interfaz, generación PDF, importación C3 y estructura SQLite.
- Las pruebas Android incluyen reglas de facturación, numeración, disposición de texto PDF y lógica del actualizador.

La ejecución correcta de CI no sustituye las pruebas manuales en los dispositivos y sistemas operativos de destino.

## Validación antes de integrar cambios

- Compilar Android y ejecutar las pruebas unitarias.
- Compilar Windows Release para x86 y ejecutar `--self-test`.
- Comprobar el arranque y la adaptación de la ventana Windows.
- Revisar CodeQL y las alertas de dependencias.
- Probar en el entorno Windows 7 SP1 x86 de destino: inicio, navegación, temas, formularios, tablas, redimensionamiento, impresión y exportación PDF.
- Comprobar el intercambio de respaldos entre Android y Windows cuando se modifique la base de datos o su contrato.

## Criterio de aceptación

Una integración no se considera terminada solo porque compile. Los cambios de interfaz deben conservar la coherencia visual y la compatibilidad objetivo; los cambios de persistencia deben conservar los datos existentes y superar las pruebas de respaldo y restauración. No se sustituuyen bibliotecas ni motores de PDF sin una evaluación comparativa y una decisión explícita.
