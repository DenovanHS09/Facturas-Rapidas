# Facturas Rápidas

Aplicación Android ligera para agilizar el trabajo diario de facturación de la EMPA. El proyecto se limita a **facturas, ofertas, clientes, productos y datos de la empresa**.

## Objetivos

- Crear y consultar facturas.
- Preparar ofertas y convertirlas posteriormente en facturas.
- Mantener un catálogo reutilizable de clientes y productos.
- Configurar los datos institucionales y el logotipo de la empresa.
- Generar documentos PDF listos para imprimir o compartir.
- Trabajar sin conexión y conservar los datos localmente.

## Tecnología

- Kotlin y Jetpack Compose (interfaz Android).
- Room sobre SQLite (persistencia local).
- Material 3.
- Gradle y GitHub Actions para validación continua.

La arquitectura separa presentación, datos y dominio para facilitar pruebas y mantenimiento. No depende de ContaMovil ni pretende convertirse en un sistema contable general.

## Estado

Etapa inicial: estructura Android y cimientos técnicos. Las operaciones completas de facturación, conversión de ofertas y exportación PDF se implementarán en los siguientes bloques.

## Compilar

Se requiere JDK 17 y Android SDK con API 35. Con Gradle 8.9 instalado:

```bash
gradle :app:assembleDebug
gradle :app:testDebugUnitTest
```

## Alcance funcional previsto

1. Perfil de empresa.
2. Clientes y catálogo de productos.
3. Ofertas: creación, edición, consulta y conversión.
4. Facturas: creación, edición, consulta y numeración.
5. PDF: plantilla institucional, vista previa, impresión y compartir.

Los manuales de Versat Facturación servirán como referencia funcional cuando estén disponibles; no se copiará código propietario.
