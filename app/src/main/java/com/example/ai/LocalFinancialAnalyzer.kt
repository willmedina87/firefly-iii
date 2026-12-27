package com.example.ai

import com.example.util.BrazilianFormatters
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.roundToLong

/**
 * Motor nativo de diagnóstico financeiro 100% local e offline.
 * Não exige internet, assinatura paga nem chave de API.
 */
class LocalFinancialAnalyzer : FinancialAiProvider {
    override val kind: AiProviderKind = AiProviderKind.LOCAL_OFFLINE

    override fun isConfigured(): Boolean = true

    override suspend fun analyze(
        snapshot: FinancialContextSnapshot,
        capability: AiCapability
    ): Result<AiAnalysisResult> = runCatching {
        when (capability) {
            AiCapability.MONTHLY_HEALTH_CHECK -> analyzeHealthCheck(snapshot)
            AiCapability.ANOMALY_DETECTION -> analyzeAnomalies(snapshot)
            AiCapability.CASHFLOW_FORECAST -> analyzeCashflowForecast(snapshot)
            AiCapability.SAVINGS_SUGGESTIONS -> analyzeSavingsSuggestions(snapshot)
            AiCapability.FREEFORM_QA -> analyzeHealthCheck(snapshot)
        }
    }

    override suspend fun ask(
        snapshot: FinancialContextSnapshot,
        question: String
    ): Result<String> = runCatching {
        val q = question.lowercase().trim()
        val period = snapshot.periodLabel.ifBlank { snapshot.selectedMonth }
        val brlIncome = brl(snapshot.monthlyIncomeCents)
        val brlExpense = brl(snapshot.monthlyExpenseCents)
        val brlSavings = brl(snapshot.monthlySavingsCents)

        when {
            q.contains("maior") || q.contains("categoria") || q.contains("onde") -> {
                val top = snapshot.topExpenseCategories.take(3)
                if (top.isEmpty()) {
                    "Não encontrei despesas registradas em $period para calcular as maiores categorias."
                } else {
                    buildString {
                        appendLine("Principais categorias de despesa em $period:")
                        top.forEachIndexed { idx, cat ->
                            appendLine("${idx + 1}. ${cat.categoryName}: ${brl(cat.totalCents)} (${cat.sharePercent}% do total)")
                        }
                        append("\nDica: para análises mais profundas, use o modo 'Minha IA' para enviar seu resumo ao ChatGPT, Gemini ou Claude.")
                    }
                }
            }
            q.contains("fixa") || q.contains("parcel") || q.contains("compromet") -> {
                val committed = snapshot.fixedExpenseCents + snapshot.installmentExpenseCents
                val pct = if (snapshot.monthlyIncomeCents > 0L) {
                    ((committed.toDouble() / snapshot.monthlyIncomeCents.toDouble()) * 100.0).roundToInt()
                } else 0
                buildString {
                    appendLine("Comprometimento em $period:")
                    appendLine("• Despesas Fixas: ${brl(snapshot.fixedExpenseCents)}")
                    appendLine("• Despesas Parceladas: ${brl(snapshot.installmentExpenseCents)}")
                    appendLine("• Total comprometido: ${brl(committed)} ($pct% das receitas)")
                    appendLine("• Despesas Variáveis: ${brl(snapshot.variableExpenseCents)}")
                    if (pct > 55) {
                        append("\nAtenção: mais de 55% da sua renda está comprometida antes mesmo dos gastos do dia a dia.")
                    }
                }
            }
            q.contains("orçament") || q.contains("orcament") || q.contains("limite") -> {
                if (snapshot.budgets.isEmpty()) {
                    "Você ainda não possui orçamentos mensais cadastrados. Crie limites por categoria na aba Planejar."
                } else {
                    buildString {
                        appendLine("Status dos seus orçamentos:")
                        snapshot.budgets.sortedByDescending { it.usagePercent }.forEach { b ->
                            val flag = when {
                                b.usagePercent >= 100 -> " [Estourado]"
                                b.usagePercent >= 85 -> " [Alerta]"
                                else -> ""
                            }
                            appendLine("• ${b.name}: ${brl(b.spentCents)} / ${brl(b.limitCents)} (${b.usagePercent}%)$flag")
                        }
                    }
                }
            }
            q.contains("sobr") || q.contains("econom") || q.contains("poup") || q.contains("saldo") -> {
                val rate = if (snapshot.monthlyIncomeCents > 0L) {
                    ((snapshot.monthlySavingsCents.toDouble() / snapshot.monthlyIncomeCents.toDouble()) * 100.0).roundToInt()
                } else 0
                buildString {
                    appendLine("Resumo de economia em $period:")
                    appendLine("• Receitas: $brlIncome")
                    appendLine("• Despesas: $brlExpense")
                    appendLine("• Economia líquida: $brlSavings ($rate% da renda)")
                    appendLine("• Saldo disponível em conta/carteira: ${brl(snapshot.liquidBalanceCents)}")
                    if (snapshot.reserveBalanceCents != 0L) {
                        appendLine("• Reservas/Investimentos: ${brl(snapshot.reserveBalanceCents)}")
                    }
                }
            }
            else -> {
                val topCat = snapshot.topExpenseCategories.firstOrNull()
                buildString {
                    appendLine("Resumo rápido de $period (Análise Local Offline):")
                    appendLine("• Receitas: $brlIncome | Despesas: $brlExpense | Economia: $brlSavings")
                    if (topCat != null) {
                        appendLine("• Maior categoria: ${topCat.categoryName} (${brl(topCat.totalCents)} • ${topCat.sharePercent}%)")
                    }
                    appendLine("• Fixas: ${brl(snapshot.fixedExpenseCents)} | Parceladas: ${brl(snapshot.installmentExpenseCents)} | Variáveis: ${brl(snapshot.variableExpenseCents)}")
                    append("\nPara perguntas abertas mais complexas, troque para 'Minha IA (Prompt)' e compartilhe gratuitamente com ChatGPT, Gemini, Claude ou DeepSeek.")
                }
            }
        }
    }

