package com.example.model

/**
 * Pure Kotlin accounting & date utilities used across the UI, reports, exports, and unit tests.
 *
 * Accounting Rules:
 * - Available Spending Balance = openingBalance + totalIncome - totalExpense - savingsDeposited + savingsWithdrawn
 * - Moving money to/from savings NEVER counts as income or expense.
 * - Creating a loan NEVER counts as income or expense.
 */
data class DashboardSummary(
    val openingBalance: Double = 0.0,
    val totalIncome: Double = 0.0,
    val totalExpense: Double = 0.0,
    val savingsDeposited: Double = 0.0,
    val savingsWithdrawn: Double = 0.0,
    val totalSavings: Double = 0.0,
    val availableBalance: Double = 0.0,
    val totalLent: Double = 0.0,
    val totalBorrowed: Double = 0.0,
    val totalReceivedBack: Double = 0.0,
    val totalRepaidByMe: Double = 0.0,
    val outstandingReceivables: Double = 0.0,
    val outstandingPayables: Double = 0.0,
    val overdueReceivables: Double = 0.0,
    val overduePayables: Double = 0.0,
    val monthlyIncome: Double = 0.0,
    val monthlyExpense: Double = 0.0,
    val yearlyIncome: Double = 0.0,
    val yearlyExpense: Double = 0.0,
)

object AccountingEngine {

    fun computeSummary(
        openingBalance: Double,
        transactions: List<LedgerTransaction>,
        savingsEntries: List<SavingsEntry>,
        loans: List<LoanRecord>,
        currentYear: Int,
        currentMonth: Int,
        todayIso: String,
    ): DashboardSummary {
        val monthPrefix = "%04d-%02d".format(currentYear, currentMonth)
        val yearPrefix = "%04d-".format(currentYear)

        var totalIncome = 0.0
        var totalExpense = 0.0
        var monthlyIncome = 0.0
        var monthlyExpense = 0.0
        var yearlyIncome = 0.0
        var yearlyExpense = 0.0

        for (tx in transactions) {
            if (tx.kind == "INCOME") {
                totalIncome += tx.amount
                if (tx.dateIso.startsWith(yearPrefix)) yearlyIncome += tx.amount
                if (tx.dateIso.startsWith(monthPrefix)) monthlyIncome += tx.amount
            } else {
                totalExpense += tx.amount
                if (tx.dateIso.startsWith(yearPrefix)) yearlyExpense += tx.amount
                if (tx.dateIso.startsWith(monthPrefix)) monthlyExpense += tx.amount
            }
        }

        var deposited = 0.0
        var withdrawn = 0.0
        for (entry in savingsEntries) {
            if (entry.direction == "DEPOSIT") deposited += entry.amount
            else withdrawn += entry.amount
        }
        val totalSavings = (deposited - withdrawn).coerceAtLeast(0.0)
        val available = openingBalance + totalIncome - totalExpense - deposited + withdrawn

        var totalLent = 0.0
        var totalBorrowed = 0.0
        var totalReceivedBack = 0.0
        var totalRepaidByMe = 0.0
        var overdueReceivables = 0.0
        var overduePayables = 0.0

        for (loan in loans) {
            val rem = loan.remaining
            val isOverdue = rem > 0.0 && loan.dueDateIso.isNotBlank() && loan.dueDateIso < todayIso
            if (loan.direction == "LENT") {
                totalLent += loan.amount
                totalReceivedBack += loan.paidAmount
                if (isOverdue) overdueReceivables += rem
            } else {
                totalBorrowed += loan.amount
                totalRepaidByMe += loan.paidAmount
                if (isOverdue) overduePayables += rem
            }
        }

        return DashboardSummary(
            openingBalance = openingBalance,
            totalIncome = totalIncome,
            totalExpense = totalExpense,
            savingsDeposited = deposited,
            savingsWithdrawn = withdrawn,
            totalSavings = totalSavings,
            availableBalance = available,
            totalLent = totalLent,
            totalBorrowed = totalBorrowed,
            totalReceivedBack = totalReceivedBack,
            totalRepaidByMe = totalRepaidByMe,
            outstandingReceivables = (totalLent - totalReceivedBack).coerceAtLeast(0.0),
            outstandingPayables = (totalBorrowed - totalRepaidByMe).coerceAtLeast(0.0),
            overdueReceivables = overdueReceivables,
            overduePayables = overduePayables,
            monthlyIncome = monthlyIncome,
            monthlyExpense = monthlyExpense,
            yearlyIncome = yearlyIncome,
            yearlyExpense = yearlyExpense,
        )
    }

