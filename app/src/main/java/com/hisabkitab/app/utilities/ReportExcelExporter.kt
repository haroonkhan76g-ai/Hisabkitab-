package com.hisabkitab.app.utilities

import com.hisabkitab.app.models.CurrencyOption
import com.hisabkitab.app.models.ReportLanguage
import com.hisabkitab.app.models.ReportSection
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

data class ReportExportOptions(
    val title: String,
    val personalName: String,
    val showPersonalDetails: Boolean,
    val customLogoFilePath: String?,
    val sections: Set<ReportSection>,
    val language: ReportLanguage,
    val currency: CurrencyOption
)

data class ExcelSheetData(
    val name: String,
    val headers: List<String>,
    val rows: List<List<ExcelCell>>
)

sealed interface ExcelCell {
    data class Text(val value: String) : ExcelCell
    data class CurrencyRupees(val value: Long) : ExcelCell
    data class WholeNumber(val value: Long) : ExcelCell
}

object ReportExcelExporter {

    fun buildSheets(
        bundle: CompleteReportBundle,
        options: ReportExportOptions
    ): List<ExcelSheetData> {
        val labels = ReportStrings.forLanguage(options.language)
        val sections = options.sections.ifEmpty { ReportSection.entries.toSet() }
        val sheets = mutableListOf<ExcelSheetData>()

        // Always include Executive Summary sheet
        val summaryRows = mutableListOf<List<ExcelCell>>()
        if (options.showPersonalDetails && options.personalName.isNotBlank()) {
            summaryRows.add(listOf(ExcelCell.Text(labels.preparedForLabel), ExcelCell.Text(options.personalName)))
        }
        summaryRows.add(listOf(ExcelCell.Text(labels.periodLabel), ExcelCell.Text(bundle.window.periodLabel)))
        bundle.comparisonWindow?.let {
            summaryRows.add(listOf(ExcelCell.Text(labels.compareLabel), ExcelCell.Text(it.periodLabel)))
        }
        summaryRows.add(listOf(ExcelCell.Text(labels.generatedOnLabel), ExcelCell.Text(DateTimeFormatter.formatDate(bundle.generatedAtMillis))))
        summaryRows.add(listOf(ExcelCell.Text(labels.totalIncome), ExcelCell.CurrencyRupees(bundle.overview.incomeComparison.currentRupees)))
        summaryRows.add(listOf(ExcelCell.Text(labels.totalExpenses), ExcelCell.CurrencyRupees(bundle.overview.expenseComparison.currentRupees)))
        summaryRows.add(listOf(ExcelCell.Text(labels.netCashflow), ExcelCell.CurrencyRupees(bundle.overview.netCashflowComparison.currentRupees)))
        summaryRows.add(listOf(ExcelCell.Text(labels.totalSavings), ExcelCell.CurrencyRupees(bundle.overview.savingsBalanceRupees)))
        summaryRows.add(listOf(ExcelCell.Text(labels.availableBalance), ExcelCell.CurrencyRupees(bundle.overview.availableBalanceRupees)))
        summaryRows.add(listOf(ExcelCell.Text(labels.pocketMoneyBalance), ExcelCell.CurrencyRupees(bundle.overview.pocketMoneyBalanceRupees)))
        summaryRows.add(listOf(ExcelCell.Text(labels.totalNetBalance), ExcelCell.CurrencyRupees(bundle.overview.totalNetBalanceRupees)))
        summaryRows.add(listOf(ExcelCell.Text(labels.budgetLimit), ExcelCell.CurrencyRupees(bundle.budgetReport.combinedSummary.totalBudgetRupees)))
        summaryRows.add(listOf(ExcelCell.Text(labels.budgetSpent), ExcelCell.CurrencyRupees(bundle.budgetReport.combinedSummary.totalSpentRupees)))
        summaryRows.add(
            listOf(
                ExcelCell.Text(labels.financialHealthScoreTitle),
                ExcelCell.Text(
                    bundle.financialHealth.scoreResult.score?.let { "$it / 100" } ?: labels.insufficientDataBadge
                )
            )
        )

        sheets.add(
            ExcelSheetData(
                name = sanitizeSheetName(if (options.language == ReportLanguage.URDU) "خلاصہ" else "Summary"),
                headers = listOf(labels.metricHeader, labels.amountHeader),
                rows = summaryRows
            )
        )

        if (ReportSection.INCOME in sections) {
            val rows = bundle.incomeReport.byCategory.map { item ->
                listOf(
                    ExcelCell.Text(item.categoryName),
                    ExcelCell.CurrencyRupees(item.amountRupees),
                    ExcelCell.CurrencyRupees(item.previousAmountRupees ?: 0L),
                    ExcelCell.CurrencyRupees(item.deltaRupees),
                    ExcelCell.WholeNumber(item.transactionCount.toLong()),
                    ExcelCell.Text("${item.sharePercentage}%")
                )
            }
            sheets.add(
                ExcelSheetData(
                    name = sanitizeSheetName(if (options.language == ReportLanguage.URDU) "آمدنی" else "Income"),
                    headers = listOf(labels.categoryHeader, labels.amountHeader, labels.compareLabel, labels.deltaHeader, labels.countHeader, labels.shareHeader),
                    rows = rows
                )
            )
            val sourceRows = bundle.incomeReport.byIncomeSource.map { item ->
                listOf(
                    ExcelCell.Text(item.sourceName),
                    ExcelCell.CurrencyRupees(item.amountRupees),
                    ExcelCell.CurrencyRupees(item.previousAmountRupees ?: 0L),
                    ExcelCell.CurrencyRupees(item.deltaRupees),
                    ExcelCell.WholeNumber(item.transactionCount.toLong()),
                    ExcelCell.Text("${item.sharePercentage}%")
                )
            }
            sheets.add(
                ExcelSheetData(
                    name = sanitizeSheetName(if (options.language == ReportLanguage.URDU) "ذرائع آمدنی" else "IncomeSources"),
                    headers = listOf(labels.incomeSourceHeader, labels.amountHeader, labels.compareLabel, labels.deltaHeader, labels.countHeader, labels.shareHeader),
                    rows = sourceRows
                )
            )
        }

        if (ReportSection.EXPENSES in sections) {
            val rows = bundle.expenseReport.byCategory.map { item ->
                listOf(
                    ExcelCell.Text(item.categoryName),
                    ExcelCell.CurrencyRupees(item.amountRupees),
                    ExcelCell.CurrencyRupees(item.previousAmountRupees ?: 0L),
                    ExcelCell.CurrencyRupees(item.deltaRupees),
                    ExcelCell.WholeNumber(item.transactionCount.toLong()),
                    ExcelCell.Text("${item.sharePercentage}%")
                )
            }
            sheets.add(
                ExcelSheetData(
                    name = sanitizeSheetName(if (options.language == ReportLanguage.URDU) "اخراجات" else "Expenses"),
                    headers = listOf(labels.categoryHeader, labels.amountHeader, labels.compareLabel, labels.deltaHeader, labels.countHeader, labels.shareHeader),
                    rows = rows
                )
            )
        }

        if (ReportSection.BUDGETS in sections) {
            val rows = bundle.budgetReport.rolloverAnalyses.map { item ->
                val snap = item.snapshot
                listOf(
                    ExcelCell.Text(snap.budget.name),
                    ExcelCell.Text(labels.budgetTypeLabel(snap.budget.budgetType)),
                    ExcelCell.CurrencyRupees(snap.baseBudgetRupees),
                    ExcelCell.CurrencyRupees(snap.carriedForwardRupees),
                    ExcelCell.CurrencyRupees(snap.effectiveLimitRupees),
                    ExcelCell.CurrencyRupees(snap.spentRupees),
                    ExcelCell.CurrencyRupees(snap.remainingRupees),
                    ExcelCell.Text("${snap.percentageUsed}%"),
                    ExcelCell.Text(
                        when {
                            snap.isExceeded -> labels.exceededBudgets
                            snap.isApproachingLimit -> labels.approachingBudgets
                            else -> labels.budgetStatusLabel(snap.budget.status)
                        }
                    )
                )
            }
            sheets.add(
                ExcelSheetData(
                    name = sanitizeSheetName(if (options.language == ReportLanguage.URDU) "بجٹ" else "Budgets"),
                    headers = listOf(labels.budgetHeader, labels.typeHeader, labels.baseHeader, labels.carryForwardHeader, labels.budgetLimit, labels.budgetSpent, labels.budgetRemaining, "%", labels.statusHeader),
                    rows = rows
                )
            )
        }

        if (ReportSection.SAVINGS in sections) {
            val rows = bundle.savingsReport.goalPerformance.map { gp ->
                listOf(
                    ExcelCell.Text(gp.goal.name),
                    ExcelCell.CurrencyRupees(gp.goal.targetAmountRupees),
                    ExcelCell.CurrencyRupees(gp.goal.savedAmountRupees),
                    ExcelCell.CurrencyRupees(gp.remainingRupees),
                    ExcelCell.Text("${gp.progressPercent}%"),
                    ExcelCell.CurrencyRupees(gp.periodContributedRupees),
                    ExcelCell.CurrencyRupees(gp.periodWithdrawnRupees),
                    ExcelCell.Text(labels.savingsGoalStatusLabel(gp.goal.status))
                )
            }
            sheets.add(
                ExcelSheetData(
                    name = sanitizeSheetName(if (options.language == ReportLanguage.URDU) "بچت" else "Savings"),
                    headers = listOf(labels.goalHeader, labels.targetHeader, labels.savedHeader, labels.remainingHeader, labels.progressHeader, labels.periodAddedHeader, labels.periodWithdrawnHeader, labels.statusHeader),
                    rows = rows
                )
            )
        }

        if (ReportSection.WALLETS in sections) {
            val rows = bundle.walletReport.walletItems.map { wi ->
                listOf(
                    ExcelCell.Text(wi.wallet.name),
                    ExcelCell.Text(labels.walletTypeLabel(wi.wallet.walletType)),
                    ExcelCell.CurrencyRupees(wi.openingBalanceRupees),
                    ExcelCell.CurrencyRupees(wi.periodIncomeRupees),
                    ExcelCell.CurrencyRupees(wi.periodExpenseRupees),
                    ExcelCell.CurrencyRupees(wi.currentBalanceRupees),
                    ExcelCell.Text("${wi.shareOfNetBalancePercent}%")
                )
            }
            sheets.add(
                ExcelSheetData(
                    name = sanitizeSheetName(if (options.language == ReportLanguage.URDU) "والٹس" else "Wallets"),
                    headers = listOf(labels.walletHeader, labels.typeHeader, labels.openingHeader, labels.totalIncome, labels.totalExpenses, labels.balanceHeader, labels.shareHeader),
                    rows = rows
                )
            )
        }

        if (ReportSection.POCKET_MONEY in sections) {
            val rows = bundle.pocketMoneyReport.snapshot.events.map { ev ->
                listOf(
                    ExcelCell.Text(DateTimeFormatter.formatDate(ev.dateMillis)),
                    ExcelCell.Text(labels.pocketMoneyKindLabel(ev.kind)),
                    ExcelCell.Text(ev.subWalletName),
                    ExcelCell.Text(ev.categoryName),
                    ExcelCell.CurrencyRupees(ev.amountRupees),
                    ExcelCell.Text(ev.description ?: "-")
                )
            }
            sheets.add(
                ExcelSheetData(
                    name = sanitizeSheetName(if (options.language == ReportLanguage.URDU) "پاکٹ منی" else "PocketMoney"),
                    headers = listOf(labels.dateHeader, labels.typeHeader, labels.walletHeader, labels.categoryHeader, labels.amountHeader, labels.descriptionHeader),
                    rows = rows
                )
            )
        }

        if (ReportSection.FINANCIAL_HEALTH in sections) {
            val rows = bundle.financialHealth.scoreResult.pillarScores.map { pillar ->
                listOf(
                    ExcelCell.Text(pillar.title),
                    ExcelCell.WholeNumber(pillar.score.toLong()),
                    ExcelCell.WholeNumber(pillar.maxScore.toLong()),
                    ExcelCell.Text(pillar.summary)
                )
            }
            sheets.add(
                ExcelSheetData(
                    name = sanitizeSheetName(if (options.language == ReportLanguage.URDU) "مالی صحت" else "HealthScore"),
                    headers = listOf(labels.pillarHeader, labels.scoreHeader, labels.maxHeader, labels.descriptionHeader),
                    rows = rows
                )
            )
        }

        if (ReportSection.ANNUAL_SUMMARY in sections) {
            val rows = bundle.annualSummary.monthlyBreakdown.map { m ->
                listOf(
                    ExcelCell.Text(m.monthLabel),
                    ExcelCell.CurrencyRupees(m.incomeRupees),
                    ExcelCell.CurrencyRupees(m.expenseRupees),
                    ExcelCell.CurrencyRupees(m.netSurplusRupees),
                    ExcelCell.CurrencyRupees(m.savingsNetRupees)
                )
            }
            sheets.add(
                ExcelSheetData(
                    name = sanitizeSheetName(if (options.language == ReportLanguage.URDU) "سالانہ" else "Annual"),
                    headers = listOf(labels.monthHeader, labels.totalIncome, labels.totalExpenses, labels.netCashflow, labels.totalSavings),
                    rows = rows
                )
            )
        }

        if (ReportSection.INCOME in sections || ReportSection.EXPENSES in sections || ReportSection.OVERVIEW in sections) {
            val rows = bundle.filteredTransactions.map { item ->
                listOf(
                    ExcelCell.Text(DateTimeFormatter.formatDate(item.transaction.transactionDateMillis)),
                    ExcelCell.Text(labels.transactionTypeLabel(item.transaction.type)),
                    ExcelCell.Text(item.transaction.categoryName),
                    ExcelCell.Text(item.transaction.incomeSourceName ?: "-"),
                    ExcelCell.Text(item.walletName),
                    ExcelCell.CurrencyRupees(item.transaction.amountRupees),
                    ExcelCell.Text(item.transaction.description ?: "-")
                )
            }
            sheets.add(
                ExcelSheetData(
                    name = sanitizeSheetName(if (options.language == ReportLanguage.URDU) "لین دین" else "Transactions"),
                    headers = listOf(labels.dateHeader, labels.typeHeader, labels.categoryHeader, labels.incomeSourceHeader, labels.walletHeader, labels.amountHeader, labels.descriptionHeader),
                    rows = rows
                )
            )
        }

        return sheets
    }

