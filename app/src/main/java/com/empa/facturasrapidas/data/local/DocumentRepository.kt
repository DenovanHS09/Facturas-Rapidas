package com.empa.facturasrapidas.data.local

import androidx.room.withTransaction
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

private fun currentDate(): String = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(Date())

data class DraftLine(
    val productId: String? = null,
    val description: String,
    val quantity: String,
    val unitPrice: String,
    val productCode: String = "",
    val unit: String = "",
    val surchargePercent: String = "-1",
    val warehouse: String = ""
)

data class DocumentDraft(
    val clientId: String?,
    val lines: List<DraftLine>,
    val issueDate: String = currentDate(),
    val dueDate: String = "",
    val validUntil: String = "",
    val notes: String = "",
    val paymentTerms: String = "",
    val paymentMethod: String = "",
    val operation: String = "",
    val contract: String = "",
    val c3Reference: String = ""
)

data class DocumentDetails(
    val id: String,
    val type: String,
    val invoice: InvoiceEntity? = null,
    val offer: OfferEntity? = null,
    val lines: List<DocumentLineEntity>
)

class DocumentRepository(private val db: AppDatabase) {
    private fun money(value: BigDecimal) = BillingRules.money(value)

    suspend fun createDocument(isOffer: Boolean, clientId: String?, description: String, quantityText: String, priceText: String, notes: String): String =
        saveDocument(isOffer, null, DocumentDraft(clientId, listOf(DraftLine(description = description, quantity = quantityText, unitPrice = priceText)), notes = notes))

    suspend fun saveDocument(isOffer: Boolean, documentId: String?, draft: DocumentDraft): String = db.withTransaction {
        require(draft.lines.isNotEmpty()) { "Agrega al menos un concepto" }
        require(draft.issueDate.matches(Regex("\\d{4}-\\d{2}-\\d{2}"))) { "Fecha de emisión no válida" }
        val existingInvoice = if (!isOffer && documentId != null) db.invoiceDao().findById(documentId) else null
        val existingOffer = if (isOffer && documentId != null) db.offerDao().findById(documentId) else null
        if (documentId != null) {
            require(if (isOffer) existingOffer != null else existingInvoice != null) { "El documento no existe" }
            require(existingOffer?.convertedInvoiceId == null) { "No se puede editar una oferta ya convertida" }
        }
        val id = documentId ?: UUID.randomUUID().toString()
        val type = if (isOffer) "OFERTA" else "FACTURA"
        val client = draft.clientId?.let { db.clientDao().findById(it) }
        val normalizedLines = draft.lines.map { line ->
            val quantity = line.quantity.trim().replace(',', '.').toBigDecimalOrNull()
                ?: throw IllegalArgumentException("Cantidad no válida")
            val price = line.unitPrice.trim().replace(',', '.').toBigDecimalOrNull()
                ?: throw IllegalArgumentException("Precio no válido")
            require(quantity > BigDecimal.ZERO) { "La cantidad debe ser mayor que cero" }
            require(price >= BigDecimal.ZERO) { "El precio no puede ser negativo" }
            require(line.description.isNotBlank()) { "La descripción es obligatoria" }
            val base = quantity.multiply(price).setScale(2, RoundingMode.HALF_UP)
            val product = line.productId?.let { db.productDao().findById(it) }
            val explicitPercent = line.surchargePercent.replace(',', '.').toBigDecimalOrNull()
            val percent = if (explicitPercent != null && explicitPercent >= BigDecimal.ZERO) explicitPercent
                else BillingRules.surchargePercent(client, product ?: ProductEntity(
                    id = "", code = line.productCode, name = line.description, unit = line.unit,
                    unitPrice = line.unitPrice, surchargePercent = "-1"
                ))
            val surcharge = base.multiply(percent).divide(BigDecimal("100"), 2, RoundingMode.HALF_UP)
            DocumentLineEntity(
                id = UUID.randomUUID().toString(), documentId = id, documentType = type,
                productId = line.productId, description = line.description.trim(),
                quantity = quantity.stripTrailingZeros().toPlainString(), unitPrice = money(price),
                lineTotal = money(base), productCode = line.productCode.ifBlank { product?.code.orEmpty() },
                unit = line.unit.ifBlank { product?.unit.orEmpty() }, surchargePercent = percent.stripTrailingZeros().toPlainString(),
                surchargeAmount = money(surcharge), warehouse = line.warehouse.trim()
            )
        }
        val amounts = BillingRules.amounts(normalizedLines)
        val number = existingInvoice?.number ?: existingOffer?.number ?: if (isOffer)
            "OF-" + (db.offerDao().count() + 1).toString().padStart(6, '0')
        else "FA-" + (db.invoiceDao().count() + 1).toString().padStart(6, '0')

        if (isOffer) {
            db.offerDao().save(OfferEntity(
                id = id, number = number, clientId = draft.clientId, issueDate = draft.issueDate,
                validUntil = draft.validUntil, status = existingOffer?.status ?: "BORRADOR",
                total = amounts.total.toPlainString(), convertedInvoiceId = existingOffer?.convertedInvoiceId,
                notes = draft.notes, paymentTerms = draft.paymentTerms, subtotal = amounts.subtotal.toPlainString(),
                surchargeTotal = amounts.surcharge.toPlainString(), paymentMethod = draft.paymentMethod,
                operation = draft.operation, contract = draft.contract
            ))
        } else {
            db.invoiceDao().save(InvoiceEntity(
                id = id, number = number, clientId = draft.clientId, issueDate = draft.issueDate,
                status = existingInvoice?.status ?: "BORRADOR", subtotal = amounts.subtotal.toPlainString(),
                total = amounts.total.toPlainString(), notes = draft.notes, dueDate = draft.dueDate,
                paymentTerms = draft.paymentTerms, surchargeTotal = amounts.surcharge.toPlainString(),
                paymentMethod = draft.paymentMethod, operation = draft.operation,
                contract = draft.contract, c3Reference = draft.c3Reference
            ))
        }
        db.documentLineDao().deleteForDocument(id, type)
        db.documentLineDao().insertAll(normalizedLines)
        id
    }

