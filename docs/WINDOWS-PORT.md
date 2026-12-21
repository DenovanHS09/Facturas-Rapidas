# Facturas Rápidas para Windows

## Objetivo
Aplicación de escritorio offline, priorizando Windows 7 SP1 de 32 bits. Stack: C# WinForms, .NET Framework 4.8, SQLite y PDFsharp GDI. El intercambio es mediante archivos, sin sincronización de red.

## Funciones incluidas en esta iteración
- Panel de inicio y navegación Material You Desktop.
- Almacenamiento SQLite local con las siete tablas funcionales del esquema Android Room v7.
- Gestión de clientes y productos (alta, edición y eliminación).
- Perfil de empresa con logotipo, firma y cuño mediante rutas de imagen y logotipo incrustado.
- Configuración de tema adaptativo/claro/oscuro, precisión de precios, color y formato de fecha PDF.
- Editor visual para arrastrar y redimensionar firma y cuño sobre una factura de ejemplo.
- Facturas y ofertas con líneas múltiples, cantidades, precios decimales, recargo por línea, observaciones y numeración independiente.
- Edición de borradores, duplicación y eliminación controlada.
- Conversión de oferta a factura conservando líneas y condiciones.
- Creación de grupos C3 y creación de facturas/ofertas asociadas.
- Generación, vista previa mediante visor PDF e impresión desde el visor predeterminado.
- PDF combinado de facturas C3.
- Importación/exportación de respaldos SQLite con comprobación de integridad, tablas requeridas y copia de recuperación.
- Pruebas automáticas de reglas monetarias, Room identity hash, integridad, restauración válida y rechazo de respaldos corruptos en CI.

## Datos y compatibilidad Android
La base de datos de Windows usa el mismo nombre facturas-rapidas.db, versión funcional 7 y columnas de las entidades Android. Los importadores preservan el archivo SQLite completo, incluidas tablas internas que no se reconstruyen.

Windows y Android intercambian el mismo archivo SQLite .db. Windows escribe la tabla room_master_table con el identity hash del esquema Room v7 de la versión Android y respeta el user_version y los defaults de migración. Android y Windows verifican integrity_check, tablas obligatorias, versión e identity hash antes de restaurar. La prueba física de ida y vuelta sigue siendo obligatoria antes de usar respaldos de producción.

## Windows 7
.NET Framework 4.8 requiere Windows 7 SP1 y las actualizaciones de soporte correspondientes. La compilación CI en Windows Server 2022 valida el objetivo x86, pero no sustituye la instalación y ejecución en el equipo Windows 7 SP1 real. Windows 7 está fuera de soporte de seguridad; se recomienda mantener este equipo offline.

## Comprobaciones
El workflow Validación Windows x86 restaura NuGet, compila Release x86, ejecuta --self-test y publica el paquete portable como artefacto. La versión no se considera validada físicamente hasta probarla en Windows 7 SP1 x86.

## Próximos criterios de prueba manual
1. Crear cliente y producto; cerrar y abrir; confirmar persistencia.
2. Crear factura con varias líneas y recargos distintos; comparar importes con Android.
3. Crear oferta, duplicarla y convertirla; verificar numeración y líneas.
4. Crear C3 y añadir documentos; verificar asociación.
5. Exportar PDF y comprobar contenido, paginación y legibilidad.
6. Importar copia Android de prueba y verificar todas las tablas y registros.
7. Exportar Windows y validar ida y vuelta Android cuando se haya fijado el identity hash Room.
8. Restaurar una copia dañada y confirmar que la base activa anterior permanece intacta.
