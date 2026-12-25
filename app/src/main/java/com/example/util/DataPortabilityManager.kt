package com.example.util

import com.example.data.model.AccountEntity
import com.example.data.model.AccountType
import com.example.data.model.BillEntity
import com.example.data.model.BudgetEntity
import com.example.data.model.CardBrand
import com.example.data.model.CategoryEntity
import com.example.data.model.CategoryScope
import com.example.data.model.LaunchNature
import com.example.data.model.PiggyBankEntity
import com.example.data.model.PiggyBankEventEntity
import com.example.data.model.RecurrenceEntity
import com.example.data.model.RecurrenceFrequency
import com.example.data.model.SubcategoryEntity
import com.example.data.model.TagEntity
import com.example.data.model.TransactionDisplay
import com.example.data.model.TransactionEntity
import com.example.data.model.TransactionType
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.math.abs

@Serializable
data class JuliusBackupPayload(
    val version: Int = 1,
    val exportedAt: String,
    val accounts: List<BackupAccount> = emptyList(),
    val categories: List<BackupCategory> = emptyList(),
    val subcategories: List<BackupSubcategory> = emptyList(),
    val budgets: List<BackupBudget> = emptyList(),
    val transactions: List<BackupTransaction> = emptyList(),
    val piggyBanks: List<BackupPiggyBank> = emptyList(),
    val piggyEvents: List<BackupPiggyEvent> = emptyList(),
    val bills: List<BackupBill> = emptyList(),
    val recurrences: List<BackupRecurrence> = emptyList(),
    val tags: List<BackupTag> = emptyList()
)

@Serializable
data class BackupAccount(
    val id: Long,
    val name: String,
    val type: String,
    val initialBalanceCents: Long,
    val colorHex: Long,
    val iconKey: String,
    val institution: String,
    val active: Boolean,
    val sortOrder: Int,
    val creditLimitCents: Long,
    val closingDay: Int? = null,
    val dueDay: Int? = null,
    val cardBrand: String = CardBrand.NONE.name,
    val excludeFromBudget: Boolean = false,
    val cardLast4: String = "",
    val billingPixKey: String = "",
    val billingBeneficiaryName: String = "",
    val billingHolderName: String = ""
)

@Serializable
data class BackupCategory(
    val id: Long,
    val name: String,
    val scope: String,
    val colorHex: Long,
    val iconKey: String
)

@Serializable
data class BackupSubcategory(
    val id: Long,
    val categoryId: Long,
    val name: String
)

@Serializable
data class BackupBudget(
    val id: Long,
    val name: String,
    val monthlyLimitCents: Long,
    val colorHex: Long,
    val active: Boolean,
    val categoryId: Long? = null
)

@Serializable
data class BackupTransaction(
    val id: Long,
    val description: String,
    val amountCents: Long,
    val type: String,
    val epochDay: Long,
    val dueEpochDay: Long,
    val isSettled: Boolean,
    val settledEpochDay: Long? = null,
    val launchNature: String = LaunchNature.VARIABLE.name,
    val installmentIndex: Int? = null,
    val installmentTotal: Int? = null,
    val sourceAccountId: Long,
    val destinationAccountId: Long? = null,
    val categoryId: Long? = null,
    val subcategoryId: Long? = null,
    val budgetId: Long? = null,
    val billId: Long? = null,
    val recurrenceId: Long? = null,
    val tagsCsv: String = "",
    val notes: String = "",
    val createdAtMillis: Long = 0L
)

@Serializable
data class BackupPiggyBank(
    val id: Long,
    val name: String,
    val targetAmountCents: Long,
    val currentAmountCents: Long,
    val accountId: Long? = null,
    val targetEpochDay: Long? = null,
    val colorHex: Long,
    val notes: String = "",
    val active: Boolean = true
)

@Serializable
data class BackupPiggyEvent(
    val id: Long,
    val piggyBankId: Long,
    val deltaCents: Long,
    val epochDay: Long,
    val note: String = ""
)

