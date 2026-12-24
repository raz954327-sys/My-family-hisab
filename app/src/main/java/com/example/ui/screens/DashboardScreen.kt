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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.TrendingDown
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.AccountingEngine
import com.example.model.LedgerTransaction
import com.example.model.LocalizedStrings
import com.example.ui.components.ChartSlice
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ExpenseDonutChart
import com.example.ui.components.MetricCard
import com.example.ui.components.MonthlyBarPoint
import com.example.ui.components.MonthlyComparisonBarChart
import com.example.ui.components.SectionHeaderRow
import com.example.ui.components.StatusBadge
import com.example.ui.components.iconForKey
import com.example.ui.components.parseHexColor
import com.example.ui.theme.LocalHisabColors
import com.example.viewmodel.FamilyHisabUiData
import java.util.Calendar

@Composable
fun DashboardScreen(
    state: FamilyHisabUiData,
    strings: LocalizedStrings,
    onQuickAddIncome: () -> Unit,
    onQuickAddExpense: () -> Unit,
    onQuickAddSavings: () -> Unit,
    onQuickAddLoan: () -> Unit,
    onQuickAddTransaction: () -> Unit,
    onQuickAddGroup: () -> Unit,
    onQuickAddCategory: () -> Unit,
    onQuickAddMember: () -> Unit,
    onOpenSavings: () -> Unit,
    onOpenUdhaar: () -> Unit,
    onOpenReports: () -> Unit,
    onEditTransaction: (LedgerTransaction) -> Unit,
) {
    val colors = LocalHisabColors.current
    val cur = state.profile.currencySymbol
    val lang = state.profile.languageCode
    val sum = state.summary

    val pendingReceivables = remember(state.loans) {
        state.loans.filter { it.direction == "LENT" && it.remaining > 0.0 }
    }
    val pendingPayables = remember(state.loans) {
        state.loans.filter { it.direction == "BORROWED" && it.remaining > 0.0 }
    }

    val expenseSlices = remember(state.transactions, state.groups, lang) {
        val grouped = state.transactions
            .filter { it.kind == "EXPENSE" }
            .groupBy { it.groupId }
            .mapValues { (_, list) -> list.sumOf { it.amount } }
        grouped.entries
            .sortedByDescending { it.value }
            .map { (gId, amt) ->
                val g = state.groupsById[gId]
                ChartSlice(
                    label = g?.localizedName(lang) ?: "Other",
                    value = amt,
                    color = parseHexColor(g?.colorHex ?: "#0A6B4C"),
                )
            }
    }

    val barPoints = remember(state.transactions, lang) {
        val cal = Calendar.getInstance()
        (5 downTo 0).map { offset ->
            val c = cal.clone() as Calendar
            c.add(Calendar.MONTH, -offset)
            val y = c.get(Calendar.YEAR)
            val m = c.get(Calendar.MONTH) + 1
            val prefix = "%04d-%02d".format(y, m)
            val inc = state.transactions.filter { it.kind == "INCOME" && it.dateIso.startsWith(prefix) }.sumOf { it.amount }
            val exp = state.transactions.filter { it.kind == "EXPENSE" && it.dateIso.startsWith(prefix) }.sumOf { it.amount }
            MonthlyBarPoint(AccountingEngine.monthName(m, lang).take(3), inc, exp)
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Hero Available Spending Balance Card
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                shadowElevation = 3.dp,
                color = Color.Transparent,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(Color(0xFF0A6B4C), Color(0xFF064833))
                            )
                        )
                        .padding(20.dp)
                ) {
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = strings.availableBalance,
                                style = MaterialTheme.typography.titleSmall,
                                color = Color.White.copy(alpha = 0.85f),
                            )
                            StatusBadge(
                                label = "${AccountingEngine.monthName(AccountingEngine.currentMonth(), lang)} ${AccountingEngine.currentYear()}",
                                color = Color(0xFFF6D27C),
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = AccountingEngine.formatMoney(sum.availableBalance, cur),
                            style = MaterialTheme.typography.displaySmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier.testTag("dashboard_available_balance"),
                        )
                        Spacer(Modifier.height(14.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            HeroMiniStat(
                                label = strings.totalIncome,
                                amount = AccountingEngine.formatMoney(sum.totalIncome, cur),
                                icon = Icons.Rounded.ArrowDownward,
                                tint = Color(0xFF7BE8B3),
                                modifier = Modifier.weight(1f),
                            )
                            HeroMiniStat(
                                label = strings.totalExpenses,
                                amount = AccountingEngine.formatMoney(sum.totalExpense, cur),
                                icon = Icons.Rounded.ArrowUpward,
                                tint = Color(0xFFFFB4AB),
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }

        // 4 Separate Key Cards (Savings separate from spendable, Receivable, Payable)
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricCard(
                    title = strings.savingsBalance,
                    value = AccountingEngine.formatMoney(sum.totalSavings, cur),
                    subtitle = "Separate account",
                    accentColor = colors.savings,
                    icon = Icons.Rounded.Savings,
                    onClick = onOpenSavings,
                    modifier = Modifier.weight(1f).testTag("card_savings_balance"),
                )
                MetricCard(
                    title = strings.availableBalance,
                    value = AccountingEngine.formatMoney(sum.availableBalance, cur),
                    subtitle = "Spendable cash",
                    accentColor = MaterialTheme.colorScheme.primary,
                    icon = Icons.Rounded.AccountBalanceWallet,
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricCard(
                    title = strings.moneyReceivable,
                    value = AccountingEngine.formatMoney(sum.outstandingReceivables, cur),
                    subtitle = "${strings.receivedBack}: ${AccountingEngine.formatMoney(sum.totalReceivedBack, cur)}",
                    accentColor = colors.receivable,
                    icon = Icons.Rounded.TrendingUp,
                    onClick = onOpenUdhaar,
                    modifier = Modifier.weight(1f).testTag("card_receivable"),
                )
                MetricCard(
                    title = strings.moneyPayable,
                    value = AccountingEngine.formatMoney(sum.outstandingPayables, cur),
                    subtitle = "${strings.totalBorrowed}: ${AccountingEngine.formatMoney(sum.totalBorrowed, cur)}",
                    accentColor = colors.payable,
                    icon = Icons.Rounded.TrendingDown,
                    onClick = onOpenUdhaar,
                    modifier = Modifier.weight(1f).testTag("card_payable"),
                )
            }
        }

        // Monthly & Yearly Summary Strip
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        PeriodBlock(strings.monthly, strings.navIncome, AccountingEngine.formatMoney(sum.monthlyIncome, cur), colors.income, Modifier.weight(1f))
                        PeriodBlock(strings.monthly, strings.navExpenses, AccountingEngine.formatMoney(sum.monthlyExpense, cur), colors.expense, Modifier.weight(1f))
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        PeriodBlock(strings.yearly, strings.navIncome, AccountingEngine.formatMoney(sum.yearlyIncome, cur), colors.income, Modifier.weight(1f))
                        PeriodBlock(strings.yearly, strings.navExpenses, AccountingEngine.formatMoney(sum.yearlyExpense, cur), colors.expense, Modifier.weight(1f))
                    }
                }
            }
        }

        // Quick Action Buttons (all 8 requested actions!)
        item {
            SectionHeaderRow(title = strings.quickActions)
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                QuickChip("+ ${strings.addIncome}", Icons.Rounded.ArrowDownward, colors.income, "qa_add_income", onQuickAddIncome)
                QuickChip("+ ${strings.addExpense}", Icons.Rounded.ArrowUpward, colors.expense, "qa_add_expense", onQuickAddExpense)
                QuickChip("+ ${strings.addSavings}", Icons.Rounded.Savings, colors.savings, "qa_add_savings", onQuickAddSavings)
                QuickChip("+ ${strings.addLoan}", Icons.Rounded.Handshake, colors.receivable, "qa_add_loan", onQuickAddLoan)
                QuickChip("+ ${strings.addTransaction}", Icons.Rounded.ReceiptLong, MaterialTheme.colorScheme.primary, "qa_add_tx", onQuickAddTransaction)
                QuickChip("+ ${strings.addGroup}", Icons.Rounded.CreateNewFolder, MaterialTheme.colorScheme.secondary, "qa_add_group", onQuickAddGroup)
                QuickChip("+ ${strings.addCategory}", Icons.Rounded.Category, MaterialTheme.colorScheme.tertiary, "qa_add_category", onQuickAddCategory)
                QuickChip("+ ${strings.addMember}", Icons.Rounded.PersonAdd, MaterialTheme.colorScheme.primary, "qa_add_member", onQuickAddMember)
            }
        }

        // Permanent Udhaar Reminders
        if (pendingReceivables.isNotEmpty() || pendingPayables.isNotEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (pendingReceivables.isNotEmpty()) {
                            Text(
                                text = strings.peopleToPayMe,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = colors.receivable,
                            )
                            pendingReceivables.take(4).forEach { loan ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(loan.personName, style = MaterialTheme.typography.bodyMedium)
                                    Text(
                                        AccountingEngine.formatMoney(loan.remaining, cur),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.receivable,
                                    )
                                }
                            }
                        }
                        if (pendingPayables.isNotEmpty()) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = strings.peopleToReceiveFromMe,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = colors.payable,
                            )
                            pendingPayables.take(4).forEach { loan ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(loan.personName, style = MaterialTheme.typography.bodyMedium)
                                    Text(
                                        AccountingEngine.formatMoney(loan.remaining, cur),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.payable,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Charts
        item {
            MonthlyComparisonBarChart(
                title = "${strings.monthly} ${strings.navIncome} vs ${strings.navExpenses}",
                points = barPoints,
                incomeLabel = strings.navIncome,
                expenseLabel = strings.navExpenses,
            )
        }

        item {
            ExpenseDonutChart(
                title = "${strings.navExpenses} Breakdown",
                slices = expenseSlices,
                currencySymbol = cur,
                emptyText = strings.noRecordsYet,
            )
        }

        // Recent Transactions
        item {
            SectionHeaderRow(
                title = "Recent Transactions",
                actionLabel = strings.reportsTitle,
                onAction = onOpenReports,
            )
        }

        if (state.transactions.isEmpty()) {
            item { EmptyStateCard(strings.noRecordsYet) }
        } else {
            items(state.transactions.take(8), key = { it.id }) { tx ->
                val g = state.groupsById[tx.groupId]
                val c = state.categoriesById[tx.categoryId]
                val accent = if (tx.kind == "INCOME") colors.income else colors.expense
                Surface(
                    onClick = { onEditTransaction(tx) },
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = parseHexColor(g?.colorHex ?: "#0A6B4C").copy(alpha = 0.14f),
                            modifier = Modifier.size(42.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = iconForKey(g?.iconKey ?: "folder"),
                                    contentDescription = null,
                                    tint = parseHexColor(g?.colorHex ?: "#0A6B4C"),
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tx.description.ifBlank { c?.localizedName(lang) ?: g?.localizedName(lang) ?: "Entry" },
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${g?.localizedName(lang) ?: ""} • ${AccountingEngine.formatDateDisplay(tx.dateIso)} • ${tx.paymentMethod}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "${if (tx.kind == "INCOME") "+" else "-"}${AccountingEngine.formatMoney(tx.amount, cur)}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = accent,
                        )
                    }
                }
            }
        }

        item { Spacer(Modifier.height(72.dp)) }
    }
}

@Composable
private fun HeroMiniStat(
    label: String,
    amount: String,
    icon: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color.White.copy(alpha = 0.12f),
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(28.dp).background(tint.copy(alpha = 0.22f), CircleShape),
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
            }
            Spacer(Modifier.width(8.dp))
            Column {
                Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.8f), maxLines = 1)
                Text(amount, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1)
            }
        }
    }
}

@Composable
private fun PeriodBlock(period: String, type: String, amount: String, color: Color, modifier: Modifier) {
    Column(modifier = modifier.padding(horizontal = 4.dp)) {
        Text("$period • $type", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(amount, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = color)
    }
}

@Composable
private fun QuickChip(label: String, icon: ImageVector, color: Color, tag: String, onClick: () -> Unit) {
    AssistChip(
        onClick = onClick,
        label = { Text(label, style = MaterialTheme.typography.labelLarge) },
        leadingIcon = { Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(18.dp)) },
        colors = AssistChipDefaults.assistChipColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.testTag(tag),
    )
}
