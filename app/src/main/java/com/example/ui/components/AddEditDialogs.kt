package com.example.ui.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.model.AccountingEngine
import com.example.model.FamilyMember
import com.example.model.LedgerCategory
import com.example.model.LedgerGroup
import com.example.model.LedgerTransaction
import com.example.model.LoanRecord
import com.example.model.LocalizedStrings
import com.example.model.SavingsEntry
import com.example.model.SavingsGoal

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddEditTransactionDialog(
    initial: LedgerTransaction?,
    defaultKind: String,
    defaultGroupId: String?,
    defaultCategoryId: String?,
    groups: List<LedgerGroup>,
    categories: List<LedgerCategory>,
    members: List<FamilyMember>,
    paymentMethods: List<String>,
    languageCode: String,
    strings: LocalizedStrings,
    onSave: (LedgerTransaction) -> Unit,
    onDismiss: () -> Unit,
) {
    var kind by remember { mutableStateOf(initial?.kind ?: defaultKind) }
    val filteredGroups = remember(kind, groups) { groups.filter { it.kind == kind }.sortedBy { it.sortOrder } }
    var selectedGroupId by remember(kind) {
        mutableStateOf(
            when {
                initial != null && initial.kind == kind -> initial.groupId
                defaultGroupId != null && filteredGroups.any { it.id == defaultGroupId } -> defaultGroupId
                else -> filteredGroups.firstOrNull()?.id ?: ""
            }
        )
    }
    val filteredCats = remember(selectedGroupId, categories) {
        categories.filter { it.groupId == selectedGroupId }.sortedBy { it.sortOrder }
    }
    var selectedCatId by remember(selectedGroupId) {
        mutableStateOf(
            when {
                initial != null && initial.groupId == selectedGroupId -> initial.categoryId
                defaultCategoryId != null && filteredCats.any { it.id == defaultCategoryId } -> defaultCategoryId
                else -> filteredCats.firstOrNull()?.id ?: ""
            }
        )
    }
    var selectedMemberId by remember { mutableStateOf(initial?.memberId ?: "") }
    var amountText by remember { mutableStateOf(if (initial != null && initial.amount > 0) initial.amount.toString().removeSuffix(".0") else "") }
    var dateDisplay by remember {
        mutableStateOf(AccountingEngine.formatDateDisplay(initial?.dateIso?.ifBlank { AccountingEngine.todayIso() } ?: AccountingEngine.todayIso()))
    }
    var description by remember { mutableStateOf(initial?.description ?: "") }
    var paymentMethod by remember { mutableStateOf(initial?.paymentMethod ?: paymentMethods.firstOrNull() ?: "Cash") }
    var notes by remember { mutableStateOf(initial?.notes ?: "") }
    var attachmentUri by remember { mutableStateOf(initial?.attachmentUri ?: "") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    var groupExpanded by remember { mutableStateOf(false) }
    var catExpanded by remember { mutableStateOf(false) }
    var memExpanded by remember { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) attachmentUri = uri.toString()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (initial == null) {
                    if (kind == "INCOME") strings.addIncome else strings.addExpense
                } else strings.edit
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = kind == "EXPENSE",
                        onClick = { kind = "EXPENSE" },
                        label = { Text(strings.navExpenses) },
                        modifier = Modifier.weight(1f).testTag("tx_kind_expense"),
                    )
                    FilterChip(
                        selected = kind == "INCOME",
                        onClick = { kind = "INCOME" },
                        label = { Text(strings.navIncome) },
                        modifier = Modifier.weight(1f).testTag("tx_kind_income"),
                    )
                }

                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text(strings.amount) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("tx_amount_input"),
                )

                // Group dropdown
                ExposedDropdownMenuBox(
                    expanded = groupExpanded,
                    onExpandedChange = { groupExpanded = it },
                ) {
                    val grpName = filteredGroups.firstOrNull { it.id == selectedGroupId }?.localizedName(languageCode) ?: "Select Group"
                    OutlinedTextField(
                        value = grpName,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Group") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(groupExpanded) },
                        modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth(),
                    )
                    ExposedDropdownMenu(expanded = groupExpanded, onDismissRequest = { groupExpanded = false }) {
                        filteredGroups.forEach { g ->
                            DropdownMenuItem(
                                text = { Text(g.localizedName(languageCode)) },
                                onClick = { selectedGroupId = g.id; groupExpanded = false },
                            )
                        }
                    }
                }

                // Category dropdown
                ExposedDropdownMenuBox(
                    expanded = catExpanded,
                    onExpandedChange = { catExpanded = it },
                ) {
                    val catName = filteredCats.firstOrNull { it.id == selectedCatId }?.localizedName(languageCode) ?: "Select Category"
                    OutlinedTextField(
                        value = catName,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Category") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(catExpanded) },
                        modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth(),
                    )
                    ExposedDropdownMenu(expanded = catExpanded, onDismissRequest = { catExpanded = false }) {
                        filteredCats.forEach { c ->
                            DropdownMenuItem(
                                text = { Text(c.localizedName(languageCode)) },
                                onClick = { selectedCatId = c.id; catExpanded = false },
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = dateDisplay,
                    onValueChange = { dateDisplay = it },
                    label = { Text(strings.date) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("tx_date_input"),
                )

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text(strings.description) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("tx_description_input"),
                )

                if (members.isNotEmpty()) {
                    ExposedDropdownMenuBox(
                        expanded = memExpanded,
                        onExpandedChange = { memExpanded = it },
                    ) {
                        val memName = members.firstOrNull { it.id == selectedMemberId }?.name ?: "None"
                        OutlinedTextField(
                            value = memName,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Family Member (Optional)") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(memExpanded) },
                            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth(),
                        )
                        ExposedDropdownMenu(expanded = memExpanded, onDismissRequest = { memExpanded = false }) {
                            DropdownMenuItem(text = { Text("None") }, onClick = { selectedMemberId = ""; memExpanded = false })
                            members.forEach { m ->
                                DropdownMenuItem(
                                    text = { Text("${m.name} (${m.relation.ifBlank { m.role }})") },
                                    onClick = { selectedMemberId = m.id; memExpanded = false },
                                )
                            }
                        }
                    }
                }

                Text("Payment Method", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    paymentMethods.forEach { pm ->
                        FilterChip(
                            selected = paymentMethod == pm,
                            onClick = { paymentMethod = pm },
                            label = { Text(pm, style = MaterialTheme.typography.labelSmall) },
                        )
                    }
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(strings.notes) },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )

                OutlinedButton(
                    onClick = {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Rounded.AttachFile, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(if (attachmentUri.isBlank()) "Attach Receipt Photo" else "Receipt Attached ✓")
                }

                if (errorMsg != null) {
                    Text(errorMsg ?: "", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = amountText.trim().toDoubleOrNull()
                    val dateIso = AccountingEngine.parseFlexibleDateToIso(dateDisplay)
                    when {
                        amt == null || amt <= 0.0 -> errorMsg = "Enter a valid positive amount."
                        dateIso == null -> errorMsg = "Use DD-MM-YYYY date format."
                        selectedGroupId.isBlank() || selectedCatId.isBlank() -> errorMsg = "Select a group and category."
                        else -> onSave(
                            LedgerTransaction(
                                id = initial?.id ?: "",
                                kind = kind,
                                groupId = selectedGroupId,
                                categoryId = selectedCatId,
                                memberId = selectedMemberId,
                                amount = amt,
                                dateIso = dateIso,
                                description = description.trim(),
                                paymentMethod = paymentMethod,
                                notes = notes.trim(),
                                attachmentUri = attachmentUri,
                                imported = initial?.imported ?: false,
                                importSource = initial?.importSource ?: "",
                            )
                        )
                    }
                },
                modifier = Modifier.testTag("tx_save_button"),
            ) { Text(strings.save) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings.cancel) } },
    )
}

