package com.example.data.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(tableName = "companies")
data class CompanyEntity(
    @PrimaryKey val id: String = "DEFAULT_COMPANY",
    val companyName: String = "Strativa Consulting (Pty) Ltd",
    val tradingName: String = "Strativa Consulting",
    val legalName: String = "Strativa Consulting Proprietary Limited",
    val registrationNumber: String = "2018/392019/07",
    val vatNumber: String = "4980291032",
    val taxNumber: String = "9820192011",
    val companyType: String = "Private Company",
    val industry: String = "Field Service & Strategic Engineering",
    val email: String = "accounts@strativa.co.za",
    val phone: String = "+27 11 802 4500",
    val mobile: String = "+27 82 555 0192",
    val whatsapp: String = "+27 82 555 0192",
    val website: String = "www.strativaconsulting.co.za",
    val logoUri: String? = null,
    val logoUrl: String? = null,
    val addressLine1: String = "Building 4, Sandton Tech Park",
    val addressLine2: String = "128 Rivonia Road",
    val suburb: String = "Sandton",
    val city: String = "Johannesburg",
    val province: String = "Gauteng",
    val postalCode: String = "2196",
    val country: String = "South Africa",
    val latitude: Double = -26.1076,
    val longitude: Double = 28.0567,
    val timezone: String = "Africa/Johannesburg",
    val currency: String = "ZAR",
    val locale: String = "en-ZA",
    val financialYearStart: String = "01 March",
    val isActive: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "company_profiles")
data class CompanyProfileEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val companyId: String = "DEFAULT_COMPANY",
    val companyDescription: String = "Enterprise Field Service Management, Technical Asset Operations & Billing",
    val businessDescription: String = "Strategic Engineering & Field Operations Consulting",
    val primaryContactName: String = "Director of Operations",
    val primaryContactPhone: String = "+27 11 802 4500",
    val primaryContactEmail: String = "info@strativa.co.za",
    val supportEmail: String = "support@strativa.co.za",
    val supportPhone: String = "+27 11 802 4501",
    val website: String = "https://www.strativaconsulting.co.za",
    val facebook: String = "https://facebook.com/strativaconsulting",
    val instagram: String = "https://instagram.com/strativaconsulting",
    val linkedin: String = "https://linkedin.com/company/strativaconsulting",
    val defaultPaymentTerms: String = "30 Days Net",
    val defaultQuoteValidityDays: Int = 30,
    val defaultTaxRate: Double = 15.0, // 15% VAT in South Africa
    val invoiceFooter: String = "Thank you for choosing Strativa Consulting. Banking details listed above.",
    val quoteFooter: String = "Quote valid for 30 days from date of issue. Subject to standard terms.",
    val statementFooter: String = "Please ensure payment reflects within agreed credit terms.",
    val termsAndConditions: String = "Payment strictly within 30 days. All equipment and parts remain Strativa property until paid in full.",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "company_bank_accounts")
data class CompanyBankAccountEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val companyId: String = "DEFAULT_COMPANY",
    val bankName: String = "First National Bank (FNB)",
    val accountName: String = "Strativa Consulting (Pty) Ltd",
    val accountNumber: String = "62810492019",
    val branchName: String = "Corporate Sandton",
    val branchCode: String = "250655",
    val accountType: String = "Cheque Account",
    val swiftCode: String = "FIRNZAJJ",
    val iban: String = "",
    val isPrimary: Boolean = true,
    val isActive: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "company_contacts")
data class CompanyContactEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val companyId: String = "DEFAULT_COMPANY",
    val name: String,
    val position: String = "Director",
    val phone: String = "",
    val mobile: String = "",
    val whatsapp: String = "",
    val email: String = "",
    val isPrimary: Boolean = false
)

@Entity(tableName = "company_documents")
data class CompanyDocumentEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val companyId: String = "DEFAULT_COMPANY",
    val title: String,
    val documentType: String = "REGISTRATION", // REGISTRATION, VAT_CERT, TAX_CLEARANCE, COMPLIANCE
    val localUri: String? = null,
    val remoteUrl: String? = null,
    val fileSize: Long = 0L,
    val uploadStatus: String = "COMPLETED",
    val createdAt: Long = System.currentTimeMillis()
)
