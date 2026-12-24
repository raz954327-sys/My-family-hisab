package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Handshake
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.AuthScreen
import com.example.auth.performSignOut
import com.example.data.FamilyHisabRepository
import com.example.data.PinSecurityManager
import com.example.data.SafeFirebase
import com.example.model.AppStrings
import com.example.model.FamilyMember
import com.example.model.LedgerCategory
import com.example.model.LedgerGroup
import com.example.model.LedgerTransaction
import com.example.model.LoanRecord
import com.example.model.SavingsEntry
import com.example.model.SavingsGoal
import com.example.model.isRtlLanguage
import com.example.ui.components.AddEditCategoryDialog
import com.example.ui.components.AddEditGroupDialog
import com.example.ui.components.AddEditLoanDialog
import com.example.ui.components.AddEditMemberDialog
import com.example.ui.components.AddEditSavingsGoalDialog
import com.example.ui.components.AddEditTransactionDialog
import com.example.ui.components.PinLockScreen
import com.example.ui.components.RecordRepaymentDialog
import com.example.ui.components.SavingsEntryDialog
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.HindiInstallGuideScreen
import com.example.ui.screens.ImportExportBackupScreen
import com.example.ui.screens.LedgerScreen
import com.example.ui.screens.MembersScreen
import com.example.ui.screens.MoreHubScreen
import com.example.ui.screens.PaymentMethodsScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.SavingsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.UdhaarScreen
import com.example.ui.theme.FamilyHisabTheme
import com.example.viewmodel.FamilyHisabViewModel
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch

private enum class MainTab { HOME, INCOME, EXPENSES, UDHAAR, MORE }
private enum class MoreSubScreen { HUB, SAVINGS, REPORTS, IMPORT_EXPORT, MEMBERS, PAYMENTS, SETTINGS, GUIDE }

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        SafeFirebase.ensureInitialized(this)
        enableEdgeToEdge()
        setContent {
            FamilyHisabRoot()
        }
    }
}

