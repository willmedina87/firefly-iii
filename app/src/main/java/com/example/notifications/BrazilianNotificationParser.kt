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
    val dedupHash: String,
    val cardLast4: String? = null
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

    private val cardLast4Regex = Regex(
        """(?:cart[aã]o(?:\s+de\s+(?:cr[eé]dito|d[eé]bito))?(?:\s+com)?\s+final\s+|com\s+final\s+|final\s+|cart[aã]o\s+\*+)(\d{4})\b""",
        RegexOption.IGNORE_CASE
    )

    private val merchantPatterns = listOf(
        // Nubank / Inter / Itaú / Bradesco / BB / C6 / Santander / Caixa:
        // "Compra de R$ 7,94 APROVADA em Uber UBER * PENDING para o cartão com final 1340."
        // "Compra aprovada no crédito em Padaria Central de R$ 25,00"
        Regex("""(?:compra(?:\s+no\s+cr[eé]dito|\s+no\s+d[eé]bito|\s+aprovada|\s+realizada)?(?:\s+no\s+valor)?(?:\s+de\s+R\$\s*[\d.,]+)?(?:\s+aprovada|\s+realizada|\s+autorizada)?\s+(?:em|no|na)\s+)([^;\n\r]+)""", RegexOption.IGNORE_CASE),
        Regex("""(?:voc[eê]\s+gastou\s+R\$\s*[\d.,]+\s+(?:em|no|na)\s+)([^;\n\r]+)""", RegexOption.IGNORE_CASE),
        Regex("""(?:gasto\s+(?:de\s+R\$\s*[\d.,]+\s+)?(?:em|no|na)\s+)([^;\n\r]+)""", RegexOption.IGNORE_CASE),
        Regex("""(?:d[eé]bito\s+(?:realizado\s+)?(?:de\s+R\$\s*[\d.,]+\s+)?(?:em|no|na)\s+)([^;\n\r]+)""", RegexOption.IGNORE_CASE),
        Regex("""(?:pix\s+(?:enviado|realizado|transferido)(?:\s+de\s+R\$\s*[\d.,]+)?\s+para\s+)([^;\n\r]+)""", RegexOption.IGNORE_CASE),
        Regex("""(?:voc[eê]\s+enviou\s+(?:um\s+pix\s+|uma\s+transfer[eê]ncia\s+)?(?:de\s+R\$\s*[\d.,]+\s+)?para\s+)([^;\n\r]+)""", RegexOption.IGNORE_CASE),
        Regex("""(?:pix\s+recebido(?:\s+de\s+R\$\s*[\d.,]+)?\s+de\s+)([^;\n\r]+)""", RegexOption.IGNORE_CASE),
        Regex("""(?:voc[eê]\s+recebeu\s+(?:um\s+pix\s+|uma\s+transfer[eê]ncia\s+)?(?:de\s+R\$\s*[\d.,]+\s+)?de\s+)([^;\n\r]+)""", RegexOption.IGNORE_CASE),
        Regex("""(?:pagamento(?:\s+aprovado|\s+realizado)?(?:\s+de\s+R\$\s*[\d.,]+)?\s+(?:em|para|no|na)\s+)([^;\n\r]+)""", RegexOption.IGNORE_CASE),
        Regex("""(?:estabelecimento|local)[:\s]+([^;\n\r]+)""", RegexOption.IGNORE_CASE),
        // Fallback genérico: "... aprovada em <Estabelecimento>" ou "R$ X em <Estabelecimento>"
        Regex("""(?:(?:aprovad[ao]|realizad[ao]|autorizad[ao])\s+(?:em|no|na)\s+)([^;\n\r]+)""", RegexOption.IGNORE_CASE),
        Regex("""(?:R\$\s*[\d.,]+\s+(?:em|no|na|para)\s+)([^;\n\r]+)""", RegexOption.IGNORE_CASE)
    )

    private val trailingBoilerplateRegex = Regex(
        """\s+(?:para\s+o\s+cart[aã]o|no\s+cart[aã]o|com\s+o\s+cart[aã]o|usando\s+o\s+cart[aã]o|cart[aã]o\s+(?:de\s+)?(?:cr[eé]dito|d[eé]bito|final|\*+)|com\s+final\s+\d{4}|final\s+\d{4}|no\s+valor|de\s+R\$|em\s+\d+\s*x\b|parcelad[ao]|via\s+pix|pelo\s+app|em\s+\d{2}/\d{2}).*$""",
        RegexOption.IGNORE_CASE
    )

    private val gatewayPrefixRegex = Regex(
        """^(?:pag\*|mp\s*\*|mercadopago\*|ifd\*|ec\s*\*|ebn\*|pp\s*\*|dl\s*\*|pg\s*\*|sq\s*\*|sumup\s*\*|stone\s*\*|cielo\s*\*|rede\s*\*)\s*""",
        RegexOption.IGNORE_CASE
    )

    private val trailingNoiseTokensRegex = Regex(
        """(?:\s*\*+\s*pending|\s+pending|\s+s\.?a\.?|\s+s/a|\s+ltda\.?|\s+eireli|\s+me)\s*$""",
        RegexOption.IGNORE_CASE
    )

    private val genericTitleKeywords = listOf(
        "compra no credito aprovada",
        "compra no debito aprovada",
        "compra aprovada",
        "compra realizada",
        "compra autorizada",
        "notificacao de compra",
        "pix enviado",
        "pix recebido",
        "pix realizado",
        "transferencia enviada",
        "transferencia recebida",
        "pagamento aprovado",
        "pagamento realizado"
    )

    private val lowercaseConnectors = setOf(
        "de", "da", "do", "das", "dos", "e", "em", "na", "no", "nas", "nos", "para", "com", "por", "a", "o"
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
        "Saúde" to listOf("farmacia", "drogasil", "droga raia", "raia drogasil", "pague menos", "drogaria", "clinica", "hospital", "laboratorio", "exame"),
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

    fun extractCardLast4(text: String): String? {
        return cardLast4Regex.find(text)?.groupValues?.getOrNull(1)?.takeIf { it.length == 4 }
    }

    fun buildAutoTags(rawTitle: String, rawBody: String, installments: Int): List<String> {
        val combined = "$rawTitle $rawBody"
        return buildList {
            if (combined.contains("pix", ignoreCase = true)) {
                add("pix")
            }
            if (installments > 1) {
                add("parcelado")
            }
            extractCardLast4(combined)?.let { last4 ->
                add("final$last4")
            }
        }.distinct()
    }

    fun isGenericDescription(description: String): Boolean {
        val norm = normalizeText(description)
        if (norm.isBlank()) return true
        return genericTitleKeywords.any { norm == it || norm.startsWith("$it ") }
    }

    fun cleanMerchantName(raw: String): String {
        var text = raw
            // Reúne palavras hifenizadas por quebra de linha (ex.: "RES-\nTAURANTE")
            .replace(Regex("""-\s*[\r\n]+\s*"""), "")
            .replace(Regex("""[\r\n]+"""), " ")
            .replace(trailingBoilerplateRegex, "")
            .trim(' ', '-', ':', '.', ',', ';', '*')

        // Remove prefixos comuns de maquininhas/gateways (PAG*, MP*, IFD*, etc.)
        text = text.replace(gatewayPrefixRegex, "")

        // Remove ruídos finais (* PENDING, SA, LTDA, etc.) iterativamente
        var previous: String
        do {
            previous = text
            text = text.replace(trailingNoiseTokensRegex, "").trim(' ', '-', ':', '.', ',', ';', '*')
        } while (text != previous && text.isNotEmpty())

        // Substitui asteriscos soltos no meio por espaço e normaliza espaços
        text = text
            .replace('*', ' ')
            .replace(Regex("""\s+"""), " ")
            .trim(' ', '-', ':', '.', ',')

        if (text.isEmpty()) return ""

        // Remove palavras repetidas consecutivamente ignorando caixa (ex.: "Uber UBER" -> "Uber")
        val rawWords = text.split(" ").filter { it.isNotBlank() }
        val dedupedWords = mutableListOf<String>()
        for (word in rawWords) {
            val prevWord = dedupedWords.lastOrNull()
            if (prevWord == null || !normalizeText(prevWord).equals(normalizeText(word), ignoreCase = true)) {
                dedupedWords.add(word)
            }
        }

        // Aplica capitalização legível em PT-BR (Title Case) mantendo siglas/marcas curtas e preposições
        val formatted = dedupedWords.mapIndexed { idx, word ->
            val lower = word.lowercase()
            when {
                idx > 0 && lower in lowercaseConnectors -> lower
                word.contains('&') && word.length <= 4 -> word.uppercase()
                word.all { it.isDigit() } -> word
                word.any { it.isLowerCase() } && word.any { it.isUpperCase() } -> word
                else -> lower.replaceFirstChar { ch -> ch.titlecase() }
            }
        }.joinToString(" ")

        return formatted.take(80)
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
        val cardLast4 = extractCardLast4(combined)
        val description = extractDescription(source, rawTitle, rawBody, type)
        val dedupHash = sha256(
            "${source.key}|$amountCents|${type.name}|${normalizeText(description)}|${cardLast4.orEmpty()}"
        )

        return ParsedBankNotification(
            description = description,
            amountCents = amountCents,
            type = type,
            installments = installments,
            isCreditHint = isCreditHint,
            dedupHash = dedupHash,
            cardLast4 = cardLast4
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

        val last4AccountId = parsed.cardLast4?.let { last4 ->
            accounts.firstOrNull { acc ->
                acc.active && acc.type == AccountType.CREDIT_CARD && acc.cardLast4.trim() == last4
            }?.id
        }
        val ruleAccountId = matchedRule?.accountId?.takeIf { id -> accounts.any { it.id == id } }
        val ruleCategoryId = matchedRule?.categoryId?.takeIf { id -> categories.any { it.id == id } }

        val suggestedAccountId = last4AccountId ?: ruleAccountId ?: suggestAccountId(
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
        val normalizedBody = rawBody
            .replace(Regex("""-\s*[\r\n]+\s*"""), "")
            .replace(Regex("""[\r\n]+"""), " ")
            .trim()
        val searchTargets = listOf(normalizedBody, "${rawTitle.trim()} $normalizedBody".trim())
            .filter { it.isNotBlank() }

        for (target in searchTargets) {
            for (pattern in merchantPatterns) {
                val m = pattern.find(target)
                val rawCandidate = m?.groupValues?.getOrNull(1).orEmpty()
                if (rawCandidate.isNotBlank()) {
                    val cleaned = cleanMerchantName(rawCandidate)
                    if (cleaned.length >= 2 && !isGenericDescription(cleaned)) {
                        return cleaned
                    }
                }
            }
        }

        val cleanTitle = rawTitle.trim()
        if (
            cleanTitle.isNotBlank() &&
            !cleanTitle.equals(source.displayName, ignoreCase = true) &&
            !isGenericDescription(cleanTitle)
        ) {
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
        parsed.cardLast4?.let { last4 ->
            accounts.firstOrNull { acc ->
                acc.active && acc.type == AccountType.CREDIT_CARD && acc.cardLast4.trim() == last4
            }?.let { return it.id }
        }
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
