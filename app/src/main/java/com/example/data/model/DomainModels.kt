package com.example.data.model

import java.time.YearMonth

data class AccountWithBalance(
    val account: AccountEntity,
    val currentBalanceCents: Long,
    val monthIncomeCents: Long = 0L,
    val monthExpenseCents: Long = 0L,
    val currentInvoiceCents: Long = 0L,
    val usedCreditCents: Long = 0L,
    val availableCreditCents: Long = 0L
)

data class CategoryWithSubcategories(
    val category: CategoryEntity,
    val subcategories: List<SubcategoryEntity>
)

data class TransactionDisplay(
    val transaction: TransactionEntity,
    val sourceAccountName: String,
    val destinationAccountName: String?,
    val categoryName: String?,
    val subcategoryName: String?,
    val categoryColorHex: Long?,
    val categoryIconKey: String?,
    val budgetName: String?,
    val tags: List<String>,
    val isCreditCard: Boolean = false,
    val sourceCardBrand: CardBrand = CardBrand.NONE,
    val isExcludedFromBudget: Boolean = false
) {
    val isVirtualProjection: Boolean get() = transaction.isVirtualProjection
}

data class ReportSummaryMetrics(
    val totalCents: Long = 0L,
    val fixedCents: Long = 0L,
    val installmentCents: Long = 0L,
    val variableCents: Long = 0L,
    val settledCents: Long = 0L,
    val pendingCents: Long = 0L
)

data class UnifiedFilterCriteria(
    val query: String = "",
    val startEpochDay: Long? = null,
    val endEpochDay: Long? = null,
    val tag: String? = null,
    val settlementFilter: SettlementFilter = SettlementFilter.ALL,
    val accountId: Long? = null,
    val categoryId: Long? = null,
    val type: TransactionType? = null,
    val launchNature: LaunchNature? = null
)

data class BudgetProgress(
    val budget: BudgetEntity,
    val spentCents: Long,
    val remainingCents: Long,
    val ratio: Float,
    val dailySuggestedCents: Long,
    val linkedCategoryName: String? = null
)

data class PiggyBankDisplay(
    val piggyBank: PiggyBankEntity,
    val accountName: String?,
    val progressRatio: Float,
    val remainingCents: Long,
    val recentEvents: List<PiggyBankEventEntity>
)

data class BillDisplay(
    val bill: BillEntity,
    val status: BillStatus,
    val categoryName: String?,
    val accountName: String?,
    val averageAmountCents: Long,
    val daysUntilDue: Long
)

data class RecurrenceDisplay(
    val recurrence: RecurrenceEntity,
    val sourceAccountName: String,
    val destinationAccountName: String?,
    val categoryName: String?,
    val isDueOrOverdue: Boolean
)

data class TagSummary(
    val tag: TagEntity,
    val transactionCount: Int,
    val totalExpenseCents: Long,
    val totalIncomeCents: Long
)

data class MonthlyCashFlow(
    val yearMonth: YearMonth,
    val incomeCents: Long,
    val expenseCents: Long
) {
    val netCents: Long get() = incomeCents - expenseCents
}

data class CategorySpend(
    val categoryId: Long?,
    val categoryName: String,
    val colorHex: Long,
    val totalCents: Long,
    val percentage: Float
)
