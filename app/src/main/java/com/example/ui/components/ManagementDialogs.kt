package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.AccountEntity
import com.example.data.model.AccountType
import com.example.data.model.BudgetEntity
import com.example.data.model.CardBrand
import com.example.data.model.CategoryEntity
import com.example.data.model.CategoryScope
import com.example.data.model.RecurrenceEntity
import com.example.data.model.RecurrenceFrequency
import com.example.data.model.SubcategoryEntity
import com.example.data.model.TagEntity
import com.example.data.model.TransactionType
import com.example.ui.theme.ExpenseCoral
import com.example.ui.theme.PresetColorPalette
import com.example.util.BrazilianFormatters

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountEditorDialog(
    initial: AccountEntity?,
    onSave: (AccountEntity) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var type by remember { mutableStateOf(initial?.type ?: AccountType.CHECKING_PIX) }
    var typeExpanded by remember { mutableStateOf(false) }
    var cardBrand by remember {
        mutableStateOf(
            initial?.cardBrand ?: if (type == AccountType.CREDIT_CARD) CardBrand.NUBANK else CardBrand.NONE
        )
    }
    var creditLimitText by remember {
        mutableStateOf(
            if (initial == null || initial.creditLimitCents == 0L) "" else BrazilianFormatters.centsToInputText(initial.creditLimitCents)
        )
    }
    var closingDayText by remember { mutableStateOf(initial?.closingDay?.toString() ?: "") }
    var dueDayText by remember { mutableStateOf(initial?.dueDay?.toString() ?: "") }
    var cardLast4 by remember { mutableStateOf(initial?.cardLast4 ?: "") }
    var excludeFromBudget by remember { mutableStateOf(initial?.excludeFromBudget ?: false) }
    var billingPixKey by remember { mutableStateOf(initial?.billingPixKey ?: "") }
    var billingBeneficiaryName by remember { mutableStateOf(initial?.billingBeneficiaryName ?: "") }
    var billingHolderName by remember { mutableStateOf(initial?.billingHolderName ?: "") }
    var initialBalanceText by remember {
        mutableStateOf(
            if (initial == null || initial.initialBalanceCents == 0L) "" else BrazilianFormatters.centsToInputText(initial.initialBalanceCents)
        )
    }
    var institution by remember { mutableStateOf(initial?.institution ?: "") }
    var colorHex by remember { mutableStateOf(initial?.colorHex ?: PresetColorPalette.first()) }
    var error by remember { mutableStateOf<String?>(null) }

    val cardBrands = remember { CardBrand.entries.filter { it != CardBrand.NONE } }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Nova Conta / Cartão" else "Editar Conta / Cartão") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ExposedDropdownMenuBox(
                    expanded = typeExpanded,
                    onExpandedChange = { typeExpanded = !typeExpanded }
                ) {
                    OutlinedTextField(
                        value = type.labelPt,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Tipo de conta") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = typeExpanded) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = typeExpanded, onDismissRequest = { typeExpanded = false }) {
                        AccountType.entries.forEach { t ->
                            DropdownMenuItem(
                                text = { Text(t.labelPt) },
                                onClick = {
                                    type = t
                                    if (t == AccountType.CREDIT_CARD && cardBrand == CardBrand.NONE) {
                                        cardBrand = CardBrand.NUBANK
                                        colorHex = CardBrand.NUBANK.brandColorHex
                                    } else if (t != AccountType.CREDIT_CARD) {
                                        cardBrand = CardBrand.NONE
                                    }
                                    typeExpanded = false
                                }
                            )
                        }
                    }
                }

                // Credit Card specific options: Brazilian Bank Brands, Limit, Closing & Due day
                if (type == AccountType.CREDIT_CARD) {
                    Text("Banco / Bandeira do Cartão", style = MaterialTheme.typography.labelMedium)
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(cardBrands) { brand ->
                            val selected = cardBrand == brand
                            Surface(
                                modifier = Modifier
                                    .width(86.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        cardBrand = brand
                                        colorHex = brand.brandColorHex
                                        if (name.isBlank() && brand != CardBrand.GENERIC) {
                                            name = brand.labelPt
                                        }
                                        if (institution.isBlank() && brand != CardBrand.GENERIC) {
                                            institution = brand.labelPt
                                        }
                                    }
                                    .testTag("card_brand_${brand.name.lowercase()}"),
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) Color(brand.brandColorHex).copy(alpha = 0.14f)
                                else MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) Color(brand.brandColorHex) else MaterialTheme.colorScheme.outlineVariant
                                )
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    CardBrandIconPreview(brand = brand, size = 34.dp)
                                    Text(
                                        text = brand.labelPt,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; error = null },
                    label = { Text(if (type == AccountType.CREDIT_CARD) "Nome do cartão" else "Nome da conta") },
                    placeholder = { Text(if (type == AccountType.CREDIT_CARD) "Ex.: Nubank, Inter" else "Ex.: Minha Conta Corrente") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("account_name_input")
                )

                if (type == AccountType.CREDIT_CARD) {
                    OutlinedTextField(
                        value = creditLimitText,
                        onValueChange = { creditLimitText = it; error = null },
                        label = { Text("Limite de crédito (R$)") },
                        prefix = { Text("R$ ") },
                        placeholder = { Text("40.000,00") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("card_limit_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = closingDayText,
                            onValueChange = { closingDayText = it.filter(Char::isDigit).take(2); error = null },
                            label = { Text("Fechamento (dia)") },
                            placeholder = { Text("1") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("card_closing_day_input")
                        )
                        OutlinedTextField(
                            value = dueDayText,
                            onValueChange = { dueDayText = it.filter(Char::isDigit).take(2); error = null },
                            label = { Text("Vencimento (dia)") },
                            placeholder = { Text("8") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("card_due_day_input")
                        )
                    }

                    OutlinedTextField(
                        value = cardLast4,
                        onValueChange = { cardLast4 = it.filter(Char::isDigit).take(4); error = null },
                        label = { Text("Final do cartão (4 dígitos, opcional)") },
                        placeholder = { Text("Ex: 4406") },
                        supportingText = { Text("Usado para associar notificações do banco automaticamente") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("card_last4_input")
                    )

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                    Text(
                                        text = "Cartão de terceiro",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = "Não somar na Economia Mensal, Orçamentos nem Relatórios gerais",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = excludeFromBudget,
                                    onCheckedChange = { excludeFromBudget = it },
                                    modifier = Modifier.testTag("card_exclude_budget_switch")
                                )
                            }

                            if (excludeFromBudget || billingPixKey.isNotBlank()) {
                                OutlinedTextField(
                                    value = billingHolderName,
                                    onValueChange = { billingHolderName = it },
                                    label = { Text("Titular / Devedor (opcional)") },
                                    placeholder = { Text("Ex: Maria Silva") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("card_holder_name_input")
                                )
                                OutlinedTextField(
                                    value = billingPixKey,
                                    onValueChange = { billingPixKey = it },
                                    label = { Text("Chave Pix de cobrança (opcional)") },
                                    placeholder = { Text("CPF, e-mail, celular ou chave aleatória") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("card_pix_key_input")
                                )
                                OutlinedTextField(
                                    value = billingBeneficiaryName,
                                    onValueChange = { billingBeneficiaryName = it },
                                    label = { Text("Nome do recebedor Pix (opcional)") },
                                    placeholder = { Text("Seu nome como aparece no Pix") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("card_pix_beneficiary_input")
                                )
                            }
                        }
                    }
                } else {
                    OutlinedTextField(
                        value = initialBalanceText,
                        onValueChange = { initialBalanceText = it; error = null },
                        label = { Text("Saldo inicial (R$)") },
                        prefix = { Text("R$ ") },
                        placeholder = { Text("0,00") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("account_balance_input")
                    )
                }

                OutlinedTextField(
                    value = institution,
                    onValueChange = { institution = it },
                    label = { Text("Instituição / Banco (opcional)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Cor", style = MaterialTheme.typography.labelMedium)
                ColorPickerRow(selectedColorHex = colorHex, onColorSelected = { colorHex = it })
                error?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = ExpenseCoral) }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val balanceCents = if (initialBalanceText.isBlank()) 0L else BrazilianFormatters.parseBrlToCents(initialBalanceText)
                    val limitCents = if (type == AccountType.CREDIT_CARD) {
                        if (creditLimitText.isBlank()) 0L else BrazilianFormatters.parseBrlToCents(creditLimitText)
                    } else 0L
                    val closeDay = if (type == AccountType.CREDIT_CARD && closingDayText.isNotBlank()) closingDayText.toIntOrNull() else null
                    val dueDay = if (type == AccountType.CREDIT_CARD && dueDayText.isNotBlank()) dueDayText.toIntOrNull() else null
                    val cleanLast4 = if (type == AccountType.CREDIT_CARD) cardLast4.filter(Char::isDigit).take(4) else ""

                    when {
                        name.trim().isEmpty() -> error = "Informe o nome da conta ou cartão."
                        balanceCents == null -> error = "Saldo inicial inválido."
                        limitCents == null || limitCents < 0L -> error = "Limite de crédito inválido."
                        type == AccountType.CREDIT_CARD && (limitCents == 0L) -> error = "Informe o limite do cartão em R$."
                        closeDay != null && closeDay !in 1..31 -> error = "Dia de fechamento deve ser entre 1 e 31."
                        dueDay != null && dueDay !in 1..31 -> error = "Dia de vencimento deve ser entre 1 e 31."
                        type == AccountType.CREDIT_CARD && (closeDay == null || dueDay == null) ->
                            error = "Informe o dia de fechamento e o dia de vencimento da fatura."
                        cleanLast4.isNotEmpty() && cleanLast4.length != 4 ->
                            error = "Informe exatamente 4 dígitos para o final do cartão (ou deixe em branco)."
                        else -> {
                            val iconKey = when (type) {
                                AccountType.CHECKING_PIX -> "pix"
                                AccountType.CREDIT_CARD -> "credit_card"
                                AccountType.CASH -> "wallet"
                                AccountType.SAVINGS -> "savings"
                                AccountType.INVESTMENT -> "trending_up"
                            }
                            onSave(
                                AccountEntity(
                                    id = initial?.id ?: 0L,
                                    name = name.trim(),
                                    type = type,
                                    initialBalanceCents = if (type == AccountType.CREDIT_CARD) (initial?.initialBalanceCents ?: 0L) else balanceCents,
                                    colorHex = colorHex,
                                    iconKey = iconKey,
                                    institution = institution.trim(),
                                    active = true,
                                    sortOrder = initial?.sortOrder ?: 10,
                                    creditLimitCents = limitCents,
                                    closingDay = closeDay,
                                    dueDay = dueDay,
                                    cardBrand = if (type == AccountType.CREDIT_CARD) cardBrand else CardBrand.NONE,
                                    excludeFromBudget = if (type == AccountType.CREDIT_CARD) excludeFromBudget else false,
                                    cardLast4 = cleanLast4,
                                    billingPixKey = if (type == AccountType.CREDIT_CARD) billingPixKey.trim() else "",
                                    billingBeneficiaryName = if (type == AccountType.CREDIT_CARD) billingBeneficiaryName.trim() else "",
                                    billingHolderName = if (type == AccountType.CREDIT_CARD) billingHolderName.trim() else ""
                                )
                            )
                        }
                    }
                },
                modifier = Modifier.testTag("save_account_button")
            ) {
                Text("Salvar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoryEditorDialog(
    initial: CategoryEntity?,
    defaultScope: CategoryScope = CategoryScope.EXPENSE,
    onSave: (CategoryEntity) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var scope by remember { mutableStateOf(initial?.scope ?: defaultScope) }
    var iconKey by remember { mutableStateOf(initial?.iconKey ?: "shopping_cart") }
    var colorHex by remember { mutableStateOf(initial?.colorHex ?: PresetColorPalette[1]) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Nova Categoria" else "Editar Categoria") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; error = null },
                    label = { Text("Nome da categoria") },
                    placeholder = { Text("Ex.: Alimentação, Carro, Rendimentos") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("category_name_input")
                )
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    CategoryScope.entries.forEachIndexed { idx, s ->
                        SegmentedButton(
                            selected = scope == s,
                            onClick = { scope = s },
                            shape = SegmentedButtonDefaults.itemShape(index = idx, count = CategoryScope.entries.size)
                        ) {
                            Text(s.labelPt, maxLines = 1)
                        }
                    }
                }
                Text("Ícone", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(IconRegistry.categoryIconKeys) { key ->
                        val selected = key == iconKey
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (selected) Color(colorHex).copy(alpha = 0.2f)
                                    else MaterialTheme.colorScheme.surfaceVariant
                                )
                                .border(
                                    width = if (selected) 2.dp else 0.dp,
                                    color = if (selected) Color(colorHex) else Color.Transparent,
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .clickable { iconKey = key },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = IconRegistry.iconFor(key),
                                contentDescription = key,
                                tint = if (selected) Color(colorHex) else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
                Text("Cor", style = MaterialTheme.typography.labelMedium)
                ColorPickerRow(selectedColorHex = colorHex, onColorSelected = { colorHex = it })
                error?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = ExpenseCoral) }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.trim().isEmpty()) {
                        error = "Informe o nome da categoria."
                    } else {
                        onSave(
                            CategoryEntity(
                                id = initial?.id ?: 0L,
                                name = name.trim(),
                                scope = scope,
                                colorHex = colorHex,
                                iconKey = iconKey
                            )
                        )
                    }
                },
                modifier = Modifier.testTag("save_category_button")
            ) {
                Text("Salvar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@Composable
fun SubcategoryEditorDialog(
    categoryId: Long,
    categoryName: String,
    initial: SubcategoryEntity? = null,
    onSave: (SubcategoryEntity) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Nova Subcategoria" else "Editar Subcategoria") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Categoria: $categoryName",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; error = null },
                    label = { Text("Nome da subcategoria") },
                    placeholder = { Text("Ex.: Mercado, Streaming, Combustível") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("subcategory_name_input")
                )
                error?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = ExpenseCoral) }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.trim().isEmpty()) {
                        error = "Informe o nome da subcategoria."
                    } else {
                        onSave(
                            SubcategoryEntity(
                                id = initial?.id ?: 0L,
                                categoryId = categoryId,
                                name = name.trim()
                            )
                        )
                    }
                },
                modifier = Modifier.testTag("save_subcategory_button")
            ) {
                Text("Salvar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecurrenceEditorDialog(
    initial: RecurrenceEntity?,
    accounts: List<AccountEntity>,
    categories: List<CategoryEntity>,
    budgets: List<BudgetEntity>,
    onSave: (RecurrenceEntity) -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var type by remember { mutableStateOf(initial?.type ?: TransactionType.EXPENSE) }
    var amountText by remember {
        mutableStateOf(initial?.let { BrazilianFormatters.centsToInputText(it.amountCents) } ?: "")
    }
    var sourceAccountId by remember { mutableStateOf(initial?.sourceAccountId ?: accounts.firstOrNull()?.id ?: 0L) }
    var destinationAccountId by remember {
        mutableStateOf(initial?.destinationAccountId ?: accounts.firstOrNull { it.id != sourceAccountId }?.id)
    }
    var categoryId by remember { mutableStateOf(initial?.categoryId) }
    var budgetId by remember { mutableStateOf(initial?.budgetId) }
    var frequency by remember { mutableStateOf(initial?.frequency ?: RecurrenceFrequency.MONTHLY) }
    var freqExpanded by remember { mutableStateOf(false) }
    var nextRunText by remember {
        mutableStateOf(
            BrazilianFormatters.formatDateBr(
                initial?.nextRunEpochDay ?: BrazilianFormatters.currentEpochDay()
            )
        )
    }
    var tagsText by remember { mutableStateOf(initial?.tagsCsv ?: "fixo") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Nova Transação Recorrente" else "Editar Recorrência") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    TransactionType.entries.forEachIndexed { idx, t ->
                        SegmentedButton(
                            selected = type == t,
                            onClick = { type = t },
                            shape = SegmentedButtonDefaults.itemShape(index = idx, count = TransactionType.entries.size)
                        ) {
                            Text(t.labelPt, maxLines = 1)
                        }
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it; error = null },
                    label = { Text("Título") },
                    placeholder = { Text("Ex.: Salário mensal, Academia") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("recurrence_title_input")
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it; error = null },
                    label = { Text("Valor (R$)") },
                    prefix = { Text("R$ ") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("recurrence_amount_input")
                )
                ExposedDropdownMenuBox(
                    expanded = freqExpanded,
                    onExpandedChange = { freqExpanded = !freqExpanded }
                ) {
                    OutlinedTextField(
                        value = frequency.labelPt,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Periodicidade") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = freqExpanded) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = freqExpanded, onDismissRequest = { freqExpanded = false }) {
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
                BrDateField(
                    value = nextRunText,
                    onValueChange = { nextRunText = it; error = null },
                    label = "Próximo lançamento",
                    modifier = Modifier.fillMaxWidth()
                )
                AccountDropdownField(
                    label = if (type == TransactionType.INCOME) "Conta de entrada" else "Conta de origem",
                    accounts = accounts,
                    selectedAccountId = sourceAccountId,
                    onSelect = { sourceAccountId = it }
                )
                if (type == TransactionType.TRANSFER) {
                    AccountDropdownField(
                        label = "Conta de destino",
                        accounts = accounts,
                        selectedAccountId = destinationAccountId,
                        onSelect = { destinationAccountId = it }
                    )
                } else {
                    CategoryDropdownField(
                        categories = categories,
                        selectedCategoryId = categoryId,
                        onSelect = { categoryId = it }
                    )
                }
                if (type == TransactionType.EXPENSE && budgets.isNotEmpty()) {
                    BudgetDropdownField(
                        budgets = budgets,
                        selectedBudgetId = budgetId,
                        onSelect = { budgetId = it }
                    )
                }
                OutlinedTextField(
                    value = tagsText,
                    onValueChange = { tagsText = it },
                    label = { Text("Tags (separadas por vírgula)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                error?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = ExpenseCoral) }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cents = BrazilianFormatters.parseBrlToCents(amountText)
                    val epoch = BrazilianFormatters.parseDateBrToEpochDay(nextRunText)
                    when {
                        title.trim().isEmpty() -> error = "Informe um título."
                        cents == null || cents <= 0L -> error = "Valor deve ser maior que R$ 0,00."
                        sourceAccountId == 0L -> error = "Selecione uma conta."
                        type == TransactionType.TRANSFER && (destinationAccountId == null || destinationAccountId == sourceAccountId) ->
                            error = "Escolha uma conta de destino diferente."
                        epoch == null -> error = "Use DD/MM/AAAA para a data."
                        else -> onSave(
                            RecurrenceEntity(
                                id = initial?.id ?: 0L,
                                title = title.trim(),
                                type = type,
                                amountCents = cents,
                                sourceAccountId = sourceAccountId,
                                destinationAccountId = if (type == TransactionType.TRANSFER) destinationAccountId else null,
                                categoryId = if (type == TransactionType.TRANSFER) null else categoryId,
                                budgetId = if (type == TransactionType.EXPENSE) budgetId else null,
                                tagsCsv = tagsText,
                                frequency = frequency,
                                nextRunEpochDay = epoch,
                                active = initial?.active ?: true
                            )
                        )
                    }
                },
                modifier = Modifier.testTag("save_recurrence_button")
            ) {
                Text("Salvar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@Composable
fun TagEditorDialog(
    initial: TagEntity?,
    onSave: (TagEntity) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var colorHex by remember { mutableStateOf(initial?.colorHex ?: PresetColorPalette[2]) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Nova Tag" else "Editar Tag") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; error = null },
                    label = { Text("Nome da tag") },
                    prefix = { Text("#") },
                    placeholder = { Text("Ex.: pix, viagem, celular carol") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tag_name_input")
                )
                Text("Cor", style = MaterialTheme.typography.labelMedium)
                ColorPickerRow(selectedColorHex = colorHex, onColorSelected = { colorHex = it })
                error?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = ExpenseCoral) }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val clean = name.trim().removePrefix("#")
                    if (clean.isEmpty()) {
                        error = "Informe o nome da tag."
                    } else {
                        onSave(
                            TagEntity(
                                id = initial?.id ?: 0L,
                                name = clean,
                                colorHex = colorHex
                            )
                        )
                    }
                },
                modifier = Modifier.testTag("save_tag_button")
            ) {
                Text("Salvar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}
