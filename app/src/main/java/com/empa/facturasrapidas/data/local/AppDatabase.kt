package com.empa.facturasrapidas.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(entities = [ClientEntity::class, ProductEntity::class, InvoiceEntity::class, OfferEntity::class, DocumentLineEntity::class, CompanyProfileEntity::class], version = 3, exportSchema = true)
abstract class AppDatabase : RoomDatabase() {
 abstract fun clientDao(): ClientDao
 abstract fun productDao(): ProductDao
 abstract fun invoiceDao(): InvoiceDao
 abstract fun offerDao(): OfferDao
 abstract fun documentLineDao(): DocumentLineDao
 abstract fun companyProfileDao(): CompanyProfileDao
 companion object {
  val MIGRATION_1_2 = object : Migration(1, 2) {
   override fun migrate(database: SupportSQLiteDatabase) {
    database.execSQL("CREATE TABLE IF NOT EXISTS document_lines (id TEXT NOT NULL, documentId TEXT NOT NULL, documentType TEXT NOT NULL, productId TEXT, description TEXT NOT NULL, quantity TEXT NOT NULL, unitPrice TEXT NOT NULL, lineTotal TEXT NOT NULL, PRIMARY KEY(id))")
    database.execSQL("CREATE INDEX IF NOT EXISTS index_document_lines_documentId_documentType ON document_lines(documentId, documentType)")
   }
  }
  val MIGRATION_2_3 = object : Migration(2, 3) {
   override fun migrate(database: SupportSQLiteDatabase) {
    database.execSQL("ALTER TABLE invoices ADD COLUMN dueDate TEXT NOT NULL DEFAULT ''")
    database.execSQL("ALTER TABLE invoices ADD COLUMN paymentTerms TEXT NOT NULL DEFAULT ''")
    database.execSQL("ALTER TABLE offers ADD COLUMN notes TEXT NOT NULL DEFAULT ''")
    database.execSQL("ALTER TABLE offers ADD COLUMN paymentTerms TEXT NOT NULL DEFAULT ''")
   }
  }
 }
}
