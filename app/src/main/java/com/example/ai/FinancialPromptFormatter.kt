package com.example.ai

import com.example.util.BrazilianFormatters
import kotlin.math.roundToInt

/**
 * Formata o snapshot financeiro em um prompt claro e estruturado em Português do Brasil (R$),
 * pronto para compartilhar/copiar em qualquer app de IA (ChatGPT, Gemini, Claude, DeepSeek, etc.)
 * ou enviar diretamente para APIs de LLM.
 */
object FinancialPromptFormatter {

    fun buildPrompt(
        snapshot: FinancialContextSnapshot,
        capability: AiCapability,
        customQuestion: String = ""
    ): String {
        val sb = StringBuilder()
        sb.appendLine("Atue como um consultor financeiro pessoal brasileiro, objetivo e prático. Responda sempre em Português do Brasil (R$).")
        sb.appendLine()

        val taskInstruction = when (capability) {
            AiCapability.MONTHLY_HEALTH_CHECK ->
                "Faça um diagnóstico completo da minha saúde financeira no período abaixo: avalie taxa de poupança, peso de despesas fixas e parceladas, pontos fortes, alertas e 3 ações práticas prioritárias."
            AiCapability.ANOMALY_DETECTION ->
                "Identifique gastos fora do padrão, categorias com concentração excessiva, aumentos relevantes em relação ao histórico e possíveis vazamentos no meu orçamento."
            AiCapability.CASHFLOW_FORECAST ->
                "Analise a tendência do meu fluxo de caixa com base no histórico mensal, avalie meu saldo líquido frente aos compromissos fixos/parcelados e projete cenários para os próximos meses."
            AiCapability.SAVINGS_SUGGESTIONS ->
                "Sugira formas realistas e quantificadas em R$ de economizar no próximo mês, priorizando onde há maior margem de corte sem sacrificar itens essenciais."
            AiCapability.FREEFORM_QA -> {
                val q = customQuestion.trim()
                if (q.isNotBlank()) "Responda à minha pergunta abaixo usando os meus dados financeiros reais:\n\"$q\""
                else "Analise meus dados financeiros abaixo e destaque os principais insights e recomendações."
            }
        }

        sb.appendLine("## Objetivo da análise")
        sb.appendLine(taskInstruction)
        sb.appendLine()

        val periodTitle = snapshot.periodLabel.ifBlank { snapshot.selectedMonth }
        sb.appendLine("## Resumo financeiro ($periodTitle)")
        sb.appendLine("- Lançamentos analisados: ${snapshot.transactionCount} (cartões de terceiro excluídos)")
        sb.appendLine("- Receitas: ${brl(snapshot.monthlyIncomeCents)}")
        sb.appendLine("- Despesas: ${brl(snapshot.monthlyExpenseCents)}")
        sb.appendLine("- Economia líquida: ${brl(snapshot.monthlySavingsCents)}")
        if (snapshot.monthlyIncomeCents > 0L) {
            val rate = ((snapshot.monthlySavingsCents.toDouble() / snapshot.monthlyIncomeCents.toDouble()) * 100.0).roundToInt()
            sb.appendLine("- Taxa de poupança: $rate%")
        }
        sb.appendLine("- Saldo efetivado no período: ${brl(snapshot.monthlySettledSavingsCents)}")
        sb.appendLine("- Saldo disponível (conta corrente/carteira): ${brl(snapshot.liquidBalanceCents)}")
        if (snapshot.reserveBalanceCents != 0L) {
            sb.appendLine("- Reservas / investimentos: ${brl(snapshot.reserveBalanceCents)}")
        }
        if (snapshot.previousMonthExpenseCents > 0L) {
            sb.appendLine("- Mês anterior (referência): Receitas ${brl(snapshot.previousMonthIncomeCents)} | Despesas ${brl(snapshot.previousMonthExpenseCents)}")
        }

        sb.appendLine()
        sb.appendLine("## Composição das despesas")
        sb.appendLine("- Fixas: ${brl(snapshot.fixedExpenseCents)}")
        sb.appendLine("- Parceladas: ${brl(snapshot.installmentExpenseCents)}")
        sb.appendLine("- Variáveis / avulsas: ${brl(snapshot.variableExpenseCents)}")
        if (snapshot.fixedIncomeCents > 0L) {
            sb.appendLine("- Receitas fixas: ${brl(snapshot.fixedIncomeCents)}")
        }

        if (snapshot.topExpenseCategories.isNotEmpty()) {
            sb.appendLine()
            sb.appendLine("## Principais categorias de despesa")
            snapshot.topExpenseCategories.forEach { cat ->
                sb.appendLine("- ${cat.categoryName}: ${brl(cat.totalCents)} (${cat.sharePercent}%)")
            }
        }

        if (snapshot.budgets.isNotEmpty()) {
            sb.appendLine()
            sb.appendLine("## Orçamentos mensais")
            snapshot.budgets.forEach { b ->
                sb.appendLine("- ${b.name}: ${brl(b.spentCents)} de ${brl(b.limitCents)} (${b.usagePercent}%)")
            }
        }

        if (snapshot.cashFlowTrend.isNotEmpty()) {
            sb.appendLine()
            sb.appendLine("## Evolução mensal")
            snapshot.cashFlowTrend.forEach { pt ->
                sb.appendLine("- ${pt.yearMonth}: Receitas ${brl(pt.incomeCents)} | Despesas ${brl(pt.expenseCents)} | Saldo ${brl(pt.savingsCents)}")
            }
        }

        if (snapshot.privacyLevel == AiPrivacyLevel.DETAILED_TRANSACTIONS && snapshot.transactions.isNotEmpty()) {
            sb.appendLine()
            sb.appendLine("## Principais lançamentos do período (${snapshot.transactions.size} itens)")
            snapshot.transactions.forEach { tx ->
                val typeLabel = when (tx.type) {
                    "INCOME" -> "Receita"
                    "EXPENSE" -> "Despesa"
                    else -> "Transf."
                }
                val natureLabel = when (tx.nature) {
                    "FIXED" -> "Fixa"
                    "INSTALLMENT" -> "Parcelada"
                    else -> "Avulsa"
                }
                val catPart = tx.category?.let { " | $it" } ?: ""
                val statusPart = if (tx.settled) "Efetivada" else "Pendente"
                sb.appendLine("- ${tx.dateBr} | $typeLabel ($natureLabel) | ${tx.description} | ${brl(tx.amountCents)}$catPart | ${tx.account} | $statusPart")
            }
        }

        sb.appendLine()
        sb.appendLine("Organize a resposta com títulos curtos, valores em R$ e passos práticos.")
        return sb.toString().trim()
    }

    private fun brl(cents: Long): String = BrazilianFormatters.formatBrl(cents)
}
