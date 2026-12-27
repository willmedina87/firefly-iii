package com.example.ai

import com.example.data.model.LaunchNature
import com.example.data.model.ReportRange
import com.example.data.model.TransactionType
import com.example.ui.FireflyUiState
import com.example.util.BrazilianFormatters
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlin.math.roundToInt

@Serializable
data class AiCategoryBreakdown(
    val categoryName: String,
    val totalCents: Long,
    val sharePercent: Int
)

@Serializable
data class AiBudgetStatus(
    val name: String,
    val limitCents: Long,
    val spentCents: Long,
    val usagePercent: Int
)

@Serializable
data class AiMonthlyTrendPoint(
    val yearMonth: String,
    val incomeCents: Long,
    val expenseCents: Long,
    val savingsCents: Long
)

@Serializable
data class AiTransactionItem(
    val dateBr: String,
    val description: String,
    val type: String,
    val nature: String,
    val amountCents: Long,
    val settled: Boolean,
    val category: String?,
    val account: String
)

/**
 * Snapshot estruturado e compacto do estado financeiro do usuário em BRL (centavos),
 * alimentado pelo período filtrado na aba Relatórios e excluindo cartões de terceiro.
 */
@Serializable
data class FinancialContextSnapshot(
    val currency: String = "BRL",
    val locale: String = "pt-BR",
    val selectedMonth: String,
    val periodLabel: String = "",
    val transactionCount: Int = 0,
    val privacyLevel: AiPrivacyLevel,
    val monthlyIncomeCents: Long,
    val monthlyExpenseCents: Long,
    val monthlySavingsCents: Long,
    val monthlySettledSavingsCents: Long,
    val previousMonthIncomeCents: Long = 0L,
    val previousMonthExpenseCents: Long = 0L,
    val liquidBalanceCents: Long,
    val reserveBalanceCents: Long,
    val fixedIncomeCents: Long,
    val fixedExpenseCents: Long,
    val installmentExpenseCents: Long,
    val variableExpenseCents: Long,
    val topExpenseCategories: List<AiCategoryBreakdown>,
    val budgets: List<AiBudgetStatus>,
    val cashFlowTrend: List<AiMonthlyTrendPoint>,
    val transactions: List<AiTransactionItem> = emptyList()
)

object FinancialContextBuilder {
    private val json = Json {
        prettyPrint = false
        encodeDefaults = true
        ignoreUnknownKeys = true
    }