    fun savedForGoal(goalId: String, entries: List<SavingsEntry>): Double {
        var total = 0.0
        for (e in entries) {
            if (e.goalId == goalId) {
                total += if (e.direction == "DEPOSIT") e.amount else -e.amount
            }
        }
        return total.coerceAtLeast(0.0)
    }

    fun loanStatusFor(amount: Double, paidAmount: Double): String = when {
        paidAmount >= amount - 0.009 -> "PAID"
        paidAmount > 0.0 -> "PARTIAL"
        else -> "PENDING"
    }

    fun filterTransactions(
        transactions: List<LedgerTransaction>,
        filter: LedgerFilter,
        groupsById: Map<String, LedgerGroup>,
        categoriesById: Map<String, LedgerCategory>,
        membersById: Map<String, FamilyMember>,
    ): List<LedgerTransaction> {
        val q = filter.searchQuery.trim().lowercase()
        val yearPrefix = filter.year?.let { "%04d-".format(it) }
        val yearMonthPrefix = if (filter.year != null && filter.month != null) {
            "%04d-%02d".format(filter.year, filter.month)
        } else null

        return transactions.filter { tx ->
            if (filter.kind.isNotBlank() && tx.kind != filter.kind) return@filter false
            if (yearMonthPrefix != null && !tx.dateIso.startsWith(yearMonthPrefix)) return@filter false
            else if (yearPrefix != null && !tx.dateIso.startsWith(yearPrefix)) return@filter false
            if (filter.month != null && filter.year == null) {
                val txMonth = tx.dateIso.split("-").getOrNull(1)?.toIntOrNull()
                if (txMonth != filter.month) return@filter false
            }
            if (filter.fromDateIso.isNotBlank() && tx.dateIso < filter.fromDateIso) return@filter false
            if (filter.toDateIso.isNotBlank() && tx.dateIso > filter.toDateIso) return@filter false
            if (filter.groupId.isNotBlank() && tx.groupId != filter.groupId) return@filter false
            if (filter.categoryId.isNotBlank() && tx.categoryId != filter.categoryId) return@filter false
            if (filter.memberId.isNotBlank() && tx.memberId != filter.memberId) return@filter false
            if (filter.paymentMethod.isNotBlank() && tx.paymentMethod != filter.paymentMethod) return@filter false
            if (filter.minAmount != null && tx.amount < filter.minAmount) return@filter false
            if (filter.maxAmount != null && tx.amount > filter.maxAmount) return@filter false
            if (q.isNotBlank()) {
                val g = groupsById[tx.groupId]
                val c = categoriesById[tx.categoryId]
                val m = membersById[tx.memberId]
                val hay = listOf(
                    tx.description,
                    tx.notes,
                    tx.paymentMethod,
                    tx.dateIso,
                    formatDateDisplay(tx.dateIso),
                    tx.amount.toString(),
                    tx.kind,
                    g?.name.orEmpty(),
                    g?.nameHi.orEmpty(),
                    g?.nameUr.orEmpty(),
                    c?.name.orEmpty(),
                    c?.nameHi.orEmpty(),
                    c?.nameUr.orEmpty(),
                    m?.name.orEmpty(),
                ).joinToString(" ").lowercase()
                if (!hay.contains(q)) return@filter false
            }
            true
        }.sortedByDescending { it.dateIso }
    }

    /** Formats ISO YYYY-MM-DD to required DD-MM-YYYY display format. */
    fun formatDateDisplay(iso: String): String {
        val parts = iso.split("-")
        if (parts.size != 3) return iso
        return "${parts[2]}-${parts[1]}-${parts[0]}"
    }

