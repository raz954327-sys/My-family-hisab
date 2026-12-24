package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.AccountingEngine
import com.example.model.LedgerFilter
import com.example.model.LocalizedStrings
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.MonthlyBarPoint
import com.example.ui.components.MonthlyComparisonBarChart
import com.example.ui.theme.LocalHisabColors
import com.example.viewmodel.FamilyHisabUiData
import java.util.Calendar

@Composable
fun ReportsScreen(
    state: FamilyHisabUiData,
    strings: LocalizedStrings,
) {
    val colors = LocalHisabColors.current
    val cur = state.profile.currencySymbol
    val lang = state.profile.languageCode
    val currentYear = AccountingEngine.currentYear()

    var mode by remember { mutableStateOf("MONTHLY") } // DAILY | WEEKLY | MONTHLY | YEARLY | CUSTOM
    var selectedYear by remember { mutableIntStateOf(currentYear) }
    var selectedMonth by remember { mutableStateOf<Int?>(AccountingEngine.currentMonth()) }
    var fromDate by remember { mutableStateOf("") }
    var toDate by remember { mutableStateOf("") }
    var selectedGroupId by remember { mutableStateOf("") }
    var search by remember { mutableStateOf("") }

    val filter = remember(mode, selectedYear, selectedMonth, fromDate, toDate, selectedGroupId, search) {
        val today = AccountingEngine.todayIso()
        when (mode) {
            "DAILY" -> LedgerFilter(fromDateIso = today, toDateIso = today, groupId = selectedGroupId, searchQuery = search)
            "WEEKLY" -> {
                val cal = Calendar.getInstance()
                cal.add(Calendar.DAY_OF_YEAR, -6)
                val weekAgo = "%04d-%02d-%02d".format(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1, cal.get(Calendar.DAY_OF_MONTH))
                LedgerFilter(fromDateIso = weekAgo, toDateIso = today, groupId = selectedGroupId, searchQuery = search)
            }
            "MONTHLY" -> LedgerFilter(year = selectedYear, month = selectedMonth, groupId = selectedGroupId, searchQuery = search)
            "YEARLY" -> LedgerFilter(year = selectedYear, groupId = selectedGroupId, searchQuery = search)
            else -> LedgerFilter(
                fromDateIso = AccountingEngine.parseFlexibleDateToIso(fromDate) ?: "",
                toDateIso = AccountingEngine.parseFlexibleDateToIso(toDate) ?: "",
                groupId = selectedGroupId,
                searchQuery = search,
            )
        }
    }

    val filtered = remember(state.transactions, filter) {
        AccountingEngine.filterTransactions(state.transactions, filter, state.groupsById, state.categoriesById, state.membersById)
    }

    val incTotal = remember(filtered) { filtered.filter { it.kind == "INCOME" }.sumOf { it.amount } }
    val expTotal = remember(filtered) { filtered.filter { it.kind == "EXPENSE" }.sumOf { it.amount } }

    val groupBreakdown = remember(filtered) {
        filtered.filter { it.kind == "EXPENSE" }
            .groupBy { it.groupId }
            .mapValues { (_, list) -> list.sumOf { it.amount } }
            .entries.sortedByDescending { it.value }
    }

    val categoryBreakdown = remember(filtered) {
        filtered.filter { it.kind == "EXPENSE" }
            .groupBy { it.categoryId }
            .mapValues { (_, list) -> list.sumOf { it.amount } }
            .entries.sortedByDescending { it.value }
    }

    val yearComparison = remember(state.transactions, currentYear) {
        (currentYear - 3..currentYear).map { y ->
            val pfx = "$y-"
            val inc = state.transactions.filter { it.kind == "INCOME" && it.dateIso.startsWith(pfx) }.sumOf { it.amount }
            val exp = state.transactions.filter { it.kind == "EXPENSE" && it.dateIso.startsWith(pfx) }.sumOf { it.amount }
            MonthlyBarPoint(y.toString(), inc, exp)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("DAILY", "WEEKLY", "MONTHLY", "YEARLY", "CUSTOM").forEach { m ->
                            FilterChip(selected = mode == m, onClick = { mode = m }, label = { Text(m) })
                        }
                    }

                    if (mode == "MONTHLY" || mode == "YEARLY") {
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            (currentYear + 1 downTo currentYear - 5).forEach { y ->
                                FilterChip(selected = selectedYear == y, onClick = { selectedYear = y }, label = { Text(y.toString()) })
                            }
                        }
                    }
                    if (mode == "MONTHLY") {
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilterChip(selected = selectedMonth == null, onClick = { selectedMonth = null }, label = { Text(strings.allMonths) })
                            (1..12).forEach { m ->
                                FilterChip(selected = selectedMonth == m, onClick = { selectedMonth = m }, label = { Text(AccountingEngine.monthName(m, lang).take(3)) })
                            }
                        }
                    }
                    if (mode == "CUSTOM") {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = fromDate, onValueChange = { fromDate = it }, label = { Text("From DD-MM-YYYY") }, singleLine = true, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = toDate, onValueChange = { toDate = it }, label = { Text("To DD-MM-YYYY") }, singleLine = true, modifier = Modifier.weight(1f))
                        }
                    }

                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(selected = selectedGroupId.isBlank(), onClick = { selectedGroupId = "" }, label = { Text(strings.allGroups) })
                        state.expenseGroups.forEach { g ->
                            FilterChip(selected = selectedGroupId == g.id, onClick = { selectedGroupId = g.id }, label = { Text(g.localizedName(lang)) })
                        }
                    }

                    OutlinedTextField(
                        value = search, onValueChange = { search = it },
                        label = { Text(strings.searchHistory) }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }

        item {
            Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp, modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(16.dp).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    ReportStat(strings.totalIncome, AccountingEngine.formatMoney(incTotal, cur), colors.income)
                    ReportStat(strings.totalExpenses, AccountingEngine.formatMoney(expTotal, cur), colors.expense)
                    ReportStat("Net", AccountingEngine.formatMoney(incTotal - expTotal, cur), MaterialTheme.colorScheme.primary)
                }
            }
        }

        item {
            MonthlyComparisonBarChart(
                title = "Year-by-Year Comparison",
                points = yearComparison,
                incomeLabel = strings.navIncome,
                expenseLabel = strings.navExpenses,
            )
        }

        item {
            Text("Group-wise Expenses", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
        if (groupBreakdown.isEmpty()) {
            item { EmptyStateCard(strings.noRecordsYet) }
        } else {
            items(groupBreakdown, key = { it.key }) { (gId, amt) ->
                val gName = state.groupsById[gId]?.localizedName(lang) ?: gId
                Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp, modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(gName, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                        Text(AccountingEngine.formatMoney(amt, cur), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = colors.expense)
                    }
                }
            }
        }

        if (categoryBreakdown.isNotEmpty()) {
            item {
                Text("Category-wise Breakdown", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            items(categoryBreakdown.take(20), key = { "cat_${it.key}" }) { (cId, amt) ->
                val c = state.categoriesById[cId]
                val g = c?.let { state.groupsById[it.groupId] }
                Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp, modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(c?.localizedName(lang) ?: cId, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            Text(g?.localizedName(lang) ?: "", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(AccountingEngine.formatMoney(amt, cur), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        item { Spacer(Modifier.height(60.dp)) }
    }
}

@Composable
private fun ReportStat(label: String, value: String, color: androidx.compose.ui.graphics.Color) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = color)
    }
}
