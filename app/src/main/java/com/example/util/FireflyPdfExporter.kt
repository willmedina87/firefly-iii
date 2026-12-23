package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.data.model.AccountWithBalance
import com.example.data.model.LaunchNature
import com.example.data.model.PdfReportTemplate
import com.example.data.model.ReportSummaryMetrics
import com.example.data.model.SettlementFilter
import com.example.data.model.TransactionDisplay
import com.example.data.model.TransactionType
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream

data class PdfBillingInfo(
    val cardName: String,
    val cardLast4: String = "",
    val holderName: String = "",
    val dueDateBr: String = "",
    val totalCents: Long = 0L,
    val pixKey: String = "",
    val beneficiaryName: String = "",
    val pixCopyPastePayload: String? = null
)

data class PdfExportRequest(
    val template: PdfReportTemplate,
    val transactions: List<TransactionDisplay>,
    val periodLabel: String,
    val filterSummary: String,
    val selectedCard: AccountWithBalance? = null,
    val billingInfo: PdfBillingInfo? = null
)

object FireflyPdfExporter {

    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN_X = 24f
    private const val CONTENT_WIDTH = PAGE_WIDTH - (MARGIN_X * 2)
    private const val FOOTER_LIMIT_Y = PAGE_HEIGHT - 36f

    private val colorCoral = Color.parseColor("#D9463E")
    private val colorEmerald = Color.parseColor("#0B8A5F")
    private val colorBlue = Color.parseColor("#1976B8")
    private val colorInk = Color.parseColor("#0F172A")
    private val colorMuted = Color.parseColor("#64748B")
    private val colorRowAlt = Color.parseColor("#F8FAFC")
    private val colorBoxBg = Color.parseColor("#F1F5F9")
    private val colorDivider = Color.parseColor("#E2E8F0")
    private val colorDotSettled = Color.parseColor("#10B981")
    private val colorDotPending = Color.parseColor("#F59E0B")
    private val colorDotOverdue = Color.parseColor("#EF4444")

    fun suggestedFileName(template: PdfReportTemplate): String {
        val stamp = BrazilianFormatters.formatNowFileStamp()
        return "${template.filePrefix}-Julius-$stamp.pdf"
    }

    fun computeMetrics(items: List<TransactionDisplay>): ReportSummaryMetrics {
        var total = 0L
        var fixed = 0L
        var installment = 0L
        var variable = 0L
        var settled = 0L
        var pending = 0L
        for (item in items) {
            val tx = item.transaction
            val amt = tx.amountCents
            total += amt
            when (tx.launchNature) {
                LaunchNature.FIXED -> fixed += amt
                LaunchNature.INSTALLMENT -> installment += amt
                LaunchNature.VARIABLE -> variable += amt
            }
            if (tx.isSettled) settled += amt else pending += amt
        }
        return ReportSummaryMetrics(
            totalCents = total,
            fixedCents = fixed,
            installmentCents = installment,
            variableCents = variable,
            settledCents = settled,
            pendingCents = pending
        )
    }

    fun writePdfToStream(outputStream: OutputStream, request: PdfExportRequest) {
        val document = PdfDocument()
        try {
            when (request.template) {
                PdfReportTemplate.EXPENSES -> renderTableReport(document, request, colorCoral, "Despesas")
                PdfReportTemplate.INCOMES -> renderTableReport(document, request, colorEmerald, "Receitas")
                PdfReportTemplate.STATEMENT -> renderStatementReport(document, request)
                PdfReportTemplate.CARD_BILLING -> renderCardBillingReport(document, request)
            }
            document.writeTo(outputStream)
            outputStream.flush()
        } finally {
            document.close()
        }
    }

    fun createShareIntent(context: Context, request: PdfExportRequest): Intent {
        val dir = File(context.cacheDir, "pdfs").apply { mkdirs() }
        val file = File(dir, suggestedFileName(request.template))
        FileOutputStream(file).use { out ->
            writePdfToStream(out, request)
        }
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Julius — ${request.template.labelPt}")
            request.billingInfo?.let { billing ->
                putExtra(Intent.EXTRA_TEXT, buildBillingShareMessage(billing, request.periodLabel))
            }
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return Intent.createChooser(shareIntent, "Compartilhar PDF — ${request.template.labelPt}")
    }

