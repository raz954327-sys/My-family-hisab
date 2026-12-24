package com.example.ui.screens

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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.AccountingEngine
import com.example.model.LocalizedStrings
import com.example.model.SavingsEntry
import com.example.model.SavingsGoal
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SectionHeaderRow
import com.example.ui.components.parseHexColor
import com.example.ui.theme.LocalHisabColors
import com.example.viewmodel.FamilyHisabUiData

@Composable
fun SavingsScreen(
    state: FamilyHisabUiData,
    strings: LocalizedStrings,
    onAddGoal: () -> Unit,
    onEditGoal: (SavingsGoal) -> Unit,
    onDeposit: (goalId: String) -> Unit,
    onWithdraw: (goalId: String) -> Unit,
    onEditEntry: (SavingsEntry) -> Unit,
    onDeleteEntry: (String) -> Unit,
) {
    val colors = LocalHisabColors.current
    val cur = state.profile.currencySymbol
    val goalsById = remember(state.savingsGoals) { state.savingsGoals.associateBy { it.id } }
    var deleteEntryId by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = colors.savings,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = strings.savingsBalance,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f),
                    )
                    Text(
                        text = AccountingEngine.formatMoney(state.summary.totalSavings, cur),
                        style = MaterialTheme.typography.displaySmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Tracked separately from spendable cash. Deposits and withdrawals never count as income or expense.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f),
                    )
                }
            }
        }

        item {
            SectionHeaderRow(
                title = "Savings Goals (${state.savingsGoals.size})",
                actionLabel = "+ Goal",
                onAction = onAddGoal,
            )
        }

        items(state.savingsGoals, key = { it.id }) { goal ->
            val saved = AccountingEngine.savedForGoal(goal.id, state.savingsEntries)
            val remaining = (goal.targetAmount - saved).coerceAtLeast(0.0)
            val pct = if (goal.targetAmount > 0) ((saved / goal.targetAmount) * 100).toInt().coerceIn(0, 100) else 0
            val goalColor = parseHexColor(goal.colorHex, colors.savings)

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(goal.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                text = "${strings.target}: ${AccountingEngine.formatMoney(goal.targetAmount, cur)}  •  $pct%",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(onClick = { onEditGoal(goal) }) {
                            Icon(Icons.Rounded.Edit, contentDescription = strings.edit, modifier = Modifier.size(18.dp))
                        }
                    }
                    LinearProgressIndicator(
                        progress = { pct / 100f },
                        color = goalColor,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth().height(8.dp),
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${strings.saved}: ${AccountingEngine.formatMoney(saved, cur)}", style = MaterialTheme.typography.bodySmall, color = goalColor, fontWeight = FontWeight.SemiBold)
                        Text("${strings.remaining}: ${AccountingEngine.formatMoney(remaining, cur)}", style = MaterialTheme.typography.bodySmall)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { onDeposit(goal.id) },
                            colors = ButtonDefaults.buttonColors(containerColor = goalColor),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(strings.deposit)
                        }
                        OutlinedButton(
                            onClick = { onWithdraw(goal.id) },
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Rounded.Remove, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(strings.withdraw)
                        }
                    }
                }
            }
        }

        item {
            Spacer(Modifier.height(6.dp))
            Text("Savings History", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }

        if (state.savingsEntries.isEmpty()) {
            item { EmptyStateCard(strings.noRecordsYet) }
        } else {
            items(state.savingsEntries, key = { it.id }) { entry ->
                val goalName = goalsById[entry.goalId]?.name ?: "Savings"
                val isDeposit = entry.direction == "DEPOSIT"
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(goalName, style = MaterialTheme.typography.titleSmall)
                            Text(
                                "${AccountingEngine.formatDateDisplay(entry.dateIso)} • ${if (isDeposit) strings.deposit else strings.withdraw}" +
                                    if (entry.notes.isNotBlank()) " • ${entry.notes}" else "",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(
                            text = "${if (isDeposit) "+" else "-"}${AccountingEngine.formatMoney(entry.amount, cur)}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isDeposit) colors.savings else colors.payable,
                        )
                        IconButton(onClick = { onEditEntry(entry) }) {
                            Icon(Icons.Rounded.Edit, contentDescription = strings.edit, modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = { deleteEntryId = entry.id }) {
                            Icon(Icons.Rounded.Delete, contentDescription = strings.delete, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(72.dp)) }
    }

    deleteEntryId?.let { id ->
        ConfirmDeleteDialog(
            title = strings.delete,
            message = strings.confirmDelete,
            confirmLabel = strings.delete,
            cancelLabel = strings.cancel,
            onConfirm = { onDeleteEntry(id); deleteEntryId = null },
            onDismiss = { deleteEntryId = null },
        )
    }
}