    fun exportToFile(
        outputFile: File,
        bundle: CompleteReportBundle,
        options: ReportExportOptions
    ): File {
        outputFile.parentFile?.mkdirs()
        val sheets = buildSheets(bundle, options)
        val isRtl = options.language.isRtl

        try {
            ZipOutputStream(BufferedOutputStream(FileOutputStream(outputFile))).use { zip ->
                writeZipEntry(zip, "[Content_Types].xml", buildContentTypesXml(sheets.size))
                writeZipEntry(zip, "_rels/.rels", buildRootRelsXml())
                writeZipEntry(zip, "xl/workbook.xml", buildWorkbookXml(sheets))
                writeZipEntry(zip, "xl/_rels/workbook.xml.rels", buildWorkbookRelsXml(sheets.size))
                writeZipEntry(zip, "xl/styles.xml", buildStylesXml(options.currency))
                sheets.forEachIndexed { index, sheet ->
                    writeZipEntry(zip, "xl/worksheets/sheet${index + 1}.xml", buildWorksheetXml(sheet, isRtl))
                }
            }
            return outputFile
        } catch (t: Throwable) {
            runCatching { outputFile.delete() }
            throw t
        }
    }

    private fun writeZipEntry(zip: ZipOutputStream, entryName: String, content: String) {
        zip.putNextEntry(ZipEntry(entryName))
        zip.write(content.toByteArray(Charsets.UTF_8))
        zip.closeEntry()
    }

