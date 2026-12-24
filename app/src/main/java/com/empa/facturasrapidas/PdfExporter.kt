package com.empa.facturasrapidas

import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.print.PageRange
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.empa.facturasrapidas.R
import com.empa.facturasrapidas.data.local.ClientEntity
import com.empa.facturasrapidas.data.local.CompanyProfileEntity
import com.empa.facturasrapidas.data.local.DocumentDetails
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.math.BigDecimal
import java.math.RoundingMode
import java.util.Locale

object PdfExporter {
    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val LEFT = 34f
    private const val RIGHT = 561f

    fun create(context: Context, details: DocumentDetails, company: CompanyProfileEntity?, client: ClientEntity?, fontColor: String = "negro", dateFormat: String = "dd/MM/yyyy"): File {
        val invoice = details.invoice
        val offer = details.offer
        val isOffer = offer != null
        val number = invoice?.number ?: offer?.number.orEmpty()
        val file = File(context.cacheDir, "documentos").apply { mkdirs() }
            .let { File(it, "${number.replace(Regex("[^A-Za-z0-9_-]"), "_")}.pdf") }
        val document = PdfDocument()
        val selectedTextColor = when (fontColor.lowercase(Locale.ROOT)) { "azul" -> android.graphics.Color.rgb(20, 55, 145); "rojo" -> android.graphics.Color.rgb(170, 25, 35); else -> android.graphics.Color.BLACK }
        val sansTypeface = ResourcesCompat.getFont(context, R.font.ibm_plex_sans_regular) ?: Typeface.DEFAULT
        val semiboldTypeface = ResourcesCompat.getFont(context, R.font.ibm_plex_sans_semibold)
            ?: Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        val monoTypeface = ResourcesCompat.getFont(context, R.font.ibm_plex_mono_regular)
            ?: Typeface.MONOSPACE
        val normal = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = selectedTextColor
            textSize = 8.5f
            typeface = sansTypeface
        }
        val bold = Paint(normal).apply { typeface = semiboldTypeface }
        val small = Paint(normal).apply { textSize = 7.5f }
        val mono = Paint(small).apply { typeface = monoTypeface }
        val title = Paint(bold).apply { textSize = 17f }
        var pageNumber = 0
        var page: PdfDocument.Page? = null
        var canvas: android.graphics.Canvas? = null
        var y = 0f