    private fun analyzeHealthCheck(snapshot: FinancialContextSnapshot): AiAnalysisResult {
        val insights = mutableListOf<AiInsight>()
        val income = snapshot.monthlyIncomeCents
        val expense = snapshot.monthlyExpenseCents
        val savings = snapshot.monthlySavingsCents
        val period = snapshot.periodLabel.ifBlank { snapshot.selectedMonth }

        if (income == 0L && expense == 0L) {
            return AiAnalysisResult(
                capability = AiCapability.MONTHLY_HEALTH_CHECK,
                headline = "Sem movimentações suficientes em $period",
                providerLabel = kind.labelPt,
                insights = listOf(
                    AiInsight(
                        id = "empty_period",
                        title = "Registre seus primeiros lançamentos",
                        summary = "Ainda não há receitas ou despesas registradas neste período filtrado.",
                        recommendation = "Adicione receitas, despesas fixas ou importe seu extrato OFX/CSV para liberar o diagnóstico completo.",
                        severity = AiInsightSeverity.INFO
                    )
                )
            )
        }

        // 1. Taxa de poupança
        val savingsRate = if (income > 0L) ((savings.toDouble() / income.toDouble()) * 100.0).roundToInt() else -100
        when {
            savings < 0L -> insights.add(
                AiInsight(
                    id = "savings_deficit",
                    title = "Déficit no período",
                    summary = "Suas despesas (${brl(expense)}) superaram as receitas (${brl(income)}) em ${brl(abs(savings))}.",
                    recommendation = "Revise despesas variáveis pendentes e pause novos parcelamentos até equilibrar o saldo.",
                    severity = AiInsightSeverity.CRITICAL,
                    estimatedImpactCents = abs(savings)
                )
            )
            savingsRate >= 20 -> insights.add(
                AiInsight(
                    id = "savings_strong",
                    title = "Excelente taxa de poupança ($savingsRate%)",
                    summary = "Você está economizando ${brl(savings)} de ${brl(income)} em receitas no período.",
                    recommendation = "Direcione parte desse excedente para seus cofrinhos ou reserva de emergência.",
                    severity = AiInsightSeverity.POSITIVE,
                    estimatedImpactCents = savings
                )
            )
            savingsRate >= 10 -> insights.add(
                AiInsight(
                    id = "savings_healthy",
                    title = "Saldo positivo e saudável ($savingsRate%)",
                    summary = "Economia líquida de ${brl(savings)} no período.",
                    recommendation = "Com pequenos ajustes nas categorias variáveis, você pode alcançar a meta de 20%.",
                    severity = AiInsightSeverity.POSITIVE,
                    estimatedImpactCents = savings
                )
            )
            else -> insights.add(
                AiInsight(
                    id = "savings_tight",
                    title = "Margem apertada ($savingsRate% de economia)",
                    summary = "Sobram ${brl(savings)} após todas as despesas do período.",
                    recommendation = "Imprevistos podem levar o saldo para o negativo; estabeleça um teto semanal para gastos variáveis.",
                    severity = AiInsightSeverity.WARNING,
                    estimatedImpactCents = savings
                )
            )
        }

        // 2. Rigidez orçamentária (Fixas + Parceladas)
        val committed = snapshot.fixedExpenseCents + snapshot.installmentExpenseCents
        if (income > 0L && committed > 0L) {
            val committedPct = ((committed.toDouble() / income.toDouble()) * 100.0).roundToInt()
            if (committedPct >= 55) {
                insights.add(
                    AiInsight(
                        id = "high_commitment",
                        title = "Alto comprometimento fixo e parcelado ($committedPct%)",
                        summary = "Fixas (${brl(snapshot.fixedExpenseCents)}) + Parceladas (${brl(snapshot.installmentExpenseCents)}) consomem ${brl(committed)} da renda.",
                        recommendation = "Evite novas compras parceladas até quitar as séries atuais e renegocie assinaturas fixas.",
                        severity = if (committedPct >= 70) AiInsightSeverity.CRITICAL else AiInsightSeverity.WARNING,
                        estimatedImpactCents = committed
                    )
                )
            } else {
                insights.add(
                    AiInsight(
                        id = "balanced_commitment",
                        title = "Compromissos sob controle ($committedPct% da renda)",
                        summary = "Suas despesas fixas e parceladas somam ${brl(committed)}, preservando boa flexibilidade no orçamento.",
                        severity = AiInsightSeverity.INFO
                    )
                )
            }
        }

        // 3. Orçamentos em risco
        val riskBudgets = snapshot.budgets.filter { it.usagePercent >= 85 }.sortedByDescending { it.usagePercent }
        if (riskBudgets.isNotEmpty()) {
            val worst = riskBudgets.first()
            val over = worst.spentCents - worst.limitCents
            insights.add(
                AiInsight(
                    id = "budget_risk",
                    title = if (worst.usagePercent >= 100) "Orçamento '${worst.name}' estourado" else "Orçamento '${worst.name}' em ${worst.usagePercent}%",
                    summary = "${riskBudgets.size} orçamento(s) acima de 85% do limite. '${worst.name}' já consumiu ${brl(worst.spentCents)} de ${brl(worst.limitCents)}.",
                    recommendation = "Priorize conter gastos nessa categoria pelo restante do mês.",
                    severity = if (worst.usagePercent >= 100) AiInsightSeverity.CRITICAL else AiInsightSeverity.WARNING,
                    categoryName = worst.name,
                    estimatedImpactCents = if (over > 0L) over else null
                )
            )
        }

        val headline = when {
            savings < 0L -> "Atenção: despesas superam receitas em ${brl(abs(savings))}"
            savingsRate >= 20 -> "Saúde financeira forte: $savingsRate% de economia"
            savingsRate >= 10 -> "Período equilibrado com $savingsRate% de economia"
            else -> "Orçamento ajustado: apenas $savingsRate% de margem"
        }

        return AiAnalysisResult(
            capability = AiCapability.MONTHLY_HEALTH_CHECK,
            headline = headline,
            insights = insights,
            providerLabel = kind.labelPt
        )
    }

