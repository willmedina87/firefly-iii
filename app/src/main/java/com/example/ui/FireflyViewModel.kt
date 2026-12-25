package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.cloud.CloudSyncStatus
import com.example.data.model.AccountEntity
import com.example.data.model.AccountType
import com.example.data.model.AccountWithBalance
import com.example.data.model.BillDisplay
import com.example.data.model.BillEntity
import com.example.data.model.BillStatus
import com.example.data.model.BudgetEntity
import com.example.data.model.BudgetProgress
import com.example.data.model.CapturedNotificationEntity
import com.example.data.model.CardBrand
import com.example.data.model.CategoryEntity
import com.example.data.model.CategorySpend
import com.example.data.model.CategoryWithSubcategories
import com.example.data.model.LaunchNature
import com.example.data.model.MerchantRuleEntity
import com.example.data.model.MonthlyCashFlow
import com.example.data.model.PiggyBankDisplay
import com.example.data.model.PiggyBankEntity
import com.example.data.model.PiggyBankEventEntity
import com.example.data.model.RecurrenceDisplay
import com.example.data.model.RecurrenceEntity
import com.example.data.model.RecurrenceFrequency
import com.example.data.model.ReportRange
import com.example.data.model.ReportSummaryMetrics
import com.example.data.model.SeriesEditScope
import com.example.data.model.SettlementFilter
import com.example.data.model.SubcategoryEntity
import com.example.data.model.TagEntity
import com.example.data.model.TagSummary
import com.example.data.model.TransactionDisplay
import com.example.data.model.TransactionEntity
import com.example.data.model.TransactionType
import com.example.data.model.UnifiedFilterCriteria
import com.example.data.repository.DuplicateTransactionGroup
import com.example.data.repository.FireflyRepository
import com.example.util.BrazilianFormatters
import com.example.util.FireflyPdfExporter
import com.example.util.SeriesProjectionEngine
import com.example.util.StatementImportPreview
import com.example.util.StatementImportProgress
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.max

data class TransactionFilterState(
    val query: String = "",
    val type: TransactionType? = null,
    val launchNature: LaunchNature? = null,
    val accountId: Long? = null,
    val categoryId: Long? = null,
    val tag: String? = null,
    val settlementFilter: SettlementFilter = SettlementFilter.ALL,
    val startEpochDay: Long? = null,
    val endEpochDay: Long? = null,
    val onlySelectedMonth: Boolean = true
)

data class ReportFilterState(
    val range: ReportRange = ReportRange.HALF_YEAR,
    val query: String = "",
    val customStartEpochDay: Long? = null,
    val customEndEpochDay: Long? = null,
    val tag: String? = null,
    val settlementFilter: SettlementFilter = SettlementFilter.ALL,
    val accountId: Long? = null,
    val categoryId: Long? = null
)

data class FireflyUiState(
    val isReady: Boolean = false,
    val selectedYearMonth: YearMonth = BrazilianFormatters.currentYearMonth(),
    val reportFilter: ReportFilterState = ReportFilterState(),
    val filter: TransactionFilterState = TransactionFilterState(),
    val accounts: List<AccountWithBalance> = emptyList(),
    val rawAccounts: List<AccountEntity> = emptyList(),
    val categories: List<CategoryEntity> = emptyList(),
    val subcategories: List<SubcategoryEntity> = emptyList(),
    val categoriesWithSubcategories: List<CategoryWithSubcategories> = emptyList(),
    val allTransactions: List<TransactionDisplay> = emptyList(),
    val monthTransactions: List<TransactionDisplay> = emptyList(),
    val filteredTransactions: List<TransactionDisplay> = emptyList(),
    val upcomingDueExpenses: List<TransactionDisplay> = emptyList(),
    val reportTransactions: List<TransactionDisplay> = emptyList(),
    val reportExpenseMetrics: ReportSummaryMetrics = ReportSummaryMetrics(),
    val reportIncomeMetrics: ReportSummaryMetrics = ReportSummaryMetrics(),
    val budgets: List<BudgetProgress> = emptyList(),
    val rawBudgets: List<BudgetEntity> = emptyList(),
    val piggyBanks: List<PiggyBankDisplay> = emptyList(),
    val bills: List<BillDisplay> = emptyList(),
    val recurrences: List<RecurrenceDisplay> = emptyList(),
    val rawRecurrences: List<RecurrenceEntity> = emptyList(),
    val tagSummaries: List<TagSummary> = emptyList(),
    val pendingNotifications: List<CapturedNotificationEntity> = emptyList(),
    val allNotifications: List<CapturedNotificationEntity> = emptyList(),
    val merchantRules: List<MerchantRuleEntity> = emptyList(),
    val cloudSyncStatus: CloudSyncStatus = CloudSyncStatus(),
    val totalAssetsCents: Long = 0L,
    val totalLiabilitiesCents: Long = 0L,
    val netWorthCents: Long = 0L,
    val projectedMonthEndNetWorthCents: Long = 0L,
    val projectedMonthEndSavingsCents: Long = 0L,
    val monthSettledNetCents: Long = 0L,
    val liquidBalanceCents: Long = 0L,
    val reserveBalanceCents: Long = 0L,
    val monthIncomeCents: Long = 0L,
    val monthExpenseCents: Long = 0L,
    val monthNetCents: Long = 0L,
    val previousMonthIncomeCents: Long = 0L,
    val previousMonthExpenseCents: Long = 0L,
    val monthElapsedRatio: Float = 0f,
    val monthlyCashFlow: List<MonthlyCashFlow> = emptyList(),
    val categorySpends: List<CategorySpend> = emptyList(),
    val snackbarMessage: String? = null
)

private data class CoreDataBundle(
    val accounts: List<AccountEntity>,
    val categories: List<CategoryEntity>,
    val subcategories: List<SubcategoryEntity>,
    val budgets: List<BudgetEntity>,
    val transactions: List<TransactionEntity>
)

private data class PlanningDataBundle(
    val piggyBanks: List<PiggyBankEntity>,
    val piggyEvents: List<PiggyBankEventEntity>,
    val bills: List<BillEntity>,
    val recurrences: List<RecurrenceEntity>,
    val tags: List<TagEntity>
)

