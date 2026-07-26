package com.example.util

import android.content.Context
import android.graphics.*
import android.graphics.pdf.PdfDocument
import com.example.core.R
import com.example.data.model.*
import java.io.File
import java.io.FileOutputStream

object PdfGenerator {

    fun generateJobCardPdf(context: Context, jobCard: JobCard, customer: Customer?, outputFile: File, companySettings: CompanySettings? = null): File {
        val document = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create() // A4 Size
        val page = document.startPage(pageInfo)
        val canvas = page.canvas

        drawProfessionalBorderAndHeader(canvas, "Call-Out Form: ${jobCard.jobNumber}", companySettings, context)
        drawCallOutDetailsGrid(canvas, jobCard, customer)
        drawNoticeBox(canvas)
        val nextY = drawTableSection(canvas, jobCard.partsUsed.map { 
            TableRow(it.partName, it.partNumber, it.quantity, it.unitCost, it.lineTotal)
        }, jobCard.subtotal, jobCard.vat, jobCard.grandTotal)
        
        drawNotesBox(canvas, jobCard.notes, nextY)
        val photoY = drawPhotosSection(canvas, jobCard.photoPaths, jobCard.photoLabels, nextY + 80f)
        drawSignatures(canvas, jobCard.customerSignaturePath, jobCard.technicianSignaturePath, photoY + 10f)
        drawFooter(canvas, companySettings)

        document.finishPage(page)
        FileOutputStream(outputFile).use { out ->
            document.writeTo(out)
        }
        document.close()
        return outputFile
    }

    fun generateQuotePdf(context: Context, quote: Quote, customer: Customer?, outputFile: File, companySettings: CompanySettings? = null): File {
        val document = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = document.startPage(pageInfo)
        val canvas = page.canvas

        drawProfessionalBorderAndHeader(canvas, "Quote: ${quote.quoteNumber}", companySettings, context)
        drawQuoteDetailsGrid(canvas, quote, customer)
        drawNoticeBox(canvas)
        val nextY = drawTableSection(canvas, quote.items.map { 
            TableRow(it.description, "", it.quantity, it.unitPrice, it.lineTotal)
        }, quote.subtotal, quote.vat, quote.total)

        drawNotesBox(canvas, quote.termsAndConditions, nextY)
        val photoY = drawPhotosSection(canvas, quote.photoPaths, quote.photoLabels, nextY + 80f)
        drawSignatures(canvas, quote.customerSignaturePath, quote.technicianSignaturePath, photoY + 10f)
        drawFooter(canvas, companySettings)

        document.finishPage(page)
        FileOutputStream(outputFile).use { out ->
            document.writeTo(out)
        }
        document.close()
        return outputFile
    }

    fun generateInvoicePdf(context: Context, invoice: Invoice, customer: Customer?, outputFile: File, companySettings: CompanySettings? = null): File {
        val document = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = document.startPage(pageInfo)
        val canvas = page.canvas

        drawProfessionalBorderAndHeader(canvas, "Tax Invoice: ${invoice.invoiceNumber}", companySettings, context)
        drawInvoiceDetailsGrid(canvas, invoice, customer, companySettings)
        drawNoticeBox(canvas)
        
        val tableRows = mutableListOf<TableRow>()
        
        if (invoice.callOutFee > 0) {
            tableRows.add(TableRow("Call-Out Fee", "", 1.0, invoice.callOutFee, invoice.callOutFee))
        }
        if (invoice.labourCost > 0) {
            tableRows.add(TableRow("Labour Charges", "", 1.0, invoice.labourCost, invoice.labourCost))
        }
        if (invoice.travelCost > 0) {
            tableRows.add(TableRow("Travel Charges", "", 1.0, invoice.travelCost, invoice.travelCost))
        }
        
        invoice.items.forEach { 
            tableRows.add(TableRow(it.description, "", it.quantity, it.unitPrice, it.lineTotal))
        }

        val nextY = drawTableSection(canvas, tableRows, invoice.subtotal, invoice.vat, invoice.total)
        val poNote = if (invoice.poNumber.isNotBlank()) " | PO Number: ${invoice.poNumber}" else ""
        drawNotesBox(canvas, "Invoice Reference: ${invoice.jobCardReference}$poNote. Please settle within terms.", nextY)
        val photoY = drawPhotosSection(canvas, invoice.photoPaths, invoice.photoLabels, nextY + 80f)
        drawSignatures(canvas, invoice.customerSignaturePath, invoice.technicianSignaturePath, photoY + 10f)
        drawFooter(canvas, companySettings)

        document.finishPage(page)
        FileOutputStream(outputFile).use { out ->
            document.writeTo(out)
        }
        document.close()
        return outputFile
    }