    private fun analyzeAnomalies(snapshot: FinancialContextSnapshot): AiAnalysisResult {
        val insights = mutableListOf<AiInsight>()

        // 1. Aumento expressivo vs mês anterior
        if (snapshot.previousMonthExpenseCents > 0L && snapshot.monthlyExpenseCents > 0L) {
            val diff = snapshot.monthlyExpenseCents - snapshot.previousMonthExpenseCents
            val pct = ((diff.toDouble() / snapshot.previousMonthExpenseCents.toDouble()) * 100.0).roundToInt()
            if (pct >= 15) {
                insights.add(
                    AiInsight(
                        id = "mom_spike",
                        title = "Gastos +$pct% acima do mês anterior",
                        summary = "As despesas subiram ${brl(diff)} em comparação com o mês passado (${brl(snapshot.previousMonthExpenseCents)}).",
                        recommendation = "Confira os maiores lançamentos recentes no Extrato para confirmar se foi um gasto pontual ou aumento recorrente.",
                        severity = if (pct >= 30) AiInsightSeverity.CRITICAL else AiInsightSeverity.WARNING,
                        estimatedImpactCents = diff
                    )
                )
            } else if (pct <= -10) {
                insights.add(
                    AiInsight(
                        id = "mom_drop",
                        title = "Redução de ${abs(pct)}% nas despesas",
                        summary = "Você gastou ${brl(abs(diff))} a menos do que no mês anterior.",
                        severity = AiInsightSeverity.POSITIVE,
                        estimatedImpactCents = abs(diff)
                    )
                )
            }
        }

        // 2. Concentração excessiva em uma categoria
        val dominant = snapshot.topExpenseCategories.firstOrNull()
        if (dominant != null && dominant.sharePercent >= 35) {
            insights.add(
                AiInsight(
                    id = "category_concentration",
                    title = "${dominant.categoryName} concentra ${dominant.sharePercent}% dos gastos",
                    summary = "A categoria somou ${brl(dominant.totalCents)} no período.",
                    recommendation = "Defina um orçamento dedicado para '${dominant.categoryName}' na aba Planejar.",
                    severity = AiInsightSeverity.WARNING,
                    categoryName = dominant.categoryName,
                    estimatedImpactCents = dominant.totalCents
                )
            )
        }

        // 3. Gastos sem categoria
        val uncategorized = snapshot.topExpenseCategories.firstOrNull { it.categoryName.equals("Sem categoria", ignoreCase = true) }
        if (uncategorized != null && uncategorized.sharePercent >= 10) {
            insights.add(
                AiInsight(
                    id = "uncategorized_spend",
                    title = "${uncategorized.sharePercent}% das despesas sem categoria",
                    summary = "${brl(uncategorized.totalCents)} ainda não foram categorizados.",
                    recommendation = "Categorizar esses itens melhora a precisão dos gráficos e das sugestões futuras.",
                    severity = AiInsightSeverity.INFO,
                    estimatedImpactCents = uncategorized.totalCents
                )
            )
        }

        // 4. Outliers em despesas variáveis (quando privacidade permite lançamentos detalhados)
        val variableExpenses = snapshot.transactions
            .filter { it.type == "EXPENSE" && it.nature == "VARIABLE" }
            .sortedBy { it.amountCents }
        if (variableExpenses.size >= 4) {
            val median = variableExpenses[variableExpenses.size / 2].amountCents.coerceAtLeast(1L)
            val outliers = variableExpenses.filter { it.amountCents >= (median * 2.5).roundToLong() }.sortedByDescending { it.amountCents }
            outliers.firstOrNull()?.let { biggest ->
                insights.add(
                    AiInsight(
                        id = "variable_outlier",
                        title = "Gasto avulso fora da curva: ${biggest.description}",
                        summary = "${brl(biggest.amountCents)} em ${biggest.dateBr} — bem acima da mediana das suas compras avulsas (${brl(median)}).",
                        recommendation = "Avalie se compras desse porte devem ser planejadas em um cofrinho específico.",
                        severity = AiInsightSeverity.WARNING,
                        categoryName = biggest.category,
                        estimatedImpactCents = biggest.amountCents
                    )
                )
            }
        }

        if (insights.isEmpty()) {
            insights.add(
                AiInsight(
                    id = "no_anomalies",
                    title = "Nenhum gasto fora do padrão detectado",
                    summary = "A distribuição das suas despesas está equilibrada dentro do período analisado.",
                    recommendation = "Ative 'Resumo + lançamentos' na privacidade se quiser detectar compras individuais fora da curva.",
                    severity = AiInsightSeverity.POSITIVE
                )
            )
        }

        return AiAnalysisResult(
            capability = AiCapability.ANOMALY_DETECTION,
            headline = if (insights.any { it.severity == AiInsightSeverity.WARNING || it.severity == AiInsightSeverity.CRITICAL }) {
                "Encontrados ${insights.size} ponto(s) de atenção nos gastos"
            } else {
                "Padrão de gastos estável no período"
            },
            insights = insights,
            providerLabel = kind.labelPt
        )
    }

