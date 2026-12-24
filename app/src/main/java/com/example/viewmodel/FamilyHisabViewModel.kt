package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.FamilyHisabRepository
import com.example.model.AccountingEngine
import com.example.model.BackupLog
import com.example.model.DashboardSummary
import com.example.model.FamilyMember
import com.example.model.LedgerCategory
import com.example.model.LedgerGroup
import com.example.model.LedgerTransaction
import com.example.model.LoanRecord
import com.example.model.LoanRepayment
import com.example.model.PaymentMethodItem
import com.example.model.SavingsEntry
import com.example.model.SavingsGoal
import com.example.model.UserProfile
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class FamilyHisabUiData(
    val profile: UserProfile = UserProfile(),
    val groups: List<LedgerGroup> = emptyList(),
    val categories: List<LedgerCategory> = emptyList(),
    val members: List<FamilyMember> = emptyList(),
    val paymentMethods: List<PaymentMethodItem> = emptyList(),
    val transactions: List<LedgerTransaction> = emptyList(),
    val savingsGoals: List<SavingsGoal> = emptyList(),
    val savingsEntries: List<SavingsEntry> = emptyList(),
    val loans: List<LoanRecord> = emptyList(),
    val repayments: List<LoanRepayment> = emptyList(),
    val backupLogs: List<BackupLog> = emptyList(),
    val summary: DashboardSummary = DashboardSummary(),
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
) {
    val expenseGroups: List<LedgerGroup> get() = groups.filter { it.kind == "EXPENSE" }.sortedBy { it.sortOrder }
    val incomeGroups: List<LedgerGroup> get() = groups.filter { it.kind == "INCOME" }.sortedBy { it.sortOrder }
    val groupsById: Map<String, LedgerGroup> get() = groups.associateBy { it.id }
    val categoriesById: Map<String, LedgerCategory> get() = categories.associateBy { it.id }
    val membersById: Map<String, FamilyMember> get() = members.associateBy { it.id }
    val paymentMethodNames: List<String> get() = paymentMethods.sortedBy { it.sortOrder }.map { it.name }.ifEmpty {
        listOf("Cash", "UPI", "Google Pay", "PhonePe", "Bank Transfer", "Debit Card", "Credit Card", "Other")
    }
}

