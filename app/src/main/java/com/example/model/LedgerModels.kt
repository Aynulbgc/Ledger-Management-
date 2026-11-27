package com.example.model

enum class LedgerType(val label: String) {
    PAYABLE("Payable"),
    RECEIVABLE("Receivable");

    companion object {
        fun fromString(value: String): LedgerType {
            return entries.firstOrNull { it.label.equals(value.trim(), ignoreCase = true) }
                ?: PAYABLE
        }
    }
}

enum class LedgerAccount(val label: String, val type: LedgerType) {
    ACCOUNT_PAYABLES("Account Payables", LedgerType.PAYABLE),
    ACCOUNT_RECEIVABLES("Account Receivables", LedgerType.RECEIVABLE),
    OTHER_RECEIVABLES("Other Receivables", LedgerType.RECEIVABLE),
    CASH_IN_HAND("Cash in hand", LedgerType.RECEIVABLE),
    CASH_AT_BANK("Cash at Bank", LedgerType.RECEIVABLE);

    companion object {
        fun forType(type: LedgerType): List<LedgerAccount> =
            entries.filter { it.type == type }

        fun fromString(value: String, fallbackType: LedgerType): LedgerAccount {
            val normalized = value.trim()
            return entries.firstOrNull { it.label.equals(normalized, ignoreCase = true) }
                ?: forType(fallbackType).first()
        }
    }
}

enum class LedgerStatus(val label: String) {
    ACTIVE("Active"),
    SETTLED("Settled");

    companion object {
        fun fromString(value: String): LedgerStatus {
            return if (value.trim().equals("Settled", ignoreCase = true)) SETTLED else ACTIVE
        }
    }
}

enum class CategoryFilter(val label: String, val account: LedgerAccount? = null) {
    ALL("All", null),
    ACCOUNT_PAYABLES("Account Payables", LedgerAccount.ACCOUNT_PAYABLES),
    ACCOUNT_RECEIVABLES("Account Receivables", LedgerAccount.ACCOUNT_RECEIVABLES),
    OTHER_RECEIVABLES("Other Receivables", LedgerAccount.OTHER_RECEIVABLES),
    CASH_IN_HAND("Cash in hand", LedgerAccount.CASH_IN_HAND),
    CASH_AT_BANK("Cash at Bank", LedgerAccount.CASH_AT_BANK),
}

data class LedgerRecord(
    val rowIndex: Int,
    val date: String,
    val age: Int,
    val customerCode: String,
    val customerName: String,
    val type: LedgerType,
    val account: LedgerAccount,
    val payableAmount: Double,
    val status: LedgerStatus,
)

data class LedgerSummary(
    val accountReceivables: Double = 0.0,
    val otherReceivables: Double = 0.0,
    val cashInHand: Double = 0.0,
    val cashAtBank: Double = 0.0,
    val accountPayables: Double = 0.0,
    val activeCount: Int = 0,
    val settledCount: Int = 0,
) {
    val totalReceivablesAndCash: Double
        get() = accountReceivables + otherReceivables + cashInHand + cashAtBank

    val netBalance: Double
        get() = totalReceivablesAndCash - accountPayables

    companion object {
        fun fromRecords(records: List<LedgerRecord>): LedgerSummary {
            var accountReceivables = 0.0
            var otherReceivables = 0.0
            var cashInHand = 0.0
            var cashAtBank = 0.0
            var accountPayables = 0.0
            var activeCount = 0
            var settledCount = 0

            for (record in records) {
                if (record.status == LedgerStatus.ACTIVE) {
                    activeCount++
                    when (record.account) {
                        LedgerAccount.ACCOUNT_RECEIVABLES -> accountReceivables += record.payableAmount
                        LedgerAccount.OTHER_RECEIVABLES -> otherReceivables += record.payableAmount
                        LedgerAccount.CASH_IN_HAND -> cashInHand += record.payableAmount
                        LedgerAccount.CASH_AT_BANK -> cashAtBank += record.payableAmount
                        LedgerAccount.ACCOUNT_PAYABLES -> accountPayables += record.payableAmount
                    }
                } else {
                    settledCount++
                }
            }

            return LedgerSummary(
                accountReceivables = accountReceivables,
                otherReceivables = otherReceivables,
                cashInHand = cashInHand,
                cashAtBank = cashAtBank,
                accountPayables = accountPayables,
                activeCount = activeCount,
                settledCount = settledCount,
            )
        }
    }
}
