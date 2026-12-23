package com.example.ai

import com.example.data.model.LaunchNature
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
 * pronto para serialização JSON e consumo por provedores de IA (Firebase AI Logic, Gemini ou OpenAI).
 */
@Serializable
data class FinancialContextSnapshot(
    val currency: String = "BRL",
    val locale: String = "pt-BR",
    val selectedMonth: String,
    val privacyLevel: AiPrivacyLevel,
    val monthlyIncomeCents: Long,
    val monthlyExpenseCents: Long,
    val monthlySavingsCents: Long,
    val monthlySettledSavingsCents: Long,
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
        val monthTxs = uiState.monthTransactions
        val fixedIncome = monthTxs
            .filter { it.transaction.type == TransactionType.INCOME && it.transaction.launchNature == LaunchNature.FIXED }
            .sumOf { it.transaction.amountCents }
        val fixedExpense = monthTxs
            .filter { it.transaction.type == TransactionType.EXPENSE && it.transaction.launchNature == LaunchNature.FIXED }
            .sumOf { it.transaction.amountCents }
        val installmentExpense = monthTxs
            .filter { it.transaction.type == TransactionType.EXPENSE && it.transaction.launchNature == LaunchNature.INSTALLMENT }
            .sumOf { it.transaction.amountCents }
        val variableExpense = monthTxs
            .filter { it.transaction.type == TransactionType.EXPENSE && it.transaction.launchNature == LaunchNature.VARIABLE }
            .sumOf { it.transaction.amountCents }

        val monthExpenses = monthTxs.filter { it.transaction.type == TransactionType.EXPENSE }
        val totalMonthExpense = monthExpenses.sumOf { it.transaction.amountCents }.coerceAtLeast(1L)
        val topCategories = monthExpenses
            .groupBy { it.categoryName ?: "Sem categoria" }
            .map { (catName, items) ->
                val sum = items.sumOf { it.transaction.amountCents }
                AiCategoryBreakdown(
                    categoryName = catName,
                    totalCents = sum,
                    sharePercent = ((sum.toDouble() / totalMonthExpense.toDouble()) * 100.0).roundToInt()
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

        val trend = uiState.monthlyCashFlow.takeLast(6).map { m ->
            AiMonthlyTrendPoint(
                yearMonth = m.yearMonth.toString(),
                incomeCents = m.incomeCents,
                expenseCents = m.expenseCents,
                savingsCents = m.netCents
            )
        }

        val detailedItems = if (privacyLevel == AiPrivacyLevel.DETAILED_TRANSACTIONS) {
            monthTxs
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

        return FinancialContextSnapshot(
            selectedMonth = uiState.selectedYearMonth.toString(),
            privacyLevel = privacyLevel,
            monthlyIncomeCents = uiState.monthIncomeCents,
            monthlyExpenseCents = uiState.monthExpenseCents,
            monthlySavingsCents = uiState.monthNetCents,
            monthlySettledSavingsCents = uiState.monthSettledNetCents,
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
