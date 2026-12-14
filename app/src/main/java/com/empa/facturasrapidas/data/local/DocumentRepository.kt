package com.empa.facturasrapidas.data.local
import androidx.room.withTransaction
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class DocumentRepository(private val db: AppDatabase) {
 suspend fun createDocument(isOffer: Boolean, clientId: String?, description: String, quantityText: String, priceText: String, notes: String): String = db.withTransaction {
  val quantity = quantityText.toBigDecimalOrNull() ?: throw IllegalArgumentException("Cantidad no válida")
  val price = priceText.toBigDecimalOrNull() ?: throw IllegalArgumentException("Precio no válido")
  require(quantity > BigDecimal.ZERO) { "La cantidad debe ser mayor que cero" }
  require(price >= BigDecimal.ZERO) { "El precio no puede ser negativo" }
  require(description.isNotBlank()) { "La descripción es obligatoria" }
  val id = UUID.randomUUID().toString()
  val date = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(Date())
  val total = quantity.multiply(price).setScale(2, RoundingMode.HALF_UP).toPlainString()
  val line = DocumentLineEntity(UUID.randomUUID().toString(), id, if (isOffer) "OFERTA" else "FACTURA", null, description.trim(), quantity.stripTrailingZeros().toPlainString(), price.setScale(2, RoundingMode.HALF_UP).toPlainString(), total)
  if (isOffer) {
   val number = "OF-" + (db.offerDao().count() + 1).toString().padStart(6, '0')
   db.offerDao().insert(OfferEntity(id, number, clientId, date, total = total))
  } else {
   val number = "FA-" + (db.invoiceDao().count() + 1).toString().padStart(6, '0')
   db.invoiceDao().insert(InvoiceEntity(id, number, clientId, date, subtotal = total, total = total, notes = notes))
  }
  db.documentLineDao().insertAll(listOf(line))
  id
 }
 suspend fun convertOffer(offerId: String): String = db.withTransaction {
  val offer = db.offerDao().findById(offerId) ?: throw IllegalArgumentException("La oferta no existe")
  require(offer.convertedInvoiceId == null) { "La oferta ya fue convertida" }
  val id = UUID.randomUUID().toString()
  val number = "FA-" + (db.invoiceDao().count() + 1).toString().padStart(6, '0')
  val lines = db.documentLineDao().getForDocument(offerId, "OFERTA")
  db.invoiceDao().insert(InvoiceEntity(id, number, offer.clientId, SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(Date()), subtotal = offer.total, total = offer.total, notes = "Generada desde la oferta " + offer.number))
  if (lines.isNotEmpty()) db.documentLineDao().insertAll(lines.map { it.copy(id = UUID.randomUUID().toString(), documentId = id, documentType = "FACTURA") })
  check(db.offerDao().markConverted(offerId, id) == 1) { "No se pudo convertir la oferta" }
  id
 }
}
