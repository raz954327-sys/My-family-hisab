package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Message
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.AccountingEngine
import com.example.model.LoanRecord
import com.example.model.LocalizedStrings
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusBadge
import com.example.ui.theme.LocalHisabColors
import com.example.viewmodel.FamilyHisabUiData
import java.net.URLEncoder

@Composable
fun UdhaarScreen(
    state: FamilyHisabUiData,
    strings: LocalizedStrings,
    onAddLoan: (direction: String) -> Unit,
    onEditLoan: (LoanRecord) -> Unit,
    onDeleteLoan: (String) -> Unit,
    onRecordRepayment: (LoanRecord) -> Unit,
    onNotify: (String) -> Unit,
) {
    val context = LocalContext.current
    val colors = LocalHisabColors.current
    val cur = state.profile.currencySymbol
    val today = remember { AccountingEngine.todayIso() }

    var tabIndex by remember { mutableIntStateOf(0) }
    val direction = if (tabIndex == 0) "LENT" else "BORROWED"
    val accent = if (direction == "LENT") colors.receivable else colors.payable
    var search by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf("") }
    var pendingDeleteId by remember { mutableStateOf<String?>(null) }
    var shareConfirm by remember { mutableStateOf<Pair<LoanRecord, String>?>(null) } // loan to "WHATSAPP"|"SMS"

    val list = remember(state.loans, direction, search, statusFilter) {
        state.loans.filter { ln ->
            ln.direction == direction &&
                (statusFilter.isBlank() || ln.status == statusFilter) &&
                (search.isBlank() || ln.personName.contains(search.trim(), ignoreCase = true) || ln.phone.contains(search.trim()))
        }
    }

    val totalAmount = list.sumOf { it.amount }
    val totalPaid = list.sumOf { it.paidAmount }
    val totalRemaining = list.sumOf { it.remaining }

    val template = state.profile.reminderTemplate.ifBlank { strings.defaultReminderTemplate }

    fun buildMessage(loan: LoanRecord): String {
        val remStr = AccountingEngine.formatMoney(loan.remaining, cur)
        return template.replace("{amount}", remStr).replace("____", remStr)
    }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        TabRow(selectedTabIndex = tabIndex) {
            Tab(
                selected = tabIndex == 0,
                onClick = { tabIndex = 0 },
                text = { Text(strings.lentToOthers, maxLines = 1) },
                modifier = Modifier.testTag("udhaar_tab_lent"),
            )
            Tab(
                selected = tabIndex == 1,
                onClick = { tabIndex = 1 },
                text = { Text(strings.borrowedFromOthers, maxLines = 1) },
                modifier = Modifier.testTag("udhaar_tab_borrowed"),
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = if (direction == "LENT") strings.peopleToPayMe else strings.peopleToReceiveFromMe,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = accent,
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            LoanMiniStat("Total", AccountingEngine.formatMoney(totalAmount, cur))
                            LoanMiniStat(strings.paid, AccountingEngine.formatMoney(totalPaid, cur))
                            LoanMiniStat(strings.remaining, AccountingEngine.formatMoney(totalRemaining, cur), accent)
                        }
                        OutlinedTextField(
                            value = search,
                            onValueChange = { search = it },
                            placeholder = { Text("Search person / phone") },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilterChip(statusFilter.isBlank(), { statusFilter = "" }, { Text("All") })
                            FilterChip(statusFilter == "PENDING", { statusFilter = "PENDING" }, { Text(strings.pending) })
                            FilterChip(statusFilter == "PARTIAL", { statusFilter = "PARTIAL" }, { Text(strings.partial) })
                            FilterChip(statusFilter == "PAID", { statusFilter = "PAID" }, { Text(strings.paid) })
                        }
                    }
                }
            }

            if (list.isEmpty()) {
                item { EmptyStateCard(strings.noRecordsYet) }
            } else {
                items(list, key = { it.id }) { loan ->
                    val isOverdue = loan.remaining > 0.0 && loan.dueDateIso.isNotBlank() && loan.dueDateIso < today
                    val statusColor = when {
                        isOverdue -> MaterialTheme.colorScheme.error
                        loan.status == "PAID" -> colors.income
                        loan.status == "PARTIAL" -> colors.payable
                        else -> accent
                    }
                    val statusLabel = when {
                        isOverdue -> strings.overdue
                        loan.status == "PAID" -> strings.paid
                        loan.status == "PARTIAL" -> strings.partial
                        else -> strings.pending
                    }
                    val progress = if (loan.amount > 0) (loan.paidAmount / loan.amount).toFloat().coerceIn(0f, 1f) else 0f

                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 1.dp,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(loan.personName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    if (loan.phone.isNotBlank()) {
                                        Text(loan.phone, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                StatusBadge(statusLabel, statusColor)
                            }
                            if (loan.description.isNotBlank()) {
                                Text(loan.description, style = MaterialTheme.typography.bodySmall)
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${strings.amount}: ${AccountingEngine.formatMoney(loan.amount, cur)}", style = MaterialTheme.typography.bodySmall)
                                Text(
                                    "${strings.remaining}: ${AccountingEngine.formatMoney(loan.remaining, cur)}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = statusColor,
                                )
                            }
                            LinearProgressIndicator(
                                progress = { progress },
                                color = statusColor,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.fillMaxWidth().height(6.dp),
                            )
                            Text(
                                text = "Date: ${AccountingEngine.formatDateDisplay(loan.dateIso)}" +
                                    if (loan.dueDateIso.isNotBlank()) "  •  Due: ${AccountingEngine.formatDateDisplay(loan.dueDateIso)}" else "",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                if (loan.remaining > 0.0) {
                                    Button(
                                        onClick = { onRecordRepayment(loan) },
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                        modifier = Modifier.testTag("loan_repay_${loan.id}"),
                                    ) {
                                        Icon(Icons.Rounded.Payments, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(strings.recordPayment, style = MaterialTheme.typography.labelMedium)
                                    }
                                } else {
                                    Spacer(Modifier.width(1.dp))
                                }

                                Row {
                                    if (loan.remaining > 0.0) {
                                        IconButton(onClick = {
                                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                            cm?.setPrimaryClip(ClipData.newPlainText("Reminder", buildMessage(loan)))
                                            onNotify("Reminder message copied!")
                                        }) {
                                            Icon(Icons.Rounded.ContentCopy, contentDescription = strings.copyMessage, modifier = Modifier.size(18.dp))
                                        }
                                        IconButton(onClick = { shareConfirm = loan to "WHATSAPP" }) {
                                            Icon(Icons.Rounded.Message, contentDescription = strings.shareWhatsApp, tint = colors.income, modifier = Modifier.size(18.dp))
                                        }
                                        IconButton(onClick = { shareConfirm = loan to "SMS" }) {
                                            Icon(Icons.Rounded.Sms, contentDescription = strings.shareSms, tint = colors.receivable, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                    IconButton(onClick = { onEditLoan(loan) }) {
                                        Icon(Icons.Rounded.Edit, contentDescription = strings.edit, modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(onClick = { pendingDeleteId = loan.id }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = strings.delete, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(80.dp)) }
        }
    }

    // Explicit User Confirmation before opening WhatsApp or SMS!
    shareConfirm?.let { (loan, channel) ->
        val msg = buildMessage(loan)
        AlertDialog(
            onDismissRequest = { shareConfirm = null },
            title = { Text("Confirm $channel Reminder") },
            text = { Text("Open $channel for ${loan.personName} with this message?\n\n\"$msg\"") },
            confirmButton = {
                Button(onClick = {
                    val digits = loan.phone.replace(Regex("[^0-9+]"), "")
                    try {
                        if (channel == "WHATSAPP") {
                            val url = if (digits.isNotBlank()) {
                                "https://wa.me/$digits?text=${URLEncoder.encode(msg, "UTF-8")}"
                            } else {
                                "https://wa.me/?text=${URLEncoder.encode(msg, "UTF-8")}"
                            }
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                        } else {
                            val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:$digits")).apply {
                                putExtra("sms_body", msg)
                            }
                            context.startActivity(intent)
                        }
                    } catch (_: Exception) {
                        onNotify("App not available to open $channel.")
                    }
                    shareConfirm = null
                }) { Text("Open $channel") }
            },
            dismissButton = { OutlinedButton(onClick = { shareConfirm = null }) { Text(strings.cancel) } },
        )
    }

    pendingDeleteId?.let { id ->
        ConfirmDeleteDialog(
            title = strings.delete,
            message = strings.confirmDelete,
            confirmLabel = strings.delete,
            cancelLabel = strings.cancel,
            onConfirm = { onDeleteLoan(id); pendingDeleteId = null },
            onDismiss = { pendingDeleteId = null },
        )
    }
}

@Composable
private fun LoanMiniStat(label: String, value: String, color: androidx.compose.ui.graphics.Color? = null) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = color ?: MaterialTheme.colorScheme.onSurface,
        )
    }
}