    /** Parses DD-MM-YYYY, DD/MM/YYYY, YYYY-MM-DD, YYYY/MM/DD to ISO YYYY-MM-DD. Returns null if uncertain. */
    fun parseFlexibleDateToIso(raw: String): String? {
        val cleaned = raw.trim().replace("/", "-").replace(".", "-")
        val isoRegex = Regex("""^(\d{4})-(\d{1,2})-(\d{1,2})$""")
        val dmyRegex = Regex("""^(\d{1,2})-(\d{1,2})-(\d{4})$""")
        isoRegex.matchEntire(cleaned)?.let { m ->
            val y = m.groupValues[1].toIntOrNull() ?: return null
            val mo = m.groupValues[2].toIntOrNull() ?: return null
            val d = m.groupValues[3].toIntOrNull() ?: return null
            if (y in 1990..2100 && mo in 1..12 && d in 1..31) {
                return "%04d-%02d-%02d".format(y, mo, d)
            }
        }
        dmyRegex.matchEntire(cleaned)?.let { m ->
            val d = m.groupValues[1].toIntOrNull() ?: return null
            val mo = m.groupValues[2].toIntOrNull() ?: return null
            val y = m.groupValues[3].toIntOrNull() ?: return null
            if (y in 1990..2100 && mo in 1..12 && d in 1..31) {
                return "%04d-%02d-%02d".format(y, mo, d)
            }
        }
        return null
    }

    fun formatMoney(amount: Double, symbol: String = "₹"): String {
        val negative = amount < 0
        val absVal = kotlin.math.abs(amount)
        val hasDecimals = kotlin.math.abs(absVal - kotlin.math.floor(absVal)) >= 0.005
        val rounded = if (hasDecimals) "%.2f".format(absVal) else "%.0f".format(absVal)
        val parts = rounded.split(".")
        val intPart = formatIndianNumber(parts[0])
        val result = if (parts.size == 2) "$symbol$intPart.${parts[1]}" else "$symbol$intPart"
        return if (negative) "-$result" else result
    }

    private fun formatIndianNumber(digits: String): String {
        if (digits.length <= 3) return digits
        val lastThree = digits.takeLast(3)
        val rest = digits.dropLast(3)
        val grouped = rest.reversed().chunked(2).joinToString(",").reversed()
        return "$grouped,$lastThree"
    }

    fun todayIso(): String {
        val cal = java.util.Calendar.getInstance()
        return "%04d-%02d-%02d".format(
            cal.get(java.util.Calendar.YEAR),
            cal.get(java.util.Calendar.MONTH) + 1,
            cal.get(java.util.Calendar.DAY_OF_MONTH),
        )
    }

    fun currentYear(): Int = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR)
    fun currentMonth(): Int = java.util.Calendar.getInstance().get(java.util.Calendar.MONTH) + 1

    fun isDuplicate(
        dateIso: String,
        amount: Double,
        description: String,
        kind: String,
        existing: List<LedgerTransaction>,
    ): Boolean {
        val normDesc = description.trim().lowercase()
        return existing.any {
            it.dateIso == dateIso &&
                it.kind == kind &&
                kotlin.math.abs(it.amount - amount) < 0.01 &&
                it.description.trim().lowercase() == normDesc
        }
    }

    fun monthName(month: Int, lang: String): String {
        val en = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
        val hi = listOf("जनवरी", "फ़रवरी", "मार्च", "अप्रैल", "मई", "जून", "जुलाई", "अगस्त", "सितंबर", "अक्टूबर", "नवंबर", "दिसंबर")
        val ur = listOf("جنوری", "فروری", "مارچ", "اپریل", "مئی", "جون", "جولائی", "اگست", "ستمبر", "اکتوبر", "نومبر", "دسمبر")
        val idx = (month - 1).coerceIn(0, 11)
        return when (lang) {
            "hi", "mr", "ne", "mai", "bho" -> hi[idx]
            "ur", "ar" -> ur[idx]
            else -> en[idx]
        }
    }
}