@Composable
fun AddEditGroupDialog(
    initial: LedgerGroup?,
    defaultKind: String,
    strings: LocalizedStrings,
    onSave: (LedgerGroup, firstCategoryName: String) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var nameHi by remember { mutableStateOf(initial?.nameHi ?: "") }
    var kind by remember { mutableStateOf(initial?.kind ?: defaultKind) }
    var firstCat by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) strings.addGroup else strings.edit) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (initial == null) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = kind == "EXPENSE", onClick = { kind = "EXPENSE" }, label = { Text(strings.navExpenses) })
                        FilterChip(selected = kind == "INCOME", onClick = { kind = "INCOME" }, label = { Text(strings.navIncome) })
                    }
                }
                OutlinedTextField(
                    value = name, onValueChange = { name = it },
                    label = { Text("Group Name (English)") }, singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("group_name_input"),
                )
                OutlinedTextField(
                    value = nameHi, onValueChange = { nameHi = it },
                    label = { Text("Hindi / Local Name (Optional)") }, singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (initial == null) {
                    OutlinedTextField(
                        value = firstCat, onValueChange = { firstCat = it },
                        label = { Text("First Category (Optional)") }, singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (errorMsg != null) Text(errorMsg ?: "", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isBlank()) errorMsg = "Enter a group name."
                    else onSave(
                        LedgerGroup(
                            id = initial?.id ?: "",
                            name = name.trim(),
                            nameHi = nameHi.trim(),
                            nameUr = initial?.nameUr ?: "",
                            kind = kind,
                            iconKey = initial?.iconKey ?: if (kind == "INCOME") "work" else "folder",
                            colorHex = initial?.colorHex ?: if (kind == "INCOME") "#0A6B4C" else "#1D5B8A",
                            sortOrder = initial?.sortOrder ?: 50L,
                            builtIn = initial?.builtIn ?: false,
                        ),
                        firstCat.trim(),
                    )
                },
                modifier = Modifier.testTag("group_save_button"),
            ) { Text(strings.save) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings.cancel) } },
    )
}

