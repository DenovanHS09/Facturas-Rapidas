package com.empa.facturasrapidas.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "clients")
data class ClientEntity(
    @PrimaryKey val id: String,
    val name: String,
    val taxCode: String = "",
    val address: String = "",
    val phone: String = "",
    val email: String = "",
    val registrationNumber: String = "",
    val bankAccount: String = "",
    val paymentMethod: String = "TRANSFERENCIA",
    val operation: String = "MAYORISTA",
    val contract: String = "",
    val category: String = ""
)

@Entity(tableName = "products")
data class ProductEntity(
    @PrimaryKey val id: String,
    val code: String,
    val name: String,
    val unit: String = "",
    val unitPrice: String = "0",
    val surchargePercent: String = "-1"
)

@Entity(tableName = "invoices")
data class InvoiceEntity(
    @PrimaryKey val id: String, val number: String, val clientId: String?, val issueDate: String,
    val status: String = "BORRADOR", val subtotal: String = "0", val total: String = "0", val notes: String = "",
    val dueDate: String = "", val paymentTerms: String = "",
    val surchargeTotal: String = "0", val paymentMethod: String = "", val operation: String = "",
    val contract: String = "", val totalInWords: String = "", val c3Reference: String = "",
    val c3Id: String? = null
)

@Entity(tableName = "offers")
data class OfferEntity(
    @PrimaryKey val id: String, val number: String, val clientId: String?, val issueDate: String,
    val validUntil: String = "", val status: String = "BORRADOR", val total: String = "0",
    val convertedInvoiceId: String? = null, val notes: String = "", val paymentTerms: String = "",
    val subtotal: String = "0", val surchargeTotal: String = "0", val paymentMethod: String = "",
    val operation: String = "", val contract: String = "", val totalInWords: String = "",
    val c3Id: String? = null
)

@Entity(tableName = "document_lines", indices = [Index(value = ["documentId", "documentType"])])
data class DocumentLineEntity(
    @PrimaryKey val id: String, val documentId: String, val documentType: String, val productId: String?,
    val description: String, val quantity: String, val unitPrice: String, val lineTotal: String,
    val productCode: String = "", val unit: String = "", val surchargePercent: String = "0",
    val surchargeAmount: String = "0", val warehouse: String = ""
)

@Entity(tableName = "company_profile")
data class CompanyProfileEntity(
    @PrimaryKey val id: Int = 1, val legalName: String = "", val address: String = "", val ministry: String = "",
    val phone: String = "", val email: String = "", val footer: String = "", val logoUri: String? = null, val logoBytes: ByteArray? = null,
    val organism: String = "MINCIN", val companyCode: String = "", val unitName: String = "",
    val nit: String = "", val bankPayee: String = "", val bankAccount: String = "",
    val bankBranch: String = "", val preparedBy: String = "", val preparedByRole: String = "",
    val signatureUri: String? = null, val stampUri: String? = null
)

@Entity(tableName = "c3_batches", indices = [Index(value = ["number"], unique = true)])
data class C3BatchEntity(
    @PrimaryKey val id: String,
    val number: String,
    val clientId: String,
    val issueDate: String,
    val name: String = ""
)
