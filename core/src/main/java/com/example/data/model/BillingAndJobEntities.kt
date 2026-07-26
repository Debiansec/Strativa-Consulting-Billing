package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(tableName = "customer_contacts")
data class CustomerContactEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val customerId: Int,
    val name: String,
    val position: String = "Site Manager",
    val phone: String = "",
    val mobile: String = "",
    val email: String = "",
    val isPrimary: Boolean = false
)

@Entity(tableName = "customer_addresses")
data class CustomerAddressEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val customerId: Int,
    val addressType: String = "SERVICE", // SERVICE, BILLING, SITE
    val addressLine1: String = "",
    val addressLine2: String = "",
    val suburb: String = "",
    val city: String = "Johannesburg",
    val province: String = "Gauteng",
    val postalCode: String = "",
    val country: String = "South Africa",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0
)

@Entity(tableName = "job_card_items")
data class JobCardItemEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val jobCardId: Int,
    val partName: String,
    val partNumber: String = "",
    val quantity: Double = 1.0,
    val unitCost: Double = 0.0,
    val lineTotal: Double = 0.0
)

@Entity(tableName = "job_card_photos")
data class JobCardPhotoEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val jobCardId: Int,
    val localUri: String? = null,
    val remoteUrl: String? = null,
    val label: String = "Site Inspection",
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "job_card_signatures")
data class JobCardSignatureEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val jobCardId: Int,
    val signatureType: String = "CUSTOMER", // CUSTOMER, TECHNICIAN
    val localUri: String? = null,
    val signerName: String = "",
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "statements")
data class StatementEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val customerId: Int,
    val customerName: String,
    val periodStart: String,
    val periodEnd: String,
    val openingBalance: Double = 0.0,
    val totalInvoices: Double = 0.0,
    val totalPayments: Double = 0.0,
    val totalCreditNotes: Double = 0.0,
    val closingBalance: Double = 0.0,
    val generatedDate: String = "",
    val companyId: String = "DEFAULT_COMPANY"
)

@Entity(tableName = "receipts")
data class ReceiptEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val receiptNumber: String,
    val customerId: Int,
    val customerName: String,
    val paymentId: Int,
    val amount: Double,
    val paymentMethod: String = "EFT",
    val date: String,
    val invoiceReference: String = "",
    val notes: String = "",
    val companyId: String = "DEFAULT_COMPANY"
)

@Entity(tableName = "purchase_orders")
data class PurchaseOrderEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val poNumber: String,
    val supplierName: String,
    val date: String,
    val expectedDeliveryDate: String = "",
    val subtotal: Double = 0.0,
    val vat: Double = 0.0,
    val total: Double = 0.0,
    val status: String = "ISSUED", // DRAFT, ISSUED, RECEIVED, CANCELLED
    val approvalStatus: String = "APPROVED",
    val companyId: String = "DEFAULT_COMPANY"
)

@Entity(tableName = "purchase_order_items")
data class PurchaseOrderItemEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val purchaseOrderId: String,
    val description: String,
    val partNumber: String = "",
    val quantity: Double = 1.0,
    val unitCost: Double = 0.0,
    val lineTotal: Double = 0.0
)

@Entity(tableName = "credit_notes")
data class CreditNoteEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val creditNoteNumber: String,
    val customerId: Int,
    val customerName: String,
    val invoiceReference: String = "",
    val date: String,
    val reason: String = "",
    val subtotal: Double = 0.0,
    val vat: Double = 0.0,
    val total: Double = 0.0,
    val status: String = "ISSUED",
    val companyId: String = "DEFAULT_COMPANY"
)

@Entity(tableName = "credit_note_items")
data class CreditNoteItemEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val creditNoteId: String,
    val description: String,
    val quantity: Double = 1.0,
    val unitPrice: Double = 0.0,
    val lineTotal: Double = 0.0
)
