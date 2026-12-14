package com.empa.facturasrapidas

import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PageRange
import android.print.PrintManager
import androidx.core.content.FileProvider
import com.empa.facturasrapidas.data.local.ClientEntity
import com.empa.facturasrapidas.data.local.CompanyProfileEntity
import com.empa.facturasrapidas.data.local.DocumentDetails
import java.io.File
import java.io.FileOutputStream
import java.io.FileInputStream
import java.io.FileOutputStream as StreamOutput
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object PdfExporter {
    fun create(context: Context, details: DocumentDetails, company: CompanyProfileEntity?, client: ClientEntity?): File {
        val invoice = details.invoice
        val offer = details.offer
        val number = invoice?.number ?: offer?.number.orEmpty()
        val isOffer = offer != null
        val file = File(context.cacheDir, "documentos").apply { mkdirs() }
            .let { File(it, "${number.replace(Regex("[^A-Za-z0-9_-]"), "_")}.pdf") }
        val document = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        val left = 42f
        val right = 553f
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.BLACK; textSize = 10f }
        val bold = Paint(paint).apply { typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD) }
        val title = Paint(bold).apply { textSize = 20f }
        val muted = Paint(paint).apply { color = android.graphics.Color.DKGRAY; textSize = 9f }
        var pageNumber = 0
        var page: PdfDocument.Page? = null
        var canvas: android.graphics.Canvas? = null
        var y = 0f
        fun startPage() {
            pageNumber++
            page = document.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
            canvas = page!!.canvas
            y = 46f
            if (pageNumber == 1) {
                company?.logoUri?.let { uriText ->
                    runCatching {
                        context.contentResolver.openInputStream(Uri.parse(uriText))?.use { BitmapFactory.decodeStream(it) }
                    }.getOrNull()?.let { bitmap ->
                        val dest = Rect(470, 38, 550, 105)
                        canvas!!.drawBitmap(bitmap, null, dest, paint)
                        bitmap.recycle()
                    }
                }
                val companyName = company?.legalName?.takeIf { it.isNotBlank() } ?: "Datos de la empresa no configurados"
                canvas!!.drawText(companyName.take(75), left, y, bold); y += 16f
                company?.ministry?.takeIf { it.isNotBlank() }?.let { canvas!!.drawText(it.take(85), left, y, muted); y += 13f }
                company?.address?.takeIf { it.isNotBlank() }?.let { canvas!!.drawText(it.take(90), left, y, muted); y += 13f }
                val contact = listOfNotNull(company?.phone?.takeIf { it.isNotBlank() }, company?.email?.takeIf { it.isNotBlank() }).joinToString(" · ")
                if (contact.isNotBlank()) { canvas!!.drawText(contact.take(95), left, y, muted); y += 18f }
                canvas!!.drawLine(left, y, right, y, paint); y += 28f
                canvas!!.drawText(if (isOffer) "OFERTA" else "FACTURA", left, y, title)
                canvas!!.drawText(number, 390f, y, bold); y += 25f
                canvas!!.drawText("Fecha de emisión: ${invoice?.issueDate ?: offer?.issueDate.orEmpty()}", left, y, paint); y += 17f
                val due = invoice?.dueDate?.takeIf { it.isNotBlank() } ?: offer?.validUntil?.takeIf { it.isNotBlank() }
                due?.let { canvas!!.drawText(if (isOffer) "Válida hasta: $it" else "Vencimiento: $it", left, y, paint); y += 17f }
                canvas!!.drawText("CLIENTE", left, y, bold); y += 16f
                canvas!!.drawText((client?.name ?: "No asignado").take(90), left, y, paint); y += 14f
                client?.taxCode?.takeIf { it.isNotBlank() }?.let { canvas!!.drawText("Identificación: $it".take(90), left, y, muted); y += 13f }
                client?.address?.takeIf { it.isNotBlank() }?.let { canvas!!.drawText(it.take(90), left, y, muted); y += 13f }
                y += 12f
                canvas!!.drawLine(left, y, right, y, paint); y += 19f
                canvas!!.drawText("CONCEPTO", left, y, bold)
                canvas!!.drawText("CANT.", 350f, y, bold)
                canvas!!.drawText("PRECIO", 410f, y, bold)
                canvas!!.drawText("IMPORTE", 490f, y, bold)
                y += 10f
                canvas!!.drawLine(left, y, right, y, paint); y += 18f
            }
        }
        fun finishPage() { page?.let { document.finishPage(it) }; page = null; canvas = null }
        startPage()
        details.lines.forEach { line ->
            if (y > 755f) { finishPage(); startPage() }
            val desc = line.description
            val chunks = desc.chunked(58).ifEmpty { listOf("") }
            chunks.forEachIndexed { index, chunk ->
                if (y > 755f) { finishPage(); startPage() }
                canvas!!.drawText(chunk, left, y, paint)
                if (index == 0) {
                    canvas!!.drawText(line.quantity.take(10), 350f, y, paint)
                    canvas!!.drawText(line.unitPrice.take(12), 410f, y, paint)
                    canvas!!.drawText(line.lineTotal.take(12), 490f, y, paint)
                }
                y += 14f
            }
            y += 5f
        }
        if (y > 700f) { finishPage(); startPage() }
        y += 18f
        canvas!!.drawLine(left, y, right, y, paint); y += 24f
        canvas!!.drawText("TOTAL", 410f, y, bold)
        canvas!!.drawText(invoice?.total ?: offer?.total.orEmpty(), 490f, y, bold)
        y += 28f
        val terms = invoice?.paymentTerms ?: offer?.paymentTerms.orEmpty()
        if (terms.isNotBlank()) { canvas!!.drawText("Condiciones: ${terms.take(100)}", left, y, paint); y += 18f }
        val notes = invoice?.notes ?: offer?.notes.orEmpty()
        if (notes.isNotBlank()) {
            canvas!!.drawText("Observaciones:", left, y, bold); y += 15f
            notes.chunked(85).forEach { chunk ->
                if (y > 770f) { finishPage(); startPage() }
                canvas!!.drawText(chunk, left, y, paint); y += 14f
            }
        }
        company?.footer?.takeIf { it.isNotBlank() }?.let {
            if (y > 770f) { finishPage(); startPage() }
            y += 18f
            it.chunked(90).forEach { chunk ->
                if (y > 780f) { finishPage(); startPage() }
                canvas!!.drawText(chunk, left, y, muted); y += 13f
            }
        }
        finishPage()
        FileOutputStream(file).use { document.writeTo(it) }
        document.close()
        return file
    }

    private fun uri(context: Context, file: File) =
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)

    fun preview(context: Context, file: File) {
        val intent = Intent(Intent.ACTION_VIEW).setDataAndType(uri(context, file), "application/pdf")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        context.startActivity(Intent.createChooser(intent, "Vista previa del documento PDF").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    fun share(context: Context, file: File) {
        val intent = Intent(Intent.ACTION_SEND).setType("application/pdf")
            .putExtra(Intent.EXTRA_STREAM, uri(context, file))
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        context.startActivity(Intent.createChooser(intent, "Compartir documento PDF").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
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
