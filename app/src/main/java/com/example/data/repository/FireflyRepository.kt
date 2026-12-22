package com.example.data.repository

import android.content.Context
import com.example.data.local.FireflyDatabase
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
import com.example.data.model.SubcategoryEntity
import com.example.data.model.TagEntity
import com.example.data.model.TransactionEntity
import com.example.data.model.TransactionType
import com.example.util.BrazilianFormatters
import kotlinx.coroutines.flow.Flow

class FireflyRepository(
    private val context: Context,
    private val db: FireflyDatabase
) {
    private val prefs = context.getSharedPreferences("firefly_brasil_prefs", Context.MODE_PRIVATE)

    val accounts: Flow<List<AccountEntity>> = db.accountDao().observeAll()
    val categories: Flow<List<CategoryEntity>> = db.categoryDao().observeAll()
    val subcategories: Flow<List<SubcategoryEntity>> = db.subcategoryDao().observeAll()
    val budgets: Flow<List<BudgetEntity>> = db.budgetDao().observeAll()
    val transactions: Flow<List<TransactionEntity>> = db.transactionDao().observeAll()
    val piggyBanks: Flow<List<PiggyBankEntity>> = db.piggyBankDao().observeAll()
    val piggyBankEvents: Flow<List<PiggyBankEventEntity>> = db.piggyBankDao().observeAllEvents()
    val bills: Flow<List<BillEntity>> = db.billDao().observeAll()
    val recurrences: Flow<List<RecurrenceEntity>> = db.recurrenceDao().observeAll()
    val tags: Flow<List<TagEntity>> = db.tagDao().observeAll()

    private data class PdfCategoryPreset(
        val name: String,
        val scope: CategoryScope,
        val colorHex: Long,
        val iconKey: String,
        val subcategories: List<String>
    )

    private val pdfCategoryPresets = listOf(
        PdfCategoryPreset(
            name = "Alimentação",
            scope = CategoryScope.EXPENSE,
            colorHex = 0xFFEA580C,
            iconKey = "restaurant",
            subcategories = listOf("Almoço", "Lanche", "Outros")
        ),
        PdfCategoryPreset(
            name = "Moradia",
            scope = CategoryScope.EXPENSE,
            colorHex = 0xFF7C3AED,
            iconKey = "home",
            subcategories = listOf(
                "Mercado", "Feira", "Bazar", "Água", "Aluguel",
                "Energia", "Eletrodomésticos", "Eletrônicos", "Júnior", "Outros"
            )
        ),
        PdfCategoryPreset(
            name = "Carro",
            scope = CategoryScope.EXPENSE,
            colorHex = 0xFF2563EB,
            iconKey = "directions_car",
            subcategories = listOf("Combustível", "Estacionamento", "Manutenção", "Seguro", "Outros")
        ),
        PdfCategoryPreset(
            name = "Transporte",
            scope = CategoryScope.EXPENSE,
            colorHex = 0xFF0284C7,
            iconKey = "directions_car",
            subcategories = listOf("Uber", "Ônibus", "Outros")
        ),
        PdfCategoryPreset(
            name = "Saúde",
            scope = CategoryScope.EXPENSE,
            colorHex = 0xFFDC2626,
            iconKey = "local_hospital",
            subcategories = listOf("Remédios", "Cosméticos", "Estética", "Vacina", "Outros")
        ),
        PdfCategoryPreset(
            name = "Serviços",
            scope = CategoryScope.EXPENSE,
            colorHex = 0xFF0891B2,
            iconKey = "bolt",
            subcategories = listOf("Streaming", "Música", "Google", "Telefonia", "Internet", "Outros")
        ),
        PdfCategoryPreset(
            name = "Educação",
            scope = CategoryScope.EXPENSE,
            colorHex = 0xFF4F46E5,
            iconKey = "school",
            subcategories = listOf("Curso", "Material", "Outros")
        ),
        PdfCategoryPreset(
            name = "Vestuário",
            scope = CategoryScope.EXPENSE,
            colorHex = 0xFFDB2777,
            iconKey = "shopping_bag",
            subcategories = listOf("Roupa", "Calçados", "Outros")
        ),
        PdfCategoryPreset(
            name = "Lazer",
            scope = CategoryScope.EXPENSE,
            colorHex = 0xFFCA8A04,
            iconKey = "movie",
            subcategories = listOf("Outros")
        ),
        PdfCategoryPreset(
            name = "Outros",
            scope = CategoryScope.EXPENSE,
            colorHex = 0xFF64748B,
            iconKey = "category",
            subcategories = listOf("Presentes", "Outros")
        ),
        PdfCategoryPreset(
            name = "Rendimentos",
            scope = CategoryScope.INCOME,
            colorHex = 0xFF0B6E53,
            iconKey = "work",
            subcategories = listOf("Salário", "Reembolsos", "Outros")
        )
    )

    suspend fun initializeBrazilianPresetsIfNeeded() {
        val accountsSeeded = prefs.getBoolean(KEY_PRESETS_SEEDED, false)
        if (!accountsSeeded && db.accountDao().count() == 0) {
            db.accountDao().insertAll(
                listOf(
                    AccountEntity(
                        name = "Minha Conta Corrente",
                        type = AccountType.CHECKING_PIX,
                        initialBalanceCents = 0L,
                        colorHex = 0xFF0B6E53,
                        iconKey = "pix",
                        institution = "Conta Principal / Pix",
                        sortOrder = 0
                    ),
                    AccountEntity(
                        name = "Nubank",
                        type = AccountType.CREDIT_CARD,
                        initialBalanceCents = 0L,
                        colorHex = CardBrand.NUBANK.brandColorHex,
                        iconKey = "credit_card",
                        institution = "Nubank",
                        sortOrder = 1,
                        creditLimitCents = 500_000L, // R$ 5.000,00 editável
                        closingDay = 1,
                        dueDay = 8,
                        cardBrand = CardBrand.NUBANK
                    ),
                    AccountEntity(
                        name = "Inter",
                        type = AccountType.CREDIT_CARD,
                        initialBalanceCents = 0L,
                        colorHex = CardBrand.INTER.brandColorHex,
                        iconKey = "credit_card",
                        institution = "Banco Inter",
                        sortOrder = 2,
                        creditLimitCents = 300_000L, // R$ 3.000,00 editável
                        closingDay = 3,
                        dueDay = 10,
                        cardBrand = CardBrand.INTER
                    ),
                    AccountEntity(
                        name = "Carteira (Dinheiro)",
                        type = AccountType.CASH,
                        initialBalanceCents = 0L,
                        colorHex = 0xFFD97706,
                        iconKey = "wallet",
                        institution = "Espécie",
                        sortOrder = 3
                    ),
                    AccountEntity(
                        name = "Poupança / Reserva",
                        type = AccountType.SAVINGS,
                        initialBalanceCents = 0L,
                        colorHex = 0xFF0284C7,
                        iconKey = "savings",
                        institution = "Reserva",
                        sortOrder = 4
                    )
                )
            )
            prefs.edit().putBoolean(KEY_PRESETS_SEEDED, true).apply()
        }

        // Apply exact PDF category + subcategory structure once
        val pdfTaxonomyApplied = prefs.getBoolean(KEY_PDF_TAXONOMY_V2, false)
        if (!pdfTaxonomyApplied) {
            val hasTransactions = db.transactionDao().count() > 0
            if (!hasTransactions) {
                // Clean adoption of exact PDF categories & subcategories
                db.subcategoryDao().deleteAll()
                db.categoryDao().deleteAll()
            }
            for (preset in pdfCategoryPresets) {
                val existing = db.categoryDao().findByName(preset.name)
                val catId = existing?.id ?: db.categoryDao().insert(
                    CategoryEntity(
                        name = preset.name,
                        scope = preset.scope,
                        colorHex = preset.colorHex,
                        iconKey = preset.iconKey
                    )
                )
                val existingSubs = db.subcategoryDao().getByCategoryOnce(catId)
                    .map { it.name.lowercase() }
                    .toSet()
                val missingSubs = preset.subcategories
                    .filter { it.lowercase() !in existingSubs }
                    .map { subName -> SubcategoryEntity(categoryId = catId, name = subName) }
                if (missingSubs.isNotEmpty()) {
                    db.subcategoryDao().insertAll(missingSubs)
                }
            }
            prefs.edit().putBoolean(KEY_PDF_TAXONOMY_V2, true).apply()
        }

        if (db.tagDao().count() == 0) {
            db.tagDao().insertAll(
                listOf(
                    TagEntity(name = "pix", colorHex = 0xFF0B6E53),
                    TagEntity(name = "fixo", colorHex = 0xFF2563EB),
                    TagEntity(name = "parcelado", colorHex = 0xFF7C3AED),
                    TagEntity(name = "essencial", colorHex = 0xFFD97706),
                    TagEntity(name = "reembolso", colorHex = 0xFF0891B2)
                )
            )
        }
    }

    suspend fun processDueRecurrences(): Int {
        val today = BrazilianFormatters.currentEpochDay()
        val dueList = db.recurrenceDao().getDueRecurrences(today)
        var createdCount = 0
        for (recurrence in dueList) {
            var nextDay = recurrence.nextRunEpochDay
            var guard = 0
            while (nextDay <= today && guard < 12) {
                db.transactionDao().insert(
                    TransactionEntity(
                        description = recurrence.title,
                        amountCents = recurrence.amountCents,
                        type = recurrence.type,
                        epochDay = nextDay,
                        dueEpochDay = nextDay,
                        isSettled = true,
                        settledEpochDay = nextDay,
                        launchNature = LaunchNature.FIXED,
                        sourceAccountId = recurrence.sourceAccountId,
                        destinationAccountId = recurrence.destinationAccountId,
                        categoryId = recurrence.categoryId,
                        budgetId = recurrence.budgetId,
                        recurrenceId = recurrence.id,
                        tagsCsv = recurrence.tagsCsv,
                        notes = recurrence.notes.ifBlank { "Lançamento recorrente automático" }
                    )
                )
                ensureTagsExist(BrazilianFormatters.parseTagsCsv(recurrence.tagsCsv))
                nextDay = recurrence.frequency.nextEpochDay(nextDay)
                createdCount++
                guard++
            }
            db.recurrenceDao().update(recurrence.copy(nextRunEpochDay = nextDay))
        }
        return createdCount
    }

    suspend fun saveAccount(account: AccountEntity) {
        if (account.id == 0L) db.accountDao().insert(account) else db.accountDao().update(account)
    }

    suspend fun deleteAccount(account: AccountEntity) {
        db.accountDao().delete(account)
    }

    suspend fun saveCategory(category: CategoryEntity): Long {
        return if (category.id == 0L) {
            db.categoryDao().insert(category)
        } else {
            db.categoryDao().update(category)
            category.id
        }
    }

    suspend fun deleteCategory(category: CategoryEntity) {
        db.subcategoryDao().deleteByCategoryId(category.id)
        db.categoryDao().delete(category)
    }

    suspend fun saveSubcategory(subcategory: SubcategoryEntity): Long {
        return if (subcategory.id == 0L) {
            db.subcategoryDao().insert(subcategory)
        } else {
            db.subcategoryDao().update(subcategory)
            subcategory.id
        }
    }

    suspend fun deleteSubcategory(subcategory: SubcategoryEntity) {
        db.subcategoryDao().delete(subcategory)
    }

    suspend fun saveBudget(budget: BudgetEntity) {
        if (budget.id == 0L) db.budgetDao().insert(budget) else db.budgetDao().update(budget)
    }

    suspend fun deleteBudget(budget: BudgetEntity) {
        db.budgetDao().delete(budget)
    }

    suspend fun saveTransaction(transaction: TransactionEntity, installmentCount: Int = 1) {
        val parsedTags = BrazilianFormatters.parseTagsCsv(transaction.tagsCsv)
        val encodedTags = BrazilianFormatters.encodeTagsCsv(parsedTags)
        val cleanTransaction = transaction.copy(tagsCsv = encodedTags)

        if (cleanTransaction.id == 0L && cleanTransaction.launchNature == LaunchNature.INSTALLMENT && installmentCount > 1) {
            val batch = (1..installmentCount).map { idx ->
                val dueForInstallment = BrazilianFormatters.addMonthsEpochDay(cleanTransaction.dueEpochDay, idx - 1)
                val settledThis = idx == 1 && cleanTransaction.isSettled
                cleanTransaction.copy(
                    id = 0L,
                    description = "${cleanTransaction.description} $idx/$installmentCount",
                    dueEpochDay = dueForInstallment,
                    isSettled = settledThis,
                    settledEpochDay = if (settledThis) (cleanTransaction.settledEpochDay ?: cleanTransaction.epochDay) else null,
                    installmentIndex = idx,
                    installmentTotal = installmentCount,
                    createdAtMillis = System.currentTimeMillis() + idx
                )
            }
            db.transactionDao().insertAll(batch)
        } else if (cleanTransaction.id == 0L) {
            db.transactionDao().insert(cleanTransaction)
        } else {
            db.transactionDao().update(cleanTransaction)
        }
        ensureTagsExist(parsedTags)
    }

    suspend fun toggleTransactionSettled(transaction: TransactionEntity) {
        val nextSettled = !transaction.isSettled
        db.transactionDao().update(
            transaction.copy(
                isSettled = nextSettled,
                settledEpochDay = if (nextSettled) BrazilianFormatters.currentEpochDay() else null
            )
        )
    }

    suspend fun deleteTransaction(transaction: TransactionEntity) {
        db.transactionDao().delete(transaction)
    }

    suspend fun savePiggyBank(piggyBank: PiggyBankEntity) {
        if (piggyBank.id == 0L) db.piggyBankDao().insert(piggyBank) else db.piggyBankDao().update(piggyBank)
    }

    suspend fun deletePiggyBank(piggyBank: PiggyBankEntity) {
        db.piggyBankDao().deleteEventsForPiggyBank(piggyBank.id)
        db.piggyBankDao().delete(piggyBank)
    }

    suspend fun adjustPiggyBankAmount(piggyBank: PiggyBankEntity, deltaCents: Long, note: String) {
        val newAmount = (piggyBank.currentAmountCents + deltaCents).coerceAtLeast(0L)
        val actualDelta = newAmount - piggyBank.currentAmountCents
        db.piggyBankDao().update(piggyBank.copy(currentAmountCents = newAmount))
        if (actualDelta != 0L) {
            db.piggyBankDao().insertEvent(
                PiggyBankEventEntity(
                    piggyBankId = piggyBank.id,
                    deltaCents = actualDelta,
                    epochDay = BrazilianFormatters.currentEpochDay(),
                    note = note.ifBlank { if (actualDelta > 0) "Aporte no cofrinho" else "Resgate do cofrinho" }
                )
            )
        }
    }

    suspend fun saveBill(bill: BillEntity) {
        if (bill.id == 0L) db.billDao().insert(bill) else db.billDao().update(bill)
    }

    suspend fun deleteBill(bill: BillEntity) {
        db.billDao().delete(bill)
    }

    suspend fun payBill(bill: BillEntity, paidAmountCents: Long, accountId: Long, paidEpochDay: Long) {
        db.transactionDao().insert(
            TransactionEntity(
                description = bill.name,
                amountCents = paidAmountCents,
                type = TransactionType.EXPENSE,
                epochDay = paidEpochDay,
                dueEpochDay = bill.nextDueEpochDay,
                isSettled = true,
                settledEpochDay = paidEpochDay,
                launchNature = LaunchNature.FIXED,
                sourceAccountId = accountId,
                categoryId = bill.categoryId,
                billId = bill.id,
                tagsCsv = "fixo",
                notes = "Pagamento de conta a pagar: ${bill.name}"
            )
        )
        val nextDue = bill.frequency.nextEpochDay(bill.nextDueEpochDay)
        db.billDao().update(
            bill.copy(
                lastPaidEpochDay = paidEpochDay,
                nextDueEpochDay = nextDue
            )
        )
    }

    suspend fun saveRecurrence(recurrence: RecurrenceEntity) {
        val parsedTags = BrazilianFormatters.parseTagsCsv(recurrence.tagsCsv)
        val clean = recurrence.copy(tagsCsv = BrazilianFormatters.encodeTagsCsv(parsedTags))
        if (clean.id == 0L) db.recurrenceDao().insert(clean) else db.recurrenceDao().update(clean)
        ensureTagsExist(parsedTags)
    }

    suspend fun deleteRecurrence(recurrence: RecurrenceEntity) {
        db.recurrenceDao().delete(recurrence)
    }

    suspend fun triggerRecurrenceNow(recurrence: RecurrenceEntity) {
        val today = BrazilianFormatters.currentEpochDay()
        db.transactionDao().insert(
            TransactionEntity(
                description = recurrence.title,
                amountCents = recurrence.amountCents,
                type = recurrence.type,
                epochDay = today,
                dueEpochDay = today,
                isSettled = true,
                settledEpochDay = today,
                launchNature = LaunchNature.FIXED,
                sourceAccountId = recurrence.sourceAccountId,
                destinationAccountId = recurrence.destinationAccountId,
                categoryId = recurrence.categoryId,
                budgetId = recurrence.budgetId,
                recurrenceId = recurrence.id,
                tagsCsv = recurrence.tagsCsv,
                notes = recurrence.notes.ifBlank { "Lançamento recorrente manual" }
            )
        )
        val nextDate = recurrence.frequency.nextEpochDay(maxOf(today, recurrence.nextRunEpochDay))
        db.recurrenceDao().update(recurrence.copy(nextRunEpochDay = nextDate))
    }

    suspend fun saveTag(tag: TagEntity) {
        val normalized = tag.name.trim().removePrefix("#").lowercase()
        if (normalized.isEmpty()) return
        val existing = db.tagDao().findByName(normalized)
        if (tag.id == 0L && existing != null) {
            db.tagDao().update(existing.copy(colorHex = tag.colorHex))
        } else if (tag.id == 0L) {
            db.tagDao().insert(tag.copy(name = normalized))
        } else {
            db.tagDao().update(tag.copy(name = normalized))
        }
    }

    suspend fun deleteTag(tag: TagEntity) {
        db.tagDao().delete(tag)
    }

    private suspend fun ensureTagsExist(tagNames: List<String>) {
        for (tagName in tagNames) {
            if (db.tagDao().findByName(tagName) == null) {
                db.tagDao().insert(TagEntity(name = tagName, colorHex = 0xFF0B6E53))
            }
        }
    }

    companion object {
        private const val KEY_PRESETS_SEEDED = "brazilian_presets_seeded_v1"
        private const val KEY_PDF_TAXONOMY_V2 = "pdf_taxonomy_applied_v2"
    }
}
