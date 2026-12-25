# Facturas Rápidas para Windows

<p align="center"><strong>🇪🇸 Español</strong> · <a href="WINDOWS-PORT.en.md">🇬🇧 English</a></p>

## Objetivo

Aplicación de escritorio local y sin conexión, compilada para Windows x86 (32 bits). El proyecto utiliza C# 7.3, Windows Forms, .NET Framework 4.8, SQLite y PDFsharp GDI. El objetivo técnico de compatibilidad incluye Windows 7 SP1 de 32 bits.

## Funciones de escritorio

- Panel de inicio y navegación con componentes Material 3.
- Gestión local de clientes y productos.
- Perfil de empresa con datos institucionales, logotipo, firma y cuño.
- Configuración de tema, color de acento, precisión de precios y presentación de fechas.
- Facturas y ofertas con varias líneas, cantidades, precios, recargos por línea y observaciones.
- Numeración independiente, edición, duplicación y conversión de ofertas en facturas.
- Creación y organización de grupos C3 y documentos asociados.
- Importación de libros XLSX C3.
- Generación, vista previa, impresión y exportación de documentos PDF.
- Exportación e importación de copias de seguridad SQLite.

La disponibilidad y presentación de algunas funciones pueden variar entre Windows y Android.

## Datos y compatibilidad con Android

Android utiliza Room con el esquema de base de datos versión **7** y siete entidades funcionales: clientes, productos, facturas, ofertas, líneas de documentos, perfil de empresa y grupos C3.

Windows utiliza el mismo archivo de intercambio `facturas-rapidas.db`, conserva esas tablas y las estructuras internas de Room necesarias para reconocer el esquema. Además, Windows crea una tabla local `desktop_settings` para sus preferencias de escritorio; esta tabla no forma parte de las siete entidades de Room.

El identificador de esquema Room utilizado actualmente es:

```text
ae518b76f7f6b586c3c3b733135521be
```

Ambas plataformas intercambian respaldos mediante archivos SQLite. La restauración comprueba la integridad de SQLite, las relaciones entre tablas, las tablas requeridas, la versión de esquema y el identificador de Room. Windows conserva una copia de recuperación durante la restauración. Estas comprobaciones reducen el riesgo de aceptar archivos dañados o incompatibles, pero no sustituyen una prueba real de ida y vuelta antes de usar respaldos importantes.

## Compatibilidad con Windows 7

La aplicación se compila para x86 y utiliza .NET Framework 4.8. Para ejecutar esta versión en Windows 7 se requiere **Windows 7 SP1** y las actualizaciones necesarias para instalar .NET Framework 4.8.

Windows 7 está fuera de soporte de seguridad. Si se utiliza este sistema, se recomienda mantener el equipo sin exposición innecesaria a Internet y conservar copias de seguridad externas.

La compilación y las pruebas en los runners modernos de GitHub Actions no sustituyen la instalación y ejecución en un equipo Windows 7 SP1 x86 real.

## Validación automatizada

El workflow de Windows restaura los paquetes NuGet, compila la configuración Release x86 y ejecuta las pruebas internas mediante `--self-test`. También realiza una comprobación de arranque y publica el paquete portable como artefacto de validación.

Estas pruebas comprueban reglas monetarias, componentes visuales, adaptación de la interfaz, generación PDF, importación C3 y estructura SQLite. La validación final requiere además pruebas manuales en el sistema de destino.

## Pruebas manuales recomendadas

1. Crear un cliente y un producto; cerrar y abrir la aplicación y comprobar que permanecen guardados.
2. Crear una factura con varias líneas y recargos distintos; revisar los importes y el PDF.
3. Crear una oferta, editarla, duplicarla y convertirla en factura; comprobar numeración y líneas.
4. Crear un grupo C3 y asociarle documentos.
5. Exportar e imprimir documentos PDF y revisar contenido, paginación y legibilidad.
6. Restaurar una copia Android de prueba y comprobar clientes, productos, documentos y grupos C3.
7. Exportar un respaldo Windows y restaurarlo en Android; comprobar los datos en ambas plataformas.
8. Probar la recuperación ante un archivo de respaldo dañado y confirmar que los datos anteriores se conservan.
9. Redimensionar, minimizar y maximizar ventanas y revisar que los controles sigan accesibles.
