package com.example.data.repository

import android.content.Context
import com.example.data.cloud.CloudEntityMapper
import com.example.data.cloud.CloudSyncRepository
import com.example.data.cloud.CloudSyncStatus
import com.example.data.cloud.LedgerEntityKind
import com.example.data.local.FireflyDatabase
import com.example.data.model.AccountEntity
import com.example.data.model.AccountType
import com.example.data.model.BillEntity
import com.example.data.model.BudgetEntity
import com.example.data.model.CapturedNotificationEntity
import com.example.data.model.CapturedNotificationStatus
import com.example.data.model.CardBrand
import com.example.data.model.CategoryEntity
import com.example.data.model.CategoryScope
import com.example.data.model.LaunchNature
import com.example.data.model.MerchantRuleEntity
import com.example.data.model.PiggyBankEntity
import com.example.data.model.PiggyBankEventEntity
import com.example.data.model.RecurrenceEntity
import com.example.data.model.SubcategoryEntity
import com.example.data.model.TagEntity
import com.example.data.model.TransactionEntity
import com.example.data.model.TransactionType
import com.example.notifications.BrazilianNotificationParser
import com.example.notifications.NotificationCapturePreferences
import com.example.notifications.NotificationSourceRegistry
import com.example.util.BrazilianFormatters
import com.example.util.DataPortabilityManager
import com.example.util.ImportedStatementRow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import java.time.YearMonth

