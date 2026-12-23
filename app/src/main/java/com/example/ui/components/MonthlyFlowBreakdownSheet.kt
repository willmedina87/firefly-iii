package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.TransactionDisplay
import com.example.data.model.TransactionEntity
import com.example.data.model.TransactionType
import com.example.ui.theme.LocalJuliusColors
import com.example.util.BrazilianFormatters
import java.time.YearMonth

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MonthlyFlowBreakdownSheet(
    type: TransactionType,
    yearMonth: YearMonth,
    transactions: List<TransactionDisplay>,
    onEditTransaction: (TransactionDisplay) -> Unit,
    onToggleSettled: (TransactionEntity) -> Unit,
    onAddTransaction: (TransactionType) -> Unit,
    onOpenInLedger: (TransactionType) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val colors = LocalJuliusColors.current
    val isIncome = type == TransactionType.INCOME
    val accent = if (isIncome) colors.income else colors.expense
    val title = if (isIncome) {
        "Receitas de ${BrazilianFormatters.formatMonthYearBr(yearMonth)}"
    } else {
        "Despesas de ${BrazilianFormatters.formatMonthYearBr(yearMonth)}"
    }

    val sortedItems = remember(transactions) {
        transactions.sortedWith(
            compareByDescending<TransactionDisplay> {
                if (it.isCreditCard) it.transaction.dueEpochDay else it.transaction.epochDay
            }.thenByDescending { it.transaction.amountCents }
        )
    }
    val totalCents = remember(sortedItems) { sortedItems.sumOf { it.transaction.amountCents } }
    val settledCents = remember(sortedItems) {
        sortedItems.filter { it.transaction.isSettled }.sumOf { it.transaction.amountCents }
    }
    val pendingCents = remember(sortedItems) {
        sortedItems.filter { !it.transaction.isSettled }.sumOf { it.transaction.amountCents }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .testTag("monthly_flow_breakdown_sheet"),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Cabeçalho com ícone e total
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(accent.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isIncome) Icons.Filled.ArrowUpward else Icons.Filled.ArrowDownward,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${sortedItems.size} lançamento(s) compondo o resultado",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Resumo consolidado (Total / Efetivado / Pendente)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isIncome) "Total de receitas" else "Total de despesas",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        BrlAmountText(
                            cents = totalCents,
                            color = accent,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (pendingCents > 0L && settledCents > 0L) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "Efetivadas: ${formatBrlRespectingPrivacy(settledCents)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "Pendentes: ${formatBrlRespectingPrivacy(pendingCents)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.warning
                            )
                        }
                    }
                }
            }

            // Lista de lançamentos que compõem o resultado
            if (sortedItems.isEmpty()) {
                EmptyStateCard(
                    title = if (isIncome) "Nenhuma receita neste mês" else "Nenhuma despesa neste mês",
                    description = if (isIncome) {
                        "Quando você registrar salários, Pix recebidos ou rendimentos neste mês, eles aparecerão aqui."
                    } else {
                        "Quando você registrar compras, contas ou gastos neste mês, eles aparecerão aqui."
                    },
                    actionLabel = if (isIncome) "Registrar receita" else "Registrar despesa",
                    onAction = { onAddTransaction(type) }
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(sortedItems, key = { it.transaction.id }) { item ->
                        TransactionRowItem(
                            item = item,
                            onClick = { onEditTransaction(item) },
                            onToggleSettled = { onToggleSettled(item.transaction) }
                        )
                    }
                }
            }

            // Ações de rodapé
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { onAddTransaction(type) },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isIncome) "Nova receita" else "Nova despesa", maxLines = 1)
                }
                Button(
                    onClick = { onOpenInLedger(type) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("monthly_flow_open_ledger")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ReceiptLong, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Ver no Extrato", maxLines = 1)
                }
            }
        }
    }
}