class FamilyHisabViewModel(
    val repository: FamilyHisabRepository,
    val currentUserId: String,
) : ViewModel() {

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _streamError = MutableStateFlow<String?>(null)

    private fun <T> Flow<T>.safeStream(label: String, fallback: T): Flow<T> =
        catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            val root = fsError ?: error
            Log.w(TAG, "Stream error ($label)", root)
            _streamError.value = root.localizedMessage ?: "Failed to sync $label"
            emit(fallback)
        }

    init {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.ensureSeededDefaults()
            res.onFailure { _messages.tryEmit(it.localizedMessage ?: "Could not initialize defaults.") }
            _isBusy.value = false
        }
    }

    private val corePart1 = combine(
        repository.observeProfile().safeStream("profile", null),
        repository.observeGroups().safeStream("groups", emptyList()),
        repository.observeCategories().safeStream("categories", emptyList()),
        repository.observeMembers().safeStream("members", emptyList()),
        repository.observePaymentMethods().safeStream("paymentMethods", emptyList()),
    ) { profile, groups, cats, members, pms ->
        CorePart1(profile, groups, cats, members, pms)
    }

    private val corePart2 = combine(
        repository.observeTransactions().safeStream("transactions", emptyList()),
        repository.observeSavingsGoals().safeStream("savingsGoals", emptyList()),
        repository.observeSavingsEntries().safeStream("savingsEntries", emptyList()),
        repository.observeLoans().safeStream("loans", emptyList()),
        repository.observeLoanRepayments().safeStream("repayments", emptyList()),
    ) { txs, goals, entries, loans, reps ->
        CorePart2(txs, goals, entries, loans, reps)
    }

    val uiState: StateFlow<FamilyHisabUiData> = combine(
        corePart1,
        corePart2,
        repository.observeBackupLogs().safeStream("backups", emptyList()),
        _streamError,
    ) { p1, p2, backups, err ->
        val prof = p1.profile ?: UserProfile()
        val summary = AccountingEngine.computeSummary(
            openingBalance = prof.openingBalance,
            transactions = p2.transactions,
            savingsEntries = p2.savingsEntries,
            loans = p2.loans,
            currentYear = AccountingEngine.currentYear(),
            currentMonth = AccountingEngine.currentMonth(),
            todayIso = AccountingEngine.todayIso(),
        )
        FamilyHisabUiData(
            profile = prof,
            groups = p1.groups,
            categories = p1.categories,
            members = p1.members,
            paymentMethods = p1.paymentMethods,
            transactions = p2.transactions.sortedByDescending { it.dateIso },
            savingsGoals = p2.savingsGoals,
            savingsEntries = p2.savingsEntries.sortedByDescending { it.dateIso },
            loans = p2.loans.sortedByDescending { it.dateIso },
            repayments = p2.repayments.sortedByDescending { it.dateIso },
            backupLogs = backups.sortedByDescending { it.createdAt?.seconds ?: 0L },
            summary = summary,
            isLoading = false,
            errorMessage = err,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = FamilyHisabUiData(isLoading = true),
    )

    fun notifyMessage(msg: String) {
        _messages.tryEmit(msg)
    }

    fun clearError() {
        _streamError.value = null
    }

    fun saveTransaction(tx: LedgerTransaction, onDone: (Boolean) -> Unit = {}) = runOp("Saved!") {
        repository.saveTransaction(tx).map { Unit }.also { res -> onDone(res.isSuccess) }
    }

    fun deleteTransaction(id: String) = runOp("Deleted.") {
        repository.deleteTransaction(id)
    }

    fun saveGroup(group: LedgerGroup, onCreated: (String) -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.saveGroup(group)
            res.onSuccess { id ->
                _messages.tryEmit("Group saved.")
                onCreated(id)
            }.onFailure {
                _messages.tryEmit(it.localizedMessage ?: "Failed to save group.")
            }
            _isBusy.value = false
        }
    }

    fun deleteGroup(id: String) = runOp("Group deleted.") { repository.deleteGroup(id) }

    fun saveCategory(cat: LedgerCategory) = runOp("Category saved.") {
        repository.saveCategory(cat).map { Unit }
    }

    fun deleteCategory(id: String) = runOp("Category deleted.") { repository.deleteCategory(id) }

    fun saveMember(member: FamilyMember) = runOp("Member saved.") {
        repository.saveMember(member).map { Unit }
    }

    fun deleteMember(id: String) = runOp("Member removed.") { repository.deleteMember(id) }

    fun addPaymentMethod(name: String) = runOp("Payment method added.") {
        repository.savePaymentMethod(name, sortOrder = 20L).map { Unit }
    }

    fun deletePaymentMethod(id: String) = runOp("Payment method removed.") {
        repository.deletePaymentMethod(id)
    }

    fun saveSavingsGoal(goal: SavingsGoal) = runOp("Savings goal saved.") {
        repository.saveSavingsGoal(goal).map { Unit }
    }

    fun deleteSavingsGoal(id: String) = runOp("Savings goal deleted.") {
        repository.deleteSavingsGoal(id)
    }

    fun saveSavingsEntry(entry: SavingsEntry) = runOp("Savings updated.") {
        repository.saveSavingsEntry(entry).map { Unit }
    }

    fun deleteSavingsEntry(id: String) = runOp("Savings entry deleted.") {
        repository.deleteSavingsEntry(id)
    }

    fun saveLoan(loan: LoanRecord) = runOp("Loan record saved.") {
        repository.saveLoan(loan).map { Unit }
    }

    fun deleteLoan(id: String) = runOp("Loan record deleted.") {
        repository.deleteLoan(id)
    }

    fun recordRepayment(
        loan: LoanRecord,
        amount: Double,
        dateIso: String,
        paymentMethod: String,
        notes: String,
    ) = runOp("Repayment recorded.") {
        repository.recordLoanRepayment(loan, amount, dateIso, paymentMethod, notes)
    }

    fun updateProfile(fields: Map<String, Any?>, successMsg: String = "Settings updated.") = runOp(successMsg) {
        repository.updateProfileFields(fields)
    }

    fun importTransactions(rows: List<LedgerTransaction>, onDone: (Int) -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.batchImportTransactions(rows)
            res.onSuccess { count ->
                _messages.tryEmit("Imported $count records successfully.")
                repository.logBackupEvent("Imported $count records", "RESTORE", count.toLong(), 0L)
                onDone(count)
            }.onFailure {
                _messages.tryEmit(it.localizedMessage ?: "Import failed.")
            }
            _isBusy.value = false
        }
    }

    fun logBackup(label: String, kind: String, count: Long, sizeBytes: Long = 0L) = runOp("Recorded.") {
        repository.logBackupEvent(label, kind, count, sizeBytes)
    }

    private fun runOp(successMsg: String, block: suspend () -> Result<Unit>) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = block()
            res.onSuccess { _messages.tryEmit(successMsg) }
                .onFailure { _messages.tryEmit(it.localizedMessage ?: "Operation failed.") }
            _isBusy.value = false
        }
    }

    private data class CorePart1(
        val profile: UserProfile?,
        val groups: List<LedgerGroup>,
        val categories: List<LedgerCategory>,
        val members: List<FamilyMember>,
        val paymentMethods: List<PaymentMethodItem>,
    )

    private data class CorePart2(
        val transactions: List<LedgerTransaction>,
        val savingsGoals: List<SavingsGoal>,
        val savingsEntries: List<SavingsEntry>,
        val loans: List<LoanRecord>,
        val repayments: List<LoanRepayment>,
    )

    private companion object {
        const val TAG = "FamilyHisabVM"
    }
}
