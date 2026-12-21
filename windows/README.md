# Interfaz Windows — Material You Desktop

## Criterio visual

La edición de escritorio mantiene WinForms sobre .NET Framework 4.8 y x86 para conservar compatibilidad con Windows 7 SP1. El tema propio `MaterialYouTheme` centraliza las superficies, colores semánticos, tipografía Segoe UI, estados de controles, selección de tablas, botones de acción y aplicación a controles dinámicos. La interfaz toma patrones de Material 3 / Material You (superficies tonales, jerarquía, estados y esquinas suaves); no pretende ser una implementación oficial de Android Material Components. El color de acento puede elegirse entre cian, violeta, azul, verde, naranja y rosa; la selección se previsualiza al instante, se conserva entre sesiones y se revierte al cancelar.

## Adaptación de la interfaz y flujo C3

- La navegación lateral se contrae automáticamente a una barra compacta en ventanas estrechas; cada acceso conserva su nombre accesible y muestra una ayuda emergente.
- El ancho de las tarjetas del inicio se recalcula al redimensionar la ventana para aprovechar el espacio disponible.
- La importación de C3 desde libros XLSX de Versat está disponible tanto en Inicio como en el módulo C3. Cada hoja con datos de producto genera una factura independiente, conserva fecha, producto, código, unidad, cantidad, precio, bodega, comentario y recargo; intenta asociar el cliente y producto con los registros locales y evita duplicar referencias C3 ya importadas.
- Los registros sin cliente coincidente se informan por separado para que puedan corregirse en Clientes antes de repetir la importación. Los documentos importados quedan disponibles para edición.

## Consistencia de documentos PDF

- Los importes del resumen PDF de Windows se toman del encabezado persistido de la factura u oferta, igual que en Android; solo se recalculan desde las líneas cuando el encabezado no contiene un importe válido.
- Esto evita que diferencias de redondeo o precisión entre las líneas y los importes guardados alteren el subtotal, recargo o total impreso.
- Las pruebas automáticas verifican la prioridad de los importes guardados y el cálculo alternativo cuando faltan.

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

## Acerca de

La aplicación incluye una sección **Acerca de** en la navegación de Windows con la descripción del proyecto, la autoría de Daniel Antonio García Gutiérrez y el resumen de licencias de código abierto utilizadas. Los editores de facturas y ofertas presentan acciones en dos filas, con botones de mayor legibilidad y símbolos de acceso rápido compatibles con fuentes estándar de Windows 7.