private data class ControlsBundle(
    val yearMonth: YearMonth,
    val reportFilter: ReportFilterState,
    val filter: TransactionFilterState,
    val snackbar: String?,
    val ready: Boolean
)

private data class SyncAndNotifBundle(
    val pendingNotifications: List<CapturedNotificationEntity>,
    val allNotifications: List<CapturedNotificationEntity>,
    val merchantRules: List<MerchantRuleEntity>,
    val cloudSyncStatus: CloudSyncStatus
)

class FireflyViewModel(
    private val repository: FireflyRepository,
    private val currentUserId: String
) : ViewModel() {

    private val selectedYearMonth = MutableStateFlow(BrazilianFormatters.currentYearMonth())
    private val reportFilter = MutableStateFlow(ReportFilterState())
    private val filterState = MutableStateFlow(TransactionFilterState())
    private val snackbarMessage = MutableStateFlow<String?>(null)
    private val isReady = MutableStateFlow(false)

    private val _isAnalyzingStatement = MutableStateFlow(false)
    val isAnalyzingStatement: StateFlow<Boolean> = _isAnalyzingStatement.asStateFlow()

    private val _statementImportPreview = MutableStateFlow<StatementImportPreview?>(null)
    val statementImportPreview: StateFlow<StatementImportPreview?> = _statementImportPreview.asStateFlow()

    private val _statementImportProgress = MutableStateFlow<StatementImportProgress?>(null)
    val statementImportProgress: StateFlow<StatementImportProgress?> = _statementImportProgress.asStateFlow()

    private val _duplicateGroups = MutableStateFlow<List<DuplicateTransactionGroup>?>(null)
    val duplicateGroups: StateFlow<List<DuplicateTransactionGroup>?> = _duplicateGroups.asStateFlow()

    init {
        viewModelScope.launch {
            if (currentUserId == OFFLINE_USER_ID) {
                repository.initializeBrazilianPresetsIfNeeded()
            } else {
                val syncResult = repository.bootstrapCloudSync()
                if (syncResult.isFailure) {
                    repository.initializeBrazilianPresetsIfNeeded()
                }
            }
            val migratedBills = repository.migrateLegacyBillsToFixedSeriesIfNeeded()
            repository.reparsePendingNotifications()
            if (migratedBills > 0) {
                snackbarMessage.value = "$migratedBills conta(s) a pagar convertidas em despesas Fixas."
            }
            isReady.value = true
        }
    }

    override fun onCleared() {
        super.onCleared()
        repository.stopCloudSync()
    }

    fun prepareSignOut() {
        repository.stopCloudSync()
    }

    private val coreFlow = combine(
        repository.accounts,
        repository.categories,
        repository.subcategories,
        repository.budgets,
        repository.transactions
    ) { accounts, categories, subcategories, budgets, transactions ->
        CoreDataBundle(accounts, categories, subcategories, budgets, transactions)
    }

    private val planningFlow = combine(
        repository.piggyBanks,
        repository.piggyBankEvents,
        repository.bills,
        repository.recurrences,
        repository.tags
    ) { piggies, events, bills, recurrences, tags ->
        PlanningDataBundle(piggies, events, bills, recurrences, tags)
    }

    private val controlsFlow = combine(
        selectedYearMonth,
        reportFilter,
        filterState,
        snackbarMessage,
        isReady
    ) { ym, rFilter, filter, snack, ready ->
        ControlsBundle(ym, rFilter, filter, snack, ready)
    }

    private val syncAndNotifFlow = combine(
        repository.pendingNotifications,
        repository.allNotifications,
        repository.merchantRules,
        repository.cloudSyncStatus
    ) { pendingNotifs, allNotifs, rules, syncStatus ->
        SyncAndNotifBundle(pendingNotifs, allNotifs, rules, syncStatus)
    }

    val uiState: StateFlow<FireflyUiState> = combine(
        coreFlow,
        planningFlow,
        controlsFlow,
        syncAndNotifFlow
    ) { core, planning, controls, syncNotif ->
        buildUiState(core, planning, controls, syncNotif)
    }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = FireflyUiState()
        )

    private fun buildUiState(
        core: CoreDataBundle,
        planning: PlanningDataBundle,
        controls: ControlsBundle,
        syncNotif: SyncAndNotifBundle
    ): FireflyUiState {
        val (monthStart, monthEnd) = BrazilianFormatters.yearMonthBounds(controls.yearMonth)
        val (prevStart, prevEnd) = BrazilianFormatters.yearMonthBounds(controls.yearMonth.minusMonths(1))
        val today = BrazilianFormatters.currentEpochDay()
        val accountMap = core.accounts.associateBy { it.id }
        val categoryMap = core.categories.associateBy { it.id }
        val subcategoryMap = core.subcategories.associateBy { it.id }
        val budgetMap = core.budgets.associateBy { it.id }

        val rf = controls.reportFilter
        val (repStart, repEnd) = if (rf.range == ReportRange.CUSTOM) {
            (rf.customStartEpochDay ?: monthStart) to (rf.customEndEpochDay ?: monthEnd)
        } else {
            val monthsCount = rf.range.months.coerceAtLeast(1)
            val s = controls.yearMonth.minusMonths((monthsCount - 1).toLong()).atDay(1).toEpochDay()
            val e = controls.yearMonth.atEndOfMonth().toEpochDay()
            s to e
        }

        val filter = controls.filter
        val filterStart = if (filter.onlySelectedMonth) monthStart else (filter.startEpochDay ?: minOf(monthStart, prevStart))
        val filterEnd = if (filter.onlySelectedMonth) monthEnd else (filter.endEpochDay ?: maxOf(monthEnd, today + 30L))

        val projStart = minOf(monthStart, prevStart, repStart, filterStart, today - 30L)
        val projEnd = maxOf(monthEnd, prevEnd, repEnd, filterEnd, today + 7L)

        val virtualFixedTransactions = SeriesProjectionEngine.projectSeriesForRange(
            seriesList = planning.recurrences,
            realTransactions = core.transactions,
            accountsById = accountMap,
            rangeStartEpochDay = projStart,
            rangeEndEpochDay = projEnd
        )
        val combinedTransactions = core.transactions + virtualFixedTransactions

        val subsByCategory = core.subcategories.groupBy { it.categoryId }
        val categoriesWithSubs = core.categories.map { cat ->
            CategoryWithSubcategories(
                category = cat,
                subcategories = subsByCategory[cat.id].orEmpty()
            )
        }

        val accountsWithBalance = computeAccountsWithBalance(
            accounts = core.accounts,
            transactions = combinedTransactions,
            monthStart = monthStart,
            monthEnd = monthEnd
        )

        val totalAssets = accountsWithBalance
            .filter { !it.account.type.isLiability && it.account.active }
            .sumOf { it.currentBalanceCents }
        val totalLiabilities = accountsWithBalance
            .filter { it.account.type.isLiability && it.account.active }
            .sumOf { if (it.currentBalanceCents < 0) -it.currentBalanceCents else 0L }
        val netWorth = accountsWithBalance
            .filter { it.account.active }
            .sumOf { it.currentBalanceCents }
        val liquidBalance = accountsWithBalance
            .filter {
                it.account.active && (
                    it.account.type == AccountType.CHECKING_PIX ||
                        it.account.type == AccountType.CASH
                    )
            }
            .sumOf { it.currentBalanceCents }
        val reserveBalance = accountsWithBalance
            .filter {
                it.account.active && (
                    it.account.type == AccountType.SAVINGS ||
                        it.account.type == AccountType.INVESTMENT
                    )
            }
            .sumOf { it.currentBalanceCents }

        val allTxDisplays = combinedTransactions.map { tx ->
            val sourceAcc = accountMap[tx.sourceAccountId]
            val cat = tx.categoryId?.let { categoryMap[it] }
            val sub = tx.subcategoryId?.let { subcategoryMap[it] }
            TransactionDisplay(
                transaction = tx,
                sourceAccountName = sourceAcc?.name ?: "Conta removida",
                destinationAccountName = tx.destinationAccountId?.let { accountMap[it]?.name ?: "Conta removida" },
                categoryName = cat?.name,
                subcategoryName = sub?.name,
                categoryColorHex = cat?.colorHex,
                categoryIconKey = cat?.iconKey,
                budgetName = tx.budgetId?.let { budgetMap[it]?.name },
                tags = BrazilianFormatters.parseTagsCsv(tx.tagsCsv),
                isCreditCard = sourceAcc?.type == AccountType.CREDIT_CARD,
                sourceCardBrand = sourceAcc?.cardBrand ?: CardBrand.NONE,
                isExcludedFromBudget = sourceAcc?.excludeFromBudget == true
            )
        }

        val monthTxDisplays = sortNewestFirst(
            allTxDisplays.filter {
                val d = if (it.isCreditCard) it.transaction.dueEpochDay else it.transaction.epochDay
                d in monthStart..monthEnd
            }
        )
        val budgetMonthTxDisplays = monthTxDisplays.filter { !it.isExcludedFromBudget }
        val monthIncome = budgetMonthTxDisplays
            .filter { it.transaction.type == TransactionType.INCOME }
            .sumOf { it.transaction.amountCents }
        val monthExpense = budgetMonthTxDisplays
            .filter { it.transaction.type == TransactionType.EXPENSE }
            .sumOf { it.transaction.amountCents }
        val monthNet = monthIncome - monthExpense
        val monthSettledIncome = budgetMonthTxDisplays
            .filter { it.transaction.type == TransactionType.INCOME && it.transaction.isSettled }
            .sumOf { it.transaction.amountCents }
        val monthSettledExpense = budgetMonthTxDisplays
            .filter { it.transaction.type == TransactionType.EXPENSE && it.transaction.isSettled }
            .sumOf { it.transaction.amountCents }
        val monthSettledNet = monthSettledIncome - monthSettledExpense

        val prevMonthTxs = allTxDisplays.filter {
            !it.isExcludedFromBudget && run {
                val d = if (it.isCreditCard) it.transaction.dueEpochDay else it.transaction.epochDay
                d in prevStart..prevEnd
            }
        }
        val prevMonthIncome = prevMonthTxs
            .filter { it.transaction.type == TransactionType.INCOME }
            .sumOf { it.transaction.amountCents }
        val prevMonthExpense = prevMonthTxs
            .filter { it.transaction.type == TransactionType.EXPENSE }
            .sumOf { it.transaction.amountCents }

        val ledgerCriteria = UnifiedFilterCriteria(
            query = filter.query,
            startEpochDay = if (filter.onlySelectedMonth) monthStart else filter.startEpochDay,
            endEpochDay = if (filter.onlySelectedMonth) monthEnd else filter.endEpochDay,
            tag = filter.tag,
            settlementFilter = filter.settlementFilter,
            accountId = filter.accountId,
            categoryId = filter.categoryId,
            type = filter.type,
            launchNature = filter.launchNature
        )
        val filteredTx = sortNewestFirst(applyUnifiedFilter(allTxDisplays, ledgerCriteria))

        val upcomingDueExpenses = allTxDisplays
            .filter { item ->
                !item.isExcludedFromBudget &&
                    item.transaction.type == TransactionType.EXPENSE &&
                    !item.transaction.isSettled &&
                    run {
                        val eff = if (item.isCreditCard) item.transaction.dueEpochDay else item.transaction.epochDay
                        eff in (today - 30L)..(today + 5L)
                    }
            }
            .sortedBy { if (it.isCreditCard) it.transaction.dueEpochDay else it.transaction.epochDay }

        val todayDate = LocalDate.now()
        val daysInSelectedMonth = controls.yearMonth.lengthOfMonth()
        val daysLeftInMonth = if (YearMonth.from(todayDate) == controls.yearMonth) {
            max(1, daysInSelectedMonth - todayDate.dayOfMonth + 1)
        } else {
            daysInSelectedMonth
        }
        val monthElapsedRatio = when {
            YearMonth.from(todayDate) == controls.yearMonth ->
                (todayDate.dayOfMonth.toFloat() / daysInSelectedMonth.toFloat()).coerceIn(0f, 1f)
            controls.yearMonth.isBefore(YearMonth.from(todayDate)) -> 1f
            else -> 0f
        }

        val budgetProgressList = core.budgets.map { budget ->
            val spent = budgetMonthTxDisplays
                .filter { txDisp ->
                    txDisp.transaction.type == TransactionType.EXPENSE && (
                        txDisp.transaction.budgetId == budget.id ||
                            (budget.categoryId != null && txDisp.transaction.categoryId == budget.categoryId)
                        )
                }
                .sumOf { it.transaction.amountCents }
            val remaining = budget.monthlyLimitCents - spent
            val ratio = if (budget.monthlyLimitCents > 0L) {
                (spent.toFloat() / budget.monthlyLimitCents.toFloat()).coerceAtLeast(0f)
            } else 0f
            val dailySuggested = if (remaining > 0L) remaining / daysLeftInMonth else 0L
            BudgetProgress(
                budget = budget,
                spentCents = spent,
                remainingCents = remaining,
                ratio = ratio,
                dailySuggestedCents = dailySuggested,
                linkedCategoryName = budget.categoryId?.let { categoryMap[it]?.name }
            )
        }

        val eventsByPiggy = planning.piggyEvents.groupBy { it.piggyBankId }
        val piggyDisplays = planning.piggyBanks.map { pb ->
            val ratio = if (pb.targetAmountCents > 0L) {
                (pb.currentAmountCents.toFloat() / pb.targetAmountCents.toFloat()).coerceIn(0f, 1f)
            } else 0f
            PiggyBankDisplay(
                piggyBank = pb,
                accountName = pb.accountId?.let { accountMap[it]?.name },
                progressRatio = ratio,
                remainingCents = (pb.targetAmountCents - pb.currentAmountCents).coerceAtLeast(0L),
                recentEvents = eventsByPiggy[pb.id].orEmpty().take(5)
            )
        }

        val billDisplays = planning.bills.map { bill ->
            val daysUntil = bill.nextDueEpochDay - today
            val paidThisMonth = bill.lastPaidEpochDay != null && bill.lastPaidEpochDay in monthStart..monthEnd
            val status = when {
                paidThisMonth && daysUntil > 5 -> BillStatus.PAID_THIS_CYCLE
                daysUntil < 0 -> BillStatus.OVERDUE
                daysUntil <= 5 -> BillStatus.DUE_SOON
                else -> BillStatus.UPCOMING
            }
            BillDisplay(
                bill = bill,
                status = status,
                categoryName = bill.categoryId?.let { categoryMap[it]?.name },
                accountName = bill.defaultAccountId?.let { accountMap[it]?.name },
                averageAmountCents = (bill.minAmountCents + bill.maxAmountCents) / 2L,
                daysUntilDue = daysUntil
            )
        }

        val recurrenceDisplays = planning.recurrences.map { rec ->
            RecurrenceDisplay(
                recurrence = rec,
                sourceAccountName = accountMap[rec.sourceAccountId]?.name ?: "Conta",
                destinationAccountName = rec.destinationAccountId?.let { accountMap[it]?.name },
                categoryName = rec.categoryId?.let { categoryMap[it]?.name },
                isDueOrOverdue = rec.active && rec.nextRunEpochDay <= today
            )
        }

        val tagSummaries = planning.tags.map { tag ->
            val matching = allTxDisplays.filter { !it.isVirtualProjection && it.tags.contains(tag.name) }
            TagSummary(
                tag = tag,
                transactionCount = matching.size,
                totalExpenseCents = matching.filter { it.transaction.type == TransactionType.EXPENSE }
                    .sumOf { it.transaction.amountCents },
                totalIncomeCents = matching.filter { it.transaction.type == TransactionType.INCOME }
                    .sumOf { it.transaction.amountCents }
            )
        }

        val reportCriteria = UnifiedFilterCriteria(
            query = rf.query,
            startEpochDay = repStart,
            endEpochDay = repEnd,
            tag = rf.tag,
            settlementFilter = rf.settlementFilter,
            accountId = rf.accountId,
            categoryId = rf.categoryId,
            type = null
        )
        val reportFiltered = applyUnifiedFilter(allTxDisplays, reportCriteria)
            .let { list ->
                if (rf.accountId == null) list.filter { !it.isExcludedFromBudget } else list
            }
        val reportExpenses = reportFiltered.filter { it.transaction.type == TransactionType.EXPENSE }
        val reportIncomes = reportFiltered.filter { it.transaction.type == TransactionType.INCOME }

        val reportExpenseMetrics = FireflyPdfExporter.computeMetrics(reportExpenses)
        val reportIncomeMetrics = FireflyPdfExporter.computeMetrics(reportIncomes)

        val startYm = YearMonth.from(LocalDate.ofEpochDay(repStart))
        val endYm = YearMonth.from(LocalDate.ofEpochDay(repEnd))
        val cashFlowSeries = buildList {
            var cursor = startYm
            var guard = 0
            while (!cursor.isAfter(endYm) && guard < 24) {
                val (s, e) = BrazilianFormatters.yearMonthBounds(cursor)
                val inYm = reportFiltered.filter {
                    val d = if (it.isCreditCard) it.transaction.dueEpochDay else it.transaction.epochDay
                    d in s..e
                }
                add(
                    MonthlyCashFlow(
                        yearMonth = cursor,
                        incomeCents = inYm.filter { it.transaction.type == TransactionType.INCOME }.sumOf { it.transaction.amountCents },
                        expenseCents = inYm.filter { it.transaction.type == TransactionType.EXPENSE }.sumOf { it.transaction.amountCents }
                    )
                )
                cursor = cursor.plusMonths(1)
                guard++
            }
        }

        val totalRangeExpense = reportExpenses.sumOf { it.transaction.amountCents }
        val categorySpends = reportExpenses
            .groupBy { it.transaction.categoryId }
            .map { (catId, txs) ->
                val sum = txs.sumOf { it.transaction.amountCents }
                val cat = catId?.let { categoryMap[it] }
                CategorySpend(
                    categoryId = catId,
                    categoryName = cat?.name ?: "Sem categoria",
                    colorHex = cat?.colorHex ?: 0xFF64748B,
                    totalCents = sum,
                    percentage = if (totalRangeExpense > 0L) sum.toFloat() / totalRangeExpense.toFloat() else 0f
                )
            }
            .sortedByDescending { it.totalCents }

        return FireflyUiState(
            isReady = controls.ready,
            selectedYearMonth = controls.yearMonth,
            reportFilter = rf,
            filter = filter,
            accounts = accountsWithBalance,
            rawAccounts = core.accounts,
            categories = core.categories,
            subcategories = core.subcategories,
            categoriesWithSubcategories = categoriesWithSubs,
            allTransactions = allTxDisplays,
            monthTransactions = monthTxDisplays,
            filteredTransactions = filteredTx,
            upcomingDueExpenses = upcomingDueExpenses,
            reportTransactions = reportFiltered,
            reportExpenseMetrics = reportExpenseMetrics,
            reportIncomeMetrics = reportIncomeMetrics,
            budgets = budgetProgressList,
            rawBudgets = core.budgets,
            piggyBanks = piggyDisplays,
            bills = billDisplays,
            recurrences = recurrenceDisplays,
            rawRecurrences = planning.recurrences,
            tagSummaries = tagSummaries,
            pendingNotifications = syncNotif.pendingNotifications,
            allNotifications = syncNotif.allNotifications,
            merchantRules = syncNotif.merchantRules,
            cloudSyncStatus = syncNotif.cloudSyncStatus,
            totalAssetsCents = totalAssets,
            totalLiabilitiesCents = totalLiabilities,
            netWorthCents = netWorth,
            projectedMonthEndNetWorthCents = netWorth,
            projectedMonthEndSavingsCents = monthNet,
            monthSettledNetCents = monthSettledNet,
            liquidBalanceCents = liquidBalance,
            reserveBalanceCents = reserveBalance,
            monthIncomeCents = monthIncome,
            monthExpenseCents = monthExpense,
            monthNetCents = monthNet,
            previousMonthIncomeCents = prevMonthIncome,
            previousMonthExpenseCents = prevMonthExpense,
            monthElapsedRatio = monthElapsedRatio,
            monthlyCashFlow = cashFlowSeries,
            categorySpends = categorySpends,
            snackbarMessage = controls.snackbar
        )
    }

    fun applyUnifiedFilter(
        source: List<TransactionDisplay>,
        criteria: UnifiedFilterCriteria
    ): List<TransactionDisplay> {
        return source.filter { item ->
            val tx = item.transaction
            val refDate = if (item.isCreditCard) tx.dueEpochDay else tx.epochDay

            val matchesStart = criteria.startEpochDay == null || refDate >= criteria.startEpochDay
            val matchesEnd = criteria.endEpochDay == null || refDate <= criteria.endEpochDay
            val matchesQuery = criteria.query.isBlank() ||
                tx.description.contains(criteria.query, ignoreCase = true) ||
                (item.categoryName?.contains(criteria.query, ignoreCase = true) == true) ||
                (item.subcategoryName?.contains(criteria.query, ignoreCase = true) == true) ||
                item.sourceAccountName.contains(criteria.query, ignoreCase = true) ||
                item.tags.any { it.contains(criteria.query, ignoreCase = true) }
            val matchesType = criteria.type == null || tx.type == criteria.type
            val matchesNature = criteria.launchNature == null || tx.launchNature == criteria.launchNature
            val matchesAccount = criteria.accountId == null ||
                tx.sourceAccountId == criteria.accountId ||
                tx.destinationAccountId == criteria.accountId
            val matchesCategory = criteria.categoryId == null || tx.categoryId == criteria.categoryId
            val matchesTag = criteria.tag == null || item.tags.contains(criteria.tag)
            val matchesSettlement = when (criteria.settlementFilter) {
                SettlementFilter.ALL -> true
                SettlementFilter.SETTLED -> tx.isSettled
                SettlementFilter.PENDING -> !tx.isSettled
            }

            matchesStart && matchesEnd && matchesQuery && matchesType && matchesNature &&
                matchesAccount && matchesCategory && matchesTag && matchesSettlement
        }
    }

    fun previousMonth() {
        selectedYearMonth.value = selectedYearMonth.value.minusMonths(1)
    }

    fun nextMonth() {
        selectedYearMonth.value = selectedYearMonth.value.plusMonths(1)
    }

    fun goToCurrentMonth() {
        selectedYearMonth.value = BrazilianFormatters.currentYearMonth()
    }

    fun updateReportFilter(transform: (ReportFilterState) -> ReportFilterState) {
        reportFilter.value = transform(reportFilter.value)
    }

    fun clearReportFilters() {
        reportFilter.value = ReportFilterState(range = ReportRange.HALF_YEAR)
    }

    fun updateFilter(transform: (TransactionFilterState) -> TransactionFilterState) {
        filterState.value = transform(filterState.value)
    }

    fun clearFilters() {
        filterState.value = TransactionFilterState(onlySelectedMonth = filterState.value.onlySelectedMonth)
    }

    fun showMessage(msg: String) {
        snackbarMessage.value = msg
    }

    fun clearSnackbar() {
        snackbarMessage.value = null
    }

    // --- Cloud Sync Actions ---

    fun joinByInviteCode(code: String) {
        viewModelScope.launch {
            val result = repository.joinLedgerByInviteCode(code)
            snackbarMessage.value = result.fold(
                onSuccess = { it },
                onFailure = { it.localizedMessage ?: "Não foi possível conectar com este código." }
            )
        }
    }

    fun regenerateInviteCode() {
        viewModelScope.launch {
            val result = repository.regenerateInviteCode()
            snackbarMessage.value = result.fold(
                onSuccess = { "Novo código gerado: $it" },
                onFailure = { it.localizedMessage ?: "Erro ao gerar novo código." }
            )
        }
    }

    fun leaveSharedLedger() {
        viewModelScope.launch {
            val result = repository.leaveSharedLedger()
            snackbarMessage.value = result.fold(
                onSuccess = { it },
                onFailure = { it.localizedMessage ?: "Não foi possível sair do espaço compartilhado." }
            )
        }
    }

    // --- Notification Review Queue Actions ---

    fun approveNotification(
        item: CapturedNotificationEntity,
        overrideAccountId: Long? = null,
        overrideCategoryId: Long? = null
    ) {
        viewModelScope.launch {
            repository.approveCapturedNotification(item, overrideAccountId, overrideCategoryId)
            snackbarMessage.value = "Lançamento '${item.parsedDescription}' confirmado em R$!"
        }
    }

    fun approveAllNotifications() {
        viewModelScope.launch {
            val count = repository.approveAllPendingNotifications()
            snackbarMessage.value = if (count > 0) "$count notificação(ões) confirmadas no extrato!" else "Nenhuma notificação pendente."
        }
    }

    fun dismissAllNotifications() {
        viewModelScope.launch {
            val count = repository.dismissAllPendingNotifications()
            snackbarMessage.value = if (count > 0) "$count notificação(ões) ignoradas." else "Nenhuma notificação pendente."
        }
    }

    fun markNotificationApproved(notificationId: Long) {
        viewModelScope.launch {
            repository.markCapturedNotificationApproved(notificationId)
        }
    }

    fun dismissNotification(notificationId: Long) {
        viewModelScope.launch {
            repository.dismissCapturedNotification(notificationId)
            snackbarMessage.value = "Notificação ignorada."
        }
    }

    fun restoreNotification(notificationId: Long) {
        viewModelScope.launch {
            repository.restoreCapturedNotification(notificationId)
            snackbarMessage.value = "Notificação restaurada para a fila de revisão."
        }
    }

    fun learnMerchantRule(description: String, categoryId: Long?, accountId: Long?) {
        viewModelScope.launch {
            repository.learnMerchantRule(description, categoryId, accountId)
        }
    }

    fun deleteMerchantRule(rule: MerchantRuleEntity) {
        viewModelScope.launch {
            repository.deleteMerchantRule(rule)
            snackbarMessage.value = "Regra '${rule.displayPattern}' removida."
        }
    }

    fun simulateNotification(sourceKey: String, title: String, body: String) {
        viewModelScope.launch {
            val ok = repository.simulateBankNotification(sourceKey, title, body)
            snackbarMessage.value = if (ok) {
                "Notificação de teste enviada para a fila de revisão!"
            } else {
                "O texto simulado não continha um valor em R$ reconhecível."
            }
        }
    }

    // --- Core Financial CRUD ---

    fun saveAccount(account: AccountEntity) {
        viewModelScope.launch {
            repository.saveAccount(account)
            snackbarMessage.value = if (account.id == 0L) "Conta criada com sucesso." else "Conta atualizada."
        }
    }

    fun deleteAccount(account: AccountEntity) {
        viewModelScope.launch {
            repository.deleteAccount(account)
            snackbarMessage.value = "Conta removida."
        }
    }

    fun saveCategory(category: CategoryEntity, onSaved: ((Long) -> Unit)? = null) {
        viewModelScope.launch {
            val id = repository.saveCategory(category)
            snackbarMessage.value = if (category.id == 0L) "Categoria '${category.name}' criada." else "Categoria atualizada."
            onSaved?.invoke(id)
        }
    }

    fun deleteCategory(category: CategoryEntity) {
        viewModelScope.launch {
            repository.deleteCategory(category)
            snackbarMessage.value = "Categoria removida."
        }
    }

    fun saveSubcategory(subcategory: SubcategoryEntity, onSaved: ((Long) -> Unit)? = null) {
        viewModelScope.launch {
            val id = repository.saveSubcategory(subcategory)
            snackbarMessage.value = if (subcategory.id == 0L) "Subcategoria '${subcategory.name}' criada." else "Subcategoria atualizada."
            onSaved?.invoke(id)
        }
    }

    fun deleteSubcategory(subcategory: SubcategoryEntity) {
        viewModelScope.launch {
            repository.deleteSubcategory(subcategory)
            snackbarMessage.value = "Subcategoria removida."
        }
    }

    fun saveBudget(budget: BudgetEntity) {
        viewModelScope.launch {
            repository.saveBudget(budget)
            snackbarMessage.value = if (budget.id == 0L) "Orçamento criado." else "Orçamento atualizado."
        }
    }

    fun deleteBudget(budget: BudgetEntity) {
        viewModelScope.launch {
            repository.deleteBudget(budget)
            snackbarMessage.value = "Orçamento removido."
        }
    }

    fun saveTransaction(
        transaction: TransactionEntity,
        startInstallment: Int = 1,
        installmentCount: Int = 1,
        amountIsTotal: Boolean = false,
        fixedFrequency: RecurrenceFrequency = RecurrenceFrequency.MONTHLY,
        editScope: SeriesEditScope = SeriesEditScope.ONLY_THIS
    ) {
        viewModelScope.launch {
            repository.saveTransaction(
                transaction = transaction,
                startInstallment = startInstallment,
                installmentCount = installmentCount,
                amountIsTotal = amountIsTotal,
                fixedFrequency = fixedFrequency,
                editScope = editScope
            )
            val createdCount = (installmentCount - startInstallment.coerceIn(1, installmentCount.coerceAtLeast(1)) + 1).coerceAtLeast(1)
            snackbarMessage.value = when {
                transaction.id != 0L && transaction.launchNature == LaunchNature.INSTALLMENT && installmentCount > 1 &&
                    (amountIsTotal || installmentCount != (transaction.installmentTotal ?: 1) || startInstallment != (transaction.installmentIndex ?: 1)) ->
                    "Série parcelada atualizada ($createdCount parcela(s) de $startInstallment/$installmentCount a $installmentCount/$installmentCount)."
                transaction.id != 0L && editScope == SeriesEditScope.ALL -> "Todos os registros da série foram atualizados."
                transaction.id != 0L && editScope == SeriesEditScope.THIS_AND_FOLLOWING -> "Atualizado neste mês e nos próximos."
                transaction.id != 0L -> "Transação atualizada."
                installmentCount > 1 && startInstallment > 1 -> "$createdCount parcelas registradas ($startInstallment/$installmentCount a $installmentCount/$installmentCount)."
                installmentCount > 1 -> "$installmentCount parcelas registradas em R$."
                transaction.launchNature == LaunchNature.FIXED -> "${transaction.type.labelPt} fixa registrada (projetada para os próximos meses)."
                else -> "${transaction.type.labelPt} registrada em R$."
            }
        }
    }

    fun restoreTransaction(transaction: TransactionEntity) {
        viewModelScope.launch {
            repository.restoreTransaction(transaction)
            snackbarMessage.value = "Lançamento restaurado."
        }
    }

    fun payCreditCardInvoice(
        cardAccount: AccountEntity,
        sourceAccountId: Long,
        invoiceYearMonth: YearMonth,
        paidEpochDay: Long,
        invoiceTransactionIds: List<Long>,
        paidAmountCents: Long,
        virtualInvoiceTransactions: List<TransactionEntity> = emptyList()
    ) {
        viewModelScope.launch {
            repository.payCreditCardInvoice(
                cardAccount = cardAccount,
                sourceAccountId = sourceAccountId,
                invoiceYearMonth = invoiceYearMonth,
                paidEpochDay = paidEpochDay,
                invoiceTransactionIds = invoiceTransactionIds,
                paidAmountCents = paidAmountCents,
                virtualInvoiceTransactions = virtualInvoiceTransactions
            )
            snackbarMessage.value = "Fatura ${cardAccount.name} paga com sucesso!"
        }
    }

    fun toggleTransactionSettled(transaction: TransactionEntity) {
        viewModelScope.launch {
            repository.toggleTransactionSettled(transaction)
            snackbarMessage.value = if (!transaction.isSettled) {
                "Lançamento marcado como efetivado."
            } else {
                "Lançamento marcado como pendente."
            }
        }
    }

    fun deleteTransaction(transaction: TransactionEntity, showSnackbar: Boolean = true) {
        deleteTransactionWithScope(transaction, SeriesEditScope.ONLY_THIS, showSnackbar)
    }

    fun deleteTransactionWithScope(
        transaction: TransactionEntity,
        scope: SeriesEditScope,
        showSnackbar: Boolean = true
    ) {
        viewModelScope.launch {
            repository.deleteTransactionWithScope(transaction, scope)
            if (showSnackbar) {
                snackbarMessage.value = when (scope) {
                    SeriesEditScope.ONLY_THIS -> "Transação excluída neste mês."
                    SeriesEditScope.THIS_AND_FOLLOWING -> "Série encerrada a partir deste mês."
                    SeriesEditScope.ALL -> "Todos os registros da série foram excluídos."
                }
            }
        }
    }

    fun savePiggyBank(piggyBank: PiggyBankEntity) {
        viewModelScope.launch {
            repository.savePiggyBank(piggyBank)
            snackbarMessage.value = if (piggyBank.id == 0L) "Cofrinho criado." else "Cofrinho atualizado."
        }
    }

    fun deletePiggyBank(piggyBank: PiggyBankEntity) {
        viewModelScope.launch {
            repository.deletePiggyBank(piggyBank)
            snackbarMessage.value = "Cofrinho removido."
        }
    }

    fun adjustPiggyBank(piggyBank: PiggyBankEntity, deltaCents: Long, note: String) {
        viewModelScope.launch {
            repository.adjustPiggyBankAmount(piggyBank, deltaCents, note)
            snackbarMessage.value = if (deltaCents > 0) {
                "Aporte de ${BrazilianFormatters.formatBrl(deltaCents)} registrado!"
            } else {
                "Resgate de ${BrazilianFormatters.formatBrl(-deltaCents)} registrado."
            }
        }
    }

    fun saveBill(bill: BillEntity) {
        viewModelScope.launch {
            repository.saveBill(bill)
            snackbarMessage.value = if (bill.id == 0L) "Conta a pagar cadastrada." else "Conta a pagar atualizada."
        }
    }

    fun deleteBill(bill: BillEntity) {
        viewModelScope.launch {
            repository.deleteBill(bill)
            snackbarMessage.value = "Conta a pagar removida."
        }
    }

    fun payBill(bill: BillEntity, amountCents: Long, accountId: Long, epochDay: Long) {
        viewModelScope.launch {
            repository.payBill(bill, amountCents, accountId, epochDay)
            snackbarMessage.value = "Pagamento de ${bill.name} lançado no extrato!"
        }
    }

    fun saveRecurrence(recurrence: RecurrenceEntity) {
        viewModelScope.launch {
            repository.saveRecurrence(recurrence)
            snackbarMessage.value = if (recurrence.id == 0L) "Recorrência criada." else "Recorrência atualizada."
        }
    }

    fun deleteRecurrence(recurrence: RecurrenceEntity) {
        viewModelScope.launch {
            repository.deleteRecurrence(recurrence)
            snackbarMessage.value = "Recorrência removida."
        }
    }

    fun toggleRecurrenceActive(recurrence: RecurrenceEntity) {
        viewModelScope.launch {
            repository.saveRecurrence(recurrence.copy(active = !recurrence.active))
            snackbarMessage.value = if (!recurrence.active) "Recorrência ativada." else "Recorrência pausada."
        }
    }

    fun triggerRecurrenceNow(recurrence: RecurrenceEntity) {
        viewModelScope.launch {
            repository.triggerRecurrenceNow(recurrence)
            snackbarMessage.value = "Transação '${recurrence.title}' lançada agora!"
        }
    }

    fun saveTag(tag: TagEntity) {
        viewModelScope.launch {
            repository.saveTag(tag)
            snackbarMessage.value = "Tag #${tag.name.trim().removePrefix("#").lowercase()} salva."
        }
    }

    fun deleteTag(tag: TagEntity) {
        viewModelScope.launch {
            repository.deleteTag(tag)
            snackbarMessage.value = "Tag removida."
        }
    }

    suspend fun exportBackupJson(): String = repository.exportBackupJson()

    fun restoreBackupJson(rawJson: String) {
        viewModelScope.launch {
            val result = repository.restoreBackupJson(rawJson)
            snackbarMessage.value = result.fold(
                onSuccess = { count -> "Backup restaurado com sucesso ($count lançamentos)!" },
                onFailure = { err -> "Erro ao restaurar backup: ${err.localizedMessage ?: "JSON inválido"}" }
            )
        }
    }

    fun previewStatementImport(content: String, targetAccountId: Long) {
        if (_isAnalyzingStatement.value || _statementImportProgress.value != null) return
        viewModelScope.launch(Dispatchers.IO) {
            _isAnalyzingStatement.value = true
            try {
                val result = repository.prepareStatementImportPreview(content, targetAccountId)
                result.fold(
                    onSuccess = { preview ->
                        _statementImportPreview.value = preview
                    },
                    onFailure = { err ->
                        snackbarMessage.value = "Erro ao ler arquivo: ${err.localizedMessage ?: "formato inválido"}"
                    }
                )
            } finally {
                _isAnalyzingStatement.value = false
            }
        }
    }

    fun dismissStatementImportPreview() {
        _statementImportPreview.value = null
    }

    fun confirmStatementImport(selectedIndices: Set<Int>) {
        val preview = _statementImportPreview.value ?: return
        if (_statementImportProgress.value != null) return
        val selectedRows = preview.items
            .filter { !it.isDuplicate && it.index in selectedIndices }
            .map { it.row }
        _statementImportPreview.value = null
        if (selectedRows.isEmpty()) {
            snackbarMessage.value = "Nenhum lançamento novo selecionado para importação."
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            _statementImportProgress.value = StatementImportProgress(
                processed = 0,
                total = selectedRows.size,
                currentDescription = selectedRows.first().description
            )
            try {
                val result = repository.executeStatementImport(
                    targetAccountId = preview.targetAccountId,
                    selectedRows = selectedRows,
                    onProgress = { processed, total, desc ->
                        _statementImportProgress.value = StatementImportProgress(
                            processed = processed,
                            total = total,
                            currentDescription = desc
                        )
                    }
                )
                snackbarMessage.value = result.fold(
                    onSuccess = { count ->
                        val skipped = preview.duplicateCount + (selectedRows.size - count)
                        if (count > 0 && skipped > 0) {
                            "$count lançamento(s) importado(s) • $skipped duplicado(s) ignorado(s)."
                        } else if (count > 0) {
                            "$count lançamento(s) importado(s) com sucesso!"
                        } else {
                            "Todos os lançamentos do arquivo já existiam no extrato."
                        }
                    },
                    onFailure = { err -> "Erro na importação: ${err.localizedMessage ?: "arquivo inválido"}" }
                )
            } finally {
                _statementImportProgress.value = null
            }
        }
    }

    fun importStatementFile(content: String, targetAccountId: Long) {
        previewStatementImport(content, targetAccountId)
    }

    fun scanDuplicateTransactions() {
        viewModelScope.launch(Dispatchers.IO) {
            val groups = repository.findDuplicateTransactions()
            if (groups.isEmpty()) {
                snackbarMessage.value = "Nenhum lançamento duplicado encontrado!"
            } else {
                _duplicateGroups.value = groups
            }
        }
    }

    fun dismissDuplicateCleanup() {
        _duplicateGroups.value = null
    }

    fun confirmRemoveDuplicates(idsToDelete: List<Long>) {
        _duplicateGroups.value = null
        if (idsToDelete.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            val deleted = repository.removeDuplicateTransactions(idsToDelete)
            snackbarMessage.value = if (deleted > 0) {
                "$deleted lançamento(s) duplicado(s) removido(s) com sucesso!"
            } else {
                "Nenhum lançamento duplicado removido."
            }
        }
    }

    companion object {
        const val OFFLINE_USER_ID = "offline_local"

        fun sortNewestFirst(items: List<TransactionDisplay>): List<TransactionDisplay> {
            return items.sortedWith(
                compareByDescending<TransactionDisplay> {
                    if (it.isCreditCard) it.transaction.dueEpochDay else it.transaction.epochDay
                }
                    .thenByDescending { it.transaction.epochDay }
                    .thenByDescending { it.transaction.createdAtMillis }
                    .thenByDescending { it.transaction.id }
            )
        }

        fun partitionVariableAndRecurring(
            items: List<TransactionDisplay>
        ): Pair<List<TransactionDisplay>, List<TransactionDisplay>> {
            val sorted = sortNewestFirst(items)
            val variable = sorted.filter { it.transaction.launchNature == LaunchNature.VARIABLE }
            val fixedAndInstallment = sorted.filter { it.transaction.launchNature != LaunchNature.VARIABLE }
            return variable to fixedAndInstallment
        }

        fun computeAccountsWithBalance(
            accounts: List<AccountEntity>,
            transactions: List<TransactionEntity>,
            monthStart: Long,
            monthEnd: Long
        ): List<AccountWithBalance> {
            return accounts.map { acc ->
                var balance = acc.initialBalanceCents
                var mIncome = 0L
                var mExpense = 0L
                var invoiceThisMonth = 0L
                var openCardDebt = 0L

                for (tx in transactions) {
                    val effectiveDate = if (acc.type == AccountType.CREDIT_CARD) tx.dueEpochDay else tx.epochDay
                    val inMonth = effectiveDate in monthStart..monthEnd
                    val upToMonthEnd = effectiveDate <= monthEnd
                    when (tx.type) {
                        TransactionType.INCOME -> {
                            if (tx.sourceAccountId == acc.id) {
                                // Saldo disponível em conta/carteira só considera lançamentos efetivados
                                if (upToMonthEnd && tx.isSettled) balance += tx.amountCents
                                if (inMonth) mIncome += tx.amountCents
                            }
                        }
                        TransactionType.EXPENSE -> {
                            if (tx.sourceAccountId == acc.id) {
                                if (upToMonthEnd && tx.isSettled) balance -= tx.amountCents
                                if (inMonth) {
                                    mExpense += tx.amountCents
                                    if (acc.type == AccountType.CREDIT_CARD) {
                                        invoiceThisMonth += tx.amountCents
                                    }
                                }
                                if (acc.type == AccountType.CREDIT_CARD && !tx.isSettled && (!tx.isVirtualProjection || upToMonthEnd)) {
                                    openCardDebt += tx.amountCents
                                }
                            }
                        }
                        TransactionType.TRANSFER -> {
                            if (tx.epochDay <= monthEnd && tx.isSettled) {
                                if (tx.sourceAccountId == acc.id) {
                                    balance -= tx.amountCents
                                }
                                if (tx.destinationAccountId == acc.id) {
                                    balance += tx.amountCents
                                }
                            }
                        }
                    }
                }

                val usedCredit = if (acc.type == AccountType.CREDIT_CARD) {
                    max(openCardDebt, (-balance).coerceAtLeast(0L))
                } else 0L
                val availableCredit = if (acc.type == AccountType.CREDIT_CARD) {
                    (acc.creditLimitCents - usedCredit).coerceAtLeast(0L)
                } else 0L

                AccountWithBalance(
                    account = acc,
                    currentBalanceCents = balance,
                    monthIncomeCents = mIncome,
                    monthExpenseCents = mExpense,
                    currentInvoiceCents = invoiceThisMonth,
                    usedCreditCents = usedCredit,
                    availableCreditCents = availableCredit
                )
            }
        }
    }

    class Factory(
        private val repository: FireflyRepository,
        private val currentUserId: String
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return FireflyViewModel(repository, currentUserId) as T
        }
    }
}
