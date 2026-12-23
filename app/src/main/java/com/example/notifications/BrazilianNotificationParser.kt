package com.example.notifications

import com.example.data.model.AccountEntity
import com.example.data.model.AccountType
import com.example.data.model.CapturedNotificationEntity
import com.example.data.model.CapturedNotificationStatus
import com.example.data.model.CategoryEntity
import com.example.data.model.MerchantRuleEntity
import com.example.data.model.TransactionType
import com.example.util.BrazilianFormatters
import java.security.MessageDigest
import java.text.Normalizer

data class ParsedBankNotification(
    val description: String,
    val amountCents: Long,
    val type: TransactionType,
    val installments: Int,
    val isCreditHint: Boolean,
    val dedupHash: String
)

object BrazilianNotificationParser {

    private val brlAmountRegex = Regex(
        """(?:R\$\s*|BRL\s*)(\d{1,3}(?:\.\d{3})*,\d{2}|\d+,\d{2}|\d+(?:\.\d{2}))""",
        RegexOption.IGNORE_CASE
    )

    private val installmentRegex = Regex(
        """(?:em\s+|parcela\s+)?(\d{1,2})\s*(?:x\b|/\s*(\d{1,2})|\s+de\s+(\d{1,2}))""",
        RegexOption.IGNORE_CASE
    )

    private val merchantPatterns = listOf(
        Regex("""(?:compra(?:\s+aprovada|\s+no\s+cr[eé]dito|\s+no\s+d[eé]bito)?(?:\s+de\s+R\$\s*[\d.,]+)?(?:\s+aprovada|\s+realizada)?\s+(?:em|no|na)\s+)([^.,;\n\r]+)""", RegexOption.IGNORE_CASE),
        Regex("""(?:pix\s+(?:enviado|realizado)\s+(?:para)\s+)([^.,;\n\r]+)""", RegexOption.IGNORE_CASE),
        Regex("""(?:pix\s+recebido\s+(?:de)\s+)([^.,;\n\r]+)""", RegexOption.IGNORE_CASE),
        Regex("""(?:voc[eê]\s+recebeu\s+(?:um\s+pix\s+|uma\s+transfer[eê]ncia\s+)?(?:de\s+R\$\s*[\d.,]+\s+)?de\s+)([^.,;\n\r]+)""", RegexOption.IGNORE_CASE),
        Regex("""(?:pagamento(?:\s+aprovado)?\s+(?:em|para|no|na)\s+)([^.,;\n\r]+)""", RegexOption.IGNORE_CASE),
        Regex("""(?:estabelecimento[:\s]+)([^.,;\n\r]+)""", RegexOption.IGNORE_CASE)
    )

    private val ignoreKeywords = listOf(
        "codigo de verificacao",
        "código de verificação",
        "token",
        "senha temporaria",
        "autenticacao",
        "codigo de seguranca",
        "fatura fechou",
        "fatura disponivel",
        "limite disponivel para",
        "pre-aprovado",
        "emprestimo disponivel",
        "promocao"
    )

    private val smsFinancialKeywords = listOf(
        "compra", "aprovada", "aprovado", "pix", "cartao", "debito", "credito",
        "saque", "transferencia", "pagamento", "fatura", "ted", "doc",
        "recebido", "recebeu", "nubank", "inter", "itau", "bradesco",
        "santander", "caixa", "banco do brasil", "ourocard", "c6",
        "mercado pago", "picpay", "visa", "mastercard", "elo"
    )

    private val incomeKeywords = listOf(
        "voce recebeu",
        "pix recebido",
        "transferencia recebida",
        "deposito recebido",
        "credito em conta",
        "estorno",
        "reembolso recebido",
        "salario",
        "pagamento recebido"
    )

    private val creditHintKeywords = listOf(
        "credito", "cartao", "fatura", "parcelad", "mastercard", "visa", "elo", "ourocard"
    )

