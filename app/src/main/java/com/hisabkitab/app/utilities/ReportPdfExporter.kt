package com.hisabkitab.app.utilities

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import com.hisabkitab.app.models.ReportLanguage
import com.hisabkitab.app.models.ReportSection
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import kotlin.math.max
import kotlin.math.min

interface PdfPageHandle {
    val canvas: Canvas
}

interface PdfDocumentTarget {
    fun startPage(width: Int, height: Int, pageNumber: Int): PdfPageHandle
    fun finishPage(page: PdfPageHandle)
    fun writeTo(outputStream: OutputStream)
    fun close()
}

private class AndroidPdfDocumentTarget : PdfDocumentTarget {
    private val document = PdfDocument()

    private class AndroidPageHandle(val raw: PdfDocument.Page) : PdfPageHandle {
        override val canvas: Canvas get() = raw.canvas
    }

    override fun startPage(width: Int, height: Int, pageNumber: Int): PdfPageHandle {
        val pageInfo = PdfDocument.PageInfo.Builder(width, height, pageNumber).create()
        return AndroidPageHandle(document.startPage(pageInfo))
    }

    override fun finishPage(page: PdfPageHandle) {
        document.finishPage((page as AndroidPageHandle).raw)
    }

    override fun writeTo(outputStream: OutputStream) {
        document.writeTo(outputStream)
    }

    override fun close() {
        document.close()
    }
}

object ReportPdfExporter {
    private const val PAGE_WIDTH = 595 // A4 points (~72 dpi)
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 36f
    private const val CONTENT_WIDTH = PAGE_WIDTH - MARGIN * 2f

    private val emeraldPrimary = Color.rgb(6, 95, 70)
    private val emeraldSoft = Color.rgb(209, 250, 229)
    private val inkDark = Color.rgb(19, 32, 27)
    private val inkMuted = Color.rgb(67, 83, 76)
    private val dividerColor = Color.rgb(208, 214, 209)
    private val crimsonColor = Color.rgb(185, 28, 28)
    private val incomeColor = Color.rgb(4, 120, 87)
    private val goldColor = Color.rgb(154, 116, 38)

