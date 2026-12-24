package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.outlined.EventRepeat
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AccountEntity
import com.example.data.model.AccountType
import com.example.data.model.BudgetEntity
import com.example.data.model.CategoryEntity
import com.example.data.model.CategoryScope
import com.example.data.model.LaunchNature
import com.example.data.model.RecurrenceFrequency
import com.example.data.model.SeriesEditScope
import com.example.data.model.SubcategoryEntity
import com.example.data.model.TagSummary
import com.example.data.model.TransactionEntity
import com.example.data.model.TransactionType
import com.example.ui.theme.ExpenseCoral
import com.example.ui.theme.LocalJuliusColors
import com.example.ui.theme.PlusJakartaSansFamily
import com.example.util.BrazilianFormatters

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TransactionEditorSheet(
    initialTransaction: TransactionEntity?,
    initialType: TransactionType,
    initialFixedFrequency: RecurrenceFrequency = RecurrenceFrequency.MONTHLY,
    accounts: List<AccountEntity>,
    categories: List<CategoryEntity>,
    subcategories: List<SubcategoryEntity>,
    budgets: List<BudgetEntity>,
    availableTags: List<TagSummary>,
    isFromNotification: Boolean = false,
    onCreateCategoryInline: (CategoryEntity, (Long) -> Unit) -> Unit,
    onCreateSubcategoryInline: (SubcategoryEntity, (Long) -> Unit) -> Unit,
    onSave: (TransactionEntity, Int, Int, Boolean, RecurrenceFrequency, Boolean, SeriesEditScope) -> Unit,
    onDuplicate: ((TransactionEntity) -> Unit)? = null,
    onDelete: ((TransactionEntity, SeriesEditScope) -> Unit)?,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isEditing = initialTransaction != null && initialTransaction.id != 0L
    val isSeriesItem = isEditing && (
        (initialTransaction.launchNature == LaunchNature.FIXED && initialTransaction.recurrenceId != null) ||
            (initialTransaction.launchNature == LaunchNature.INSTALLMENT && (initialTransaction.installmentTotal ?: 1) > 1)
        )
    val colors = LocalJuliusColors.current

    var type by remember { mutableStateOf(initialTransaction?.type ?: initialType) }
    var description by remember { mutableStateOf(initialTransaction?.description ?: "") }
    var amountText by remember {
        mutableStateOf(
            initialTransaction?.let { BrazilianFormatters.centsToInputText(it.amountCents) } ?: ""
        )
    }
    var sourceAccountId by remember {
        mutableStateOf(initialTransaction?.sourceAccountId ?: accounts.firstOrNull()?.id ?: 0L)
    }
    var destinationAccountId by remember {
        mutableStateOf(
            initialTransaction?.destinationAccountId
                ?: accounts.firstOrNull { it.id != sourceAccountId }?.id
        )
    }
    var selectedCategoryId by remember { mutableStateOf(initialTransaction?.categoryId) }
    var selectedSubcategoryId by remember { mutableStateOf(initialTransaction?.subcategoryId) }
    var selectedBudgetId by remember { mutableStateOf(initialTransaction?.budgetId) }

    val today = remember { BrazilianFormatters.currentEpochDay() }
    var dateText by remember {
        mutableStateOf(BrazilianFormatters.formatDateBr(initialTransaction?.epochDay ?: today))
    }
    var dueDateText by remember {
        mutableStateOf(BrazilianFormatters.formatDateBr(initialTransaction?.dueEpochDay ?: today))
    }
    var isSettled by remember { mutableStateOf(initialTransaction?.isSettled ?: true) }
    var settledDateText by remember {
        mutableStateOf(
            BrazilianFormatters.formatDateBr(initialTransaction?.settledEpochDay ?: today)
        )
    }
    val wasOriginallyInstallment = isEditing &&
        initialTransaction.launchNature == LaunchNature.INSTALLMENT &&
        (initialTransaction.installmentTotal ?: 1) > 1
    var launchNature by remember { mutableStateOf(initialTransaction?.launchNature ?: LaunchNature.VARIABLE) }
    var fixedFrequency by remember { mutableStateOf(initialFixedFrequency) }
    var startInstallment by remember {
        mutableIntStateOf(initialTransaction?.installmentIndex?.coerceIn(1, 60) ?: 1)
    }
    var installmentsText by remember {
        mutableStateOf((initialTransaction?.installmentTotal?.coerceIn(2, 60) ?: 2).toString())
    }
    var installmentFrequency by remember { mutableStateOf(RecurrenceFrequency.MONTHLY) }
    var showInstallmentConfigSheet by remember { mutableStateOf(false) }
    var amountIsTotal by remember { mutableStateOf(!wasOriginallyInstallment) }
    var saveAsMerchantRule by remember { mutableStateOf(isFromNotification) }
    var pendingSeriesSaveTx by remember { mutableStateOf<TransactionEntity?>(null) }

    var selectedTags by remember {
        mutableStateOf(
            initialTransaction?.let { BrazilianFormatters.parseTagsCsv(it.tagsCsv) } ?: emptyList()
        )
    }
    var extraTagsText by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf(initialTransaction?.notes ?: "") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    var showMoreOptions by remember {
        mutableStateOf(
            isEditing ||
                isFromNotification ||
                (initialTransaction?.tagsCsv?.isNotBlank() == true) ||
                (initialTransaction?.notes?.isNotBlank() == true)
        )
    }

    var showInlineCategoryDialog by remember { mutableStateOf(false) }
    var showInlineSubcategoryDialog by remember { mutableStateOf(false) }

    val filteredCategories = remember(categories, type) {
        categories.filter { cat ->
            when (type) {
                TransactionType.EXPENSE -> cat.scope == CategoryScope.EXPENSE || cat.scope == CategoryScope.BOTH
                TransactionType.INCOME -> cat.scope == CategoryScope.INCOME || cat.scope == CategoryScope.BOTH
                TransactionType.TRANSFER -> true
            }
        }.ifEmpty { categories }
    }

    val filteredSubcategories = remember(subcategories, selectedCategoryId) {
        if (selectedCategoryId == null) emptyList()
        else subcategories.filter { it.categoryId == selectedCategoryId }
    }

    val accentByType = when (type) {
        TransactionType.EXPENSE -> colors.expense
        TransactionType.INCOME -> colors.income
        TransactionType.TRANSFER -> colors.transfer
    }

    fun maybeSyncCardDueDate(accId: Long, purchaseDateStr: String) {
        if (isEditing) return
        val acc = accounts.find { it.id == accId }
        val purchaseEpoch = BrazilianFormatters.parseDateBrToEpochDay(purchaseDateStr) ?: return
        if (acc != null && acc.type == AccountType.CREDIT_CARD && acc.dueDay != null) {
            val computedDue = BrazilianFormatters.calculateCardDueEpochDay(purchaseEpoch, acc.closingDay, acc.dueDay)
            dueDateText = BrazilianFormatters.formatDateBr(computedDue)
            isSettled = false
        }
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
                Text(
                    text = if (isEditing) "Editar Transação" else "Nova Transação",
                    style = MaterialTheme.typography.headlineSmall
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (isEditing && onDuplicate != null) {
                        val originalTx = initialTransaction
                        IconButton(
                            onClick = { onDuplicate(originalTx) },
                            modifier = Modifier.testTag("duplicate_transaction_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ContentCopy,
                                contentDescription = "Duplicar transação",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    if (isEditing && onDelete != null) {
                        IconButton(
                            onClick = { showDeleteConfirm = true },
                            modifier = Modifier.testTag("delete_transaction_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Delete,
                                contentDescription = "Excluir transação",
                                tint = ExpenseCoral,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }

            // Type selector
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                TransactionType.entries.forEachIndexed { idx, txType ->
                    SegmentedButton(
                        selected = type == txType,
                        onClick = {
                            type = txType
                            selectedCategoryId = null
                            selectedSubcategoryId = null
                        },
                        shape = SegmentedButtonDefaults.itemShape(
                            index = idx,
                            count = TransactionType.entries.size
                        ),
                        modifier = Modifier.testTag("tx_type_${txType.name.lowercase()}")
                    ) {
                        Text(txType.labelPt, maxLines = 1)
                    }
                }
            }

            // Prominent Amount in BRL
            OutlinedTextField(
                value = amountText,
                onValueChange = { amountText = it; errorMessage = null },
                label = {
                    Text(
                        if (launchNature == LaunchNature.INSTALLMENT) {
                            if (amountIsTotal) "Valor total da compra (R$)" else "Valor de cada parcela (R$)"
                        } else {
                            "Valor (R$)"
                        }
                    )
                },
                prefix = {
                    Text(
                        text = "R$ ",
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontFamily = PlusJakartaSansFamily,
                            fontFeatureSettings = "tnum",
                            fontWeight = FontWeight.Bold
                        ),
                        color = accentByType
                    )
                },
                placeholder = { Text("0,00") },
                textStyle = MaterialTheme.typography.headlineSmall.copy(
                    fontFamily = PlusJakartaSansFamily,
                    fontFeatureSettings = "tnum",
                    fontWeight = FontWeight.Bold,
                    fontSize = 24.sp,
                    color = accentByType
                ),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tx_amount_input")
            )

            // Description
            OutlinedTextField(
                value = description,
                onValueChange = { description = it; errorMessage = null },
                label = { Text("Descrição") },
                placeholder = {
                    Text(
                        when (type) {
                            TransactionType.EXPENSE -> "Ex.: Supermercado, Posto, Netflix"
                            TransactionType.INCOME -> "Ex.: Salário, Reembolso, Pix"
                            TransactionType.TRANSFER -> "Ex.: Reserva poupança, Pagar fatura"
                        }
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tx_description_input")
            )

            // Source Account dropdown
            AccountDropdownField(
                label = when (type) {
                    TransactionType.INCOME -> "Conta de entrada"
                    TransactionType.EXPENSE -> "Conta / Cartão de Crédito"
                    TransactionType.TRANSFER -> "Conta de origem"
                },
                accounts = accounts,
                selectedAccountId = sourceAccountId,
                onSelect = { newAccId ->
                    sourceAccountId = newAccId
                    maybeSyncCardDueDate(newAccId, dateText)
                }
            )

            if (type == TransactionType.TRANSFER) {
                AccountDropdownField(
                    label = "Conta de destino",
                    accounts = accounts,
                    selectedAccountId = destinationAccountId,
                    onSelect = { destinationAccountId = it }
                )
            }

            // Category + Inline Create Button & Subcategory + Inline Create Button
            if (type != TransactionType.TRANSFER) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        CategoryDropdownField(
                            categories = filteredCategories,
                            selectedCategoryId = selectedCategoryId,
                            onSelect = { newCatId ->
                                selectedCategoryId = newCatId
                                selectedSubcategoryId = null
                            }
                        )
                    }
                    FilledTonalIconButton(
                        onClick = { showInlineCategoryDialog = true },
                        modifier = Modifier.testTag("inline_add_category_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = "Criar nova categoria",
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                if (selectedCategoryId != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            SubcategoryDropdownField(
                                subcategories = filteredSubcategories,
                                selectedSubcategoryId = selectedSubcategoryId,
                                onSelect = { selectedSubcategoryId = it }
                            )
                        }
                        FilledTonalIconButton(
                            onClick = { showInlineSubcategoryDialog = true },
                            modifier = Modifier.testTag("inline_add_subcategory_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = "Criar nova subcategoria",
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }

            // Launch date (always visible for quick entry)
            BrDateField(
                value = dateText,
                onValueChange = {
                    dateText = it
                    errorMessage = null
                    maybeSyncCardDueDate(sourceAccountId, it)
                },
                label = "Data do lançamento",
                calendarButtonTestTag = "tx_date_calendar_button",
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tx_date_input")
            )

            // Natureza: Variável / Fixa / Parcelada
            if (type != TransactionType.TRANSFER) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Tipo de lançamento", style = MaterialTheme.typography.labelLarge)
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        LaunchNature.entries.forEachIndexed { idx, nat ->
                            SegmentedButton(
                                selected = launchNature == nat,
                                onClick = {
                                    val switchingToInstallment = nat == LaunchNature.INSTALLMENT && launchNature != LaunchNature.INSTALLMENT
                                    launchNature = nat
                                    if (nat == LaunchNature.INSTALLMENT) {
                                        val totalNow = (installmentsText.toIntOrNull() ?: 2).coerceIn(2, 60)
                                        installmentsText = totalNow.toString()
                                        if (startInstallment > totalNow) startInstallment = 1
                                        if (!wasOriginallyInstallment) {
                                            amountIsTotal = true
                                        }
                                        if (switchingToInstallment) {
                                            showInstallmentConfigSheet = true
                                        }
                                    }
                                },
                                shape = SegmentedButtonDefaults.itemShape(
                                    index = idx,
                                    count = LaunchNature.entries.size
                                ),
                                modifier = Modifier.testTag("launch_nature_${nat.name.lowercase()}")
                            ) {
                                Text(nat.labelPt, maxLines = 1)
                            }
                        }
                    }
                    if (launchNature == LaunchNature.FIXED) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                        ) {
                            Text(
                                text = "Projetada automaticamente nos próximos meses (${fixedFrequency.labelPt.lowercase()}) como estimativa pendente.",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                    if (launchNature == LaunchNature.INSTALLMENT) {
                        val previewCount = (installmentsText.toIntOrNull() ?: 2).coerceIn(2, 60)
                        val safeStart = startInstallment.coerceIn(1, previewCount)
                        val remainingCount = (previewCount - safeStart + 1).coerceAtLeast(1)

                        // Cartão clicável "Configurar repetição" (Começar na parcela, Total e Frequência)
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { showInstallmentConfigSheet = true }
                                .testTag("open_installment_config_button"),
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Repeat,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = if (safeStart > 1) {
                                                "Parcelas $safeStart/$previewCount até $previewCount/$previewCount ($remainingCount restantes)"
                                            } else {
                                                "${previewCount}x • ${installmentFrequency.labelPt}"
                                            },
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                        Text(
                                            text = if (safeStart > 1) {
                                                "Frequência: ${installmentFrequency.labelPt} • Toque para ajustar"
                                            } else {
                                                "Começar na parcela $safeStart • Toque para configurar"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Tune,
                                        contentDescription = "Configurar repetição",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "Configurar",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = amountIsTotal,
                                onClick = { amountIsTotal = true },
                                label = { Text("Valor total (dividir)") },
                                modifier = Modifier.testTag("installment_mode_total")
                            )
                            FilterChip(
                                selected = !amountIsTotal,
                                onClick = { amountIsTotal = false },
                                label = { Text("Valor por parcela") },
                                modifier = Modifier.testTag("installment_mode_each")
                            )
                        }

                        val previewCents = BrazilianFormatters.parseBrlToCents(amountText)
                        if (previewCents != null && previewCents > 0L) {
                            val previewText = buildInstallmentPreviewText(
                                amountCents = previewCents,
                                startInstallment = safeStart,
                                totalInstallments = previewCount,
                                amountIsTotal = amountIsTotal
                            )
                            val willRebalance = wasOriginallyInstallment && (
                                amountIsTotal ||
                                    previewCount != (initialTransaction?.installmentTotal ?: 0) ||
                                    safeStart != (initialTransaction?.installmentIndex ?: 1) ||
                                    installmentFrequency != RecurrenceFrequency.MONTHLY
                                )
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text(
                                        text = previewText,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    if (willRebalance) {
                                        Text(
                                            text = "Recalcula todas as parcelas da série mantendo o status de pagamento das existentes.",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                        )
                                    } else if (isEditing && !wasOriginallyInstallment) {
                                        Text(
                                            text = "Este lançamento será convertido em $remainingCount parcela(s) (${safeStart}/$previewCount até $previewCount/$previewCount).",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (isFromNotification && type != TransactionType.TRANSFER) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { saveAsMerchantRule = !saveAsMerchantRule }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = saveAsMerchantRule,
                            onCheckedChange = { saveAsMerchantRule = it }
                        )
                        Text(
                            text = "Lembrar categoria e conta para futuras notificações de '${description.take(28)}'",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            // Collapsible "Mais detalhes" section for faster simple entries
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { showMoreOptions = !showMoreOptions }
                    .testTag("toggle_more_tx_options"),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Mais detalhes",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = if (launchNature == LaunchNature.FIXED) {
                                "Periodicidade, vencimento, efetivação, orçamento e tags"
                            } else {
                                "Vencimento, efetivação, orçamento, tags e observações"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(
                        imageVector = if (showMoreOptions) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                        contentDescription = null
                    )
                }
            }

            AnimatedVisibility(visible = showMoreOptions) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (launchNature == LaunchNature.FIXED && type != TransactionType.TRANSFER) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Periodicidade da série fixa", style = MaterialTheme.typography.labelLarge)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                listOf(
                                    RecurrenceFrequency.MONTHLY,
                                    RecurrenceFrequency.WEEKLY,
                                    RecurrenceFrequency.BIMONTHLY,
                                    RecurrenceFrequency.QUARTERLY,
                                    RecurrenceFrequency.YEARLY
                                ).forEach { freq ->
                                    FilterChip(
                                        selected = fixedFrequency == freq,
                                        onClick = { fixedFrequency = freq },
                                        label = { Text(freq.labelPt) },
                                        modifier = Modifier.testTag("fixed_freq_${freq.name.lowercase()}")
                                    )
                                }
                            }
                        }
                    }

                    BrDateField(
                        value = dueDateText,
                        onValueChange = { dueDateText = it; errorMessage = null },
                        label = "Data de vencimento / fatura",
                        calendarButtonTestTag = "tx_due_date_calendar_button",
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("tx_due_date_input")
                    )

                    // Budget dropdown (for expenses)
                    if (type == TransactionType.EXPENSE && budgets.isNotEmpty()) {
                        BudgetDropdownField(
                            budgets = budgets,
                            selectedBudgetId = selectedBudgetId,
                            onSelect = { selectedBudgetId = it }
                        )
                    }

                    // Settlement Switch (Efetivada vs Pendente)
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (isSettled) "Efetivada (Paga / Recebida)" else "Pendente (Não efetivada)",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = "Controla filtros de efetivadas/pendentes em Relatórios e PDF",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Switch(
                                    checked = isSettled,
                                    onCheckedChange = { isSettled = it },
                                    modifier = Modifier.testTag("tx_settled_switch")
                                )
                            }
                            if (isSettled) {
                                BrDateField(
                                    value = settledDateText,
                                    onValueChange = { settledDateText = it; errorMessage = null },
                                    label = "Data de efetivação",
                                    shapeRadiusDp = 12,
                                    calendarButtonTestTag = "tx_settled_date_calendar_button",
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }

                    // Tags section
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Tags", style = MaterialTheme.typography.labelLarge)
                        if (availableTags.isNotEmpty()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                availableTags.forEach { ts ->
                                    val isSelected = selectedTags.contains(ts.tag.name)
                                    FilterChip(
                                        selected = isSelected,
                                        onClick = {
                                            selectedTags = if (isSelected) {
                                                selectedTags - ts.tag.name
                                            } else {
                                                selectedTags + ts.tag.name
                                            }
                                        },
                                        label = { Text("#${ts.tag.name}") }
                                    )
                                }
                            }
                        }
                        OutlinedTextField(
                            value = extraTagsText,
                            onValueChange = { extraTagsText = it },
                            label = { Text("Novas tags (separadas por vírgula)") },
                            placeholder = { Text("Ex.: viagem, reembolso") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    // Notes
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Observações (opcional)") },
                        maxLines = 3,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            errorMessage?.let { err ->
                Text(
                    text = err,
                    style = MaterialTheme.typography.bodySmall,
                    color = ExpenseCoral
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Cancelar")
                }
                Button(
                    onClick = {
                        val cents = BrazilianFormatters.parseBrlToCents(amountText)
                        val epochDay = BrazilianFormatters.parseDateBrToEpochDay(dateText)
                        val dueEpochDay = BrazilianFormatters.parseDateBrToEpochDay(dueDateText)
                        val settledEpochDay = if (isSettled) BrazilianFormatters.parseDateBrToEpochDay(settledDateText) else null
                        val instCount = if (launchNature == LaunchNature.INSTALLMENT) {
                            installmentsText.toIntOrNull() ?: 0
                        } else 1
                        val trimmedDesc = description.trim()
                        when {
                            cents == null || cents <= 0L -> errorMessage = "Informe um valor maior que R$ 0,00."
                            trimmedDesc.isEmpty() -> errorMessage = "Informe uma descrição para a transação."
                            sourceAccountId == 0L -> errorMessage = "Selecione uma conta válida."
                            type == TransactionType.TRANSFER && (destinationAccountId == null || destinationAccountId == sourceAccountId) ->
                                errorMessage = "Escolha uma conta de destino diferente da origem."
                            epochDay == null -> errorMessage = "Data de lançamento inválida (use DD/MM/AAAA)."
                            dueEpochDay == null -> errorMessage = "Data de vencimento inválida (use DD/MM/AAAA)."
                            isSettled && settledEpochDay == null -> errorMessage = "Data de efetivação inválida (use DD/MM/AAAA)."
                            launchNature == LaunchNature.INSTALLMENT && instCount !in 2..60 ->
                                errorMessage = "Informe entre 2 e 60 parcelas."
                            else -> {
                                val combinedTags = selectedTags + BrazilianFormatters.parseTagsCsv(extraTagsText)
                                val builtTx = TransactionEntity(
                                    id = initialTransaction?.id ?: 0L,
                                    description = trimmedDesc,
                                    amountCents = cents,
                                    type = type,
                                    epochDay = epochDay,
                                    dueEpochDay = dueEpochDay,
                                    isSettled = isSettled,
                                    settledEpochDay = settledEpochDay,
                                    launchNature = launchNature,
                                    installmentIndex = initialTransaction?.installmentIndex,
                                    installmentTotal = initialTransaction?.installmentTotal,
                                    sourceAccountId = sourceAccountId,
                                    destinationAccountId = if (type == TransactionType.TRANSFER) destinationAccountId else null,
                                    categoryId = if (type == TransactionType.TRANSFER) null else selectedCategoryId,
                                    subcategoryId = if (type == TransactionType.TRANSFER) null else selectedSubcategoryId,
                                    budgetId = if (type == TransactionType.EXPENSE) selectedBudgetId else null,
                                    billId = initialTransaction?.billId,
                                    recurrenceId = initialTransaction?.recurrenceId,
                                    tagsCsv = BrazilianFormatters.encodeTagsCsv(combinedTags),
                                    notes = notes.trim(),
                                    createdAtMillis = initialTransaction?.createdAtMillis ?: System.currentTimeMillis()
                                )
                                val safeStart = if (launchNature == LaunchNature.INSTALLMENT) {
                                    startInstallment.coerceIn(1, instCount.coerceAtLeast(1))
                                } else 1
                                val effectiveFrequency = if (launchNature == LaunchNature.INSTALLMENT) {
                                    installmentFrequency
                                } else {
                                    fixedFrequency
                                }
                                val requiresSeriesRebalance = wasOriginallyInstallment &&
                                    launchNature == LaunchNature.INSTALLMENT &&
                                    (
                                        amountIsTotal ||
                                            instCount != (initialTransaction?.installmentTotal ?: 1) ||
                                            safeStart != (initialTransaction?.installmentIndex ?: 1) ||
                                            installmentFrequency != RecurrenceFrequency.MONTHLY
                                        )
                                if (isSeriesItem && launchNature == initialTransaction.launchNature && !requiresSeriesRebalance) {
                                    pendingSeriesSaveTx = builtTx
                                } else {
                                    onSave(
                                        builtTx,
                                        safeStart,
                                        instCount,
                                        amountIsTotal,
                                        effectiveFrequency,
                                        saveAsMerchantRule,
                                        if (requiresSeriesRebalance) SeriesEditScope.ALL else SeriesEditScope.ONLY_THIS
                                    )
                                }
                            }
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("save_transaction_button")
                ) {
                    Text("Salvar")
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }

    if (showInstallmentConfigSheet) {
        val currentTotal = (installmentsText.toIntOrNull() ?: 2).coerceIn(2, 60)
        InstallmentConfigModalSheet(
            initialStartInstallment = startInstallment.coerceIn(1, currentTotal),
            initialTotalInstallments = currentTotal,
            initialFrequency = installmentFrequency,
            initialAmountIsTotal = amountIsTotal,
            amountCents = BrazilianFormatters.parseBrlToCents(amountText),
            onConfirm = { newStart, newTotal, newFreq, newAmountIsTotal ->
                startInstallment = newStart
                installmentsText = newTotal.toString()
                installmentFrequency = newFreq
                amountIsTotal = newAmountIsTotal
                showInstallmentConfigSheet = false
            },
            onDismiss = { showInstallmentConfigSheet = false }
        )
    }

    if (showInlineCategoryDialog) {
        val defaultScope = if (type == TransactionType.INCOME) CategoryScope.INCOME else CategoryScope.EXPENSE
        CategoryEditorDialog(
            initial = null,
            defaultScope = defaultScope,
            onSave = { newCat ->
                onCreateCategoryInline(newCat) { createdId ->
                    selectedCategoryId = createdId
                    selectedSubcategoryId = null
                }
                showInlineCategoryDialog = false
            },
            onDismiss = { showInlineCategoryDialog = false }
        )
    }

    if (showInlineSubcategoryDialog && selectedCategoryId != null) {
        val catName = categories.find { it.id == selectedCategoryId }?.name ?: "Categoria"
        SubcategoryEditorDialog(
            categoryId = selectedCategoryId!!,
            categoryName = catName,
            onSave = { newSub ->
                onCreateSubcategoryInline(newSub) { createdSubId ->
                    selectedSubcategoryId = createdSubId
                }
                showInlineSubcategoryDialog = false
            },
            onDismiss = { showInlineSubcategoryDialog = false }
        )
    }

    pendingSeriesSaveTx?.let { draftTx ->
        val kindLabel = if (draftTx.launchNature == LaunchNature.FIXED) "fixo" else "parcelado"
        SeriesScopeSelectionDialog(
            title = "Aplicar alteração em qual escopo?",
            description = "Este é um lançamento $kindLabel. Escolha onde aplicar '${draftTx.description}' (${BrazilianFormatters.formatBrl(draftTx.amountCents)}):",
            isDestructive = false,
            onSelectScope = { scope ->
                pendingSeriesSaveTx = null
                onSave(
                    draftTx,
                    startInstallment,
                    1,
                    amountIsTotal,
                    fixedFrequency,
                    saveAsMerchantRule,
                    scope
                )
            },
            onDismiss = { pendingSeriesSaveTx = null }
        )
    }

    if (showDeleteConfirm && initialTransaction != null && onDelete != null) {
        if (isSeriesItem) {
            val kindLabel = if (initialTransaction.launchNature == LaunchNature.FIXED) "fixo" else "parcelado"
            SeriesScopeSelectionDialog(
                title = "Excluir lançamento $kindLabel",
                description = "Escolha o escopo da exclusão para '${initialTransaction.description}' (${BrazilianFormatters.formatBrl(initialTransaction.amountCents)}):",
                isDestructive = true,
                onSelectScope = { scope ->
                    showDeleteConfirm = false
                    onDelete(initialTransaction, scope)
                },
                onDismiss = { showDeleteConfirm = false }
            )
        } else {
            ConfirmDeleteDialog(
                title = "Excluir transação?",
                message = "Deseja remover '${initialTransaction.description}' (${BrazilianFormatters.formatBrl(initialTransaction.amountCents)})? O saldo das contas será recalculado automaticamente.",
                onConfirm = {
                    showDeleteConfirm = false
                    onDelete(initialTransaction, SeriesEditScope.ONLY_THIS)
                },
                onDismiss = { showDeleteConfirm = false }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountDropdownField(
    label: String,
    accounts: List<AccountEntity>,
    selectedAccountId: Long?,
    onSelect: (Long) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val selectedAcc = accounts.find { it.id == selectedAccountId }
    val selectedName = selectedAcc?.name ?: "Selecione uma conta"

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded }
    ) {
        OutlinedTextField(
            value = selectedName,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                .fillMaxWidth()
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            accounts.forEach { acc ->
                DropdownMenuItem(
                    text = { Text("${acc.name} (${acc.type.labelPt})") },
                    onClick = {
                        onSelect(acc.id)
                        expanded = false
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoryDropdownField(
    categories: List<CategoryEntity>,
    selectedCategoryId: Long?,
    onSelect: (Long?) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val selectedName = categories.find { it.id == selectedCategoryId }?.name ?: "Sem categoria"

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded }
    ) {
        OutlinedTextField(
            value = selectedName,
            onValueChange = {},
            readOnly = true,
            label = { Text("Categoria") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                .fillMaxWidth()
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            DropdownMenuItem(
                text = { Text("Sem categoria") },
                onClick = {
                    onSelect(null)
                    expanded = false
                }
            )
            categories.forEach { cat ->
                DropdownMenuItem(
                    text = { Text(cat.name) },
                    onClick = {
                        onSelect(cat.id)
                        expanded = false
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubcategoryDropdownField(
    subcategories: List<SubcategoryEntity>,
    selectedSubcategoryId: Long?,
    onSelect: (Long?) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val selectedName = subcategories.find { it.id == selectedSubcategoryId }?.name ?: "Sem subcategoria"

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded }
    ) {
        OutlinedTextField(
            value = selectedName,
            onValueChange = {},
            readOnly = true,
            label = { Text("Subcategoria") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                .fillMaxWidth()
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            DropdownMenuItem(
                text = { Text("Sem subcategoria") },
                onClick = {
                    onSelect(null)
                    expanded = false
                }
            )
            subcategories.forEach { sub ->
                DropdownMenuItem(
                    text = { Text(sub.name) },
                    onClick = {
                        onSelect(sub.id)
                        expanded = false
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BudgetDropdownField(
    budgets: List<BudgetEntity>,
    selectedBudgetId: Long?,
    onSelect: (Long?) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val selectedName = budgets.find { it.id == selectedBudgetId }?.name ?: "Nenhum orçamento"

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded }
    ) {
        OutlinedTextField(
            value = selectedName,
            onValueChange = {},
            readOnly = true,
            label = { Text("Orçamento (opcional)") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                .fillMaxWidth()
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            DropdownMenuItem(
                text = { Text("Nenhum orçamento") },
                onClick = {
                    onSelect(null)
                    expanded = false
                }
            )
            budgets.forEach { budget ->
                DropdownMenuItem(
                    text = { Text("${budget.name} (${BrazilianFormatters.formatBrl(budget.monthlyLimitCents)})") },
                    onClick = {
                        onSelect(budget.id)
                        expanded = false
                    }
                )
            }
        }
    }
}

private fun buildInstallmentPreviewText(
    amountCents: Long,
    startInstallment: Int,
    totalInstallments: Int,
    amountIsTotal: Boolean
): String {
    val safeTotal = totalInstallments.coerceIn(2, 60)
    val safeStart = startInstallment.coerceIn(1, safeTotal)
    val remainingCount = (safeTotal - safeStart + 1).coerceAtLeast(1)

    return if (amountIsTotal) {
        val parts = BrazilianFormatters.splitInstallments(amountCents, safeTotal)
        val firstSelected = parts[safeStart - 1]
        val rest = parts.last()
        if (safeStart == 1) {
            if (firstSelected != rest) {
                "1ª parcela ${BrazilianFormatters.formatBrl(firstSelected)} + ${safeTotal - 1}x de ${BrazilianFormatters.formatBrl(rest)}"
            } else {
                "${safeTotal}x de ${BrazilianFormatters.formatBrl(firstSelected)} (total ${BrazilianFormatters.formatBrl(amountCents)})"
            }
        } else {
            val remainingSum = parts.subList(safeStart - 1, safeTotal).sum()
            "$remainingCount parcelas ($safeStart/$safeTotal a $safeTotal/$safeTotal) de ${BrazilianFormatters.formatBrl(rest)} • Restante: ${BrazilianFormatters.formatBrl(remainingSum)}"
        }
    } else {
        if (safeStart == 1) {
            "${safeTotal}x de ${BrazilianFormatters.formatBrl(amountCents)} • Total: ${BrazilianFormatters.formatBrl(amountCents * safeTotal)}"
        } else {
            "$remainingCount parcelas ($safeStart/$safeTotal a $safeTotal/$safeTotal) de ${BrazilianFormatters.formatBrl(amountCents)} • Restante: ${BrazilianFormatters.formatBrl(amountCents * remainingCount)}"
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun InstallmentConfigModalSheet(
    initialStartInstallment: Int,
    initialTotalInstallments: Int,
    initialFrequency: RecurrenceFrequency,
    initialAmountIsTotal: Boolean,
    amountCents: Long?,
    onConfirm: (startInstallment: Int, totalInstallments: Int, frequency: RecurrenceFrequency, amountIsTotal: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var total by remember { mutableIntStateOf(initialTotalInstallments.coerceIn(2, 60)) }
    var start by remember { mutableIntStateOf(initialStartInstallment.coerceIn(1, total)) }
    var frequency by remember { mutableStateOf(initialFrequency) }
    var freqExpanded by remember { mutableStateOf(false) }
    var amountIsTotal by remember { mutableStateOf(initialAmountIsTotal) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Configurar repetição",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold
            )

            // 1. Começar na parcela (stepper ⌄  1  ⌃)
            InstallmentStepperRow(
                icon = Icons.Outlined.PlayArrow,
                label = "Começar na parcela",
                value = start,
                minValue = 1,
                maxValue = total,
                onValueChange = { start = it },
                testTagPrefix = "installment_start"
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // 2. Total de parcelas (stepper ⌄  2  ⌃)
            InstallmentStepperRow(
                icon = Icons.Outlined.Repeat,
                label = "Total de parcelas",
                value = total,
                minValue = 2,
                maxValue = 60,
                onValueChange = { newTotal ->
                    total = newTotal
                    if (start > newTotal) start = newTotal
                },
                testTagPrefix = "installment_total"
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // 3. Frequência (dropdown Mensal / Semanal / Bimestral / Trimestral / Anual)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.EventRepeat,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = "Frequência",
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
                ExposedDropdownMenuBox(
                    expanded = freqExpanded,
                    onExpandedChange = { freqExpanded = !freqExpanded }
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .testTag("installment_frequency_dropdown")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = frequency.labelPt,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Icon(
                                imageVector = Icons.Filled.KeyboardArrowDown,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    ExposedDropdownMenu(
                        expanded = freqExpanded,
                        onDismissRequest = { freqExpanded = false }
                    ) {
                        RecurrenceFrequency.entries.forEach { freq ->
                            DropdownMenuItem(
                                text = { Text(freq.labelPt) },
                                onClick = {
                                    frequency = freq
                                    freqExpanded = false
                                }
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // 4. Modo do valor (Valor total vs Valor por parcela)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "O valor digitado corresponde a:",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = amountIsTotal,
                        onClick = { amountIsTotal = true },
                        label = { Text("Valor total (dividir)") },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = !amountIsTotal,
                        onClick = { amountIsTotal = false },
                        label = { Text("Valor por parcela") },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            if (amountCents != null && amountCents > 0L) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                ) {
                    Text(
                        text = buildInstallmentPreviewText(
                            amountCents = amountCents,
                            startInstallment = start,
                            totalInstallments = total,
                            amountIsTotal = amountIsTotal
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onDismiss) {
                    Text("Cancelar")
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = { onConfirm(start, total, frequency, amountIsTotal) },
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier.testTag("installment_config_confirm")
                ) {
                    Text("Concluído")
                }
            }
        }
    }
}

@Composable
private fun InstallmentStepperRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: Int,
    minValue: Int,
    maxValue: Int,
    onValueChange: (Int) -> Unit,
    testTagPrefix: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            IconButton(
                onClick = { if (value > minValue) onValueChange(value - 1) },
                enabled = value > minValue,
                modifier = Modifier
                    .size(38.dp)
                    .testTag("${testTagPrefix}_dec")
            ) {
                Icon(
                    imageVector = Icons.Filled.KeyboardArrowDown,
                    contentDescription = "Diminuir $label",
                    tint = if (value > minValue) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                )
            }
            Text(
                text = value.toString(),
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = PlusJakartaSansFamily,
                    fontFeatureSettings = "tnum"
                ),
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .width(34.dp)
                    .testTag("${testTagPrefix}_value")
            )
            IconButton(
                onClick = { if (value < maxValue) onValueChange(value + 1) },
                enabled = value < maxValue,
                modifier = Modifier
                    .size(38.dp)
                    .testTag("${testTagPrefix}_inc")
            ) {
                Icon(
                    imageVector = Icons.Filled.KeyboardArrowUp,
                    contentDescription = "Aumentar $label",
                    tint = if (value < maxValue) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                )
            }
        }
    }
}