@Serializable
data class BackupBill(
    val id: Long,
    val name: String,
    val minAmountCents: Long,
    val maxAmountCents: Long,
    val nextDueEpochDay: Long,
    val frequency: String,
    val categoryId: Long? = null,
    val defaultAccountId: Long? = null,
    val active: Boolean = true,
    val lastPaidEpochDay: Long? = null,
    val notes: String = ""
)

@Serializable
data class BackupRecurrence(
    val id: Long,
    val title: String,
    val type: String,
    val amountCents: Long,
    val sourceAccountId: Long,
    val destinationAccountId: Long? = null,
    val categoryId: Long? = null,
    val subcategoryId: Long? = null,
    val budgetId: Long? = null,
    val tagsCsv: String = "",
    val frequency: String,
    val nextRunEpochDay: Long,
    val endEpochDay: Long? = null,
    val skippedDaysCsv: String = "",
    val active: Boolean = true,
    val notes: String = ""
)

@Serializable
data class BackupTag(
    val id: Long,
    val name: String,
    val colorHex: Long
)

data class ImportedStatementRow(
    val description: String,
    val amountCents: Long,
    val type: TransactionType,
    val epochDay: Long,
    val notes: String = "",
    val fitId: String? = null
)

data class StatementImportPreviewItem(
    val index: Int,
    val row: ImportedStatementRow,
    val isDuplicate: Boolean,
    val duplicateReason: String? = null,
    val suggestedCategoryName: String? = null
)

data class StatementImportPreview(
    val targetAccountId: Long,
    val targetAccountName: String,
    val isCreditCard: Boolean,
    val items: List<StatementImportPreviewItem>,
    val newCount: Int,
    val duplicateCount: Int
)

data class StatementImportProgress(
    val processed: Int,
    val total: Int,
    val currentDescription: String = ""
)

/**
 * Portabilidade de dados do Julius:
 * - Exportação CSV compatível com Excel Brasil (UTF-8 BOM + separador ';')
 * - Backup completo e restauração em JSON
 * - Importação de extratos/faturas em OFX e CSV (Nubank, Inter e formato padrão BR)
 */
object DataPortabilityManager {

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val isoDateFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd")

    fun exportTransactionsCsv(transactions: List<TransactionDisplay>): String {
        val sb = StringBuilder()
        sb.append('\uFEFF') // UTF-8 BOM para Excel Brasil abrir acentos corretamente
        sb.appendLine("Data;Vencimento;Tipo;Descrição;Valor (R$);Conta;Destino;Categoria;Subcategoria;Status;Natureza;Tags;Observações")
        for (item in transactions) {
            val tx = item.transaction
            val signedAmount = when (tx.type) {
                TransactionType.EXPENSE -> -tx.amountCents
                else -> tx.amountCents
            }
            val amountStr = BrazilianFormatters.centsToInputText(signedAmount).ifBlank { "0,00" }
            val cols = listOf(
                BrazilianFormatters.formatDateBr(tx.epochDay),
                BrazilianFormatters.formatDateBr(tx.dueEpochDay),
                tx.type.labelPt,
                tx.description,
                amountStr,
                item.sourceAccountName,
                item.destinationAccountName.orEmpty(),
                item.categoryName.orEmpty(),
                item.subcategoryName.orEmpty(),
                if (tx.isSettled) "Efetivada" else "Pendente",
                tx.launchNature.labelPt,
                item.tags.joinToString(" ") { "#$it" },
                tx.notes
            )
            sb.appendLine(cols.joinToString(";") { escapeCsvCell(it) })
        }
        return sb.toString()
    }

