package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.AccountEntity
import com.example.data.model.BillDisplay
import com.example.data.model.BillEntity
import com.example.data.model.BudgetEntity
import com.example.data.model.CategoryEntity
import com.example.data.model.PiggyBankEntity
import com.example.data.model.RecurrenceFrequency
import com.example.ui.theme.ExpenseCoral
import com.example.ui.theme.PresetColorPalette
import com.example.util.BrazilianFormatters

@Composable
fun BudgetEditorDialog(
    initial: BudgetEntity?,
    categories: List<CategoryEntity> = emptyList(),
    onSave: (BudgetEntity) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var limitText by remember {
        mutableStateOf(initial?.let { BrazilianFormatters.centsToInputText(it.monthlyLimitCents) } ?: "")
    }
    var selectedCategoryId by remember { mutableStateOf(initial?.categoryId) }
    var colorHex by remember { mutableStateOf(initial?.colorHex ?: PresetColorPalette.first()) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Novo Orçamento Mensal" else "Editar Orçamento") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; error = null },
                    label = { Text("Nome do orçamento") },
                    placeholder = { Text("Ex.: Alimentação, Lazer, Mercado") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("budget_name_input")
                )
                OutlinedTextField(
                    value = limitText,
                    onValueChange = { limitText = it; error = null },
                    label = { Text("Limite mensal (R$)") },
                    prefix = { Text("R$ ") },
                    placeholder = { Text("1.200,00") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("budget_limit_input")
                )
                if (categories.isNotEmpty()) {
                    CategoryDropdownField(
                        categories = categories,
                        selectedCategoryId = selectedCategoryId,
                        onSelect = { catId ->
                            selectedCategoryId = catId
                            if (name.isBlank() && catId != null) {
                                categories.find { it.id == catId }?.let {
                                    name = it.name
                                    colorHex = it.colorHex
                                }
                            }
                        }
                    )
                    Text(
                        text = "Vincular a uma categoria contabiliza automaticamente todas as despesas dela (inclusive notificações bancárias).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text("Cor", style = MaterialTheme.typography.labelMedium)
                ColorPickerRow(selectedColorHex = colorHex, onColorSelected = { colorHex = it })
                error?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = ExpenseCoral) }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cents = BrazilianFormatters.parseBrlToCents(limitText)
                    when {
                        name.trim().isEmpty() -> error = "Informe o nome do orçamento."
                        cents == null || cents <= 0L -> error = "Informe um limite maior que R$ 0,00."
                        else -> onSave(
                            BudgetEntity(
                                id = initial?.id ?: 0L,
                                name = name.trim(),
                                monthlyLimitCents = cents,
                                colorHex = colorHex,
                                active = true,
                                categoryId = selectedCategoryId
                            )
                        )
                    }
                },
                modifier = Modifier.testTag("save_budget_button")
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
fun PiggyBankEditorDialog(
    initial: PiggyBankEntity?,
    accounts: List<AccountEntity>,
    onSave: (PiggyBankEntity) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var targetText by remember {
        mutableStateOf(initial?.let { BrazilianFormatters.centsToInputText(it.targetAmountCents) } ?: "")
    }
    var currentText by remember {
        mutableStateOf(initial?.let { BrazilianFormatters.centsToInputText(it.currentAmountCents) } ?: "")
    }
    var accountId by remember { mutableStateOf(initial?.accountId ?: accounts.firstOrNull()?.id) }
    var targetDateText by remember {
        mutableStateOf(initial?.targetEpochDay?.let { BrazilianFormatters.formatDateBr(it) } ?: "")
    }
    var colorHex by remember { mutableStateOf(initial?.colorHex ?: PresetColorPalette[0]) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Novo Cofrinho (Meta)" else "Editar Cofrinho") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; error = null },
                    label = { Text("Nome da meta") },
                    placeholder = { Text("Ex.: Reserva de Emergência, Viagem") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("piggy_name_input")
                )
                OutlinedTextField(
                    value = targetText,
                    onValueChange = { targetText = it; error = null },
                    label = { Text("Valor alvo (R$)") },
                    prefix = { Text("R$ ") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("piggy_target_input")
                )
                OutlinedTextField(
                    value = currentText,
                    onValueChange = { currentText = it },
                    label = { Text("Já guardado (R$, opcional)") },
                    prefix = { Text("R$ ") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                if (accounts.isNotEmpty()) {
                    AccountDropdownField(
                        label = "Conta vinculada",
                        accounts = accounts,
                        selectedAccountId = accountId,
                        onSelect = { accountId = it }
                    )
                }
                BrDateField(
                    value = targetDateText,
                    onValueChange = { targetDateText = it },
                    label = "Data alvo (opcional)",
                    placeholder = "31/12/2027",
                    allowEmpty = true,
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
                    val targetCents = BrazilianFormatters.parseBrlToCents(targetText)
                    val currentCents = if (currentText.isBlank()) 0L else BrazilianFormatters.parseBrlToCents(currentText)
                    val targetEpoch = if (targetDateText.isBlank()) null else BrazilianFormatters.parseDateBrToEpochDay(targetDateText)
                    when {
                        name.trim().isEmpty() -> error = "Informe o nome da meta."
                        targetCents == null || targetCents <= 0L -> error = "Informe uma meta maior que R$ 0,00."
                        currentCents == null || currentCents < 0L -> error = "Valor inicial inválido."
                        targetDateText.isNotBlank() && targetEpoch == null -> error = "Use DD/MM/AAAA para a data alvo."
                        else -> onSave(
                            PiggyBankEntity(
                                id = initial?.id ?: 0L,
                                name = name.trim(),
                                targetAmountCents = targetCents,
                                currentAmountCents = currentCents,
                                accountId = accountId,
                                targetEpochDay = targetEpoch,
                                colorHex = colorHex,
                                active = true
                            )
                        )
                    }
                },
                modifier = Modifier.testTag("save_piggy_button")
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
fun PiggyBankAdjustDialog(
    piggyBank: PiggyBankEntity,
    isDeposit: Boolean,
    onConfirm: (Long, String) -> Unit,
    onDismiss: () -> Unit
) {
    var amountText by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isDeposit) "Aportar em ${piggyBank.name}" else "Resgatar de ${piggyBank.name}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Saldo atual no cofrinho: ${BrazilianFormatters.formatBrl(piggyBank.currentAmountCents)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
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
                        .testTag("piggy_adjust_amount_input")
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Nota (opcional)") },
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
                    when {
                        cents == null || cents <= 0L -> error = "Informe um valor maior que R$ 0,00."
                        !isDeposit && cents > piggyBank.currentAmountCents -> error = "Valor maior que o saldo guardado."
                        else -> onConfirm(if (isDeposit) cents else -cents, note.trim())
                    }
                },
                modifier = Modifier.testTag("confirm_piggy_adjust_button")
            ) {
                Text(if (isDeposit) "Aportar" else "Resgatar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BillEditorDialog(
    initial: BillEntity?,
    accounts: List<AccountEntity>,
    categories: List<CategoryEntity>,
    onSave: (BillEntity) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var minText by remember {
        mutableStateOf(initial?.let { BrazilianFormatters.centsToInputText(it.minAmountCents) } ?: "")
    }
    var maxText by remember {
        mutableStateOf(initial?.let { BrazilianFormatters.centsToInputText(it.maxAmountCents) } ?: "")
    }
    var dueDateText by remember {
        mutableStateOf(
            BrazilianFormatters.formatDateBr(
                initial?.nextDueEpochDay ?: BrazilianFormatters.currentEpochDay()
            )
        )
    }
    var frequency by remember { mutableStateOf(initial?.frequency ?: RecurrenceFrequency.MONTHLY) }
    var freqExpanded by remember { mutableStateOf(false) }
    var selectedAccountId by remember { mutableStateOf(initial?.defaultAccountId ?: accounts.firstOrNull()?.id) }
    var selectedCategoryId by remember { mutableStateOf(initial?.categoryId) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Nova Conta a Pagar" else "Editar Conta a Pagar") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; error = null },
                    label = { Text("Nome da conta / assinatura") },
                    placeholder = { Text("Ex.: Aluguel, Energia, Internet, Streaming") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bill_name_input")
                )
                OutlinedTextField(
                    value = minText,
                    onValueChange = { minText = it; error = null },
                    label = { Text("Valor estimado / mínimo (R$)") },
                    prefix = { Text("R$ ") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bill_min_input")
                )
                OutlinedTextField(
                    value = maxText,
                    onValueChange = { maxText = it },
                    label = { Text("Valor máximo (R$, opcional)") },
                    prefix = { Text("R$ ") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                BrDateField(
                    value = dueDateText,
                    onValueChange = { dueDateText = it; error = null },
                    label = "Próximo vencimento",
                    modifier = Modifier.fillMaxWidth()
                )
                ExposedDropdownMenuBox(
                    expanded = freqExpanded,
                    onExpandedChange = { freqExpanded = !freqExpanded }
                ) {
                    OutlinedTextField(
                        value = frequency.labelPt,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Frequência") },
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
                if (accounts.isNotEmpty()) {
                    AccountDropdownField(
                        label = "Conta padrão de pagamento",
                        accounts = accounts,
                        selectedAccountId = selectedAccountId,
                        onSelect = { selectedAccountId = it }
                    )
                }
                CategoryDropdownField(
                    categories = categories,
                    selectedCategoryId = selectedCategoryId,
                    onSelect = { selectedCategoryId = it }
                )
                error?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = ExpenseCoral) }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val minCents = BrazilianFormatters.parseBrlToCents(minText)
                    val maxCents = if (maxText.isBlank()) minCents else BrazilianFormatters.parseBrlToCents(maxText)
                    val dueEpoch = BrazilianFormatters.parseDateBrToEpochDay(dueDateText)
                    when {
                        name.trim().isEmpty() -> error = "Informe o nome da conta."
                        minCents == null || minCents <= 0L -> error = "Informe um valor maior que R$ 0,00."
                        maxCents == null || maxCents < minCents -> error = "Valor máximo deve ser igual ou maior que o mínimo."
                        dueEpoch == null -> error = "Informe o vencimento em DD/MM/AAAA."
                        else -> onSave(
                            BillEntity(
                                id = initial?.id ?: 0L,
                                name = name.trim(),
                                minAmountCents = minCents,
                                maxAmountCents = maxCents,
                                nextDueEpochDay = dueEpoch,
                                frequency = frequency,
                                categoryId = selectedCategoryId,
                                defaultAccountId = selectedAccountId,
                                active = true,
                                lastPaidEpochDay = initial?.lastPaidEpochDay
                            )
                        )
                    }
                },
                modifier = Modifier.testTag("save_bill_button")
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
fun PayBillDialog(
    billDisplay: BillDisplay,
    accounts: List<AccountEntity>,
    onConfirm: (Long, Long, Long) -> Unit,
    onDismiss: () -> Unit
) {
    var amountText by remember { mutableStateOf(BrazilianFormatters.centsToInputText(billDisplay.averageAmountCents)) }
    var accountId by remember {
        mutableStateOf(billDisplay.bill.defaultAccountId ?: accounts.firstOrNull()?.id ?: 0L)
    }
    var dateText by remember { mutableStateOf(BrazilianFormatters.formatDateBr(BrazilianFormatters.currentEpochDay())) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Registrar pagamento: ${billDisplay.bill.name}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Isso criará automaticamente uma despesa no seu extrato e avançará o próximo vencimento.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it; error = null },
                    label = { Text("Valor pago (R$)") },
                    prefix = { Text("R$ ") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                AccountDropdownField(
                    label = "Conta de pagamento",
                    accounts = accounts,
                    selectedAccountId = accountId,
                    onSelect = { accountId = it }
                )
                BrDateField(
                    value = dateText,
                    onValueChange = { dateText = it; error = null },
                    label = "Data do pagamento",
                    modifier = Modifier.fillMaxWidth()
                )
                error?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = ExpenseCoral) }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cents = BrazilianFormatters.parseBrlToCents(amountText)
                    val epochDay = BrazilianFormatters.parseDateBrToEpochDay(dateText)
                    when {
                        cents == null || cents <= 0L -> error = "Informe um valor válido em R$."
                        accountId == 0L -> error = "Selecione a conta de pagamento."
                        epochDay == null -> error = "Data inválida (use DD/MM/AAAA)."
                        else -> onConfirm(cents, accountId, epochDay)
                    }
                },
                modifier = Modifier.testTag("confirm_pay_bill_button")
            ) {
                Text("Confirmar pagamento")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}
