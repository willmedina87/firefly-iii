package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.AccountEntity
import com.example.data.model.AccountType
import com.example.data.model.AccountWithBalance
import com.example.data.model.TransactionDisplay
import com.example.data.model.TransactionType
import com.example.ui.theme.ExpenseCoral
import com.example.ui.theme.LocalJuliusColors
import com.example.util.BrazilianFormatters
import java.time.YearMonth

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreditCardInvoiceSheet(
    accountItem: AccountWithBalance,
    selectedYearMonth: YearMonth,
    invoiceTransactions: List<TransactionDisplay>,
    paymentSourceAccounts: List<AccountEntity>,
    onPayInvoice: (sourceAccountId: Long, paidEpochDay: Long, invoiceTxIds: List<Long>, amountCents: Long) -> Unit,
    onOpenFullLedger: () -> Unit,
    onEditAccount: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val acc = accountItem.account
    val colors = LocalJuliusColors.current
    val accent = Color(acc.colorHex)
    val isCard = acc.type == AccountType.CREDIT_CARD

    val cardExpenses = remember(invoiceTransactions) {
        invoiceTransactions.filter { it.transaction.type == TransactionType.EXPENSE }
    }
    val openExpenses = remember(cardExpenses) {
        cardExpenses.filter { !it.transaction.isSettled }
    }
    val openInvoiceCents = remember(openExpenses) { openExpenses.sumOf { it.transaction.amountCents } }
    val totalInvoiceCents = remember(cardExpenses) { cardExpenses.sumOf { it.transaction.amountCents } }

    var showPayDialog by remember { mutableStateOf(false) }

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
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    AccountBrandBadge(account = acc, size = 44.dp)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(acc.name, style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = if (isCard) {
                                val f = acc.closingDay?.let { "Fecha dia $it" }
                                val v = acc.dueDay?.let { "Vence dia $it" }
                                listOfNotNull("Fatura ${BrazilianFormatters.formatMonthYearBr(selectedYearMonth)}", f, v)
                                    .joinToString(" • ")
                            } else {
                                acc.type.labelPt
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                OutlinedButton(onClick = onEditAccount) {
                    Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Editar")
                }
            }

            if (isCard) {
                val usageRatio = if (acc.creditLimitCents > 0L) {
                    (accountItem.usedCreditCents.toFloat() / acc.creditLimitCents.toFloat()).coerceIn(0f, 1f)
                } else 0f

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text("Fatura do mês", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                BrlAmountText(
                                    cents = totalInvoiceCents,
                                    color = if (totalInvoiceCents > 0L) colors.expense else MaterialTheme.colorScheme.onSurface,
                                    style = MaterialTheme.typography.headlineSmall
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("Em aberto", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                BrlAmountText(
                                    cents = openInvoiceCents,
                                    color = if (openInvoiceCents > 0L) colors.warning else colors.income,
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                        }
                        if (acc.creditLimitCents > 0L) {
                            LinearProgressIndicator(
                                progress = { usageRatio },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(999.dp)),
                                color = if (usageRatio >= 0.85f) colors.expense else accent,
                                trackColor = MaterialTheme.colorScheme.surface,
                                strokeCap = StrokeCap.Round
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Limite: ${formatBrlRespectingPrivacy(acc.creditLimitCents)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "Disp.: ${formatBrlRespectingPrivacy(accountItem.availableCreditCents)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.income
                                )
                            }
                        }
                    }
                }
            } else {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text("Saldo atual", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        BrlAmountText(
                            cents = accountItem.currentBalanceCents,
                            color = if (accountItem.currentBalanceCents < 0L) colors.expense else colors.income,
                            style = MaterialTheme.typography.headlineSmall
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (isCard && openInvoiceCents > 0L && paymentSourceAccounts.isNotEmpty()) {
                    Button(
                        onClick = { showPayDialog = true },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("pay_card_invoice_button")
                    ) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Pagar Fatura")
                    }
                }
                FilledTonalButton(
                    onClick = onOpenFullLedger,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.AutoMirrored.Filled.ReceiptLong, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Ver Extrato")
                }
            }

            if (isCard) {
                Text(
                    text = "Lançamentos na fatura (${cardExpenses.size})",
                    style = MaterialTheme.typography.titleSmall
                )
                if (cardExpenses.isEmpty()) {
                    Text(
                        text = "Nenhuma compra lançada na fatura de ${BrazilianFormatters.formatMonthYearBr(selectedYearMonth)}.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                            cardExpenses.take(10).forEachIndexed { idx, txDisp ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = txDisp.transaction.description,
                                            style = MaterialTheme.typography.bodyMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${BrazilianFormatters.formatDateShortBr(txDisp.transaction.epochDay)} • ${if (txDisp.transaction.isSettled) "Paga" else "Em aberto"}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    BrlAmountText(
                                        cents = txDisp.transaction.amountCents,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colors.expense
                                    )
                                }
                                if (idx < cardExpenses.take(10).lastIndex) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showPayDialog) {
        var amountText by remember { mutableStateOf(BrazilianFormatters.centsToInputText(openInvoiceCents)) }
        var sourceId by remember { mutableStateOf(paymentSourceAccounts.firstOrNull()?.id ?: 0L) }
        var payDateText by remember { mutableStateOf(BrazilianFormatters.formatDateBr(BrazilianFormatters.currentEpochDay())) }
        var error by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showPayDialog = false },
            title = { Text("Pagar Fatura ${acc.name}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Cria uma transferência da conta selecionada para o cartão e marca os ${openExpenses.size} lançamentos em aberto como efetivados.",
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
                        label = "Pagar usando a conta",
                        accounts = paymentSourceAccounts,
                        selectedAccountId = sourceId,
                        onSelect = { sourceId = it }
                    )
                    BrDateField(
                        value = payDateText,
                        onValueChange = { payDateText = it; error = null },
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
                        val epoch = BrazilianFormatters.parseDateBrToEpochDay(payDateText)
                        when {
                            cents == null || cents <= 0L -> error = "Informe um valor maior que R$ 0,00."
                            sourceId == 0L -> error = "Selecione a conta de origem."
                            epoch == null -> error = "Data inválida (DD/MM/AAAA)."
                            else -> {
                                showPayDialog = false
                                onPayInvoice(sourceId, epoch, openExpenses.map { it.transaction.id }, cents)
                            }
                        }
                    },
                    modifier = Modifier.testTag("confirm_pay_invoice_button")
                ) {
                    Text("Confirmar pagamento")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPayDialog = false }) { Text("Cancelar") }
            }
        )
    }
}
