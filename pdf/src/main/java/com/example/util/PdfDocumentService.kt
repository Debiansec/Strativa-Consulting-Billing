package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import com.example.data.model.*
import java.io.File
import java.io.FileOutputStream

object PdfDocumentService {

    fun generateJobCardPdf(
        context: Context,
        jobCard: JobCard,
        customer: Customer?,
        outputFile: File,
        companySettings: CompanySettings
    ): File {
        return PdfGenerator.generateJobCardPdf(context, jobCard, customer, outputFile, companySettings)
    }

    fun generateQuotePdf(
        context: Context,
        quote: Quote,
        customer: Customer?,
        outputFile: File,
        companySettings: CompanySettings
    ): File {
        return PdfGenerator.generateQuotePdf(context, quote, customer, outputFile, companySettings)
    }

    fun generateInvoicePdf(
        context: Context,
        invoice: Invoice,
        customer: Customer?,
        outputFile: File,
        companySettings: CompanySettings
    ): File {
        return PdfGenerator.generateInvoicePdf(context, invoice, customer, outputFile, companySettings)
    }

    fun generateSamplePreviewPdf(
        context: Context,
        docType: String,
        settings: CompanySettings
    ): File {
        val cacheDir = context.cacheDir
        val sampleFile = File(cacheDir, "sample_preview_${docType.lowercase()}.pdf")

        val sampleCustomer = Customer(
            id = 999,
            companyName = "AeroTech Solutions Ltd",
            contactPerson = "David Vance",
            email = "d.vance@aerotech.co.za",
            phone = "+27 82 555 1234",
            physicalAddress = "74 Executive Parkway, Waterfall City, Midrand, 2090",
            vatNumber = "4810293011"
        )

        when (docType.lowercase()) {
            "quote" -> {
                val sampleQuote = Quote(
                    id = 999,
                    quoteNumber = "${settings.quotePrefix.ifEmpty { "QT" }}0042",
                    customerId = 999,
                    customerName = "AeroTech Solutions Ltd",
                    date = "2026-07-23",
                    expiryDate = "2026-08-23",
                    status = "Awaiting Approval",
                    items = listOf(
                        QuoteItem("High-Capacity Fiber Gateway Maintenance", 2.0, 2450.0, 4900.0),
                        QuoteItem("Enterprise Security Router Calibration", 1.0, 3850.0, 3850.0),
                        QuoteItem("On-Site Specialist Technical Consultation", 4.0, 950.0, 3800.0)
                    ),
                    subtotal = 12550.0,
                    vat = 1882.5,
                    total = 14432.5,
                    termsAndConditions = settings.termsAndConditions
                )
                return generateQuotePdf(context, sampleQuote, sampleCustomer, sampleFile, settings)
            }
            "invoice" -> {
                val sampleInvoice = Invoice(
                    id = 999,
                    invoiceNumber = "${settings.invoicePrefix.ifEmpty { "INV" }}0088",
                    jobCardReference = "${settings.jobCardPrefix.ifEmpty { "JOB" }}0012",
                    poNumber = "PO-88201",
                    customerId = 999,
                    customerName = "AeroTech Solutions Ltd",
                    invoiceDate = "2026-07-23",
                    dueDate = "2026-08-22",
                    status = "Unpaid",
                    callOutFee = 850.0,
                    labourCost = 3200.0,
                    travelCost = 450.0,
                    items = listOf(
                        InvoiceItem("Industrial Power Surge Protection Module", 2.0, 1200.0, 2400.0),
                        InvoiceItem("Cat6A Shielded Backbone Cable Assembly", 50.0, 45.0, 2250.0)
                    ),
                    subtotal = 9150.0,
                    vat = 1372.5,
                    total = 10522.5
                )
                return generateInvoicePdf(context, sampleInvoice, sampleCustomer, sampleFile, settings)
            }
            else -> {
                val sampleJobCard = JobCard(
                    id = 999,
                    jobNumber = "${settings.jobCardPrefix.ifEmpty { "JOB" }}0012",
                    customerId = 999,
                    customerName = "AeroTech Solutions Ltd",
                    technicianName = "Jacques van der Merwe",
                    date = "2026-07-23",
                    timeStarted = "08:30",
                    timeFinished = "12:45",
                    travelDistance = 42.0,
                    descriptionOfWork = "Primary fiber gateway packet loss fix & power module replacement. Tested under full load with baseline latency < 2ms.",
                    partsUsed = listOf(
                        JobPart("Power Module 24V 10A", "PWR-2410", 1.0, 1200.0, 1200.0),
                        JobPart("Fiber Patch Lead 3m LC-LC", "FIB-LCLC3", 2.0, 180.0, 360.0)
                    ),
                    subtotal = 1560.0,
                    vat = 234.0,
                    grandTotal = 1794.0,
                    notes = "System tested under full load. Baseline latency < 2ms.",
                    status = "Completed"
                )
                return generateJobCardPdf(context, sampleJobCard, sampleCustomer, sampleFile, settings)
            }
        }
    }

    fun renderPdfPageToBitmap(
        pdfFile: File,
        pageIndex: Int = 0,
        renderScale: Float = 2.0f
    ): Bitmap? {
        if (!pdfFile.exists() || pdfFile.length() == 0L) return null
        return try {
            val fileDescriptor = ParcelFileDescriptor.open(pdfFile, ParcelFileDescriptor.MODE_READ_ONLY)
            val renderer = PdfRenderer(fileDescriptor)
            if (renderer.pageCount == 0) {
                renderer.close()
                fileDescriptor.close()
                return null
            }
            val safeIndex = pageIndex.coerceIn(0, renderer.pageCount - 1)
            val page = renderer.openPage(safeIndex)
            val width = (page.width * renderScale).toInt()
            val height = (page.height * renderScale).toInt()
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
            page.close()
            renderer.close()
            fileDescriptor.close()
            bitmap
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    fun saveCustomLogoFromUri(context: Context, imageUri: Uri): String? {
        return try {
            val inputStream = context.contentResolver.openInputStream(imageUri) ?: return null
            val destFile = File(context.filesDir, "custom_strativa_logo_${System.currentTimeMillis()}.jpg")
            FileOutputStream(destFile).use { outputStream ->
                inputStream.copyTo(outputStream)
            }
            inputStream.close()
            destFile.absolutePath
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
}
