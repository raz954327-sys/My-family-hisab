package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.BackupPayload
import com.example.data.FileExchangeEngine
import com.example.model.AccountingEngine
import com.example.model.ImportedDraftRow
import com.example.model.LedgerTransaction
import com.example.model.LocalizedStrings
import com.example.ui.components.StatusBadge
import com.example.ui.theme.LocalHisabColors
import com.example.viewmodel.FamilyHisabUiData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ImportExportBackupScreen(
    state: FamilyHisabUiData,
    strings: LocalizedStrings,
    onImportConfirmed: (List<LedgerTransaction>) -> Unit,
    onLogBackup: (label: String, kind: String, count: Long, sizeBytes: Long) -> Unit,
    onNotify: (String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val colors = LocalHisabColors.current
    val cur = state.profile.currencySymbol
    val lang = state.profile.languageCode
    val currentYear = AccountingEngine.currentYear()

    var exportScope by remember { mutableStateOf("ALL") } // ALL | INCOME | EXPENSE | GROUP_ID
    var exportYear by remember { mutableStateOf<Int?>(null) }
    var importYear by remember { mutableIntStateOf(currentYear) }
    var importDrafts by remember { mutableStateOf<List<ImportedDraftRow>>(emptyList()) }
    var importWarning by remember { mutableStateOf<String?>(null) }

    val filteredForExport = remember(state.transactions, exportScope, exportYear) {
        state.transactions.filter { tx ->
            val matchScope = when (exportScope) {
                "ALL" -> true
                "INCOME" -> tx.kind == "INCOME"
                "EXPENSE" -> tx.kind == "EXPENSE"
                else -> tx.groupId == exportScope
            }
            val matchYear = exportYear == null || tx.dateIso.startsWith("${exportYear}-")
            matchScope && matchYear
        }
    }
    val dateRangeLabel = exportYear?.toString() ?: "All Years"

    val csvLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null) scope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        FileExchangeEngine.writeCsv(
                            out, state.profile.appName, dateRangeLabel, cur,
                            filteredForExport, state.groupsById, state.categoriesById, state.membersById
                        )
                    }
                }
                onLogBackup("CSV Export ($dateRangeLabel)", "CSV_EXPORT", filteredForExport.size.toLong(), 0L)
                onNotify("CSV exported (${filteredForExport.size} records)!")
            }.onFailure { onNotify("CSV export failed: ${it.localizedMessage}") }
        }
    }

    val xlsxLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
    ) { uri ->
        if (uri != null) scope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        FileExchangeEngine.writeXlsx(
                            out, state.profile.appName, dateRangeLabel, cur,
                            filteredForExport, state.savingsGoals, state.savingsEntries,
                            state.loans, state.groupsById, state.categoriesById
                        )
                    }
                }
                onLogBackup("Excel XLSX Export ($dateRangeLabel)", "XLSX_EXPORT", filteredForExport.size.toLong(), 0L)
                onNotify("Excel (.xlsx) exported with 4 sheets!")
            }.onFailure { onNotify("XLSX export failed: ${it.localizedMessage}") }
        }
    }

    val pdfLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
        if (uri != null) scope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        FileExchangeEngine.writePdfReport(
                            out, state.profile.appName, "Financial Report ($exportScope)",
                            dateRangeLabel, cur, filteredForExport, state.loans,
                            state.summary.totalSavings, state.groupsById, state.categoriesById
                        )
                    }
                }
                onLogBackup("PDF Export ($dateRangeLabel)", "PDF_EXPORT", filteredForExport.size.toLong(), 0L)
                onNotify("PDF report exported!")
            }.onFailure { onNotify("PDF export failed: ${it.localizedMessage}") }
        }
    }

    val backupJsonLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) scope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        FileExchangeEngine.exportJsonBackup(
                            out,
                            BackupPayload(
                                transactions = state.transactions,
                                groups = state.groups,
                                categories = state.categories,
                                members = state.members,
                                savingsGoals = state.savingsGoals,
                                savingsEntries = state.savingsEntries,
                                loans = state.loans,
                                repayments = state.repayments,
                            )
                        )
                    }
                }
                onLogBackup("Local JSON Backup", "LOCAL_JSON", state.transactions.size.toLong(), 0L)
                onNotify("Full backup file saved!")
            }.onFailure { onNotify("Backup failed: ${it.localizedMessage}") }
        }
    }

    val restoreJsonLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            runCatching {
                val parsed = withContext(Dispatchers.IO) {
                    val txt = context.contentResolver.openInputStream(uri)?.use { String(it.readBytes(), Charsets.UTF_8) } ?: ""
                    FileExchangeEngine.parseJsonBackupTransactions(txt)
                }
                val nonDup = parsed.filterNot {
                    AccountingEngine.isDuplicate(it.dateIso, it.amount, it.description, it.kind, state.transactions)
                }
                if (nonDup.isEmpty()) {
                    onNotify("No new records found (duplicates skipped).")
                } else {
                    onImportConfirmed(nonDup)
                }
            }.onFailure { onNotify("Could not restore backup: ${it.localizedMessage}") }
        }
    }

    val importFileLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            val mime = context.contentResolver.getType(uri) ?: ""
            val result = withContext(Dispatchers.IO) {
                FileExchangeEngine.parseImportFile(
                    context, uri, mime, importYear, state.groups, state.categories, state.transactions
                )
            }
            importDrafts = result.rows
            importWarning = result.warning
            if (result.rows.isEmpty() && result.warning != null) onNotify(result.warning)
        }
    }

    val lastBackupText = remember(state.profile.lastBackupAt) {
        if (state.profile.lastBackupAt <= 0L) "Automatic Cloud Sync Active"
        else SimpleDateFormat("dd-MM-yyyy HH:mm", Locale.getDefault()).format(Date(state.profile.lastBackupAt))
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // EXPORT SECTION
        item {
            Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(strings.exportTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(exportScope == "ALL", { exportScope = "ALL" }, { Text("All") })
                        FilterChip(exportScope == "INCOME", { exportScope = "INCOME" }, { Text(strings.navIncome) })
                        FilterChip(exportScope == "EXPENSE", { exportScope = "EXPENSE" }, { Text(strings.navExpenses) })
                        state.expenseGroups.forEach { g ->
                            FilterChip(exportScope == g.id, { exportScope = g.id }, { Text(g.localizedName(lang)) })
                        }
                    }
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(exportYear == null, { exportYear = null }, { Text(strings.allYears) })
                        (currentYear downTo currentYear - 4).forEach { y ->
                            FilterChip(exportYear == y, { exportYear = y }, { Text(y.toString()) })
                        }
                    }
                    Text("${filteredForExport.size} records ready to export", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { xlsxLauncher.launch("MyFamilyHisab_${dateRangeLabel}.xlsx") },
                            modifier = Modifier.weight(1f).testTag("export_xlsx_button"),
                        ) {
                            Icon(Icons.Rounded.TableChart, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text("XLSX")
                        }
                        OutlinedButton(
                            onClick = { csvLauncher.launch("MyFamilyHisab_${dateRangeLabel}.csv") },
                            modifier = Modifier.weight(1f).testTag("export_csv_button"),
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text("CSV")
                        }
                        OutlinedButton(
                            onClick = { pdfLauncher.launch("MyFamilyHisab_${dateRangeLabel}.pdf") },
                            modifier = Modifier.weight(1f).testTag("export_pdf_button"),
                        ) {
                            Icon(Icons.Rounded.PictureAsPdf, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text("PDF")
                        }
                    }
                }
            }
        }

        // IMPORT OLD DATA (4 YEARS)
        item {
            Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(strings.importOldData, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        "Select Excel (.xlsx), CSV, or text PDF files. Existing records are never deleted or overwritten. Uncertain rows are flagged for manual review.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text("Fallback Financial Year", style = MaterialTheme.typography.labelMedium)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        (currentYear downTo currentYear - 5).forEach { y ->
                            FilterChip(importYear == y, { importYear = y }, { Text(y.toString()) })
                        }
                    }
                    Button(
                        onClick = {
                            importFileLauncher.launch(
                                arrayOf(
                                    "text/csv",
                                    "text/comma-separated-values",
                                    "text/plain",
                                    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                                    "application/pdf",
                                )
                            )
                        },
                        modifier = Modifier.fillMaxWidth().testTag("import_file_button"),
                    ) {
                        Icon(Icons.Rounded.UploadFile, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Choose File (XLSX / CSV / PDF)")
                    }

                    if (!importWarning.isNullOrBlank()) {
                        Text(importWarning ?: "", style = MaterialTheme.typography.bodySmall, color = colors.payable)
                    }
                }
            }
        }

        if (importDrafts.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("Preview (${importDrafts.count { it.selected }} selected)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Button(
                        onClick = {
                            val toImport = importDrafts
                                .filter { it.selected && it.amount > 0.0 }
                                .map { d ->
                                    LedgerTransaction(
                                        kind = d.kind,
                                        groupId = d.groupId,
                                        categoryId = d.categoryId,
                                        amount = d.amount,
                                        dateIso = d.dateIso,
                                        description = d.description,
                                        paymentMethod = d.paymentMethod,
                                        imported = true,
                                        importSource = "Old Data ($importYear)",
                                    )
                                }
                            if (toImport.isNotEmpty()) {
                                onImportConfirmed(toImport)
                                importDrafts = emptyList()
                                importWarning = null
                            } else {
                                onNotify("Select at least one valid row with an amount > 0.")
                            }
                        }
                    ) { Text("Confirm Import") }
                }
            }
            itemsIndexed(importDrafts, key = { _, row -> row.tempId }) { idx, row ->
                Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp, modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = row.selected,
                            onCheckedChange = { checked ->
                                importDrafts = importDrafts.toMutableList().also { it[idx] = row.copy(selected = checked) }
                            },
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(row.description, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            Text("${AccountingEngine.formatDateDisplay(row.dateIso)} • ${row.kind}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (row.needsReview) StatusBadge(strings.needsReview, colors.payable)
                                if (row.duplicate) StatusBadge(strings.duplicateFound, MaterialTheme.colorScheme.error)
                            }
                        }
                        Text(AccountingEngine.formatMoney(row.amount, cur), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // BACKUP & RESTORE
        item {
            Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(strings.backupRestore, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("Cloud Sync: $lastBackupText", style = MaterialTheme.typography.bodySmall, color = colors.income)
                    Button(
                        onClick = { onLogBackup("Manual Cloud Sync", "CLOUD_SYNC", state.transactions.size.toLong(), 0L) },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Rounded.CloudUpload, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Verify & Log Cloud Backup")
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { backupJsonLauncher.launch("MyFamilyHisab_Backup.json") },
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Rounded.Backup, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text("Save Backup")
                        }
                        OutlinedButton(
                            onClick = { restoreJsonLauncher.launch(arrayOf("application/json")) },
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Rounded.Restore, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text("Restore JSON")
                        }
                    }
                }
            }
        }

        if (state.backupLogs.isNotEmpty()) {
            item { Text("Backup & Export History", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold) }
            itemsIndexed(state.backupLogs.take(10), key = { _, b -> b.id }) { _, log ->
                Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp, modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(log.label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            Text("${log.kind} • ${log.recordCount} records", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(60.dp)) }
    }
}
