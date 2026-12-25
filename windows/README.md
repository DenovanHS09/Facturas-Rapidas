# Interfaz Windows — Material You Desktop

<p align="center"><strong>🇪🇸 Español</strong> · <a href="README.en.md">🇬🇧 English</a></p>

## Criterio visual

La edición de escritorio conserva WinForms, C# 7.3, .NET Framework 4.8 y arquitectura x86. La capa visual utiliza **Material3.WinForms 0.11.0** y **Material3.Core 0.10.0** (MIT), con componentes Material 3 para botones, tarjetas, tipografía, estados de interacción, foco, selección e iconos integrados.

El tema se genera desde el color de acento elegido (cian, violeta, azul, verde, naranja o rosa) y mantiene los modos claro y oscuro. Los botones de acción son compactos, las acciones principales tienen mayor énfasis visual y las tarjetas y controles conservan radios moderados.

## Adaptación de la interfaz y flujo C3

- La navegación lateral se contrae automáticamente en ventanas estrechas; los accesos conservan nombres accesibles y ayudas emergentes.
- El ancho de las tarjetas del inicio se recalcula al redimensionar la ventana.
- La importación de C3 desde libros XLSX está disponible en Inicio y en el módulo C3. Cada hoja con datos de producto puede generar una factura independiente y conservar los datos importados disponibles en el libro, como fecha, producto, código, unidad, cantidad, precio, bodega, comentario y recargo.
- El importador intenta asociar clientes y productos con los registros locales y evita duplicar referencias C3 ya importadas.
- Los registros sin cliente coincidente se informan por separado para que puedan corregirse antes de repetir la importación. Los documentos importados quedan disponibles para edición.

## Consistencia de documentos PDF

- Los importes del resumen PDF se toman del encabezado guardado de la factura u oferta, igual que en Android.
- Solo se recalculan desde las líneas cuando el encabezado no contiene un importe válido.
- Las pruebas automáticas verifican la prioridad de los importes guardados y el cálculo alternativo cuando faltan.

## Comportamiento de ventanas

- La ventana principal y los editores admiten minimizar, maximizar y redimensionar.
- Los tamaños mínimos son reducidos; las tablas extensas conservan desplazamiento horizontal.
- Empresa y Configuración se presentan como páginas persistentes dentro del área principal.
- El editor de facturas y ofertas reserva un área para Observaciones y distribuye los campos auxiliares en un panel desplazable.
- El tema se aplica también a controles incorporados dinámicamente y se liberan las referencias a los controles al cerrar formularios.

## Biblioteca visual y compatibilidad

Se adopta [Material 3 for .NET](https://github.com/dary1337/material3-dotnet), concretamente su implementación WinForms. El proyecto utiliza `Material3.WinForms 0.11.0` y `Material3.Core 0.10.0`; el ensamblado WinForms se distribuye para .NET Framework 4.7.2, compatible a nivel de framework con el destino .NET Framework 4.8 de la aplicación. Ambos paquetes utilizan licencia MIT. Los iconos Material Symbols incluidos en la biblioteca se distribuyen bajo Apache 2.0.

La biblioteca recomienda Windows 10 o posterior para aprovechar la tematización DWM de la barra de título y las esquinas nativas modernas. En sistemas anteriores esas mejoras del sistema no están disponibles, pero los controles WinForms siguen utilizando GDI+ y no requieren WPF ni .NET moderno. La aplicación no depende de funciones DWM exclusivas de Windows 10.

Windows 7 SP1 x86 continúa siendo el objetivo técnico de compatibilidad, sujeto a pruebas en el equipo de destino. Windows 7 está fuera de soporte de seguridad. La compilación CI en Windows moderno no sustituye esa comprobación física.

- [Repositorio Material 3 for .NET](https://github.com/dary1337/material3-dotnet)
- [Material3.WinForms 0.11.0 en NuGet](https://www.nuget.org/packages/Material3.WinForms/0.11.0)
- [Material3.Core 0.10.0 en NuGet](https://www.nuget.org/packages/Material3.Core/0.10.0)
- [Requisitos de .NET Framework 4.8](https://learn.microsoft.com/dotnet/framework/get-started/system-requirements)

## Acerca de

La aplicación incluye una sección **Acerca de** en la navegación de Windows con la descripción del proyecto, la autoría de Daniel Antonio García Gutiérrez y el resumen de licencias de código abierto utilizadas.