    fun exportToFile(
        outputFile: File,
        bundle: CompleteReportBundle,
        options: ReportExportOptions,
        targetFactory: () -> PdfDocumentTarget = { AndroidPdfDocumentTarget() }
    ): File {
        outputFile.parentFile?.mkdirs()
        val labels = ReportStrings.forLanguage(options.language)
        val isRtl = options.language.isRtl
        val sections = options.sections.ifEmpty { ReportSection.entries.toSet() }
        val document = targetFactory()
        try {
            val pagesMeta = mutableListOf<PdfPageHandle>()
            var currentPage: PdfPageHandle? = null
            var canvas: Canvas? = null
            var cursorY = MARGIN

            fun finishCurrentPageIfNeeded() {
                currentPage?.let { page ->
                    if (pagesMeta.size >= 2) {
                        drawPageFooter(page.canvas, pagesMeta.size, labels, isRtl)
                    }
                    document.finishPage(page)
                }
                currentPage = null
            }

            fun startNewPage(): Canvas {
                finishCurrentPageIfNeeded()
                val page = document.startPage(PAGE_WIDTH, PAGE_HEIGHT, pagesMeta.size + 1)
                pagesMeta.add(page)
                currentPage = page
                canvas = page.canvas
                cursorY = MARGIN
                return page.canvas
            }

            fun ensureSpace(neededHeight: Float): Canvas {
                val active = canvas ?: return startNewPage()
                if (cursorY + neededHeight > PAGE_HEIGHT - 44f) {
                    return startNewPage()
                }
                return active
            }

            // Page 1: Branded Cover Page
            val coverCanvas = startNewPage()
            drawCoverPage(coverCanvas, bundle, options, labels, isRtl)

            // Page 2+: Analytical Sections & Tables
            startNewPage()

            if (ReportSection.OVERVIEW in sections) {
                val c = ensureSpace(190f)
                cursorY = drawSectionHeading(c, labels.incomeVsExpensesSection, cursorY, isRtl)
                cursorY = drawIncomeVsExpenseChart(c, bundle, options, labels, cursorY, isRtl)
                cursorY += 12f
            }

            if (ReportSection.INCOME in sections) {
                val c = ensureSpace(110f)
                cursorY = drawSectionHeading(c, labels.sectionTitle(ReportSection.INCOME), cursorY, isRtl)
                cursorY = drawKeyValueLine(
                    c,
                    labels.totalIncome,
                    ReportStrings.formatRupees(bundle.incomeReport.totalIncomeRupees, options.currency, options.language),
                    cursorY,
                    isRtl
                )
                if (bundle.incomeReport.byIncomeSource.isNotEmpty()) {
                    cursorY = drawWrappedText(
                        ensureSpace(22f),
                        labels.incomeBySourceSection,
                        MARGIN,
                        cursorY + 2f,
                        CONTENT_WIDTH,
                        10.5f,
                        emeraldPrimary,
                        true,
                        isRtl
                    ) + 2f
                    val mappedSources = bundle.incomeReport.byIncomeSource.take(8).map { src ->
                        CategoryReportItem(
                            categoryId = src.sourceId,
                            categoryName = src.sourceName,
                            amountRupees = src.amountRupees,
                            previousAmountRupees = src.previousAmountRupees,
                            deltaRupees = src.deltaRupees,
                            deltaPercent = src.deltaPercent,
                            transactionCount = src.transactionCount,
                            sharePercentage = src.sharePercentage,
                            iconKey = src.iconKey,
                            color = src.color
                        )
                    }
                    cursorY = drawCategoryTable(ensureSpace(40f), mappedSources, options, labels, cursorY, isRtl, ::ensureSpace)
                }
                cursorY = drawWrappedText(
                    ensureSpace(22f),
                    labels.incomeByCategorySection,
                    MARGIN,
                    cursorY + 2f,
                    CONTENT_WIDTH,
                    10.5f,
                    emeraldPrimary,
                    true,
                    isRtl
                ) + 2f
                cursorY = drawCategoryTable(ensureSpace(40f), bundle.incomeReport.byCategory.take(8), options, labels, cursorY, isRtl, ::ensureSpace)
                cursorY += 10f
            }

            if (ReportSection.EXPENSES in sections) {
                val c = ensureSpace(130f)
                cursorY = drawSectionHeading(c, labels.sectionTitle(ReportSection.EXPENSES), cursorY, isRtl)
                cursorY = drawKeyValueLine(
                    c,
                    labels.totalExpenses,
                    ReportStrings.formatRupees(bundle.expenseReport.totalExpenseRupees, options.currency, options.language),
                    cursorY,
                    isRtl
                )
                cursorY = drawHorizontalBarChart(
                    canvasProvider = ::ensureSpace,
                    items = bundle.expenseReport.highestCategories,
                    options = options,
                    startY = cursorY,
                    isRtl = isRtl,
                    barColor = crimsonColor
                )
                cursorY = drawCategoryTable(
                    ensureSpace(60f),
                    bundle.expenseReport.byCategory.take(10),
                    options,
                    labels,
                    cursorY,
                    isRtl,
                    ::ensureSpace
                )
                cursorY += 10f
            }

            if (ReportSection.BUDGETS in sections) {
                val c = ensureSpace(110f)
                cursorY = drawSectionHeading(c, labels.sectionTitle(ReportSection.BUDGETS), cursorY, isRtl)
                val sum = bundle.budgetReport.combinedSummary
                cursorY = drawKeyValueLine(
                    c,
                    labels.budgetLimit,
                    ReportStrings.formatRupees(sum.totalBudgetRupees, options.currency, options.language),
                    cursorY,
                    isRtl
                )
                cursorY = drawKeyValueLine(
                    ensureSpace(24f),
                    labels.budgetSpent,
                    ReportStrings.formatRupees(sum.totalSpentRupees, options.currency, options.language),
                    cursorY,
                    isRtl
                )
                bundle.budgetReport.rolloverAnalyses.take(12).forEach { analysis ->
                    val rowCanvas = ensureSpace(28f)
                    val snap = analysis.snapshot
                    val lineText = "${snap.budget.name} (${snap.percentageUsed}%) — " +
                        "${ReportStrings.formatRupees(snap.spentRupees, options.currency, options.language)} / " +
                        ReportStrings.formatRupees(snap.effectiveLimitRupees, options.currency, options.language)
                    cursorY = drawWrappedText(rowCanvas, lineText, MARGIN, cursorY, CONTENT_WIDTH, 10f, inkDark, false, isRtl) + 4f
                }
                cursorY += 10f
            }

            if (ReportSection.SAVINGS in sections) {
                val c = ensureSpace(110f)
                cursorY = drawSectionHeading(c, labels.sectionTitle(ReportSection.SAVINGS), cursorY, isRtl)
                cursorY = drawKeyValueLine(
                    c,
                    labels.totalSavings,
                    ReportStrings.formatRupees(bundle.savingsReport.overview.totalSavingsRupees, options.currency, options.language),
                    cursorY,
                    isRtl
                )
                cursorY = drawKeyValueLine(
                    ensureSpace(24f),
                    labels.savingsGrowthSection,
                    ReportStrings.formatRupees(bundle.savingsReport.periodNetGrowthRupees, options.currency, options.language),
                    cursorY,
                    isRtl
                )
                bundle.savingsReport.goalPerformance.take(10).forEach { gp ->
                    val rowCanvas = ensureSpace(24f)
                    val text = "${gp.goal.name}: ${ReportStrings.formatRupees(gp.goal.savedAmountRupees, options.currency, options.language)} / " +
                        "${ReportStrings.formatRupees(gp.goal.targetAmountRupees, options.currency, options.language)} (${gp.progressPercent}%)"
                    cursorY = drawWrappedText(rowCanvas, text, MARGIN, cursorY, CONTENT_WIDTH, 10f, inkDark, false, isRtl) + 4f
                }
                cursorY += 10f
            }

            if (ReportSection.WALLETS in sections) {
                val c = ensureSpace(100f)
                cursorY = drawSectionHeading(c, labels.sectionTitle(ReportSection.WALLETS), cursorY, isRtl)
                cursorY = drawKeyValueLine(
                    c,
                    labels.totalNetBalance,
                    ReportStrings.formatRupees(bundle.walletReport.totalNetBalanceRupees, options.currency, options.language),
                    cursorY,
                    isRtl
                )
                bundle.walletReport.walletItems.forEach { wi ->
                    val rowCanvas = ensureSpace(24f)
                    val text = "${wi.wallet.name} (${labels.walletTypeLabel(wi.wallet.walletType)}): " +
                        ReportStrings.formatRupees(wi.currentBalanceRupees, options.currency, options.language)
                    cursorY = drawWrappedText(rowCanvas, text, MARGIN, cursorY, CONTENT_WIDTH, 10f, inkDark, false, isRtl) + 4f
                }
                cursorY += 10f
            }

            if (ReportSection.POCKET_MONEY in sections) {
                val c = ensureSpace(90f)
                cursorY = drawSectionHeading(c, labels.sectionTitle(ReportSection.POCKET_MONEY), cursorY, isRtl)
                if (!bundle.pocketMoneyReport.snapshot.hasAnyRecords) {
                    cursorY = drawWrappedText(c, labels.noRecordsMessage, MARGIN, cursorY, CONTENT_WIDTH, 10f, inkMuted, false, isRtl) + 8f
                } else {
                    cursorY = drawKeyValueLine(
                        c,
                        labels.pocketMoneyBalance,
                        ReportStrings.formatRupees(bundle.pocketMoneyReport.remainingBalanceRupees, options.currency, options.language),
                        cursorY,
                        isRtl
                    )
                }
            }

            if (ReportSection.FINANCIAL_HEALTH in sections) {
                val c = ensureSpace(120f)
                cursorY = drawSectionHeading(c, labels.sectionTitle(ReportSection.FINANCIAL_HEALTH), cursorY, isRtl)
                val scoreRes = bundle.financialHealth.scoreResult
                val scoreLabel = scoreRes.score?.let { "$it / 100" } ?: labels.insufficientDataBadge
                cursorY = drawKeyValueLine(c, labels.financialHealthScoreTitle, scoreLabel, cursorY, isRtl)
                scoreRes.pillarScores.forEach { p ->
                    val pc = ensureSpace(22f)
                    cursorY = drawWrappedText(pc, "${p.title}: ${p.score}/${p.maxScore} — ${p.summary}", MARGIN, cursorY, CONTENT_WIDTH, 9.5f, inkDark, false, isRtl) + 3f
                }
                cursorY = drawWrappedText(ensureSpace(24f), scoreRes.disclaimer, MARGIN, cursorY + 2f, CONTENT_WIDTH, 8.5f, inkMuted, false, isRtl) + 10f
            }

            if (ReportSection.ANNUAL_SUMMARY in sections) {
                val c = ensureSpace(100f)
                cursorY = drawSectionHeading(c, labels.sectionTitle(ReportSection.ANNUAL_SUMMARY), cursorY, isRtl)
                cursorY = drawKeyValueLine(
                    c,
                    bundle.annualSummary.currentYearWindow.periodLabel,
                    ReportStrings.formatRupees(bundle.annualSummary.annualNetSurplusRupees, options.currency, options.language),
                    cursorY,
                    isRtl
                )
                bundle.annualSummary.monthlyBreakdown.forEach { m ->
                    val mc = ensureSpace(20f)
                    val line = "${m.monthLabel}: +${ReportStrings.formatRupees(m.incomeRupees, options.currency, options.language)} | " +
                        "-${ReportStrings.formatRupees(m.expenseRupees, options.currency, options.language)}"
                    cursorY = drawWrappedText(mc, line, MARGIN, cursorY, CONTENT_WIDTH, 9.5f, inkDark, false, isRtl) + 2f
                }
            }

            // Transactions Appendix (up to 35 most recent rows so PDF remains concise & fast)
            if (bundle.filteredTransactions.isNotEmpty() &&
                (ReportSection.INCOME in sections || ReportSection.EXPENSES in sections || ReportSection.OVERVIEW in sections)
            ) {
                val c = ensureSpace(70f)
                cursorY = drawSectionHeading(c, labels.transactionDetails, cursorY, isRtl)
                bundle.filteredTransactions.take(35).forEach { item ->
                    val rc = ensureSpace(22f)
                    val srcSuffix = item.transaction.incomeSourceName
                        ?.takeIf { it.isNotBlank() }
                        ?.let { " [$it]" }
                        .orEmpty()
                    val line = "${DateTimeFormatter.formatDate(item.transaction.transactionDateMillis)} • ${item.transaction.categoryName}$srcSuffix (${item.walletName}) • " +
                        ReportStrings.formatRupees(item.transaction.amountRupees, options.currency, options.language)
                    cursorY = drawWrappedText(rc, line, MARGIN, cursorY, CONTENT_WIDTH, 9f, inkDark, false, isRtl) + 3f
                }
            }

            finishCurrentPageIfNeeded()
            FileOutputStream(outputFile).use { fos ->
                document.writeTo(fos)
            }
            return outputFile
        } catch (t: Throwable) {
            runCatching { outputFile.delete() }
            throw t
        } finally {
            runCatching { document.close() }
        }
    }