    fun buildBillingShareMessage(billing: PdfBillingInfo, periodLabel: String): String {
        val sb = StringBuilder()
        val last4Suffix = if (billing.cardLast4.isNotBlank()) " (final ${billing.cardLast4})" else ""
        sb.append("Fatura ${billing.cardName}$last4Suffix — $periodLabel\n")
        if (billing.holderName.isNotBlank()) {
            sb.append("Titular: ${billing.holderName}\n")
        }
        sb.append("Valor total: ${BrazilianFormatters.formatBrl(billing.totalCents)}\n")
        if (billing.dueDateBr.isNotBlank()) {
            sb.append("Vencimento: ${billing.dueDateBr}\n")
        }
        if (billing.pixKey.isNotBlank()) {
            sb.append("\nChave Pix: ${billing.pixKey}\n")
            if (billing.beneficiaryName.isNotBlank()) {
                sb.append("Recebedor: ${billing.beneficiaryName}\n")
            }
        }
        if (!billing.pixCopyPastePayload.isNullOrBlank()) {
            sb.append("\nPix Copia e Cola:\n${billing.pixCopyPastePayload}\n")
        }
        return sb.toString().trim()
    }

    private fun renderTableReport(
        document: PdfDocument,
        request: PdfExportRequest,
        accentColor: Int,
        titleText: String
    ) {
        val metrics = computeMetrics(request.transactions)
        val today = BrazilianFormatters.currentEpochDay()

        val brandPaint = paint(12f, colorEmerald, bold = true)
        val titlePaint = paint(20f, accentColor, bold = true)
        val labelPaint = paint(7.5f, colorMuted, bold = false)
        val metricValuePaint = paint(9.5f, colorInk, bold = true)
        val metaPaint = paint(7.5f, colorMuted, bold = false)
        val cellPaint = paint(7f, colorInk, bold = false)
        val cellBoldPaint = paint(7.2f, colorInk, bold = true)
        val headerTextPaint = paint(7f, Color.WHITE, bold = true)
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)

        // Columns: Descrição | Valor | Lançam. | Vencim. | Efetiv. | Categ. | Subcat. | Cartão | Conta | Tags
        val colX = floatArrayOf(
            MARGIN_X,        // 0: Descrição (104)
            MARGIN_X + 104f, // 1: Valor (58)
            MARGIN_X + 162f, // 2: Lançamento (46)
            MARGIN_X + 208f, // 3: Vencimento (46)
            MARGIN_X + 254f, // 4: Efetivação (46)
            MARGIN_X + 300f, // 5: Categoria (54)
            MARGIN_X + 354f, // 6: Subcategoria (54)
            MARGIN_X + 408f, // 7: Cartão (44)
            MARGIN_X + 452f, // 8: Conta (58)
            MARGIN_X + 510f  // 9: Tags (37)
        )
        val colHeaders = listOf(
            "Descrição", "Valor", "Lançamento", "Vencimento", "Efetivação",
            "Categoria", "Subcategoria", "Cartão", "Conta", "Tags"
        )

        var pageNumber = 1
        var page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
        var canvas = page.canvas

        // --- Page 1 Top Header ---
        canvas.drawText("Julius", MARGIN_X, 34f, brandPaint)
        canvas.drawText(titleText, MARGIN_X, 58f, titlePaint)

        // Summary 3x2 grid on top right (matching Despesas/Receitas PDFs)
        val gridLeft = 280f
        val colStep = 98f
        drawMetricBlock(canvas, "Valor total", BrazilianFormatters.formatBrl(metrics.totalCents), gridLeft, 28f, labelPaint, metricValuePaint)
        drawMetricBlock(canvas, "Efetivadas", BrazilianFormatters.formatBrl(metrics.settledCents), gridLeft + colStep, 28f, labelPaint, metricValuePaint)
        drawMetricBlock(canvas, "Pendentes", BrazilianFormatters.formatBrl(metrics.pendingCents), gridLeft + colStep * 2, 28f, labelPaint, metricValuePaint)

        drawMetricBlock(canvas, "Fixas", BrazilianFormatters.formatBrl(metrics.fixedCents), gridLeft, 54f, labelPaint, metricValuePaint)
        drawMetricBlock(canvas, "Parceladas", BrazilianFormatters.formatBrl(metrics.installmentCents), gridLeft + colStep, 54f, labelPaint, metricValuePaint)
        drawMetricBlock(canvas, "Variáveis", BrazilianFormatters.formatBrl(metrics.variableCents), gridLeft + colStep * 2, 54f, labelPaint, metricValuePaint)