    private val categoryKeywordMap: List<Pair<String, List<String>>> = listOf(
        "Transporte" to listOf("uber", "99pop", "99 ", "onibus", "metro", "bilhete", "pedagio", "sem parar"),
        "Carro" to listOf("posto", "combustivel", "shell", "ipiranga", "petrobras", "estacionamento", "oficina", "mecanica"),
        "Alimentação" to listOf("ifood", "restaurante", "padaria", "lanchonete", "burger", "mcdonald", "pizza", "cafe", "acai", "almoco"),
        "Moradia" to listOf("supermercado", "mercado", "atacadao", "assai", "carrefour", "extra", "pao de acucar", "hortifruti", "aluguel", "condominio", "enel", "sabesp", "cemig", "copel"),
        "Saúde" to listOf("farmacia", "drogasil", "droga raia", "pague menos", "drogaria", "clinica", "hospital", "laboratorio", "exame"),
        "Serviços" to listOf("netflix", "spotify", "amazon prime", "disney", "youtube", "google", "claro", "vivo", "tim", "oi ", "internet"),
        "Vestuário" to listOf("renner", "riachuelo", "c&a", "zara", "centauro", "netshoes", "calcado", "roupa"),
        "Educação" to listOf("escola", "faculdade", "curso", "udemy", "alura", "livraria", "papelaria"),
        "Rendimentos" to listOf("salario", "reembolso", "pix recebido", "voce recebeu", "transferencia recebida")
    )

    fun normalizeMerchantPattern(description: String, maxLength: Int = 60): String {
        return normalizeText(description)
            .replace(Regex("""\b\d+/\d+\b"""), "")
            .replace(Regex("""[^a-z0-9\s]"""), " ")
            .replace(Regex("""\s+"""), " ")
            .trim()
            .take(maxLength)
    }

    fun parse(
        source: NotificationSource,
        rawTitle: String,
        rawBody: String
    ): ParsedBankNotification? {
        val combined = listOf(rawTitle.trim(), rawBody.trim())
            .filter { it.isNotBlank() }
            .joinToString(" - ")
        if (combined.isBlank()) return null

        val normalized = normalizeText(combined)
        if (ignoreKeywords.any { normalized.contains(normalizeText(it)) }) {
            return null
        }

        // For SMS notifications, strictly require a financial keyword so personal texts are never captured
        if (source.isSms && smsFinancialKeywords.none { normalized.contains(it) }) {
            return null
        }

        val amountCents = extractAmountCents(combined) ?: return null
        if (amountCents <= 0L) return null

        val type = if (incomeKeywords.any { normalized.contains(it) }) {
            TransactionType.INCOME
        } else {
            TransactionType.EXPENSE
        }

        val isCreditHint = type == TransactionType.EXPENSE &&
            creditHintKeywords.any { normalized.contains(it) }

        val installments = extractInstallments(combined)
        val description = extractDescription(source, rawTitle, rawBody, type)
        val dedupHash = sha256("${source.key}|$amountCents|${type.name}|${normalizeText(description)}")

        return ParsedBankNotification(
            description = description,
            amountCents = amountCents,
            type = type,
            installments = installments,
            isCreditHint = isCreditHint,
            dedupHash = dedupHash
        )
    }

    fun buildCapturedEntity(
        source: NotificationSource,
        sourcePackage: String,
        rawTitle: String,
        rawBody: String,
        accounts: List<AccountEntity>,
        categories: List<CategoryEntity>,
        preferredAccountId: Long?,
        learnedRules: List<MerchantRuleEntity> = emptyList()
    ): CapturedNotificationEntity? {
        val parsed = parse(source, rawTitle, rawBody) ?: return null

        val normalizedDesc = normalizeMerchantPattern(parsed.description, maxLength = 200)
        val normalizedAll = normalizeMerchantPattern("${parsed.description} $rawTitle $rawBody", maxLength = 500)
        val matchedRule = learnedRules.firstOrNull { rule ->
            rule.normalizedPattern.length >= 3 && (
                normalizedDesc.contains(rule.normalizedPattern) ||
                    normalizedAll.contains(rule.normalizedPattern)
                )
        }

        val ruleAccountId = matchedRule?.accountId?.takeIf { id -> accounts.any { it.id == id } }
        val ruleCategoryId = matchedRule?.categoryId?.takeIf { id -> categories.any { it.id == id } }

        val suggestedAccountId = ruleAccountId ?: suggestAccountId(
            source = source,
            parsed = parsed,
            accounts = accounts,
            preferredAccountId = preferredAccountId
        )
        val suggestedCategoryId = ruleCategoryId ?: suggestCategoryId(
            description = "${parsed.description} $rawTitle $rawBody",
            type = parsed.type,
            categories = categories
        )

        return CapturedNotificationEntity(
            sourcePackage = sourcePackage,
            sourceName = source.displayName,
            rawTitle = rawTitle.trim().take(160),
            rawBody = rawBody.trim().take(400),
            parsedDescription = parsed.description.take(160),
            parsedAmountCents = parsed.amountCents,
            parsedType = parsed.type,
            parsedEpochDay = BrazilianFormatters.currentEpochDay(),
            suggestedAccountId = suggestedAccountId,
            suggestedCategoryId = suggestedCategoryId,
            suggestedInstallments = parsed.installments,
            status = CapturedNotificationStatus.PENDING,
            dedupHash = parsed.dedupHash,
            receivedAtMillis = System.currentTimeMillis()
        )
    }

