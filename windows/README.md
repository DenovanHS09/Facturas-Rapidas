# Interfaz Windows — Material You Desktop

## Criterio visual

La edición de escritorio mantiene WinForms sobre .NET Framework 4.8 y x86 para conservar compatibilidad con Windows 7 SP1. El tema propio `MaterialYouTheme` centraliza las superficies, colores semánticos, tipografía Segoe UI, estados de controles, selección de tablas, botones de acción y aplicación a controles dinámicos. La interfaz toma patrones de Material 3 / Material You (superficies tonales, jerarquía, estados y esquinas suaves); no pretende ser una implementación oficial de Android Material Components. El color de acento puede elegirse entre cian, violeta, azul, verde, naranja y rosa; la selección se previsualiza al instante, se conserva entre sesiones y se revierte al cancelar.

## Comportamiento de ventanas

- La ventana principal y los editores admiten minimizar, maximizar y redimensionar.
- Los mínimos de tamaño son deliberadamente reducidos; tablas extensas conservan desplazamiento horizontal.
- Empresa y Configuración se presentan como páginas persistentes dentro del área principal, no como diálogos que dejan la sección vacía al cerrarse.
- El editor de facturas/ofertas reserva un área amplia para Observaciones y distribuye los campos auxiliares en un panel desplazable.
- El tema se aplica también a controles que se incorporan después de crear una ventana y se libera la referencia de los controles al cerrar formularios.

## Evaluación de bibliotecas abiertas

Se revisaron estas alternativas antes de añadir dependencias:

- [ReaLTaiizor](https://github.com/Taiizor/ReaLTaiizor) — MIT; ofrece numerosos controles WinForms y NuGet declara compatibilidad con .NET Framework 4.8 sin dependencias adicionales. Es útil si en el futuro se decide migrar controles concretos, pero sus temas no equivalen por sí mismos a Material You y reemplazar toda la UI de golpe aumentaría el riesgo de regresiones.
- [MaterialSkin.2](https://github.com/uom42/MaterialSkin2) — MIT y compatible con .NET Framework 4.8, pero su propio repositorio indica que el proyecto no está activo y no lo recomienda para proyectos nuevos. No se adopta como base.
- [Krypton Standard Toolkit](https://github.com/Krypton-Suite/Standard-Toolkit) — BSD-3-Clause y compatible con .NET Framework 4.8. Es una opción madura para controles de escritorio, pero añade un stack de UI más amplio y su estética estándar está orientada a Office, no a Material You. No se incorpora en esta iteración.

**Decisión:** conservar el motor visual propio, ligero y sin nuevas dependencias de interfaz. ReaLTaiizor queda como candidato para evaluar controles puntuales en una rama experimental, no como sustitución automática del sistema actual. La compatibilidad real con Windows 7 SP1 x86 debe seguir verificándose en el equipo de destino; los metadatos de NuGet y la CI moderna no sustituyen esa prueba.

## Referencias de compatibilidad

- [ReaLTaiizor en NuGet](https://www.nuget.org/packages/ReaLTaiizor/)
- [MaterialSkin.2 en NuGet](https://www.nuget.org/packages/MaterialSkin.2/)
- [Krypton.Toolkit en NuGet](https://www.nuget.org/packages/Krypton.Toolkit/)
- [Requisitos de .NET Framework 4.8](https://learn.microsoft.com/dotnet/framework/get-started/system-requirements)