    private fun escapeCsvCell(raw: String): String {
        val clean = raw.replace("\r\n", " ").replace('\n', ' ')
        return if (clean.contains(';') || clean.contains('"')) {
            "\"${clean.replace("\"", "\"\"")}\""
        } else {
            clean
        }
    }

    fun serializeBackup(
        accounts: List<AccountEntity>,
        categories: List<CategoryEntity>,
        subcategories: List<SubcategoryEntity>,
        budgets: List<BudgetEntity>,
        transactions: List<TransactionEntity>,
        piggyBanks: List<PiggyBankEntity>,
        piggyEvents: List<PiggyBankEventEntity>,
        bills: List<BillEntity>,
        recurrences: List<RecurrenceEntity>,
        tags: List<TagEntity>
    ): String {
        val payload = JuliusBackupPayload(
            version = 1,
            exportedAt = BrazilianFormatters.formatNowTimestampBr(),
            accounts = accounts.map {
                BackupAccount(
                    id = it.id,
                    name = it.name,
                    type = it.type.name,
                    initialBalanceCents = it.initialBalanceCents,
                    colorHex = it.colorHex,
                    iconKey = it.iconKey,
                    institution = it.institution,
                    active = it.active,
                    sortOrder = it.sortOrder,
                    creditLimitCents = it.creditLimitCents,
                    closingDay = it.closingDay,
                    dueDay = it.dueDay,
                    cardBrand = it.cardBrand.name,
                    excludeFromBudget = it.excludeFromBudget,
                    cardLast4 = it.cardLast4,
                    billingPixKey = it.billingPixKey,
                    billingBeneficiaryName = it.billingBeneficiaryName,
                    billingHolderName = it.billingHolderName
                )
            },
            categories = categories.map {
                BackupCategory(it.id, it.name, it.scope.name, it.colorHex, it.iconKey)
            },
            subcategories = subcategories.map {
                BackupSubcategory(it.id, it.categoryId, it.name)
            },
            budgets = budgets.map {
                BackupBudget(it.id, it.name, it.monthlyLimitCents, it.colorHex, it.active, it.categoryId)
            },
            transactions = transactions.map {
                BackupTransaction(
                    it.id, it.description, it.amountCents, it.type.name, it.epochDay, it.dueEpochDay,
                    it.isSettled, it.settledEpochDay, it.launchNature.name, it.installmentIndex,
                    it.installmentTotal, it.sourceAccountId, it.destinationAccountId, it.categoryId,
                    it.subcategoryId, it.budgetId, it.billId, it.recurrenceId, it.tagsCsv, it.notes,
                    it.createdAtMillis
                )
            },
            piggyBanks = piggyBanks.map {
                BackupPiggyBank(
                    it.id, it.name, it.targetAmountCents, it.currentAmountCents,
                    it.accountId, it.targetEpochDay, it.colorHex, it.notes, it.active
                )
            },
            piggyEvents = piggyEvents.map {
                BackupPiggyEvent(it.id, it.piggyBankId, it.deltaCents, it.epochDay, it.note)
            },
            bills = bills.map {
                BackupBill(
                    it.id, it.name, it.minAmountCents, it.maxAmountCents, it.nextDueEpochDay,
                    it.frequency.name, it.categoryId, it.defaultAccountId, it.active, it.lastPaidEpochDay, it.notes
                )
            },
            recurrences = recurrences.map {
                BackupRecurrence(
                    id = it.id,
                    title = it.title,
                    type = it.type.name,
                    amountCents = it.amountCents,
                    sourceAccountId = it.sourceAccountId,
                    destinationAccountId = it.destinationAccountId,
                    categoryId = it.categoryId,
                    subcategoryId = it.subcategoryId,
                    budgetId = it.budgetId,
                    tagsCsv = it.tagsCsv,
                    frequency = it.frequency.name,
                    nextRunEpochDay = it.nextRunEpochDay,
                    endEpochDay = it.endEpochDay,
                    skippedDaysCsv = it.skippedDaysCsv,
                    active = it.active,
                    notes = it.notes
                )
            },
            tags = tags.map { BackupTag(it.id, it.name, it.colorHex) }
        )
        return json.encodeToString(payload)
    }

    fun deserializeBackup(rawJson: String): JuliusBackupPayload {
        return json.decodeFromString(rawJson.trimStart('\uFEFF'))
    }

    fun backupToEntities(payload: JuliusBackupPayload): RestoredBackupEntities {
        return RestoredBackupEntities(
            accounts = payload.accounts.map {
                AccountEntity(
                    id = it.id,
                    name = it.name,
                    type = AccountType.entries.firstOrNull { e -> e.name == it.type } ?: AccountType.CHECKING_PIX,
                    initialBalanceCents = it.initialBalanceCents,
                    colorHex = it.colorHex,
                    iconKey = it.iconKey,
                    institution = it.institution,
                    active = it.active,
                    sortOrder = it.sortOrder,
                    creditLimitCents = it.creditLimitCents,
                    closingDay = it.closingDay,
                    dueDay = it.dueDay,
                    cardBrand = CardBrand.entries.firstOrNull { b -> b.name == it.cardBrand } ?: CardBrand.NONE,
                    excludeFromBudget = it.excludeFromBudget,
                    cardLast4 = it.cardLast4,
                    billingPixKey = it.billingPixKey,
                    billingBeneficiaryName = it.billingBeneficiaryName,
                    billingHolderName = it.billingHolderName
                )
            },
            categories = payload.categories.map {
                CategoryEntity(
                    id = it.id,
                    name = it.name,
                    scope = CategoryScope.entries.firstOrNull { s -> s.name == it.scope } ?: CategoryScope.EXPENSE,
                    colorHex = it.colorHex,
                    iconKey = it.iconKey
                )
            },
            subcategories = payload.subcategories.map { SubcategoryEntity(it.id, it.categoryId, it.name) },
            budgets = payload.budgets.map {
                BudgetEntity(it.id, it.name, it.monthlyLimitCents, it.colorHex, it.active, it.categoryId)
            },
            transactions = payload.transactions.map {
                TransactionEntity(
                    id = it.id,
                    description = it.description,
                    amountCents = it.amountCents,
                    type = TransactionType.entries.firstOrNull { t -> t.name == it.type } ?: TransactionType.EXPENSE,
                    epochDay = it.epochDay,
                    dueEpochDay = it.dueEpochDay,
                    isSettled = it.isSettled,
                    settledEpochDay = it.settledEpochDay,
                    launchNature = LaunchNature.entries.firstOrNull { n -> n.name == it.launchNature } ?: LaunchNature.VARIABLE,
                    installmentIndex = it.installmentIndex,
                    installmentTotal = it.installmentTotal,
                    sourceAccountId = it.sourceAccountId,
                    destinationAccountId = it.destinationAccountId,
                    categoryId = it.categoryId,
                    subcategoryId = it.subcategoryId,
                    budgetId = it.budgetId,
                    billId = it.billId,
                    recurrenceId = it.recurrenceId,
                    tagsCsv = it.tagsCsv,
                    notes = it.notes,
                    createdAtMillis = it.createdAtMillis
                )
            },
            piggyBanks = payload.piggyBanks.map {
                PiggyBankEntity(
                    it.id, it.name, it.targetAmountCents, it.currentAmountCents,
                    it.accountId, it.targetEpochDay, it.colorHex, it.notes, it.active
                )
            },
            piggyEvents = payload.piggyEvents.map {
                PiggyBankEventEntity(it.id, it.piggyBankId, it.deltaCents, it.epochDay, it.note)
            },
            bills = payload.bills.map {
                BillEntity(
                    it.id, it.name, it.minAmountCents, it.maxAmountCents, it.nextDueEpochDay,
                    RecurrenceFrequency.entries.firstOrNull { f -> f.name == it.frequency } ?: RecurrenceFrequency.MONTHLY,
                    it.categoryId, it.defaultAccountId, it.active, it.lastPaidEpochDay, it.notes
                )
            },
            recurrences = payload.recurrences.map {
                RecurrenceEntity(
                    id = it.id,
                    title = it.title,
                    type = TransactionType.entries.firstOrNull { t -> t.name == it.type } ?: TransactionType.EXPENSE,
                    amountCents = it.amountCents,
                    sourceAccountId = it.sourceAccountId,
                    destinationAccountId = it.destinationAccountId,
                    categoryId = it.categoryId,
                    subcategoryId = it.subcategoryId,
                    budgetId = it.budgetId,
                    tagsCsv = it.tagsCsv,
                    frequency = RecurrenceFrequency.entries.firstOrNull { f -> f.name == it.frequency } ?: RecurrenceFrequency.MONTHLY,
                    nextRunEpochDay = it.nextRunEpochDay,
                    endEpochDay = it.endEpochDay,
                    skippedDaysCsv = it.skippedDaysCsv,
                    active = it.active,
                    notes = it.notes
                )
            },
            tags = payload.tags.map { TagEntity(it.id, it.name, it.colorHex) }
        )
    }

    /**
     * Detecta automaticamente OFX ou CSV (Nubank, Inter, ou extrato BR) e converte em lançamentos.
     */
    fun parseStatementFile(content: String, isCreditCardTarget: Boolean = false): List<ImportedStatementRow> {
        val cleaned = content.trimStart('\uFEFF').trim()
        if (cleaned.isEmpty()) return emptyList()
        return if (cleaned.contains("<STMTTRN>", ignoreCase = true) || cleaned.contains("OFXHEADER", ignoreCase = true)) {
            parseOfx(cleaned, isCreditCardTarget)
        } else {
            parseCsv(cleaned, isCreditCardTarget)
        }
    }

    fun parseOfx(content: String, isCreditCardTarget: Boolean = false): List<ImportedStatementRow> {
        val blocks = Regex("""<STMTTRN>(.*?)</STMTTRN>""", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
            .findAll(content)
            .map { it.groupValues[1] }
            .toList()
            .ifEmpty {
                // Alguns bancos BR geram OFX SGML sem tag de fechamento </STMTTRN>
                content.split(Regex("""<STMTTRN>""", RegexOption.IGNORE_CASE)).drop(1)
            }

        val rows = mutableListOf<ImportedStatementRow>()
        for (block in blocks) {
            val dateRaw = extractOfxTag(block, "DTPOSTED")?.take(8) ?: continue
            val epochDay = parseOfxDate(dateRaw) ?: continue
            val amountRaw = extractOfxTag(block, "TRNAMT") ?: continue
            val signedCents = BrazilianFormatters.parseBrlToCents(amountRaw) ?: continue
            if (signedCents == 0L) continue
            val memo = extractOfxTag(block, "MEMO")
                ?: extractOfxTag(block, "NAME")
                ?: "Lançamento OFX"
            val trnType = extractOfxTag(block, "TRNTYPE").orEmpty().uppercase()
            val fitId = extractOfxTag(block, "FITID")?.trim()?.takeIf { it.isNotBlank() }
            val txType = when {
                isCreditCardTarget && signedCents > 0L && trnType != "CREDIT" -> TransactionType.EXPENSE
                signedCents > 0L -> TransactionType.INCOME
                else -> TransactionType.EXPENSE
            }
            val notes = if (fitId != null) {
                "Importado via OFX ${fitIdTag(fitId)}"
            } else {
                "Importado via OFX"
            }
            rows.add(
                ImportedStatementRow(
                    description = memo.trim().take(160),
                    amountCents = abs(signedCents),
                    type = txType,
                    epochDay = epochDay,
                    notes = notes,
                    fitId = fitId
                )
            )
        }
        return rows
    }

    fun fitIdTag(fitId: String): String = "[FITID:${fitId.trim()}]"

    fun extractFitIdFromNotes(notes: String): String? {
        val match = Regex("""\[FITID:([^\]]+)]""").find(notes)
        return match?.groupValues?.getOrNull(1)?.trim()?.takeIf { it.isNotBlank() }
    }

    fun buildStatementFingerprint(
        accountId: Long,
        epochDay: Long,
        amountCents: Long,
        type: TransactionType,
        description: String
    ): String {
        val normalizedDesc = description
            .lowercase()
            .replace(Regex("""\s+"""), " ")
            .trim()
        return "$accountId|$epochDay|$amountCents|${type.name}|$normalizedDesc"
    }

    private fun extractOfxTag(block: String, tag: String): String? {
        val regex = Regex("""<$tag>([^\r\n<]+)""", RegexOption.IGNORE_CASE)
        return regex.find(block)?.groupValues?.getOrNull(1)?.trim()
    }

    private fun parseOfxDate(yyyymmdd: String): Long? {
        if (yyyymmdd.length < 8) return null
        return runCatching {
            val y = yyyymmdd.substring(0, 4).toInt()
            val m = yyyymmdd.substring(4, 6).toInt()
            val d = yyyymmdd.substring(6, 8).toInt()
            LocalDate.of(y, m, d).toEpochDay()
        }.getOrNull()
    }

    fun parseCsv(content: String, isCreditCardTarget: Boolean = false): List<ImportedStatementRow> {
        val lines = content.lines().map { it.trim() }.filter { it.isNotEmpty() }
        if (lines.size < 2) return emptyList()

        val delimiter = if (lines.take(5).any { it.count { c -> c == ';' } >= 2 }) ';' else ','

        // Encontra a linha de cabeçalho (Inter inclui linhas de metadados antes do cabeçalho)
        var headerIndex = 0
        for (i in lines.indices.take(10)) {
            val low = lines[i].lowercase()
            if ((low.contains("data") || low.contains("date")) &&
                (low.contains("valor") || low.contains("amount") || low.contains("descri") || low.contains("title"))
            ) {
                headerIndex = i
                break
            }
        }

        val headers = splitCsvLine(lines[headerIndex], delimiter).map { it.lowercase().trim() }
        val dateCol = headers.indexOfFirst { it.contains("data") || it == "date" }.takeIf { it >= 0 } ?: 0
        val descCol = headers.indexOfFirst {
            it.contains("descri") || it.contains("hist") || it == "title" || it.contains("estabelecimento") || it.contains("lançamento")
        }.takeIf { it >= 0 } ?: 1
        val amountCol = headers.indexOfFirst { it.contains("valor") || it == "amount" }.takeIf { it >= 0 } ?: (headers.size - 1)
        val isNubankCardHeader = headers.contains("title") && headers.contains("amount") && headers.contains("date")

        val rows = mutableListOf<ImportedStatementRow>()
        for (line in lines.drop(headerIndex + 1)) {
            val cols = splitCsvLine(line, delimiter)
            if (cols.size <= maxOf(dateCol, descCol, amountCol)) continue
            val epochDay = parseFlexibleDate(cols[dateCol]) ?: continue
            val signedCents = BrazilianFormatters.parseBrlToCents(cols[amountCol]) ?: continue
            if (signedCents == 0L) continue
            val desc = cols[descCol].trim().ifBlank { "Lançamento CSV" }

            // No CSV de fatura do Nubank, despesas vêm positivas e pagamentos/estornos negativos
            val txType = when {
                isNubankCardHeader || (isCreditCardTarget && !cols[amountCol].trim().startsWith("-")) -> {
                    if (signedCents > 0L) TransactionType.EXPENSE else TransactionType.INCOME
                }
                signedCents < 0L -> TransactionType.EXPENSE
                else -> TransactionType.INCOME
            }
            rows.add(
                ImportedStatementRow(
                    description = desc.take(160),
                    amountCents = abs(signedCents),
                    type = txType,
                    epochDay = epochDay,
                    notes = "Importado via CSV"
                )
            )
        }
        return rows
    }

    private fun parseFlexibleDate(raw: String): Long? {
        val clean = raw.trim().take(10)
        BrazilianFormatters.parseDateBrToEpochDay(clean)?.let { return it }
        return runCatching { LocalDate.parse(clean, isoDateFormatter).toEpochDay() }.getOrNull()
    }

    private fun splitCsvLine(line: String, delimiter: Char): List<String> {
        val out = mutableListOf<String>()
        val cur = StringBuilder()
        var inQuotes = false
        for (ch in line) {
            when {
                ch == '"' -> inQuotes = !inQuotes
                ch == delimiter && !inQuotes -> {
                    out.add(cur.toString().trim())
                    cur.clear()
                }
                else -> cur.append(ch)
            }
        }
        out.add(cur.toString().trim())
        return out
    }
}

data class RestoredBackupEntities(
    val accounts: List<AccountEntity>,
    val categories: List<CategoryEntity>,
    val subcategories: List<SubcategoryEntity>,
    val budgets: List<BudgetEntity>,
    val transactions: List<TransactionEntity>,
    val piggyBanks: List<PiggyBankEntity>,
    val piggyEvents: List<PiggyBankEventEntity>,
    val bills: List<BillEntity>,
    val recurrences: List<RecurrenceEntity>,
    val tags: List<TagEntity>
)