    private fun extractAmountCents(text: String): Long? {
        val match = brlAmountRegex.find(text) ?: return null
        val rawNum = match.groupValues[1]
        return BrazilianFormatters.parseBrlToCents(rawNum)
    }

    private fun extractInstallments(text: String): Int {
        val match = installmentRegex.find(text) ?: return 1
        val full = match.value.lowercase()
        val count = when {
            full.contains("x") -> match.groupValues[1].toIntOrNull()
            match.groupValues[2].isNotBlank() -> match.groupValues[2].toIntOrNull()
            match.groupValues[3].isNotBlank() -> match.groupValues[3].toIntOrNull()
            else -> 1
        } ?: 1
        return count.coerceIn(1, 48)
    }

    private fun extractDescription(
        source: NotificationSource,
        rawTitle: String,
        rawBody: String,
        type: TransactionType
    ): String {
        val full = "$rawTitle $rawBody".trim()
        for (pattern in merchantPatterns) {
            val m = pattern.find(full)
            val candidate = m?.groupValues?.getOrNull(1)
                ?.replace(Regex("""\s+(no\s+valor|de\s+R\$|com\s+o\s+cart[aã]o|em\s+\d+x|via\s+pix).*$""", RegexOption.IGNORE_CASE), "")
                ?.trim(' ', '-', ':', '.', ',')
                .orEmpty()
            if (candidate.length >= 2) {
                return candidate.take(80)
            }
        }
        val cleanTitle = rawTitle.trim()
        if (cleanTitle.isNotBlank() && !cleanTitle.equals(source.displayName, ignoreCase = true)) {
            return cleanTitle.take(80)
        }
        return when (type) {
            TransactionType.INCOME -> "Recebimento (${source.displayName})"
            TransactionType.EXPENSE -> "Compra (${source.displayName})"
            TransactionType.TRANSFER -> "Transferência (${source.displayName})"
        }
    }

    private fun suggestAccountId(
        source: NotificationSource,
        parsed: ParsedBankNotification,
        accounts: List<AccountEntity>,
        preferredAccountId: Long?
    ): Long? {
        if (preferredAccountId != null && accounts.any { it.id == preferredAccountId }) {
            return preferredAccountId
        }
        val matchingBank = accounts.filter { acc ->
            val hay = normalizeText("${acc.name} ${acc.institution} ${acc.cardBrand.labelPt}")
            source.accountHintKeywords.any { kw -> hay.contains(normalizeText(kw)) }
        }
        if (matchingBank.isNotEmpty()) {
            val byType = if (parsed.isCreditHint) {
                matchingBank.firstOrNull { it.type == AccountType.CREDIT_CARD }
            } else {
                matchingBank.firstOrNull { it.type != AccountType.CREDIT_CARD }
            }
            return (byType ?: matchingBank.first()).id
        }
        if (parsed.isCreditHint) {
            accounts.firstOrNull { it.type == AccountType.CREDIT_CARD }?.let { return it.id }
        }
        return accounts.firstOrNull { it.type == AccountType.CHECKING_PIX }?.id
            ?: accounts.firstOrNull()?.id
    }

    private fun suggestCategoryId(
        description: String,
        type: TransactionType,
        categories: List<CategoryEntity>
    ): Long? {
        if (type == TransactionType.INCOME) {
            return categories.firstOrNull { normalizeText(it.name).contains("rendimento") }?.id
        }
        val hay = normalizeText(description)
        for ((catName, keywords) in categoryKeywordMap) {
            if (keywords.any { hay.contains(normalizeText(it)) }) {
                categories.firstOrNull { normalizeText(it.name) == normalizeText(catName) }?.let {
                    return it.id
                }
            }
        }
        return null
    }

    private fun normalizeText(input: String): String {
        val decomposed = Normalizer.normalize(input.lowercase(), Normalizer.Form.NFD)
        return decomposed.replace(Regex("""\p{InCombiningDiacriticalMarks}+"""), "")
    }

    private fun sha256(text: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(text.toByteArray())
        return bytes.joinToString("") { "%02x".format(it) }.take(32)
    }
}