        fun text(value: String, x: Float, baseline: Float, paint: Paint = normal) {
            canvas?.drawText(value, x, baseline, paint)
        }
        fun wrappedText(value: String, x: Float, baseline: Float, width: Float, paint: Paint = normal): Int {
            val parts = wrapPdfText(value, width) { candidate -> paint.measureText(candidate) }
            parts.forEachIndexed { index, part -> canvas?.drawText(part, x, baseline + index * 11f, paint) }
            return parts.size
        }
        fun line(yLine: Float) { canvas?.drawLine(LEFT, yLine, RIGHT, yLine, normal) }
        fun startPage() {
            pageNumber++
            page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
            canvas = page!!.canvas
            y = 30f
            val logo = company?.logoUri
            val logoBitmap = company?.logoBytes?.let { bytes ->
                runCatching { BitmapFactory.decodeByteArray(bytes, 0, bytes.size) }.getOrNull()
            } ?: if (logo != null) runCatching {
                context.contentResolver.openInputStream(Uri.parse(logo))?.use { BitmapFactory.decodeStream(it) }
            }.getOrNull() else null
            logoBitmap?.let { bitmap ->
                canvas!!.drawBitmap(bitmap, null, Rect(475, 22, 555, 82), normal)
                bitmap.recycle()
            }
            text("Organismo: ${company?.ministry?.ifBlank { "MINCIN" } ?: "MINCIN"}", LEFT, y, bold); y += 13f
            val companyLine = listOf(company?.companyCode, company?.legalName).filter { !it.isNullOrBlank() }.joinToString("  ")
            if (companyLine.isNotBlank()) y += wrappedText("Empresa: $companyLine", LEFT, y, 420f, bold) * 13f
            if (!company?.unitName.isNullOrBlank()) y += wrappedText(company!!.unitName, LEFT, y, 420f, bold) * 12f
            if (!company?.address.isNullOrBlank()) { y += wrappedText("Dirección: ${company!!.address}", LEFT, y, 420f, small) * 12f }
            y += 4f
            line(y); y += 23f
            text(if (isOffer) "OFERTA" else "FACTURA", 395f, y, title)
            text("Número: $number", 395f, y + 17f, mono)
            text("Fecha emisión: ${formatDate(invoice?.issueDate ?: offer?.issueDate.orEmpty(), dateFormat)}", LEFT, y, bold)
            y += 30f
            text("NIT: ${company?.nit.orEmpty()}    Contrato: ${invoice?.contract ?: offer?.contract.orEmpty()}", LEFT, y, normal); y += 15f
            y += wrappedText("Código cliente: —    Cliente: ${client?.name ?: "VENTA SIN CLIENTE"}", LEFT, y, 520f, bold) * 13f
            if (!client?.address.isNullOrBlank()) y += wrappedText("Dirección: ${client?.address.orEmpty()}", LEFT, y, 520f, small) * 12f
            y += wrappedText("NIT: ${client?.taxCode.orEmpty()}    Número Ins. RCC: ${client?.registrationNumber.orEmpty()}", LEFT, y, 520f, small) * 12f
            if (!client?.bankAccount.isNullOrBlank()) y += wrappedText("Cuenta bancaria: ${client?.bankAccount.orEmpty()}", LEFT, y, 520f, small) * 12f
            y += wrappedText("Forma de Pago: ${invoice?.paymentMethod?.ifBlank { client?.paymentMethod.orEmpty() } ?: client?.paymentMethod.orEmpty()}    Operación: ${invoice?.operation?.ifBlank { client?.operation.orEmpty() } ?: client?.operation.orEmpty()}", LEFT, y, 520f, normal) * 15f
            line(y); y += 16f
            text("Código", LEFT, y, small)
            text("Descripción", 88f, y, small)
            text("UM", 270f, y, small)
            text("Cant.", 302f, y, small)
            text("Precio", 342f, y, small)
            text("Rec.%", 405f, y, small)
            text("Recargo", 447f, y, small)
            text("Total", 510f, y, small)
            y += 8f; line(y); y += 14f
        }
        fun finishPage() { page?.let { document.finishPage(it) }; page = null; canvas = null }
        fun nextPage() { finishPage(); startPage() }
        fun nextTextPage(section: String) {
            finishPage()
            pageNumber++
            page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
            canvas = page!!.canvas
            y = 38f
            text("$number (continuación) — $section", LEFT, y, bold)
            y += 24f
        }

