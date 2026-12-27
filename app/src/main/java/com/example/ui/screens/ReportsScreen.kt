package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.DragHandle
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.data.local.ReportCardId
import com.example.data.model.CategorySpend
import com.example.data.model.MonthlyCashFlow
import com.example.data.model.PdfReportTemplate
import com.example.data.model.ReportRange
import com.example.data.model.ReportSummaryMetrics
import com.example.data.model.SettlementFilter
import com.example.ui.FireflyUiState
import com.example.ui.ReportFilterState
import com.example.ui.components.AccountBrandBadge
import com.example.ui.components.BrDateField
import com.example.ui.components.BrlAmountText
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.MonthSelectorBar
import com.example.ui.components.formatBrlRespectingPrivacy
import com.example.ui.theme.LocalHideAmounts
import com.example.ui.theme.LocalJuliusColors
import com.example.util.BrazilianFormatters
import kotlin.math.max
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportsScreen(
    uiState: FireflyUiState,
    cardOrder: List<ReportCardId> = ReportCardId.entries,
    onSaveCardOrder: (List<ReportCardId>) -> Unit = {},
    onResetCardOrder: () -> Unit = {},
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onGoToCurrentMonth: () -> Unit,
    onUpdateReportFilter: ((ReportFilterState) -> ReportFilterState) -> Unit,
    onClearReportFilters: () -> Unit,
    onOpenCategoryTransactions: (Long?) -> Unit,
    onOpenPdfExport: (PdfReportTemplate) -> Unit,
    onExportCsv: () -> Unit,
    onOpenAiAssistant: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colors = LocalJuliusColors.current
    val rf = uiState.reportFilter
    val totalIncome = uiState.reportIncomeMetrics.totalCents
    val totalExpense = uiState.reportExpenseMetrics.totalCents
    val netTotal = totalIncome - totalExpense
    val savingsRate = if (totalIncome > 0L) ((netTotal.toDouble() / totalIncome.toDouble()) * 100.0).toInt() else 0

    var showFilterSheet by remember { mutableStateOf(false) }
    var selectedBarIndex by remember(uiState.monthlyCashFlow) { mutableStateOf<Int?>(null) }
    var selectedCategoryId by remember(uiState.categorySpends) { mutableStateOf<Long?>(null) }

    val lazyListState = rememberLazyListState()
    val orderedCards = remember { mutableStateListOf<ReportCardId>().apply { addAll(cardOrder) } }
    var draggedCardId by remember { mutableStateOf<ReportCardId?>(null) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(cardOrder) {
        if (draggedCardId == null && orderedCards.toList() != cardOrder) {
            orderedCards.clear()
            orderedCards.addAll(cardOrder)
        }
    }

    val isCustomCardOrder = orderedCards.toList() != ReportCardId.entries

    val extraFilterCount = remember(rf) {
        listOfNotNull(
            rf.query.takeIf { it.isNotBlank() },
            rf.tag,
            rf.accountId,
            rf.categoryId,
            rf.settlementFilter.takeIf { it != SettlementFilter.ALL }
        ).size
    }

    val incomeDeltaPct = remember(rf.range, totalIncome, uiState.previousMonthIncomeCents) {
        if (rf.range == ReportRange.MONTH && uiState.previousMonthIncomeCents > 0L) {
            (((totalIncome - uiState.previousMonthIncomeCents).toDouble() / uiState.previousMonthIncomeCents.toDouble()) * 100.0).roundToInt()
        } else null
    }
    val expenseDeltaPct = remember(rf.range, totalExpense, uiState.previousMonthExpenseCents) {
        if (rf.range == ReportRange.MONTH && uiState.previousMonthExpenseCents > 0L) {
            (((totalExpense - uiState.previousMonthExpenseCents).toDouble() / uiState.previousMonthExpenseCents.toDouble()) * 100.0).roundToInt()
        } else null
    }

    LazyColumn(
        state = lazyListState,
        modifier = modifier
            .fillMaxSize()
            .testTag("reports_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Relatórios",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${uiState.reportTransactions.size} lançamento(s) • Real (R$)",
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
                        modifier = Modifier.testTag("reports_export_csv_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.TableChart,
                            contentDescription = "Exportar CSV",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    FilledTonalButton(
                        onClick = { onOpenPdfExport(PdfReportTemplate.EXPENSES) },
                        modifier = Modifier.testTag("reports_export_pdf_button")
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

        if (rf.range != ReportRange.CUSTOM) {
            item {
                MonthSelectorBar(
                    yearMonth = uiState.selectedYearMonth,
                    onPrevious = onPreviousMonth,
                    onNext = onNextMonth,
                    onGoToCurrentMonth = onGoToCurrentMonth
                )
            }
        }

        // Single Clean Row: Filters trigger + Period Range Chips
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = extraFilterCount > 0,
                        onClick = { showFilterSheet = true },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.FilterList,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        label = {
                            Text(if (extraFilterCount > 0) "Filtros ($extraFilterCount)" else "Filtros")
                        },
                        modifier = Modifier.testTag("open_reports_filters_sheet")
                    )
                }
                items(ReportRange.entries) { range ->
                    FilterChip(
                        selected = rf.range == range,
                        onClick = {
                            if (range == ReportRange.CUSTOM) {
                                val (s, e) = BrazilianFormatters.yearMonthBounds(uiState.selectedYearMonth)
                                onUpdateReportFilter {
                                    it.copy(
                                        range = ReportRange.CUSTOM,
                                        customStartEpochDay = it.customStartEpochDay ?: s,
                                        customEndEpochDay = it.customEndEpochDay ?: e
                                    )
                                }
                                showFilterSheet = true
                            } else {
                                onUpdateReportFilter { it.copy(range = range) }
                            }
                        },
                        label = { Text(range.labelPt) },
                        modifier = Modifier.testTag("report_range_${range.name.lowercase()}")
                    )
                }
            }
        }

        // Quick PDF template shortcuts, Reset Card Order & Clear Filters
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = false,
                        onClick = { onOpenPdfExport(PdfReportTemplate.EXPENSES) },
                        label = { Text("PDF Despesas") }
                    )
                    FilterChip(
                        selected = false,
                        onClick = { onOpenPdfExport(PdfReportTemplate.INCOMES) },
                        label = { Text("PDF Receitas") }
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isCustomCardOrder) {
                        TextButton(
                            onClick = {
                                orderedCards.clear()
                                orderedCards.addAll(ReportCardId.entries)
                                onResetCardOrder()
                            },
                            modifier = Modifier.testTag("report_reset_order_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.RestartAlt,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Ordem")
                        }
                    }
                    if (extraFilterCount > 0 || rf.range == ReportRange.CUSTOM) {
                        TextButton(
                            onClick = onClearReportFilters,
                            modifier = Modifier.testTag("report_clear_filters_button")
                        ) {
                            Text("Limpar")
                        }
                    }
                }
            }
        }

        // Card de destaque: Análise com IA (Local Offline, Minha IA ou API Direta)
        item(key = "reports_ai_banner") {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .clickable(onClick = onOpenAiAssistant)
                    .testTag("reports_open_ai_assistant"),
                shape = RoundedCornerShape(18.dp),
                color = colors.champagne.copy(alpha = 0.11f),
                border = BorderStroke(1.dp, colors.champagne.copy(alpha = 0.42f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(colors.champagne.copy(alpha = 0.20f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AutoAwesome,
                            contentDescription = null,
                            tint = colors.champagne,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Análise com IA",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Diagnóstico offline, prompt pronto para sua IA ou API direta (${rf.range.labelPt})",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = "Abrir",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.champagne
                    )
                }
            }
        }

        // Cards reordenáveis via arrastar e soltar pela alça (≡)
        itemsIndexed(orderedCards, key = { _, cardId -> cardId.name }) { _, cardId ->
            val isDragging = draggedCardId == cardId
            DraggableReportCardContainer(
                cardId = cardId,
                isDragging = isDragging,
                dragOffsetY = if (isDragging) dragOffsetY else 0f,
                accentBorderColor = colors.champagne,
                onDragStart = {
                    draggedCardId = cardId
                    dragOffsetY = 0f
                },
                onDragDelta = { deltaY ->
                    dragOffsetY += deltaY
                    val currentIdx = orderedCards.indexOf(cardId)
                    if (currentIdx >= 0) {
                        val visibleItems = lazyListState.layoutInfo.visibleItemsInfo
                        val currentInfo = visibleItems.firstOrNull { it.key == cardId.name }
                        if (currentInfo != null) {
                            val draggedCenterY = currentInfo.offset + dragOffsetY + (currentInfo.size / 2f)
                            if (dragOffsetY > 0f && currentIdx < orderedCards.lastIndex) {
                                val nextKey = orderedCards[currentIdx + 1].name
                                val nextInfo = visibleItems.firstOrNull { it.key == nextKey }
                                if (nextInfo != null && draggedCenterY > nextInfo.offset + (nextInfo.size / 2f)) {
                                    val moved = orderedCards.removeAt(currentIdx)
                                    orderedCards.add(currentIdx + 1, moved)
                                    dragOffsetY -= (nextInfo.offset - currentInfo.offset).toFloat()
                                }
                            } else if (dragOffsetY < 0f && currentIdx > 0) {
                                val prevKey = orderedCards[currentIdx - 1].name
                                val prevInfo = visibleItems.firstOrNull { it.key == prevKey }
                                if (prevInfo != null && draggedCenterY < prevInfo.offset + (prevInfo.size / 2f)) {
                                    val moved = orderedCards.removeAt(currentIdx)
                                    orderedCards.add(currentIdx - 1, moved)
                                    dragOffsetY += (currentInfo.offset - prevInfo.offset).toFloat()
                                }
                            }
                        }
                    }
                },
                onDragEnd = {
                    if (draggedCardId == cardId) {
                        draggedCardId = null
                        dragOffsetY = 0f
                        onSaveCardOrder(orderedCards.toList())
                    }
                }
            ) {
                when (cardId) {
                    ReportCardId.SUMMARY_KPIS -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ReportKpiCard(
                                label = "Receitas",
                                cents = totalIncome,
                                color = colors.income,
                                deltaPct = incomeDeltaPct,
                                positiveIsGood = true,
                                modifier = Modifier.weight(1f)
                            )
                            ReportKpiCard(
                                label = "Despesas",
                                cents = totalExpense,
                                color = colors.expense,
                                deltaPct = expenseDeltaPct,
                                positiveIsGood = false,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    ReportCardId.EXPENSE_METRICS -> {
                        PdfMetricsBreakdownCard(
                            title = "Resumo de Despesas",
                            metrics = uiState.reportExpenseMetrics,
                            accentColor = colors.expense
                        )
                    }

                    ReportCardId.INCOME_METRICS -> {
                        PdfMetricsBreakdownCard(
                            title = "Resumo de Receitas",
                            metrics = uiState.reportIncomeMetrics,
                            accentColor = colors.income
                        )
                    }

                    ReportCardId.NET_CASH_FLOW -> {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "Fluxo de Caixa Líquido (${rf.range.labelPt})",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    BrlAmountText(
                                        cents = netTotal,
                                        showPlusSign = true,
                                        color = if (netTotal >= 0) colors.income else colors.expense,
                                        style = MaterialTheme.typography.titleLarge
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (savingsRate >= 0) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.errorContainer
                                ) {
                                    Text(
                                        text = "Poupança: $savingsRate%",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (savingsRate >= 0) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }

                    ReportCardId.CASH_FLOW_CHART -> {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text("Receitas x Despesas", style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            text = "Toque em um mês para ver detalhes",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                        ChartLegendDot(label = "Receitas", color = colors.income)
                                        ChartLegendDot(label = "Despesas", color = colors.expense)
                                    }
                                }

                                if (totalIncome == 0L && totalExpense == 0L) {
                                    Text(
                                        text = "Nenhum dado encontrado para os filtros aplicados.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(vertical = 16.dp)
                                    )
                                } else {
                                    CashFlowBarChart(
                                        series = uiState.monthlyCashFlow,
                                        selectedIndex = selectedBarIndex,
                                        onSelectIndex = { idx ->
                                            selectedBarIndex = if (selectedBarIndex == idx) null else idx
                                        }
                                    )
                                    selectedBarIndex?.let { idx ->
                                        uiState.monthlyCashFlow.getOrNull(idx)?.let { bar ->
                                            Surface(
                                                modifier = Modifier.fillMaxWidth(),
                                                shape = RoundedCornerShape(12.dp),
                                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = BrazilianFormatters.formatMonthYearBr(bar.yearMonth),
                                                        style = MaterialTheme.typography.labelLarge,
                                                        fontWeight = FontWeight.SemiBold
                                                    )
                                                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                                        BrlAmountText(cents = bar.incomeCents, color = colors.income, style = MaterialTheme.typography.labelMedium)
                                                        BrlAmountText(cents = -bar.expenseCents, color = colors.expense, style = MaterialTheme.typography.labelMedium)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    ReportCardId.CATEGORY_DONUT -> {
                        val selectedSpend = uiState.categorySpends.firstOrNull { it.categoryId == selectedCategoryId && selectedCategoryId != null }
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text("Despesas por Categoria", style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            text = "Toque numa categoria para destacar ou abrir o extrato",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (selectedSpend != null) {
                                        TextButton(onClick = { onOpenCategoryTransactions(selectedSpend.categoryId) }) {
                                            Text("Ver extrato")
                                        }
                                    }
                                }

                                if (uiState.categorySpends.isEmpty()) {
                                    EmptyStateCard(
                                        title = "Sem despesas neste filtro",
                                        description = "Ajuste os filtros ou registre novas despesas para visualizar o gráfico por categoria.",
                                        showIllustration = false
                                    )
                                } else {
                                    CategoryDonutChart(
                                        spends = uiState.categorySpends,
                                        totalExpenseCents = totalExpense,
                                        selectedSpend = selectedSpend
                                    )

                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        uiState.categorySpends.forEach { spend ->
                                            val isSelected = selectedSpend != null && spend.categoryId == selectedSpend.categoryId
                                            CategorySpendRow(
                                                spend = spend,
                                                selected = isSelected,
                                                onClick = {
                                                    selectedCategoryId = if (isSelected) null else spend.categoryId
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    ReportCardId.ACCOUNT_DISTRIBUTION -> {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text("Distribuição por Conta e Cartão", style = MaterialTheme.typography.titleMedium)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column {
                                        Text("Ativos", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        BrlAmountText(cents = uiState.totalAssetsCents, color = colors.income, style = MaterialTheme.typography.titleSmall)
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text("Passivos / Faturas", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        BrlAmountText(cents = uiState.totalLiabilitiesCents, color = colors.expense, style = MaterialTheme.typography.titleSmall)
                                    }
                                }
                                uiState.accounts.forEach { item ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 4.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                            AccountBrandBadge(account = item.account, size = 28.dp)
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Column {
                                                Text(
                                                    text = item.account.name,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                if (item.account.creditLimitCents > 0L) {
                                                    Text(
                                                        text = "Limite ${formatBrlRespectingPrivacy(item.account.creditLimitCents)} • Disp. ${formatBrlRespectingPrivacy(item.availableCreditCents)}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                        }
                                        BrlAmountText(
                                            cents = item.currentBalanceCents,
                                            color = if (item.currentBalanceCents < 0) colors.expense else MaterialTheme.colorScheme.onSurface,
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showFilterSheet) {
        ReportsFilterBottomSheet(
            rf = rf,
            uiState = uiState,
            onUpdateReportFilter = onUpdateReportFilter,
            onClear = onClearReportFilters,
            onDismiss = { showFilterSheet = false }
        )
    }
}

@Composable
private fun DraggableReportCardContainer(
    cardId: ReportCardId,
    isDragging: Boolean,
    dragOffsetY: Float,
    accentBorderColor: Color,
    onDragStart: () -> Unit,
    onDragDelta: (Float) -> Unit,
    onDragEnd: () -> Unit,
    content: @Composable () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .zIndex(if (isDragging) 2f else 0f)
            .graphicsLayer {
                translationY = dragOffsetY
                scaleX = if (isDragging) 1.015f else 1f
                scaleY = if (isDragging) 1.015f else 1f
                shadowElevation = if (isDragging) 18f else 0f
            }
            .testTag("report_card_${cardId.name.lowercase()}"),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = cardId.titlePt,
                style = MaterialTheme.typography.labelSmall,
                color = if (isDragging) accentBorderColor else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Surface(
                modifier = Modifier
                    .pointerInput(cardId) {
                        detectDragGestures(
                            onDragStart = { onDragStart() },
                            onDragEnd = { onDragEnd() },
                            onDragCancel = { onDragEnd() },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                onDragDelta(dragAmount.y)
                            }
                        )
                    }
                    .testTag("report_drag_handle_${cardId.name.lowercase()}"),
                shape = RoundedCornerShape(999.dp),
                color = if (isDragging) {
                    accentBorderColor.copy(alpha = 0.22f)
                } else {
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                },
                border = BorderStroke(
                    1.dp,
                    if (isDragging) accentBorderColor else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DragHandle,
                        contentDescription = "Arrastar para reordenar ${cardId.titlePt}",
                        tint = if (isDragging) accentBorderColor else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = Color.Transparent,
            border = if (isDragging) BorderStroke(1.5.dp, accentBorderColor) else null
        ) {
            content()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun ReportsFilterBottomSheet(
    rf: ReportFilterState,
    uiState: FireflyUiState,
    onUpdateReportFilter: ((ReportFilterState) -> ReportFilterState) -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var customStartText by remember(rf.customStartEpochDay) {
        mutableStateOf(
            rf.customStartEpochDay?.let { BrazilianFormatters.formatDateBr(it) }
                ?: BrazilianFormatters.formatDateBr(BrazilianFormatters.yearMonthBounds(uiState.selectedYearMonth).first)
        )
    }
    var customEndText by remember(rf.customEndEpochDay) {
        mutableStateOf(
            rf.customEndEpochDay?.let { BrazilianFormatters.formatDateBr(it) }
                ?: BrazilianFormatters.formatDateBr(BrazilianFormatters.yearMonthBounds(uiState.selectedYearMonth).second)
        )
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
                Text("Filtros dos Relatórios", style = MaterialTheme.typography.headlineSmall)
                TextButton(onClick = onClear) { Text("Limpar") }
            }

            if (rf.range == ReportRange.CUSTOM) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    BrDateField(
                        value = customStartText,
                        onValueChange = { input ->
                            customStartText = input
                            BrazilianFormatters.parseDateBrToEpochDay(input)?.let { parsed ->
                                onUpdateReportFilter { it.copy(customStartEpochDay = parsed) }
                            }
                        },
                        label = "De",
                        modifier = Modifier.weight(1f)
                    )
                    BrDateField(
                        value = customEndText,
                        onValueChange = { input ->
                            customEndText = input
                            BrazilianFormatters.parseDateBrToEpochDay(input)?.let { parsed ->
                                onUpdateReportFilter { it.copy(customEndEpochDay = parsed) }
                            }
                        },
                        label = "Até",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            OutlinedTextField(
                value = rf.query,
                onValueChange = { q -> onUpdateReportFilter { it.copy(query = q) } },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Filtrar por descrição, categoria ou subcategoria") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(20.dp)) },
                trailingIcon = {
                    if (rf.query.isNotEmpty()) {
                        IconButton(onClick = { onUpdateReportFilter { it.copy(query = "") } }) {
                            Icon(Icons.Filled.Close, contentDescription = "Limpar", modifier = Modifier.size(20.dp))
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp)
            )

            Text("Status", style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SettlementFilter.entries.forEach { sf ->
                    FilterChip(
                        selected = rf.settlementFilter == sf,
                        onClick = { onUpdateReportFilter { it.copy(settlementFilter = sf) } },
                        label = { Text(sf.labelPt) }
                    )
                }
            }

            if (uiState.categories.isNotEmpty()) {
                Text("Categoria", style = MaterialTheme.typography.titleSmall)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    uiState.categories.forEach { cat ->
                        FilterChip(
                            selected = rf.categoryId == cat.id,
                            onClick = {
                                onUpdateReportFilter { cur ->
                                    cur.copy(categoryId = if (cur.categoryId == cat.id) null else cat.id)
                                }
                            },
                            label = { Text(cat.name) }
                        )
                    }
                }
            }

            if (uiState.rawAccounts.isNotEmpty()) {
                Text("Conta / Cartão", style = MaterialTheme.typography.titleSmall)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    uiState.rawAccounts.forEach { acc ->
                        FilterChip(
                            selected = rf.accountId == acc.id,
                            onClick = {
                                onUpdateReportFilter { cur ->
                                    cur.copy(accountId = if (cur.accountId == acc.id) null else acc.id)
                                }
                            },
                            label = { Text(acc.name) }
                        )
                    }
                }
            }

            if (uiState.tagSummaries.isNotEmpty()) {
                Text("Tags", style = MaterialTheme.typography.titleSmall)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    uiState.tagSummaries.forEach { ts ->
                        FilterChip(
                            selected = rf.tag == ts.tag.name,
                            onClick = {
                                onUpdateReportFilter { cur ->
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
                OutlinedButton(onClick = onClear, modifier = Modifier.weight(1f)) { Text("Resetar") }
                Button(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Aplicar") }
            }
        }
    }
}

@Composable
private fun PdfMetricsBreakdownCard(
    title: String,
    metrics: ReportSummaryMetrics,
    accentColor: Color
) {
    val colors = LocalJuliusColors.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = accentColor)
                BrlAmountText(
                    cents = metrics.totalCents,
                    color = accentColor,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                MiniMetricCell("Fixas", metrics.fixedCents, Modifier.weight(1f))
                MiniMetricCell("Parceladas", metrics.installmentCents, Modifier.weight(1f))
                MiniMetricCell("Variáveis", metrics.variableCents, Modifier.weight(1f))
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                MiniMetricCell("Efetivadas", metrics.settledCents, Modifier.weight(1f), valueColor = colors.income)
                MiniMetricCell("Pendentes", metrics.pendingCents, Modifier.weight(1f), valueColor = colors.expense)
            }
        }
    }
}

@Composable
private fun MiniMetricCell(
    label: String,
    cents: Long,
    modifier: Modifier = Modifier,
    valueColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        BrlAmountText(
            cents = cents,
            color = valueColor,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun ReportKpiCard(
    label: String,
    cents: Long,
    color: Color,
    deltaPct: Int? = null,
    positiveIsGood: Boolean = true,
    modifier: Modifier = Modifier
) {
    val colors = LocalJuliusColors.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                deltaPct?.let { pct ->
                    val isGood = if (positiveIsGood) pct >= 0 else pct <= 0
                    val sign = if (pct > 0) "+" else ""
                    Text(
                        text = "$sign$pct% vs ant.",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isGood) colors.income else colors.expense
                    )
                }
            }
            BrlAmountText(
                cents = cents,
                color = color,
                style = MaterialTheme.typography.titleMedium
            )
        }
    }
}

@Composable
private fun ChartLegendDot(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun CashFlowBarChart(
    series: List<MonthlyCashFlow>,
    selectedIndex: Int?,
    onSelectIndex: (Int) -> Unit
) {
    val colors = LocalJuliusColors.current
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val hideAmounts = LocalHideAmounts.current
    val maxVal = max(1L, series.maxOf { max(it.incomeCents, it.expenseCents) })

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Pico: ${if (hideAmounts) "R$ •••" else BrazilianFormatters.formatBrlCompact(maxVal)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "${series.size} período(s)",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(170.dp)
                .pointerInput(series) {
                    detectTapGestures { offset ->
                        if (series.isNotEmpty() && size.width > 0) {
                            val groupWidth = size.width.toFloat() / series.size.toFloat()
                            val idx = (offset.x / groupWidth).toInt().coerceIn(0, series.lastIndex)
                            onSelectIndex(idx)
                        }
                    }
                }
        ) {
            val count = series.size.coerceAtLeast(1)
            val groupWidth = size.width / count
            val barWidth = (groupWidth * 0.28f).coerceIn(8f, 34f)
            val barGap = (barWidth * 0.25f).coerceAtLeast(3f)
            val chartHeight = size.height - 8f

            for (step in 0..3) {
                val y = chartHeight * (step / 3f)
                drawLine(
                    color = gridColor,
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1.5f
                )
            }

            series.forEachIndexed { idx, item ->
                val centerX = groupWidth * idx + groupWidth / 2f
                val alpha = if (selectedIndex == null || selectedIndex == idx) 1f else 0.35f
                val incomeH = (item.incomeCents.toFloat() / maxVal.toFloat()) * (chartHeight - 10f)
                val expenseH = (item.expenseCents.toFloat() / maxVal.toFloat()) * (chartHeight - 10f)

                if (incomeH > 0f) {
                    drawRoundRect(
                        color = colors.income.copy(alpha = alpha),
                        topLeft = Offset(centerX - barWidth - barGap / 2f, chartHeight - incomeH),
                        size = Size(barWidth, incomeH),
                        cornerRadius = CornerRadius(6f, 6f)
                    )
                }
                if (expenseH > 0f) {
                    drawRoundRect(
                        color = colors.expense.copy(alpha = alpha),
                        topLeft = Offset(centerX + barGap / 2f, chartHeight - expenseH),
                        size = Size(barWidth, expenseH),
                        cornerRadius = CornerRadius(6f, 6f)
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            val step = if (series.size > 6) 2 else 1
            series.forEachIndexed { idx, item ->
                if (idx % step == 0 || idx == series.lastIndex) {
                    Text(
                        text = BrazilianFormatters.formatMonthShortBr(item.yearMonth),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (selectedIndex == idx) FontWeight.Bold else FontWeight.Normal,
                        color = if (selectedIndex == idx) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun CategoryDonutChart(
    spends: List<CategorySpend>,
    totalExpenseCents: Long,
    selectedSpend: CategorySpend?
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(180.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(164.dp)) {
            val strokePx = 28.dp.toPx()
            val inset = strokePx / 2f
            val arcSize = Size(size.width - strokePx, size.height - strokePx)
            var startAngle = -90f
            spends.forEach { spend ->
                val sweep = (spend.percentage * 360f).coerceAtLeast(2f)
                val isSelected = selectedSpend == null || selectedSpend.categoryId == spend.categoryId
                drawArc(
                    color = Color(spend.colorHex).copy(alpha = if (isSelected) 1f else 0.30f),
                    startAngle = startAngle,
                    sweepAngle = (sweep - 1.5f).coerceAtLeast(1f),
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(
                        width = if (selectedSpend != null && selectedSpend.categoryId == spend.categoryId) strokePx * 1.12f else strokePx,
                        cap = StrokeCap.Butt
                    )
                )
                startAngle += sweep
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = selectedSpend?.categoryName?.take(14) ?: "Total",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            BrlAmountText(
                cents = selectedSpend?.totalCents ?: totalExpenseCents,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            selectedSpend?.let {
                Text(
                    text = "${(it.percentage * 100).roundToInt()}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun CategorySpendRow(
    spend: CategorySpend,
    selected: Boolean,
    onClick: () -> Unit
) {
    val pct = (spend.percentage * 100f).toInt()
    val dotColor = Color(spend.colorHex)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f) else Color.Transparent
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(dotColor)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = spend.categoryName,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "$pct%",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    BrlAmountText(
                        cents = spend.totalCents,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
            LinearProgressIndicator(
                progress = { spend.percentage.coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(999.dp)),
                color = dotColor,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                strokeCap = StrokeCap.Round
            )
        }
    }
}
