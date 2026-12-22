package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.CategorySpend
import com.example.data.model.MonthlyCashFlow
import com.example.data.model.PdfReportTemplate
import com.example.data.model.ReportRange
import com.example.data.model.ReportSummaryMetrics
import com.example.data.model.SettlementFilter
import com.example.ui.FireflyUiState
import com.example.ui.ReportFilterState
import com.example.ui.components.AccountBrandBadge
import com.example.ui.components.BrlAmountText
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.MonthSelectorBar
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.ExpenseCoral
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.OutlineSubtle
import com.example.util.BrazilianFormatters
import kotlin.math.max

@Composable
fun ReportsScreen(
    uiState: FireflyUiState,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onUpdateReportFilter: ((ReportFilterState) -> ReportFilterState) -> Unit,
    onClearReportFilters: () -> Unit,
    onOpenPdfExport: (PdfReportTemplate) -> Unit,
    modifier: Modifier = Modifier
) {
    val rf = uiState.reportFilter
    val totalIncome = uiState.reportIncomeMetrics.totalCents
    val totalExpense = uiState.reportExpenseMetrics.totalCents
    val netTotal = totalIncome - totalExpense
    val savingsRate = if (totalIncome > 0L) ((netTotal.toDouble() / totalIncome.toDouble()) * 100.0).toInt() else 0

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

    val hasExtraFilters = rf.query.isNotBlank() ||
        rf.tag != null ||
        rf.settlementFilter != SettlementFilter.ALL ||
        rf.accountId != null ||
        rf.categoryId != null ||
        rf.range == ReportRange.CUSTOM

    LazyColumn(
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
                        text = "${uiState.reportTransactions.size} lançamento(s) no filtro • Real (R$)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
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
                    Text("Exportar PDF")
                }
            }
        }

        if (rf.range != ReportRange.CUSTOM) {
            item {
                MonthSelectorBar(
                    yearMonth = uiState.selectedYearMonth,
                    onPrevious = onPreviousMonth,
                    onNext = onNextMonth
                )
            }
        }

        // Period Range Chips (includes Personalizado)
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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

        // Custom Date Range inputs (De / Até)
        if (rf.range == ReportRange.CUSTOM) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = customStartText,
                        onValueChange = { input ->
                            customStartText = input
                            BrazilianFormatters.parseDateBrToEpochDay(input)?.let { parsed ->
                                onUpdateReportFilter { it.copy(customStartEpochDay = parsed) }
                            }
                        },
                        label = { Text("De (DD/MM/AAAA)") },
                        placeholder = { Text("01/01/2027") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("report_start_date_input")
                    )
                    OutlinedTextField(
                        value = customEndText,
                        onValueChange = { input ->
                            customEndText = input
                            BrazilianFormatters.parseDateBrToEpochDay(input)?.let { parsed ->
                                onUpdateReportFilter { it.copy(customEndEpochDay = parsed) }
                            }
                        },
                        label = { Text("Até (DD/MM/AAAA)") },
                        placeholder = { Text("31/01/2027") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("report_end_date_input")
                    )
                }
            }
        }

        // Description filter input
        item {
            OutlinedTextField(
                value = rf.query,
                onValueChange = { q -> onUpdateReportFilter { it.copy(query = q) } },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("report_search_input"),
                placeholder = { Text("Filtrar por descrição, categoria ou subcategoria") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                },
                trailingIcon = {
                    if (rf.query.isNotEmpty()) {
                        IconButton(onClick = { onUpdateReportFilter { it.copy(query = "") } }) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Limpar descrição",
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp)
            )
        }

        // Settlement Status Filter Chips (Todas / Efetivadas / Não efetivadas)
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(SettlementFilter.entries) { sf ->
                    FilterChip(
                        selected = rf.settlementFilter == sf,
                        onClick = { onUpdateReportFilter { it.copy(settlementFilter = sf) } },
                        label = { Text(sf.labelPt) },
                        modifier = Modifier.testTag("report_settlement_${sf.name.lowercase()}")
                    )
                }
            }
        }

        // Account / Card Filter Chips
        if (uiState.rawAccounts.isNotEmpty()) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(uiState.rawAccounts, key = { it.id }) { acc ->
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
        }

        // Tag Filter Chips
        if (uiState.tagSummaries.isNotEmpty()) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(uiState.tagSummaries, key = { it.tag.id }) { ts ->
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
        }

        // Clear filters bar + Quick PDF template shortcuts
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
                if (hasExtraFilters) {
                    TextButton(
                        onClick = onClearReportFilters,
                        modifier = Modifier.testTag("report_clear_filters_button")
                    ) {
                        Text("Limpar")
                    }
                }
            }
        }

        // Summary KPI row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ReportKpiCard(
                    label = "Receitas",
                    cents = totalIncome,
                    color = IncomeGreen,
                    modifier = Modifier.weight(1f)
                )
                ReportKpiCard(
                    label = "Despesas",
                    cents = totalExpense,
                    color = ExpenseCoral,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Detailed PDF-style Breakdown (Fixas / Parceladas / Variáveis / Efetivadas / Pendentes)
        item {
            PdfMetricsBreakdownCard(
                title = "Resumo de Despesas",
                metrics = uiState.reportExpenseMetrics,
                accentColor = ExpenseCoral
            )
        }

        item {
            PdfMetricsBreakdownCard(
                title = "Resumo de Receitas",
                metrics = uiState.reportIncomeMetrics,
                accentColor = IncomeGreen
            )
        }

        item {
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
                            color = if (netTotal >= 0) IncomeGreen else ExpenseCoral,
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

        // Cash Flow Bar Chart Card
        item {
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
                        Text("Receitas x Despesas", style = MaterialTheme.typography.titleMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            ChartLegendDot(label = "Receitas", color = IncomeGreen)
                            ChartLegendDot(label = "Despesas", color = ExpenseCoral)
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
                        CashFlowBarChart(series = uiState.monthlyCashFlow)
                    }
                }
            }
        }

        // Category Breakdown Donut & List
        item {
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
                    Text("Despesas por Categoria", style = MaterialTheme.typography.titleMedium)

                    if (uiState.categorySpends.isEmpty()) {
                        EmptyStateCard(
                            title = "Sem despesas neste filtro",
                            description = "Ajuste os filtros ou registre novas despesas para visualizar o gráfico por categoria.",
                            showIllustration = false
                        )
                    } else {
                        CategoryDonutChart(
                            spends = uiState.categorySpends,
                            totalExpenseCents = totalExpense
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            uiState.categorySpends.forEach { spend ->
                                CategorySpendRow(spend = spend)
                            }
                        }
                    }
                }
            }
        }

        // Patrimony breakdown by account
        item {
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
                            BrlAmountText(cents = uiState.totalAssetsCents, color = EmeraldPrimary, style = MaterialTheme.typography.titleSmall)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Passivos / Faturas", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            BrlAmountText(cents = uiState.totalLiabilitiesCents, color = ExpenseCoral, style = MaterialTheme.typography.titleSmall)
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
                                            text = "Limite ${BrazilianFormatters.formatBrl(item.account.creditLimitCents)} • Disp. ${BrazilianFormatters.formatBrl(item.availableCreditCents)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                            BrlAmountText(
                                cents = item.currentBalanceCents,
                                color = if (item.currentBalanceCents < 0) ExpenseCoral else MaterialTheme.colorScheme.onSurface,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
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
                MiniMetricCell("Efetivadas", metrics.settledCents, Modifier.weight(1f), valueColor = IncomeGreen)
                MiniMetricCell("Pendentes", metrics.pendingCents, Modifier.weight(1f), valueColor = ExpenseCoral)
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
    modifier: Modifier = Modifier
) {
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
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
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
private fun CashFlowBarChart(series: List<MonthlyCashFlow>) {
    val maxVal = max(1L, series.maxOf { max(it.incomeCents, it.expenseCents) })
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Pico: ${BrazilianFormatters.formatBrlCompact(maxVal)}",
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
        ) {
            val count = series.size.coerceAtLeast(1)
            val groupWidth = size.width / count
            val barWidth = (groupWidth * 0.28f).coerceIn(8f, 34f)
            val barGap = (barWidth * 0.25f).coerceAtLeast(3f)
            val chartHeight = size.height - 8f

            for (step in 0..3) {
                val y = chartHeight * (step / 3f)
                drawLine(
                    color = OutlineSubtle,
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1.5f
                )
            }

            series.forEachIndexed { idx, item ->
                val centerX = groupWidth * idx + groupWidth / 2f
                val incomeH = (item.incomeCents.toFloat() / maxVal.toFloat()) * (chartHeight - 10f)
                val expenseH = (item.expenseCents.toFloat() / maxVal.toFloat()) * (chartHeight - 10f)

                if (incomeH > 0f) {
                    drawRoundRect(
                        color = IncomeGreen,
                        topLeft = Offset(centerX - barWidth - barGap / 2f, chartHeight - incomeH),
                        size = Size(barWidth, incomeH),
                        cornerRadius = CornerRadius(6f, 6f)
                    )
                }
                if (expenseH > 0f) {
                    drawRoundRect(
                        color = ExpenseCoral,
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
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun CategoryDonutChart(
    spends: List<CategorySpend>,
    totalExpenseCents: Long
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
                drawArc(
                    color = Color(spend.colorHex),
                    startAngle = startAngle,
                    sweepAngle = (sweep - 1.5f).coerceAtLeast(1f),
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Butt)
                )
                startAngle += sweep
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "Total",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            BrlAmountText(
                cents = totalExpenseCents,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun CategorySpendRow(spend: CategorySpend) {
    val pctText = "${(spend.percentage * 100f).toInt()}%"
    val color = Color(spend.colorHex)
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(color)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = spend.categoryName,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = "$pctText • ${BrazilianFormatters.formatBrl(spend.totalCents)}",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        LinearProgressIndicator(
            progress = { spend.percentage.coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(999.dp)),
            color = color,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
            strokeCap = StrokeCap.Round
        )
    }
}