        startPage()
        details.lines.forEach { item ->
            val wrapped = wrapPdfText(item.description, 175f) { candidate -> small.measureText(candidate) }
            wrapped.forEachIndexed { index, part ->
                if (y + 11f > 690f) nextPage()
                text(if (index == 0) item.productCode else "", LEFT, y, mono)
                text(part, 88f, y, small)
                if (index == 0) {
                    val lineBase = item.lineTotal.toBigDecimalOrNull() ?: BigDecimal.ZERO
                    val lineSurcharge = item.surchargeAmount.toBigDecimalOrNull() ?: BigDecimal.ZERO
                    val lineFinal = lineBase.add(lineSurcharge)
                    text(item.unit, 270f, y, small)
                    text(item.quantity, 302f, y, mono)
                    text(item.unitPrice, 342f, y, mono)
                    text(item.surchargePercent, 405f, y, mono)
                    text(money(item.surchargeAmount), 447f, y, mono)
                    text(money(lineFinal.toPlainString()), 510f, y, mono)
                }
                y += 11f
            }
            y += 4f
        }
        if (y + 100f > 700f) nextTextPage("Totales")
        y += 8f; line(y); y += 17f
        val calculatedSubtotal = details.lines.sumOf { it.lineTotal.toBigDecimal() }
        val calculatedSurcharge = details.lines.sumOf { it.surchargeAmount.toBigDecimal() }
        val subtotalAmount = resolvePdfAmount(invoice?.subtotal ?: offer?.subtotal, calculatedSubtotal)
        val surchargeAmount = resolvePdfAmount(invoice?.surchargeTotal ?: offer?.surchargeTotal, calculatedSurcharge)
        val totalAmount = resolvePdfAmount(invoice?.total ?: offer?.total, subtotalAmount.add(surchargeAmount))
        val subtotal = subtotalAmount.toPlainString()
        val surcharge = surchargeAmount.toPlainString()
        val total = totalAmount.toPlainString()
        text("Subtotal productos", 390f, y, normal); text(money(subtotal), 500f, y, mono); y += 14f
        text("Subtotal", 390f, y, normal); text(money(subtotal), 500f, y, normal); y += 14f
        text("Rec./Desc.", 390f, y, normal); text(money(surcharge), 500f, y, mono); y += 17f
        text("Total Factura CUP", 390f, y, bold); text(money(total), 500f, y, mono); y += 22f
        val words = SpanishAmountWords.cup(total)
        y += wrappedText("Total en CUP: $words", LEFT, y, 520f, bold) * 13f + 9f
        val bank = listOf(company?.bankPayee, company?.bankAccount?.let { "Cuenta: $it" }, company?.bankBranch?.let { "Sucursal: $it" })
            .filter { !it.isNullOrBlank() }.joinToString("  ")
        if (bank.isNotBlank()) { y += wrappedText("Páguese CUP a $bank", LEFT, y, 520f, small) * 12f + 8f }
        val notes = invoice?.notes ?: offer?.notes.orEmpty()
        if (notes.isNotBlank()) {
            text("Comentario / Observaciones:", LEFT, y, bold); y += 12f
            notes.replace("\r", "").split('\n').forEach { paragraph ->
                val parts = wrapPdfText(paragraph, 520f) { candidate -> small.measureText(candidate) }
                parts.forEach { part ->
                    if (y + 11f > 700f) nextTextPage("Observaciones")
                    text(part, LEFT, y, small); y += 11f
                }
            }
            y += 8f
        }
        if (y + 125f > 700f) nextTextPage("Firmas")
        text("Realizada por: ${company?.preparedBy.orEmpty()}", LEFT, y, bold)
        text("Transportado por:", 225f, y, bold)
        text("Contabilizada por:", 410f, y, bold); y += 13f
        text(company?.preparedByRole.orEmpty(), LEFT, y, small)
        text("________________________", 225f, y, small)
        text("________________________", 410f, y, small); y += 23f
        text("Firma: __________________  Fecha: __________", LEFT, y, small)
        text("CH: __________  Lic: __________", 225f, y, small)
        text("Firma: __________  Fecha: ______", 410f, y, small); y += 35f
        text("Recibido por: __________________________", LEFT, y, bold)
        text("Entregada por: __________________________", 310f, y, bold); y += 17f
        text("Nombre: _______________________________", LEFT, y, small)
        text("Nombre: _______________________________", 310f, y, small); y += 15f
        text("Cargo: ______________  CI: _____________", LEFT, y, small)
        text("Firma: ______________  Fecha: __________", 310f, y, small); y += 15f
        text("Firma: ______________  Fecha: __________", LEFT, y, small)
        fun drawProfileImage(uriText: String?, bounds: Rect) {
            if (uriText.isNullOrBlank()) return
            runCatching {
                if (uriText.startsWith("data:image/", ignoreCase = true)) {
                    val encoded = uriText.substringAfter(',', "")
                    val bytes = android.util.Base64.decode(encoded, android.util.Base64.DEFAULT)
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                } else {
                    context.contentResolver.openInputStream(Uri.parse(uriText))?.use { BitmapFactory.decodeStream(it) }
                }
            }.getOrNull()?.let { bitmap ->
                canvas?.drawBitmap(bitmap, null, bounds, normal)
                bitmap.recycle()
            }
        }
        val layout = context.getSharedPreferences("pdf_layout_preferences", Context.MODE_PRIVATE)
        fun bounds(prefix: String, defaultX: Int, defaultY: Int, defaultWidth: Int, defaultHeight: Int): Rect {
            val x = layout.getInt("${prefix}_x", defaultX).coerceIn(0, PAGE_WIDTH - 20)
            val yPos = layout.getInt("${prefix}_y", defaultY).coerceIn(0, PAGE_HEIGHT - 20)
            val width = layout.getInt("${prefix}_width", defaultWidth).coerceIn(20, PAGE_WIDTH - x)
            val height = layout.getInt("${prefix}_height", defaultHeight).coerceIn(20, PAGE_HEIGHT - yPos)
            return Rect(x, yPos, x + width, yPos + height)
        }
        drawProfileImage(company?.signatureUri, bounds("signature", 45, 735, 110, 45))
        drawProfileImage(company?.stampUri, bounds("stamp", 170, 720, 75, 75))
        company?.footer?.takeIf { it.isNotBlank() }?.let { wrappedText(it, LEFT, 820f, 520f, small) }
        finishPage()
        FileOutputStream(file).use { document.writeTo(it) }
        document.close()
        return file
    }

    fun createC3(
        context: Context,
        batchNumber: String,
        documents: List<DocumentDetails>,
        company: CompanyProfileEntity?,
        client: ClientEntity?,
        fontColor: String = "negro",
        dateFormat: String = "dd/MM/yyyy"
    ): File {
        require(documents.isNotEmpty()) { "Este C3 todavía no contiene facturas." }
        val output = File(context.cacheDir, "documentos").apply { mkdirs() }
            .let { File(it, "${batchNumber.replace(Regex("[^A-Za-z0-9_-]"), "_")}.pdf") }
        val combined = PdfDocument()
        var outputPageNumber = 0
        try {
            documents.forEach { details ->
                require(details.invoice != null) { "El C3 solo puede contener facturas." }
                val source = create(context, details, company, client, fontColor, dateFormat)
                ParcelFileDescriptor.open(source, ParcelFileDescriptor.MODE_READ_ONLY).use { descriptor ->
                    PdfRenderer(descriptor).use { renderer ->
                        for (pageIndex in 0 until renderer.pageCount) {
                            renderer.openPage(pageIndex).use { sourcePage ->
                                val bitmap = android.graphics.Bitmap.createBitmap(
                                    PAGE_WIDTH * 2,
                                    PAGE_HEIGHT * 2,
                                    android.graphics.Bitmap.Config.ARGB_8888
                                )
                                try {
                                    sourcePage.render(
                                        bitmap,
                                        null,
                                        null,
                                        PdfRenderer.Page.RENDER_MODE_FOR_PRINT
                                    )
                                    outputPageNumber++
                                    val pageInfo = PdfDocument.PageInfo.Builder(
                                        PAGE_WIDTH,
                                        PAGE_HEIGHT,
                                        outputPageNumber
                                    ).create()
                                    val outputPage = combined.startPage(pageInfo)
                                    outputPage.canvas.drawBitmap(
                                        bitmap,
                                        null,
                                        Rect(0, 0, PAGE_WIDTH, PAGE_HEIGHT),
                                        Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
                                    )
                                    combined.finishPage(outputPage)
                                } finally {
                                    bitmap.recycle()
                                }
                            }
                        }
                    }
                }
            }
            FileOutputStream(output).use { combined.writeTo(it) }
            return output
        } catch (error: Exception) {
            output.delete()
            throw error
        } finally {
            combined.close()
        }
    }

    private fun formatDate(value: String, pattern: String): String {
        return runCatching {
            val parsed = java.text.SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).parse(value) ?: return value
            java.text.SimpleDateFormat(pattern, Locale("es")).format(parsed)
        }.getOrDefault(value)
    }

    internal fun resolvePdfAmount(storedValue: String?, calculated: BigDecimal): BigDecimal =
        storedValue?.toBigDecimalOrNull() ?: calculated

    private fun money(value: String): String = runCatching {
        val amount = BigDecimal(value)
        amount.setScale(2, RoundingMode.HALF_UP).toPlainString()
    }.getOrDefault("0.00")

    private fun uri(context: Context, file: File) =
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)

    fun preview(context: Context, file: File) {
        val intent = Intent(Intent.ACTION_VIEW).setDataAndType(uri(context, file), "application/pdf")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        context.startActivity(Intent.createChooser(intent, "Vista previa de factura PDF").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    fun share(context: Context, file: File) {
        val intent = Intent(Intent.ACTION_SEND).setType("application/pdf")
            .putExtra(Intent.EXTRA_STREAM, uri(context, file))
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        context.startActivity(Intent.createChooser(intent, "Compartir factura PDF").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    fun print(context: Context, file: File) {
        val manager = context.getSystemService(Context.PRINT_SERVICE) as PrintManager
        manager.print(file.nameWithoutExtension, object : PrintDocumentAdapter() {
            override fun onLayout(oldAttributes: PrintAttributes?, newAttributes: PrintAttributes?, cancellationSignal: android.os.CancellationSignal?, callback: LayoutResultCallback, extras: android.os.Bundle?) {
                if (cancellationSignal?.isCanceled == true) { callback.onLayoutCancelled(); return }
                callback.onLayoutFinished(PrintDocumentInfo.Builder(file.name).setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT).setPageCount(PrintDocumentInfo.PAGE_COUNT_UNKNOWN).build(), true)
            }
            override fun onWrite(pages: Array<out PageRange>?, destination: ParcelFileDescriptor, cancellationSignal: android.os.CancellationSignal?, callback: WriteResultCallback) {
                try {
                    FileInputStream(file).use { input -> FileOutputStream(destination.fileDescriptor).use { output -> input.copyTo(output) } }
                    callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (error: Exception) { callback.onWriteFailed(error.message) }
            }
        }, PrintAttributes.Builder().setMediaSize(PrintAttributes.MediaSize.ISO_A4).setResolution(PrintAttributes.Resolution("pdf", "PDF", 300, 300)).setMinMargins(PrintAttributes.Margins.NO_MARGINS).build())
    }
}

internal fun wrapPdfText(value: String, maxWidth: Float, measureText: (String) -> Float): List<String> {
    if (maxWidth <= 0f) return listOf(value)
    val result = mutableListOf<String>()
    value.replace("\r", "").split('\n').forEach { paragraph ->
        if (paragraph.isEmpty()) result.add("")
        else {
            var line = ""
            paragraph.split(Regex("\\s+")).filter { it.isNotEmpty() }.forEach { word ->
                val candidate = if (line.isEmpty()) word else "$line $word"
                if (measureText(candidate) <= maxWidth) line = candidate
                else {
                    if (line.isNotEmpty()) { result.add(line); line = "" }
                    var remaining = word
                    while (remaining.isNotEmpty() && measureText(remaining) > maxWidth) {
                        var cut = 1
                        while (cut < remaining.length && measureText(remaining.substring(0, cut + 1)) <= maxWidth) cut++
                        result.add(remaining.substring(0, cut))
                        remaining = remaining.substring(cut)
                    }
                    line = remaining
                }
            }
            if (line.isNotEmpty()) result.add(line)
        }
    }
    return result.ifEmpty { listOf("") }
}

private object SpanishAmountWords {
    private val units = listOf("CERO","UNO","DOS","TRES","CUATRO","CINCO","SEIS","SIETE","OCHO","NUEVE","DIEZ","ONCE","DOCE","TRECE","CATORCE","QUINCE","DIECISÉIS","DIECISIETE","DIECIOCHO","DIECINUEVE","VEINTE","VEINTIUNO","VEINTIDÓS","VEINTITRÉS","VEINTICUATRO","VEINTICINCO","VEINTISÉIS","VEINTISIETE","VEINTIOCHO","VEINTINUEVE")
    private val tens = listOf("","","VEINTE","TREINTA","CUARENTA","CINCUENTA","SESENTA","SETENTA","OCHENTA","NOVENTA")
    private val hundreds = listOf("","CIENTO","DOSCIENTOS","TRESCIENTOS","CUATROCIENTOS","QUINIENTOS","SEISCIENTOS","SETECIENTOS","OCHOCIENTOS","NOVECIENTOS")

    fun cup(value: String): String {
        val amount = BigDecimal(value).setScale(2, RoundingMode.HALF_UP)
        val integer = amount.toLong()
        val cents = amount.remainder(BigDecimal.ONE).movePointRight(2).abs().toInt()
        return "${words(integer)} PESOS CON ${cents.toString().padStart(2, '0')}/100"
    }

    private fun words(number: Long): String {
        if (number < 0) return "MENOS " + words(-number)
        if (number < 30) return units[number.toInt()]
        if (number < 100) {
            val t = (number / 10).toInt()
            val u = (number % 10).toInt()
            return if (u == 0) tens[t] else "${tens[t]} Y ${units[u]}"
        }
        if (number == 100L) return "CIEN"
        if (number < 1000) {
            val h = (number / 100).toInt()
            val rest = number % 100
            return listOf(hundreds[h], if (rest > 0) words(rest) else "").filter { it.isNotBlank() }.joinToString(" ")
        }
        if (number < 1_000_000) {
            val thousands = number / 1000
            val rest = number % 1000
            val head = if (thousands == 1L) "MIL" else "${words(thousands)} MIL"
            return listOf(head, if (rest > 0) words(rest) else "").filter { it.isNotBlank() }.joinToString(" ")
        }
        val millions = number / 1_000_000
        val rest = number % 1_000_000
        val head = if (millions == 1L) "UN MILLÓN" else "${words(millions)} MILLONES"
        return listOf(head, if (rest > 0) words(rest) else "").filter { it.isNotBlank() }.joinToString(" ")
    }
}
