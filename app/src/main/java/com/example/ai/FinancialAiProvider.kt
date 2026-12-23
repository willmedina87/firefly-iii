package com.example.ai

/**
 * Contrato agnóstico de provedor para futuras análises, inferências e sugestões financeiras com IA.
 * Permite plugar Firebase AI Logic (Gemini), Gemini API Key (BYOK) ou OpenAI sem alterar UI/ViewModel.
 */
interface FinancialAiProvider {
    val kind: AiProviderKind

    fun isConfigured(): Boolean

    suspend fun analyze(
        snapshot: FinancialContextSnapshot,
        capability: AiCapability
    ): Result<AiAnalysisResult>

    suspend fun ask(
        snapshot: FinancialContextSnapshot,
        question: String
    ): Result<String>
}

/**
 * Implementação padrão enquanto nenhum provedor de IA estiver conectado pelo usuário.
 */
class UnconfiguredAiProvider : FinancialAiProvider {
    override val kind: AiProviderKind = AiProviderKind.NONE

    override fun isConfigured(): Boolean = false

    override suspend fun analyze(
        snapshot: FinancialContextSnapshot,
        capability: AiCapability
    ): Result<AiAnalysisResult> {
        return Result.failure(
            IllegalStateException("Nenhum provedor de IA configurado. Conecte Gemini ou OpenAI quando disponível.")
        )
    }

    override suspend fun ask(
        snapshot: FinancialContextSnapshot,
        question: String
    ): Result<String> {
        return Result.failure(
            IllegalStateException("Nenhum provedor de IA configurado. Conecte Gemini ou OpenAI quando disponível.")
        )
    }
}
