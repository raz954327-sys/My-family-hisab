package com.example.data

import android.content.Context
import com.example.R
import com.example.model.AccountingEngine
import com.example.model.BackupLog
import com.example.model.DefaultSeedData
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
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.Firebase
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class FamilyHisabRepository(
    private val db: FirebaseFirestore?,
    private val auth: FirebaseAuth? = runCatching { Firebase.auth }.getOrNull(),
) {
    constructor(context: Context) : this(
        db = SafeFirebase.getFirestoreOrNull(
            context.applicationContext,
            runCatching {
                context.applicationContext.getString(R.string.firestore_database_id)
            }.getOrDefault(""),
        ),
        auth = SafeFirebase.getAuthOrNull(context.applicationContext),
    )

    private fun requireDb(): FirebaseFirestore =
        db ?: throw IllegalStateException("Cloud database is unavailable (Firebase is not configured).")

    private fun requireUserId(): String {
        val uid = auth?.currentUser?.uid
        if (uid.isNullOrBlank()) {
            throw IllegalStateException("User must be signed in with Google before accessing cloud ledger.")
        }
        return uid
    }

    private fun userDoc(uid: String) = requireDb().collection("users").document(uid)

    private fun <T> observeSubcollection(
        collection: String,
        clazz: Class<T>,
    ): Flow<List<T>> = flow {
        val firebaseAuth = auth
        if (db == null || firebaseAuth == null) {
            emit(emptyList())
            return@flow
        }
        val uid = requireUserId()
        val path = "users/$uid/$collection"
        emitAll(
            userDoc(uid).collection(collection)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(clazz, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (firebaseAuth.currentUser?.uid == uid) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeProfile(): Flow<UserProfile?> = flow {
        val firebaseAuth = auth
        if (db == null || firebaseAuth == null) {
            emit(null)
            return@flow
        }
        val uid = requireUserId()
        val path = "users/$uid"
        emitAll(
            userDoc(uid)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (firebaseAuth.currentUser?.uid == uid) {
                        handleFirestoreError(fsError ?: error, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeGroups(): Flow<List<LedgerGroup>> = observeSubcollection("groups", LedgerGroup::class.java)
    fun observeCategories(): Flow<List<LedgerCategory>> = observeSubcollection("categories", LedgerCategory::class.java)
    fun observeMembers(): Flow<List<FamilyMember>> = observeSubcollection("members", FamilyMember::class.java)
    fun observePaymentMethods(): Flow<List<PaymentMethodItem>> = observeSubcollection("paymentMethods", PaymentMethodItem::class.java)
    fun observeTransactions(): Flow<List<LedgerTransaction>> = observeSubcollection("transactions", LedgerTransaction::class.java)
    fun observeSavingsGoals(): Flow<List<SavingsGoal>> = observeSubcollection("savingsGoals", SavingsGoal::class.java)
    fun observeSavingsEntries(): Flow<List<SavingsEntry>> = observeSubcollection("savingsEntries", SavingsEntry::class.java)
    fun observeLoans(): Flow<List<LoanRecord>> = observeSubcollection("loans", LoanRecord::class.java)
    fun observeLoanRepayments(): Flow<List<LoanRepayment>> = observeSubcollection("loanRepayments", LoanRepayment::class.java)
    fun observeBackupLogs(): Flow<List<BackupLog>> = observeSubcollection("backups", BackupLog::class.java)

    /** Ensures profile & default structural groups/categories/payment methods/goals exist once. No fake transactions! */
    suspend fun ensureSeededDefaults(): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val user = auth?.currentUser
            path = "users/$uid"
            val profileSnap = userDoc(uid).get().await()
            val alreadySeeded = profileSnap.exists() && (profileSnap.getBoolean("seededDefaults") == true)

            if (!profileSnap.exists()) {
                val profileData = mutableMapOf<String, Any>(
                    "displayName" to (user?.displayName?.take(80) ?: "Family Owner"),
                    "appName" to "My Family Hisab",
                    "currencyCode" to "INR",
                    "currencySymbol" to "₹",
                    "languageCode" to "hi",
                    "themeMode" to "SYSTEM",
                    "country" to "India",
                    "openingBalance" to 0.0,
                    "ownerEmail" to (user?.email?.take(120) ?: ""),
                    "autoLockSeconds" to 120L,
                    "biometricEnabled" to false,
                    "lockOnStart" to false,
                    "lastBackupAt" to 0L,
                    "seededDefaults" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                userDoc(uid).set(profileData).await()
            } else if (!alreadySeeded) {
                userDoc(uid).update(
                    mapOf(
                        "seededDefaults" to true,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }

            if (!alreadySeeded) {
                seedDefaultCollections(uid, user?.displayName, user?.email)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private suspend fun seedDefaultCollections(uid: String, ownerName: String?, ownerEmail: String?) {
        val batchOps = mutableListOf<Pair<com.google.firebase.firestore.DocumentReference, Map<String, Any>>>()
        val uRef = userDoc(uid)

        val allGroups = DefaultSeedData.expenseGroups + DefaultSeedData.incomeGroups
        allGroups.forEachIndexed { gIdx, g ->
            batchOps.add(
                uRef.collection("groups").document(g.id) to mapOf(
                    "name" to g.name.take(80),
                    "kind" to g.kind,
                    "nameHi" to g.nameHi.take(80),
                    "nameUr" to g.nameUr.take(80),
                    "iconKey" to g.iconKey.take(40),
                    "colorHex" to g.colorHex.take(16),
                    "sortOrder" to gIdx.toLong(),
                    "builtIn" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            g.categories.forEachIndexed { cIdx, c ->
                batchOps.add(
                    uRef.collection("categories").document(c.id) to mapOf(
                        "groupId" to g.id,
                        "kind" to g.kind,
                        "name" to c.name.take(80),
                        "nameHi" to c.nameHi.take(80),
                        "nameUr" to c.nameUr.take(80),
                        "iconKey" to c.iconKey.take(40),
                        "colorHex" to g.colorHex.take(16),
                        "sortOrder" to cIdx.toLong(),
                        "builtIn" to true,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }
        }

        DefaultSeedData.paymentMethods.forEachIndexed { idx, pm ->
            val id = "pm_${pm.lowercase().replace(Regex("[^a-z0-9]+"), "_")}"
            batchOps.add(
                uRef.collection("paymentMethods").document(id) to mapOf(
                    "name" to pm.take(50),
                    "builtIn" to true,
                    "sortOrder" to idx.toLong(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
        }

        DefaultSeedData.savingsGoals.forEach { goal ->
            batchOps.add(
                uRef.collection("savingsGoals").document(goal.id) to mapOf(
                    "name" to goal.name.take(80),
                    "targetAmount" to goal.defaultTarget,
                    "colorHex" to goal.colorHex,
                    "builtIn" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
        }

        batchOps.add(
            uRef.collection("members").document("mem_owner") to mapOf(
                "name" to (ownerName?.take(80)?.ifBlank { "Owner" } ?: "Owner"),
                "relation" to "Self",
                "role" to "OWNER",
                "email" to (ownerEmail?.take(120) ?: ""),
                "canAddTransactions" to true,
                "canEditTransactions" to true,
                "canViewReports" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        )

        // Commit in chunks of 400 (Firestore batch limit is 500)
        batchOps.chunked(400).forEach { chunk ->
            val batch = requireDb().batch()
            for ((ref, data) in chunk) {
                batch.set(ref, data, SetOptions.merge())
            }
            batch.commit().await()
        }
    }

    suspend fun updateProfileFields(fields: Map<String, Any?>): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val allowed = LinkedHashMap<String, Any>()
            for ((k, v) in fields) {
                if (v != null) allowed[k] = v
            }
            allowed["updatedAt"] = FieldValue.serverTimestamp()
            userDoc(uid).update(allowed).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Transactions ---
    suspend fun saveTransaction(tx: LedgerTransaction): Result<String> {
        var path = "users/transactions"
        return try {
            val uid = requireUserId()
            require(tx.amount >= 0.0) { "Amount cannot be negative." }
            require(tx.groupId.isNotBlank() && tx.categoryId.isNotBlank()) { "Group and category are required." }
            val dateIso = if (tx.dateIso.matches(Regex("""\d{4}-\d{2}-\d{2}"""))) tx.dateIso else AccountingEngine.todayIso()
            val id = tx.id.ifBlank { "tx_${UUID.randomUUID().toString().replace("-", "").take(16)}" }
            val ref = userDoc(uid).collection("transactions").document(id)
            path = ref.path

            val base = LinkedHashMap<String, Any>().apply {
                put("kind", if (tx.kind == "INCOME") "INCOME" else "EXPENSE")
                put("groupId", tx.groupId.take(128))
                put("categoryId", tx.categoryId.take(128))
                if (tx.memberId.isNotBlank()) put("memberId", tx.memberId.take(128))
                put("amount", tx.amount)
                put("dateIso", dateIso)
                put("description", tx.description.trim().take(200))
                put("paymentMethod", tx.paymentMethod.trim().ifBlank { "Cash" }.take(60))
                put("notes", tx.notes.trim().take(600))
                if (tx.attachmentUri.isNotBlank()) put("attachmentUri", tx.attachmentUri.take(500))
                put("imported", tx.imported)
                if (tx.importSource.isNotBlank()) put("importSource", tx.importSource.take(120))
                put("updatedAt", FieldValue.serverTimestamp())
            }

            if (tx.id.isBlank()) {
                base["createdAt"] = FieldValue.serverTimestamp()
                ref.set(base).await()
            } else {
                ref.update(base).await()
            }
            Result.success(id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteTransaction(id: String): Result<Unit> = deleteDoc("transactions", id)

    suspend fun batchImportTransactions(rows: List<LedgerTransaction>): Result<Int> {
        var path = "users/transactions"
        return try {
            val uid = requireUserId()
            path = "users/$uid/transactions"
            var count = 0
            rows.chunked(400).forEach { chunk ->
                val batch = requireDb().batch()
                for (tx in chunk) {
                    val id = "imp_${UUID.randomUUID().toString().replace("-", "").take(16)}"
                    val ref = userDoc(uid).collection("transactions").document(id)
                    val dateIso = if (tx.dateIso.matches(Regex("""\d{4}-\d{2}-\d{2}"""))) tx.dateIso else AccountingEngine.todayIso()
                    val payload = LinkedHashMap<String, Any>().apply {
                        put("kind", if (tx.kind == "INCOME") "INCOME" else "EXPENSE")
                        put("groupId", tx.groupId.take(128))
                        put("categoryId", tx.categoryId.take(128))
                        if (tx.memberId.isNotBlank()) put("memberId", tx.memberId.take(128))
                        put("amount", tx.amount.coerceAtLeast(0.0))
                        put("dateIso", dateIso)
                        put("description", tx.description.trim().take(200))
                        put("paymentMethod", tx.paymentMethod.trim().ifBlank { "Cash" }.take(60))
                        put("notes", tx.notes.trim().take(600))
                        put("imported", true)
                        put("importSource", tx.importSource.ifBlank { "Old Data Import" }.take(120))
                        put("createdAt", FieldValue.serverTimestamp())
                        put("updatedAt", FieldValue.serverTimestamp())
                    }
                    batch.set(ref, payload)
                    count++
                }
                batch.commit().await()
            }
            Result.success(count)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- Groups & Categories ---
    suspend fun saveGroup(group: LedgerGroup): Result<String> {
        var path = "users/groups"
        return try {
            val uid = requireUserId()
            require(group.name.isNotBlank()) { "Group name is required." }
            val id = group.id.ifBlank { "grp_${UUID.randomUUID().toString().replace("-", "").take(12)}" }
            val ref = userDoc(uid).collection("groups").document(id)
            path = ref.path
            val payload = mutableMapOf<String, Any>(
                "name" to group.name.trim().take(80),
                "kind" to if (group.kind == "INCOME") "INCOME" else "EXPENSE",
                "nameHi" to group.nameHi.trim().take(80),
                "nameUr" to group.nameUr.trim().take(80),
                "iconKey" to group.iconKey.ifBlank { "folder" }.take(40),
                "colorHex" to group.colorHex.ifBlank { "#0A6B4C" }.take(16),
                "sortOrder" to group.sortOrder,
                "builtIn" to group.builtIn,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (group.id.isBlank()) {
                payload["createdAt"] = FieldValue.serverTimestamp()
                ref.set(payload).await()
            } else {
                ref.update(payload).await()
            }
            Result.success(id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteGroup(id: String): Result<Unit> = deleteDoc("groups", id)

    suspend fun saveCategory(cat: LedgerCategory): Result<String> {
        var path = "users/categories"
        return try {
            val uid = requireUserId()
            require(cat.name.isNotBlank() && cat.groupId.isNotBlank()) { "Category name and group are required." }
            val id = cat.id.ifBlank { "cat_${UUID.randomUUID().toString().replace("-", "").take(12)}" }
            val ref = userDoc(uid).collection("categories").document(id)
            path = ref.path
            val payload = mutableMapOf<String, Any>(
                "groupId" to cat.groupId.take(128),
                "kind" to if (cat.kind == "INCOME") "INCOME" else "EXPENSE",
                "name" to cat.name.trim().take(80),
                "nameHi" to cat.nameHi.trim().take(80),
                "nameUr" to cat.nameUr.trim().take(80),
                "iconKey" to cat.iconKey.ifBlank { "label" }.take(40),
                "colorHex" to cat.colorHex.ifBlank { "#0A6B4C" }.take(16),
                "sortOrder" to cat.sortOrder,
                "builtIn" to cat.builtIn,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (cat.id.isBlank()) {
                payload["createdAt"] = FieldValue.serverTimestamp()
                ref.set(payload).await()
            } else {
                ref.update(payload).await()
            }
            Result.success(id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCategory(id: String): Result<Unit> = deleteDoc("categories", id)

    // --- Family Members ---
    suspend fun saveMember(member: FamilyMember): Result<String> {
        var path = "users/members"
        return try {
            val uid = requireUserId()
            require(member.name.isNotBlank()) { "Member name is required." }
            val id = member.id.ifBlank { "mem_${UUID.randomUUID().toString().replace("-", "").take(12)}" }
            val ref = userDoc(uid).collection("members").document(id)
            path = ref.path
            val payload = mutableMapOf<String, Any>(
                "name" to member.name.trim().take(80),
                "relation" to member.relation.trim().take(60),
                "role" to when (member.role) { "OWNER", "VIEWER" -> member.role; else -> "MEMBER" },
                "phone" to member.phone.trim().take(30),
                "email" to member.email.trim().take(120),
                "canAddTransactions" to member.canAddTransactions,
                "canEditTransactions" to member.canEditTransactions,
                "canViewReports" to member.canViewReports,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (member.id.isBlank()) {
                payload["createdAt"] = FieldValue.serverTimestamp()
                ref.set(payload).await()
            } else {
                ref.update(payload).await()
            }
            Result.success(id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteMember(id: String): Result<Unit> = deleteDoc("members", id)

    // --- Payment Methods ---
    suspend fun savePaymentMethod(name: String, sortOrder: Long = 10L): Result<String> {
        var path = "users/paymentMethods"
        return try {
            val uid = requireUserId()
            require(name.isNotBlank()) { "Payment method name is required." }
            val id = "pm_${UUID.randomUUID().toString().replace("-", "").take(12)}"
            val ref = userDoc(uid).collection("paymentMethods").document(id)
            path = ref.path
            ref.set(
                mapOf(
                    "name" to name.trim().take(50),
                    "builtIn" to false,
                    "sortOrder" to sortOrder,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deletePaymentMethod(id: String): Result<Unit> = deleteDoc("paymentMethods", id)

    // --- Savings ---
    suspend fun saveSavingsGoal(goal: SavingsGoal): Result<String> {
        var path = "users/savingsGoals"
        return try {
            val uid = requireUserId()
            require(goal.name.isNotBlank()) { "Goal name is required." }
            val id = goal.id.ifBlank { "goal_${UUID.randomUUID().toString().replace("-", "").take(12)}" }
            val ref = userDoc(uid).collection("savingsGoals").document(id)
            path = ref.path
            val payload = mutableMapOf<String, Any>(
                "name" to goal.name.trim().take(80),
                "targetAmount" to goal.targetAmount.coerceAtLeast(0.0),
                "targetDateIso" to goal.targetDateIso.trim().let { if (it.matches(Regex("""\d{4}-\d{2}-\d{2}"""))) it else "" },
                "notes" to goal.notes.trim().take(400),
                "colorHex" to goal.colorHex.ifBlank { "#0C7489" }.take(16),
                "builtIn" to goal.builtIn,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (goal.id.isBlank()) {
                payload["createdAt"] = FieldValue.serverTimestamp()
                ref.set(payload).await()
            } else {
                ref.update(payload).await()
            }
            Result.success(id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteSavingsGoal(id: String): Result<Unit> = deleteDoc("savingsGoals", id)

    suspend fun saveSavingsEntry(entry: SavingsEntry): Result<String> {
        var path = "users/savingsEntries"
        return try {
            val uid = requireUserId()
            require(entry.goalId.isNotBlank() && entry.amount > 0.0) { "Goal and positive amount required." }
            val id = entry.id.ifBlank { "sav_${UUID.randomUUID().toString().replace("-", "").take(14)}" }
            val ref = userDoc(uid).collection("savingsEntries").document(id)
            path = ref.path
            val dateIso = if (entry.dateIso.matches(Regex("""\d{4}-\d{2}-\d{2}"""))) entry.dateIso else AccountingEngine.todayIso()
            val payload = mutableMapOf<String, Any>(
                "goalId" to entry.goalId.take(128),
                "direction" to if (entry.direction == "WITHDRAW") "WITHDRAW" else "DEPOSIT",
                "amount" to entry.amount,
                "dateIso" to dateIso,
                "notes" to entry.notes.trim().take(400),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (entry.id.isBlank()) {
                payload["createdAt"] = FieldValue.serverTimestamp()
                ref.set(payload).await()
            } else {
                ref.update(payload).await()
            }
            Result.success(id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteSavingsEntry(id: String): Result<Unit> = deleteDoc("savingsEntries", id)

    // --- Loans & Repayments ---
    suspend fun saveLoan(loan: LoanRecord): Result<String> {
        var path = "users/loans"
        return try {
            val uid = requireUserId()
            require(loan.personName.isNotBlank() && loan.amount > 0.0) { "Person name and positive amount required." }
            val id = loan.id.ifBlank { "loan_${UUID.randomUUID().toString().replace("-", "").take(14)}" }
            val ref = userDoc(uid).collection("loans").document(id)
            path = ref.path
            val safePaid = loan.paidAmount.coerceIn(0.0, loan.amount)
            val status = AccountingEngine.loanStatusFor(loan.amount, safePaid)
            val dateIso = if (loan.dateIso.matches(Regex("""\d{4}-\d{2}-\d{2}"""))) loan.dateIso else AccountingEngine.todayIso()
            val payload = mutableMapOf<String, Any>(
                "direction" to if (loan.direction == "BORROWED") "BORROWED" else "LENT",
                "personName" to loan.personName.trim().take(80),
                "phone" to loan.phone.trim().take(30),
                "amount" to loan.amount,
                "paidAmount" to safePaid,
                "dateIso" to dateIso,
                "dueDateIso" to loan.dueDateIso.trim().let { if (it.matches(Regex("""\d{4}-\d{2}-\d{2}"""))) it else "" },
                "reminderDateIso" to loan.reminderDateIso.trim().let { if (it.matches(Regex("""\d{4}-\d{2}-\d{2}"""))) it else "" },
                "description" to loan.description.trim().take(200),
                "notes" to loan.notes.trim().take(600),
                "status" to status,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (loan.id.isBlank()) {
                payload["createdAt"] = FieldValue.serverTimestamp()
                ref.set(payload).await()
            } else {
                ref.update(payload).await()
            }
            Result.success(id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteLoan(id: String): Result<Unit> = deleteDoc("loans", id)

    suspend fun recordLoanRepayment(
        loan: LoanRecord,
        repaymentAmount: Double,
        dateIso: String,
        paymentMethod: String,
        notes: String,
    ): Result<Unit> {
        var path = "users/loans/${loan.id}"
        return try {
            val uid = requireUserId()
            require(repaymentAmount > 0.0) { "Repayment amount must be positive." }
            require(repaymentAmount <= loan.remaining + 0.01) { "Repayment cannot exceed remaining balance." }
            val safeDate = if (dateIso.matches(Regex("""\d{4}-\d{2}-\d{2}"""))) dateIso else AccountingEngine.todayIso()
            val newPaid = (loan.paidAmount + repaymentAmount).coerceAtMost(loan.amount)
            val newStatus = AccountingEngine.loanStatusFor(loan.amount, newPaid)

            val repId = "rep_${UUID.randomUUID().toString().replace("-", "").take(14)}"
            val repRef = userDoc(uid).collection("loanRepayments").document(repId)
            val loanRef = userDoc(uid).collection("loans").document(loan.id)
            path = loanRef.path

            val batch = requireDb().batch()
            batch.set(
                repRef,
                mapOf(
                    "loanId" to loan.id,
                    "amount" to repaymentAmount,
                    "dateIso" to safeDate,
                    "paymentMethod" to paymentMethod.ifBlank { "Cash" }.take(60),
                    "notes" to notes.trim().take(400),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.update(
                loanRef,
                mapOf(
                    "paidAmount" to newPaid,
                    "status" to newStatus,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun logBackupEvent(label: String, kind: String, recordCount: Long, sizeBytes: Long): Result<Unit> {
        var path = "users/backups"
        return try {
            val uid = requireUserId()
            val id = "bk_${UUID.randomUUID().toString().replace("-", "").take(14)}"
            val ref = userDoc(uid).collection("backups").document(id)
            path = ref.path
            val batch = requireDb().batch()
            batch.set(
                ref,
                mapOf(
                    "label" to label.take(120),
                    "kind" to kind,
                    "recordCount" to recordCount.coerceAtLeast(0L),
                    "totalSizeBytes" to sizeBytes.coerceAtLeast(0L),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.update(
                userDoc(uid),
                mapOf(
                    "lastBackupAt" to System.currentTimeMillis(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    private suspend fun deleteDoc(collection: String, id: String): Result<Unit> {
        var path = "users/$collection/$id"
        return try {
            val uid = requireUserId()
            require(id.isNotBlank()) { "Document ID required." }
            val ref = userDoc(uid).collection(collection).document(id)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
