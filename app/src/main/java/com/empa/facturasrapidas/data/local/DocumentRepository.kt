package com.empa.facturasrapidas.data.local

import androidx.room.withTransaction
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

private fun currentDate(): String = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(Date())

internal fun nextInvoiceNumber(existingNumbers: List<String>): String {
    val parsed = existingNumbers.mapNotNull { value ->
        Regex("^(.*?)(\\d+)$").matchEntire(value)?.let { it.groupValues[1] to it.groupValues[2] }
    }.maxByOrNull { it.second.toLongOrNull() ?: -1L }
    if (parsed == null) return "FA-000001"
    val next = (parsed.second.toLongOrNull() ?: 0L) + 1L
    return parsed.first + next.toString().padStart(parsed.second.length, '0')
}

/** Generates the next C3 number from the highest existing sequence, not row count. */
internal fun nextOfferNumber(existingNumbers: List<String>): String =
    if (existingNumbers.isEmpty()) "OF-000001" else nextInvoiceNumber(existingNumbers)

internal fun nextC3Number(existingNumbers: List<String>): String {
    val highest = existingNumbers.mapNotNull { value ->
        Regex("^C3-(\\d+)$").matchEntire(value)?.groupValues?.get(1)?.toLongOrNull()
    }.maxOrNull() ?: 0L
    return "C3-" + (highest + 1L).toString().padStart(6, '0')
}