    private fun analyzeCashflowForecast(snapshot: FinancialContextSnapshot): AiAnalysisResult {
        val insights = mutableListOf<AiInsight>()
        val trend = snapshot.cashFlowTrend

        if (trend.size >= 2) {
            val avgSavings = trend.map { it.savingsCents }.average().roundToLong()
            val avgExpense = trend.map { it.expenseCents }.average().roundToLong()
            val projected3Months = avgSavings * 3L
            insights.add(
                AiInsight(
                    id = "trend_projection",
                    title = if (avgSavings >= 0L) "Tendência positiva: +${brl(avgSavings)}/mês" else "Tendência de déficit: ${brl(avgSavings)}/mês",
                    summary = "Com base nos últimos ${trend.size} meses (despesa média de ${brl(avgExpense)}/mês), a projeção acumulada em 3 meses é de ${brl(projected3Months)}.",
                    recommendation = if (avgSavings >= 0L) {
                        "Mantendo esse ritmo, você acumula ${brl(avgSavings * 6L)} em 6 meses."
                    } else {
                        "Será preciso reduzir cerca de ${brl(abs(avgSavings))}/mês para zerar o déficit recorrente."
                    },
                    severity = if (avgSavings >= 0L) AiInsightSeverity.POSITIVE else AiInsightSeverity.CRITICAL,
                    estimatedImpactCents = projected3Months
                )
            )
        }

        val committed = snapshot.fixedExpenseCents + snapshot.installmentExpenseCents
        val coverage = if (committed > 0L) snapshot.liquidBalanceCents.toDouble() / committed.toDouble() else 0.0
        insights.add(
            AiInsight(
                id = "liquidity_buffer",
                title = "Saldo disponível vs. compromissos",
                summary = "Saldo líquido atual: ${brl(snapshot.liquidBalanceCents)} | Fixas + Parceladas no período: ${brl(committed)}.",
                recommendation = when {
                    snapshot.liquidBalanceCents < 0L -> "Seu saldo disponível está negativo; priorize recompor caixa antes de novos gastos."
                    committed > 0L && coverage < 1.0 -> "Seu saldo líquido atual não cobre integralmente os compromissos fixos e parcelados."
                    else -> "Seu saldo em conta/carteira oferece boa cobertura para os compromissos previstos."
                },
                severity = when {
                    snapshot.liquidBalanceCents < 0L -> AiInsightSeverity.CRITICAL
                    committed > 0L && coverage < 1.0 -> AiInsightSeverity.WARNING
                    else -> AiInsightSeverity.POSITIVE
                }
            )
        )

        return AiAnalysisResult(
            capability = AiCapability.CASHFLOW_FORECAST,
            headline = "Projeção de fluxo de caixa (${snapshot.periodLabel.ifBlank { snapshot.selectedMonth }})",
            insights = insights,
            providerLabel = kind.labelPt
        )
    }