class FireflyRepository(
    private val context: Context,
    private val db: FireflyDatabase,
    private val cloudSync: CloudSyncRepository
) {
    private val prefs = context.getSharedPreferences("firefly_brasil_prefs", Context.MODE_PRIVATE)
    private val notifPrefs = NotificationCapturePreferences(context)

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
    val pendingNotifications: Flow<List<CapturedNotificationEntity>> =
        db.capturedNotificationDao().observeByStatus(CapturedNotificationStatus.PENDING)
    val allNotifications: Flow<List<CapturedNotificationEntity>> =
        db.capturedNotificationDao().observeAllRecent()
    val merchantRules: Flow<List<MerchantRuleEntity>> = db.merchantRuleDao().observeAll()
    val cloudSyncStatus: StateFlow<CloudSyncStatus> = cloudSync.status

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

    suspend fun bootstrapCloudSync(): Result<CloudSyncStatus> {
        return cloudSync.bootstrapForSignedInUser {
            initializeBrazilianPresetsIfNeeded()
        }
    }

    fun stopCloudSync() {
        cloudSync.stopListeners()
    }

    suspend fun joinLedgerByInviteCode(code: String): Result<String> {
        return cloudSync.joinLedgerByInviteCode(code)
    }

    suspend fun regenerateInviteCode(): Result<String> {
        return cloudSync.regenerateInviteCode()
    }

    suspend fun leaveSharedLedger(): Result<String> {
        return cloudSync.leaveSharedLedger()
    }

    suspend fun initializeBrazilianPresetsIfNeeded() {
        val accountsSeeded = prefs.getBoolean(KEY_PRESETS_SEEDED, false)
        if (!accountsSeeded && db.accountDao().count() == 0) {
            db.accountDao().insertAll(
                listOf(
                    AccountEntity(
                        id = cloudSync.generateLocalId(),
                        name = "Minha Conta Corrente",
                        type = AccountType.CHECKING_PIX,
                        initialBalanceCents = 0L,
                        colorHex = 0xFF0B6E53,
                        iconKey = "pix",
                        institution = "Conta Principal / Pix",
                        sortOrder = 0
                    ),
                    AccountEntity(
                        id = cloudSync.generateLocalId(),
                        name = "Nubank",
                        type = AccountType.CREDIT_CARD,
                        initialBalanceCents = 0L,
                        colorHex = CardBrand.NUBANK.brandColorHex,
                        iconKey = "credit_card",
                        institution = "Nubank",
                        sortOrder = 1,
                        creditLimitCents = 500_000L,
                        closingDay = 1,
                        dueDay = 8,
                        cardBrand = CardBrand.NUBANK
                    ),
                    AccountEntity(
                        id = cloudSync.generateLocalId(),
                        name = "Inter",
                        type = AccountType.CREDIT_CARD,
                        initialBalanceCents = 0L,
                        colorHex = CardBrand.INTER.brandColorHex,
                        iconKey = "credit_card",
                        institution = "Banco Inter",
                        sortOrder = 2,
                        creditLimitCents = 300_000L,
                        closingDay = 3,
                        dueDay = 10,
                        cardBrand = CardBrand.INTER
                    ),
                    AccountEntity(
                        id = cloudSync.generateLocalId(),
                        name = "Carteira (Dinheiro)",
                        type = AccountType.CASH,
                        initialBalanceCents = 0L,
                        colorHex = 0xFFD97706,
                        iconKey = "wallet",
                        institution = "Espécie",
                        sortOrder = 3
                    ),
                    AccountEntity(
                        id = cloudSync.generateLocalId(),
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

        val pdfTaxonomyApplied = prefs.getBoolean(KEY_PDF_TAXONOMY_V2, false)
        if (!pdfTaxonomyApplied || db.categoryDao().count() == 0) {
            val hasTransactions = db.transactionDao().count() > 0
            if (!hasTransactions && !pdfTaxonomyApplied) {
                db.subcategoryDao().deleteAll()
                db.categoryDao().deleteAll()
            }
            for (preset in pdfCategoryPresets) {
                val existing = db.categoryDao().findByName(preset.name)
                val catId = existing?.id ?: run {
                    val newCat = CategoryEntity(
                        id = cloudSync.generateLocalId(),
                        name = preset.name,
                        scope = preset.scope,
                        colorHex = preset.colorHex,
                        iconKey = preset.iconKey
                    )
                    db.categoryDao().insert(newCat)
                    newCat.id
                }
                val existingSubs = db.subcategoryDao().getByCategoryOnce(catId)
                    .map { it.name.lowercase() }
                    .toSet()
                val missingSubs = preset.subcategories
                    .filter { it.lowercase() !in existingSubs }
                    .map { subName ->
                        SubcategoryEntity(
                            id = cloudSync.generateLocalId(),
                            categoryId = catId,
                            name = subName
                        )
                    }
                if (missingSubs.isNotEmpty()) {
                    db.subcategoryDao().insertAll(missingSubs)
                }
            }
            prefs.edit().putBoolean(KEY_PDF_TAXONOMY_V2, true).apply()
        }

        if (db.tagDao().count() == 0) {
            db.tagDao().insertAll(
                listOf(
                    TagEntity(id = cloudSync.generateLocalId(), name = "pix", colorHex = 0xFF0B6E53),
                    TagEntity(id = cloudSync.generateLocalId(), name = "fixo", colorHex = 0xFF2563EB),
                    TagEntity(id = cloudSync.generateLocalId(), name = "parcelado", colorHex = 0xFF7C3AED),
                    TagEntity(id = cloudSync.generateLocalId(), name = "essencial", colorHex = 0xFFD97706),
                    TagEntity(id = cloudSync.generateLocalId(), name = "reembolso", colorHex = 0xFF0891B2)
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
                val tx = TransactionEntity(
                    id = cloudSync.generateLocalId(),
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
                db.transactionDao().insert(tx)
                cloudSync.upsertTransaction(tx, isNew = true)
                ensureTagsExist(BrazilianFormatters.parseTagsCsv(recurrence.tagsCsv))
                nextDay = recurrence.frequency.nextEpochDay(nextDay)
                createdCount++
                guard++
            }
            val updatedRec = recurrence.copy(nextRunEpochDay = nextDay)
            db.recurrenceDao().update(updatedRec)
            cloudSync.upsertEntity(
                LedgerEntityKind.RECURRENCE,
                updatedRec.id,
                updatedRec.title,
                CloudEntityMapper.recurrencePayload(updatedRec),
                isNew = false
            )
        }
        return createdCount
    }

    suspend fun saveAccount(account: AccountEntity) {
        val isNew = account.id == 0L
        val entity = if (isNew) account.copy(id = cloudSync.generateLocalId()) else account
        if (isNew) db.accountDao().insert(entity) else db.accountDao().update(entity)
        cloudSync.upsertEntity(
            LedgerEntityKind.ACCOUNT,
            entity.id,
            entity.name,
            CloudEntityMapper.accountPayload(entity),
            isNew = isNew
        )
    }

    suspend fun deleteAccount(account: AccountEntity) {
        db.accountDao().delete(account)
        cloudSync.deleteEntity(LedgerEntityKind.ACCOUNT, account.id)
    }

    suspend fun saveCategory(category: CategoryEntity): Long {
        val isNew = category.id == 0L
        val entity = if (isNew) category.copy(id = cloudSync.generateLocalId()) else category
        if (isNew) db.categoryDao().insert(entity) else db.categoryDao().update(entity)
        cloudSync.upsertEntity(
            LedgerEntityKind.CATEGORY,
            entity.id,
            entity.name,
            CloudEntityMapper.categoryPayload(entity),
            isNew = isNew
        )
        return entity.id
    }

    suspend fun deleteCategory(category: CategoryEntity) {
        val subs = db.subcategoryDao().getByCategoryOnce(category.id)
        db.subcategoryDao().deleteByCategoryId(category.id)
        db.categoryDao().delete(category)
        subs.forEach { cloudSync.deleteEntity(LedgerEntityKind.SUBCATEGORY, it.id) }
        cloudSync.deleteEntity(LedgerEntityKind.CATEGORY, category.id)
    }

    suspend fun saveSubcategory(subcategory: SubcategoryEntity): Long {
        val isNew = subcategory.id == 0L
        val entity = if (isNew) subcategory.copy(id = cloudSync.generateLocalId()) else subcategory
        if (isNew) db.subcategoryDao().insert(entity) else db.subcategoryDao().update(entity)
        cloudSync.upsertEntity(
            LedgerEntityKind.SUBCATEGORY,
            entity.id,
            entity.name,
            CloudEntityMapper.subcategoryPayload(entity),
            isNew = isNew
        )
        return entity.id
    }

    suspend fun deleteSubcategory(subcategory: SubcategoryEntity) {
        db.subcategoryDao().delete(subcategory)
        cloudSync.deleteEntity(LedgerEntityKind.SUBCATEGORY, subcategory.id)
    }

    suspend fun saveBudget(budget: BudgetEntity) {
        val isNew = budget.id == 0L
        val entity = if (isNew) budget.copy(id = cloudSync.generateLocalId()) else budget
        if (isNew) db.budgetDao().insert(entity) else db.budgetDao().update(entity)
        cloudSync.upsertEntity(
            LedgerEntityKind.BUDGET,
            entity.id,
            entity.name,
            CloudEntityMapper.budgetPayload(entity),
            isNew = isNew
        )
    }

    suspend fun deleteBudget(budget: BudgetEntity) {
        db.budgetDao().delete(budget)
        cloudSync.deleteEntity(LedgerEntityKind.BUDGET, budget.id)
    }

    suspend fun saveTransaction(
        transaction: TransactionEntity,
        installmentCount: Int = 1,
        amountIsTotal: Boolean = false
    ) {
        val parsedTags = BrazilianFormatters.parseTagsCsv(transaction.tagsCsv)
        val encodedTags = BrazilianFormatters.encodeTagsCsv(parsedTags)
        val cleanTransaction = transaction.copy(tagsCsv = encodedTags)

        if (cleanTransaction.id == 0L && cleanTransaction.launchNature == LaunchNature.INSTALLMENT && installmentCount > 1) {
            val amounts = if (amountIsTotal) {
                BrazilianFormatters.splitInstallments(cleanTransaction.amountCents, installmentCount)
            } else {
                List(installmentCount) { cleanTransaction.amountCents }
            }
            val batch = (1..installmentCount).map { idx ->
                val dueForInstallment = BrazilianFormatters.addMonthsEpochDay(cleanTransaction.dueEpochDay, idx - 1)
                val settledThis = idx == 1 && cleanTransaction.isSettled
                cleanTransaction.copy(
                    id = cloudSync.generateLocalId(),
                    description = "${cleanTransaction.description} $idx/$installmentCount",
                    amountCents = amounts[idx - 1].coerceAtLeast(1L),
                    dueEpochDay = dueForInstallment,
                    isSettled = settledThis,
                    settledEpochDay = if (settledThis) (cleanTransaction.settledEpochDay ?: cleanTransaction.epochDay) else null,
                    installmentIndex = idx,
                    installmentTotal = installmentCount,
                    createdAtMillis = System.currentTimeMillis() + idx
                )
            }
            db.transactionDao().insertAll(batch)
            batch.forEach { cloudSync.upsertTransaction(it, isNew = true) }
        } else if (cleanTransaction.id == 0L) {
            val withId = cleanTransaction.copy(id = cloudSync.generateLocalId())
            db.transactionDao().insert(withId)
            cloudSync.upsertTransaction(withId, isNew = true)
        } else {
            db.transactionDao().update(cleanTransaction)
            cloudSync.upsertTransaction(cleanTransaction, isNew = false)
        }
        ensureTagsExist(parsedTags)
    }

    suspend fun restoreTransaction(transaction: TransactionEntity) {
        val entity = if (transaction.id == 0L) transaction.copy(id = cloudSync.generateLocalId()) else transaction
        db.transactionDao().insert(entity)
        cloudSync.upsertTransaction(entity, isNew = true)
    }

    suspend fun payCreditCardInvoice(
        cardAccount: AccountEntity,
        sourceAccountId: Long,
        invoiceYearMonth: YearMonth,
        paidEpochDay: Long,
        invoiceTransactionIds: List<Long>,
        paidAmountCents: Long
    ) {
        val allTxs = db.transactionDao().getAllOnce()
        val idSet = invoiceTransactionIds.toSet()
        for (tx in allTxs) {
            if (tx.id in idSet && !tx.isSettled) {
                val settledTx = tx.copy(isSettled = true, settledEpochDay = paidEpochDay)
                db.transactionDao().update(settledTx)
                cloudSync.upsertTransaction(settledTx, isNew = false)
            }
        }
        if (paidAmountCents > 0L && sourceAccountId > 0L && sourceAccountId != cardAccount.id) {
            val monthLabel = BrazilianFormatters.formatMonthYearBr(invoiceYearMonth)
            val transfer = TransactionEntity(
                id = cloudSync.generateLocalId(),
                description = "Pagamento fatura ${cardAccount.name} ($monthLabel)",
                amountCents = paidAmountCents,
                type = TransactionType.TRANSFER,
                epochDay = paidEpochDay,
                dueEpochDay = paidEpochDay,
                isSettled = true,
                settledEpochDay = paidEpochDay,
                launchNature = LaunchNature.FIXED,
                sourceAccountId = sourceAccountId,
                destinationAccountId = cardAccount.id,
                tagsCsv = "fatura",
                notes = "Quitação de fatura do cartão ${cardAccount.name} referente a $monthLabel"
            )
            db.transactionDao().insert(transfer)
            cloudSync.upsertTransaction(transfer, isNew = true)
            ensureTagsExist(listOf("fatura"))
        }
    }

    suspend fun toggleTransactionSettled(transaction: TransactionEntity) {
        val nextSettled = !transaction.isSettled
        val updated = transaction.copy(
            isSettled = nextSettled,
            settledEpochDay = if (nextSettled) BrazilianFormatters.currentEpochDay() else null
        )
        db.transactionDao().update(updated)
        cloudSync.upsertTransaction(updated, isNew = false)
    }

    suspend fun deleteTransaction(transaction: TransactionEntity) {
        db.transactionDao().delete(transaction)
        cloudSync.deleteTransaction(transaction.id)
    }

    suspend fun savePiggyBank(piggyBank: PiggyBankEntity) {
        val isNew = piggyBank.id == 0L
        val entity = if (isNew) piggyBank.copy(id = cloudSync.generateLocalId()) else piggyBank
        if (isNew) db.piggyBankDao().insert(entity) else db.piggyBankDao().update(entity)
        cloudSync.upsertEntity(
            LedgerEntityKind.PIGGY_BANK,
            entity.id,
            entity.name,
            CloudEntityMapper.piggyBankPayload(entity),
            isNew = isNew
        )
    }

    suspend fun deletePiggyBank(piggyBank: PiggyBankEntity) {
        val events = db.piggyBankDao().getAllEventsOnce().filter { it.piggyBankId == piggyBank.id }
        db.piggyBankDao().deleteEventsForPiggyBank(piggyBank.id)
        db.piggyBankDao().delete(piggyBank)
        events.forEach { cloudSync.deleteEntity(LedgerEntityKind.PIGGY_EVENT, it.id) }
        cloudSync.deleteEntity(LedgerEntityKind.PIGGY_BANK, piggyBank.id)
    }

    suspend fun adjustPiggyBankAmount(piggyBank: PiggyBankEntity, deltaCents: Long, note: String) {
        val newAmount = (piggyBank.currentAmountCents + deltaCents).coerceAtLeast(0L)
        val actualDelta = newAmount - piggyBank.currentAmountCents
        val updated = piggyBank.copy(currentAmountCents = newAmount)
        db.piggyBankDao().update(updated)
        cloudSync.upsertEntity(
            LedgerEntityKind.PIGGY_BANK,
            updated.id,
            updated.name,
            CloudEntityMapper.piggyBankPayload(updated),
            isNew = false
        )
        if (actualDelta != 0L) {
            val event = PiggyBankEventEntity(
                id = cloudSync.generateLocalId(),
                piggyBankId = piggyBank.id,
                deltaCents = actualDelta,
                epochDay = BrazilianFormatters.currentEpochDay(),
                note = note.ifBlank { if (actualDelta > 0) "Aporte no cofrinho" else "Resgate do cofrinho" }
            )
            db.piggyBankDao().insertEvent(event)
            cloudSync.upsertEntity(
                LedgerEntityKind.PIGGY_EVENT,
                event.id,
                event.note,
                CloudEntityMapper.piggyEventPayload(event),
                isNew = true
            )
        }
    }

    suspend fun saveBill(bill: BillEntity) {
        val isNew = bill.id == 0L
        val entity = if (isNew) bill.copy(id = cloudSync.generateLocalId()) else bill
        if (isNew) db.billDao().insert(entity) else db.billDao().update(entity)
        cloudSync.upsertEntity(
            LedgerEntityKind.BILL,
            entity.id,
            entity.name,
            CloudEntityMapper.billPayload(entity),
            isNew = isNew
        )
    }

    suspend fun deleteBill(bill: BillEntity) {
        db.billDao().delete(bill)
        cloudSync.deleteEntity(LedgerEntityKind.BILL, bill.id)
    }

    suspend fun payBill(bill: BillEntity, paidAmountCents: Long, accountId: Long, paidEpochDay: Long) {
        val tx = TransactionEntity(
            id = cloudSync.generateLocalId(),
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
        db.transactionDao().insert(tx)
        cloudSync.upsertTransaction(tx, isNew = true)

        val nextDue = bill.frequency.nextEpochDay(bill.nextDueEpochDay)
        val updatedBill = bill.copy(
            lastPaidEpochDay = paidEpochDay,
            nextDueEpochDay = nextDue
        )
        db.billDao().update(updatedBill)
        cloudSync.upsertEntity(
            LedgerEntityKind.BILL,
            updatedBill.id,
            updatedBill.name,
            CloudEntityMapper.billPayload(updatedBill),
            isNew = false
        )
    }

    suspend fun saveRecurrence(recurrence: RecurrenceEntity) {
        val parsedTags = BrazilianFormatters.parseTagsCsv(recurrence.tagsCsv)
        val isNew = recurrence.id == 0L
        val clean = recurrence.copy(
            id = if (isNew) cloudSync.generateLocalId() else recurrence.id,
            tagsCsv = BrazilianFormatters.encodeTagsCsv(parsedTags)
        )
        if (isNew) db.recurrenceDao().insert(clean) else db.recurrenceDao().update(clean)
        cloudSync.upsertEntity(
            LedgerEntityKind.RECURRENCE,
            clean.id,
            clean.title,
            CloudEntityMapper.recurrencePayload(clean),
            isNew = isNew
        )
        ensureTagsExist(parsedTags)
    }

    suspend fun deleteRecurrence(recurrence: RecurrenceEntity) {
        db.recurrenceDao().delete(recurrence)
        cloudSync.deleteEntity(LedgerEntityKind.RECURRENCE, recurrence.id)
    }

    suspend fun triggerRecurrenceNow(recurrence: RecurrenceEntity) {
        val today = BrazilianFormatters.currentEpochDay()
        val tx = TransactionEntity(
            id = cloudSync.generateLocalId(),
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
        db.transactionDao().insert(tx)
        cloudSync.upsertTransaction(tx, isNew = true)

        val nextDate = recurrence.frequency.nextEpochDay(maxOf(today, recurrence.nextRunEpochDay))
        val updated = recurrence.copy(nextRunEpochDay = nextDate)
        db.recurrenceDao().update(updated)
        cloudSync.upsertEntity(
            LedgerEntityKind.RECURRENCE,
            updated.id,
            updated.title,
            CloudEntityMapper.recurrencePayload(updated),
            isNew = false
        )
    }

    suspend fun saveTag(tag: TagEntity) {
        val normalized = tag.name.trim().removePrefix("#").lowercase()
        if (normalized.isEmpty()) return
        val existing = db.tagDao().findByName(normalized)
        if (tag.id == 0L && existing != null) {
            val updated = existing.copy(colorHex = tag.colorHex)
            db.tagDao().update(updated)
            cloudSync.upsertEntity(
                LedgerEntityKind.TAG,
                updated.id,
                updated.name,
                CloudEntityMapper.tagPayload(updated),
                isNew = false
            )
        } else if (tag.id == 0L) {
            val created = tag.copy(id = cloudSync.generateLocalId(), name = normalized)
            db.tagDao().insert(created)
            cloudSync.upsertEntity(
                LedgerEntityKind.TAG,
                created.id,
                created.name,
                CloudEntityMapper.tagPayload(created),
                isNew = true
            )
        } else {
            val updated = tag.copy(name = normalized)
            db.tagDao().update(updated)
            cloudSync.upsertEntity(
                LedgerEntityKind.TAG,
                updated.id,
                updated.name,
                CloudEntityMapper.tagPayload(updated),
                isNew = false
            )
        }
    }

    suspend fun deleteTag(tag: TagEntity) {
        db.tagDao().delete(tag)
        cloudSync.deleteEntity(LedgerEntityKind.TAG, tag.id)
    }

    private suspend fun ensureTagsExist(tagNames: List<String>) {
        for (tagName in tagNames) {
            if (db.tagDao().findByName(tagName) == null) {
                val created = TagEntity(
                    id = cloudSync.generateLocalId(),
                    name = tagName,
                    colorHex = 0xFF0B6E53
                )
                db.tagDao().insert(created)
                cloudSync.upsertEntity(
                    LedgerEntityKind.TAG,
                    created.id,
                    created.name,
                    CloudEntityMapper.tagPayload(created),
                    isNew = true
                )
            }
        }
    }

    // --- Fila de Revisão de Notificações Bancárias / SMS ---

    suspend fun approveCapturedNotification(
        item: CapturedNotificationEntity,
        overrideAccountId: Long? = null,
        overrideCategoryId: Long? = null
    ) {
        val accounts = db.accountDao().getAllOnce()
        val chosenAccountId = overrideAccountId
            ?: item.suggestedAccountId?.takeIf { id -> accounts.any { it.id == id } }
            ?: accounts.firstOrNull()?.id
            ?: return
        val chosenAccount = accounts.firstOrNull { it.id == chosenAccountId }
        val isCard = chosenAccount?.type == AccountType.CREDIT_CARD
        val dueDay = if (chosenAccount != null && isCard) {
            BrazilianFormatters.calculateCardDueEpochDay(
                purchaseEpochDay = item.parsedEpochDay,
                closingDay = chosenAccount.closingDay,
                dueDay = chosenAccount.dueDay
            )
        } else {
            item.parsedEpochDay
        }
        val installments = item.suggestedInstallments.coerceAtLeast(1)
        val nature = if (installments > 1) LaunchNature.INSTALLMENT else LaunchNature.VARIABLE
        val tags = buildList {
            if (item.rawBody.contains("pix", ignoreCase = true) || item.rawTitle.contains("pix", ignoreCase = true)) {
                add("pix")
            }
            if (installments > 1) add("parcelado")
        }.joinToString(",")

        val tx = TransactionEntity(
            id = 0L,
            description = item.parsedDescription,
            amountCents = item.parsedAmountCents,
            type = item.parsedType,
            epochDay = item.parsedEpochDay,
            dueEpochDay = dueDay,
            isSettled = !isCard,
            settledEpochDay = if (!isCard) item.parsedEpochDay else null,
            launchNature = nature,
            sourceAccountId = chosenAccountId,
            categoryId = overrideCategoryId ?: item.suggestedCategoryId,
            tagsCsv = tags,
            notes = "Capturado via notificação (${item.sourceName}): ${item.rawBody.take(180)}"
        )
        saveTransaction(tx, installmentCount = installments, amountIsTotal = installments > 1)
        db.capturedNotificationDao().updateStatus(item.id, CapturedNotificationStatus.APPROVED)
    }

    suspend fun approveAllPendingNotifications(): Int {
        val pending = db.capturedNotificationDao().getByStatusOnce(CapturedNotificationStatus.PENDING)
        pending.forEach { approveCapturedNotification(it) }
        return pending.size
    }

    suspend fun dismissAllPendingNotifications(): Int {
        val pending = db.capturedNotificationDao().getByStatusOnce(CapturedNotificationStatus.PENDING)
        if (pending.isNotEmpty()) {
            db.capturedNotificationDao().updateAllPendingStatus(CapturedNotificationStatus.DISMISSED)
        }
        return pending.size
    }

    suspend fun markCapturedNotificationApproved(notificationId: Long) {
        db.capturedNotificationDao().updateStatus(notificationId, CapturedNotificationStatus.APPROVED)
    }

    suspend fun dismissCapturedNotification(notificationId: Long) {
        db.capturedNotificationDao().updateStatus(notificationId, CapturedNotificationStatus.DISMISSED)
    }

    suspend fun restoreCapturedNotification(notificationId: Long) {
        db.capturedNotificationDao().updateStatus(notificationId, CapturedNotificationStatus.PENDING)
    }

    suspend fun learnMerchantRule(description: String, categoryId: Long?, accountId: Long?) {
        val pattern = BrazilianNotificationParser.normalizeMerchantPattern(description)
        if (pattern.length < 3 || (categoryId == null && accountId == null)) return
        val existing = db.merchantRuleDao().findByPattern(pattern)
        val rule = MerchantRuleEntity(
            id = existing?.id ?: 0L,
            normalizedPattern = pattern,
            displayPattern = description.trim().take(60),
            categoryId = categoryId ?: existing?.categoryId,
            accountId = accountId ?: existing?.accountId,
            updatedAtMillis = System.currentTimeMillis()
        )
        db.merchantRuleDao().insert(rule)
    }

    suspend fun deleteMerchantRule(rule: MerchantRuleEntity) {
        db.merchantRuleDao().delete(rule)
    }

    suspend fun simulateBankNotification(sourceKey: String, title: String, body: String): Boolean {
        val source = NotificationSourceRegistry.findByKey(sourceKey) ?: return false
        val accounts = db.accountDao().getAllOnce()
        val categories = db.categoryDao().getAllOnce()
        val learnedRules = db.merchantRuleDao().getAllOnce()
        val preferredAccId = notifPrefs.getDefaultAccountId(source.key)
        val captured = BrazilianNotificationParser.buildCapturedEntity(
            source = source,
            sourcePackage = source.packages.firstOrNull() ?: "sim.bank",
            rawTitle = title,
            rawBody = body,
            accounts = accounts,
            categories = categories,
            preferredAccountId = preferredAccId,
            learnedRules = learnedRules
        ) ?: return false
        db.capturedNotificationDao().insert(captured)
        return true
    }

    // --- Portabilidade de Dados (Backup JSON & Importação CSV/OFX) ---

    suspend fun exportBackupJson(): String {
        return DataPortabilityManager.serializeBackup(
            accounts = db.accountDao().getAllOnce(),
            categories = db.categoryDao().getAllOnce(),
            subcategories = db.subcategoryDao().getAllOnce(),
            budgets = db.budgetDao().getAllOnce(),
            transactions = db.transactionDao().getAllOnce(),
            piggyBanks = db.piggyBankDao().getAllOnce(),
            piggyEvents = db.piggyBankDao().getAllEventsOnce(),
            bills = db.billDao().getAllOnce(),
            recurrences = db.recurrenceDao().getAllOnce(),
            tags = db.tagDao().getAllOnce()
        )
    }

    suspend fun restoreBackupJson(rawJson: String): Result<Int> = runCatching {
        val payload = DataPortabilityManager.deserializeBackup(rawJson)
        val entities = DataPortabilityManager.backupToEntities(payload)

        if (entities.accounts.isNotEmpty()) db.accountDao().insertAll(entities.accounts)
        if (entities.categories.isNotEmpty()) db.categoryDao().insertAll(entities.categories)
        if (entities.subcategories.isNotEmpty()) db.subcategoryDao().insertAll(entities.subcategories)
        if (entities.budgets.isNotEmpty()) db.budgetDao().insertAll(entities.budgets)
        if (entities.piggyBanks.isNotEmpty()) db.piggyBankDao().insertAll(entities.piggyBanks)
        if (entities.piggyEvents.isNotEmpty()) db.piggyBankDao().insertAllEvents(entities.piggyEvents)
        if (entities.bills.isNotEmpty()) db.billDao().insertAll(entities.bills)
        if (entities.recurrences.isNotEmpty()) db.recurrenceDao().insertAll(entities.recurrences)
        if (entities.tags.isNotEmpty()) db.tagDao().insertAll(entities.tags)
        if (entities.transactions.isNotEmpty()) db.transactionDao().insertAll(entities.transactions)

        entities.accounts.forEach {
            cloudSync.upsertEntity(LedgerEntityKind.ACCOUNT, it.id, it.name, CloudEntityMapper.accountPayload(it), isNew = false)
        }
        entities.categories.forEach {
            cloudSync.upsertEntity(LedgerEntityKind.CATEGORY, it.id, it.name, CloudEntityMapper.categoryPayload(it), isNew = false)
        }
        entities.budgets.forEach {
            cloudSync.upsertEntity(LedgerEntityKind.BUDGET, it.id, it.name, CloudEntityMapper.budgetPayload(it), isNew = false)
        }
        entities.transactions.forEach { cloudSync.upsertTransaction(it, isNew = false) }

        entities.transactions.size
    }

    suspend fun importStatementFile(content: String, targetAccountId: Long): Result<Int> = runCatching {
        val accounts = db.accountDao().getAllOnce()
        val targetAcc = accounts.firstOrNull { it.id == targetAccountId }
            ?: accounts.firstOrNull()
            ?: error("Nenhuma conta cadastrada para importação.")
        val isCard = targetAcc.type == AccountType.CREDIT_CARD
        val rows = DataPortabilityManager.parseStatementFile(content, isCreditCardTarget = isCard)
        if (rows.isEmpty()) error("Nenhum lançamento válido encontrado no arquivo CSV/OFX.")

        val existing = db.transactionDao().getAllOnce()
        val existingFingerprints = existing.map {
            "${it.sourceAccountId}|${it.epochDay}|${it.amountCents}|${it.description.lowercase().trim()}"
        }.toMutableSet()

        val categories = db.categoryDao().getAllOnce()
        val rules = db.merchantRuleDao().getAllOnce()

        var imported = 0
        for (row in rows) {
            val fp = "${targetAcc.id}|${row.epochDay}|${row.amountCents}|${row.description.lowercase().trim()}"
            if (fp in existingFingerprints) continue
            existingFingerprints.add(fp)

            val normDesc = BrazilianNotificationParser.normalizeMerchantPattern(row.description)
            val ruleCat = rules.firstOrNull {
                it.normalizedPattern.length >= 3 && normDesc.contains(it.normalizedPattern)
            }?.categoryId?.takeIf { cid -> categories.any { it.id == cid } }

            val dueDay = if (isCard) {
                BrazilianFormatters.calculateCardDueEpochDay(row.epochDay, targetAcc.closingDay, targetAcc.dueDay)
            } else {
                row.epochDay
            }

            val tx = TransactionEntity(
                id = 0L,
                description = row.description,
                amountCents = row.amountCents,
                type = row.type,
                epochDay = row.epochDay,
                dueEpochDay = dueDay,
                isSettled = !isCard,
                settledEpochDay = if (!isCard) row.epochDay else null,
                launchNature = LaunchNature.VARIABLE,
                sourceAccountId = targetAcc.id,
                categoryId = ruleCat,
                notes = row.notes
            )
            saveTransaction(tx)
            imported++
        }
        imported
    }

    companion object {
        private const val KEY_PRESETS_SEEDED = "brazilian_presets_seeded_v1"
        private const val KEY_PDF_TAXONOMY_V2 = "pdf_taxonomy_applied_v2"
    }
}
