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
import com.example.data.model.RecurrenceFrequency
import com.example.data.model.SeriesEditScope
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
import com.example.util.SeriesProjectionEngine
import com.example.util.StatementImportPreview
import com.example.util.StatementImportPreviewItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.LocalDate
import java.time.YearMonth

data class DuplicateTransactionGroup(
    val key: String,
    val keep: TransactionEntity,
    val duplicates: List<TransactionEntity>,
    val accountName: String
)

class FireflyRepository(
    private val context: Context,
    private val db: FireflyDatabase,
    private val cloudSync: CloudSyncRepository
) {
    private val prefs = context.getSharedPreferences("firefly_brasil_prefs", Context.MODE_PRIVATE)
    private val notifPrefs = NotificationCapturePreferences(context)
    private val statementImportMutex = Mutex()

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

    /**
     * Migra automaticamente Contas a Pagar antigas (BillEntity) para séries Fixas unificadas
     * (RecurrenceEntity), preservando nome, valor médio, vencimento, frequência, categoria e conta.
     */
    suspend fun migrateLegacyBillsToFixedSeriesIfNeeded(): Int {
        if (prefs.getBoolean(KEY_BILLS_MIGRATED_TO_FIXED, false)) return 0
        val activeBills = db.billDao().getAllOnce().filter { it.active }
        if (activeBills.isEmpty()) {
            prefs.edit().putBoolean(KEY_BILLS_MIGRATED_TO_FIXED, true).apply()
            return 0
        }
        val accounts = db.accountDao().getAllOnce()
        val fallbackAccountId = accounts.firstOrNull { it.type == AccountType.CHECKING_PIX }?.id
            ?: accounts.firstOrNull()?.id
            ?: return 0

        val existingRecurrences = db.recurrenceDao().getAllOnce()
        var migratedCount = 0
        for (bill in activeBills) {
            val avgAmount = ((bill.minAmountCents + bill.maxAmountCents) / 2L).coerceAtLeast(1L)
            val alreadyExists = existingRecurrences.any {
                it.active && it.title.equals(bill.name, ignoreCase = true) && it.type == TransactionType.EXPENSE
            }
            if (!alreadyExists) {
                val series = RecurrenceEntity(
                    id = cloudSync.generateLocalId(),
                    title = bill.name,
                    type = TransactionType.EXPENSE,
                    amountCents = avgAmount,
                    sourceAccountId = bill.defaultAccountId ?: fallbackAccountId,
                    categoryId = bill.categoryId,
                    tagsCsv = "fixo",
                    frequency = bill.frequency,
                    nextRunEpochDay = bill.nextDueEpochDay,
                    active = true,
                    notes = bill.notes.ifBlank { "Migrada de Contas a Pagar" }
                )
                db.recurrenceDao().insert(series)
                cloudSync.upsertEntity(
                    LedgerEntityKind.RECURRENCE,
                    series.id,
                    series.title,
                    CloudEntityMapper.recurrencePayload(series),
                    isNew = true
                )
                migratedCount++
            }
            val deactivatedBill = bill.copy(active = false)
            db.billDao().update(deactivatedBill)
            cloudSync.upsertEntity(
                LedgerEntityKind.BILL,
                deactivatedBill.id,
                deactivatedBill.name,
                CloudEntityMapper.billPayload(deactivatedBill),
                isNew = false
            )
        }
        prefs.edit().putBoolean(KEY_BILLS_MIGRATED_TO_FIXED, true).apply()
        return migratedCount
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
        startInstallment: Int = 1,
        installmentCount: Int = 1,
        amountIsTotal: Boolean = false,
        fixedFrequency: RecurrenceFrequency = RecurrenceFrequency.MONTHLY,
        editScope: SeriesEditScope = SeriesEditScope.ONLY_THIS
    ) {
        val parsedTags = BrazilianFormatters.parseTagsCsv(transaction.tagsCsv)
        val encodedTags = BrazilianFormatters.encodeTagsCsv(parsedTags)
        val cleanTransaction = transaction.copy(tagsCsv = encodedTags)

        val accountsById = db.accountDao().getAllOnce().associateBy { it.id }
        val sourceIsCard = accountsById[cleanTransaction.sourceAccountId]?.type == AccountType.CREDIT_CARD

        if (cleanTransaction.id == 0L) {
            when {
                cleanTransaction.launchNature == LaunchNature.INSTALLMENT && installmentCount > 1 -> {
                    val safeStart = startInstallment.coerceIn(1, installmentCount)
                    val amounts = if (amountIsTotal) {
                        BrazilianFormatters.splitInstallments(cleanTransaction.amountCents, installmentCount)
                    } else {
                        List(installmentCount) { cleanTransaction.amountCents }
                    }
                    val groupId = cloudSync.generateLocalId()
                    val baseDesc = SeriesProjectionEngine.stripInstallmentSuffix(cleanTransaction.description)
                    val baseDueDate = LocalDate.ofEpochDay(cleanTransaction.dueEpochDay)
                    val baseEpochDate = LocalDate.ofEpochDay(cleanTransaction.epochDay)
                    val batch = (safeStart..installmentCount).map { idx ->
                        val step = (idx - safeStart).toLong()
                        val dueForInstallment = SeriesProjectionEngine.stepDate(baseDueDate, fixedFrequency, step).toEpochDay()
                        val epochForInstallment = if (sourceIsCard) {
                            cleanTransaction.epochDay
                        } else {
                            SeriesProjectionEngine.stepDate(baseEpochDate, fixedFrequency, step).toEpochDay()
                        }
                        val settledThis = idx == safeStart && cleanTransaction.isSettled
                        cleanTransaction.copy(
                            id = cloudSync.generateLocalId(),
                            description = "$baseDesc $idx/$installmentCount",
                            amountCents = amounts[idx - 1].coerceAtLeast(1L),
                            epochDay = epochForInstallment,
                            dueEpochDay = dueForInstallment,
                            isSettled = settledThis,
                            settledEpochDay = if (settledThis) (cleanTransaction.settledEpochDay ?: epochForInstallment) else null,
                            recurrenceId = groupId,
                            installmentIndex = idx,
                            installmentTotal = installmentCount,
                            createdAtMillis = System.currentTimeMillis() + idx
                        )
                    }
                    db.transactionDao().insertAll(batch)
                    batch.forEach { cloudSync.upsertTransaction(it, isNew = true) }
                }
                cleanTransaction.launchNature == LaunchNature.FIXED -> {
                    val seriesId = cloudSync.generateLocalId()
                    val series = RecurrenceEntity(
                        id = seriesId,
                        title = cleanTransaction.description,
                        type = cleanTransaction.type,
                        amountCents = cleanTransaction.amountCents,
                        sourceAccountId = cleanTransaction.sourceAccountId,
                        destinationAccountId = cleanTransaction.destinationAccountId,
                        categoryId = cleanTransaction.categoryId,
                        subcategoryId = cleanTransaction.subcategoryId,
                        budgetId = cleanTransaction.budgetId,
                        tagsCsv = cleanTransaction.tagsCsv,
                        frequency = fixedFrequency,
                        nextRunEpochDay = cleanTransaction.epochDay,
                        active = true,
                        notes = cleanTransaction.notes
                    )
                    db.recurrenceDao().insert(series)
                    cloudSync.upsertEntity(
                        LedgerEntityKind.RECURRENCE,
                        series.id,
                        series.title,
                        CloudEntityMapper.recurrencePayload(series),
                        isNew = true
                    )

                    val firstOccurrence = cleanTransaction.copy(
                        id = cloudSync.generateLocalId(),
                        recurrenceId = seriesId
                    )
                    db.transactionDao().insert(firstOccurrence)
                    cloudSync.upsertTransaction(firstOccurrence, isNew = true)
                }
                else -> {
                    val withId = cleanTransaction.copy(id = cloudSync.generateLocalId())
                    db.transactionDao().insert(withId)
                    cloudSync.upsertTransaction(withId, isNew = true)
                }
            }
        } else {
            when {
                cleanTransaction.launchNature == LaunchNature.FIXED && cleanTransaction.recurrenceId != null -> {
                    updateFixedSeriesTransaction(cleanTransaction, fixedFrequency, editScope, accountsById)
                }
                cleanTransaction.launchNature == LaunchNature.FIXED && cleanTransaction.recurrenceId == null -> {
                    // Variável ou fixa legada promovida para série Fixa ativa daqui em diante
                    val seriesId = cloudSync.generateLocalId()
                    val series = RecurrenceEntity(
                        id = seriesId,
                        title = cleanTransaction.description,
                        type = cleanTransaction.type,
                        amountCents = cleanTransaction.amountCents,
                        sourceAccountId = cleanTransaction.sourceAccountId,
                        destinationAccountId = cleanTransaction.destinationAccountId,
                        categoryId = cleanTransaction.categoryId,
                        subcategoryId = cleanTransaction.subcategoryId,
                        budgetId = cleanTransaction.budgetId,
                        tagsCsv = cleanTransaction.tagsCsv,
                        frequency = fixedFrequency,
                        nextRunEpochDay = cleanTransaction.epochDay,
                        active = true,
                        notes = cleanTransaction.notes
                    )
                    db.recurrenceDao().insert(series)
                    cloudSync.upsertEntity(
                        LedgerEntityKind.RECURRENCE,
                        series.id,
                        series.title,
                        CloudEntityMapper.recurrencePayload(series),
                        isNew = true
                    )
                    val linked = cleanTransaction.copy(
                        id = if (cleanTransaction.isVirtualProjection) cloudSync.generateLocalId() else cleanTransaction.id,
                        recurrenceId = seriesId
                    )
                    if (cleanTransaction.isVirtualProjection) {
                        db.transactionDao().insert(linked)
                        cloudSync.upsertTransaction(linked, isNew = true)
                    } else {
                        db.transactionDao().update(linked)
                        cloudSync.upsertTransaction(linked, isNew = false)
                    }
                }
                cleanTransaction.launchNature == LaunchNature.INSTALLMENT -> {
                    handleEditedInstallmentTransaction(
                        edited = cleanTransaction,
                        startInstallment = startInstallment,
                        installmentCount = installmentCount,
                        amountIsTotal = amountIsTotal,
                        frequency = fixedFrequency,
                        scope = editScope,
                        accountsById = accountsById
                    )
                }
                else -> {
                    if (cleanTransaction.isVirtualProjection) {
                        val oldSeriesId = cleanTransaction.recurrenceId
                        if (oldSeriesId != null) {
                            skipOccurrenceOnSeries(oldSeriesId, cleanTransaction, accountsById)
                        }
                        val detached = cleanTransaction.copy(
                            id = cloudSync.generateLocalId(),
                            recurrenceId = null
                        )
                        db.transactionDao().insert(detached)
                        cloudSync.upsertTransaction(detached, isNew = true)
                    } else {
                        db.transactionDao().update(cleanTransaction)
                        cloudSync.upsertTransaction(cleanTransaction, isNew = false)
                    }
                }
            }
        }
        ensureTagsExist(parsedTags)
    }

    private suspend fun skipOccurrenceOnSeries(
        seriesId: Long,
        occurrence: TransactionEntity,
        accountsById: Map<Long, AccountEntity>
    ) {
        val series = db.recurrenceDao().getAllOnce().firstOrNull { it.id == seriesId } ?: return
        val isCard = accountsById[series.sourceAccountId]?.type == AccountType.CREDIT_CARD
        val effDate = if (isCard) occurrence.dueEpochDay else occurrence.epochDay
        val key = SeriesProjectionEngine.occurrenceKey(series.frequency, effDate)
        val updatedSeries = series.copy(
            skippedDaysCsv = SeriesProjectionEngine.addSkippedKey(series.skippedDaysCsv, key)
        )
        db.recurrenceDao().update(updatedSeries)
        cloudSync.upsertEntity(
            LedgerEntityKind.RECURRENCE,
            updatedSeries.id,
            updatedSeries.title,
            CloudEntityMapper.recurrencePayload(updatedSeries),
            isNew = false
        )
    }

    private suspend fun updateFixedSeriesTransaction(
        edited: TransactionEntity,
        fixedFrequency: RecurrenceFrequency,
        scope: SeriesEditScope,
        accountsById: Map<Long, AccountEntity>
    ) {
        val seriesId = edited.recurrenceId ?: return
        val series = db.recurrenceDao().getAllOnce().firstOrNull { it.id == seriesId }
        val isVirtual = edited.isVirtualProjection
        val editedIsCard = accountsById[edited.sourceAccountId]?.type == AccountType.CREDIT_CARD
        val editedEffDate = if (editedIsCard) edited.dueEpochDay else edited.epochDay
        val desiredDayOfMonth = LocalDate.ofEpochDay(edited.epochDay).dayOfMonth

        when (scope) {
            SeriesEditScope.ONLY_THIS -> {
                if (isVirtual) {
                    val materialized = edited.copy(id = cloudSync.generateLocalId())
                    db.transactionDao().insert(materialized)
                    cloudSync.upsertTransaction(materialized, isNew = true)
                } else {
                    db.transactionDao().update(edited)
                    cloudSync.upsertTransaction(edited, isNew = false)
                }
            }
            SeriesEditScope.THIS_AND_FOLLOWING -> {
                val allSeriesTxs = db.transactionDao().getAllOnce()
                    .filter { it.recurrenceId == seriesId && it.launchNature == LaunchNature.FIXED }

                if (series != null) {
                    val seriesStartYm = YearMonth.from(LocalDate.ofEpochDay(series.nextRunEpochDay))
                    val editedYm = YearMonth.from(LocalDate.ofEpochDay(edited.epochDay))
                    val isAtOrBeforeStart = !editedYm.isAfter(seriesStartYm) && edited.epochDay <= series.nextRunEpochDay

                    val targetSeriesId: Long
                    if (isAtOrBeforeStart) {
                        // Editando desde o primeiro mês da série: atualiza a própria série
                        val updatedSeries = series.copy(
                            title = edited.description,
                            type = edited.type,
                            amountCents = edited.amountCents,
                            sourceAccountId = edited.sourceAccountId,
                            destinationAccountId = edited.destinationAccountId,
                            categoryId = edited.categoryId,
                            subcategoryId = edited.subcategoryId,
                            budgetId = edited.budgetId,
                            tagsCsv = edited.tagsCsv,
                            frequency = fixedFrequency,
                            nextRunEpochDay = edited.epochDay,
                            notes = edited.notes
                        )
                        db.recurrenceDao().update(updatedSeries)
                        cloudSync.upsertEntity(
                            LedgerEntityKind.RECURRENCE,
                            updatedSeries.id,
                            updatedSeries.title,
                            CloudEntityMapper.recurrencePayload(updatedSeries),
                            isNew = false
                        )
                        targetSeriesId = series.id
                    } else {
                        // Divide a série para preservar meses anteriores (inclusive virtuais não visitados) com o valor antigo
                        val endedOldSeries = series.copy(endEpochDay = editedEffDate - 1L)
                        db.recurrenceDao().update(endedOldSeries)
                        cloudSync.upsertEntity(
                            LedgerEntityKind.RECURRENCE,
                            endedOldSeries.id,
                            endedOldSeries.title,
                            CloudEntityMapper.recurrencePayload(endedOldSeries),
                            isNew = false
                        )

                        val newSeriesId = cloudSync.generateLocalId()
                        val inheritedSkips = SeriesProjectionEngine.filterSkippedKeysFrom(
                            series.skippedDaysCsv,
                            fixedFrequency,
                            editedEffDate
                        )
                        val newSeries = RecurrenceEntity(
                            id = newSeriesId,
                            title = edited.description,
                            type = edited.type,
                            amountCents = edited.amountCents,
                            sourceAccountId = edited.sourceAccountId,
                            destinationAccountId = edited.destinationAccountId,
                            categoryId = edited.categoryId,
                            subcategoryId = edited.subcategoryId,
                            budgetId = edited.budgetId,
                            tagsCsv = edited.tagsCsv,
                            frequency = fixedFrequency,
                            nextRunEpochDay = edited.epochDay,
                            endEpochDay = series.endEpochDay,
                            skippedDaysCsv = inheritedSkips,
                            active = true,
                            notes = edited.notes
                        )
                        db.recurrenceDao().insert(newSeries)
                        cloudSync.upsertEntity(
                            LedgerEntityKind.RECURRENCE,
                            newSeries.id,
                            newSeries.title,
                            CloudEntityMapper.recurrencePayload(newSeries),
                            isNew = true
                        )
                        targetSeriesId = newSeriesId
                    }

                    // Atualiza ou materializa esta ocorrência
                    val savedCurrent = edited.copy(
                        id = if (isVirtual) cloudSync.generateLocalId() else edited.id,
                        recurrenceId = targetSeriesId
                    )
                    if (isVirtual) {
                        db.transactionDao().insert(savedCurrent)
                        cloudSync.upsertTransaction(savedCurrent, isNew = true)
                    } else {
                        db.transactionDao().update(savedCurrent)
                        cloudSync.upsertTransaction(savedCurrent, isNew = false)
                    }

                    // Atualiza todas as ocorrências futuras já materializadas
                    val futureSiblings = allSeriesTxs.filter { tx ->
                        if (tx.id == savedCurrent.id) return@filter false
                        val txIsCard = accountsById[tx.sourceAccountId]?.type == AccountType.CREDIT_CARD
                        val txEff = if (txIsCard) tx.dueEpochDay else tx.epochDay
                        txEff > editedEffDate
                    }
                    for (sib in futureSiblings) {
                        val updatedSibling = applyEditedFieldsKeepingMonthAndStatus(
                            sibling = sib,
                            edited = edited,
                            desiredDayOfMonth = desiredDayOfMonth,
                            newRecurrenceId = targetSeriesId,
                            accountsById = accountsById
                        )
                        db.transactionDao().update(updatedSibling)
                        cloudSync.upsertTransaction(updatedSibling, isNew = false)
                    }
                } else {
                    if (isVirtual) {
                        val mat = edited.copy(id = cloudSync.generateLocalId())
                        db.transactionDao().insert(mat)
                        cloudSync.upsertTransaction(mat, isNew = true)
                    } else {
                        db.transactionDao().update(edited)
                        cloudSync.upsertTransaction(edited, isNew = false)
                    }
                }
            }
            SeriesEditScope.ALL -> {
                if (series != null) {
                    val shiftedStart = SeriesProjectionEngine.replaceDayOfMonthKeepingMonth(
                        series.nextRunEpochDay,
                        desiredDayOfMonth
                    )
                    val updatedSeries = series.copy(
                        title = edited.description,
                        type = edited.type,
                        amountCents = edited.amountCents,
                        sourceAccountId = edited.sourceAccountId,
                        destinationAccountId = edited.destinationAccountId,
                        categoryId = edited.categoryId,
                        subcategoryId = edited.subcategoryId,
                        budgetId = edited.budgetId,
                        tagsCsv = edited.tagsCsv,
                        frequency = fixedFrequency,
                        nextRunEpochDay = shiftedStart,
                        notes = edited.notes
                    )
                    db.recurrenceDao().update(updatedSeries)
                    cloudSync.upsertEntity(
                        LedgerEntityKind.RECURRENCE,
                        updatedSeries.id,
                        updatedSeries.title,
                        CloudEntityMapper.recurrencePayload(updatedSeries),
                        isNew = false
                    )
                }

                val allSeriesTxs = db.transactionDao().getAllOnce()
                    .filter { it.recurrenceId == seriesId && it.launchNature == LaunchNature.FIXED }

                for (sib in allSeriesTxs) {
                    val updatedSib = if (sib.id == edited.id) {
                        edited
                    } else {
                        applyEditedFieldsKeepingMonthAndStatus(
                            sibling = sib,
                            edited = edited,
                            desiredDayOfMonth = desiredDayOfMonth,
                            newRecurrenceId = seriesId,
                            accountsById = accountsById
                        )
                    }
                    db.transactionDao().update(updatedSib)
                    cloudSync.upsertTransaction(updatedSib, isNew = false)
                }

                if (isVirtual && edited.isSettled) {
                    val mat = edited.copy(id = cloudSync.generateLocalId())
                    db.transactionDao().insert(mat)
                    cloudSync.upsertTransaction(mat, isNew = true)
                }
            }
        }
    }

    private suspend fun handleEditedInstallmentTransaction(
        edited: TransactionEntity,
        startInstallment: Int,
        installmentCount: Int,
        amountIsTotal: Boolean,
        frequency: RecurrenceFrequency,
        scope: SeriesEditScope,
        accountsById: Map<Long, AccountEntity>
    ) {
        val allTxs = db.transactionDao().getAllOnce()
        val original = allTxs.firstOrNull { it.id == edited.id }
        val wasAlreadyInstallment = original != null &&
            original.launchNature == LaunchNature.INSTALLMENT &&
            (original.installmentTotal ?: 1) > 1

        if (!wasAlreadyInstallment && installmentCount >= 2) {
            convertToInstallmentSeries(
                edited = edited,
                startInstallment = startInstallment,
                installmentCount = installmentCount,
                amountIsTotal = amountIsTotal,
                frequency = frequency,
                accountsById = accountsById
            )
            return
        }

        if (wasAlreadyInstallment &&
            original != null &&
            installmentCount >= 2 &&
            (
                amountIsTotal ||
                    installmentCount != (original.installmentTotal ?: 1) ||
                    startInstallment != (original.installmentIndex ?: 1) ||
                    frequency != RecurrenceFrequency.MONTHLY
                )
        ) {
            rebalanceInstallmentSeries(
                original = original,
                edited = edited,
                startInstallment = startInstallment,
                newCount = installmentCount,
                amountIsTotal = amountIsTotal,
                frequency = frequency,
                allTxs = allTxs,
                accountsById = accountsById
            )
            return
        }

        updateInstallmentSeriesTransaction(edited, scope, accountsById)
    }

    private suspend fun convertToInstallmentSeries(
        edited: TransactionEntity,
        startInstallment: Int,
        installmentCount: Int,
        amountIsTotal: Boolean,
        frequency: RecurrenceFrequency,
        accountsById: Map<Long, AccountEntity>
    ) {
        val safeStart = startInstallment.coerceIn(1, installmentCount)
        val amounts = if (amountIsTotal) {
            BrazilianFormatters.splitInstallments(edited.amountCents, installmentCount)
        } else {
            List(installmentCount) { edited.amountCents }
        }
        val groupId = cloudSync.generateLocalId()
        val baseDesc = SeriesProjectionEngine.stripInstallmentSuffix(edited.description)
        val sourceIsCard = accountsById[edited.sourceAccountId]?.type == AccountType.CREDIT_CARD
        val baseDueDate = LocalDate.ofEpochDay(edited.dueEpochDay)
        val baseEpochDate = LocalDate.ofEpochDay(edited.epochDay)

        if (edited.isVirtualProjection) {
            val oldSeriesId = edited.recurrenceId
            if (oldSeriesId != null) {
                skipOccurrenceOnSeries(oldSeriesId, edited, accountsById)
            }
            val batch = (safeStart..installmentCount).map { idx ->
                val step = (idx - safeStart).toLong()
                val dueForIdx = SeriesProjectionEngine.stepDate(baseDueDate, frequency, step).toEpochDay()
                val epochForIdx = if (sourceIsCard) {
                    edited.epochDay
                } else {
                    SeriesProjectionEngine.stepDate(baseEpochDate, frequency, step).toEpochDay()
                }
                val settledThis = idx == safeStart && edited.isSettled
                edited.copy(
                    id = cloudSync.generateLocalId(),
                    description = "$baseDesc $idx/$installmentCount",
                    amountCents = amounts[idx - 1].coerceAtLeast(1L),
                    epochDay = epochForIdx,
                    dueEpochDay = dueForIdx,
                    isSettled = settledThis,
                    settledEpochDay = if (settledThis) (edited.settledEpochDay ?: epochForIdx) else null,
                    launchNature = LaunchNature.INSTALLMENT,
                    recurrenceId = groupId,
                    installmentIndex = idx,
                    installmentTotal = installmentCount,
                    createdAtMillis = System.currentTimeMillis() + idx
                )
            }
            db.transactionDao().insertAll(batch)
            batch.forEach { cloudSync.upsertTransaction(it, isNew = true) }
            return
        }

        // Atualiza o registro existente como safeStart/N (mantendo ID e status de pagamento) e cria (safeStart+1)..N
        val firstInstallment = edited.copy(
            description = "$baseDesc $safeStart/$installmentCount",
            amountCents = amounts[safeStart - 1].coerceAtLeast(1L),
            launchNature = LaunchNature.INSTALLMENT,
            recurrenceId = groupId,
            installmentIndex = safeStart,
            installmentTotal = installmentCount
        )
        db.transactionDao().update(firstInstallment)
        cloudSync.upsertTransaction(firstInstallment, isNew = false)

        val extraInstallments = ((safeStart + 1)..installmentCount).map { idx ->
            val step = (idx - safeStart).toLong()
            val dueForIdx = SeriesProjectionEngine.stepDate(baseDueDate, frequency, step).toEpochDay()
            val epochForIdx = if (sourceIsCard) {
                edited.epochDay
            } else {
                SeriesProjectionEngine.stepDate(baseEpochDate, frequency, step).toEpochDay()
            }
            edited.copy(
                id = cloudSync.generateLocalId(),
                description = "$baseDesc $idx/$installmentCount",
                amountCents = amounts[idx - 1].coerceAtLeast(1L),
                epochDay = epochForIdx,
                dueEpochDay = dueForIdx,
                isSettled = false,
                settledEpochDay = null,
                launchNature = LaunchNature.INSTALLMENT,
                recurrenceId = groupId,
                installmentIndex = idx,
                installmentTotal = installmentCount,
                createdAtMillis = System.currentTimeMillis() + idx
            )
        }
        if (extraInstallments.isNotEmpty()) {
            db.transactionDao().insertAll(extraInstallments)
            extraInstallments.forEach { cloudSync.upsertTransaction(it, isNew = true) }
        }
    }

    private suspend fun rebalanceInstallmentSeries(
        original: TransactionEntity,
        edited: TransactionEntity,
        startInstallment: Int,
        newCount: Int,
        amountIsTotal: Boolean,
        frequency: RecurrenceFrequency,
        allTxs: List<TransactionEntity>,
        accountsById: Map<Long, AccountEntity>
    ) {
        val safeStart = startInstallment.coerceIn(1, newCount)
        val siblings = findInstallmentSiblings(original, allTxs)
            .sortedBy { it.installmentIndex ?: Int.MAX_VALUE }
        val groupId = original.recurrenceId ?: cloudSync.generateLocalId()
        val baseDesc = SeriesProjectionEngine.stripInstallmentSuffix(edited.description)
        val amounts = if (amountIsTotal) {
            BrazilianFormatters.splitInstallments(edited.amountCents, newCount)
        } else {
            List(newCount) { edited.amountCents }
        }
        val sourceIsCard = accountsById[edited.sourceAccountId]?.type == AccountType.CREDIT_CARD
        val anchor = siblings.firstOrNull() ?: original
        val anchorIdx = (anchor.installmentIndex ?: safeStart).coerceIn(safeStart, newCount)
        val desiredDueDay = LocalDate.ofEpochDay(edited.dueEpochDay).dayOfMonth
        val baseDueEpochDay = SeriesProjectionEngine.replaceDayOfMonthKeepingMonth(
            SeriesProjectionEngine.stepDate(LocalDate.ofEpochDay(anchor.dueEpochDay), frequency, -(anchorIdx - safeStart).toLong()).toEpochDay(),
            desiredDueDay
        )
        val baseEpochDay = if (sourceIsCard) {
            anchor.epochDay
        } else {
            SeriesProjectionEngine.replaceDayOfMonthKeepingMonth(
                SeriesProjectionEngine.stepDate(LocalDate.ofEpochDay(anchor.epochDay), frequency, -(anchorIdx - safeStart).toLong()).toEpochDay(),
                desiredDueDay
            )
        }
        val baseDueDate = LocalDate.ofEpochDay(baseDueEpochDay)
        val baseEpochDate = LocalDate.ofEpochDay(baseEpochDay)

        val siblingsByIndex = siblings.associateBy { it.installmentIndex ?: 0 }
        val toInsert = mutableListOf<TransactionEntity>()

        for (idx in safeStart..newCount) {
            val existing = siblingsByIndex[idx]
            val step = (idx - safeStart).toLong()
            val dueForIdx = SeriesProjectionEngine.stepDate(baseDueDate, frequency, step).toEpochDay()
            val epochForIdx = if (sourceIsCard) {
                baseEpochDay
            } else {
                SeriesProjectionEngine.stepDate(baseEpochDate, frequency, step).toEpochDay()
            }
            val amt = amounts[idx - 1].coerceAtLeast(1L)
            if (existing != null) {
                val updated = existing.copy(
                    description = "$baseDesc $idx/$newCount",
                    amountCents = amt,
                    type = edited.type,
                    epochDay = epochForIdx,
                    dueEpochDay = dueForIdx,
                    isSettled = if (existing.id == edited.id) edited.isSettled else existing.isSettled,
                    settledEpochDay = if (existing.id == edited.id) edited.settledEpochDay else existing.settledEpochDay,
                    launchNature = LaunchNature.INSTALLMENT,
                    recurrenceId = groupId,
                    installmentIndex = idx,
                    installmentTotal = newCount,
                    sourceAccountId = edited.sourceAccountId,
                    destinationAccountId = edited.destinationAccountId,
                    categoryId = edited.categoryId,
                    subcategoryId = edited.subcategoryId,
                    budgetId = edited.budgetId,
                    tagsCsv = edited.tagsCsv,
                    notes = edited.notes
                )
                db.transactionDao().update(updated)
                cloudSync.upsertTransaction(updated, isNew = false)
            } else {
                toInsert += edited.copy(
                    id = cloudSync.generateLocalId(),
                    description = "$baseDesc $idx/$newCount",
                    amountCents = amt,
                    epochDay = epochForIdx,
                    dueEpochDay = dueForIdx,
                    isSettled = false,
                    settledEpochDay = null,
                    launchNature = LaunchNature.INSTALLMENT,
                    recurrenceId = groupId,
                    installmentIndex = idx,
                    installmentTotal = newCount,
                    createdAtMillis = System.currentTimeMillis() + idx
                )
            }
        }

        if (toInsert.isNotEmpty()) {
            db.transactionDao().insertAll(toInsert)
            toInsert.forEach { cloudSync.upsertTransaction(it, isNew = true) }
        }

        // Remove parcelas fora do novo intervalo [safeStart..newCount]
        val toDelete = siblings.filter {
            val idx = it.installmentIndex ?: Int.MAX_VALUE
            idx < safeStart || idx > newCount
        }
        for (extra in toDelete) {
            db.transactionDao().delete(extra)
            cloudSync.deleteTransaction(extra.id)
        }
    }

    private suspend fun updateInstallmentSeriesTransaction(
        edited: TransactionEntity,
        scope: SeriesEditScope,
        accountsById: Map<Long, AccountEntity>
    ) {
        if (scope == SeriesEditScope.ONLY_THIS) {
            db.transactionDao().update(edited)
            cloudSync.upsertTransaction(edited, isNew = false)
            return
        }

        val allTxs = db.transactionDao().getAllOnce()
        val original = allTxs.firstOrNull { it.id == edited.id } ?: edited
        val siblings = findInstallmentSiblings(original, allTxs)
        val currentIdx = original.installmentIndex ?: 1
        val newBaseDesc = SeriesProjectionEngine.stripInstallmentSuffix(edited.description)
        val desiredDayOfMonth = LocalDate.ofEpochDay(edited.dueEpochDay).dayOfMonth

        val targets = when (scope) {
            SeriesEditScope.ONLY_THIS -> listOf(original)
            SeriesEditScope.THIS_AND_FOLLOWING -> siblings.filter { (it.installmentIndex ?: 0) >= currentIdx }
            SeriesEditScope.ALL -> siblings
        }

        for (sib in targets) {
            val total = sib.installmentTotal ?: edited.installmentTotal
            val idx = sib.installmentIndex
            val formattedDesc = if (idx != null && total != null && total > 1) {
                "$newBaseDesc $idx/$total"
            } else {
                edited.description
            }
            val updated = if (sib.id == edited.id) {
                edited.copy(description = formattedDesc)
            } else {
                val targetIsCard = accountsById[edited.sourceAccountId]?.type == AccountType.CREDIT_CARD
                val shiftedDue = SeriesProjectionEngine.replaceDayOfMonthKeepingMonth(sib.dueEpochDay, desiredDayOfMonth)
                val shiftedEpoch = if (targetIsCard) {
                    sib.epochDay
                } else {
                    SeriesProjectionEngine.replaceDayOfMonthKeepingMonth(sib.epochDay, desiredDayOfMonth)
                }
                sib.copy(
                    description = formattedDesc,
                    amountCents = edited.amountCents,
                    type = edited.type,
                    epochDay = shiftedEpoch,
                    dueEpochDay = shiftedDue,
                    sourceAccountId = edited.sourceAccountId,
                    destinationAccountId = edited.destinationAccountId,
                    categoryId = edited.categoryId,
                    subcategoryId = edited.subcategoryId,
                    budgetId = edited.budgetId,
                    tagsCsv = edited.tagsCsv,
                    notes = edited.notes
                )
            }
            db.transactionDao().update(updated)
            cloudSync.upsertTransaction(updated, isNew = false)
        }
    }

    private fun findInstallmentSiblings(
        target: TransactionEntity,
        allTxs: List<TransactionEntity>
    ): List<TransactionEntity> {
        if (target.recurrenceId != null) {
            return allTxs.filter {
                it.launchNature == LaunchNature.INSTALLMENT && it.recurrenceId == target.recurrenceId
            }
        }
        val baseDesc = SeriesProjectionEngine.stripInstallmentSuffix(target.description)
        return allTxs.filter {
            it.launchNature == LaunchNature.INSTALLMENT &&
                it.installmentTotal == target.installmentTotal &&
                it.sourceAccountId == target.sourceAccountId &&
                SeriesProjectionEngine.stripInstallmentSuffix(it.description).equals(baseDesc, ignoreCase = true)
        }
    }

    private fun applyEditedFieldsKeepingMonthAndStatus(
        sibling: TransactionEntity,
        edited: TransactionEntity,
        desiredDayOfMonth: Int,
        newRecurrenceId: Long,
        accountsById: Map<Long, AccountEntity>
    ): TransactionEntity {
        val shiftedEpoch = SeriesProjectionEngine.replaceDayOfMonthKeepingMonth(sibling.epochDay, desiredDayOfMonth)
        val targetAcc = accountsById[edited.sourceAccountId]
        val shiftedDue = if (targetAcc?.type == AccountType.CREDIT_CARD && targetAcc.dueDay != null) {
            BrazilianFormatters.calculateCardDueEpochDay(shiftedEpoch, targetAcc.closingDay, targetAcc.dueDay)
        } else {
            shiftedEpoch
        }
        return sibling.copy(
            description = edited.description,
            amountCents = edited.amountCents,
            type = edited.type,
            epochDay = shiftedEpoch,
            dueEpochDay = shiftedDue,
            sourceAccountId = edited.sourceAccountId,
            destinationAccountId = edited.destinationAccountId,
            categoryId = edited.categoryId,
            subcategoryId = edited.subcategoryId,
            budgetId = edited.budgetId,
            recurrenceId = newRecurrenceId,
            tagsCsv = edited.tagsCsv,
            notes = edited.notes
        )
    }

    suspend fun restoreTransaction(transaction: TransactionEntity) {
        val entity = if (transaction.id <= 0L) transaction.copy(id = cloudSync.generateLocalId()) else transaction
        db.transactionDao().insert(entity)
        cloudSync.upsertTransaction(entity, isNew = true)
    }

    suspend fun payCreditCardInvoice(
        cardAccount: AccountEntity,
        sourceAccountId: Long,
        invoiceYearMonth: YearMonth,
        paidEpochDay: Long,
        invoiceTransactionIds: List<Long>,
        paidAmountCents: Long,
        virtualInvoiceTransactions: List<TransactionEntity> = emptyList()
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
        for (vtx in virtualInvoiceTransactions) {
            if (vtx.isVirtualProjection && !vtx.isSettled) {
                val materialized = vtx.copy(
                    id = cloudSync.generateLocalId(),
                    isSettled = true,
                    settledEpochDay = paidEpochDay
                )
                db.transactionDao().insert(materialized)
                cloudSync.upsertTransaction(materialized, isNew = true)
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
                launchNature = LaunchNature.VARIABLE,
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
        if (transaction.isVirtualProjection) {
            val today = BrazilianFormatters.currentEpochDay()
            val materialized = transaction.copy(
                id = cloudSync.generateLocalId(),
                isSettled = true,
                settledEpochDay = today
            )
            db.transactionDao().insert(materialized)
            cloudSync.upsertTransaction(materialized, isNew = true)
            return
        }
        val nextSettled = !transaction.isSettled
        val updated = transaction.copy(
            isSettled = nextSettled,
            settledEpochDay = if (nextSettled) BrazilianFormatters.currentEpochDay() else null
        )
        db.transactionDao().update(updated)
        cloudSync.upsertTransaction(updated, isNew = false)
    }

    suspend fun deleteTransaction(transaction: TransactionEntity) {
        deleteTransactionWithScope(transaction, SeriesEditScope.ONLY_THIS)
    }

    suspend fun deleteTransactionWithScope(
        transaction: TransactionEntity,
        scope: SeriesEditScope
    ) {
        val accountsById = db.accountDao().getAllOnce().associateBy { it.id }

        if (transaction.launchNature == LaunchNature.FIXED && transaction.recurrenceId != null) {
            val seriesId = transaction.recurrenceId
            val series = db.recurrenceDao().getAllOnce().firstOrNull { it.id == seriesId }
            val isCard = accountsById[transaction.sourceAccountId]?.type == AccountType.CREDIT_CARD
            val effDate = if (isCard) transaction.dueEpochDay else transaction.epochDay

            when (scope) {
                SeriesEditScope.ONLY_THIS -> {
                    if (series != null) {
                        skipOccurrenceOnSeries(seriesId, transaction, accountsById)
                    }
                    if (!transaction.isVirtualProjection) {
                        db.transactionDao().delete(transaction)
                        cloudSync.deleteTransaction(transaction.id)
                    }
                }
                SeriesEditScope.THIS_AND_FOLLOWING -> {
                    if (series != null) {
                        val endDay = effDate - 1L
                        val updatedSeries = if (endDay < series.nextRunEpochDay) {
                            series.copy(active = false, endEpochDay = endDay)
                        } else {
                            series.copy(endEpochDay = endDay)
                        }
                        db.recurrenceDao().update(updatedSeries)
                        cloudSync.upsertEntity(
                            LedgerEntityKind.RECURRENCE,
                            updatedSeries.id,
                            updatedSeries.title,
                            CloudEntityMapper.recurrencePayload(updatedSeries),
                            isNew = false
                        )
                    }
                    val toDelete = db.transactionDao().getAllOnce().filter { tx ->
                        if (tx.recurrenceId != seriesId || tx.launchNature != LaunchNature.FIXED) return@filter false
                        val txIsCard = accountsById[tx.sourceAccountId]?.type == AccountType.CREDIT_CARD
                        val txEff = if (txIsCard) tx.dueEpochDay else tx.epochDay
                        txEff >= effDate
                    }
                    for (tx in toDelete) {
                        db.transactionDao().delete(tx)
                        cloudSync.deleteTransaction(tx.id)
                    }
                }
                SeriesEditScope.ALL -> {
                    if (series != null) {
                        db.recurrenceDao().delete(series)
                        cloudSync.deleteEntity(LedgerEntityKind.RECURRENCE, series.id)
                    }
                    val toDelete = db.transactionDao().getAllOnce().filter {
                        it.recurrenceId == seriesId && it.launchNature == LaunchNature.FIXED
                    }
                    for (tx in toDelete) {
                        db.transactionDao().delete(tx)
                        cloudSync.deleteTransaction(tx.id)
                    }
                }
            }
            return
        }

        if (transaction.launchNature == LaunchNature.INSTALLMENT && scope != SeriesEditScope.ONLY_THIS) {
            val allTxs = db.transactionDao().getAllOnce()
            val siblings = findInstallmentSiblings(transaction, allTxs)
            val currentIdx = transaction.installmentIndex ?: 1
            val targets = when (scope) {
                SeriesEditScope.ONLY_THIS -> listOf(transaction)
                SeriesEditScope.THIS_AND_FOLLOWING -> siblings.filter { (it.installmentIndex ?: 0) >= currentIdx }
                SeriesEditScope.ALL -> siblings
            }
            for (tx in targets) {
                db.transactionDao().delete(tx)
                cloudSync.deleteTransaction(tx.id)
            }
            return
        }

        if (!transaction.isVirtualProjection) {
            db.transactionDao().delete(transaction)
            cloudSync.deleteTransaction(transaction.id)
        }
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
        val tags = BrazilianNotificationParser.buildAutoTags(
            rawTitle = item.rawTitle,
            rawBody = item.rawBody,
            installments = installments
        ).joinToString(",")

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

    /**
     * Reprocessa itens pendentes já presentes na Fila de Revisão usando o parser atualizado,
     * substituindo descrições genéricas (ex.: "Compra no crédito aprovada") pelo nome real
     * do estabelecimento extraído de rawBody e reavaliando categoria/regras aprendidas.
     */
    suspend fun reparsePendingNotifications(): Int {
        val pending = db.capturedNotificationDao().getByStatusOnce(CapturedNotificationStatus.PENDING)
        if (pending.isEmpty()) return 0

        val accounts = db.accountDao().getAllOnce()
        val categories = db.categoryDao().getAllOnce()
        val learnedRules = db.merchantRuleDao().getAllOnce()
        var updatedCount = 0

        for (item in pending) {
            val source = NotificationSourceRegistry.findByPackage(item.sourcePackage)
                ?: NotificationSourceRegistry.sources.firstOrNull {
                    it.displayName.equals(item.sourceName, ignoreCase = true)
                }
                ?: continue
            val preferredAccId = notifPrefs.getDefaultAccountId(source.key)
            val reparsed = BrazilianNotificationParser.buildCapturedEntity(
                source = source,
                sourcePackage = item.sourcePackage,
                rawTitle = item.rawTitle,
                rawBody = item.rawBody,
                accounts = accounts,
                categories = categories,
                preferredAccountId = preferredAccId,
                learnedRules = learnedRules
            ) ?: continue

            val newDesc = reparsed.parsedDescription
            val newCat = reparsed.suggestedCategoryId ?: item.suggestedCategoryId
            val newAcc = reparsed.suggestedAccountId ?: item.suggestedAccountId
            if (
                newDesc != item.parsedDescription ||
                newCat != item.suggestedCategoryId ||
                newAcc != item.suggestedAccountId ||
                reparsed.dedupHash != item.dedupHash
            ) {
                db.capturedNotificationDao().insert(
                    item.copy(
                        parsedDescription = newDesc,
                        suggestedCategoryId = newCat,
                        suggestedAccountId = newAcc,
                        dedupHash = reparsed.dedupHash
                    )
                )
                updatedCount++
            }
        }
        return updatedCount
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

    suspend fun prepareStatementImportPreview(
        content: String,
        targetAccountId: Long
    ): Result<StatementImportPreview> = runCatching {
        val accounts = db.accountDao().getAllOnce()
        val targetAcc = accounts.firstOrNull { it.id == targetAccountId }
            ?: accounts.firstOrNull()
            ?: error("Nenhuma conta cadastrada para importação.")
        val isCard = targetAcc.type == AccountType.CREDIT_CARD
        val rows = DataPortabilityManager.parseStatementFile(content, isCreditCardTarget = isCard)
        if (rows.isEmpty()) error("Nenhum lançamento válido encontrado no arquivo CSV/OFX.")

        val existing = db.transactionDao().getAllOnce()
        val existingFitIds = existing
            .filter { it.sourceAccountId == targetAcc.id }
            .mapNotNull { DataPortabilityManager.extractFitIdFromNotes(it.notes) }
            .toMutableSet()
        val existingFingerprints = existing.map {
            DataPortabilityManager.buildStatementFingerprint(
                accountId = it.sourceAccountId,
                epochDay = it.epochDay,
                amountCents = it.amountCents,
                type = it.type,
                description = it.description
            )
        }.toMutableSet()

        val categories = db.categoryDao().getAllOnce()
        val categoryMap = categories.associateBy { it.id }
        val rules = db.merchantRuleDao().getAllOnce()

        val seenInFileFitIds = mutableSetOf<String>()
        val seenInFileFingerprints = mutableSetOf<String>()

        val previewItems = rows.mapIndexed { idx, row ->
            val fp = DataPortabilityManager.buildStatementFingerprint(
                accountId = targetAcc.id,
                epochDay = row.epochDay,
                amountCents = row.amountCents,
                type = row.type,
                description = row.description
            )
            val fitId = row.fitId
            val dupReason = when {
                fitId != null && fitId in existingFitIds -> "Já importado (ID bancário)"
                fitId != null && !seenInFileFitIds.add(fitId) -> "Repetido no arquivo (ID bancário)"
                fitId == null && fp in existingFingerprints -> "Já existe no extrato"
                fitId == null && !seenInFileFingerprints.add(fp) -> "Repetido no arquivo"
                fitId != null && fp in existingFingerprints -> "Já existe no extrato"
                else -> null
            }

            val normDesc = BrazilianNotificationParser.normalizeMerchantPattern(row.description)
            val ruleCatId = rules.firstOrNull {
                it.normalizedPattern.length >= 3 && normDesc.contains(it.normalizedPattern)
            }?.categoryId?.takeIf { cid -> categoryMap.containsKey(cid) }

            StatementImportPreviewItem(
                index = idx,
                row = row,
                isDuplicate = dupReason != null,
                duplicateReason = dupReason,
                suggestedCategoryName = ruleCatId?.let { categoryMap[it]?.name }
            )
        }

        val dupCount = previewItems.count { it.isDuplicate }
        StatementImportPreview(
            targetAccountId = targetAcc.id,
            targetAccountName = targetAcc.name,
            isCreditCard = isCard,
            items = previewItems,
            newCount = previewItems.size - dupCount,
            duplicateCount = dupCount
        )
    }

    suspend fun executeStatementImport(
        targetAccountId: Long,
        selectedRows: List<ImportedStatementRow>,
        onProgress: (processed: Int, total: Int, currentDesc: String) -> Unit = { _, _, _ -> }
    ): Result<Int> = statementImportMutex.withLock {
        runCatching {
            if (selectedRows.isEmpty()) return@runCatching 0
            val accounts = db.accountDao().getAllOnce()
            val targetAcc = accounts.firstOrNull { it.id == targetAccountId }
                ?: accounts.firstOrNull()
                ?: error("Nenhuma conta cadastrada para importação.")
            val isCard = targetAcc.type == AccountType.CREDIT_CARD

            val existing = db.transactionDao().getAllOnce()
            val existingFitIds = existing
                .filter { it.sourceAccountId == targetAcc.id }
                .mapNotNull { DataPortabilityManager.extractFitIdFromNotes(it.notes) }
                .toMutableSet()
            val existingFingerprints = existing.map {
                DataPortabilityManager.buildStatementFingerprint(
                    accountId = it.sourceAccountId,
                    epochDay = it.epochDay,
                    amountCents = it.amountCents,
                    type = it.type,
                    description = it.description
                )
            }.toMutableSet()

            val categories = db.categoryDao().getAllOnce()
            val rules = db.merchantRuleDao().getAllOnce()
            val total = selectedRows.size
            var imported = 0

            selectedRows.forEachIndexed { index, row ->
                onProgress(index, total, row.description)
                val fp = DataPortabilityManager.buildStatementFingerprint(
                    accountId = targetAcc.id,
                    epochDay = row.epochDay,
                    amountCents = row.amountCents,
                    type = row.type,
                    description = row.description
                )
                val fitId = row.fitId
                val isDup = (fitId != null && fitId in existingFitIds) || (fp in existingFingerprints)
                if (!isDup) {
                    if (fitId != null) existingFitIds.add(fitId)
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
                onProgress(index + 1, total, row.description)
            }
            imported
        }
    }

    suspend fun importStatementFile(content: String, targetAccountId: Long): Result<Int> {
        val preview = prepareStatementImportPreview(content, targetAccountId)
            .getOrElse { return Result.failure(it) }
        val newRows = preview.items.filter { !it.isDuplicate }.map { it.row }
        return executeStatementImport(preview.targetAccountId, newRows)
    }

    suspend fun findDuplicateTransactions(): List<DuplicateTransactionGroup> {
        val accountsById = db.accountDao().getAllOnce().associateBy { it.id }
        val transactions = db.transactionDao().getAllOnce()
        return detectDuplicateTransactionGroups(transactions, accountsById)
    }

    suspend fun removeDuplicateTransactions(idsToDelete: List<Long>): Int {
        if (idsToDelete.isEmpty()) return 0
        val idSet = idsToDelete.toSet()
        val allTxs = db.transactionDao().getAllOnce()
        var deleted = 0
        for (tx in allTxs) {
            if (tx.id in idSet) {
                deleteTransaction(tx)
                deleted++
            }
        }
        return deleted
    }

    companion object {
        private const val KEY_PRESETS_SEEDED = "brazilian_presets_seeded_v1"
        private const val KEY_PDF_TAXONOMY_V2 = "pdf_taxonomy_applied_v2"
        private const val KEY_BILLS_MIGRATED_TO_FIXED = "legacy_bills_migrated_to_fixed_v1"

        fun detectDuplicateTransactionGroups(
            transactions: List<TransactionEntity>,
            accountsById: Map<Long, AccountEntity>
        ): List<DuplicateTransactionGroup> {
            return transactions
                .filter { it.id > 0L }
                .groupBy { tx ->
                    val baseFp = DataPortabilityManager.buildStatementFingerprint(
                        accountId = tx.sourceAccountId,
                        epochDay = tx.epochDay,
                        amountCents = tx.amountCents,
                        type = tx.type,
                        description = tx.description
                    )
                    "$baseFp|${tx.launchNature.name}|${tx.installmentIndex ?: 0}"
                }
                .filterValues { it.size > 1 }
                .map { (key, group) ->
                    // Mantém o registro mais completo (categorizado, efetivado e mais antigo)
                    val sorted = group.sortedWith(
                        compareByDescending<TransactionEntity> { it.categoryId != null }
                            .thenByDescending { it.isSettled }
                            .thenBy { it.id }
                    )
                    val keep = sorted.first()
                    val dups = sorted.drop(1)
                    DuplicateTransactionGroup(
                        key = key,
                        keep = keep,
                        duplicates = dups,
                        accountName = accountsById[keep.sourceAccountId]?.name ?: "Conta"
                    )
                }
                .sortedByDescending { it.keep.epochDay }
        }
    }
}