    private fun analyzeSavingsSuggestions(snapshot: FinancialContextSnapshot): AiAnalysisResult {
        val insights = mutableListOf<AiInsight>()
        val topTwo = snapshot.topExpenseCategories.take(2)
        var totalPotential = 0L

        topTwo.forEachIndexed { idx, cat ->
            val cut15 = (cat.totalCents * 0.15).roundToLong()
            if (cut15 >= 1_000L) {
                totalPotential += cut15
                insights.add(
                    AiInsight(
                        id = "save_cat_$idx",
                        title = "Reduzir 15% em ${cat.categoryName}",
                        summary = "Você gastou ${brl(cat.totalCents)} (${cat.sharePercent}% do total) nessa categoria.",
                        recommendation = "Um ajuste de 15% libera cerca de ${brl(cut15)} diretamente para sua economia mensal.",
                        severity = AiInsightSeverity.POSITIVE,
                        categoryName = cat.categoryName,
                        estimatedImpactCents = cut15
                    )
                )
            }
        }

        if (snapshot.variableExpenseCents > 0L) {
            val weeklyCap = (snapshot.variableExpenseCents * 0.85 / 4.0).roundToLong()
            insights.add(
                AiInsight(
                    id = "weekly_variable_cap",
                    title = "Teto semanal para gastos avulsos",
                    summary = "Suas despesas variáveis somaram ${brl(snapshot.variableExpenseCents)} no período.",
                    recommendation = "Experimente um teto de ${brl(weeklyCap)} por semana para evitar excessos no fim do mês.",
                    severity = AiInsightSeverity.INFO,
                    estimatedImpactCents = (snapshot.variableExpenseCents * 0.15).roundToLong()
                )
            )
        }

        if (insights.isEmpty()) {
            insights.add(
                AiInsight(
                    id = "save_generic",
                    title = "Comece definindo um orçamento mensal",
                    summary = "Registre e categorize suas despesas para desbloquear metas personalizadas de economia em R$.",
                    severity = AiInsightSeverity.INFO
                )
            )
        }

        return AiAnalysisResult(
            capability = AiCapability.SAVINGS_SUGGESTIONS,
            headline = if (totalPotential > 0L) {
                "Potencial de economia estimado: ${brl(totalPotential)}"
            } else {
                "Oportunidades de economia no período"
            },
            insights = insights,
            providerLabel = kind.labelPt
        )
    }

    private fun brl(cents: Long): String = BrazilianFormatters.formatBrl(cents)
}
