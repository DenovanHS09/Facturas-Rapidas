package com.empa.facturasrapidas.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "clients")
data class ClientEntity(@PrimaryKey val id: String, val name: String, val taxCode: String = "", val address: String = "", val phone: String = "", val email: String = "")

@Entity(tableName = "products")
data class ProductEntity(@PrimaryKey val id: String, val code: String, val name: String, val unit: String = "", val unitPrice: String = "0")

@Entity(tableName = "invoices")
data class InvoiceEntity(
    @PrimaryKey val id: String, val number: String, val clientId: String?, val issueDate: String,
    val status: String = "BORRADOR", val subtotal: String = "0", val total: String = "0", val notes: String = "",
    val dueDate: String = "", val paymentTerms: String = ""
)

@Entity(tableName = "offers")
data class OfferEntity(
    @PrimaryKey val id: String, val number: String, val clientId: String?, val issueDate: String,
    val validUntil: String = "", val status: String = "BORRADOR", val total: String = "0",
    val convertedInvoiceId: String? = null, val notes: String = "", val paymentTerms: String = ""
)

@Entity(tableName = "document_lines", indices = [Index(value = ["documentId", "documentType"])])
data class DocumentLineEntity(
    @PrimaryKey val id: String, val documentId: String, val documentType: String, val productId: String?,
    val description: String, val quantity: String, val unitPrice: String, val lineTotal: String
)

@Entity(tableName = "company_profile")
data class CompanyProfileEntity(
    @PrimaryKey val id: Int = 1, val legalName: String = "", val address: String = "", val ministry: String = "",
    val phone: String = "", val email: String = "", val footer: String = "", val logoUri: String? = null
)