@Composable
fun AddEditCategoryDialog(
    initial: LedgerCategory?,
    groupId: String,
    kind: String,
    strings: LocalizedStrings,
    onSave: (LedgerCategory) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var nameHi by remember { mutableStateOf(initial?.nameHi ?: "") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) strings.addCategory else strings.edit) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name, onValueChange = { name = it },
                    label = { Text("Category Name") }, singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("category_name_input"),
                )
                OutlinedTextField(
                    value = nameHi, onValueChange = { nameHi = it },
                    label = { Text("Hindi / Local Name (Optional)") }, singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (errorMsg != null) Text(errorMsg ?: "", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isBlank()) errorMsg = "Enter a category name."
                    else onSave(
                        LedgerCategory(
                            id = initial?.id ?: "",
                            groupId = initial?.groupId ?: groupId,
                            kind = initial?.kind ?: kind,
                            name = name.trim(),
                            nameHi = nameHi.trim(),
                            nameUr = initial?.nameUr ?: "",
                            iconKey = initial?.iconKey ?: "label",
                            colorHex = initial?.colorHex ?: "#0A6B4C",
                            sortOrder = initial?.sortOrder ?: 50L,
                            builtIn = initial?.builtIn ?: false,
                        )
                    )
                },
                modifier = Modifier.testTag("category_save_button"),
            ) { Text(strings.save) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings.cancel) } },
    )
}

