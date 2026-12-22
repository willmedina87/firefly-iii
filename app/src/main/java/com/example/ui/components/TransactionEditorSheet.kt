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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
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
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.AccountEntity
import com.example.data.model.AccountType
import com.example.data.model.BudgetEntity
import com.example.data.model.CategoryEntity
import com.example.data.model.CategoryScope
import com.example.data.model.LaunchNature
import com.example.data.model.SubcategoryEntity
import com.example.data.model.TagSummary
import com.example.data.model.TransactionEntity
import com.example.data.model.TransactionType
import com.example.ui.theme.ExpenseCoral
import com.example.util.BrazilianFormatters

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TransactionEditorSheet(
    initialTransaction: TransactionEntity?,
    initialType: TransactionType,
    accounts: List<AccountEntity>,
    categories: List<CategoryEntity>,
    subcategories: List<SubcategoryEntity>,
    budgets: List<BudgetEntity>,
    availableTags: List<TagSummary>,
    onCreateCategoryInline: (CategoryEntity, (Long) -> Unit) -> Unit,
    onCreateSubcategoryInline: (SubcategoryEntity, (Long) -> Unit) -> Unit,
    onSave: (TransactionEntity, Int) -> Unit,
    onDelete: ((TransactionEntity) -> Unit)?,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isEditing = initialTransaction != null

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
    var launchNature by remember { mutableStateOf(initialTransaction?.launchNature ?: LaunchNature.VARIABLE) }
    var installmentsText by remember {
        mutableStateOf((initialTransaction?.installmentTotal ?: 2).toString())
    }

    var selectedTags by remember {
        mutableStateOf(
            initialTransaction?.let { BrazilianFormatters.parseTagsCsv(it.tagsCsv) } ?: emptyList()
        )
    }
    var extraTagsText by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf(initialTransaction?.notes ?: "") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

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

            // Amount in BRL
            OutlinedTextField(
                value = amountText,
                onValueChange = { amountText = it; errorMessage = null },
                label = {
                    Text(
                        if (!isEditing && launchNature == LaunchNature.INSTALLMENT) {
                            "Valor de cada parcela (R$)"
                        } else {
                            "Valor (R$)"
                        }
                    )
                },
                prefix = { Text("R$ ") },
                placeholder = { Text("0,00") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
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

            // Budget dropdown (for expenses)
            if (type == TransactionType.EXPENSE && budgets.isNotEmpty()) {
                BudgetDropdownField(
                    budgets = budgets,
                    selectedBudgetId = selectedBudgetId,
                    onSelect = { selectedBudgetId = it }
                )
            }

            // Natureza: Variável / Fixa / Parcelada
            if (type != TransactionType.TRANSFER) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Tipo de lançamento", style = MaterialTheme.typography.labelLarge)
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        LaunchNature.entries.forEachIndexed { idx, nat ->
                            SegmentedButton(
                                selected = launchNature == nat,
                                onClick = { launchNature = nat },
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
                    if (!isEditing && launchNature == LaunchNature.INSTALLMENT) {
                        OutlinedTextField(
                            value = installmentsText,
                            onValueChange = { installmentsText = it.filter(Char::isDigit).take(2) },
                            label = { Text("Quantidade de parcelas (ex.: 2 a 48)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("tx_installments_input")
                        )
                    }
                }
            }

            // Launch date & Due date side-by-side
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = dateText,
                    onValueChange = {
                        dateText = it
                        errorMessage = null
                        maybeSyncCardDueDate(sourceAccountId, it)
                    },
                    label = { Text("Lançamento") },
                    placeholder = { Text("DD/MM/AAAA") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("tx_date_input")
                )
                OutlinedTextField(
                    value = dueDateText,
                    onValueChange = { dueDateText = it; errorMessage = null },
                    label = { Text("Vencimento") },
                    placeholder = { Text("DD/MM/AAAA") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("tx_due_date_input")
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
                        OutlinedTextField(
                            value = settledDateText,
                            onValueChange = { settledDateText = it; errorMessage = null },
                            label = { Text("Data de efetivação (DD/MM/AAAA)") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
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
                    placeholder = { Text("Ex.: celular carol, óculos") },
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
                        val instCount = if (!isEditing && launchNature == LaunchNature.INSTALLMENT) {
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
                            !isEditing && launchNature == LaunchNature.INSTALLMENT && instCount !in 2..60 ->
                                errorMessage = "Informe entre 2 e 60 parcelas."
                            else -> {
                                val combinedTags = selectedTags + BrazilianFormatters.parseTagsCsv(extraTagsText)
                                onSave(
                                    TransactionEntity(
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
                                    ),
                                    instCount
                                )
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

    if (showDeleteConfirm && initialTransaction != null && onDelete != null) {
        ConfirmDeleteDialog(
            title = "Excluir transação?",
            message = "Deseja remover '${initialTransaction.description}' (${BrazilianFormatters.formatBrl(initialTransaction.amountCents)})? O saldo das contas será recalculado automaticamente.",
            onConfirm = {
                showDeleteConfirm = false
                onDelete(initialTransaction)
            },
            onDismiss = { showDeleteConfirm = false }
        )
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
