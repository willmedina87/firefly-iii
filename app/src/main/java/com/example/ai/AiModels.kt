package com.example.ai

import kotlinx.serialization.Serializable

/**
 * Modos de operação da Central de Análise com IA do Julius.
 * - LOCAL_OFFLINE: diagnóstico nativo 100% gratuito e sem internet.
 * - EXTERNAL_PROMPT: gera prompt pronto para compartilhar/copiar no app de IA favorito (ChatGPT, Gemini, Claude, DeepSeek, etc.).
 * - DIRECT_API: conexão direta opcional via chave própria (Gemini gratuito, Groq gratuito, OpenAI ou OpenRouter).
 */
@Serializable
enum class AiAnalysisMode(val labelPt: String, val shortLabelPt: String) {
    LOCAL_OFFLINE("Local (Offline)", "Local"),
    EXTERNAL_PROMPT("Minha IA (Prompt)", "Minha IA"),
    DIRECT_API("API Direta (Chave própria)", "API Direta")
}

/**
 * Provedores de IA suportados no Julius.
 * O app mantém a camada de domínio 100% agnóstica de provedor.
 */
@Serializable
enum class AiProviderKind(
    val labelPt: String,
    val defaultModel: String = "",
    val defaultBaseUrl: String = "",
    val hasFreeTierHint: Boolean = false
) {
    NONE("Desconectado"),
    LOCAL_OFFLINE("Análise Local (Offline)", hasFreeTierHint = true),
    EXTERNAL_PROMPT("App de IA Externo (Prompt)", hasFreeTierHint = true),
    FIREBASE_AI_LOGIC("Firebase AI Logic (Gemini)"),
    GEMINI_BYOK(
        labelPt = "Google Gemini (AI Studio)",
        defaultModel = "gemini-2.5-flash",
        defaultBaseUrl = "https://generativelanguage.googleapis.com/v1beta",
        hasFreeTierHint = true
    ),
    GROQ_BYOK(
        labelPt = "Groq (Llama 3.3)",
        defaultModel = "llama-3.3-70b-versatile",
        defaultBaseUrl = "https://api.groq.com/openai/v1/chat/completions",
        hasFreeTierHint = true
    ),
    OPENAI_BYOK(
        labelPt = "OpenAI (ChatGPT API)",
        defaultModel = "gpt-4o-mini",
        defaultBaseUrl = "https://api.openai.com/v1/chat/completions",
        hasFreeTierHint = false
    ),
    OPENAI_COMPATIBLE(
        labelPt = "OpenRouter / Compatível",
        defaultModel = "meta-llama/llama-3.3-70b-instruct:free",
        defaultBaseUrl = "https://openrouter.ai/api/v1/chat/completions",
        hasFreeTierHint = true
    );

    companion object {
        val apiProviders: List<AiProviderKind> = listOf(
            GEMINI_BYOK,
            GROQ_BYOK,
            OPENAI_BYOK,
            OPENAI_COMPATIBLE
        )
    }
}

/**
 * Controla o nível de detalhe enviado ao provedor de IA.
 */
@Serializable
enum class AiPrivacyLevel(val labelPt: String, val descriptionPt: String) {
    AGGREGATED_ONLY(
        labelPt = "Somente resumo agregado",
        descriptionPt = "Envia totais, categorias e orçamentos sem descrições individuais"
    ),
    DETAILED_TRANSACTIONS(
        labelPt = "Resumo + lançamentos",
        descriptionPt = "Inclui descrições, datas e natureza (fixa/parcelada/variável) para inferências mais precisas"
    )
}

@Serializable
enum class AiCapability(val labelPt: String, val shortLabelPt: String) {
    MONTHLY_HEALTH_CHECK("Diagnóstico financeiro", "Diagnóstico"),
    ANOMALY_DETECTION("Gastos fora do padrão", "Fora do padrão"),
    CASHFLOW_FORECAST("Previsão de fluxo de caixa", "Previsão"),
    SAVINGS_SUGGESTIONS("Sugestões de economia", "Economia"),
    FREEFORM_QA("Pergunta livre sobre finanças", "Pergunta livre")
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
    val providerKind: AiProviderKind = AiProviderKind.LOCAL_OFFLINE,
    val modelName: String = "",
    val customBaseUrl: String = "",
    val privacyLevel: AiPrivacyLevel = AiPrivacyLevel.AGGREGATED_ONLY,
    val hasApiKey: Boolean = false,
    val enabled: Boolean = true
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
    val providerLabel: String = "",
    val generatedAtMillis: Long = System.currentTimeMillis()
)
