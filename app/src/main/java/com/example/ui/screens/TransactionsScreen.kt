package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.LaunchNature
import com.example.data.model.SeriesEditScope
import com.example.data.model.SettlementFilter
import com.example.data.model.TransactionDisplay
import com.example.data.model.TransactionEntity
import com.example.data.model.TransactionType
import com.example.ui.FireflyUiState
import com.example.ui.FireflyViewModel
import com.example.ui.TransactionFilterState
import com.example.ui.components.BrDateField
import com.example.ui.components.BrlAmountText
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.MonthSelectorBar
import com.example.ui.components.PendingNotificationsBanner
import com.example.ui.components.SeriesScopeSelectionDialog
import com.example.ui.components.SwipeableTransactionRow
import com.example.ui.theme.LocalJuliusColors
import com.example.util.BrazilianFormatters

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TransactionsScreen(
    uiState: FireflyUiState,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onGoToCurrentMonth: () -> Unit,
    onUpdateFilter: ((TransactionFilterState) -> TransactionFilterState) -> Unit,
    onClearFilters: () -> Unit,
    onEditTransaction: (TransactionDisplay) -> Unit,
    onToggleSettled: (TransactionEntity) -> Unit,
    onSwipeDeleteTransaction: (TransactionEntity, SeriesEditScope) -> Unit,
    onNewTransaction: (TransactionType) -> Unit,
    onOpenPdfExport: () -> Unit,
    onExportCsv: () -> Unit,
    onOpenNotifications: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalJuliusColors.current
    val filter = uiState.filter
    val items = uiState.filteredTransactions
    val filteredIncome = remember(items) {
        items.filter { it.transaction.type == TransactionType.INCOME }.sumOf { it.transaction.amountCents }
    }
    val filteredExpense = remember(items) {
        items.filter { it.transaction.type == TransactionType.EXPENSE }.sumOf { it.transaction.amountCents }
    }

    var showFiltersSheet by remember { mutableStateOf(false) }
    var pendingSeriesDeleteTx by remember { mutableStateOf<TransactionEntity?>(null) }

    val advancedFilterCount = remember(filter) {
        listOfNotNull(
            filter.accountId,
            filter.categoryId,
            filter.tag,
            filter.settlementFilter.takeIf { it != SettlementFilter.ALL },
            if (!filter.onlySelectedMonth) true else null
        ).size
    }

    val hasActiveFilters = filter.query.isNotBlank() ||
        filter.type != null ||
        filter.launchNature != null ||
        advancedFilterCount > 0

    // Lançamentos avulsos/variáveis primeiro (mais recentes -> mais antigos), seguidos por Fixas e Parceladas
    val (variableItems, fixedInstallmentItems) = remember(items) {
        FireflyViewModel.partitionVariableAndRecurring(items)
    }
    val variableGroupedByDay = remember(variableItems) {
        variableItems.groupBy { txDisp ->
            if (txDisp.isCreditCard) txDisp.transaction.dueEpochDay else txDisp.transaction.epochDay
        }.entries.sortedByDescending { it.key }
    }
    val fixedInstallmentGroupedByDay = remember(fixedInstallmentItems) {
        fixedInstallmentItems.groupBy { txDisp ->
            if (txDisp.isCreditCard) txDisp.transaction.dueEpochDay else txDisp.transaction.epochDay
        }.entries.sortedByDescending { it.key }
    }

    val todayEpochDay = remember { BrazilianFormatters.currentEpochDay() }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("transactions_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Extrato",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${items.size} lançamento(s) • Deslize para efetivar ou excluir",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onExportCsv,
                        modifier = Modifier.testTag("transactions_export_csv_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.TableChart,
                            contentDescription = "Exportar CSV",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    FilledTonalButton(
                        onClick = onOpenPdfExport,
                        modifier = Modifier.testTag("transactions_export_pdf_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PictureAsPdf,
                            contentDescription = "Exportar PDF",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("PDF")
                    }
                }
            }
        }

        if (uiState.pendingNotifications.isNotEmpty()) {
            item {
                PendingNotificationsBanner(
                    pendingCount = uiState.pendingNotifications.size,
                    onReviewClick = onOpenNotifications
                )
            }
        }

        if (filter.onlySelectedMonth) {
            item {
                MonthSelectorBar(
                    yearMonth = uiState.selectedYearMonth,
                    onPrevious = onPreviousMonth,
                    onNext = onNextMonth,
                    onGoToCurrentMonth = onGoToCurrentMonth
                )
            }
        }

        // Search input
        item {
            OutlinedTextField(
                value = filter.query,
                onValueChange = { q -> onUpdateFilter { it.copy(query = q) } },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("transactions_search_input"),
                placeholder = { Text("Buscar descrição, conta, categoria ou #tag") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                },
                trailingIcon = {
                    if (filter.query.isNotEmpty()) {
                        IconButton(onClick = { onUpdateFilter { it.copy(query = "") } }) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Limpar busca",
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp)
            )
        }

        // Single Clean Row: Advanced Filters trigger + Transaction Type chips
        item {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                item {
                    FilterChip(
                        selected = advancedFilterCount > 0,
                        onClick = { showFiltersSheet = true },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.FilterList,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        label = {
                            Text(if (advancedFilterCount > 0) "Filtros ($advancedFilterCount)" else "Filtros")
                        },
                        modifier = Modifier.testTag("open_transactions_filters_sheet")
                    )
                }
                item {
                    FilterChip(
                        selected = filter.type == null && filter.launchNature == null,
                        onClick = { onUpdateFilter { it.copy(type = null, launchNature = null) } },
                        label = { Text("Todas") },
                        modifier = Modifier.testTag("filter_type_all")
                    )
                }
                item {
                    FilterChip(
                        selected = filter.launchNature == LaunchNature.FIXED,
                        onClick = {
                            onUpdateFilter { cur ->
                                cur.copy(
                                    launchNature = if (cur.launchNature == LaunchNature.FIXED) null else LaunchNature.FIXED
                                )
                            }
                        },
                        label = { Text("Fixas") },
                        modifier = Modifier.testTag("filter_nature_fixed")
                    )
                }
                item {
                    FilterChip(
                        selected = filter.launchNature == LaunchNature.INSTALLMENT,
                        onClick = {
                            onUpdateFilter { cur ->
                                cur.copy(
                                    launchNature = if (cur.launchNature == LaunchNature.INSTALLMENT) null else LaunchNature.INSTALLMENT
                                )
                            }
                        },
                        label = { Text("Parceladas") },
                        modifier = Modifier.testTag("filter_nature_installment")
                    )
                }
                items(TransactionType.entries) { type ->
                    FilterChip(
                        selected = filter.type == type,
                        onClick = {
                            onUpdateFilter { cur -> cur.copy(type = if (cur.type == type) null else type) }
                        },
                        label = { Text(type.labelPt) },
                        modifier = Modifier.testTag("filter_type_${type.name.lowercase()}")
                    )
                }
            }
        }

        // Active filter pills summary (only visible when extra filters are applied)
        if (advancedFilterCount > 0) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    LazyRow(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (!filter.onlySelectedMonth) {
                            item {
                                val startLbl = filter.startEpochDay?.let { BrazilianFormatters.formatDateShortBr(it) } ?: "Início"
                                val endLbl = filter.endEpochDay?.let { BrazilianFormatters.formatDateShortBr(it) } ?: "Hoje"
                                FilterChip(
                                    selected = true,
                                    onClick = { onUpdateFilter { it.copy(onlySelectedMonth = true, startEpochDay = null, endEpochDay = null) } },
                                    label = { Text("$startLbl – $endLbl ×") }
                                )
                            }
                        }
                        if (filter.settlementFilter != SettlementFilter.ALL) {
                            item {
                                FilterChip(
                                    selected = true,
                                    onClick = { onUpdateFilter { it.copy(settlementFilter = SettlementFilter.ALL) } },
                                    label = { Text("${filter.settlementFilter.labelPt} ×") }
                                )
                            }
                        }
                        filter.accountId?.let { aid ->
                            item {
                                val name = uiState.rawAccounts.find { it.id == aid }?.name ?: "Conta"
                                FilterChip(
                                    selected = true,
                                    onClick = { onUpdateFilter { it.copy(accountId = null) } },
                                    label = { Text("$name ×") }
                                )
                            }
                        }
                        filter.categoryId?.let { cid ->
                            item {
                                val name = uiState.categories.find { it.id == cid }?.name ?: "Categoria"
                                FilterChip(
                                    selected = true,
                                    onClick = { onUpdateFilter { it.copy(categoryId = null) } },
                                    label = { Text("$name ×") }
                                )
                            }
                        }
                        filter.tag?.let { t ->
                            item {
                                FilterChip(
                                    selected = true,
                                    onClick = { onUpdateFilter { it.copy(tag = null) } },
                                    label = { Text("#$t ×") }
                                )
                            }
                        }
                    }
                    TextButton(onClick = onClearFilters) {
                        Text("Limpar")
                    }
                }
            }
        }

        // Filtered summary card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "Receitas",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        BrlAmountText(
                            cents = filteredIncome,
                            color = colors.income,
                            style = MaterialTheme.typography.titleSmall
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "Saldo",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        val bal = filteredIncome - filteredExpense
                        BrlAmountText(
                            cents = bal,
                            showPlusSign = true,
                            color = if (bal >= 0L) colors.income else colors.expense,
                            style = MaterialTheme.typography.titleSmall
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "Despesas",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        BrlAmountText(
                            cents = filteredExpense,
                            color = colors.expense,
                            style = MaterialTheme.typography.titleSmall
                        )
                    }
                }
            }
        }

        if (items.isEmpty()) {
            item {
                Spacer(modifier = Modifier.height(4.dp))
                EmptyStateCard(
                    title = if (hasActiveFilters) "Nenhum resultado encontrado" else "Sem movimentações aqui",
                    description = if (hasActiveFilters) {
                        "Tente limpar os filtros ou ajustar as datas selecionadas."
                    } else {
                        "Registre despesas, receitas ou transferências entre suas contas em Reais (R$)."
                    },
                    actionLabel = if (hasActiveFilters) "Limpar filtros" else "Nova transação",
                    onAction = {
                        if (hasActiveFilters) onClearFilters() else onNewTransaction(TransactionType.EXPENSE)
                    }
                )
            }
        } else {
            variableGroupedByDay.forEach { (epochDay, dayTxs) ->
                val dayNet = dayTxs.sumOf {
                    when (it.transaction.type) {
                        TransactionType.INCOME -> it.transaction.amountCents
                        TransactionType.EXPENSE -> -it.transaction.amountCents
                        TransactionType.TRANSFER -> 0L
                    }
                }
                item(key = "var_day_header_$epochDay") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp, bottom = 2.dp, start = 4.dp, end = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = BrazilianFormatters.formatRelativeDayHeaderBr(epochDay, todayEpochDay),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (dayNet != 0L) {
                            BrlAmountText(
                                cents = dayNet,
                                showPlusSign = true,
                                color = if (dayNet > 0L) colors.income else colors.expense,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                items(dayTxs, key = { "var_tx_${it.transaction.id}" }) { txDisplay ->
                    val tx = txDisplay.transaction
                    val isSeriesTx = (tx.launchNature == LaunchNature.FIXED && tx.recurrenceId != null) ||
                        (tx.launchNature == LaunchNature.INSTALLMENT && (tx.installmentTotal ?: 1) > 1)
                    SwipeableTransactionRow(
                        item = txDisplay,
                        onClick = { onEditTransaction(txDisplay) },
                        onToggleSettled = { onToggleSettled(tx) },
                        onSwipeDelete = {
                            if (isSeriesTx) {
                                pendingSeriesDeleteTx = tx
                                false
                            } else {
                                onSwipeDeleteTransaction(tx, SeriesEditScope.ONLY_THIS)
                                true
                            }
                        }
                    )
                }
            }

            if (fixedInstallmentItems.isNotEmpty()) {
                item(key = "tx_fixed_installment_section_header") {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp, bottom = 2.dp),
                        shape = RoundedCornerShape(14.dp),
                        color = colors.champagne.copy(alpha = 0.10f),
                        border = BorderStroke(1.dp, colors.champagne.copy(alpha = 0.28f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Fixas e Parceladas",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.champagne
                            )
                            Text(
                                text = "${fixedInstallmentItems.size} lançamento(s)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                fixedInstallmentGroupedByDay.forEach { (epochDay, dayTxs) ->
                    val dayNet = dayTxs.sumOf {
                        when (it.transaction.type) {
                            TransactionType.INCOME -> it.transaction.amountCents
                            TransactionType.EXPENSE -> -it.transaction.amountCents
                            TransactionType.TRANSFER -> 0L
                        }
                    }
                    item(key = "rec_day_header_$epochDay") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp, bottom = 2.dp, start = 4.dp, end = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = BrazilianFormatters.formatRelativeDayHeaderBr(epochDay, todayEpochDay),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (dayNet != 0L) {
                                BrlAmountText(
                                    cents = dayNet,
                                    showPlusSign = true,
                                    color = if (dayNet > 0L) colors.income else colors.expense,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    items(dayTxs, key = { "rec_tx_${it.transaction.id}" }) { txDisplay ->
                        val tx = txDisplay.transaction
                        val isSeriesTx = (tx.launchNature == LaunchNature.FIXED && tx.recurrenceId != null) ||
                            (tx.launchNature == LaunchNature.INSTALLMENT && (tx.installmentTotal ?: 1) > 1)
                        SwipeableTransactionRow(
                            item = txDisplay,
                            onClick = { onEditTransaction(txDisplay) },
                            onToggleSettled = { onToggleSettled(tx) },
                            onSwipeDelete = {
                                if (isSeriesTx) {
                                    pendingSeriesDeleteTx = tx
                                    false
                                } else {
                                    onSwipeDeleteTransaction(tx, SeriesEditScope.ONLY_THIS)
                                    true
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    pendingSeriesDeleteTx?.let { targetTx ->
        val kindLabel = if (targetTx.launchNature == LaunchNature.FIXED) "fixo" else "parcelado"
        SeriesScopeSelectionDialog(
            title = "Excluir lançamento $kindLabel",
            description = "Escolha o escopo da exclusão para '${targetTx.description}' (${BrazilianFormatters.formatBrl(targetTx.amountCents)}):",
            isDestructive = true,
            onSelectScope = { scope ->
                pendingSeriesDeleteTx = null
                onSwipeDeleteTransaction(targetTx, scope)
            },
            onDismiss = { pendingSeriesDeleteTx = null }
        )
    }

    if (showFiltersSheet) {
        TransactionsFilterBottomSheet(
            filter = filter,
            uiState = uiState,
            onUpdateFilter = onUpdateFilter,
            onClearAll = {
                onClearFilters()
                onUpdateFilter { it.copy(onlySelectedMonth = true, startEpochDay = null, endEpochDay = null) }
            },
            onDismiss = { showFiltersSheet = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun TransactionsFilterBottomSheet(
    filter: TransactionFilterState,
    uiState: FireflyUiState,
    onUpdateFilter: ((TransactionFilterState) -> TransactionFilterState) -> Unit,
    onClearAll: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var startDateText by remember(filter.startEpochDay) {
        mutableStateOf(filter.startEpochDay?.let { BrazilianFormatters.formatDateBr(it) } ?: "")
    }
    var endDateText by remember(filter.endEpochDay) {
        mutableStateOf(filter.endEpochDay?.let { BrazilianFormatters.formatDateBr(it) } ?: "")
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Filtros do Extrato", style = MaterialTheme.typography.headlineSmall)
                TextButton(onClick = onClearAll) {
                    Text("Limpar tudo")
                }
            }

            // Período
            Text("Período", style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = filter.onlySelectedMonth,
                    onClick = { onUpdateFilter { it.copy(onlySelectedMonth = true, startEpochDay = null, endEpochDay = null) } },
                    label = { Text("Por mês") }
                )
                FilterChip(
                    selected = !filter.onlySelectedMonth,
                    onClick = { onUpdateFilter { it.copy(onlySelectedMonth = false) } },
                    label = { Text("Período personalizado") }
                )
            }
            if (!filter.onlySelectedMonth) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    BrDateField(
                        value = startDateText,
                        onValueChange = { input ->
                            startDateText = input
                            val parsed = if (input.isBlank()) null else BrazilianFormatters.parseDateBrToEpochDay(input)
                            if (input.isBlank() || parsed != null) {
                                onUpdateFilter { it.copy(startEpochDay = parsed) }
                            }
                        },
                        label = "De",
                        allowEmpty = true,
                        modifier = Modifier.weight(1f)
                    )
                    BrDateField(
                        value = endDateText,
                        onValueChange = { input ->
                            endDateText = input
                            val parsed = if (input.isBlank()) null else BrazilianFormatters.parseDateBrToEpochDay(input)
                            if (input.isBlank() || parsed != null) {
                                onUpdateFilter { it.copy(endEpochDay = parsed) }
                            }
                        },
                        label = "Até",
                        allowEmpty = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Status
            Text("Status", style = MaterialTheme.typography.titleSmall)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                SettlementFilter.entries.forEach { sf ->
                    FilterChip(
                        selected = filter.settlementFilter == sf,
                        onClick = { onUpdateFilter { it.copy(settlementFilter = sf) } },
                        label = { Text(sf.labelPt) }
                    )
                }
            }

            // Categorias (novo!)
            if (uiState.categories.isNotEmpty()) {
                Text("Categoria", style = MaterialTheme.typography.titleSmall)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    uiState.categories.forEach { cat ->
                        FilterChip(
                            selected = filter.categoryId == cat.id,
                            onClick = {
                                onUpdateFilter { cur ->
                                    cur.copy(categoryId = if (cur.categoryId == cat.id) null else cat.id)
                                }
                            },
                            label = { Text(cat.name) }
                        )
                    }
                }
            }

            // Contas
            if (uiState.rawAccounts.isNotEmpty()) {
                Text("Conta / Cartão", style = MaterialTheme.typography.titleSmall)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    uiState.rawAccounts.forEach { acc ->
                        FilterChip(
                            selected = filter.accountId == acc.id,
                            onClick = {
                                onUpdateFilter { cur ->
                                    cur.copy(accountId = if (cur.accountId == acc.id) null else acc.id)
                                }
                            },
                            label = { Text(acc.name) }
                        )
                    }
                }
            }

            // Tags
            if (uiState.tagSummaries.isNotEmpty()) {
                Text("Tags", style = MaterialTheme.typography.titleSmall)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    uiState.tagSummaries.forEach { ts ->
                        FilterChip(
                            selected = filter.tag == ts.tag.name,
                            onClick = {
                                onUpdateFilter { cur ->
                                    cur.copy(tag = if (cur.tag == ts.tag.name) null else ts.tag.name)
                                }
                            },
                            label = { Text("#${ts.tag.name}") }
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onClearAll,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Resetar")
                }
                Button(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Aplicar")
                }
            }
        }
    }
}