@Composable
fun AddEditLoanDialog(
    initial: LoanRecord?,
    defaultDirection: String,
    strings: LocalizedStrings,
    onSave: (LoanRecord) -> Unit,
    onDismiss: () -> Unit,
) {
    var direction by remember { mutableStateOf(initial?.direction ?: defaultDirection) }
    var personName by remember { mutableStateOf(initial?.personName ?: "") }
    var phone by remember { mutableStateOf(initial?.phone ?: "") }
    var amountText by remember { mutableStateOf(if (initial != null && initial.amount > 0) initial.amount.toString().removeSuffix(".0") else "") }
    var dateDisplay by remember { mutableStateOf(AccountingEngine.formatDateDisplay(initial?.dateIso?.ifBlank { AccountingEngine.todayIso() } ?: AccountingEngine.todayIso())) }
    var dueDisplay by remember { mutableStateOf(if (!initial?.dueDateIso.isNullOrBlank()) AccountingEngine.formatDateDisplay(initial!!.dueDateIso) else "") }
    var reminderDisplay by remember { mutableStateOf(if (!initial?.reminderDateIso.isNullOrBlank()) AccountingEngine.formatDateDisplay(initial!!.reminderDateIso) else "") }
    var description by remember { mutableStateOf(initial?.description ?: "") }
    var notes by remember { mutableStateOf(initial?.notes ?: "") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) strings.addLoan else strings.edit) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = direction == "LENT", onClick = { direction = "LENT" },
                        label = { Text(strings.lentToOthers) }, modifier = Modifier.weight(1f),
                    )
                    FilterChip(
                        selected = direction == "BORROWED", onClick = { direction = "BORROWED" },
                        label = { Text(strings.borrowedFromOthers) }, modifier = Modifier.weight(1f),
                    )
                }
                OutlinedTextField(
                    value = personName, onValueChange = { personName = it },
                    label = { Text(strings.personName) }, singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("loan_person_input"),
                )
                OutlinedTextField(
                    value = phone, onValueChange = { phone = it },
                    label = { Text(strings.mobileNumber) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true, modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = amountText, onValueChange = { amountText = it },
                    label = { Text(strings.amount) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true, modifier = Modifier.fillMaxWidth().testTag("loan_amount_input"),
                )
                OutlinedTextField(value = dateDisplay, onValueChange = { dateDisplay = it }, label = { Text(strings.date) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = dueDisplay, onValueChange = { dueDisplay = it }, label = { Text(strings.dueDate) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = reminderDisplay, onValueChange = { reminderDisplay = it }, label = { Text(strings.reminderDate) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text(strings.description) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text(strings.notes) }, maxLines = 2, modifier = Modifier.fillMaxWidth())
                if (errorMsg != null) Text(errorMsg ?: "", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = amountText.trim().toDoubleOrNull()
                    val dateIso = AccountingEngine.parseFlexibleDateToIso(dateDisplay)
                    val dueIso = if (dueDisplay.isBlank()) "" else (AccountingEngine.parseFlexibleDateToIso(dueDisplay) ?: "")
                    val remIso = if (reminderDisplay.isBlank()) "" else (AccountingEngine.parseFlexibleDateToIso(reminderDisplay) ?: "")
                    when {
                        personName.isBlank() -> errorMsg = "Enter person name."
                        amt == null || amt <= 0.0 -> errorMsg = "Enter a positive amount."
                        dateIso == null -> errorMsg = "Use DD-MM-YYYY date format."
                        else -> onSave(
                            LoanRecord(
                                id = initial?.id ?: "",
                                direction = direction,
                                personName = personName.trim(),
                                phone = phone.trim(),
                                amount = amt,
                                paidAmount = (initial?.paidAmount ?: 0.0).coerceAtMost(amt),
                                dateIso = dateIso,
                                dueDateIso = dueIso,
                                reminderDateIso = remIso,
                                description = description.trim(),
                                notes = notes.trim(),
                            )
                        )
                    }
                },
                modifier = Modifier.testTag("loan_save_button"),
            ) { Text(strings.save) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings.cancel) } },
    )
}

