package com.empa.facturasrapidas.data.local

import android.content.Context
import android.net.Uri
import android.util.Xml
import org.xmlpull.v1.XmlPullParser
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.zip.ZipInputStream

data class ImportedC3Invoice(
    val c3Number: String,
    val issueDate: String,
    val clientName: String,
    val accountCode: String,
    val productName: String,
    val productCode: String,
    val unit: String,
    val quantity: String,
    val unitPrice: String,
    val warehouse: String,
    val comment: String,
    val surchargePercent: String
)

/**
 * Lee libros XLSX C3 exportados por Versat. Cada hoja de factura representa
 * una factura/bodega independiente, como en los archivos C3 de EMPA.
 */
object C3XlsxImporter {
    fun read(context: Context, uri: Uri): List<ImportedC3Invoice> {
        val entries = linkedMapOf<String, ByteArray>()
        context.contentResolver.openInputStream(uri)?.use { input ->
            ZipInputStream(input).use { zip ->
                while (true) {
                    val entry = zip.nextEntry ?: break
                    if (!entry.isDirectory) entries[entry.name] = zip.readBytes()
                    zip.closeEntry()
                }
            }
        } ?: throw IllegalArgumentException("No se pudo abrir el archivo C3.")
        val shared = entries["xl/sharedStrings.xml"]?.let(::readSharedStrings).orEmpty()
        val sheets = entries.keys.filter { it.matches(Regex("xl/worksheets/sheet\\d+\\.xml")) }
            .sortedBy { it.substringAfter("sheet").substringBefore(".").toIntOrNull() ?: Int.MAX_VALUE }
        require(sheets.isNotEmpty()) { "El archivo no contiene hojas de facturas." }
        val imported = sheets.mapNotNull { path ->
            val cells = readSheet(entries.getValue(path), shared)
            val fields = linkedMapOf<String, String>()
            val threeColumnLayout = cells["B1"].equals("Campo", ignoreCase = true) && cells["C1"].equals("Valor", ignoreCase = true)
            val rowNumbers = cells.keys.mapNotNull { Regex("\\d+").find(it)?.value?.toIntOrNull() }.distinct()
            rowNumbers.forEach { row ->
                val keyCell = if (threeColumnLayout) "B$row" else "A$row"
                val valueCell = if (threeColumnLayout) "C$row" else "B$row"
                val key = cells[keyCell].orEmpty().trim().trimEnd(':').uppercase(Locale.ROOT)
                val value = cells[valueCell].orEmpty().trim()
                if (key.isNotBlank() && value.isNotBlank()) fields[key] = value
            }
            val product = fields["PRODUCTO"].orEmpty()
            if (product.isBlank()) return@mapNotNull null
            val surcharge = fields.entries.firstOrNull { it.key.startsWith("RECARGO") }?.let { (label, value) ->
                val labelPercent = Regex("RECARGO\\s*([0-9]+(?:[.,][0-9]+)?)\\s*%").find(label)?.groupValues?.get(1)
                labelPercent ?: value.replace("%", "").replace(',', '.').takeIf { it.toBigDecimalOrNull() != null } ?: "0"
            } ?: "0"
            val quantityEntry = fields.entries.firstOrNull { it.key.startsWith("CANTIDAD") }
            val inferredUnit = quantityEntry?.key?.substringAfter("(")?.substringBefore(")")?.takeIf { it.isNotBlank() }.orEmpty()
            val warehouse = listOf(fields["BODEGA"], fields["NOMBRE BODEGA"], fields["ZONA"]?.let { "Zona $it" }).filter { !it.isNullOrBlank() }.joinToString(" · ")
            val comment = listOf(fields["COMENTARIO"], fields["OBSERVACIÓN"], fields["OBSERVACION"]).filter { !it.isNullOrBlank() }.distinct().joinToString("\\n")
            ImportedC3Invoice(
                c3Number = fields["C3"].orEmpty().ifBlank { fields["FACTURA"].orEmpty() },
                issueDate = normalizeDate(fields["FECHA"].orEmpty()),
                clientName = fields["CLIENTE"].orEmpty(),
                accountCode = fields["CUENTA"].orEmpty(),
                productName = product,
                productCode = fields["CÓDIGO"] ?: fields["CODIGO"].orEmpty(),
                unit = fields["UM"].orEmpty().ifBlank { inferredUnit },
                quantity = quantityEntry?.value.orEmpty(),
                unitPrice = fields["PRECIO UNITARIO"] ?: fields["PRECIO"].orEmpty(),
                warehouse = warehouse,
                comment = comment,
                surchargePercent = surcharge
            )
        }
        require(imported.isNotEmpty()) { "No se encontraron hojas C3 con datos de productos." }
        return imported
    }

    private fun normalizeDate(value: String): String {
        if (value.isBlank()) return SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(java.util.Date())
        val formats = listOf("dd/MM/yyyy", "d/M/yyyy", "yyyy-MM-dd")
        formats.forEach { pattern ->
            runCatching {
                val parsed = SimpleDateFormat(pattern, Locale.ROOT).apply { isLenient = false }.parse(value)
                if (parsed != null) return SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(parsed)
            }
        }
        throw IllegalArgumentException("Fecha C3 no válida: $value")
    }

    private fun readSharedStrings(bytes: ByteArray): List<String> {
        val parser = Xml.newPullParser()
        parser.setInput(bytes.inputStream(), "UTF-8")
        val values = mutableListOf<String>()
        var inItem = false
        var current = StringBuilder()
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> if (parser.name == "si") { inItem = true; current = StringBuilder() }
                XmlPullParser.TEXT -> if (inItem) current.append(parser.text)
                XmlPullParser.END_TAG -> if (parser.name == "si") { values.add(current.toString()); inItem = false }
            }
            event = parser.next()
        }
        return values
    }

    private fun readSheet(bytes: ByteArray, shared: List<String>): Map<String, String> {
        val parser = Xml.newPullParser()
        parser.setInput(bytes.inputStream(), "UTF-8")
        val cells = linkedMapOf<String, String>()
        var reference = ""
        var type = ""
        var value = StringBuilder()
        var inCell = false
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> when (parser.name) {
                    "c" -> {
                        inCell = true
                        reference = parser.getAttributeValue(null, "r").orEmpty()
                        type = parser.getAttributeValue(null, "t").orEmpty()
                        value = StringBuilder()
                    }
                    "v", "t" -> if (inCell) { /* text captured below */ }
                }
                XmlPullParser.TEXT -> if (inCell) value.append(parser.text)
                XmlPullParser.END_TAG -> if (parser.name == "c" && inCell) {
                    val raw = value.toString()
                    cells[reference] = if (type == "s") shared.getOrNull(raw.toIntOrNull() ?: -1).orEmpty() else raw
                    inCell = false
                }
            }
            event = parser.next()
        }
        return cells
    }
}
