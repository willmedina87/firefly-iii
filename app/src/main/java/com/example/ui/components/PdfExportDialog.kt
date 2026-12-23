package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.AccountType
import com.example.data.model.AccountWithBalance
import com.example.data.model.CategoryEntity
import com.example.data.model.PdfReportTemplate
import com.example.data.model.SettlementFilter
import com.example.data.model.TagSummary
import com.example.data.model.TransactionDisplay
import com.example.data.model.TransactionType
import com.example.data.model.UnifiedFilterCriteria
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.ExpenseCoral
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.TransferBlue
import com.example.util.BrazilianFormatters
import com.example.util.FireflyPdfExporter
import com.example.util.PdfExportRequest
import java.time.YearMonth

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PdfExportDialog(
    initialTemplate: PdfReportTemplate,
    initialCriteria: UnifiedFilterCriteria,
    selectedYearMonth: YearMonth,
    accounts: List<AccountWithBalance>,
    categories: List<CategoryEntity>,
    availableTags: List<TagSummary>,
    onFilterTransactions: (UnifiedFilterCriteria) -> List<TransactionDisplay>,
    onSaveToDevice: (PdfExportRequest) -> Unit,
    onSharePdf: (PdfExportRequest) -> Unit,
    onDismiss: () -> Unit
) {
    val defaultBounds = remember(selectedYearMonth) { BrazilianFormatters.yearMonthBounds(selectedYearMonth) }

    var template by remember { mutableStateOf(initialTemplate) }
    var query by remember { mutableStateOf(initialCriteria.query) }
    var startDateText by remember {
        mutableStateOf(
            BrazilianFormatters.formatDateBr(initialCriteria.startEpochDay ?: defaultBounds.first)
        )
    }
    var endDateText by remember {
        mutableStateOf(
            BrazilianFormatters.formatDateBr(initialCriteria.endEpochDay ?: defaultBounds.second)
        )
    }
    var settlementFilter by remember { mutableStateOf(initialCriteria.settlementFilter) }
    var selectedTag by remember { mutableStateOf(initialCriteria.tag) }
    var selectedAccountId by remember { mutableStateOf(initialCriteria.accountId) }
    var selectedCategoryId by remember { mutableStateOf(initialCriteria.categoryId) }

    var accountExpanded by remember { mutableStateOf(false) }
    var categoryExpanded by remember { mutableStateOf(false) }
    var dateError by remember { mutableStateOf<String?>(null) }

    val parsedStart = remember(startDateText) {
        if (startDateText.isBlank()) null else BrazilianFormatters.parseDateBrToEpochDay(startDateText)
    }
    val parsedEnd = remember(endDateText) {
        if (endDateText.isBlank()) null else BrazilianFormatters.parseDateBrToEpochDay(endDateText)
    }

    val effectiveType = when (template) {
        PdfReportTemplate.EXPENSES, PdfReportTemplate.CARD_BILLING -> TransactionType.EXPENSE
        PdfReportTemplate.INCOMES -> TransactionType.INCOME
        PdfReportTemplate.STATEMENT -> null
    }

    val activeCriteria = remember(
        query, parsedStart, parsedEnd, selectedTag, settlementFilter,
        selectedAccountId, selectedCategoryId, effectiveType
    ) {
        UnifiedFilterCriteria(
            query = query.trim(),
            startEpochDay = parsedStart,
            endEpochDay = parsedEnd,
            tag = selectedTag,
            settlementFilter = settlementFilter,
            accountId = selectedAccountId,
            categoryId = selectedCategoryId,
            type = effectiveType
        )
    }

    val matchingTransactions = remember(activeCriteria) {
        onFilterTransactions(activeCriteria)
    }
    val previewMetrics = remember(matchingTransactions) {
        FireflyPdfExporter.computeMetrics(matchingTransactions)
    }

    val accentColor = when (template) {
        PdfReportTemplate.EXPENSES -> ExpenseCoral
        PdfReportTemplate.INCOMES, PdfReportTemplate.CARD_BILLING -> IncomeGreen
        PdfReportTemplate.STATEMENT -> TransferBlue
    }

    fun buildRequestOrShowError(): PdfExportRequest? {
        if (startDateText.isNotBlank() && parsedStart == null) {
            dateError = "Data inicial inválida. Use DD/MM/AAAA."
            return null
        }
        if (endDateText.isNotBlank() && parsedEnd == null) {
            dateError = "Data final inválida. Use DD/MM/AAAA."
            return null
        }
        if (parsedStart != null && parsedEnd != null && parsedStart > parsedEnd) {
            dateError = "A data inicial deve ser anterior ou igual à data final."
            return null
        }
        dateError = null

        val periodLabel = when {
            parsedStart != null && parsedEnd != null ->
                "${BrazilianFormatters.formatDateBr(parsedStart)} - ${BrazilianFormatters.formatDateBr(parsedEnd)}"
            parsedStart != null ->
                "A partir de ${BrazilianFormatters.formatDateBr(parsedStart)}"
            parsedEnd != null ->
                "Até ${BrazilianFormatters.formatDateBr(parsedEnd)}"
            else -> "Todo o período"
        }

        val selectedAcc = accounts.find { it.account.id == selectedAccountId }
        val selectedCat = categories.find { it.id == selectedCategoryId }
        val filterSummary = FireflyPdfExporter.buildFilterSummary(
            query = query.trim(),
            tag = selectedTag,
            settlementFilter = settlementFilter,
            accountName = selectedAcc?.account?.name,
            categoryName = selectedCat?.name
        )

        return PdfExportRequest(
            template = template,
            transactions = matchingTransactions,
            periodLabel = periodLabel,
            filterSummary = filterSummary,
            selectedCard = selectedAcc
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp)
                .testTag("pdf_export_dialog"),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PictureAsPdf,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(26.dp)
                        )
                        Column {
                            Text(
                                text = "Exportar Relatório PDF",
                                style = MaterialTheme.typography.titleLarge
                            )
                            Text(
                                text = "Filtre antes de salvar ou compartilhar",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Fechar",
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Model selector
                    Text("Modelo do PDF", style = MaterialTheme.typography.labelLarge)
                    val selectableTemplates = remember {
                        listOf(
                            PdfReportTemplate.EXPENSES,
                            PdfReportTemplate.INCOMES,
                            PdfReportTemplate.STATEMENT
                        )
                    }
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        selectableTemplates.forEachIndexed { idx, tpl ->
                            SegmentedButton(
                                selected = template == tpl,
                                onClick = { template = tpl },
                                shape = SegmentedButtonDefaults.itemShape(
                                    index = idx,
                                    count = selectableTemplates.size
                                ),
                                modifier = Modifier.testTag("pdf_template_${tpl.name.lowercase()}")
                            ) {
                                Text(
                                    text = when (tpl) {
                                        PdfReportTemplate.EXPENSES -> "Despesas"
                                        PdfReportTemplate.INCOMES -> "Receitas"
                                        PdfReportTemplate.STATEMENT -> "Extrato"
                                        PdfReportTemplate.CARD_BILLING -> "Cobrança"
                                    },
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    // Description filter
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        label = { Text("Filtrar por descrição") },
                        placeholder = { Text("Ex.: Mercado, Nubank, Salário...") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pdf_filter_description")
                    )

                    // Date range
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Período (DD/MM/AAAA)", style = MaterialTheme.typography.labelLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            TextButton(
                                onClick = {
                                    startDateText = BrazilianFormatters.formatDateBr(defaultBounds.first)
                                    endDateText = BrazilianFormatters.formatDateBr(defaultBounds.second)
                                    dateError = null
                                }
                            ) {
                                Text("Mês atual")
                            }
                            TextButton(
                                onClick = {
                                    startDateText = ""
                                    endDateText = ""
                                    dateError = null
                                }
                            ) {
                                Text("Tudo")
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        BrDateField(
                            value = startDateText,
                            onValueChange = { startDateText = it; dateError = null },
                            label = "De",
                            placeholder = "01/01/2027",
                            allowEmpty = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("pdf_filter_start_date")
                        )
                        BrDateField(
                            value = endDateText,
                            onValueChange = { endDateText = it; dateError = null },
                            label = "Até",
                            placeholder = "31/01/2027",
                            allowEmpty = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("pdf_filter_end_date")
                        )
                    }

                    dateError?.let {
                        Text(
                            text = it,
                            style = MaterialTheme.typography.bodySmall,
                            color = ExpenseCoral
                        )
                    }

                    // Settlement filter (Efetivadas / Não efetivadas)
                    Text("Situação", style = MaterialTheme.typography.labelLarge)
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        SettlementFilter.entries.forEachIndexed { idx, sf ->
                            SegmentedButton(
                                selected = settlementFilter == sf,
                                onClick = { settlementFilter = sf },
                                shape = SegmentedButtonDefaults.itemShape(
                                    index = idx,
                                    count = SettlementFilter.entries.size
                                ),
                                modifier = Modifier.testTag("pdf_settlement_${sf.name.lowercase()}")
                            ) {
                                Text(
                                    text = when (sf) {
                                        SettlementFilter.ALL -> "Todas"
                                        SettlementFilter.SETTLED -> "Efetivadas"
                                        SettlementFilter.PENDING -> "Não efetiv."
                                    },
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    // Account / Card dropdown
                    ExposedDropdownMenuBox(
                        expanded = accountExpanded,
                        onExpandedChange = { accountExpanded = !accountExpanded }
                    ) {
                        val selectedAccountLabel = accounts.find { it.account.id == selectedAccountId }
                            ?.let { acc ->
                                if (acc.account.type == AccountType.CREDIT_CARD) "Cartão: ${acc.account.name}"
                                else acc.account.name
                            } ?: "Todas as contas e cartões"
                        OutlinedTextField(
                            value = selectedAccountLabel,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Conta ou Cartão de Crédito") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = accountExpanded) },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = accountExpanded,
                            onDismissRequest = { accountExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Todas as contas e cartões") },
                                onClick = {
                                    selectedAccountId = null
                                    accountExpanded = false
                                }
                            )
                            accounts.forEach { acc ->
                                DropdownMenuItem(
                                    text = { Text("${acc.account.name} (${acc.account.type.labelPt})") },
                                    onClick = {
                                        selectedAccountId = acc.account.id
                                        accountExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    // Category dropdown
                    ExposedDropdownMenuBox(
                        expanded = categoryExpanded,
                        onExpandedChange = { categoryExpanded = !categoryExpanded }
                    ) {
                        val selectedCatLabel = categories.find { it.id == selectedCategoryId }?.name
                            ?: "Todas as categorias"
                        OutlinedTextField(
                            value = selectedCatLabel,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Categoria") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = categoryExpanded) },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = categoryExpanded,
                            onDismissRequest = { categoryExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Todas as categorias") },
                                onClick = {
                                    selectedCategoryId = null
                                    categoryExpanded = false
                                }
                            )
                            categories.forEach { cat ->
                                DropdownMenuItem(
                                    text = { Text(cat.name) },
                                    onClick = {
                                        selectedCategoryId = cat.id
                                        categoryExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    // TAG filter chips
                    if (availableTags.isNotEmpty()) {
                        Text("Filtrar por TAG", style = MaterialTheme.typography.labelLarge)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            FilterChip(
                                selected = selectedTag == null,
                                onClick = { selectedTag = null },
                                label = { Text("Qualquer tag") }
                            )
                            availableTags.forEach { ts ->
                                FilterChip(
                                    selected = selectedTag == ts.tag.name,
                                    onClick = {
                                        selectedTag = if (selectedTag == ts.tag.name) null else ts.tag.name
                                    },
                                    label = { Text("#${ts.tag.name}") }
                                )
                            }
                        }
                    }

                    // Live Preview Summary Card
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = accentColor.copy(alpha = 0.08f),
                        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.25f))
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Prévia (${matchingTransactions.size} registro(s))",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = accentColor
                                )
                                BrlAmountText(
                                    cents = previewMetrics.totalCents,
                                    color = accentColor,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = "Efetivadas: ${BrazilianFormatters.formatBrl(previewMetrics.settledCents)} • Pendentes: ${BrazilianFormatters.formatBrl(previewMetrics.pendingCents)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "Fixas: ${BrazilianFormatters.formatBrl(previewMetrics.fixedCents)} • Parceladas: ${BrazilianFormatters.formatBrl(previewMetrics.installmentCents)} • Variáveis: ${BrazilianFormatters.formatBrl(previewMetrics.variableCents)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Action buttons: Save to device or Share
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FilledTonalButton(
                        onClick = {
                            buildRequestOrShowError()?.let(onSharePdf)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("pdf_share_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Compartilhar")
                    }
                    Button(
                        onClick = {
                            buildRequestOrShowError()?.let(onSaveToDevice)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("pdf_save_device_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Download,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Salvar PDF")
                    }
                }
            }
        }
    }
}