@Composable
fun RecordRepaymentDialog(
    loan: LoanRecord,
    paymentMethods: List<String>,
    currencySymbol: String,
    strings: LocalizedStrings,
    onSave: (amount: Double, dateIso: String, method: String, notes: String) -> Unit,
    onDismiss: () -> Unit,
) {
    var amountText by remember { mutableStateOf(loan.remaining.toString().removeSuffix(".0")) }
    var dateDisplay by remember { mutableStateOf(AccountingEngine.formatDateDisplay(AccountingEngine.todayIso())) }
    var method by remember { mutableStateOf(paymentMethods.firstOrNull() ?: "Cash") }
    var notes by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${strings.recordPayment} • ${loan.personName}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("${strings.remaining}: ${AccountingEngine.formatMoney(loan.remaining, currencySymbol)}", style = MaterialTheme.typography.titleSmall)
                OutlinedTextField(
                    value = amountText, onValueChange = { amountText = it },
                    label = { Text(strings.amount) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true, modifier = Modifier.fillMaxWidth().testTag("repayment_amount_input"),
                )
                OutlinedTextField(
                    value = dateDisplay, onValueChange = { dateDisplay = it },
                    label = { Text(strings.date) }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = notes, onValueChange = { notes = it },
                    label = { Text(strings.notes) }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                )
                if (errorMsg != null) Text(errorMsg ?: "", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = amountText.trim().toDoubleOrNull()
                    val dateIso = AccountingEngine.parseFlexibleDateToIso(dateDisplay)
                    when {
                        amt == null || amt <= 0.0 -> errorMsg = "Enter a positive amount."
                        amt > loan.remaining + 0.01 -> errorMsg = "Cannot exceed remaining balance."
                        dateIso == null -> errorMsg = "Use DD-MM-YYYY format."
                        else -> onSave(amt, dateIso, method, notes.trim())
                    }
                },
                modifier = Modifier.testTag("repayment_save_button"),
            ) { Text(strings.save) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings.cancel) } },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SavingsEntryDialog(
    initial: SavingsEntry?,
    defaultGoalId: String?,
    defaultDirection: String,
    goals: List<SavingsGoal>,
    strings: LocalizedStrings,
    onSave: (SavingsEntry) -> Unit,
    onDismiss: () -> Unit,
) {
    var direction by remember { mutableStateOf(initial?.direction ?: defaultDirection) }
    var goalId by remember { mutableStateOf(initial?.goalId ?: defaultGoalId ?: goals.firstOrNull()?.id ?: "") }
    var amountText by remember { mutableStateOf(if (initial != null && initial.amount > 0) initial.amount.toString().removeSuffix(".0") else "") }
    var dateDisplay by remember { mutableStateOf(AccountingEngine.formatDateDisplay(initial?.dateIso?.ifBlank { AccountingEngine.todayIso() } ?: AccountingEngine.todayIso())) }
    var notes by remember { mutableStateOf(initial?.notes ?: "") }
    var expanded by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (direction == "WITHDRAW") strings.withdraw else strings.deposit) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = direction == "DEPOSIT", onClick = { direction = "DEPOSIT" }, label = { Text(strings.deposit) }, modifier = Modifier.weight(1f))
                    FilterChip(selected = direction == "WITHDRAW", onClick = { direction = "WITHDRAW" }, label = { Text(strings.withdraw) }, modifier = Modifier.weight(1f))
                }
                ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
                    val goalName = goals.firstOrNull { it.id == goalId }?.name ?: "Select Goal"
                    OutlinedTextField(
                        value = goalName, onValueChange = {}, readOnly = true, label = { Text("Savings Account / Goal") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
                        modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth(),
                    )
                    ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                        goals.forEach { g ->
                            DropdownMenuItem(text = { Text(g.name) }, onClick = { goalId = g.id; expanded = false })
                        }
                    }
                }
                OutlinedTextField(
                    value = amountText, onValueChange = { amountText = it },
                    label = { Text(strings.amount) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true, modifier = Modifier.fillMaxWidth().testTag("savings_amount_input"),
                )
                OutlinedTextField(value = dateDisplay, onValueChange = { dateDisplay = it }, label = { Text(strings.date) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text(strings.notes) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                if (errorMsg != null) Text(errorMsg ?: "", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = amountText.trim().toDoubleOrNull()
                    val dateIso = AccountingEngine.parseFlexibleDateToIso(dateDisplay)
                    when {
                        goalId.isBlank() -> errorMsg = "Select a savings goal."
                        amt == null || amt <= 0.0 -> errorMsg = "Enter a positive amount."
                        dateIso == null -> errorMsg = "Use DD-MM-YYYY date."
                        else -> onSave(SavingsEntry(id = initial?.id ?: "", goalId = goalId, direction = direction, amount = amt, dateIso = dateIso, notes = notes.trim()))
                    }
                },
                modifier = Modifier.testTag("savings_save_button"),
            ) { Text(strings.save) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings.cancel) } },
    )
}

