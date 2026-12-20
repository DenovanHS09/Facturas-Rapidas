# Versión Windows — plan de implementación

## Objetivo y alcance

Crear una aplicación de escritorio independiente para Facturas Rápidas. La primera plataforma de validación será **Windows 7 SP1 de 32 bits**. También se preparará compatibilidad x64, sin retrasar la versión x86.

La aplicación funcionará localmente y sin conexión. No habrá sincronización por Wi-Fi ni dependencia de servicios en la nube en esta etapa.

## Decisiones técnicas

- C# con Windows Forms para maximizar compatibilidad con equipos antiguos.
- .NET Framework 4.8 como runtime de destino.
- Compilación inicial x86 (32 bits); x64 se habilitará después de validar la versión prioritaria.
- SQLite como almacenamiento local.
- Generación de PDF local.
- Intercambio de información con Android mediante archivos de respaldo.
- Solución Windows independiente dentro de `windows/`, sin alterar el proyecto Android.

## Alcance funcional previsto

1. Perfil de empresa.
2. Clientes y productos.
3. Facturas y ofertas, con numeración independiente.
4. Recargo configurable por línea y observaciones.
5. C3 y relación entre lotes y facturas.
6. Vista previa, exportación e impresión PDF.
7. Copia de seguridad y restauración verificadas.

## Intercambio A: respaldos

Cada dispositivo mantiene su propia base de datos. El usuario exporta un respaldo en un dispositivo y lo importa en el otro. No se abrirá una misma base SQLite desde dos dispositivos ni se hará sincronización automática.

### Formato común FRBK

Se propone un contenedor ZIP con extensión `.frbk`:

- `manifest.json`: formato, versión, fecha UTC, plataforma de origen, versión de la app, versión de esquema y algoritmo de checksum.
- `database.sqlite`: base SQLite completa y consistente.
- `checksums.sha256`: hash SHA-256 de cada archivo de datos incluido.

Reglas:

- El manifiesto identifica explícitamente el formato y su versión.
- La importación verifica estructura, hash, integridad SQLite y tablas requeridas antes de tocar la base activa.
- La restauración se prepara en un archivo temporal y se valida; solo entonces se sustituye la base activa.
- Se conserva una copia de recuperación hasta confirmar que la base restaurada abre correctamente.
- Una versión futura del esquema requiere migración explícita; no se aceptan versiones desconocidas ni se descartan columnas silenciosamente.
- Los respaldos SQLite sin contenedor FRBK creados por versiones Android anteriores se tratarán como formato legado y podrán importarse mediante una ruta de compatibilidad validada.

### Esquema Android conocido

La base Android actual usa Room, versión de esquema 7. Las tablas funcionales incluyen `clients`, `products`, `invoices`, `offers`, `document_lines`, `company_profile` y `c3_batches`. El respaldo actual copia el archivo SQLite directamente y la validación existente no exige todavía todas las tablas C3. Antes de activar FRBK en producción, Android y Windows deben compartir una lista versionada de tablas y reglas de compatibilidad.


### Contrato funcional del esquema Room v7

Columnas declaradas por las entidades Android actuales (los campos no marcados como opcionales son NOT NULL):

| Tabla | Columnas |
|---|---|
| `clients` | `id` (PK), `name`, `taxCode`, `address`, `phone`, `email`, `registrationNumber`, `bankAccount`, `paymentMethod`, `operation`, `contract`, `category` |
| `products` | `id` (PK), `code`, `name`, `unit`, `unitPrice`, `surchargePercent` |
| `invoices` | `id` (PK), `number`, `clientId` (nullable), `issueDate`, `status`, `subtotal`, `total`, `notes`, `dueDate`, `paymentTerms`, `surchargeTotal`, `paymentMethod`, `operation`, `contract`, `totalInWords`, `c3Reference`, `c3Id` (nullable) |
| `offers` | `id` (PK), `number`, `clientId` (nullable), `issueDate`, `validUntil`, `status`, `total`, `convertedInvoiceId` (nullable), `notes`, `paymentTerms`, `subtotal`, `surchargeTotal`, `paymentMethod`, `operation`, `contract`, `totalInWords`, `c3Id` (nullable) |
| `document_lines` | `id` (PK), `documentId`, `documentType`, `productId` (nullable), `description`, `quantity`, `unitPrice`, `lineTotal`, `productCode`, `unit`, `surchargePercent`, `surchargeAmount`, `warehouse` |
| `company_profile` | `id` (PK), `legalName`, `address`, `ministry`, `phone`, `email`, `footer`, `logoUri` (nullable), `logoBytes` (nullable BLOB), `organism`, `companyCode`, `unitName`, `nit`, `bankPayee`, `bankAccount`, `bankBranch`, `preparedBy`, `preparedByRole`, `signatureUri` (nullable), `stampUri` (nullable) |
| `c3_batches` | `id` (PK), `number`, `clientId`, `issueDate`, `name` |

Índices Room declarados:
- `document_lines(documentId, documentType)`.
- Índice único `c3_batches(number)`.

Los importes y cantidades se almacenan actualmente como texto decimal, no como REAL. El cliente Windows debe conservar esa representación o convertir con decimal exacto y serializar sin pérdida; no debe usar coma flotante binaria para cálculos monetarios. Los identificadores son texto salvo `company_profile.id`, que es entero.

La base real también contiene tablas internas de Room/SQLite. El importador debe preservar el archivo completo y no reconstruirlo solo a partir de las tablas funcionales. Las claves foráneas y relaciones deben verificarse contra el esquema SQLite generado y sus migraciones antes de definir el contrato definitivo de restauración.

## Etapas

- **Etapa 0 — Base Windows:** solución x86, arranque WinForms y compilación automatizada.
- **Etapa 1 — Contrato de datos:** documentar columnas, claves, índices, relaciones, tipos y reglas de migración del esquema compartido.
- **Etapa 2 — FRBK:** implementar exportación/importación y pruebas de integridad en Android y Windows, conservando importación de respaldos legados.
- **Etapa 3 — Núcleo Windows:** clientes, productos, empresa, cálculos y numeración.
- **Etapa 4 — Documentos:** facturas, ofertas, C3 y PDF.
- **Etapa 5 — Validación física:** instalación y pruebas en Windows 7 SP1 x86; luego Windows x64.

## Criterios de aceptación para la primera entrega Windows

- Instala y arranca en Windows 7 SP1 de 32 bits.
- No necesita Internet para crear o consultar documentos.
- Exporta e importa respaldos FRBK con validación SHA-256 e integridad SQLite.
- Puede importar respaldos SQLite legados de Android según las reglas documentadas.
- No sobrescribe la base actual si falla una validación o restauración.
- Los cálculos y numeración coinciden con Android para los mismos datos de prueba.

## Estado

La solución de escritorio inicial es solo una base de compilación y arranque. Todavía no es una versión funcional de facturación ni implementa SQLite o FRBK.
