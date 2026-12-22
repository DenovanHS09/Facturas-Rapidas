# Interfaz Windows — Material You Desktop

## Criterio visual

La edición de escritorio conserva WinForms, C# 7.3, .NET Framework 4.8 y arquitectura x86. La capa visual utiliza **Material3.WinForms 0.11.0** y **Material3.Core 0.10.0** (MIT), con componentes Material 3 reales para botones, tarjetas, tipografía, estados de interacción, foco, selección y animaciones discretas. El tema se genera desde el acento elegido (cian, violeta, azul, verde, naranja o rosa) y mantiene los modos claro/oscuro.

Los botones de acción se mantienen compactos (32–36 px), con esquinas moderadas de 8 px; las acciones principales usan relleno, las secundarias superficies tonales y la navegación inactiva botones de texto. La sección activa muestra un contorno primario fino. Las tarjetas usan radios de 10–12 px y los iconos Material Symbols integrados, evitando caracteres Unicode improvisados y el recorte manual de controles WinForms.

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

## Biblioteca visual y compatibilidad

Se adopta [Material 3 for .NET](https://github.com/dary1337/material3-dotnet), concretamente su implementación WinForms. El paquete publicado `Material3.WinForms 0.11.0` incluye un ensamblado para .NET Framework 4.7.2 y depende de `Material3.Core 0.10.0`; por tanto, el destino .NET Framework 4.8 del proyecto es compatible a nivel de framework. Ambos paquetes utilizan licencia MIT. Los iconos Material Symbols incluidos en la biblioteca se distribuyen bajo Apache 2.0.

La biblioteca recomienda Windows 10 o posterior para aprovechar la tematización de la barra de título DWM y las esquinas nativas modernas. En sistemas anteriores esas mejoras del sistema se degradan, pero los controles WinForms siguen usando GDI+ y no requieren WPF ni .NET moderno. La aplicación no utiliza las funciones DWM exclusivas de Windows 10. Microsoft incluye Windows 7 SP1 de 32 y 64 bits entre los sistemas donde puede instalarse .NET Framework 4.8; Windows 7, no obstante, está fuera de soporte. Windows 7 SP1 x86 continúa siendo el objetivo de compatibilidad técnica, sujeto a la prueba real en el equipo de destino: la compilación CI en Windows moderno no sustituye esa comprobación.

- [Repositorio Material 3 for .NET](https://github.com/dary1337/material3-dotnet)
- [Material3.WinForms 0.11.0 en NuGet](https://www.nuget.org/packages/Material3.WinForms/0.11.0)
- [Material3.Core 0.10.0 en NuGet](https://www.nuget.org/packages/Material3.Core/0.10.0)
- [Tabler Icons](https://github.com/tabler/tabler-icons) queda como referencia complementaria; los iconos activos de esta integración son Material Symbols incluidos en Material3.WinForms.
- [Requisitos de .NET Framework 4.8](https://learn.microsoft.com/dotnet/framework/get-started/system-requirements)

## Acerca de

La aplicación incluye una sección **Acerca de** en la navegación de Windows con la descripción del proyecto, la autoría de Daniel Antonio García Gutiérrez y el resumen de licencias de código abierto utilizadas. Los editores de facturas y ofertas presentan acciones en dos filas, con botones compactos Material 3, jerarquía visual clara y estados de interacción coherentes.