    data class TableRow(
        val description: String,
        val partNumber: String,
        val qty: Double,
        val unitCost: Double,
        val total: Double
    )

    private fun parsePrimaryColor(hex: String?): Int {
        if (hex.isNullOrEmpty()) return Color.rgb(2, 132, 199)
        return try {
            Color.parseColor(hex)
        } catch (e: Exception) {
            Color.rgb(2, 132, 199)
        }
    }

    private fun drawProfessionalBorderAndHeader(canvas: Canvas, title: String, companySettings: CompanySettings? = null, context: Context? = null) {
        val primaryAccentColor = parsePrimaryColor(companySettings?.primaryColorHex)

        val borderPaint = Paint().apply {
            color = Color.BLACK
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }
        canvas.drawRect(20f, 20f, 575f, 822f, borderPaint)
        canvas.drawLine(20f, 115f, 575f, 115f, borderPaint)

        var logoDrawn = false

        val customLogoPath = companySettings?.logoPath
        if (!customLogoPath.isNullOrEmpty()) {
            val logoFile = File(customLogoPath)
            if (logoFile.exists()) {
                try {
                    val bitmap = BitmapFactory.decodeFile(logoFile.absolutePath)
                    if (bitmap != null) {
                        val maxW = 85f
                        val maxH = 80f
                        val scale = minOf(maxW / bitmap.width.toFloat(), maxH / bitmap.height.toFloat())
                        val drawW = bitmap.width.toFloat() * scale
                        val drawH = bitmap.height.toFloat() * scale
                        val drawLeft = 25f + (maxW - drawW) / 2f
                        val drawTop = 25f + (maxH - drawH) / 2f
                        val destRect = RectF(drawLeft, drawTop, drawLeft + drawW, drawTop + drawH)

                        canvas.drawBitmap(bitmap, null, destRect, Paint().apply {
                            isFilterBitmap = true
                            isAntiAlias = true
                        })
                        logoDrawn = true
                    }
                } catch (e: Exception) {
                    logoDrawn = false
                }
            }
        }

        if (!logoDrawn) {
            val logoPaint = Paint().apply {
                color = primaryAccentColor
                style = Paint.Style.FILL
                isAntiAlias = true
            }

            val path1 = Path().apply {
                moveTo(35f, 30f)
                lineTo(105f, 30f)
                lineTo(35f, 55f)
                close()
            }
            canvas.drawPath(path1, logoPaint)

            val path2 = Path().apply {
                moveTo(35f, 62f)
                lineTo(105f, 75f)
                lineTo(105f, 85f)
                lineTo(35f, 72f)
                close()
            }
            canvas.drawPath(path2, logoPaint)

            val path3 = Path().apply {
                moveTo(35f, 105f)
                lineTo(105f, 80f)
                lineTo(105f, 105f)
                close()
            }
            canvas.drawPath(path3, logoPaint)
        }

        val compName = companySettings?.companyName?.ifEmpty { "Strativa Consulting" } ?: "Strativa Consulting"
        val textPaint = Paint().apply {
            color = Color.BLACK
            textSize = 18f
            typeface = Typeface.create("sans-serif-condensed", Typeface.BOLD)
            isAntiAlias = true
        }
        canvas.drawText(compName.replace("...", ""), 115f, 65f, textPaint)

        val subTextPaint = Paint().apply {
            color = Color.BLACK
            textSize = 9f
            typeface = Typeface.create("sans-serif", Typeface.NORMAL)
            letterSpacing = 0.3f
            isAntiAlias = true
        }
        val subName = "PROFESSIONAL FIELD SERVICES"
        canvas.drawText(subName, 115f, 85f, subTextPaint)

        val rightInfoPaint = Paint().apply {
            color = Color.BLACK
            textSize = 7.5f
            typeface = Typeface.create("sans-serif", Typeface.NORMAL)
            isAntiAlias = true
        }

        val phone = companySettings?.phone?.ifEmpty { "+27 72 435 4808" } ?: "+27 72 435 4808"
        val email = companySettings?.email?.ifEmpty { "jacques@strativaconsulting.co.za" } ?: "jacques@strativaconsulting.co.za"
        val website = companySettings?.website?.ifEmpty { "www.strativaconsulting.co.za" } ?: "www.strativaconsulting.co.za"
        val reg = companySettings?.regNumber?.ifEmpty { "2026/322200/07" } ?: "2026/322200/07"

        canvas.drawText(truncateText(phone, 28), 415f, 40f, rightInfoPaint)
        canvas.drawText(truncateText(email, 32), 415f, 55f, rightInfoPaint)
        canvas.drawText(truncateText(website, 32), 415f, 70f, rightInfoPaint)
        
        canvas.drawLine(410f, 80f, 565f, 80f, Paint().apply { color = Color.GRAY; strokeWidth = 0.5f })
        
        val regPaint = Paint().apply {
            color = Color.GRAY
            textSize = 6.5f
            typeface = Typeface.create("sans-serif", Typeface.NORMAL)
            isAntiAlias = true
        }
        canvas.drawText("STRATEGIC DESIGN  |  MEASURABLE RESULTS", 415f, 92f, regPaint)
        canvas.drawText("Reg. $reg", 415f, 104f, regPaint)

        val bannerPaint = Paint().apply {
            color = Color.rgb(220, 225, 230)
            style = Paint.Style.FILL
        }
        canvas.drawRect(20f, 115f, 575f, 135f, bannerPaint)
        canvas.drawRect(20f, 115f, 575f, 135f, borderPaint)

        val titlePaint = Paint().apply {
            color = Color.BLACK
            textSize = 12f
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            isAntiAlias = true
        }
        val titleWidth = titlePaint.measureText(title)
        canvas.drawText(title, (595f - titleWidth) / 2f, 129f, titlePaint)
    }

