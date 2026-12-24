package com.example.data

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.util.Xml
import com.example.model.AccountingEngine
import com.example.model.FamilyMember
import com.example.model.ImportedDraftRow
import com.example.model.LedgerCategory
import com.example.model.LedgerGroup
import com.example.model.LedgerTransaction
import com.example.model.LoanRecord
import com.example.model.LoanRepayment
import com.example.model.SavingsEntry
import com.example.model.SavingsGoal
import org.json.JSONArray
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.OutputStream
import java.util.UUID
import java.util.zip.Inflater
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

data class BackupPayload(
    val transactions: List<LedgerTransaction>,
    val groups: List<LedgerGroup>,
    val categories: List<LedgerCategory>,
    val members: List<FamilyMember>,
    val savingsGoals: List<SavingsGoal>,
    val savingsEntries: List<SavingsEntry>,
    val loans: List<LoanRecord>,
    val repayments: List<LoanRepayment>,
)

data class ImportParseResult(
    val rows: List<ImportedDraftRow>,
    val warning: String? = null,
)

object FileExchangeEngine {

    // ---------- CSV EXPORT ----------
    fun writeCsv(
        outputStream: OutputStream,
        appName: String,
        dateRangeLabel: String,
        currencySymbol: String,
        transactions: List<LedgerTransaction>,
        groupsById: Map<String, LedgerGroup>,
        categoriesById: Map<String, LedgerCategory>,
        membersById: Map<String, FamilyMember>,
    ) {
        val sb = StringBuilder()
        // UTF-8 BOM for proper Hindi / Urdu / Arabic rendering in Excel
        sb.append('\uFEFF')
        sb.appendLine("${csvCell(appName)},${csvCell("Date Range: $dateRangeLabel")}")
        sb.appendLine("Date,Type,Group,Category,Member,Description,Payment Method,Amount ($currencySymbol),Notes,Source")
        var totalIn = 0.0
        var totalOut = 0.0
        for (tx in transactions) {
            if (tx.kind == "INCOME") totalIn += tx.amount else totalOut += tx.amount
            sb.appendLine(
                listOf(
                    AccountingEngine.formatDateDisplay(tx.dateIso),
                    tx.kind,
                    groupsById[tx.groupId]?.name ?: tx.groupId,
                    categoriesById[tx.categoryId]?.name ?: tx.categoryId,
                    membersById[tx.memberId]?.name ?: "",
                    tx.description,
                    tx.paymentMethod,
                    "%.2f".format(tx.amount),
                    tx.notes,
                    if (tx.imported) "Imported Data" else "Manual",
                ).joinToString(",") { csvCell(it) }
            )
        }
        sb.appendLine()
        sb.appendLine("Total Income,,,,,,,${"%.2f".format(totalIn)}")
        sb.appendLine("Total Expense,,,,,,,${"%.2f".format(totalOut)}")
        sb.appendLine("Net Balance,,,,,,,${"%.2f".format(totalIn - totalOut)}")
        outputStream.write(sb.toString().toByteArray(Charsets.UTF_8))
        outputStream.flush()
    }

    private fun csvCell(raw: String): String {
        val escaped = raw.replace("\"", "\"\"").replace("\n", " ").replace("\r", " ")
        return "\"$escaped\""
    }

