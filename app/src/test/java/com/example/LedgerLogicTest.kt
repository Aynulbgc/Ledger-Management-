package com.example

import com.example.model.LedgerAccount
import com.example.model.LedgerRecord
import com.example.model.LedgerStatus
import com.example.model.LedgerSummary
import com.example.model.LedgerType
import com.example.util.Formatters
import org.junit.Assert.assertEquals
import org.junit.Test

class LedgerLogicTest {

    @Test
    fun formatBdt_formatsWithThousandSeparatorsAndSymbol() {
        assertEquals("৳ 45,000.00", Formatters.formatBdt(45000.0))
        assertEquals("-৳ 12,500.50", Formatters.formatBdt(-12500.5))
        assertEquals("৳ 0.00", Formatters.formatBdt(0.0))
    }

    @Test
    fun summary_calculatesActiveBalancesAndIgnoresSettled() {
        val records = listOf(
            LedgerRecord(2, "2026-11-01", 19, "C01", "Alpha", LedgerType.RECEIVABLE, LedgerAccount.ACCOUNT_RECEIVABLES, 25000.0, LedgerStatus.ACTIVE),
            LedgerRecord(3, "2026-11-05", 15, "C02", "Beta", LedgerType.RECEIVABLE, LedgerAccount.OTHER_RECEIVABLES, 5000.0, LedgerStatus.ACTIVE),
            LedgerRecord(4, "2026-11-10", 10, "C03", "Vault", LedgerType.RECEIVABLE, LedgerAccount.CASH_IN_HAND, 10000.0, LedgerStatus.ACTIVE),
            LedgerRecord(5, "2026-11-12", 8, "C04", "Bank", LedgerType.RECEIVABLE, LedgerAccount.CASH_AT_BANK, 15000.0, LedgerStatus.ACTIVE),
            LedgerRecord(6, "2026-10-01", 50, "V01", "Supplier", LedgerType.PAYABLE, LedgerAccount.ACCOUNT_PAYABLES, 20000.0, LedgerStatus.ACTIVE),
            LedgerRecord(7, "2026-09-01", 80, "V02", "Old Supplier", LedgerType.PAYABLE, LedgerAccount.ACCOUNT_PAYABLES, 99999.0, LedgerStatus.SETTLED),
        )

        val summary = LedgerSummary.fromRecords(records)

        assertEquals(25000.0, summary.accountReceivables, 0.001)
        assertEquals(5000.0, summary.otherReceivables, 0.001)
        assertEquals(10000.0, summary.cashInHand, 0.001)
        assertEquals(15000.0, summary.cashAtBank, 0.001)
        assertEquals(55000.0, summary.totalReceivablesAndCash, 0.001)
        assertEquals(20000.0, summary.accountPayables, 0.001)
        assertEquals(35000.0, summary.netBalance, 0.001)
        assertEquals(5, summary.activeCount)
        assertEquals(1, summary.settledCount)
    }

    @Test
    fun accounts_areFilteredByLedgerType() {
        assertEquals(
            listOf(LedgerAccount.ACCOUNT_PAYABLES),
            LedgerAccount.forType(LedgerType.PAYABLE),
        )
        assertEquals(
            listOf(
                LedgerAccount.ACCOUNT_RECEIVABLES,
                LedgerAccount.OTHER_RECEIVABLES,
                LedgerAccount.CASH_IN_HAND,
                LedgerAccount.CASH_AT_BANK,
            ),
            LedgerAccount.forType(LedgerType.RECEIVABLE),
        )
    }

    @Test
    fun csvParser_parsesQuotedAmountsAndColumns() {
        val csv = """
            "Date","Age","Customer Code","Customer Name","Type","Account","Payable Amount","Status"
            "2026-11-01","19","C-101","Acme Traders","Receivable","Account Receivables","৳ 45,000.00","Active"
            "2026-10-15","36","V-202","Delta Supply, Ltd","Payable","Account Payables","12,500","Active"
            "2026-09-01","80","C-103","Closed Party","Receivable","Cash at Bank","5000","Settled"
        """.trimIndent()

        val parsed = com.example.util.CsvParser.parseLedgerCsv(csv)
        assertEquals(3, parsed.size)

        val summary = LedgerSummary.fromRecords(parsed)
        assertEquals(45000.0, summary.accountReceivables, 0.001)
        assertEquals(12500.0, summary.accountPayables, 0.001)
        assertEquals(32500.0, summary.netBalance, 0.001)
        assertEquals(2, summary.activeCount)
        assertEquals(1, summary.settledCount)
    }
}
