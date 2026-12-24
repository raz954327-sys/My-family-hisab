package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.AccountingEngine
import com.example.model.LedgerFilter
import com.example.model.LedgerGroup
import com.example.model.LedgerTransaction
import com.example.model.LocalizedStrings
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusBadge
import com.example.ui.components.iconForKey
import com.example.ui.components.parseHexColor
import com.example.ui.theme.LocalHisabColors
import com.example.viewmodel.FamilyHisabUiData

@Composable
fun LedgerScreen(
    kind: String, // "INCOME" or "EXPENSE"
    state: FamilyHisabUiData,
    strings: LocalizedStrings,
    onAddTransaction: (groupId: String?, categoryId: String?) -> Unit,
    onEditTransaction: (LedgerTransaction) -> Unit,
    onDeleteTransaction: (String) -> Unit,
    onAddGroup: (String) -> Unit,
    onAddCategory: (groupId: String, kind: String) -> Unit,
) {
    val colors = LocalHisabColors.current
    val cur = state.profile.currencySymbol
    val lang = state.profile.languageCode
    val accent = if (kind == "INCOME") colors.income else colors.expense
    val groups = if (kind == "INCOME") state.incomeGroups else state.expenseGroups

    var selectedGroupId by remember(kind) { mutableStateOf<String?>(null) }
    var searchText by remember { mutableStateOf("") }
    var filterYear by remember { mutableStateOf<Int?>(null) }
    var filterMonth by remember { mutableStateOf<Int?>(null) }
    var filterPayment by remember { mutableStateOf("") }
    var showFilterDialog by remember { mutableStateOf(false) }
    var pendingDeleteId by remember { mutableStateOf<String?>(null) }

    val selectedGroup: LedgerGroup? = selectedGroupId?.let { state.groupsById[it] }

    val filteredTransactions = remember(state.transactions, kind, selectedGroupId, searchText, filterYear, filterMonth, filterPayment) {
        AccountingEngine.filterTransactions(
            transactions = state.transactions,
            filter = LedgerFilter(
                kind = kind,
                groupId = selectedGroupId ?: "",
                year = filterYear,
                month = filterMonth,
                paymentMethod = filterPayment,
                searchQuery = searchText,
            ),
            groupsById = state.groupsById,
            categoriesById = state.categoriesById,
            membersById = state.membersById,
        )
    }

    val totalAmount = remember(filteredTransactions) { filteredTransactions.sumOf { it.amount } }
    val groupTotals = remember(state.transactions, kind, filterYear, filterMonth) {
        AccountingEngine.filterTransactions(
            transactions = state.transactions,
            filter = LedgerFilter(kind = kind, year = filterYear, month = filterMonth),
            groupsById = state.groupsById,
            categoriesById = state.categoriesById,
            membersById = state.membersById,
        ).groupBy { it.groupId }.mapValues { (_, list) -> list.sumOf { it.amount } }
    }

    val groupCategories = remember(selectedGroupId, state.categories) {
        if (selectedGroupId == null) emptyList()
        else state.categories.filter { it.groupId == selectedGroupId }.sortedBy { it.sortOrder }
    }

    val categoryTotals = remember(filteredTransactions) {
        filteredTransactions.groupBy { it.categoryId }.mapValues { (_, list) -> list.sumOf { it.amount } }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Header total card
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            if (selectedGroup != null) {
                                IconButton(onClick = { selectedGroupId = null }) {
                                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                                }
                            }
                            Column {
                                Text(
                                    text = selectedGroup?.localizedName(lang) ?: if (kind == "INCOME") strings.totalIncome else strings.totalExpenses,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = AccountingEngine.formatMoney(totalAmount, cur),
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = accent,
                                )
                            }
                        }
                        IconButton(onClick = { showFilterDialog = true }, modifier = Modifier.testTag("ledger_filter_button")) {
                            Icon(Icons.Rounded.FilterList, contentDescription = strings.filter, tint = MaterialTheme.colorScheme.primary)
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = searchText,
                        onValueChange = { searchText = it },
                        placeholder = { Text(strings.searchHistory) },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().testTag("ledger_search_input"),
                    )

                    if (filterYear != null || filterMonth != null || filterPayment.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                        ) {
                            filterYear?.let { FilterChip(true, { filterYear = null }, { Text("$it ×") }) }
                            filterMonth?.let { FilterChip(true, { filterMonth = null }, { Text("${AccountingEngine.monthName(it, lang)} ×") }) }
                            if (filterPayment.isNotBlank()) FilterChip(true, { filterPayment = "" }, { Text("$filterPayment ×") })
                            TextButton(onClick = { filterYear = null; filterMonth = null; filterPayment = "" }) {
                                Text(strings.clearFilter)
                            }
                        }
                    }
                }
            }
        }

        // Group Selector or Category Breakdown
        if (selectedGroup == null) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = if (kind == "INCOME") "Income Sources" else "Family Expense Groups",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    TextButton(onClick = { onAddGroup(kind) }, modifier = Modifier.testTag("add_group_button")) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(strings.addGroup)
                    }
                }
            }

            items(groups.chunked(2), key = { it.joinToString("_") { g -> g.id } }) { pair ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    pair.forEach { grp ->
                        val gColor = parseHexColor(grp.colorHex)
                        val gAmt = groupTotals[grp.id] ?: 0.0
                        Surface(
                            onClick = { selectedGroupId = grp.id },
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            tonalElevation = 1.dp,
                            modifier = Modifier.weight(1f).testTag("group_card_${grp.id}"),
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = gColor.copy(alpha = 0.14f),
                                        modifier = Modifier.size(36.dp),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(iconForKey(grp.iconKey), contentDescription = null, tint = gColor, modifier = Modifier.size(20.dp))
                                        }
                                    }
                                    IconButton(onClick = { onAddCategory(grp.id, kind) }) {
                                        Icon(Icons.Rounded.Add, contentDescription = strings.addCategory, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                                    }
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = grp.localizedName(lang),
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = AccountingEngine.formatMoney(gAmt, cur),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (gAmt > 0) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        } else {
            // Selected group detailed category breakdown (e.g., Father direct cash vs medicines vs clothes vs household!)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("Categories (${groupCategories.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    TextButton(onClick = { onAddCategory(selectedGroup.id, kind) }, modifier = Modifier.testTag("add_category_button")) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(strings.addCategory)
                    }
                }
            }
            items(groupCategories, key = { it.id }) { cat ->
                val amt = categoryTotals[cat.id] ?: 0.0
                Surface(
                    onClick = { onAddTransaction(selectedGroup.id, cat.id) },
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(cat.localizedName(lang), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                            Text("Tap to add entry", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(
                            text = AccountingEngine.formatMoney(amt, cur),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (amt > 0) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        // Transaction List
        item {
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Transactions (${filteredTransactions.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
        }

        if (filteredTransactions.isEmpty()) {
            item { EmptyStateCard(strings.noRecordsYet) }
        } else {
            items(filteredTransactions, key = { it.id }) { tx ->
                val g = state.groupsById[tx.groupId]
                val c = state.categoriesById[tx.categoryId]
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = tx.description.ifBlank { c?.localizedName(lang) ?: "Entry" },
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false),
                                )
                                if (tx.imported) StatusBadge(strings.importedBadge, MaterialTheme.colorScheme.tertiary)
                            }
                            Text(
                                text = "${g?.localizedName(lang) ?: ""} • ${c?.localizedName(lang) ?: ""}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                            )
                            Text(
                                text = "${AccountingEngine.formatDateDisplay(tx.dateIso)} • ${tx.paymentMethod}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(
                            text = AccountingEngine.formatMoney(tx.amount, cur),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = accent,
                        )
                        IconButton(onClick = { onEditTransaction(tx) }) {
                            Icon(Icons.Rounded.Edit, contentDescription = strings.edit, modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = { pendingDeleteId = tx.id }) {
                            Icon(Icons.Rounded.Delete, contentDescription = strings.delete, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(80.dp)) }
    }

    if (showFilterDialog) {
        val currentYear = AccountingEngine.currentYear()
        AlertDialog(
            onDismissRequest = { showFilterDialog = false },
            title = { Text(strings.filter) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Year", style = MaterialTheme.typography.labelMedium)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(filterYear == null, { filterYear = null }, { Text(strings.allYears) })
                        (currentYear + 1 downTo currentYear - 5).forEach { y ->
                            FilterChip(filterYear == y, { filterYear = y }, { Text(y.toString()) })
                        }
                    }
                    Text("Month", style = MaterialTheme.typography.labelMedium)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(filterMonth == null, { filterMonth = null }, { Text(strings.allMonths) })
                        (1..12).forEach { m ->
                            FilterChip(filterMonth == m, { filterMonth = m }, { Text(AccountingEngine.monthName(m, lang).take(3)) })
                        }
                    }
                    Text("Payment Method", style = MaterialTheme.typography.labelMedium)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(filterPayment.isBlank(), { filterPayment = "" }, { Text("All") })
                        state.paymentMethodNames.forEach { pm ->
                            FilterChip(filterPayment == pm, { filterPayment = pm }, { Text(pm) })
                        }
                    }
                }
            },
            confirmButton = { Button(onClick = { showFilterDialog = false }) { Text("Apply") } },
            dismissButton = {
                TextButton(onClick = { filterYear = null; filterMonth = null; filterPayment = ""; showFilterDialog = false }) {
                    Text(strings.clearFilter)
                }
            },
        )
    }

    pendingDeleteId?.let { id ->
        ConfirmDeleteDialog(
            title = strings.delete,
            message = strings.confirmDelete,
            confirmLabel = strings.delete,
            cancelLabel = strings.cancel,
            onConfirm = { onDeleteTransaction(id); pendingDeleteId = null },
            onDismiss = { pendingDeleteId = null },
        )
    }
}
