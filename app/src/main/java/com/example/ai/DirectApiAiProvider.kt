package com.example.ai

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/**
 * Provedor HTTP leve (usando HttpURLConnection nativo, sem dependências extras)
 * para conexão opcional direta por chave de API própria (BYOK):
 * - Google Gemini (AI Studio — tem plano gratuito)
 * - Groq Llama 3.3 (tem plano gratuito)
 * - OpenAI (ChatGPT API)
 * - OpenRouter ou qualquer endpoint compatível com OpenAI Chat Completions
 */
class DirectApiAiProvider(
    override val kind: AiProviderKind,
    private val apiKey: String,
    private val modelOverride: String = "",
    private val baseUrlOverride: String = ""
) : FinancialAiProvider {

    override fun isConfigured(): Boolean =
        kind in AiProviderKind.apiProviders && apiKey.isNotBlank()

    private fun effectiveModel(): String =
        modelOverride.trim().ifBlank { kind.defaultModel }

    private fun effectiveEndpoint(): String {
        val custom = baseUrlOverride.trim()
        return when (kind) {
            AiProviderKind.GEMINI_BYOK -> {
                val base = custom.ifBlank { kind.defaultBaseUrl }.trimEnd('/')
                "$base/models/${effectiveModel()}:generateContent"
            }
            else -> custom.ifBlank { kind.defaultBaseUrl }
        }
    }

    override suspend fun analyze(
        snapshot: FinancialContextSnapshot,
        capability: AiCapability
    ): Result<AiAnalysisResult> = runCatching {
        val prompt = FinancialPromptFormatter.buildPrompt(snapshot, capability)
        val rawText = executePrompt(prompt).getOrThrow()
        AiAnalysisResult(
            capability = capability,
            headline = "${capability.labelPt} (${kind.labelPt})",
            insights = emptyList(),
            rawMarkdown = rawText.trim(),
            providerLabel = "${kind.labelPt} • ${effectiveModel()}"
        )
    }

    override suspend fun ask(
        snapshot: FinancialContextSnapshot,
        question: String
    ): Result<String> {
        val prompt = FinancialPromptFormatter.buildPrompt(
            snapshot = snapshot,
            capability = AiCapability.FREEFORM_QA,
            customQuestion = question
        )
        return executePrompt(prompt)
    }

    private suspend fun executePrompt(prompt: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            if (!isConfigured()) {
                error("Configure sua chave de API antes de executar a análise direta.")
            }

            val endpoint = effectiveEndpoint()
            val requestBody = when (kind) {
                AiProviderKind.GEMINI_BYOK -> buildGeminiRequestBody(prompt)
                else -> buildOpenAiCompatibleRequestBody(effectiveModel(), prompt)
            }

            val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 20_000
                readTimeout = 45_000
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
                setRequestProperty("Accept", "application/json")
                when (kind) {
                    AiProviderKind.GEMINI_BYOK -> setRequestProperty("x-goog-api-key", apiKey.trim())
                    else -> {
                        setRequestProperty("Authorization", "Bearer ${apiKey.trim()}")
                        if (kind == AiProviderKind.OPENAI_COMPATIBLE) {
                            setRequestProperty("X-Title", "Julius Android")
                        }
                    }
                }
            }

            try {
                conn.outputStream.use { os ->
                    os.write(requestBody.toByteArray(Charsets.UTF_8))
                }
                val status = conn.responseCode
                val bodyText = runCatching {
                    val stream = if (status in 200..299) conn.inputStream else conn.errorStream
                    stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
                }.getOrDefault("")

                if (status !in 200..299) {
                    val friendly = when (status) {
                        401, 403 -> "Chave de API inválida ou sem permissão (HTTP $status). Confira sua chave nas configurações."
                        404 -> "Modelo '${effectiveModel()}' não encontrado no provedor (HTTP 404). Tente o modelo padrão."
                        429 -> "Limite de uso / cota gratuita excedido temporariamente (HTTP 429). Aguarde um instante ou use o modo 'Minha IA'."
                        in 500..599 -> "O provedor de IA está temporariamente indisponível (HTTP $status)."
                        else -> "Erro do provedor (HTTP $status): ${extractErrorMessage(bodyText).take(140)}"
                    }
                    error(friendly)
                }

                val parsed = when (kind) {
                    AiProviderKind.GEMINI_BYOK -> parseGeminiResponseText(bodyText)
                    else -> parseOpenAiCompatibleResponseText(bodyText)
                }
                parsed.ifBlank { error("O provedor retornou uma resposta vazia.") }
            } catch (e: IOException) {
                error("Sem conexão com a internet ou tempo limite esgotado. Você pode usar o modo Local (Offline).")
            } finally {
                conn.disconnect()
            }
        }
    }

    companion object {
        private val json = Json { ignoreUnknownKeys = true }

        fun buildGeminiRequestBody(prompt: String): String {
            val payload = buildJsonObject {
                put("contents", buildJsonArray {
                    add(buildJsonObject {
                        put("role", "user")
                        put("parts", buildJsonArray {
                            add(buildJsonObject {
                                put("text", prompt)
                            })
                        })
                    })
                })
                put("generationConfig", buildJsonObject {
                    put("temperature", 0.35)
                })
            }
            return payload.toString()
        }

        fun buildOpenAiCompatibleRequestBody(model: String, prompt: String): String {
            val payload = buildJsonObject {
                put("model", model)
                put("temperature", 0.35)
                put("messages", buildJsonArray {
                    add(buildJsonObject {
                        put("role", "system")
                        put("content", "Você é um consultor financeiro pessoal brasileiro objetivo e prático. Responda sempre em Português do Brasil (R$).")
                    })
                    add(buildJsonObject {
                        put("role", "user")
                        put("content", prompt)
                    })
                })
            }
            return payload.toString()
        }

        fun parseGeminiResponseText(rawJson: String): String {
            val root = json.parseToJsonElement(rawJson).jsonObject
            val candidates = root["candidates"] as? JsonArray ?: return ""
            val first = candidates.firstOrNull()?.jsonObject ?: return ""
            val content = first["content"]?.jsonObject ?: return ""
            val parts = content["parts"] as? JsonArray ?: return ""
            return parts.mapNotNull { (it as? JsonObject)?.get("text")?.jsonPrimitive?.contentOrNull }
                .joinToString("\n")
                .trim()
        }

        fun parseOpenAiCompatibleResponseText(rawJson: String): String {
            val root = json.parseToJsonElement(rawJson).jsonObject
            val choices = root["choices"] as? JsonArray ?: return ""
            val first = choices.firstOrNull()?.jsonObject ?: return ""
            val message = first["message"]?.jsonObject ?: return ""
            return (message["content"] as? JsonPrimitive)?.contentOrNull?.trim().orEmpty()
        }

        private fun extractErrorMessage(rawJson: String): String {
            return runCatching {
                val root = json.parseToJsonElement(rawJson).jsonObject
                root["error"]?.jsonObject?.get("message")?.jsonPrimitive?.contentOrNull
                    ?: root["message"]?.jsonPrimitive?.contentOrNull
                    ?: rawJson
            }.getOrDefault(rawJson)
        }
    }
}
