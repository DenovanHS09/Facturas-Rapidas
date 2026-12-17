package com.empa.facturasrapidas.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(entities = [ClientEntity::class, ProductEntity::class, InvoiceEntity::class, OfferEntity::class, DocumentLineEntity::class, CompanyProfileEntity::class, C3BatchEntity::class], version = 7, exportSchema = true)
abstract class AppDatabase : RoomDatabase() {
 abstract fun clientDao(): ClientDao
 abstract fun productDao(): ProductDao
 abstract fun invoiceDao(): InvoiceDao
 abstract fun offerDao(): OfferDao
 abstract fun documentLineDao(): DocumentLineDao
 abstract fun companyProfileDao(): CompanyProfileDao
 abstract fun c3BatchDao(): C3BatchDao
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
  val MIGRATION_6_7 = object : Migration(6, 7) {
   override fun migrate(database: SupportSQLiteDatabase) {
    database.execSQL("ALTER TABLE company_profile ADD COLUMN logoBytes BLOB")
   }
  }
  val MIGRATION_5_6 = object : Migration(5, 6) {
   override fun migrate(database: SupportSQLiteDatabase) {
    database.execSQL("ALTER TABLE c3_batches ADD COLUMN name TEXT NOT NULL DEFAULT ''")
    database.execSQL("ALTER TABLE offers ADD COLUMN c3Id TEXT")
   }
  }
  val MIGRATION_4_5 = object : Migration(4, 5) {
   override fun migrate(database: SupportSQLiteDatabase) {
    database.execSQL("ALTER TABLE invoices ADD COLUMN c3Id TEXT")
    database.execSQL("CREATE TABLE IF NOT EXISTS c3_batches (id TEXT NOT NULL, number TEXT NOT NULL, clientId TEXT NOT NULL, issueDate TEXT NOT NULL, PRIMARY KEY(id))")
    database.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_c3_batches_number ON c3_batches(number)")
   }
  }
  val MIGRATION_3_4 = object : Migration(3, 4) {
   override fun migrate(database: SupportSQLiteDatabase) {
    database.execSQL("ALTER TABLE clients ADD COLUMN registrationNumber TEXT NOT NULL DEFAULT ''")
    database.execSQL("ALTER TABLE clients ADD COLUMN bankAccount TEXT NOT NULL DEFAULT ''")
    database.execSQL("ALTER TABLE clients ADD COLUMN paymentMethod TEXT NOT NULL DEFAULT 'TRANSFERENCIA'")
    database.execSQL("ALTER TABLE clients ADD COLUMN operation TEXT NOT NULL DEFAULT 'MAYORISTA'")
    database.execSQL("ALTER TABLE clients ADD COLUMN contract TEXT NOT NULL DEFAULT ''")
    database.execSQL("ALTER TABLE clients ADD COLUMN category TEXT NOT NULL DEFAULT ''")
    database.execSQL("ALTER TABLE products ADD COLUMN surchargePercent TEXT NOT NULL DEFAULT '-1'")
    database.execSQL("ALTER TABLE invoices ADD COLUMN surchargeTotal TEXT NOT NULL DEFAULT '0'")
    database.execSQL("ALTER TABLE invoices ADD COLUMN paymentMethod TEXT NOT NULL DEFAULT ''")
    database.execSQL("ALTER TABLE invoices ADD COLUMN operation TEXT NOT NULL DEFAULT ''")
    database.execSQL("ALTER TABLE invoices ADD COLUMN contract TEXT NOT NULL DEFAULT ''")
    database.execSQL("ALTER TABLE invoices ADD COLUMN totalInWords TEXT NOT NULL DEFAULT ''")
    database.execSQL("ALTER TABLE invoices ADD COLUMN c3Reference TEXT NOT NULL DEFAULT ''")
    database.execSQL("ALTER TABLE offers ADD COLUMN subtotal TEXT NOT NULL DEFAULT '0'")
    database.execSQL("ALTER TABLE offers ADD COLUMN surchargeTotal TEXT NOT NULL DEFAULT '0'")
    database.execSQL("ALTER TABLE offers ADD COLUMN paymentMethod TEXT NOT NULL DEFAULT ''")
    database.execSQL("ALTER TABLE offers ADD COLUMN operation TEXT NOT NULL DEFAULT ''")
    database.execSQL("ALTER TABLE offers ADD COLUMN contract TEXT NOT NULL DEFAULT ''")
    database.execSQL("ALTER TABLE offers ADD COLUMN totalInWords TEXT NOT NULL DEFAULT ''")
    database.execSQL("ALTER TABLE document_lines ADD COLUMN productCode TEXT NOT NULL DEFAULT ''")
    database.execSQL("ALTER TABLE document_lines ADD COLUMN unit TEXT NOT NULL DEFAULT ''")
    database.execSQL("ALTER TABLE document_lines ADD COLUMN surchargePercent TEXT NOT NULL DEFAULT '0'")
    database.execSQL("ALTER TABLE document_lines ADD COLUMN surchargeAmount TEXT NOT NULL DEFAULT '0'")
    database.execSQL("ALTER TABLE document_lines ADD COLUMN warehouse TEXT NOT NULL DEFAULT ''")
    database.execSQL("ALTER TABLE company_profile ADD COLUMN organism TEXT NOT NULL DEFAULT 'MINCIN'")
    database.execSQL("ALTER TABLE company_profile ADD COLUMN companyCode TEXT NOT NULL DEFAULT ''")
    database.execSQL("ALTER TABLE company_profile ADD COLUMN unitName TEXT NOT NULL DEFAULT ''")
    database.execSQL("ALTER TABLE company_profile ADD COLUMN nit TEXT NOT NULL DEFAULT ''")
    database.execSQL("ALTER TABLE company_profile ADD COLUMN bankPayee TEXT NOT NULL DEFAULT ''")
    database.execSQL("ALTER TABLE company_profile ADD COLUMN bankAccount TEXT NOT NULL DEFAULT ''")
    database.execSQL("ALTER TABLE company_profile ADD COLUMN bankBranch TEXT NOT NULL DEFAULT ''")
    database.execSQL("ALTER TABLE company_profile ADD COLUMN preparedBy TEXT NOT NULL DEFAULT ''")
    database.execSQL("ALTER TABLE company_profile ADD COLUMN preparedByRole TEXT NOT NULL DEFAULT ''")
    database.execSQL("ALTER TABLE company_profile ADD COLUMN signatureUri TEXT")
    database.execSQL("ALTER TABLE company_profile ADD COLUMN stampUri TEXT")
   }
  }
 }
}
