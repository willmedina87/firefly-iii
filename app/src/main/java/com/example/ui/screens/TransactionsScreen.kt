package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.SettlementFilter
import com.example.data.model.TransactionDisplay
import com.example.data.model.TransactionEntity
import com.example.data.model.TransactionType
import com.example.ui.FireflyUiState
import com.example.ui.TransactionFilterState
import com.example.ui.components.BrDateField
import com.example.ui.components.BrlAmountText
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.MonthSelectorBar
import com.example.ui.components.PendingNotificationsBanner
import com.example.ui.components.TransactionRowItem
import com.example.ui.theme.ExpenseCoral
import com.example.ui.theme.IncomeGreen
import com.example.util.BrazilianFormatters

@Composable
fun TransactionsScreen(
    uiState: FireflyUiState,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onUpdateFilter: ((TransactionFilterState) -> TransactionFilterState) -> Unit,
    onClearFilters: () -> Unit,
    onEditTransaction: (TransactionDisplay) -> Unit,
    onToggleSettled: (TransactionEntity) -> Unit,
    onNewTransaction: (TransactionType) -> Unit,
    onOpenPdfExport: () -> Unit,
    onOpenNotifications: () -> Unit,
    modifier: Modifier = Modifier
) {
    val filter = uiState.filter
    val items = uiState.filteredTransactions
    val filteredIncome = items.filter { it.transaction.type == TransactionType.INCOME }
        .sumOf { it.transaction.amountCents }
    val filteredExpense = items.filter { it.transaction.type == TransactionType.EXPENSE }
        .sumOf { it.transaction.amountCents }

    var startDateText by remember(filter.startEpochDay) {
        mutableStateOf(filter.startEpochDay?.let { BrazilianFormatters.formatDateBr(it) } ?: "")
    }
    var endDateText by remember(filter.endEpochDay) {
        mutableStateOf(filter.endEpochDay?.let { BrazilianFormatters.formatDateBr(it) } ?: "")
    }

    val hasActiveFilters = filter.query.isNotBlank() ||
        filter.type != null ||
        filter.accountId != null ||
        filter.categoryId != null ||
        filter.tag != null ||
        filter.settlementFilter != SettlementFilter.ALL ||
        filter.startEpochDay != null ||
        filter.endEpochDay != null

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("transactions_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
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
                        text = "${items.size} lançamento(s) exibido(s)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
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

        // Period mode toggle
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = filter.onlySelectedMonth,
                    onClick = {
                        onUpdateFilter { it.copy(onlySelectedMonth = true, startEpochDay = null, endEpochDay = null) }
                    },
                    label = { Text("Por mês") },
                    modifier = Modifier.testTag("filter_period_month")
                )
                FilterChip(
                    selected = !filter.onlySelectedMonth,
                    onClick = {
                        onUpdateFilter { it.copy(onlySelectedMonth = false) }
                    },
                    label = { Text("Período personalizado") },
                    modifier = Modifier.testTag("toggle_all_period_chip")
                )
            }
        }

        if (filter.onlySelectedMonth) {
            item {
                MonthSelectorBar(
                    yearMonth = uiState.selectedYearMonth,
                    onPrevious = onPreviousMonth,
                    onNext = onNextMonth
                )
            }
        } else {
            item {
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
                        placeholder = "01/01/2027",
                        allowEmpty = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("transactions_start_date_input")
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
                        placeholder = "31/01/2027",
                        allowEmpty = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("transactions_end_date_input")
                    )
                }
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

        // Type Filter Chips
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = filter.type == null,
                        onClick = { onUpdateFilter { it.copy(type = null) } },
                        label = { Text("Todas") },
                        modifier = Modifier.testTag("filter_type_all")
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

        // Settlement Status Filter Chips (Todas / Efetivadas / Não efetivadas)
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(SettlementFilter.entries) { sf ->
                    FilterChip(
                        selected = filter.settlementFilter == sf,
                        onClick = { onUpdateFilter { it.copy(settlementFilter = sf) } },
                        label = { Text(sf.labelPt) },
                        modifier = Modifier.testTag("filter_settlement_${sf.name.lowercase()}")
                    )
                }
            }
        }

        // Account Filter Chips
        if (uiState.rawAccounts.isNotEmpty()) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(uiState.rawAccounts, key = { it.id }) { acc ->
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
        }

        // Tag chips row
        if (uiState.tagSummaries.isNotEmpty()) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(uiState.tagSummaries, key = { it.tag.id }) { ts ->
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
        }

        // Active filters bar
        if (hasActiveFilters) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        filter.categoryId?.let { cid ->
                            val cName = uiState.categories.find { it.id == cid }?.name ?: "Categoria"
                            FilterChip(
                                selected = true,
                                onClick = { onUpdateFilter { it.copy(categoryId = null) } },
                                label = { Text("$cName ×") }
                            )
                        }
                    }
                    TextButton(onClick = onClearFilters) {
                        Text("Limpar filtros")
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
                            color = IncomeGreen,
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
                            color = ExpenseCoral,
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
            items(items, key = { it.transaction.id }) { txDisplay ->
                TransactionRowItem(
                    item = txDisplay,
                    onClick = { onEditTransaction(txDisplay) },
                    onToggleSettled = { onToggleSettled(txDisplay.transaction) }
                )
            }
        }
    }
}