    private fun drawCoverPage(
        canvas: Canvas,
        bundle: CompleteReportBundle,
        options: ReportExportOptions,
        labels: ReportLocalizedLabels,
        isRtl: Boolean
    ) {
        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = emeraldPrimary }
        canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 170f, headerPaint)
        val goldStripePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(229, 193, 88) }
        canvas.drawRect(0f, 167f, PAGE_WIDTH.toFloat(), 170f, goldStripePaint)

        // Custom logo or default official HisabKitab HK emblem
        val logoSize = 56f
        val logoX = if (isRtl) MARGIN else PAGE_WIDTH - MARGIN - logoSize
        var hasHeaderLogo = false
        options.customLogoFilePath?.let { path ->
            val file = File(path)
            if (file.exists()) {
                runCatching { BitmapFactory.decodeFile(path) }.getOrNull()?.let { bmp ->
                    val dst = RectF(logoX, 32f, logoX + logoSize, 32f + logoSize)
                    canvas.drawBitmap(bmp, null, dst, null)
                    hasHeaderLogo = true
                }
            }
        }
        if (!hasHeaderLogo) {
            drawHisabKitabBrandMark(canvas, logoX, 32f, logoSize)
            hasHeaderLogo = true
        }

        val headerTextX = if (isRtl && hasHeaderLogo) MARGIN + 70f else MARGIN
        val headerTextW = if (hasHeaderLogo) CONTENT_WIDTH - 70f else CONTENT_WIDTH
        var y = 42f
        y = drawWrappedText(canvas, labels.appTitle, headerTextX, y, headerTextW, 14f, Color.rgb(229, 193, 88), true, isRtl)
        y = drawWrappedText(canvas, options.title, headerTextX, y + 6f, headerTextW, 22f, Color.WHITE, true, isRtl)
        drawWrappedText(canvas, bundle.window.periodLabel, MARGIN, y + 8f, CONTENT_WIDTH, 12f, Color.rgb(209, 250, 229), false, isRtl)

        var bodyY = 198f
        if (options.showPersonalDetails && options.personalName.isNotBlank()) {
            bodyY = drawWrappedText(
                canvas,
                "${labels.preparedForLabel}: ${options.personalName}",
                MARGIN,
                bodyY,
                CONTENT_WIDTH,
                12f,
                inkDark,
                true,
                isRtl
            ) + 8f
        }
        bodyY = drawWrappedText(
            canvas,
            "${labels.generatedOnLabel}: ${DateTimeFormatter.formatDate(bundle.generatedAtMillis)}",
            MARGIN,
            bodyY,
            CONTENT_WIDTH,
            10.5f,
            inkMuted,
            false,
            isRtl
        ) + 20f

        // Summary KPI cards (2x2 grid)
        val kpis = listOf(
            labels.totalIncome to ReportStrings.formatRupees(bundle.overview.incomeComparison.currentRupees, options.currency, options.language),
            labels.totalExpenses to ReportStrings.formatRupees(bundle.overview.expenseComparison.currentRupees, options.currency, options.language),
            labels.totalSavings to ReportStrings.formatRupees(bundle.overview.savingsBalanceRupees, options.currency, options.language),
            labels.totalNetBalance to ReportStrings.formatRupees(bundle.overview.totalNetBalanceRupees, options.currency, options.language)
        )
        val cardW = (CONTENT_WIDTH - 14f) / 2f
        val cardH = 74f
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = emeraldSoft }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = dividerColor
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        kpis.forEachIndexed { idx, (kLabel, kValue) ->
            val col = idx % 2
            val row = idx / 2
            val left = MARGIN + col * (cardW + 14f)
            val top = bodyY + row * (cardH + 12f)
            val rect = RectF(left, top, left + cardW, top + cardH)
            canvas.drawRoundRect(rect, 12f, 12f, bgPaint)
            canvas.drawRoundRect(rect, 12f, 12f, borderPaint)
            drawWrappedText(canvas, kLabel, left + 12f, top + 12f, cardW - 24f, 10f, inkMuted, false, isRtl)
            drawWrappedText(canvas, kValue, left + 12f, top + 34f, cardW - 24f, 15f, inkDark, true, isRtl)
        }
        bodyY += (cardH + 12f) * 2f + 16f

        val scoreLine = bundle.financialHealth.scoreResult.score?.let {
            "${labels.financialHealthScoreTitle}: $it / 100"
        } ?: "${labels.financialHealthScoreTitle}: ${labels.insufficientDataBadge}"
        bodyY = drawWrappedText(canvas, scoreLine, MARGIN, bodyY, CONTENT_WIDTH, 13f, emeraldPrimary, true, isRtl) + 6f
        drawWrappedText(canvas, bundle.financialHealth.scoreResult.disclaimer, MARGIN, bodyY, CONTENT_WIDTH, 9.5f, inkMuted, false, isRtl)
        drawPageFooter(canvas, 1, labels, isRtl)
    }

    private fun drawSectionHeading(canvas: Canvas, title: String, y: Float, isRtl: Boolean): Float {
        val nextY = drawWrappedText(canvas, title, MARGIN, y, CONTENT_WIDTH, 14f, emeraldPrimary, true, isRtl)
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = emeraldPrimary
            strokeWidth = 1.5f
        }
        canvas.drawLine(MARGIN, nextY + 3f, PAGE_WIDTH - MARGIN, nextY + 3f, linePaint)
        return nextY + 10f
    }

    private fun drawKeyValueLine(
        canvas: Canvas,
        label: String,
        value: String,
        y: Float,
        isRtl: Boolean
    ): Float {
        val text = "$label: $value"
        return drawWrappedText(canvas, text, MARGIN, y, CONTENT_WIDTH, 11f, inkDark, true, isRtl) + 4f
    }

    private fun drawIncomeVsExpenseChart(
        canvas: Canvas,
        bundle: CompleteReportBundle,
        options: ReportExportOptions,
        labels: ReportLocalizedLabels,
        y: Float,
        isRtl: Boolean
    ): Float {
        val inc = bundle.overview.incomeComparison.currentRupees
        val exp = bundle.overview.expenseComparison.currentRupees
        val maxVal = max(1L, max(inc, exp)).toFloat()
        val labelWidth = 130f
        val barAreaWidth = CONTENT_WIDTH - 140f

        var curY = y + 4f
        val items = listOf(
            Triple(labels.totalIncome, inc, incomeColor),
            Triple(labels.totalExpenses, exp, crimsonColor),
            Triple(labels.totalSavings, bundle.overview.savingsBalanceRupees, goldColor)
        )
        items.forEach { (title, amount, color) ->
            val labelX = if (isRtl) PAGE_WIDTH - MARGIN - labelWidth else MARGIN
            drawWrappedText(canvas, title, labelX, curY, labelWidth, 10f, inkDark, false, isRtl)
            val width = min(barAreaWidth, ((amount.coerceAtLeast(0L) / maxVal) * barAreaWidth).coerceAtLeast(4f))
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }
            val barRect = if (isRtl) {
                val barRight = PAGE_WIDTH - MARGIN - 135f
                RectF(barRight - width, curY + 2f, barRight, curY + 14f)
            } else {
                val barLeft = MARGIN + 135f
                RectF(barLeft, curY + 2f, barLeft + width, curY + 14f)
            }
            canvas.drawRoundRect(barRect, 6f, 6f, paint)
            val valueX = if (isRtl) MARGIN else MARGIN + 135f
            drawWrappedText(
                canvas,
                ReportStrings.formatRupees(amount, options.currency, options.language),
                valueX,
                curY + 16f,
                barAreaWidth,
                9.5f,
                inkMuted,
                true,
                isRtl
            )
            curY += 34f
        }
        return curY
    }

    private fun drawHorizontalBarChart(
        canvasProvider: (Float) -> Canvas,
        items: List<CategoryReportItem>,
        options: ReportExportOptions,
        startY: Float,
        isRtl: Boolean,
        barColor: Int
    ): Float {
        if (items.isEmpty()) return startY
        val maxVal = max(1L, items.maxOf { it.amountRupees }).toFloat()
        val labelW = 155f
        val barMaxW = CONTENT_WIDTH - 170f
        var y = startY + 4f
        items.take(5).forEach { cat ->
            val c = canvasProvider(24f)
            val labelX = if (isRtl) PAGE_WIDTH - MARGIN - labelW else MARGIN
            drawWrappedText(c, cat.categoryName, labelX, y, labelW, 9.5f, inkDark, false, isRtl)
            val w = min(barMaxW, ((cat.amountRupees / maxVal) * barMaxW).coerceAtLeast(4f))
            val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = barColor }
            val rect = if (isRtl) {
                val barRight = PAGE_WIDTH - MARGIN - 160f
                RectF(barRight - w, y + 3f, barRight, y + 13f)
            } else {
                val x = MARGIN + 160f
                RectF(x, y + 3f, x + w, y + 13f)
            }
            c.drawRoundRect(rect, 5f, 5f, p)
            y += 22f
        }
        return y
    }

    private fun drawCategoryTable(
        initialCanvas: Canvas,
        items: List<CategoryReportItem>,
        options: ReportExportOptions,
        labels: ReportLocalizedLabels,
        startY: Float,
        isRtl: Boolean,
        ensureSpace: (Float) -> Canvas
    ): Float {
        if (items.isEmpty()) {
            return drawWrappedText(initialCanvas, labels.noRecordsMessage, MARGIN, startY, CONTENT_WIDTH, 10f, inkMuted, false, isRtl)
        }
        var y = startY + 4f
        items.forEach { item ->
            val c = ensureSpace(20f)
            val line = "${item.categoryName} (${item.sharePercentage}% • ${item.transactionCount}) — " +
                ReportStrings.formatRupees(item.amountRupees, options.currency, options.language)
            y = drawWrappedText(c, line, MARGIN, y, CONTENT_WIDTH, 9.5f, inkDark, false, isRtl) + 3f
        }
        return y
    }

    private fun drawPageFooter(canvas: Canvas, pageNum: Int, labels: ReportLocalizedLabels, isRtl: Boolean) {
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = dividerColor
            strokeWidth = 0.8f
        }
        val footerY = PAGE_HEIGHT - 28f
        canvas.drawLine(MARGIN, footerY - 6f, PAGE_WIDTH - MARGIN, footerY - 6f, linePaint)
        drawWrappedText(
            canvas = canvas,
            text = "${labels.appTitle} • Private Offline Ledger • ${labels.pageWord} $pageNum",
            x = MARGIN,
            y = footerY,
            width = CONTENT_WIDTH,
            textSizeSp = 8.5f,
            color = inkMuted,
            bold = false,
            isRtl = isRtl
        )
    }

    internal fun drawHisabKitabBrandMark(canvas: Canvas, left: Float, top: Float, size: Float) {
        val badgeRect = RectF(left, top, left + size, top + size)
        val badgeFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(6, 78, 56)
        }
        val goldStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(229, 193, 88)
            style = Paint.Style.STROKE
            strokeWidth = size * 0.032f
        }
        val ivoryFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(250, 247, 242)
        }
        val goldFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(229, 193, 88)
        }
        val corner = size * 0.24f
        canvas.drawRoundRect(badgeRect, corner, corner, badgeFill)
        canvas.drawRoundRect(badgeRect, corner, corner, goldStroke)

        // Draw HK monogram + growth bar accent scaled inside badge
        canvas.save()
        canvas.translate(left + size * 0.16f, top + size * 0.18f)
        val w = size * 0.68f
        val h = size * 0.64f
        // Open ledger top accents (ivory)
        canvas.drawRect(w * 0.18f, h * 0.04f, w * 0.34f, h * 0.36f, ivoryFill)
        canvas.drawRect(w * 0.56f, h * 0.04f, w * 0.72f, h * 0.30f, ivoryFill)
        // H left, crossbar, right spine (champagne gold)
        canvas.drawRect(0f, h * 0.18f, w * 0.13f, h * 0.90f, goldFill)
        canvas.drawRect(w * 0.13f, h * 0.46f, w * 0.36f, h * 0.59f, goldFill)
        canvas.drawRect(w * 0.36f, h * 0.14f, w * 0.49f, h * 0.96f, goldFill)
        // K spine + rising arrow bar + lower leg (champagne gold)
        canvas.drawRect(w * 0.55f, h * 0.18f, w * 0.67f, h * 0.96f, goldFill)
        val arrowPath = android.graphics.Path().apply {
            moveTo(w * 0.63f, h * 0.56f)
            lineTo(w * 0.96f, h * 0.14f)
            lineTo(w * 1.00f, h * 0.28f)
            lineTo(w * 0.67f, h * 0.68f)
            close()
        }
        canvas.drawPath(arrowPath, goldFill)
        val legPath = android.graphics.Path().apply {
            moveTo(w * 0.67f, h * 0.56f)
            lineTo(w * 0.78f, h * 0.48f)
            lineTo(w * 0.98f, h * 0.90f)
            lineTo(w * 0.84f, h * 0.90f)
            close()
        }
        canvas.drawPath(legPath, goldFill)
        canvas.restore()
    }

    private fun drawWrappedText(
        canvas: Canvas,
        text: String,
        x: Float,
        y: Float,
        width: Float,
        textSizeSp: Float,
        color: Int,
        bold: Boolean,
        isRtl: Boolean
    ): Float {
        val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            this.textSize = textSizeSp
            this.typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
        }
        val safeWidth = width.toInt().coerceAtLeast(24)
        val layout = StaticLayout.Builder
            .obtain(text, 0, text.length, tp, safeWidth)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setTextDirection(
                if (isRtl) TextDirectionHeuristics.RTL else TextDirectionHeuristics.FIRSTSTRONG_LTR
            )
            .setIncludePad(false)
            .build()
        canvas.save()
        canvas.translate(x, y)
        layout.draw(canvas)
        canvas.restore()
        return y + layout.height
    }

    fun renderPdfPreviewBitmaps(file: File, maxPages: Int = 8): List<Bitmap> {
        if (!file.exists()) return emptyList()
        val bitmaps = mutableListOf<Bitmap>()
        runCatching {
            ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    val count = min(renderer.pageCount, maxPages)
                    for (i in 0 until count) {
                        renderer.openPage(i).use { page ->
                            val scale = 2
                            val bitmap = Bitmap.createBitmap(
                                page.width * scale,
                                page.height * scale,
                                Bitmap.Config.ARGB_8888
                            )
                            bitmap.eraseColor(Color.WHITE)
                            page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            bitmaps.add(bitmap)
                        }
                    }
                }
            }
        }
        return bitmaps
    }
}