    suspend fun getDetails(documentId: String, isOffer: Boolean): DocumentDetails = db.withTransaction {
        val type = if (isOffer) "OFERTA" else "FACTURA"
        if (isOffer) {
            val offer = db.offerDao().findById(documentId) ?: throw IllegalArgumentException("La oferta no existe")
            DocumentDetails(documentId, type, offer = offer, lines = db.documentLineDao().getForDocument(documentId, type))
        } else {
            val invoice = db.invoiceDao().findById(documentId) ?: throw IllegalArgumentException("La factura no existe")
            DocumentDetails(documentId, type, invoice = invoice, lines = db.documentLineDao().getForDocument(documentId, type))
        }
    }

    suspend fun convertOffer(offerId: String): String = db.withTransaction {
        val offer = db.offerDao().findById(offerId) ?: throw IllegalArgumentException("La oferta no existe")
        require(offer.convertedInvoiceId == null) { "La oferta ya fue convertida" }
        val id = UUID.randomUUID().toString()
        val number = "FA-" + (db.invoiceDao().count() + 1).toString().padStart(6, '0')
        val lines = db.documentLineDao().getForDocument(offerId, "OFERTA")
        db.invoiceDao().insert(InvoiceEntity(
            id = id, number = number, clientId = offer.clientId, issueDate = currentDate(),
            subtotal = offer.subtotal, total = offer.total, surchargeTotal = offer.surchargeTotal,
            notes = "Generada desde la oferta " + offer.number, paymentTerms = offer.paymentTerms,
            paymentMethod = offer.paymentMethod, operation = offer.operation, contract = offer.contract,
            totalInWords = offer.totalInWords
        ))
        if (lines.isNotEmpty()) db.documentLineDao().insertAll(lines.map {
            it.copy(id = UUID.randomUUID().toString(), documentId = id, documentType = "FACTURA")
        })
        check(db.offerDao().markConverted(offerId, id) == 1) { "No se pudo convertir la oferta" }
        id
    }
}