    private fun buildContentTypesXml(sheetCount: Int): String = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">""")
        append("""<Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>""")
        append("""<Default Extension="xml" ContentType="application/xml"/>""")
        append("""<Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>""")
        append("""<Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>""")
        for (i in 1..sheetCount) {
            append("""<Override PartName="/xl/worksheets/sheet$i.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>""")
        }
        append("""</Types>""")
    }

    private fun buildRootRelsXml(): String =
        """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""" +
            """<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">""" +
            """<Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>""" +
            """</Relationships>"""

    private fun buildWorkbookXml(sheets: List<ExcelSheetData>): String = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">""")
        append("""<sheets>""")
        sheets.forEachIndexed { index, sheet ->
            append("""<sheet name="${escapeXml(sheet.name)}" sheetId="${index + 1}" r:id="rId${index + 1}"/>""")
        }
        append("""</sheets>""")
        append("""</workbook>""")
    }

    private fun buildWorkbookRelsXml(sheetCount: Int): String = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">""")
        for (i in 1..sheetCount) {
            append("""<Relationship Id="rId$i" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet$i.xml"/>""")
        }
        append("""<Relationship Id="rId${sheetCount + 1}" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>""")
        append("""</Relationships>""")
    }

    private fun buildStylesXml(currency: CurrencyOption): String {
        val escapedSym = escapeXml(currency.symbol)
        return """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
  <numFmts count="2">
    <numFmt numFmtId="164" formatCode="&quot;$escapedSym &quot;#,##0;&quot;-$escapedSym &quot;#,##0"/>
    <numFmt numFmtId="165" formatCode="#,##0"/>
  </numFmts>
  <fonts count="2">
    <font><sz val="11"/><name val="Calibri"/></font>
    <font><b/><sz val="11"/><color rgb="FFFFFFFF"/><name val="Calibri"/></font>
  </fonts>
  <fills count="3">
    <fill><patternFill patternType="none"/></fill>
    <fill><patternFill patternType="gray125"/></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FF065F46"/></patternFill></fill>
  </fills>
  <borders count="1">
    <border><left/><right/><top/><bottom/><diagonal/></border>
  </borders>
  <cellStyleXfs count="1">
    <xf numFmtId="0" fontId="0" fillId="0" borderId="0"/>
  </cellStyleXfs>
  <cellXfs count="4">
    <xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/>
    <xf numFmtId="0" fontId="1" fillId="2" borderId="0" xfId="0" applyFont="1" applyFill="1"/>
    <xf numFmtId="164" fontId="0" fillId="0" borderId="0" xfId="0" applyNumberFormat="1"/>
    <xf numFmtId="165" fontId="0" fillId="0" borderId="0" xfId="0" applyNumberFormat="1"/>
  </cellXfs>
</styleSheet>""".trimIndent()
    }

    private fun buildWorksheetXml(sheet: ExcelSheetData, isRtl: Boolean): String = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">""")
        append("""<sheetViews><sheetView tabSelected="1" workbookViewId="0"${if (isRtl) " rightToLeft=\"1\"" else ""}>""")
        append("""<pane ySplit="1" topLeftCell="A2" activePane="bottomLeft" state="frozen"/>""")
        append("""</sheetView></sheetViews>""")
        append("""<cols>""")
        sheet.headers.forEachIndexed { colIdx, header ->
            val maxLen = maxOf(
                header.length,
                sheet.rows.maxOfOrNull { row ->
                    when (val cell = row.getOrNull(colIdx)) {
                        is ExcelCell.Text -> cell.value.length
                        is ExcelCell.CurrencyRupees -> 16
                        is ExcelCell.WholeNumber -> 10
                        null -> 6
                    }
                } ?: 10
            ).coerceIn(10, 42)
            append("""<col min="${colIdx + 1}" max="${colIdx + 1}" width="${maxLen + 4}" customWidth="1"/>""")
        }
        append("""</cols>""")
        append("""<sheetData>""")

        // Header row (style index 1 = bold white on emerald)
        append("""<row r="1">""")
        sheet.headers.forEachIndexed { colIdx, header ->
            val ref = "${columnRef(colIdx)}1"
            append("""<c r="$ref" t="inlineStr" s="1"><is><t>${escapeXml(header)}</t></is></c>""")
        }
        append("""</row>""")

        // Data rows
        sheet.rows.forEachIndexed { rowIdx, row ->
            val excelRow = rowIdx + 2
            append("""<row r="$excelRow">""")
            row.forEachIndexed { colIdx, cell ->
                val ref = "${columnRef(colIdx)}$excelRow"
                when (cell) {
                    is ExcelCell.Text -> {
                        append("""<c r="$ref" t="inlineStr" s="0"><is><t>${escapeXml(cell.value)}</t></is></c>""")
                    }
                    is ExcelCell.CurrencyRupees -> {
                        append("""<c r="$ref" s="2"><v>${cell.value}</v></c>""")
                    }
                    is ExcelCell.WholeNumber -> {
                        append("""<c r="$ref" s="3"><v>${cell.value}</v></c>""")
                    }
                }
            }
            append("""</row>""")
        }

        append("""</sheetData>""")
        append("""</worksheet>""")
    }

    private fun columnRef(zeroBasedIndex: Int): String {
        var idx = zeroBasedIndex + 1
        val sb = StringBuilder()
        while (idx > 0) {
            val rem = (idx - 1) % 26
            sb.append(('A'.code + rem).toChar())
            idx = (idx - 1) / 26
        }
        return sb.reverse().toString()
    }

    private fun sanitizeSheetName(raw: String): String {
        val cleaned = raw.replace(Regex("[\\\\/?*\\[\\]:]"), " ").trim()
        return cleaned.take(31).ifEmpty { "Sheet" }
    }

    private fun escapeXml(input: String): String = buildString(input.length) {
        for (ch in input) {
            when (ch) {
                '&' -> append("&amp;")
                '<' -> append("&lt;")
                '>' -> append("&gt;")
                '"' -> append("&quot;")
                '\'' -> append("&apos;")
                else -> if (ch.code >= 0x20 || ch == '\n' || ch == '\r' || ch == '\t') append(ch)
            }
        }
    }
}
