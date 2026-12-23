package com.example.ai

import kotlinx.serialization.Serializable

/**
 * Provedores de IA previstos para futura conexão no Julius.
 * O app mantém a camada de domínio 100% agnóstica de provedor.
 */
@Serializable
enum class AiProviderKind(val labelPt: String) {
    NONE("Desconectado"),
    FIREBASE_AI_LOGIC("Firebase AI Logic (Gemini)"),
    GEMINI_BYOK("Google Gemini (Chave própria)"),
    OPENAI_BYOK("OpenAI (Chave própria)")
}

/**
 * Controla o nível de detalhe enviado ao provedor de IA.
 */
@Serializable
enum class AiPrivacyLevel(val labelPt: String, val descriptionPt: String) {
    AGGREGATED_ONLY(
        labelPt = "Somente resumo agregado",
        descriptionPt = "Envia totais mensais, categorias e orçamentos sem descrições individuais"
    ),
    DETAILED_TRANSACTIONS(
        labelPt = "Resumo + lançamentos do mês",
        descriptionPt = "Inclui descrições, datas e natureza (fixa/parcelada/variável) para inferências mais precisas"
    )
}

@Serializable
enum class AiCapability(val labelPt: String) {
    MONTHLY_HEALTH_CHECK("Diagnóstico do mês"),
    ANOMALY_DETECTION("Detecção de gastos fora do padrão"),
    CASHFLOW_FORECAST("Previsão de fluxo de caixa"),
    SAVINGS_SUGGESTIONS("Sugestões de economia"),
    FREEFORM_QA("Pergunta livre sobre finanças")
}

@Serializable
enum class AiInsightSeverity {
    INFO,
    POSITIVE,
    WARNING,
    CRITICAL
}

@Serializable
data class AiProviderConfig(
    val providerKind: AiProviderKind = AiProviderKind.NONE,
    val modelName: String = "",
    val privacyLevel: AiPrivacyLevel = AiPrivacyLevel.AGGREGATED_ONLY,
    val enabled: Boolean = false
)

@Serializable
data class AiInsight(
    val id: String,
    val title: String,
    val summary: String,
    val recommendation: String = "",
    val severity: AiInsightSeverity = AiInsightSeverity.INFO,
    val categoryName: String? = null,
    val estimatedImpactCents: Long? = null
)

@Serializable
data class AiAnalysisResult(
    val capability: AiCapability,
    val headline: String,
    val insights: List<AiInsight> = emptyList(),
    val rawMarkdown: String = "",
    val generatedAtMillis: Long = System.currentTimeMillis()
)