@Composable
fun AddEditSavingsGoalDialog(
    initial: SavingsGoal?,
    strings: LocalizedStrings,
    onSave: (SavingsGoal) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var targetText by remember { mutableStateOf(if (initial != null && initial.targetAmount > 0) initial.targetAmount.toString().removeSuffix(".0") else "") }
    var targetDateDisplay by remember { mutableStateOf(if (!initial?.targetDateIso.isNullOrBlank()) AccountingEngine.formatDateDisplay(initial!!.targetDateIso) else "") }
    var notes by remember { mutableStateOf(initial?.notes ?: "") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "New Savings Goal" else strings.edit) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Goal Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = targetText, onValueChange = { targetText = it }, label = { Text(strings.target) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = targetDateDisplay, onValueChange = { targetDateDisplay = it }, label = { Text("Target Date (DD-MM-YYYY)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text(strings.notes) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                if (errorMsg != null) Text(errorMsg ?: "", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            Button(onClick = {
                val t = targetText.trim().toDoubleOrNull() ?: 0.0
                if (name.isBlank()) errorMsg = "Enter a goal name."
                else onSave(
                    SavingsGoal(
                        id = initial?.id ?: "",
                        name = name.trim(),
                        targetAmount = t.coerceAtLeast(0.0),
                        targetDateIso = if (targetDateDisplay.isBlank()) "" else (AccountingEngine.parseFlexibleDateToIso(targetDateDisplay) ?: ""),
                        notes = notes.trim(),
                        colorHex = initial?.colorHex ?: "#0C7489",
                        builtIn = initial?.builtIn ?: false,
                    )
                )
            }) { Text(strings.save) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings.cancel) } },
    )
}

@Composable
fun AddEditMemberDialog(
    initial: FamilyMember?,
    strings: LocalizedStrings,
    onSave: (FamilyMember) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var relation by remember { mutableStateOf(initial?.relation ?: "") }
    var phone by remember { mutableStateOf(initial?.phone ?: "") }
    var role by remember { mutableStateOf(initial?.role ?: "MEMBER") }
    var canAdd by remember { mutableStateOf(initial?.canAddTransactions ?: true) }
    var canEdit by remember { mutableStateOf(initial?.canEditTransactions ?: false) }
    var canReports by remember { mutableStateOf(initial?.canViewReports ?: true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) strings.addMember else strings.edit) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = relation, onValueChange = { relation = it }, label = { Text("Relation (Father, Wife, Brother...)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text(strings.mobileNumber) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("OWNER", "MEMBER", "VIEWER").forEach { r ->
                        FilterChip(selected = role == r, onClick = { role = r }, label = { Text(r, style = MaterialTheme.typography.labelSmall) })
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) { Checkbox(canAdd, { canAdd = it }); Text("Can add transactions", style = MaterialTheme.typography.bodySmall) }
                Row(verticalAlignment = Alignment.CenterVertically) { Checkbox(canEdit, { canEdit = it }); Text("Can edit transactions", style = MaterialTheme.typography.bodySmall) }
                Row(verticalAlignment = Alignment.CenterVertically) { Checkbox(canReports, { canReports = it }); Text("Can view reports", style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            Button(onClick = {
                if (name.isNotBlank()) onSave(
                    FamilyMember(
                        id = initial?.id ?: "",
                        name = name.trim(),
                        relation = relation.trim(),
                        role = role,
                        phone = phone.trim(),
                        email = initial?.email ?: "",
                        canAddTransactions = canAdd,
                        canEditTransactions = canEdit,
                        canViewReports = canReports,
                    )
                )
            }) { Text(strings.save) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings.cancel) } },
    )
}
