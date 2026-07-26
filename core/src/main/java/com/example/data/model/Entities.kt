package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class UserAccount(
    val fullName: String,
    val email: String,
    val passwordHash: String,
    val role: String, // Administrator, Technician, Accountant, Manager
    val department: String = "Field Operations",
    val phone: String = "+27 82 555 0192",
    val registrationDate: String = SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date()),
    val isBiometricEnrolled: Boolean = false,
    val biometricFingerprintName: String = "Primary Thumb",
    val biometricHardwareKeyId: String = "",
    val biometricEnrolledDate: String = "",
    val biometricSecurityLevel: String = "Class 3 Hardware Biometric"
)

@Entity(tableName = "customers")
data class Customer(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val companyName: String,
    val contactPerson: String,
    val vatNumber: String = "",
    val registrationNumber: String = "",
    val phone: String = "",
    val email: String = "",
    val physicalAddress: String = "",
    val billingAddress: String = "",
    val gpsLocation: String = "",
    val accountNumber: String = "",
    val creditLimit: Double = 0.0,
    val paymentTerms: String = "",
    val notes: String = ""
)

data class JobPart(
    val partName: String,
    val partNumber: String = "",
    val quantity: Double,
    val unitCost: Double,
    val lineTotal: Double
)

@Entity(tableName = "job_cards")
data class JobCard(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val jobNumber: String,
    val date: String,
    val customerId: Int,
    val customerName: String,
    val quoteNumber: String = "",
    val poNumber: String = "",
    val callOutTo: String = "",
    val calledOutBy: String = "",
    val vehicleRegistration: String = "",
    val isEmergency: Boolean = false,
    val timeStarted: String = "",
    val timeFinished: String = "",
    val travelDistance: Double = 0.0,
    val labourHours: Double = 0.0,
    val descriptionOfWork: String = "",
    val partsUsed: List<JobPart> = emptyList(),
    val subtotal: Double = 0.0,
    val vat: Double = 0.0,
    val grandTotal: Double = 0.0,
    val customerSignaturePath: String? = null,
    val technicianSignaturePath: String? = null,
    val technicianName: String = "",
    val notes: String = "",
    val status: String = "Pending", // Pending, In Progress, Completed, Cancelled
    val photoPaths: List<String> = emptyList(),
    val photoLabels: List<String> = emptyList(),
    val timestamp: Long = System.currentTimeMillis()
)

data class QuoteItem(
    val description: String,
    val quantity: Double,
    val unitPrice: Double,
    val lineTotal: Double
)

@Entity(tableName = "quotes")
data class Quote(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val quoteNumber: String,
    val date: String,
    val expiryDate: String = "",
    val customerId: Int,
    val customerName: String,
    val poNumber: String = "",
    val vehicleRegistration: String = "",
    val items: List<QuoteItem> = emptyList(),
    val subtotal: Double = 0.0,
    val vat: Double = 0.0,
    val total: Double = 0.0,
    val termsAndConditions: String = "",
    val status: String = "Awaiting Approval", // Awaiting Approval, Approved, Invoiced, Expired
    val customerSignaturePath: String? = null,
    val technicianSignaturePath: String? = null,
    val photoPaths: List<String> = emptyList(),
    val photoLabels: List<String> = emptyList()
)

data class InvoiceItem(
    val description: String,
    val quantity: Double,
    val unitPrice: Double,
    val lineTotal: Double
)

@Entity(tableName = "invoices")
data class Invoice(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val invoiceNumber: String,
    val invoiceDate: String,
    val dueDate: String = "",
    val customerId: Int,
    val customerName: String,
    val jobCardReference: String = "",
    val poNumber: String = "",
    val vehicleRegistration: String = "",
    val items: List<InvoiceItem> = emptyList(),
    val labourCost: Double = 0.0,
    val travelCost: Double = 0.0,
    val callOutFee: Double = 0.0,
    val materialsCost: Double = 0.0,
    val discount: Double = 0.0,
    val subtotal: Double = 0.0,
    val vat: Double = 0.0,
    val total: Double = 0.0,
    val balanceDue: Double = 0.0,
    val status: String = "Unpaid", // Unpaid, Paid, Partially Paid
    val customerSignaturePath: String? = null,
    val technicianSignaturePath: String? = null,
    val photoPaths: List<String> = emptyList(),
    val photoLabels: List<String> = emptyList()
)

@Entity(tableName = "payments_received")
data class PaymentReceived(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val referenceNumber: String,
    val receiptNumber: String,
    val amount: Double,
    val date: String,
    val paymentMethod: String, // Cash, EFT, Card, Online
    val invoiceId: Int = 0,
    val invoiceNumber: String = "",
    val proofOfPaymentPath: String? = null,
    val notes: String = ""
)

@Entity(tableName = "inventory")
data class InventoryItem(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val partName: String,
    val partNumber: String = "",
    val stockLevel: Int = 0,
    val lowStockThreshold: Int = 5,
    val purchaseCost: Double = 0.0,
    val sellingPrice: Double = 0.0,
    val supplierName: String = ""
)

data class CompanySettings(
    val companyName: String = "Strativa Consulting (Pty) Ltd",
    val vatNumber: String = "4980291032",
    val regNumber: String = "2018/392019/07",
    val phone: String = "+27 11 802 4500",
    val email: String = "accounts@strativa.co.za",
    val website: String = "www.strativaconsulting.co.za",
    val address: String = "Building 4, Sandton Tech Park, Sandton, 2196",
    val bankName: String = "First National Bank (FNB)",
    val bankAccount: String = "62810492019",
    val branchCode: String = "250655",
    val jobCardPrefix: String = "JOB",
    val quotePrefix: String = "QT",
    val invoicePrefix: String = "INV",
    val logoPath: String = "",
    val templateStyle: String = "Enterprise Modern",
    val primaryColorHex: String = "#0284C7",
    val termsAndConditions: String = "Payment strictly within 30 days. All equipment remains Strativa property until paid in full.",
    val footerTagline: String = "STRATEGIC DESIGN  |  MEASURABLE RESULTS"
)