    private fun drawCallOutDetailsGrid(canvas: Canvas, jobCard: JobCard, customer: Customer?) {
        val paint = Paint().apply {
            color = Color.BLACK
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        val textPaint = Paint().apply {
            color = Color.BLACK
            textSize = 8.5f
            typeface = Typeface.create("sans-serif", Typeface.NORMAL)
            isAntiAlias = true
        }
        val textBoldPaint = Paint().apply {
            color = Color.BLACK
            textSize = 8.5f
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            isAntiAlias = true
        }

        canvas.drawRect(20f, 135f, 575f, 155f, paint)
        canvas.drawLine(350f, 135f, 350f, 155f, paint)
        canvas.drawText("Date:", 25f, 148f, textBoldPaint)
        canvas.drawText(jobCard.date, 80f, 148f, textPaint)
        canvas.drawText("Quote Num:", 355f, 148f, textBoldPaint)
        canvas.drawText(jobCard.quoteNumber.ifEmpty { "N/A" }, 430f, 148f, textPaint)

        canvas.drawRect(20f, 155f, 575f, 175f, paint)
        canvas.drawText("Call-Out To:", 25f, 168f, textBoldPaint)
        val customerLabel = customer?.let { "${it.companyName} (${it.contactPerson})" } ?: jobCard.customerName
        canvas.drawText(customerLabel, 90f, 168f, textPaint)

        canvas.drawRect(20f, 175f, 575f, 195f, paint)
        canvas.drawText("Called out by:", 25f, 188f, textBoldPaint)
        canvas.drawText(jobCard.calledOutBy.ifEmpty { "Customer Representative" }, 100f, 188f, textPaint)

        canvas.drawRect(20f, 195f, 575f, 215f, paint)
        canvas.drawLine(350f, 195f, 350f, 215f, paint)
        canvas.drawText("Call-Out Type - Normal / Emergency:", 25f, 208f, textBoldPaint)
        canvas.drawText(if (jobCard.isEmergency) "EMERGENCY" else "NORMAL", 195f, 208f, textPaint)
        canvas.drawText("Registration:", 355f, 208f, textBoldPaint)
        canvas.drawText(jobCard.vehicleRegistration.ifEmpty { "N/A" }, 430f, 208f, textPaint)

        canvas.drawRect(20f, 215f, 575f, 235f, paint)
        canvas.drawLine(350f, 215f, 350f, 235f, paint)
        canvas.drawText("Time Start:", 25f, 228f, textBoldPaint)
        canvas.drawText(jobCard.timeStarted, 90f, 228f, textPaint)
        canvas.drawText("Time End:", 355f, 228f, textBoldPaint)
        canvas.drawText(jobCard.timeFinished, 430f, 228f, textPaint)

        canvas.drawRect(20f, 235f, 575f, 255f, paint)
        canvas.drawLine(350f, 235f, 350f, 255f, paint)
        canvas.drawText("Distance travelled outside 50km:", 25f, 248f, textBoldPaint)
        val outsideDist = (jobCard.travelDistance - 50.0).coerceAtLeast(0.0)
        canvas.drawText(String.format("%.1f km", outsideDist), 195f, 248f, textPaint)
        canvas.drawText("Total Travel Distance:", 355f, 248f, textBoldPaint)
        canvas.drawText(String.format("%.1f km", jobCard.travelDistance), 470f, 248f, textPaint)
    }

    private fun drawQuoteDetailsGrid(canvas: Canvas, quote: Quote, customer: Customer?) {
        val paint = Paint().apply {
            color = Color.BLACK
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        val textPaint = Paint().apply {
            color = Color.BLACK
            textSize = 8.5f
            isAntiAlias = true
        }
        val textBoldPaint = Paint().apply {
            color = Color.BLACK
            textSize = 8.5f
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            isAntiAlias = true
        }

        canvas.drawRect(20f, 135f, 575f, 155f, paint)
        canvas.drawLine(350f, 135f, 350f, 155f, paint)
        canvas.drawText("Date:", 25f, 148f, textBoldPaint)
        canvas.drawText(quote.date, 80f, 148f, textPaint)
        canvas.drawText("Quote Number:", 355f, 148f, textBoldPaint)
        canvas.drawText(quote.quoteNumber, 435f, 148f, textPaint)

        canvas.drawRect(20f, 155f, 575f, 175f, paint)
        canvas.drawText("Quote Prepared For:", 25f, 168f, textBoldPaint)
        val customerLabel = customer?.let { "${it.companyName} (${it.contactPerson})" } ?: quote.customerName
        canvas.drawText(customerLabel, 135f, 168f, textPaint)

        canvas.drawRect(20f, 175f, 575f, 195f, paint)
        canvas.drawLine(350f, 175f, 350f, 195f, paint)
        canvas.drawText("Account No:", 25f, 188f, textBoldPaint)
        canvas.drawText(customer?.accountNumber?.ifEmpty { "N/A" } ?: "N/A", 90f, 188f, textPaint)
        canvas.drawText("Expiry Date:", 355f, 188f, textBoldPaint)
        canvas.drawText(quote.expiryDate, 430f, 188f, textPaint)

        canvas.drawRect(20f, 195f, 575f, 215f, paint)
        canvas.drawLine(350f, 195f, 350f, 215f, paint)
        canvas.drawText("Vehicle Registration:", 25f, 208f, textBoldPaint)
        canvas.drawText(quote.vehicleRegistration.ifEmpty { "N/A" }, 130f, 208f, textPaint)
        canvas.drawText("Scope of Work:", 355f, 208f, textBoldPaint)
        canvas.drawText("Field Equipment Service", 430f, 208f, textPaint)

        canvas.drawRect(20f, 215f, 575f, 255f, paint)
        canvas.drawText("Billing Terms & Conditions:", 25f, 230f, textBoldPaint)
        canvas.drawText("Quotes valid for 30 days. No VAT applicable.", 25f, 245f, textPaint)
    }

    private fun drawInvoiceDetailsGrid(canvas: Canvas, invoice: Invoice, customer: Customer?, companySettings: CompanySettings? = null) {
        val paint = Paint().apply {
            color = Color.BLACK
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        val textPaint = Paint().apply {
            color = Color.BLACK
            textSize = 8.5f
            isAntiAlias = true
        }
        val textBoldPaint = Paint().apply {
            color = Color.BLACK
            textSize = 8.5f
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            isAntiAlias = true
        }

        canvas.drawRect(20f, 135f, 575f, 155f, paint)
        canvas.drawLine(350f, 135f, 350f, 155f, paint)
        canvas.drawText("Invoice Date:", 25f, 148f, textBoldPaint)
        canvas.drawText(invoice.invoiceDate, 90f, 148f, textPaint)
        canvas.drawText("Invoice Number:", 355f, 148f, textBoldPaint)
        canvas.drawText(invoice.invoiceNumber, 435f, 148f, textPaint)

        canvas.drawRect(20f, 155f, 575f, 175f, paint)
        canvas.drawText("Billed To:", 25f, 168f, textBoldPaint)
        val customerLabel = customer?.let { "${it.companyName} (${it.contactPerson})" } ?: invoice.customerName
        canvas.drawText(customerLabel, 80f, 168f, textPaint)

        canvas.drawRect(20f, 175f, 575f, 195f, paint)
        canvas.drawLine(350f, 175f, 350f, 195f, paint)
        canvas.drawText("Job Card Ref:", 25f, 188f, textBoldPaint)
        canvas.drawText(invoice.jobCardReference.ifEmpty { "N/A" }, 95f, 188f, textPaint)
        canvas.drawText("Payment Due:", 355f, 188f, textBoldPaint)
        canvas.drawText(invoice.dueDate, 430f, 188f, textPaint)

        canvas.drawRect(20f, 195f, 575f, 215f, paint)
        canvas.drawLine(350f, 195f, 350f, 215f, paint)
        canvas.drawText("Client PO No:", 25f, 208f, textBoldPaint)
        canvas.drawText(invoice.poNumber.ifEmpty { "N/A" }, 95f, 208f, textPaint)
        canvas.drawText("Vehicle Reg / VAT:", 355f, 208f, textBoldPaint)
        val regVatLabel = buildString {
            if (invoice.vehicleRegistration.isNotBlank()) append("${invoice.vehicleRegistration} ")
            if (!customer?.vatNumber.isNullOrEmpty()) append("(VAT: ${customer?.vatNumber})")
        }.ifEmpty { "N/A" }
        canvas.drawText(regVatLabel, 445f, 208f, textPaint)

        val compName = (companySettings?.companyName?.ifEmpty { "Strativa Consulting" } ?: "Strativa Consulting").replace("...", "")
        val bankName = companySettings?.bankName?.ifEmpty { "First National Bank (FNB)" } ?: "First National Bank (FNB)"
        val bankAcc = companySettings?.bankAccount?.ifEmpty { "62810492019" } ?: "62810492019"
        val branch = companySettings?.branchCode?.ifEmpty { "250655" } ?: "250655"

        canvas.drawRect(20f, 215f, 575f, 255f, paint)
        canvas.drawText("$compName Bank Account Details:", 25f, 230f, textBoldPaint)
        canvas.drawText("$bankName  |  Account Number: $bankAcc  |  Branch Code: $branch", 25f, 245f, textPaint)
    }

    private fun drawPhotosSection(canvas: Canvas, photoPaths: List<String>, photoLabels: List<String>, startY: Float): Float {
        if (photoPaths.isEmpty()) return startY

        val paint = Paint().apply {
            color = Color.BLACK
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        val headerPaint = Paint().apply {
            color = Color.rgb(220, 225, 230)
            style = Paint.Style.FILL
        }
        val textPaint = Paint().apply {
            color = Color.BLACK
            textSize = 7.5f
            typeface = Typeface.create("sans-serif", Typeface.NORMAL)
            isAntiAlias = true
        }
        val textBoldPaint = Paint().apply {
            color = Color.BLACK
            textSize = 8f
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            isAntiAlias = true
        }

        val bannerY = startY + 5f
        canvas.drawRect(20f, bannerY, 575f, bannerY + 16f, headerPaint)
        canvas.drawRect(20f, bannerY, 575f, bannerY + 16f, paint)
        canvas.drawText("Site Photo Attachments & Visual Logs (${photoPaths.size}):", 25f, bannerY + 11f, textBoldPaint)

        val photosY = bannerY + 20f
        val photoWidth = 75f
        val photoHeight = 55f
        var currentX = 25f

        for (i in photoPaths.indices) {
            if (currentX + photoWidth > 570f) break
            val path = photoPaths[i]
            val label = if (i < photoLabels.size) photoLabels[i] else "Photo ${i + 1}"
            val file = File(path)
            if (file.exists()) {
                val bitmap = BitmapFactory.decodeFile(file.absolutePath)
                if (bitmap != null) {
                    val boxRect = RectF(currentX, photosY, currentX + photoWidth, photosY + photoHeight)
                    canvas.drawRect(boxRect, paint)

                    val scale = minOf(photoWidth / bitmap.width.toFloat(), photoHeight / bitmap.height.toFloat())
                    val drawW = bitmap.width.toFloat() * scale
                    val drawH = bitmap.height.toFloat() * scale
                    val drawLeft = currentX + (photoWidth - drawW) / 2f
                    val drawTop = photosY + (photoHeight - drawH) / 2f
                    val destRect = RectF(drawLeft, drawTop, drawLeft + drawW, drawTop + drawH)

                    canvas.drawBitmap(bitmap, null, destRect, Paint().apply { isFilterBitmap = true; isAntiAlias = true })
                    canvas.drawText(truncateText(label, 14), currentX, photosY + photoHeight + 10f, textPaint)
                }
            }
            currentX += photoWidth + 12f
        }

        return photosY + photoHeight + 15f
    }

    private fun drawNoticeBox(canvas: Canvas) {
        val paint = Paint().apply {
            color = Color.BLACK
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        canvas.drawRect(20f, 265f, 575f, 325f, paint)

        val textPaint = Paint().apply {
            color = Color.BLACK
            textSize = 8f
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            isAntiAlias = true
        }

        canvas.drawText("Call-out fees: R500,00 minimum depending on distance to client.", 25f, 280f, textPaint)
        canvas.drawText("Emergency Call-out R750,00 minimum depending on distance to client.", 25f, 292f, textPaint)
        canvas.drawText("Travel fee of R8,50 per km will be charged if the call-out exceeds a 50km radius.", 25f, 304f, textPaint)
        canvas.drawText("Any parts required will be quoted for and installed as per the SLA Agreement.", 25f, 316f, textPaint)
    }

    private fun drawTableSection(canvas: Canvas, items: List<TableRow>, subtotal: Double, vat: Double, total: Double): Float {
        val paint = Paint().apply {
            color = Color.BLACK
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        val headerPaint = Paint().apply {
            color = Color.rgb(240, 242, 245)
            style = Paint.Style.FILL
        }
        val textPaint = Paint().apply {
            color = Color.BLACK
            textSize = 8f
            typeface = Typeface.create("sans-serif", Typeface.NORMAL)
            isAntiAlias = true
        }
        val textBoldPaint = Paint().apply {
            color = Color.BLACK
            textSize = 8f
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            isAntiAlias = true
        }

        val startY = 335f
        val rowHeight = 20f

        canvas.drawRect(20f, startY, 575f, startY + rowHeight, headerPaint)
        canvas.drawRect(20f, startY, 575f, startY + rowHeight, paint)

        canvas.drawLine(50f, startY, 50f, startY + rowHeight, paint)
        canvas.drawLine(250f, startY, 250f, startY + rowHeight, paint)
        canvas.drawLine(380f, startY, 380f, startY + rowHeight, paint)
        canvas.drawLine(440f, startY, 440f, startY + rowHeight, paint)
        canvas.drawLine(480f, startY, 480f, startY + rowHeight, paint)

        canvas.drawText("Num.", 23f, startY + 14f, textBoldPaint)
        canvas.drawText("Description of work", 55f, startY + 14f, textBoldPaint)
        canvas.drawText("Parts used / Part #", 255f, startY + 14f, textBoldPaint)
        canvas.drawText("Unit Cost", 385f, startY + 14f, textBoldPaint)
        canvas.drawText("Qty", 445f, startY + 14f, textBoldPaint)
        canvas.drawText("Total", 485f, startY + 14f, textBoldPaint)

        var currentY = startY + rowHeight
        val displayCount = maxOf(8, items.size)
        for (i in 0 until displayCount) {
            canvas.drawRect(20f, currentY, 575f, currentY + rowHeight, paint)
            canvas.drawLine(50f, currentY, 50f, currentY + rowHeight, paint)
            canvas.drawLine(250f, currentY, 250f, currentY + rowHeight, paint)
            canvas.drawLine(380f, currentY, 380f, currentY + rowHeight, paint)
            canvas.drawLine(440f, currentY, 440f, currentY + rowHeight, paint)
            canvas.drawLine(480f, currentY, 480f, currentY + rowHeight, paint)

            canvas.drawText((i + 1).toString(), 28f, currentY + 14f, textPaint)

            if (i < items.size) {
                val item = items[i]
                canvas.drawText(truncateText(item.description, 40), 55f, currentY + 14f, textPaint)
                canvas.drawText(truncateText(item.partNumber.ifEmpty { "None" }, 25), 255f, currentY + 14f, textPaint)
                canvas.drawText(String.format("R %.2f", item.unitCost), 385f, currentY + 14f, textPaint)
                canvas.drawText(String.format("%.1f", item.qty), 445f, currentY + 14f, textPaint)
                canvas.drawText(String.format("R %.2f", item.total), 485f, currentY + 14f, textPaint)
            }
            currentY += rowHeight
        }

        canvas.drawRect(380f, currentY, 575f, currentY + 30f, paint)
        canvas.drawLine(480f, currentY, 480f, currentY + 30f, paint)
        canvas.drawLine(380f, currentY + 15f, 575f, currentY + 15f, paint)

        canvas.drawText("Subtotal:", 385f, currentY + 11f, textBoldPaint)
        canvas.drawText(String.format("R %.2f", subtotal), 485f, currentY + 11f, textPaint)

        canvas.drawText("Grand Total:", 385f, currentY + 26f, textBoldPaint)
        canvas.drawText(String.format("R %.2f", total), 485f, currentY + 26f, textBoldPaint)

        return currentY + 30f
    }

    private fun drawNotesBox(canvas: Canvas, notes: String, startY: Float) {
        val paint = Paint().apply {
            color = Color.BLACK
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        val headerPaint = Paint().apply {
            color = Color.rgb(220, 225, 230)
            style = Paint.Style.FILL
        }
        val textPaint = Paint().apply {
            color = Color.BLACK
            textSize = 8f
            typeface = Typeface.create("sans-serif", Typeface.NORMAL)
            isAntiAlias = true
        }
        val textBoldPaint = Paint().apply {
            color = Color.BLACK
            textSize = 8.5f
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            isAntiAlias = true
        }

        canvas.drawRect(20f, startY + 10f, 575f, startY + 28f, headerPaint)
        canvas.drawRect(20f, startY + 10f, 575f, startY + 28f, paint)
        canvas.drawText("Notes:", 25f, startY + 22f, textBoldPaint)

        val areaHeight = 55f
        canvas.drawRect(20f, startY + 28f, 575f, startY + 28f + areaHeight, paint)
        canvas.drawLine(20f, startY + 28f + 18f, 575f, startY + 28f + 18f, Paint().apply { color = Color.LTGRAY })
        canvas.drawLine(20f, startY + 28f + 36f, 575f, startY + 28f + 36f, Paint().apply { color = Color.LTGRAY })

        if (notes.isNotEmpty()) {
            val lines = notes.chunked(110)
            for (j in lines.indices) {
                if (j < 3) {
                    canvas.drawText(lines[j], 25f, startY + 42f + (j * 18f), textPaint)
                }
            }
        }
    }

    private fun drawSignatures(canvas: Canvas, customerSigPath: String?, technicianSigPath: String?, startY: Float) {
        val paint = Paint().apply {
            color = Color.BLACK
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        val textBoldPaint = Paint().apply {
            color = Color.BLACK
            textSize = 8f
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            isAntiAlias = true
        }
        val linePaint = Paint().apply {
            color = Color.DKGRAY
            strokeWidth = 0.5f
        }

        canvas.drawLine(25f, startY + 45f, 220f, startY + 45f, linePaint)
        canvas.drawText("Customer Signature & Date", 25f, startY + 56f, textBoldPaint)

        canvas.drawLine(355f, startY + 45f, 550f, startY + 45f, linePaint)
        canvas.drawText("Technician Signature & Date", 355f, startY + 56f, textBoldPaint)

        customerSigPath?.let { path ->
            val file = File(path)
            if (file.exists()) {
                val bitmap = BitmapFactory.decodeFile(file.absolutePath)
                if (bitmap != null) {
                    val maxW = 160f
                    val maxH = 37f
                    val scale = minOf(maxW / bitmap.width.toFloat(), maxH / bitmap.height.toFloat())
                    val drawW = bitmap.width.toFloat() * scale
                    val drawH = bitmap.height.toFloat() * scale
                    val drawLeft = 40f + (maxW - drawW) / 2f
                    val drawTop = startY + 5f + (maxH - drawH) / 2f
                    val destRect = RectF(drawLeft, drawTop, drawLeft + drawW, drawTop + drawH)
                    canvas.drawBitmap(bitmap, null, destRect, Paint().apply { isFilterBitmap = true; isAntiAlias = true })
                }
            }
        }

        technicianSigPath?.let { path ->
            val file = File(path)
            if (file.exists()) {
                val bitmap = BitmapFactory.decodeFile(file.absolutePath)
                if (bitmap != null) {
                    val maxW = 160f
                    val maxH = 37f
                    val scale = minOf(maxW / bitmap.width.toFloat(), maxH / bitmap.height.toFloat())
                    val drawW = bitmap.width.toFloat() * scale
                    val drawH = bitmap.height.toFloat() * scale
                    val drawLeft = 370f + (maxW - drawW) / 2f
                    val drawTop = startY + 5f + (maxH - drawH) / 2f
                    val destRect = RectF(drawLeft, drawTop, drawLeft + drawW, drawTop + drawH)
                    canvas.drawBitmap(bitmap, null, destRect, Paint().apply { isFilterBitmap = true; isAntiAlias = true })
                }
            }
        }
    }

    private fun drawFooter(canvas: Canvas, companySettings: CompanySettings? = null) {
        val primaryAccentColor = parsePrimaryColor(companySettings?.primaryColorHex)
        val bgPaint = Paint().apply {
            color = primaryAccentColor
            style = Paint.Style.FILL
            isAntiAlias = true
        }
        val path = Path().apply {
            moveTo(20f, 790f)
            lineTo(250f, 790f)
            lineTo(280f, 810f)
            lineTo(575f, 810f)
            lineTo(575f, 822f)
            lineTo(20f, 822f)
            close()
        }
        canvas.drawPath(path, bgPaint)

        val textPaint = Paint().apply {
            color = Color.WHITE
            textSize = 8f
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            isAntiAlias = true
        }
        val tagline = companySettings?.footerTagline?.ifEmpty { "STRATEGIC DESIGN  |  MEASURABLE RESULTS" }
            ?: "STRATEGIC DESIGN  |  MEASURABLE RESULTS"
        canvas.drawText(tagline, 30f, 812f, textPaint)
    }

    private fun truncateText(text: String, maxLength: Int): String {
        return if (text.length > maxLength) {
            text.substring(0, maxLength).trimEnd('.', ' ')
        } else {
            text
        }
    }
}