    // ---------- MULTI-SHEET XLSX EXPORT (Zero external dependency OOXML) ----------
    fun writeXlsx(
        outputStream: OutputStream,
        appName: String,
        dateRangeLabel: String,
        currencySymbol: String,
        transactions: List<LedgerTransaction>,
        savingsGoals: List<SavingsGoal>,
        savingsEntries: List<SavingsEntry>,
        loans: List<LoanRecord>,
        groupsById: Map<String, LedgerGroup>,
        categoriesById: Map<String, LedgerCategory>,
    ) {
        val totalIncome = transactions.filter { it.kind == "INCOME" }.sumOf { it.amount }
        val totalExpense = transactions.filter { it.kind == "EXPENSE" }.sumOf { it.amount }
        val totalDep = savingsEntries.filter { it.direction == "DEPOSIT" }.sumOf { it.amount }
        val totalWit = savingsEntries.filter { it.direction == "WITHDRAW" }.sumOf { it.amount }
        val totalSavings = (totalDep - totalWit).coerceAtLeast(0.0)
        val rec = loans.filter { it.direction == "LENT" }.sumOf { it.remaining }
        val pay = loans.filter { it.direction == "BORROWED" }.sumOf { it.remaining }

        val summaryRows = listOf(
            listOf(appName, "Date Range: $dateRangeLabel"),
            listOf("Metric", "Amount ($currencySymbol)"),
            listOf("Total Income", "%.2f".format(totalIncome)),
            listOf("Total Expenses", "%.2f".format(totalExpense)),
            listOf("Available Balance (Income - Expense - SavNet)", "%.2f".format(totalIncome - totalExpense - totalDep + totalWit)),
            listOf("Total Savings", "%.2f".format(totalSavings)),
            listOf("Outstanding Receivables (Lent)", "%.2f".format(rec)),
            listOf("Outstanding Payables (Borrowed)", "%.2f".format(pay)),
        )

        val txRows = mutableListOf(
            listOf("Date (DD-MM-YYYY)", "Type", "Group", "Category", "Description", "Payment Method", "Amount ($currencySymbol)", "Notes", "Label")
        )
        transactions.forEach { tx ->
            txRows.add(
                listOf(
                    AccountingEngine.formatDateDisplay(tx.dateIso),
                    tx.kind,
                    groupsById[tx.groupId]?.name ?: tx.groupId,
                    categoriesById[tx.categoryId]?.name ?: tx.categoryId,
                    tx.description,
                    tx.paymentMethod,
                    "%.2f".format(tx.amount),
                    tx.notes,
                    if (tx.imported) "Imported Data" else "Entry",
                )
            )
        }
        txRows.add(listOf("", "TOTAL INCOME", "", "", "", "", "%.2f".format(totalIncome), "", ""))
        txRows.add(listOf("", "TOTAL EXPENSE", "", "", "", "", "%.2f".format(totalExpense), "", ""))

        val savingsRows = mutableListOf(
            listOf("Date", "Goal", "Direction", "Amount ($currencySymbol)", "Notes")
        )
        val goalsById = savingsGoals.associateBy { it.id }
        savingsEntries.forEach { se ->
            savingsRows.add(
                listOf(
                    AccountingEngine.formatDateDisplay(se.dateIso),
                    goalsById[se.goalId]?.name ?: se.goalId,
                    se.direction,
                    "%.2f".format(se.amount),
                    se.notes,
                )
            )
        }

        val loanRows = mutableListOf(
            listOf("Date", "Direction", "Person", "Phone", "Amount", "Paid", "Remaining", "Due Date", "Status", "Notes")
        )
        loans.forEach { ln ->
            loanRows.add(
                listOf(
                    AccountingEngine.formatDateDisplay(ln.dateIso),
                    ln.direction,
                    ln.personName,
                    ln.phone,
                    "%.2f".format(ln.amount),
                    "%.2f".format(ln.paidAmount),
                    "%.2f".format(ln.remaining),
                    if (ln.dueDateIso.isNotBlank()) AccountingEngine.formatDateDisplay(ln.dueDateIso) else "",
                    ln.status,
                    ln.notes,
                )
            )
        }

        ZipOutputStream(outputStream).use { zip ->
            fun putText(name: String, content: String) {
                zip.putNextEntry(ZipEntry(name))
                zip.write(content.toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }

            putText(
                "[Content_Types].xml",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                <Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
                  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
                  <Default Extension="xml" ContentType="application/xml"/>
                  <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
                  <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
                  <Override PartName="/xl/worksheets/sheet2.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
                  <Override PartName="/xl/worksheets/sheet3.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
                  <Override PartName="/xl/worksheets/sheet4.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
                </Types>""".trimIndent()
            )
            putText(
                "_rels/.rels",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
                  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
                </Relationships>""".trimIndent()
            )
            putText(
                "xl/workbook.xml",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                <workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
                  <sheets>
                    <sheet name="Summary" sheetId="1" r:id="rId1"/>
                    <sheet name="Transactions" sheetId="2" r:id="rId2"/>
                    <sheet name="Savings" sheetId="3" r:id="rId3"/>
                    <sheet name="Udhaar" sheetId="4" r:id="rId4"/>
                  </sheets>
                </workbook>""".trimIndent()
            )
            putText(
                "xl/_rels/workbook.xml.rels",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
                  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
                  <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet2.xml"/>
                  <Relationship Id="rId3" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet3.xml"/>
                  <Relationship Id="rId4" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet4.xml"/>
                </Relationships>""".trimIndent()
            )
            putText("xl/worksheets/sheet1.xml", buildWorksheetXml(summaryRows))
            putText("xl/worksheets/sheet2.xml", buildWorksheetXml(txRows))
            putText("xl/worksheets/sheet3.xml", buildWorksheetXml(savingsRows))
            putText("xl/worksheets/sheet4.xml", buildWorksheetXml(loanRows))
        }
    }

    private fun buildWorksheetXml(rows: List<List<String>>): String {
        val sb = StringBuilder()
        sb.append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?><worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><sheetData>""")
        rows.forEachIndexed { rIdx, row ->
            val rNum = rIdx + 1
            sb.append("""<row r="$rNum">""")
            row.forEachIndexed { cIdx, cell ->
                val ref = "${colName(cIdx)}$rNum"
                val num = cell.toDoubleOrNull()
                if (num != null && !cell.startsWith("0") && cell.length <= 15 && rIdx > 0) {
                    sb.append("""<c r="$ref"><v>$cell</v></c>""")
                } else {
                    sb.append("""<c r="$ref" t="inlineStr"><is><t>${xmlEsc(cell)}</t></is></c>""")
                }
            }
            sb.append("</row>")
        }
        sb.append("</sheetData></worksheet>")
        return sb.toString()
    }

    private fun colName(index: Int): String {
        var i = index
        var name = ""
        while (i >= 0) {
            name = ('A' + (i % 26)) + name
            i = (i / 26) - 1
        }
        return name
    }

    private fun xmlEsc(s: String): String = s
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")

    // ---------- PDF REPORT EXPORT (Unicode Hindi / Urdu / English via Android Canvas) ----------
    fun writePdfReport(
        outputStream: OutputStream,
        appName: String,
        reportTitle: String,
        dateRangeLabel: String,
        currencySymbol: String,
        transactions: List<LedgerTransaction>,
        loans: List<LoanRecord>,
        savingsTotal: Double,
        groupsById: Map<String, LedgerGroup>,
        categoriesById: Map<String, LedgerCategory>,
    ) {
        val pdf = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        val margin = 36f
        val contentRight = pageWidth - margin

        val headerBg = Paint().apply { color = Color.rgb(10, 107, 76) }
        val linePaint = Paint().apply { color = Color.rgb(210, 222, 215); strokeWidth = 0.8f }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE; textSize = 18f; typeface = Typeface.DEFAULT_BOLD
        }
        val subHeaderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(220, 244, 232); textSize = 10f
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(20, 32, 26); textSize = 8.5f
        }
        val boldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(20, 32, 26); textSize = 9.5f; typeface = Typeface.DEFAULT_BOLD
        }
        val incPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(14, 122, 75); textSize = 8.5f; textAlign = Paint.Align.RIGHT
        }
        val expPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(185, 56, 44); textSize = 8.5f; textAlign = Paint.Align.RIGHT
        }

        val totalIncome = transactions.filter { it.kind == "INCOME" }.sumOf { it.amount }
        val totalExpense = transactions.filter { it.kind == "EXPENSE" }.sumOf { it.amount }

        var pageNum = 1
        var page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
        var canvas = page.canvas

        fun drawPageHeader() {
            canvas.drawRect(0f, 0f, pageWidth.toFloat(), 72f, headerBg)
            canvas.drawText(appName, margin, 32f, titlePaint)
            canvas.drawText("$reportTitle  |  $dateRangeLabel", margin, 52f, subHeaderPaint)
        }

        drawPageHeader()
        var y = 96f

        // Summary line
        canvas.drawText("Income: ${AccountingEngine.formatMoney(totalIncome, currencySymbol)}", margin, y, boldPaint)
        canvas.drawText("Expense: ${AccountingEngine.formatMoney(totalExpense, currencySymbol)}", 200f, y, boldPaint)
        canvas.drawText("Savings: ${AccountingEngine.formatMoney(savingsTotal, currencySymbol)}", 375f, y, boldPaint)
        y += 18f
        canvas.drawText("Net (Income - Expense): ${AccountingEngine.formatMoney(totalIncome - totalExpense, currencySymbol)}", margin, y, boldPaint)
        y += 16f
        canvas.drawLine(margin, y, contentRight, y, linePaint)
        y += 18f

        // Table Header
        canvas.drawText("Date", margin, y, boldPaint)
        canvas.drawText("Group / Category", 104f, y, boldPaint)
        canvas.drawText("Description", 250f, y, boldPaint)
        canvas.drawText("Mode", 420f, y, boldPaint)
        val amtHdr = Paint(boldPaint).apply { textAlign = Paint.Align.RIGHT }
        canvas.drawText("Amount", contentRight, y, amtHdr)
        y += 8f
        canvas.drawLine(margin, y, contentRight, y, linePaint)
        y += 14f

        for (tx in transactions) {
            if (y > pageHeight - 54f) {
                pdf.finishPage(page)
                pageNum++
                page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
                canvas = page.canvas
                drawPageHeader()
                y = 96f
            }
            val grp = groupsById[tx.groupId]?.name ?: tx.groupId
            val cat = categoriesById[tx.categoryId]?.name ?: tx.categoryId
            canvas.drawText(AccountingEngine.formatDateDisplay(tx.dateIso), margin, y, bodyPaint)
            canvas.drawText("$grp / $cat".take(28), 104f, y, bodyPaint)
            canvas.drawText(tx.description.ifBlank { "-" }.take(30), 250f, y, bodyPaint)
            canvas.drawText(tx.paymentMethod.take(12), 420f, y, bodyPaint)
            val prefix = if (tx.kind == "INCOME") "+" else "-"
            canvas.drawText(
                "$prefix${AccountingEngine.formatMoney(tx.amount, currencySymbol)}",
                contentRight,
                y,
                if (tx.kind == "INCOME") incPaint else expPaint
            )
            y += 16f
        }

        if (loans.isNotEmpty() && y < pageHeight - 90f) {
            y += 14f
            canvas.drawLine(margin, y, contentRight, y, linePaint)
            y += 18f
            canvas.drawText("Udhaar / Loans Summary", margin, y, boldPaint)
            y += 16f
            val rec = loans.filter { it.direction == "LENT" }.sumOf { it.remaining }
            val pay = loans.filter { it.direction == "BORROWED" }.sumOf { it.remaining }
            canvas.drawText("Pending Receivable (Lent): ${AccountingEngine.formatMoney(rec, currencySymbol)}", margin, y, bodyPaint)
            y += 14f
            canvas.drawText("Pending Payable (Borrowed): ${AccountingEngine.formatMoney(pay, currencySymbol)}", margin, y, bodyPaint)
        }

        pdf.finishPage(page)
        pdf.writeTo(outputStream)
        pdf.close()
        outputStream.flush()
    }

    // ---------- JSON FULL BACKUP EXPORT & IMPORT ----------
    fun exportJsonBackup(outputStream: OutputStream, payload: BackupPayload) {
        val root = JSONObject()
        root.put("version", 1)
        root.put("exportedAt", System.currentTimeMillis())

        root.put("transactions", JSONArray().apply {
            payload.transactions.forEach { t ->
                put(JSONObject().apply {
                    put("kind", t.kind); put("groupId", t.groupId); put("categoryId", t.categoryId)
                    put("memberId", t.memberId); put("amount", t.amount); put("dateIso", t.dateIso)
                    put("description", t.description); put("paymentMethod", t.paymentMethod)
                    put("notes", t.notes); put("imported", t.imported); put("importSource", t.importSource)
                })
            }
        })
        outputStream.write(root.toString(2).toByteArray(Charsets.UTF_8))
        outputStream.flush()
    }

    fun parseJsonBackupTransactions(jsonText: String): List<LedgerTransaction> {
        val root = JSONObject(jsonText)
        val arr = root.optJSONArray("transactions") ?: return emptyList()
        val list = mutableListOf<LedgerTransaction>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val amount = o.optDouble("amount", Double.NaN)
            val dateIso = o.optString("dateIso", "")
            if (amount.isNaN() || dateIso.isBlank()) continue
            list.add(
                LedgerTransaction(
                    kind = o.optString("kind", "EXPENSE"),
                    groupId = o.optString("groupId", "grp_other_exp"),
                    categoryId = o.optString("categoryId", "cat_oth_misc"),
                    memberId = o.optString("memberId", ""),
                    amount = amount.coerceAtLeast(0.0),
                    dateIso = dateIso,
                    description = o.optString("description", ""),
                    paymentMethod = o.optString("paymentMethod", "Cash"),
                    notes = o.optString("notes", ""),
                    imported = true,
                    importSource = "Backup Restore",
                )
            )
        }
        return list
    }

    // ---------- IMPORT OLD DATA (CSV, XLSX, PDF) ----------
    fun parseImportFile(
        context: Context,
        uri: Uri,
        mimeType: String,
        defaultYear: Int,
        groups: List<LedgerGroup>,
        categories: List<LedgerCategory>,
        existingTransactions: List<LedgerTransaction>,
    ): ImportParseResult {
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: return ImportParseResult(emptyList(), "Could not read selected file.")

        val nameLower = (uri.lastPathSegment ?: "").lowercase()
        val rawRows: List<List<String>> = when {
            mimeType.contains("spreadsheet") || nameLower.endsWith(".xlsx") -> parseXlsxRows(bytes)
            mimeType.contains("pdf") || nameLower.endsWith(".pdf") -> {
                val lines = extractPdfTextLines(bytes)
                if (lines.isEmpty()) {
                    return ImportParseResult(
                        emptyList(),
                        "This PDF appears to be scanned or image-based. No text was invented—please convert it to Excel/CSV or enter unclear records manually."
                    )
                }
                lines.map { it.split(Regex("""\s{2,}|\t|,|\|""")).filter { tok -> tok.isNotBlank() } }
            }
            else -> parseCsvRows(String(bytes, Charsets.UTF_8))
        }

        if (rawRows.isEmpty()) {
            return ImportParseResult(emptyList(), "No readable rows found in the file.")
        }

        return buildDraftRows(rawRows, defaultYear, groups, categories, existingTransactions)
    }

    private fun parseCsvRows(text: String): List<List<String>> {
        val cleaned = text.removePrefix("\uFEFF")
        val rows = mutableListOf<List<String>>()
        for (line in cleaned.lineSequence()) {
            if (line.isBlank()) continue
            val row = mutableListOf<String>()
            val cur = StringBuilder()
            var inQuotes = false
            var i = 0
            while (i < line.length) {
                val ch = line[i]
                when {
                    ch == '"' && inQuotes && i + 1 < line.length && line[i + 1] == '"' -> {
                        cur.append('"'); i++
                    }
                    ch == '"' -> inQuotes = !inQuotes
                    ch == ',' && !inQuotes -> { row.add(cur.toString().trim()); cur.clear() }
                    else -> cur.append(ch)
                }
                i++
            }
            row.add(cur.toString().trim())
            rows.add(row)
        }
        return rows
    }

    private fun parseXlsxRows(bytes: ByteArray): List<List<String>> {
        val sharedStrings = mutableListOf<String>()
        var sheetXml: ByteArray? = null
        ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                when {
                    entry.name == "xl/sharedStrings.xml" -> {
                        sharedStrings.addAll(readSharedStrings(zis.readBytes()))
                    }
                    sheetXml == null && entry.name.startsWith("xl/worksheets/sheet") && entry.name.endsWith(".xml") -> {
                        sheetXml = zis.readBytes()
                    }
                }
                entry = zis.nextEntry
            }
        }
        val xmlBytes = sheetXml ?: return emptyList()
        val parser = Xml.newPullParser()
        parser.setInput(ByteArrayInputStream(xmlBytes), "UTF-8")
        val rows = mutableListOf<List<String>>()
        var currentRow = mutableListOf<String>()
        var cellType = ""
        var inVal = false
        var valText = StringBuilder()
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> when (parser.name) {
                    "row" -> currentRow = mutableListOf()
                    "c" -> cellType = parser.getAttributeValue(null, "t") ?: ""
                    "v", "t" -> { inVal = true; valText = StringBuilder() }
                }
                XmlPullParser.TEXT -> if (inVal) valText.append(parser.text)
                XmlPullParser.END_TAG -> when (parser.name) {
                    "v", "t" -> {
                        inVal = false
                        val raw = valText.toString().trim()
                        val resolved = if (cellType == "s") {
                            sharedStrings.getOrNull(raw.toIntOrNull() ?: -1) ?: raw
                        } else raw
                        if (parser.name == "v" || cellType == "inlineStr") {
                            currentRow.add(resolved)
                        }
                    }
                    "row" -> if (currentRow.any { it.isNotBlank() }) rows.add(currentRow)
                }
            }
            event = parser.next()
        }
        return rows
    }

    private fun readSharedStrings(bytes: ByteArray): List<String> {
        val result = mutableListOf<String>()
        val parser = Xml.newPullParser()
        parser.setInput(ByteArrayInputStream(bytes), "UTF-8")
        var inT = false
        val sb = StringBuilder()
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> if (parser.name == "t") { inT = true; sb.clear() }
                XmlPullParser.TEXT -> if (inT) sb.append(parser.text)
                XmlPullParser.END_TAG -> if (parser.name == "t") { inT = false; result.add(sb.toString()) }
            }
            event = parser.next()
        }
        return result
    }

    private fun extractPdfTextLines(pdfBytes: ByteArray): List<String> {
        val rawStr = String(pdfBytes, Charsets.ISO_8859_1)
        val lines = mutableListOf<String>()
        val streamRegex = Regex("""stream\r?\n([\s\S]*?)\r?\nendstream""")
        for (match in streamRegex.findAll(rawStr)) {
            val streamBytes = match.groupValues[1].toByteArray(Charsets.ISO_8859_1)
            val decoded = try {
                val inflater = Inflater()
                inflater.setInput(streamBytes)
                val out = ByteArrayOutputStream()
                val buf = ByteArray(1024)
                while (!inflater.finished() && out.size() < 2_000_000) {
                    val count = inflater.inflate(buf)
                    if (count <= 0) break
                    out.write(buf, 0, count)
                }
                inflater.end()
                out.toString(Charsets.ISO_8859_1)
            } catch (_: Exception) {
                String(streamBytes, Charsets.ISO_8859_1)
            }
            val tjRegex = Regex("""\(([^()]{1,200})\)\s*Tj""")
            val collected = tjRegex.findAll(decoded).map { it.groupValues[1].trim() }.filter { it.isNotBlank() }.toList()
            if (collected.isNotEmpty()) {
                lines.addAll(collected.chunked(4).map { it.joinToString("  ") })
            }
        }
        return lines.filter { it.any { ch -> ch.isDigit() } }
    }

    private fun buildDraftRows(
        rows: List<List<String>>,
        defaultYear: Int,
        groups: List<LedgerGroup>,
        categories: List<LedgerCategory>,
        existingTransactions: List<LedgerTransaction>,
    ): ImportParseResult {
        val drafts = mutableListOf<ImportedDraftRow>()
        val header = rows.firstOrNull()?.map { it.lowercase() } ?: emptyList()
        val hasHeader = header.any { it.contains("date") || it.contains("amount") || it.contains("desc") || it.contains("type") }
        val startIdx = if (hasHeader) 1 else 0

        val expGroupDefault = groups.firstOrNull { it.id == "grp_home" } ?: groups.firstOrNull { it.kind == "EXPENSE" }
        val incGroupDefault = groups.firstOrNull { it.id == "inc_other" } ?: groups.firstOrNull { it.kind == "INCOME" }

        for (i in startIdx until rows.size) {
            val row = rows[i]
            if (row.size < 2) continue
            val joined = row.joinToString(" ").lowercase()
            if (joined.startsWith("total") || joined.contains("net balance")) continue

            var dateIso: String? = null
            var amount: Double? = null
            val textParts = mutableListOf<String>()
            var kind = "EXPENSE"

            for (cell in row) {
                val lower = cell.lowercase().trim()
                if (lower == "income" || lower == "credit" || lower == "cr" || lower == "आय") {
                    kind = "INCOME"; continue
                }
                if (lower == "expense" || lower == "debit" || lower == "dr" || lower == "खर्च") {
                    kind = "EXPENSE"; continue
                }
                if (dateIso == null) {
                    val parsedDate = AccountingEngine.parseFlexibleDateToIso(cell)
                    if (parsedDate != null) { dateIso = parsedDate; continue }
                }
                val numCandidate = cell.replace(Regex("[₹,Rs$€£\\s]"), "")
                val parsedNum = numCandidate.toDoubleOrNull()
                if (parsedNum != null && parsedNum > 0.0 && amount == null && numCandidate.matches(Regex("""^\d+(\.\d{1,2})?$"""))) {
                    amount = parsedNum; continue
                }
                if (cell.isNotBlank()) textParts.add(cell)
            }

            val needsReview = dateIso == null || amount == null
            val reasons = mutableListOf<String>()
            if (dateIso == null) reasons.add("Date unclear")
            if (amount == null) reasons.add("Amount missing")

            val finalDate = dateIso ?: "%04d-01-01".format(defaultYear)
            val finalAmount = amount ?: 0.0
            val desc = textParts.joinToString(" - ").take(180).ifBlank { "Imported Row" }

            val matchedCat = categories.firstOrNull { c ->
                c.kind == kind && (desc.lowercase().contains(c.name.lowercase()) || (c.nameHi.isNotBlank() && desc.contains(c.nameHi)))
            }
            val grpId = matchedCat?.groupId ?: (if (kind == "INCOME") incGroupDefault?.id else expGroupDefault?.id) ?: "grp_other_exp"
            val catId = matchedCat?.id ?: categories.firstOrNull { it.groupId == grpId }?.id ?: "cat_oth_misc"

            val dup = !needsReview && AccountingEngine.isDuplicate(finalDate, finalAmount, desc, kind, existingTransactions)

            drafts.add(
                ImportedDraftRow(
                    tempId = UUID.randomUUID().toString(),
                    dateIso = finalDate,
                    description = desc,
                    amount = finalAmount,
                    kind = kind,
                    groupId = grpId,
                    categoryId = catId,
                    paymentMethod = "Cash",
                    needsReview = needsReview,
                    reviewReason = reasons.joinToString(", "),
                    duplicate = dup,
                    selected = !needsReview && !dup,
                )
            )
        }

        val warn = if (drafts.any { it.needsReview }) {
            "Some rows have missing or uncertain dates/amounts and are marked for manual review."
        } else null
        return ImportParseResult(drafts, warn)
    }
}
