package com.empa.facturasrapidas.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao interface ClientDao {
 @Query("SELECT * FROM clients ORDER BY name COLLATE NOCASE") fun observeAll(): Flow<List<ClientEntity>>
 @Query("SELECT * FROM clients WHERE id = :id LIMIT 1") suspend fun findById(id: String): ClientEntity?
 @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsert(client: ClientEntity)
 @Query("DELETE FROM clients WHERE id = :id") suspend fun deleteById(id: String)
 @Query("SELECT COUNT(*) FROM invoices WHERE clientId = :id") suspend fun invoiceReferences(id: String): Int
 @Query("SELECT COUNT(*) FROM offers WHERE clientId = :id") suspend fun offerReferences(id: String): Int
}
@Dao interface ProductDao {
 @Query("SELECT * FROM products ORDER BY name COLLATE NOCASE") fun observeAll(): Flow<List<ProductEntity>>
 @Query("SELECT * FROM products WHERE id = :id LIMIT 1") suspend fun findById(id: String): ProductEntity?
 @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsert(product: ProductEntity)
 @Query("DELETE FROM products WHERE id = :id") suspend fun deleteById(id: String)
 @Query("SELECT COUNT(*) FROM document_lines WHERE productId = :id") suspend fun documentReferences(id: String): Int
}
@Dao interface InvoiceDao {
 @Query("DELETE FROM invoices WHERE id = :id AND status = 'BORRADOR'") suspend fun deleteDraft(id: String): Int
 @Query("SELECT * FROM invoices ORDER BY issueDate DESC, number DESC") fun observeAll(): Flow<List<InvoiceEntity>>
 @Query("SELECT * FROM invoices WHERE id = :id LIMIT 1") suspend fun findById(id: String): InvoiceEntity?
 @Query("SELECT COUNT(*) FROM invoices") suspend fun count(): Int
 @Query("SELECT number FROM invoices WHERE substr(issueDate, 1, 7) = :month") suspend fun numbersForMonth(month: String): List<String>
 @Query("SELECT number FROM invoices") suspend fun allNumbers(): List<String>
 @Query("SELECT * FROM invoices WHERE number = :number LIMIT 1") suspend fun findByNumber(number: String): InvoiceEntity?
 @Query("SELECT * FROM invoices WHERE c3Reference = :reference LIMIT 1") suspend fun findByC3Reference(reference: String): InvoiceEntity?
 @Query("SELECT * FROM invoices WHERE c3Id = :c3Id ORDER BY number") fun observeForC3(c3Id: String): Flow<List<InvoiceEntity>>
 @Query("SELECT * FROM invoices WHERE c3Id = :c3Id ORDER BY number") suspend fun findForC3(c3Id: String): List<InvoiceEntity>
 @Insert(onConflict = OnConflictStrategy.ABORT) suspend fun insert(invoice: InvoiceEntity)
 @Query("UPDATE invoices SET clientId = :clientId, issueDate = :issueDate WHERE c3Id = :id") suspend fun updateInvoiceHeaders(id: String, clientId: String, issueDate: String): Int
 @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun save(invoice: InvoiceEntity)
}
@Dao interface OfferDao {
 @Query("DELETE FROM offers WHERE id = :id AND status = 'BORRADOR' AND convertedInvoiceId IS NULL") suspend fun deleteDraft(id: String): Int
 @Query("SELECT * FROM offers ORDER BY issueDate DESC, number DESC") fun observeAll(): Flow<List<OfferEntity>>
 @Query("SELECT * FROM offers WHERE id = :id LIMIT 1") suspend fun findById(id: String): OfferEntity?
 @Query("SELECT COUNT(*) FROM offers") suspend fun count(): Int
 @Query("SELECT number FROM offers WHERE substr(issueDate, 1, 7) = :month") suspend fun numbersForMonth(month: String): List<String>
 @Query("SELECT number FROM offers") suspend fun allNumbers(): List<String>
 @Query("SELECT * FROM offers WHERE c3Id = :c3Id ORDER BY number") fun observeForC3(c3Id: String): Flow<List<OfferEntity>>
 @Query("SELECT * FROM offers WHERE c3Id = :c3Id") suspend fun findForC3(c3Id: String): List<OfferEntity>
 @Query("SELECT * FROM offers WHERE number = :number LIMIT 1") suspend fun findByNumber(number: String): OfferEntity?
 @Insert(onConflict = OnConflictStrategy.ABORT) suspend fun insert(offer: OfferEntity)
 @Query("UPDATE offers SET clientId = :clientId, issueDate = :issueDate WHERE c3Id = :id") suspend fun updateOfferHeaders(id: String, clientId: String, issueDate: String): Int
 @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun save(offer: OfferEntity)
 @Query("UPDATE offers SET status = 'CONVERTIDA', convertedInvoiceId = :invoiceId WHERE id = :offerId AND convertedInvoiceId IS NULL") suspend fun markConverted(offerId: String, invoiceId: String): Int
}
@Dao interface DocumentLineDao {
 @Query("SELECT * FROM document_lines WHERE documentId = :documentId AND documentType = :documentType ORDER BY rowid") fun observeForDocument(documentId: String, documentType: String): Flow<List<DocumentLineEntity>>
 @Query("SELECT * FROM document_lines WHERE documentId = :documentId AND documentType = :documentType ORDER BY rowid") suspend fun getForDocument(documentId: String, documentType: String): List<DocumentLineEntity>
 @Insert(onConflict = OnConflictStrategy.ABORT) suspend fun insertAll(lines: List<DocumentLineEntity>)
 @Query("DELETE FROM document_lines WHERE documentId = :documentId AND documentType = :documentType") suspend fun deleteForDocument(documentId: String, documentType: String)
}
@Dao interface CompanyProfileDao {
 @Query("SELECT * FROM company_profile WHERE id = 1 LIMIT 1") fun observe(): Flow<CompanyProfileEntity?>
 @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun save(profile: CompanyProfileEntity)
}

@Dao interface C3BatchDao {
 @Query("SELECT * FROM c3_batches ORDER BY issueDate DESC, number DESC") fun observeAll(): Flow<List<C3BatchEntity>>
 @Query("SELECT * FROM c3_batches WHERE id = :id LIMIT 1") suspend fun findById(id: String): C3BatchEntity?
 @Query("SELECT * FROM c3_batches WHERE name = :name AND clientId = :clientId AND issueDate = :issueDate ORDER BY rowid LIMIT 1") suspend fun findImported(name: String, clientId: String, issueDate: String): C3BatchEntity?
 @Query("SELECT COUNT(*) FROM c3_batches") suspend fun count(): Int
 @Query("SELECT number FROM c3_batches") suspend fun allNumbers(): List<String>
 @Insert(onConflict = OnConflictStrategy.ABORT) suspend fun insert(batch: C3BatchEntity)
 @Query("UPDATE c3_batches SET name = :name WHERE id = :id") suspend fun rename(id: String, name: String): Int
 @Query("UPDATE c3_batches SET name = :name, clientId = :clientId, issueDate = :issueDate WHERE id = :id") suspend fun updateDetails(id: String, name: String, clientId: String, issueDate: String): Int
 @Query("DELETE FROM c3_batches WHERE id = :id") suspend fun delete(id: String): Int
 @Query("SELECT COUNT(*) FROM invoices WHERE c3Id = :id") suspend fun invoiceCount(id: String): Int
 @Query("SELECT COUNT(*) FROM offers WHERE c3Id = :id") suspend fun offerCount(id: String): Int
}