data class DraftLine(
    val productId: String? = null,
    val description: String,
    val quantity: String,
    val unitPrice: String,
    val productCode: String = "",
    val unit: String = "",
    val warehouse: String = "",
    val surchargePercent: String = "0"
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
    val c3Reference: String = "", val c3Id: String? = null,
    val number: String = ""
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

    suspend fun createC3(clientId: String, issueDate: String, name: String = ""): C3BatchEntity = db.withTransaction {
        require(db.clientDao().findById(clientId) != null) { "Selecciona un cliente válido." }
        require(issueDate.matches(Regex("\\d{4}-\\d{2}-\\d{2}"))) { "Fecha del C3 no válida." }
        val number = nextC3Number(db.c3BatchDao().allNumbers())
        C3BatchEntity(UUID.randomUUID().toString(), number, clientId, issueDate, name.trim()).also { db.c3BatchDao().insert(it) }
    }

    /** Reuses an imported source C3 group so its invoices remain together. */
    suspend fun findOrCreateImportedC3(sourceNumber: String, clientId: String, issueDate: String): C3BatchEntity = db.withTransaction {
        val sourceName = sourceNumber.trim()
        require(sourceName.isNotBlank()) { "El libro no contiene un número C3 válido." }
        require(runCatching { java.time.LocalDate.parse(issueDate) }.isSuccess) { "La fecha del C3 no es válida." }
        require(db.clientDao().findById(clientId) != null) { "Selecciona un cliente válido." }
        db.c3BatchDao().findImported(sourceName, clientId, issueDate)?.let { return@withTransaction it }
        val number = nextC3Number(db.c3BatchDao().allNumbers())
        C3BatchEntity(UUID.randomUUID().toString(), number, clientId, issueDate, sourceName)
            .also { db.c3BatchDao().insert(it) }
    }

    suspend fun renameC3(id: String, name: String) = db.withTransaction {
        require(db.c3BatchDao().findById(id) != null) { "El C3 no existe." }
        require(name.isNotBlank()) { "El nombre del C3 no puede estar vacío." }
        check(db.c3BatchDao().rename(id, name.trim()) == 1) { "No se pudo renombrar el C3." }
    }

    suspend fun updateC3(id: String, name: String, clientId: String, issueDate: String) = db.withTransaction {
        require(db.c3BatchDao().findById(id) != null) { "El C3 no existe." }
        require(db.clientDao().findById(clientId) != null) { "Selecciona un cliente válido." }
        require(runCatching { java.time.LocalDate.parse(issueDate) }.isSuccess) { "La fecha del C3 no es válida." }
        check(db.c3BatchDao().updateDetails(id, name.trim(), clientId, issueDate) == 1) { "No se pudieron actualizar los datos del C3." }
        db.invoiceDao().updateInvoiceHeaders(id, clientId, issueDate)
        db.offerDao().updateOfferHeaders(id, clientId, issueDate)
    }

    suspend fun deleteC3(id: String) = db.withTransaction {
        require(db.c3BatchDao().findById(id) != null) { "El C3 no existe." }
        require(db.c3BatchDao().invoiceCount(id) + db.c3BatchDao().offerCount(id) == 0) {
            "Elimina primero los documentos del C3 antes de eliminar el grupo."
        }
        check(db.c3BatchDao().delete(id) == 1) { "No se pudo eliminar el C3." }
    }

    private suspend fun nextInvoiceNumber(issueDate: String = currentDate()): String = nextInvoiceNumber(db.invoiceDao().numbersForMonth(issueDate.take(7)))
    suspend fun nextInvoiceNumberPreview(issueDate: String = currentDate()): String = nextInvoiceNumber(issueDate)

    suspend fun createDocument(isOffer: Boolean, clientId: String?, description: String, quantityText: String, priceText: String, notes: String): String =
        saveDocument(isOffer, null, DocumentDraft(clientId, listOf(DraftLine(description = description, quantity = quantityText, unitPrice = priceText)), notes = notes))

    suspend fun saveDocument(isOffer: Boolean, documentId: String?, draft: DocumentDraft, roundToTwoDecimals: Boolean = true): String = db.withTransaction {
        require(draft.lines.isNotEmpty()) { "Agrega al menos un concepto" }
        require(draft.issueDate.matches(Regex("\\d{4}-\\d{2}-\\d{2}"))) { "Fecha de emisión no válida" }
        val existingInvoice = if (!isOffer && documentId != null) db.invoiceDao().findById(documentId) else null
        val existingOffer = if (isOffer && documentId != null) db.offerDao().findById(documentId) else null
        if (documentId != null) {
            require(if (isOffer) existingOffer != null else existingInvoice != null) { "El documento no existe" }
            require((existingOffer?.status ?: existingInvoice?.status) == "BORRADOR") {
                "Solo se pueden editar documentos que sigan en borrador."
            }
            require(existingOffer?.convertedInvoiceId == null) { "No se puede editar una oferta ya convertida" }
        }
        val id = documentId ?: UUID.randomUUID().toString()
        val type = if (isOffer) "OFERTA" else "FACTURA"
        require(!draft.clientId.isNullOrBlank() || !draft.c3Id.isNullOrBlank()) { "Debes seleccionar un cliente o un C3." }
        val batch = if (!draft.c3Id.isNullOrBlank()) db.c3BatchDao().findById(draft.c3Id) else null
        require(draft.c3Id.isNullOrBlank() || batch != null) { "El C3 seleccionado ya no existe." }
        val effectiveClientId = batch?.clientId ?: draft.clientId
        val effectiveIssueDate = batch?.issueDate ?: draft.issueDate
        require(!effectiveClientId.isNullOrBlank()) { "El C3 no tiene un cliente válido." }
        db.clientDao().findById(effectiveClientId)
            ?: throw IllegalArgumentException("El cliente seleccionado ya no existe. Selecciona otro cliente.")
        val normalizedLines = draft.lines.map { line ->
            val quantity = line.quantity.trim().replace(',', '.').toBigDecimalOrNull()
                ?: throw IllegalArgumentException("Cantidad no válida")
            val price = line.unitPrice.trim().replace(',', '.').toBigDecimalOrNull()
                ?: throw IllegalArgumentException("Precio no válido")
            require(quantity > BigDecimal.ZERO) { "La cantidad debe ser mayor que cero" }
            require(price >= BigDecimal.ZERO) { "El precio no puede ser negativo" }
            require(line.description.isNotBlank()) { "La descripción es obligatoria" }
            val effectivePrice = BillingRules.precise(price, roundToTwoDecimals)
            val base = quantity.multiply(effectivePrice).setScale(2, RoundingMode.HALF_UP)
            val product = line.productId?.let { db.productDao().findById(it) }
            val percent = BillingRules.parsePercent(line.surchargePercent)
            val surcharge = BillingRules.surchargeAmount(base, percent)
            DocumentLineEntity(
                id = UUID.randomUUID().toString(), documentId = id, documentType = type,
                productId = line.productId, description = line.description.trim(),
                quantity = quantity.stripTrailingZeros().toPlainString(), unitPrice = effectivePrice.toPlainString(),
                lineTotal = money(base), productCode = line.productCode.ifBlank { product?.code.orEmpty() },
                unit = line.unit.ifBlank { product?.unit.orEmpty() }, surchargePercent = percent.stripTrailingZeros().toPlainString(),
                surchargeAmount = money(surcharge), warehouse = line.warehouse.trim()
            )
        }
        val amounts = BillingRules.amounts(normalizedLines)
        val number = if (isOffer) existingOffer?.number?.takeIf { draft.number.isBlank() } ?: draft.number.trim().ifBlank { nextOfferNumber(db.offerDao().numbersForMonth(effectiveIssueDate.take(7))) }
            else draft.number.trim().ifBlank { existingInvoice?.number ?: nextInvoiceNumber(effectiveIssueDate) }
        if (!isOffer) {
            val sameInvoice = db.invoiceDao().findByNumber(number)
            require(sameInvoice == null || sameInvoice.id == id) { "Ya existe una factura con ese número." }
            require(db.offerDao().findByNumber(number) == null) { "El número ya está utilizado por una oferta." }
        } else {
            val sameOffer = db.offerDao().findByNumber(number)
            require(sameOffer == null || sameOffer.id == id) { "Ya existe una oferta con ese número." }
            require(db.invoiceDao().findByNumber(number) == null) { "El número ya está utilizado por una factura." }
        }

        if (isOffer) {
            db.offerDao().save(OfferEntity(
                id = id, number = number, clientId = effectiveClientId, issueDate = effectiveIssueDate,
                validUntil = draft.validUntil, status = existingOffer?.status ?: "BORRADOR",
                total = amounts.total.toPlainString(), convertedInvoiceId = existingOffer?.convertedInvoiceId,
                notes = draft.notes, paymentTerms = draft.paymentTerms, subtotal = amounts.subtotal.toPlainString(),
                surchargeTotal = amounts.surcharge.toPlainString(), paymentMethod = draft.paymentMethod,
                operation = draft.operation, contract = draft.contract, c3Id = batch?.id
            ))
        } else {
            db.invoiceDao().save(InvoiceEntity(
                id = id, number = number, clientId = effectiveClientId, issueDate = effectiveIssueDate,
                status = existingInvoice?.status ?: "BORRADOR", subtotal = amounts.subtotal.toPlainString(),
                total = amounts.total.toPlainString(), notes = draft.notes, dueDate = draft.dueDate,
                paymentTerms = draft.paymentTerms, surchargeTotal = amounts.surcharge.toPlainString(),
                paymentMethod = draft.paymentMethod, operation = draft.operation,
                contract = draft.contract, c3Reference = draft.c3Reference, c3Id = batch?.id
            ))
        }
        db.documentLineDao().deleteForDocument(id, type)
        db.documentLineDao().insertAll(normalizedLines)
        id
    }

    suspend fun deleteDraft(documentId: String, isOffer: Boolean) = db.withTransaction {
        val existing = if (isOffer) db.offerDao().findById(documentId) else null
        val invoice = if (!isOffer) db.invoiceDao().findById(documentId) else null
        require(if (isOffer) existing != null else invoice != null) { "El documento no existe." }
        require((existing?.status ?: invoice?.status) == "BORRADOR") {
            "Solo se pueden eliminar documentos que sigan en borrador."
        }
        require(existing?.convertedInvoiceId == null) { "No se puede eliminar una oferta ya convertida." }
        val deleted = if (isOffer) db.offerDao().deleteDraft(documentId) else db.invoiceDao().deleteDraft(documentId)
        check(deleted == 1) { "No se pudo eliminar el borrador." }
        db.documentLineDao().deleteForDocument(documentId, if (isOffer) "OFERTA" else "FACTURA")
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

    suspend fun duplicateDocument(documentId: String, isOffer: Boolean, roundToTwoDecimals: Boolean = true): String {
        val source = getDetails(documentId, isOffer)
        val headerInvoice = source.invoice
        val headerOffer = source.offer
        val draft = DocumentDraft(
            clientId = headerInvoice?.clientId ?: headerOffer?.clientId,
            lines = source.lines.map { line ->
                DraftLine(line.productId, line.description, line.quantity, line.unitPrice, line.productCode, line.unit, line.warehouse, line.surchargePercent)
            },
            issueDate = headerInvoice?.issueDate ?: headerOffer?.issueDate.orEmpty(),
            dueDate = headerInvoice?.dueDate.orEmpty(),
            validUntil = headerOffer?.validUntil.orEmpty(),
            notes = headerInvoice?.notes ?: headerOffer?.notes.orEmpty(),
            paymentTerms = headerInvoice?.paymentTerms ?: headerOffer?.paymentTerms.orEmpty(),
            paymentMethod = headerInvoice?.paymentMethod ?: headerOffer?.paymentMethod.orEmpty(),
            operation = headerInvoice?.operation ?: headerOffer?.operation.orEmpty(),
            contract = headerInvoice?.contract ?: headerOffer?.contract.orEmpty(),
            c3Reference = headerInvoice?.c3Reference.orEmpty(),
            c3Id = headerInvoice?.c3Id ?: headerOffer?.c3Id
        )
        return saveDocument(isOffer, null, draft, roundToTwoDecimals)
    }

    suspend fun convertOffer(offerId: String, invoiceNumber: String, issueDate: String): String = db.withTransaction {
        val offer = db.offerDao().findById(offerId) ?: throw IllegalArgumentException("La oferta no existe")
        require(offer.convertedInvoiceId == null) { "La oferta ya fue convertida" }
        require(runCatching { java.time.LocalDate.parse(issueDate) }.isSuccess) { "Fecha de factura no válida." }
        val number = invoiceNumber.trim().ifBlank { nextInvoiceNumber(issueDate) }
        require(db.invoiceDao().findByNumber(number) == null) { "Ya existe una factura con ese número." }
        require(db.offerDao().findByNumber(number) == null) { "El número ya está utilizado por una oferta." }
        val id = UUID.randomUUID().toString()
        val lines = db.documentLineDao().getForDocument(offerId, "OFERTA")
        db.invoiceDao().insert(InvoiceEntity(
            id = id, number = number, clientId = offer.clientId, issueDate = issueDate, c3Id = offer.c3Id,
            subtotal = offer.subtotal, total = offer.total, surchargeTotal = offer.surchargeTotal,
            notes = listOf(offer.notes.trim(), "Generada desde la oferta " + offer.number).filter { it.isNotBlank() }.joinToString("\n"), paymentTerms = offer.paymentTerms,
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
