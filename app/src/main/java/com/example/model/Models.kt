package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val displayName: String = "",
    val appName: String = "My Family Hisab",
    val currencyCode: String = "INR",
    val currencySymbol: String = "₹",
    val languageCode: String = "hi",
    val themeMode: String = "SYSTEM",
    val country: String = "India",
    val openingBalance: Double = 0.0,
    val ownerEmail: String = "",
    val reminderTemplate: String = "",
    val autoLockSeconds: Long = 120L,
    val biometricEnabled: Boolean = false,
    val lockOnStart: Boolean = false,
    val lastBackupAt: Long = 0L,
    val seededDefaults: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class LedgerGroup(
    @DocumentId val id: String = "",
    val name: String = "",
    val kind: String = "EXPENSE", // INCOME | EXPENSE
    val nameHi: String = "",
    val nameUr: String = "",
    val iconKey: String = "folder",
    val colorHex: String = "#0A6B4C",
    val sortOrder: Long = 0L,
    val builtIn: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun localizedName(lang: String): String = when (lang) {
        "hi", "mr", "ne", "mai", "bho" -> nameHi.ifBlank { name }
        "ur", "ar" -> nameUr.ifBlank { name }
        else -> name
    }
}

@Keep
@IgnoreExtraProperties
data class LedgerCategory(
    @DocumentId val id: String = "",
    val groupId: String = "",
    val kind: String = "EXPENSE",
    val name: String = "",
    val nameHi: String = "",
    val nameUr: String = "",
    val iconKey: String = "label",
    val colorHex: String = "#0A6B4C",
    val sortOrder: Long = 0L,
    val builtIn: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun localizedName(lang: String): String = when (lang) {
        "hi", "mr", "ne", "mai", "bho" -> nameHi.ifBlank { name }
        "ur", "ar" -> nameUr.ifBlank { name }
        else -> name
    }
}

@Keep
@IgnoreExtraProperties
data class FamilyMember(
    @DocumentId val id: String = "",
    val name: String = "",
    val relation: String = "",
    val role: String = "MEMBER", // OWNER | MEMBER | VIEWER
    val phone: String = "",
    val email: String = "",
    val canAddTransactions: Boolean = true,
    val canEditTransactions: Boolean = false,
    val canViewReports: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class PaymentMethodItem(
    @DocumentId val id: String = "",
    val name: String = "",
    val builtIn: Boolean = false,
    val sortOrder: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class LedgerTransaction(
    @DocumentId val id: String = "",
    val kind: String = "EXPENSE", // INCOME | EXPENSE
    val groupId: String = "",
    val categoryId: String = "",
    val memberId: String = "",
    val amount: Double = 0.0,
    val dateIso: String = "", // YYYY-MM-DD
    val description: String = "",
    val paymentMethod: String = "Cash",
    val notes: String = "",
    val attachmentUri: String = "",
    val imported: Boolean = false,
    val importSource: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class SavingsGoal(
    @DocumentId val id: String = "",
    val name: String = "",
    val targetAmount: Double = 0.0,
    val targetDateIso: String = "",
    val notes: String = "",
    val colorHex: String = "#0C7489",
    val builtIn: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class SavingsEntry(
    @DocumentId val id: String = "",
    val goalId: String = "",
    val direction: String = "DEPOSIT", // DEPOSIT | WITHDRAW
    val amount: Double = 0.0,
    val dateIso: String = "",
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class LoanRecord(
    @DocumentId val id: String = "",
    val direction: String = "LENT", // LENT | BORROWED
    val personName: String = "",
    val phone: String = "",
    val amount: Double = 0.0,
    val paidAmount: Double = 0.0,
    val dateIso: String = "",
    val dueDateIso: String = "",
    val reminderDateIso: String = "",
    val description: String = "",
    val notes: String = "",
    val status: String = "PENDING", // PENDING | PARTIAL | PAID
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val remaining: Double get() = (amount - paidAmount).coerceAtLeast(0.0)
}

@Keep
@IgnoreExtraProperties
data class LoanRepayment(
    @DocumentId val id: String = "",
    val loanId: String = "",
    val amount: Double = 0.0,
    val dateIso: String = "",
    val paymentMethod: String = "Cash",
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class BackupLog(
    @DocumentId val id: String = "",
    val label: String = "",
    val kind: String = "CLOUD_SYNC",
    val recordCount: Long = 0L,
    val totalSizeBytes: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

data class ImportedDraftRow(
    val tempId: String,
    val dateIso: String,
    val description: String,
    val amount: Double,
    val kind: String, // INCOME | EXPENSE
    val groupId: String,
    val categoryId: String,
    val paymentMethod: String,
    val needsReview: Boolean,
    val reviewReason: String = "",
    val duplicate: Boolean = false,
    val selected: Boolean = true,
)

data class LedgerFilter(
    val year: Int? = null,
    val month: Int? = null, // 1..12
    val fromDateIso: String = "",
    val toDateIso: String = "",
    val groupId: String = "",
    val categoryId: String = "",
    val memberId: String = "",
    val paymentMethod: String = "",
    val searchQuery: String = "",
    val minAmount: Double? = null,
    val maxAmount: Double? = null,
    val kind: String = "", // "" | INCOME | EXPENSE
)