        // Generated timestamp right-aligned
        val generatedStr = "Gerado em: ${BrazilianFormatters.formatNowTimestampBr()}"
        val genWidth = metaPaint.measureText(generatedStr)
        canvas.drawText(generatedStr, PAGE_WIDTH - MARGIN_X - genWidth, 82f, metaPaint)

        // Period & record count callout box
        val boxTop = 92f
        val boxHeight = if (request.filterSummary.isNotBlank()) 44f else 34f
        fillPaint.color = colorBoxBg
        canvas.drawRect(MARGIN_X, boxTop, PAGE_WIDTH - MARGIN_X, boxTop + boxHeight, fillPaint)
        fillPaint.color = accentColor
        canvas.drawRect(MARGIN_X, boxTop, MARGIN_X + 3.5f, boxTop + boxHeight, fillPaint)

        canvas.drawText(request.periodLabel, MARGIN_X + 12f, boxTop + 14f, cellBoldPaint)
        canvas.drawText("Registros: ${request.transactions.size}", MARGIN_X + 12f, boxTop + 26f, metaPaint)
        if (request.filterSummary.isNotBlank()) {
            canvas.drawText(fitText(request.filterSummary, metaPaint, CONTENT_WIDTH - 20f), MARGIN_X + 12f, boxTop + 37f, metaPaint)
        }

        var cursorY = boxTop + boxHeight + 14f

        fun drawTableHeader(c: Canvas, y: Float): Float {
            fillPaint.color = accentColor
            c.drawRect(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + 18f, fillPaint)
            colHeaders.forEachIndexed { idx, h ->
                c.drawText(h, colX[idx] + 3f, y + 12f, headerTextPaint)
            }
            return y + 18f
        }

        cursorY = drawTableHeader(canvas, cursorY)
        val rowHeight = 17f

        if (request.transactions.isEmpty()) {
            canvas.drawText("Nenhum lançamento encontrado para os filtros aplicados.", MARGIN_X + 6f, cursorY + 18f, metaPaint)
            cursorY += 28f
        } else {
            request.transactions.forEachIndexed { idx, item ->
                if (cursorY + rowHeight > FOOTER_LIMIT_Y) {
                    drawPageFooter(canvas, pageNumber, metaPaint)
                    document.finishPage(page)
                    pageNumber++
                    page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
                    canvas = page.canvas
                    cursorY = drawTableHeader(canvas, 28f)
                }

                if (idx % 2 == 1) {
                    fillPaint.color = colorRowAlt
                    canvas.drawRect(MARGIN_X, cursorY, PAGE_WIDTH - MARGIN_X, cursorY + rowHeight, fillPaint)
                }

                val tx = item.transaction
                // Status dot
                fillPaint.color = when {
                    tx.isSettled -> colorDotSettled
                    tx.dueEpochDay < today -> colorDotOverdue
                    else -> colorDotPending
                }
                canvas.drawCircle(colX[0] + 5f, cursorY + 8.5f, 2.6f, fillPaint)

                val textY = cursorY + 11.5f
                canvas.drawText(fitText(tx.description, cellPaint, 90f), colX[0] + 11f, textY, cellPaint)
                canvas.drawText(BrazilianFormatters.formatBrl(tx.amountCents), colX[1] + 2f, textY, cellBoldPaint)
                canvas.drawText(BrazilianFormatters.formatDateBr(tx.epochDay), colX[2] + 2f, textY, cellPaint)
                canvas.drawText(BrazilianFormatters.formatDateBr(tx.dueEpochDay), colX[3] + 2f, textY, cellPaint)
                val effText = tx.settledEpochDay?.let { BrazilianFormatters.formatDateBr(it) } ?: "-"
                canvas.drawText(effText, colX[4] + 2f, textY, cellPaint)
                canvas.drawText(fitText(item.categoryName ?: "-", cellPaint, 50f), colX[5] + 2f, textY, cellPaint)
                canvas.drawText(fitText(item.subcategoryName ?: "-", cellPaint, 50f), colX[6] + 2f, textY, cellPaint)
                val cardCol = if (item.isCreditCard) item.sourceAccountName else "-"
                val accCol = if (item.isCreditCard) "-" else item.sourceAccountName
                canvas.drawText(fitText(cardCol, cellPaint, 40f), colX[7] + 2f, textY, cellPaint)
                canvas.drawText(fitText(accCol, cellPaint, 54f), colX[8] + 2f, textY, cellPaint)
                val tagStr = if (item.tags.isEmpty()) "-" else item.tags.joinToString(", ")
                canvas.drawText(fitText(tagStr, cellPaint, 36f), colX[9] + 2f, textY, cellPaint)

                cursorY += rowHeight
            }
        }

