package com.example

import com.example.model.AccountingEngine
import com.example.model.LedgerFilter
import com.example.model.LedgerGroup
import com.example.model.LedgerCategory
import com.example.model.LedgerTransaction
import com.example.model.LoanRecord
import com.example.model.SavingsEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AccountingEngineTest {

    @Test
    fun savingsAndLoansDoNotDistortIncomeOrExpense() {
        val txs = listOf(
            LedgerTransaction(id = "1", kind = "INCOME", groupId = "inc_salary", categoryId = "cat_sal", amount = 50000.0, dateIso = "2026-12-01"),
            LedgerTransaction(id = "2", kind = "EXPENSE", groupId = "grp_home", categoryId = "cat_home_grocery", amount = 12000.0, dateIso = "2026-12-05"),
        )
        val savings = listOf(
            SavingsEntry(id = "s1", goalId = "goal_emergency", direction = "DEPOSIT", amount = 10000.0, dateIso = "2026-12-10"),
            SavingsEntry(id = "s2", goalId = "goal_emergency", direction = "WITHDRAW", amount = 2000.0, dateIso = "2026-12-15"),
        )
        val loans = listOf(
            LoanRecord(id = "l1", direction = "LENT", personName = "A", amount = 5000.0, paidAmount = 2000.0, dateIso = "2026-11-01", dueDateIso = "2026-12-01", status = "PARTIAL"),
            LoanRecord(id = "l2", direction = "BORROWED", personName = "B", amount = 8000.0, paidAmount = 3000.0, dateIso = "2026-12-01", dueDateIso = "2027-01-01", status = "PARTIAL"),
        )

        val summary = AccountingEngine.computeSummary(
            openingBalance = 5000.0,
            transactions = txs,
            savingsEntries = savings,
            loans = loans,
            currentYear = 2026,
            currentMonth = 12,
            todayIso = "2026-12-24",
        )

        assertEquals(50000.0, summary.totalIncome, 0.001)
        assertEquals(12000.0, summary.totalExpense, 0.001)
        assertEquals(8000.0, summary.totalSavings, 0.001)
        // 5000 opening + 50000 inc - 12000 exp - 10000 deposit + 2000 withdraw = 35000
        assertEquals(35000.0, summary.availableBalance, 0.001)
        assertEquals(3000.0, summary.outstandingReceivables, 0.001)
        assertEquals(3000.0, summary.overdueReceivables, 0.001)
        assertEquals(5000.0, summary.outstandingPayables, 0.001)
        assertEquals(0.0, summary.overduePayables, 0.001)
    }

    @Test
    fun loanStatusAndFormattingWorkCorrectly() {
        assertEquals("PENDING", AccountingEngine.loanStatusFor(1000.0, 0.0))
        assertEquals("PARTIAL", AccountingEngine.loanStatusFor(1000.0, 400.0))
        assertEquals("PAID", AccountingEngine.loanStatusFor(1000.0, 1000.0))
        assertEquals("₹1,25,000", AccountingEngine.formatMoney(125000.0, "₹"))
        assertEquals("24-12-2026", AccountingEngine.formatDateDisplay("2026-12-24"))
        assertEquals("2026-12-24", AccountingEngine.parseFlexibleDateToIso("24-12-2026"))
        assertEquals("2026-04-05", AccountingEngine.parseFlexibleDateToIso("5/4/2026"))
    }

    @Test
    fun filterAndDuplicateDetectionWork() {
        val txs = listOf(
            LedgerTransaction(id = "1", kind = "EXPENSE", groupId = "grp_brothers", categoryId = "cat_bro_cash", amount = 2000.0, dateIso = "2026-03-10", description = "Cash to brother"),
            LedgerTransaction(id = "2", kind = "EXPENSE", groupId = "grp_home", categoryId = "cat_home_milk", amount = 100.0, dateIso = "2025-03-10", description = "Milk"),
        )
        val filtered = AccountingEngine.filterTransactions(
            txs,
            LedgerFilter(year = 2026, groupId = "grp_brothers"),
            mapOf("grp_brothers" to LedgerGroup(id = "grp_brothers", name = "Brothers")),
            mapOf("cat_bro_cash" to LedgerCategory(id = "cat_bro_cash", name = "Cash")),
            emptyMap(),
        )
        assertEquals(1, filtered.size)
        assertEquals("1", filtered[0].id)
        assertTrue(AccountingEngine.isDuplicate("2026-03-10", 2000.0, "Cash to brother", "EXPENSE", txs))
        assertFalse(AccountingEngine.isDuplicate("2026-03-11", 2000.0, "Cash to brother", "EXPENSE", txs))
    }
}