    fun buildSnapshot(
        uiState: FireflyUiState,
        privacyLevel: AiPrivacyLevel = AiPrivacyLevel.AGGREGATED_ONLY,
        maxDetailedTransactions: Int = 80
    ): FinancialContextSnapshot {
        // Usa exatamente o período filtrado na aba Relatórios (com fallback para o mês atual se reportTransactions estiver vazio e monthTransactions tiver dados)
        val rawSource = if (uiState.reportTransactions.isNotEmpty() || uiState.monthTransactions.isEmpty()) {
            uiState.reportTransactions
        } else {
            uiState.monthTransactions
        }
        val periodTxs = rawSource.filter { !it.isExcludedFromBudget }

        val periodIncome = periodTxs
            .filter { it.transaction.type == TransactionType.INCOME }
            .sumOf { it.transaction.amountCents }
        val periodExpense = periodTxs
            .filter { it.transaction.type == TransactionType.EXPENSE }
            .sumOf { it.transaction.amountCents }
        val periodSavings = periodIncome - periodExpense

        val settledIncome = periodTxs
            .filter { it.transaction.type == TransactionType.INCOME && it.transaction.isSettled }
            .sumOf { it.transaction.amountCents }
        val settledExpense = periodTxs
            .filter { it.transaction.type == TransactionType.EXPENSE && it.transaction.isSettled }
            .sumOf { it.transaction.amountCents }
        val settledSavings = settledIncome - settledExpense

        val fixedIncome = periodTxs
            .filter { it.transaction.type == TransactionType.INCOME && it.transaction.launchNature == LaunchNature.FIXED }
            .sumOf { it.transaction.amountCents }
        val fixedExpense = periodTxs
            .filter { it.transaction.type == TransactionType.EXPENSE && it.transaction.launchNature == LaunchNature.FIXED }
            .sumOf { it.transaction.amountCents }
        val installmentExpense = periodTxs
            .filter { it.transaction.type == TransactionType.EXPENSE && it.transaction.launchNature == LaunchNature.INSTALLMENT }
            .sumOf { it.transaction.amountCents }
        val variableExpense = periodTxs
            .filter { it.transaction.type == TransactionType.EXPENSE && it.transaction.launchNature == LaunchNature.VARIABLE }
            .sumOf { it.transaction.amountCents }

        val periodExpenses = periodTxs.filter { it.transaction.type == TransactionType.EXPENSE }
        val totalPeriodExpense = periodExpenses.sumOf { it.transaction.amountCents }.coerceAtLeast(1L)
        val topCategories = periodExpenses
            .groupBy { it.categoryName ?: "Sem categoria" }
            .map { (catName, items) ->
                val sum = items.sumOf { it.transaction.amountCents }
                AiCategoryBreakdown(
                    categoryName = catName,
                    totalCents = sum,
                    sharePercent = ((sum.toDouble() / totalPeriodExpense.toDouble()) * 100.0).roundToInt()
                )
            }
            .sortedByDescending { it.totalCents }
            .take(10)

        val budgets = uiState.budgets.map { bp ->
            AiBudgetStatus(
                name = bp.budget.name,
                limitCents = bp.budget.monthlyLimitCents,
                spentCents = bp.spentCents,
                usagePercent = (bp.ratio * 100f).roundToInt()
            )
        }

        val trend = uiState.monthlyCashFlow.takeLast(12).map { m ->
            AiMonthlyTrendPoint(
                yearMonth = m.yearMonth.toString(),
                incomeCents = m.incomeCents,
                expenseCents = m.expenseCents,
                savingsCents = m.netCents
            )
        }

        val detailedItems = if (privacyLevel == AiPrivacyLevel.DETAILED_TRANSACTIONS) {
            periodTxs
                .sortedByDescending { it.transaction.amountCents }
                .take(maxDetailedTransactions)
                .map { item ->
                    val eff = if (item.isCreditCard) item.transaction.dueEpochDay else item.transaction.epochDay
                    AiTransactionItem(
                        dateBr = BrazilianFormatters.formatDateBr(eff),
                        description = item.transaction.description.take(80),
                        type = item.transaction.type.name,
                        nature = item.transaction.launchNature.name,
                        amountCents = item.transaction.amountCents,
                        settled = item.transaction.isSettled,
                        category = item.categoryName,
                        account = item.sourceAccountName
                    )
                }
        } else {
            emptyList()
        }

        val rf = uiState.reportFilter
        val monthFormatted = BrazilianFormatters.formatMonthYearBr(uiState.selectedYearMonth)
        val periodLabel = when (rf.range) {
            ReportRange.MONTH -> monthFormatted
            ReportRange.QUARTER -> "Últimos 3 meses (até $monthFormatted)"
            ReportRange.HALF_YEAR -> "Últimos 6 meses (até $monthFormatted)"
            ReportRange.YEAR -> "Últimos 12 meses (até $monthFormatted)"
            ReportRange.CUSTOM -> {
                val startStr = rf.customStartEpochDay?.let { BrazilianFormatters.formatDateBr(it) } ?: "?"
                val endStr = rf.customEndEpochDay?.let { BrazilianFormatters.formatDateBr(it) } ?: "?"
                "Período de $startStr a $endStr"
            }
        }

        return FinancialContextSnapshot(
            selectedMonth = uiState.selectedYearMonth.toString(),
            periodLabel = periodLabel,
            transactionCount = periodTxs.size,
            privacyLevel = privacyLevel,
            monthlyIncomeCents = if (periodTxs.isEmpty() && uiState.monthIncomeCents > 0L) uiState.monthIncomeCents else periodIncome,
            monthlyExpenseCents = if (periodTxs.isEmpty() && uiState.monthExpenseCents > 0L) uiState.monthExpenseCents else periodExpense,
            monthlySavingsCents = if (periodTxs.isEmpty() && (uiState.monthIncomeCents > 0L || uiState.monthExpenseCents > 0L)) uiState.monthNetCents else periodSavings,
            monthlySettledSavingsCents = if (periodTxs.isEmpty()) uiState.monthSettledNetCents else settledSavings,
            previousMonthIncomeCents = uiState.previousMonthIncomeCents,
            previousMonthExpenseCents = uiState.previousMonthExpenseCents,
            liquidBalanceCents = uiState.liquidBalanceCents,
            reserveBalanceCents = uiState.reserveBalanceCents,
            fixedIncomeCents = fixedIncome,
            fixedExpenseCents = fixedExpense,
            installmentExpenseCents = installmentExpense,
            variableExpenseCents = variableExpense,
            topExpenseCategories = topCategories,
            budgets = budgets,
            cashFlowTrend = trend,
            transactions = detailedItems
        )
    }

    fun toJson(snapshot: FinancialContextSnapshot): String = json.encodeToString(snapshot)
}