        // Total row
        if (cursorY + 24f > FOOTER_LIMIT_Y) {
            drawPageFooter(canvas, pageNumber, metaPaint)
            document.finishPage(page)
            pageNumber++
            page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
            canvas = page.canvas
            cursorY = 34f
        }
        fillPaint.color = colorDivider
        canvas.drawRect(MARGIN_X, cursorY, PAGE_WIDTH - MARGIN_X, cursorY + 1f, fillPaint)
        cursorY += 15f
        canvas.drawText("Total", colX[0] + 4f, cursorY, cellBoldPaint)
        canvas.drawText(BrazilianFormatters.formatBrl(metrics.totalCents), colX[1] + 2f, cursorY, cellBoldPaint)

        drawPageFooter(canvas, pageNumber, metaPaint)
        document.finishPage(page)
    }

    private fun renderStatementReport(
        document: PdfDocument,
        request: PdfExportRequest
    ) {
        val brandPaint = paint(12f, colorEmerald, bold = true)
        val titlePaint = paint(20f, colorBlue, bold = true)
        val labelPaint = paint(7.5f, colorMuted, bold = false)
        val metricValuePaint = paint(10.5f, colorInk, bold = true)
        val metaPaint = paint(7.5f, colorMuted, bold = false)
        val dayHeaderPaint = paint(8f, colorInk, bold = true)
        val cellPaint = paint(7.5f, colorInk, bold = false)
        val expenseValPaint = paint(7.5f, colorCoral, bold = true)
        val incomeValPaint = paint(7.5f, colorEmerald, bold = true)
        val headerTextPaint = paint(7.5f, Color.WHITE, bold = true)
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)

        // Columns: Lançamento | Descrição | Categoria | Subcategoria | Conta | Valor | Tags
        val colX = floatArrayOf(
            MARGIN_X,        // 0: Lançamento (56)
            MARGIN_X + 56f,  // 1: Descrição (138)
            MARGIN_X + 194f, // 2: Categoria (70)
            MARGIN_X + 264f, // 3: Subcategoria (72)
            MARGIN_X + 336f, // 4: Conta (86)
            MARGIN_X + 422f, // 5: Valor (64)
            MARGIN_X + 486f  // 6: Tags (61)
        )
        val colHeaders = listOf("Lançamento", "Descrição", "Categoria", "Subcategoria", "Conta", "Valor", "Tags")

        var pageNumber = 1
        var page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
        var canvas = page.canvas

        canvas.drawText("Julius", MARGIN_X, 34f, brandPaint)
        canvas.drawText("Extrato", MARGIN_X, 58f, titlePaint)

        val card = request.selectedCard
        val gridLeft = 310f
        if (card != null && card.account.type.isLiability) {
            drawMetricBlock(canvas, "Limite", BrazilianFormatters.formatBrl(card.account.creditLimitCents), gridLeft, 30f, labelPaint, metricValuePaint)
            drawMetricBlock(canvas, "Lim. disponível", BrazilianFormatters.formatBrl(card.availableCreditCents), gridLeft + 88f, 30f, labelPaint, metricValuePaint)
            drawMetricBlock(canvas, "Fatura", BrazilianFormatters.formatBrl(card.currentInvoiceCents), gridLeft + 178f, 30f, labelPaint, metricValuePaint)
        } else {
            val totalInc = request.transactions.filter { it.transaction.type == TransactionType.INCOME }.sumOf { it.transaction.amountCents }
            val totalExp = request.transactions.filter { it.transaction.type == TransactionType.EXPENSE }.sumOf { it.transaction.amountCents }
            drawMetricBlock(canvas, "Receitas", BrazilianFormatters.formatBrl(totalInc), gridLeft, 30f, labelPaint, metricValuePaint)
            drawMetricBlock(canvas, "Despesas", BrazilianFormatters.formatBrl(totalExp), gridLeft + 88f, 30f, labelPaint, metricValuePaint)
            drawMetricBlock(canvas, "Saldo", BrazilianFormatters.formatBrl(totalInc - totalExp), gridLeft + 178f, 30f, labelPaint, metricValuePaint)
        }

        val generatedStr = "Gerado em: ${BrazilianFormatters.formatNowTimestampBr()}"
        canvas.drawText(generatedStr, PAGE_WIDTH - MARGIN_X - metaPaint.measureText(generatedStr), 72f, metaPaint)

        // Header info card
        val boxTop = 82f
        val boxHeight = 48f
        fillPaint.color = colorBoxBg
        canvas.drawRect(MARGIN_X, boxTop, PAGE_WIDTH - MARGIN_X, boxTop + boxHeight, fillPaint)
        fillPaint.color = colorBlue
        canvas.drawRect(MARGIN_X, boxTop, MARGIN_X + 3.5f, boxTop + boxHeight, fillPaint)

        val headingName = card?.account?.name ?: "Extrato Geral"
        canvas.drawText(headingName, MARGIN_X + 12f, boxTop + 15f, dayHeaderPaint)
        canvas.drawText(request.periodLabel, MARGIN_X + 12f, boxTop + 28f, cellPaint)
        canvas.drawText("Registros: ${request.transactions.size}  ${if (request.filterSummary.isNotBlank()) "• ${request.filterSummary}" else ""}", MARGIN_X + 12f, boxTop + 40f, metaPaint)

        var cursorY = boxTop + boxHeight + 14f

        fun drawHeader(c: Canvas, y: Float): Float {
            fillPaint.color = colorBlue
            c.drawRect(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + 18f, fillPaint)
            colHeaders.forEachIndexed { idx, h ->
                c.drawText(h, colX[idx] + 3f, y + 12f, headerTextPaint)
            }
            return y + 18f
        }

        cursorY = drawHeader(canvas, cursorY)

        val groupedByDay = request.transactions.groupBy { it.transaction.epochDay }
            .toList()
            .sortedByDescending { it.first }

        if (groupedByDay.isEmpty()) {
            canvas.drawText("Nenhum registro encontrado para este filtro.", MARGIN_X + 6f, cursorY + 18f, metaPaint)
        } else {
            for ((epochDay, dayItems) in groupedByDay) {
                if (cursorY + 34f > FOOTER_LIMIT_Y) {
                    drawPageFooter(canvas, pageNumber, metaPaint)
                    document.finishPage(page)
                    pageNumber++
                    page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
                    canvas = page.canvas
                    cursorY = drawHeader(canvas, 28f)
                }

                // Day divider banner
                fillPaint.color = Color.parseColor("#EBF1F6")
                canvas.drawRect(MARGIN_X, cursorY, PAGE_WIDTH - MARGIN_X, cursorY + 16f, fillPaint)
                canvas.drawText(BrazilianFormatters.formatDateWithWeekdayBr(epochDay), MARGIN_X + 6f, cursorY + 11f, dayHeaderPaint)
                cursorY += 16f

                for (item in dayItems) {
                    if (cursorY + 17f > FOOTER_LIMIT_Y) {
                        drawPageFooter(canvas, pageNumber, metaPaint)
                        document.finishPage(page)
                        pageNumber++
                        page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
                        canvas = page.canvas
                        cursorY = drawHeader(canvas, 28f)
                    }
                    val tx = item.transaction
                    val textY = cursorY + 12f
                    canvas.drawText(BrazilianFormatters.formatDateShortYearBr(tx.epochDay), colX[0] + 3f, textY, cellPaint)
                    canvas.drawText(fitText(tx.description, cellPaint, 132f), colX[1] + 2f, textY, cellPaint)
                    canvas.drawText(fitText(item.categoryName ?: "-", cellPaint, 66f), colX[2] + 2f, textY, cellPaint)
                    canvas.drawText(fitText(item.subcategoryName ?: "-", cellPaint, 68f), colX[3] + 2f, textY, cellPaint)
                    canvas.drawText(fitText(item.sourceAccountName, cellPaint, 80f), colX[4] + 2f, textY, cellPaint)
                    val valPaint = if (tx.type == TransactionType.INCOME) incomeValPaint else expenseValPaint
                    canvas.drawText(BrazilianFormatters.formatBrl(tx.amountCents), colX[5] + 2f, textY, valPaint)
                    val tags = if (item.tags.isEmpty()) "" else item.tags.joinToString(", ")
                    canvas.drawText(fitText(tags, cellPaint, 58f), colX[6] + 2f, textY, cellPaint)

                    cursorY += 17f
                }
            }
        }

        drawPageFooter(canvas, pageNumber, metaPaint)
        document.finishPage(page)
    }

    private fun renderCardBillingReport(
        document: PdfDocument,
        request: PdfExportRequest
    ) {
        val billing = request.billingInfo ?: PdfBillingInfo(
            cardName = request.selectedCard?.account?.name ?: "Cartão de Crédito",
            cardLast4 = request.selectedCard?.account?.cardLast4.orEmpty(),
            holderName = request.selectedCard?.account?.billingHolderName.orEmpty(),
            totalCents = request.transactions.sumOf { it.transaction.amountCents },
            pixKey = request.selectedCard?.account?.billingPixKey.orEmpty(),
            beneficiaryName = request.selectedCard?.account?.billingBeneficiaryName.orEmpty()
        )
        val totalCents = if (billing.totalCents > 0L) {
            billing.totalCents
        } else {
            request.transactions.sumOf { it.transaction.amountCents }
        }

        val brandPaint = paint(12f, colorEmerald, bold = true)
        val titlePaint = paint(19f, colorInk, bold = true)
        val labelPaint = paint(7.5f, colorMuted, bold = false)
        val metricValuePaint = paint(12f, colorCoral, bold = true)
        val metricSubPaint = paint(9.5f, colorInk, bold = true)
        val metaPaint = paint(7.5f, colorMuted, bold = false)
        val cellPaint = paint(7.8f, colorInk, bold = false)
        val cellBoldPaint = paint(8f, colorInk, bold = true)
        val headerTextPaint = paint(7.8f, Color.WHITE, bold = true)
        val pixTitlePaint = paint(10f, colorEmerald, bold = true)
        val pixCodePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 7.4f
            color = colorInk
            typeface = Typeface.MONOSPACE
        }
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1f
            color = colorEmerald
        }

        // Columns: Data | Descrição | Parcela | Categoria | Valor
        val colX = floatArrayOf(
            MARGIN_X,        // 0: Data (58)
            MARGIN_X + 58f,  // 1: Descrição (234)
            MARGIN_X + 292f, // 2: Parcela (54)
            MARGIN_X + 346f, // 3: Categoria (118)
            MARGIN_X + 464f  // 4: Valor (83)
        )
        val colHeaders = listOf("Data", "Descrição", "Parcela", "Categoria", "Valor")

        var pageNumber = 1
        var page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
        var canvas = page.canvas

        // --- Header ---
        canvas.drawText("Julius", MARGIN_X, 34f, brandPaint)
        canvas.drawText("Fatura de Cobrança", MARGIN_X, 56f, titlePaint)

        val rightBoxX = 360f
        drawMetricBlock(canvas, "Total a pagar", BrazilianFormatters.formatBrl(totalCents), rightBoxX, 30f, labelPaint, metricValuePaint)
        if (billing.dueDateBr.isNotBlank()) {
            drawMetricBlock(canvas, "Vencimento", billing.dueDateBr, rightBoxX + 110f, 30f, labelPaint, metricSubPaint)
        }

        val generatedStr = "Gerado em: ${BrazilianFormatters.formatNowTimestampBr()}"
        canvas.drawText(generatedStr, PAGE_WIDTH - MARGIN_X - metaPaint.measureText(generatedStr), 72f, metaPaint)

        // Card / Holder summary banner
        val boxTop = 82f
        val hasHolder = billing.holderName.isNotBlank()
        val boxHeight = if (hasHolder) 52f else 40f
        fillPaint.color = colorBoxBg
        canvas.drawRect(MARGIN_X, boxTop, PAGE_WIDTH - MARGIN_X, boxTop + boxHeight, fillPaint)
        fillPaint.color = colorEmerald
        canvas.drawRect(MARGIN_X, boxTop, MARGIN_X + 3.5f, boxTop + boxHeight, fillPaint)

        val cardTitle = buildString {
            append(billing.cardName)
            if (billing.cardLast4.isNotBlank()) append(" • Final ${billing.cardLast4}")
        }
        canvas.drawText(cardTitle, MARGIN_X + 12f, boxTop + 15f, cellBoldPaint)
        if (hasHolder) {
            canvas.drawText("Titular / Devedor: ${billing.holderName}", MARGIN_X + 12f, boxTop + 28f, cellPaint)
            canvas.drawText("${request.periodLabel} • ${request.transactions.size} lançamento(s)", MARGIN_X + 12f, boxTop + 41f, metaPaint)
        } else {
            canvas.drawText("${request.periodLabel} • ${request.transactions.size} lançamento(s)", MARGIN_X + 12f, boxTop + 29f, metaPaint)
        }

        var cursorY = boxTop + boxHeight + 14f

        fun drawTableHeader(c: Canvas, y: Float): Float {
            fillPaint.color = colorInk
            c.drawRect(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + 18f, fillPaint)
            colHeaders.forEachIndexed { idx, h ->
                c.drawText(h, colX[idx] + 4f, y + 12f, headerTextPaint)
            }
            return y + 18f
        }

        cursorY = drawTableHeader(canvas, cursorY)
        val rowHeight = 18f
        val sortedItems = request.transactions.sortedBy { it.transaction.epochDay }

        if (sortedItems.isEmpty()) {
            canvas.drawText("Nenhum lançamento nesta fatura.", MARGIN_X + 6f, cursorY + 18f, metaPaint)
            cursorY += 28f
        } else {
            sortedItems.forEachIndexed { idx, item ->
                if (cursorY + rowHeight > FOOTER_LIMIT_Y) {
                    drawPageFooter(canvas, pageNumber, metaPaint)
                    document.finishPage(page)
                    pageNumber++
                    page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
                    canvas = page.canvas
                    cursorY = drawTableHeader(canvas, 28f)
                }

                if (idx % 2 == 1) {
                    fillPaint.color = colorRowAlt
                    canvas.drawRect(MARGIN_X, cursorY, PAGE_WIDTH - MARGIN_X, cursorY + rowHeight, fillPaint)
                }

                val tx = item.transaction
                val textY = cursorY + 12f
                canvas.drawText(BrazilianFormatters.formatDateBr(tx.epochDay), colX[0] + 4f, textY, cellPaint)
                canvas.drawText(fitText(tx.description, cellPaint, 224f), colX[1] + 4f, textY, cellPaint)
                val parcText = if ((tx.installmentTotal ?: 0) > 1) "${tx.installmentIndex ?: 1}/${tx.installmentTotal}" else "-"
                canvas.drawText(parcText, colX[2] + 4f, textY, cellPaint)
                canvas.drawText(fitText(item.categoryName ?: "-", cellPaint, 110f), colX[3] + 4f, textY, cellPaint)
                canvas.drawText(BrazilianFormatters.formatBrl(tx.amountCents), colX[4] + 4f, textY, cellBoldPaint)
                cursorY += rowHeight
            }
        }

        // Total row
        if (cursorY + 26f > FOOTER_LIMIT_Y) {
            drawPageFooter(canvas, pageNumber, metaPaint)
            document.finishPage(page)
            pageNumber++
            page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
            canvas = page.canvas
            cursorY = 34f
        }
        fillPaint.color = colorDivider
        canvas.drawRect(MARGIN_X, cursorY, PAGE_WIDTH - MARGIN_X, cursorY + 1f, fillPaint)
        cursorY += 16f
        canvas.drawText("TOTAL DA FATURA", colX[0] + 4f, cursorY, cellBoldPaint)
        canvas.drawText(BrazilianFormatters.formatBrl(totalCents), colX[4] + 4f, cursorY, metricValuePaint)
        cursorY += 18f

        // Pix payment box (selectable Chave Pix + official Pix Copia e Cola BR Code)
        val hasPixKey = billing.pixKey.isNotBlank()
        val brCode = billing.pixCopyPastePayload?.takeIf { it.isNotBlank() }
        if (hasPixKey || brCode != null) {
            val wrappedBrLines = if (brCode != null) {
                wrapMonoText(brCode, pixCodePaint, CONTENT_WIDTH - 28f)
            } else {
                emptyList()
            }
            var pixBoxHeight = 32f
            if (hasPixKey) pixBoxHeight += 15f
            if (billing.beneficiaryName.isNotBlank()) pixBoxHeight += 13f
            if (wrappedBrLines.isNotEmpty()) {
                pixBoxHeight += 18f + (wrappedBrLines.size * 11f) + 8f
            }

            if (cursorY + pixBoxHeight + 10f > FOOTER_LIMIT_Y) {
                drawPageFooter(canvas, pageNumber, metaPaint)
                document.finishPage(page)
                pageNumber++
                page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
                canvas = page.canvas
                cursorY = 32f
            }

            val rect = RectF(MARGIN_X, cursorY, PAGE_WIDTH - MARGIN_X, cursorY + pixBoxHeight)
            fillPaint.color = Color.parseColor("#ECFDF5")
            canvas.drawRoundRect(rect, 8f, 8f, fillPaint)
            canvas.drawRoundRect(rect, 8f, 8f, strokePaint)

            var py = cursorY + 18f
            canvas.drawText("PAGAMENTO VIA PIX", MARGIN_X + 12f, py, pixTitlePaint)
            py += 14f

            if (hasPixKey) {
                canvas.drawText("Chave Pix: ${billing.pixKey}", MARGIN_X + 12f, py, cellBoldPaint)
                py += 14f
            }
            if (billing.beneficiaryName.isNotBlank()) {
                canvas.drawText("Recebedor: ${billing.beneficiaryName}", MARGIN_X + 12f, py, cellPaint)
                py += 13f
            }
            if (wrappedBrLines.isNotEmpty()) {
                py += 4f
                canvas.drawText("Pix Copia e Cola (cole no app do seu banco — valor exato já preenchido):", MARGIN_X + 12f, py, metaPaint)
                py += 12f
                wrappedBrLines.forEach { line ->
                    canvas.drawText(line, MARGIN_X + 12f, py, pixCodePaint)
                    py += 11f
                }
            }
        }

        drawPageFooter(canvas, pageNumber, metaPaint)
        document.finishPage(page)
    }

    private fun wrapMonoText(text: String, paint: Paint, maxWidth: Float): List<String> {
        if (text.isEmpty()) return emptyList()
        val lines = mutableListOf<String>()
        var start = 0
        while (start < text.length) {
            var end = text.length
            while (end > start + 1 && paint.measureText(text, start, end) > maxWidth) {
                end--
            }
            lines += text.substring(start, end)
            start = end
        }
        return lines
    }

    private fun drawMetricBlock(
        canvas: Canvas,
        label: String,
        value: String,
        x: Float,
        y: Float,
        labelPaint: Paint,
        valuePaint: Paint
    ) {
        canvas.drawText(label, x, y, labelPaint)
        canvas.drawText(value, x, y + 12f, valuePaint)
    }

    private fun drawPageFooter(canvas: Canvas, pageNumber: Int, paint: Paint) {
        val label = "Julius (BRL R$) • Página $pageNumber"
        canvas.drawText(label, MARGIN_X, PAGE_HEIGHT - 16f, paint)
    }

    private fun paint(size: Float, color: Int, bold: Boolean): Paint {
        return Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = size
            this.color = color
            typeface = if (bold) Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD) else Typeface.SANS_SERIF
        }
    }

    private fun fitText(text: String, paint: Paint, maxWidth: Float): String {
        if (paint.measureText(text) <= maxWidth) return text
        var end = text.length
        while (end > 1 && paint.measureText(text.substring(0, end) + "…") > maxWidth) {
            end--
        }
        return text.substring(0, end) + "…"
    }

    fun buildFilterSummary(
        query: String,
        tag: String?,
        settlementFilter: SettlementFilter,
        accountName: String?,
        categoryName: String?
    ): String {
        val parts = mutableListOf<String>()
        if (query.isNotBlank()) parts += "Busca: \"$query\""
        if (settlementFilter != SettlementFilter.ALL) parts += "Status: ${settlementFilter.labelPt}"
        tag?.let { parts += "Tag: #$it" }
        accountName?.let { parts += "Conta: $it" }
        categoryName?.let { parts += "Categoria: $it" }
        return parts.joinToString(" • ")
    }
}