@Composable
private fun FamilyHisabRoot() {
    val context = LocalContext.current
    val auth = remember(context) { SafeFirebase.getAuthOrNull(context) }
    var currentUser by remember(auth) { mutableStateOf(auth?.currentUser) }

    DisposableEffect(auth) {
        val firebaseAuth = auth ?: return@DisposableEffect onDispose {}
        val listener = FirebaseAuth.AuthStateListener { updatedAuth ->
            currentUser = updatedAuth.currentUser
        }
        firebaseAuth.addAuthStateListener(listener)
        onDispose { firebaseAuth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        FamilyHisabTheme(themeMode = "SYSTEM", languageCode = "hi") {
            AuthScreen(
                onAuthSuccess = { currentUser = auth?.currentUser },
                firebaseAvailable = auth != null,
            )
        }
    } else {
        val dbId = remember(context) {
            runCatching { context.getString(R.string.firestore_database_id) }.getOrDefault("")
        }
        val db = remember(context, dbId, user.uid) {
            SafeFirebase.getFirestoreOrNull(context, dbId)
        }
        if (db == null) {
            FamilyHisabTheme(themeMode = "SYSTEM", languageCode = "hi") {
                AuthScreen(
                    onAuthSuccess = { currentUser = auth?.currentUser },
                    firebaseAvailable = false,
                )
            }
        } else {
            key(user.uid) {
                val viewModel: FamilyHisabViewModel = viewModel(
                    key = user.uid,
                    factory = viewModelFactory {
                        initializer {
                            val app = checkNotNull(this[APPLICATION_KEY])
                            val safeDb = SafeFirebase.getFirestoreOrNull(app, dbId) ?: db
                            val safeAuth = SafeFirebase.getAuthOrNull(app) ?: auth
                            FamilyHisabViewModel(
                                repository = FamilyHisabRepository(db = safeDb, auth = safeAuth),
                                currentUserId = user.uid,
                            )
                        }
                    },
                )
                AuthenticatedAppShell(viewModel = viewModel)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthenticatedAppShell(viewModel: FamilyHisabViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current
    val securityManager = remember(context) { PinSecurityManager(context) }
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    val lang = state.profile.languageCode
    val strings = remember(lang) { AppStrings.get(lang) }
    val layoutDirection = if (isRtlLanguage(lang)) LayoutDirection.Rtl else LayoutDirection.Ltr

    var isPinLocked by remember { mutableStateOf(false) }
    var bioEnabled by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        val hasPin = securityManager.hasPin()
        val lockStart = securityManager.isLockOnStartEnabled()
        bioEnabled = securityManager.isBiometricEnabled()
        if (hasPin && lockStart) isPinLocked = true
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> scope.launch { securityManager.markActive() }
                Lifecycle.Event.ON_RESUME -> scope.launch {
                    bioEnabled = securityManager.isBiometricEnabled()
                    if (securityManager.shouldLockAfterPause()) isPinLocked = true
                }
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { msg -> snackbarHostState.showSnackbar(msg) }
    }

    var currentTab by remember { mutableStateOf(MainTab.HOME) }
    var moreSub by remember { mutableStateOf(MoreSubScreen.HUB) }

    // Hoisted dialog states
    var txDialog by remember { mutableStateOf<TxDialogState?>(null) }
    var groupDialog by remember { mutableStateOf<GroupDialogState?>(null) }
    var catDialog by remember { mutableStateOf<CatDialogState?>(null) }
    var loanDialog by remember { mutableStateOf<LoanDialogState?>(null) }
    var repayDialog by remember { mutableStateOf<LoanRecord?>(null) }
    var savingsEntryDialog by remember { mutableStateOf<SavingsEntryDialogState?>(null) }
    var savingsGoalDialog by remember { mutableStateOf<SavingsGoal?>(null) }
    var showNewGoalDialog by remember { mutableStateOf(false) }
    var memberDialog by remember { mutableStateOf<MemberDialogState?>(null) }

    // Back handling for secondary screens
    BackHandler(enabled = currentTab == MainTab.MORE && moreSub != MoreSubScreen.HUB) {
        moreSub = MoreSubScreen.HUB
    }
    BackHandler(enabled = currentTab != MainTab.HOME && !(currentTab == MainTab.MORE && moreSub != MoreSubScreen.HUB)) {
        currentTab = MainTab.HOME
    }

    FamilyHisabTheme(themeMode = state.profile.themeMode, languageCode = lang) {
        CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
            if (isPinLocked) {
                PinLockScreen(
                    appName = state.profile.appName,
                    strings = strings,
                    securityManager = securityManager,
                    biometricEnabled = bioEnabled,
                    onUnlocked = { isPinLocked = false },
                )
            } else {
                val topTitle = when (currentTab) {
                    MainTab.HOME -> state.profile.appName
                    MainTab.INCOME -> strings.navIncome
                    MainTab.EXPENSES -> strings.navExpenses
                    MainTab.UDHAAR -> strings.navUdhaar
                    MainTab.MORE -> when (moreSub) {
                        MoreSubScreen.HUB -> strings.navMore
                        MoreSubScreen.SAVINGS -> strings.savingsTitle
                        MoreSubScreen.REPORTS -> strings.reportsTitle
                        MoreSubScreen.IMPORT_EXPORT -> strings.importOldData
                        MoreSubScreen.MEMBERS -> strings.familyMembers
                        MoreSubScreen.PAYMENTS -> strings.paymentMethods
                        MoreSubScreen.SETTINGS -> strings.settings
                        MoreSubScreen.GUIDE -> "इंस्टॉल गाइड"
                    }
                }
                val showBackArrow = currentTab == MainTab.MORE && moreSub != MoreSubScreen.HUB

                Scaffold(
                    topBar = {
                        TopAppBar(
                            title = { Text(topTitle, fontWeight = FontWeight.Bold) },
                            navigationIcon = {
                                if (showBackArrow) {
                                    IconButton(onClick = { moreSub = MoreSubScreen.HUB }) {
                                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                                    }
                                }
                            },
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = MaterialTheme.colorScheme.background,
                            ),
                        )
                    },
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    floatingActionButton = {
                        val showFab = currentTab != MainTab.MORE || moreSub == MoreSubScreen.SAVINGS
                        if (showFab) {
                            FloatingActionButton(
                                onClick = {
                                    when {
                                        currentTab == MainTab.INCOME -> txDialog = TxDialogState(null, "INCOME", null, null)
                                        currentTab == MainTab.EXPENSES || currentTab == MainTab.HOME -> txDialog = TxDialogState(null, "EXPENSE", null, null)
                                        currentTab == MainTab.UDHAAR -> loanDialog = LoanDialogState(null, "LENT")
                                        currentTab == MainTab.MORE && moreSub == MoreSubScreen.SAVINGS -> savingsEntryDialog = SavingsEntryDialogState(null, null, "DEPOSIT")
                                    }
                                },
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.testTag("main_fab"),
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = strings.addTransaction)
                            }
                        }
                    },
                    bottomBar = {
                        NavigationBar {
                            NavigationBarItem(
                                selected = currentTab == MainTab.HOME,
                                onClick = { currentTab = MainTab.HOME },
                                icon = { Icon(if (currentTab == MainTab.HOME) Icons.Rounded.Home else Icons.Outlined.Home, null) },
                                label = { Text(strings.navHome, maxLines = 1) },
                                modifier = Modifier.testTag("nav_home"),
                            )
                            NavigationBarItem(
                                selected = currentTab == MainTab.INCOME,
                                onClick = { currentTab = MainTab.INCOME },
                                icon = { Icon(if (currentTab == MainTab.INCOME) Icons.Rounded.ArrowDownward else Icons.Outlined.ArrowDownward, null) },
                                label = { Text(strings.navIncome, maxLines = 1) },
                                modifier = Modifier.testTag("nav_income"),
                            )
                            NavigationBarItem(
                                selected = currentTab == MainTab.EXPENSES,
                                onClick = { currentTab = MainTab.EXPENSES },
                                icon = { Icon(if (currentTab == MainTab.EXPENSES) Icons.Rounded.ArrowUpward else Icons.Outlined.ArrowUpward, null) },
                                label = { Text(strings.navExpenses, maxLines = 1) },
                                modifier = Modifier.testTag("nav_expenses"),
                            )
                            NavigationBarItem(
                                selected = currentTab == MainTab.UDHAAR,
                                onClick = { currentTab = MainTab.UDHAAR },
                                icon = { Icon(if (currentTab == MainTab.UDHAAR) Icons.Rounded.Handshake else Icons.Outlined.Handshake, null) },
                                label = { Text(strings.navUdhaar, maxLines = 1) },
                                modifier = Modifier.testTag("nav_udhaar"),
                            )
                            NavigationBarItem(
                                selected = currentTab == MainTab.MORE,
                                onClick = { currentTab = MainTab.MORE; moreSub = MoreSubScreen.HUB },
                                icon = { Icon(if (currentTab == MainTab.MORE) Icons.Rounded.MoreHoriz else Icons.Outlined.MoreHoriz, null) },
                                label = { Text(strings.navMore, maxLines = 1) },
                                modifier = Modifier.testTag("nav_more"),
                            )
                        }
                    },
                ) { padding ->
                    Box(modifier = Modifier.fillMaxSize().padding(padding)) {
                        if (isBusy || state.isLoading) {
                            LinearProgressIndicator(modifier = Modifier.padding(bottom = 2.dp))
                        }

                        when (currentTab) {
                            MainTab.HOME -> DashboardScreen(
                                state = state,
                                strings = strings,
                                onQuickAddIncome = { txDialog = TxDialogState(null, "INCOME", null, null) },
                                onQuickAddExpense = { txDialog = TxDialogState(null, "EXPENSE", null, null) },
                                onQuickAddSavings = { savingsEntryDialog = SavingsEntryDialogState(null, null, "DEPOSIT") },
                                onQuickAddLoan = { loanDialog = LoanDialogState(null, "LENT") },
                                onQuickAddTransaction = { txDialog = TxDialogState(null, "EXPENSE", null, null) },
                                onQuickAddGroup = { groupDialog = GroupDialogState(null, "EXPENSE") },
                                onQuickAddCategory = {
                                    val firstGrp = state.expenseGroups.firstOrNull()?.id ?: "grp_home"
                                    catDialog = CatDialogState(null, firstGrp, "EXPENSE")
                                },
                                onQuickAddMember = { memberDialog = MemberDialogState(null) },
                                onOpenSavings = { currentTab = MainTab.MORE; moreSub = MoreSubScreen.SAVINGS },
                                onOpenUdhaar = { currentTab = MainTab.UDHAAR },
                                onOpenReports = { currentTab = MainTab.MORE; moreSub = MoreSubScreen.REPORTS },
                                onEditTransaction = { tx -> txDialog = TxDialogState(tx, tx.kind, tx.groupId, tx.categoryId) },
                            )
                            MainTab.INCOME -> LedgerScreen(
                                kind = "INCOME",
                                state = state,
                                strings = strings,
                                onAddTransaction = { gId, cId -> txDialog = TxDialogState(null, "INCOME", gId, cId) },
                                onEditTransaction = { tx -> txDialog = TxDialogState(tx, "INCOME", tx.groupId, tx.categoryId) },
                                onDeleteTransaction = { viewModel.deleteTransaction(it) },
                                onAddGroup = { kind -> groupDialog = GroupDialogState(null, kind) },
                                onAddCategory = { gId, kind -> catDialog = CatDialogState(null, gId, kind) },
                            )
                            MainTab.EXPENSES -> LedgerScreen(
                                kind = "EXPENSE",
                                state = state,
                                strings = strings,
                                onAddTransaction = { gId, cId -> txDialog = TxDialogState(null, "EXPENSE", gId, cId) },
                                onEditTransaction = { tx -> txDialog = TxDialogState(tx, "EXPENSE", tx.groupId, tx.categoryId) },
                                onDeleteTransaction = { viewModel.deleteTransaction(it) },
                                onAddGroup = { kind -> groupDialog = GroupDialogState(null, kind) },
                                onAddCategory = { gId, kind -> catDialog = CatDialogState(null, gId, kind) },
                            )
                            MainTab.UDHAAR -> UdhaarScreen(
                                state = state,
                                strings = strings,
                                onAddLoan = { dir -> loanDialog = LoanDialogState(null, dir) },
                                onEditLoan = { ln -> loanDialog = LoanDialogState(ln, ln.direction) },
                                onDeleteLoan = { viewModel.deleteLoan(it) },
                                onRecordRepayment = { ln -> repayDialog = ln },
                                onNotify = { viewModel.notifyMessage(it) },
                            )
                            MainTab.MORE -> when (moreSub) {
                                MoreSubScreen.HUB -> MoreHubScreen(
                                    state = state,
                                    strings = strings,
                                    onOpenSavings = { moreSub = MoreSubScreen.SAVINGS },
                                    onOpenReports = { moreSub = MoreSubScreen.REPORTS },
                                    onOpenImportExport = { moreSub = MoreSubScreen.IMPORT_EXPORT },
                                    onOpenMembers = { moreSub = MoreSubScreen.MEMBERS },
                                    onOpenPaymentMethods = { moreSub = MoreSubScreen.PAYMENTS },
                                    onOpenSettings = { moreSub = MoreSubScreen.SETTINGS },
                                    onOpenHindiGuide = { moreSub = MoreSubScreen.GUIDE },
                                    onSignOut = { performSignOut(credentialManager, scope, context = context) },
                                )
                                MoreSubScreen.SAVINGS -> SavingsScreen(
                                    state = state,
                                    strings = strings,
                                    onAddGoal = { showNewGoalDialog = true },
                                    onEditGoal = { savingsGoalDialog = it },
                                    onDeposit = { gId -> savingsEntryDialog = SavingsEntryDialogState(null, gId, "DEPOSIT") },
                                    onWithdraw = { gId -> savingsEntryDialog = SavingsEntryDialogState(null, gId, "WITHDRAW") },
                                    onEditEntry = { e -> savingsEntryDialog = SavingsEntryDialogState(e, e.goalId, e.direction) },
                                    onDeleteEntry = { viewModel.deleteSavingsEntry(it) },
                                )
                                MoreSubScreen.REPORTS -> ReportsScreen(state = state, strings = strings)
                                MoreSubScreen.IMPORT_EXPORT -> ImportExportBackupScreen(
                                    state = state,
                                    strings = strings,
                                    onImportConfirmed = { rows -> viewModel.importTransactions(rows) },
                                    onLogBackup = { lbl, k, c, s -> viewModel.logBackup(lbl, k, c, s) },
                                    onNotify = { viewModel.notifyMessage(it) },
                                )
                                MoreSubScreen.MEMBERS -> MembersScreen(
                                    state = state,
                                    strings = strings,
                                    onAddMember = { memberDialog = MemberDialogState(null) },
                                    onEditMember = { m -> memberDialog = MemberDialogState(m) },
                                    onDeleteMember = { viewModel.deleteMember(it) },
                                )
                                MoreSubScreen.PAYMENTS -> PaymentMethodsScreen(
                                    state = state,
                                    strings = strings,
                                    onAdd = { viewModel.addPaymentMethod(it) },
                                    onDelete = { viewModel.deletePaymentMethod(it) },
                                )
                                MoreSubScreen.SETTINGS -> SettingsScreen(
                                    state = state,
                                    strings = strings,
                                    securityManager = securityManager,
                                    onUpdateProfile = { fields, msg -> viewModel.updateProfile(fields, msg) },
                                    onNotify = { viewModel.notifyMessage(it) },
                                )
                                MoreSubScreen.GUIDE -> HindiInstallGuideScreen()
                            }
                        }
                    }
                }

                // Dialogs
                txDialog?.let { dlg ->
                    AddEditTransactionDialog(
                        initial = dlg.initial,
                        defaultKind = dlg.defaultKind,
                        defaultGroupId = dlg.groupId,
                        defaultCategoryId = dlg.categoryId,
                        groups = state.groups,
                        categories = state.categories,
                        members = state.members,
                        paymentMethods = state.paymentMethodNames,
                        languageCode = lang,
                        strings = strings,
                        onSave = { tx -> viewModel.saveTransaction(tx); txDialog = null },
                        onDismiss = { txDialog = null },
                    )
                }

                groupDialog?.let { dlg ->
                    AddEditGroupDialog(
                        initial = dlg.initial,
                        defaultKind = dlg.defaultKind,
                        strings = strings,
                        onSave = { grp, firstCat ->
                            viewModel.saveGroup(grp) { newGroupId ->
                                if (firstCat.isNotBlank()) {
                                    viewModel.saveCategory(
                                        LedgerCategory(groupId = newGroupId, kind = grp.kind, name = firstCat)
                                    )
                                }
                            }
                            groupDialog = null
                        },
                        onDismiss = { groupDialog = null },
                    )
                }

                catDialog?.let { dlg ->
                    AddEditCategoryDialog(
                        initial = dlg.initial,
                        groupId = dlg.groupId,
                        kind = dlg.kind,
                        strings = strings,
                        onSave = { cat -> viewModel.saveCategory(cat); catDialog = null },
                        onDismiss = { catDialog = null },
                    )
                }

                loanDialog?.let { dlg ->
                    AddEditLoanDialog(
                        initial = dlg.initial,
                        defaultDirection = dlg.defaultDirection,
                        strings = strings,
                        onSave = { ln -> viewModel.saveLoan(ln); loanDialog = null },
                        onDismiss = { loanDialog = null },
                    )
                }

                repayDialog?.let { loan ->
                    RecordRepaymentDialog(
                        loan = loan,
                        paymentMethods = state.paymentMethodNames,
                        currencySymbol = state.profile.currencySymbol,
                        strings = strings,
                        onSave = { amt, dateIso, method, notes ->
                            viewModel.recordRepayment(loan, amt, dateIso, method, notes)
                            repayDialog = null
                        },
                        onDismiss = { repayDialog = null },
                    )
                }

                savingsEntryDialog?.let { dlg ->
                    SavingsEntryDialog(
                        initial = dlg.initial,
                        defaultGoalId = dlg.goalId,
                        defaultDirection = dlg.direction,
                        goals = state.savingsGoals,
                        strings = strings,
                        onSave = { e -> viewModel.saveSavingsEntry(e); savingsEntryDialog = null },
                        onDismiss = { savingsEntryDialog = null },
                    )
                }

                if (showNewGoalDialog || savingsGoalDialog != null) {
                    AddEditSavingsGoalDialog(
                        initial = savingsGoalDialog,
                        strings = strings,
                        onSave = { g ->
                            viewModel.saveSavingsGoal(g)
                            showNewGoalDialog = false
                            savingsGoalDialog = null
                        },
                        onDismiss = {
                            showNewGoalDialog = false
                            savingsGoalDialog = null
                        },
                    )
                }

                memberDialog?.let { dlg ->
                    AddEditMemberDialog(
                        initial = dlg.initial,
                        strings = strings,
                        onSave = { m -> viewModel.saveMember(m); memberDialog = null },
                        onDismiss = { memberDialog = null },
                    )
                }
            }
        }
    }
}

private data class TxDialogState(val initial: LedgerTransaction?, val defaultKind: String, val groupId: String?, val categoryId: String?)
private data class GroupDialogState(val initial: LedgerGroup?, val defaultKind: String)
private data class CatDialogState(val initial: LedgerCategory?, val groupId: String, val kind: String)
private data class LoanDialogState(val initial: LoanRecord?, val defaultDirection: String)
private data class SavingsEntryDialogState(val initial: SavingsEntry?, val goalId: String?, val direction: String)
private data class MemberDialogState(val initial: FamilyMember?)
