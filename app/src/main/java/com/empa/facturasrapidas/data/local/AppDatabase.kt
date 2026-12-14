package com.empa.facturasrapidas.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [
        ClientEntity::class,
        ProductEntity::class,
        InvoiceEntity::class,
        OfferEntity::class,
        CompanyProfileEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun clientDao(): ClientDao
    abstract fun productDao(): ProductDao
    abstract fun invoiceDao(): InvoiceDao
    abstract fun offerDao(): OfferDao
    abstract fun companyProfileDao(): CompanyProfileDao
}
