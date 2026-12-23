package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.unit.dp
import com.example.data.model.BillDisplay
import com.example.data.model.BillEntity
import com.example.data.model.BillStatus
import com.example.data.model.BudgetEntity
import com.example.data.model.BudgetProgress
import com.example.data.model.PiggyBankDisplay
import com.example.data.model.PiggyBankEntity
import com.example.ui.FireflyUiState
import com.example.ui.components.BillEditorDialog
import com.example.ui.components.BrlAmountText
import com.example.ui.components.BudgetEditorDialog
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.MonthSelectorBar
import com.example.ui.components.PayBillDialog
import com.example.ui.components.PiggyBankAdjustDialog
import com.example.ui.components.PiggyBankEditorDialog
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.ExpenseCoral
import com.example.ui.theme.ExpenseCoralSoft
import com.example.ui.theme.FireflyAmber
import com.example.ui.theme.FireflyAmberContainer
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.IncomeGreenSoft
import com.example.ui.theme.OnFireflyAmberContainer
import com.example.ui.components.formatBrlRespectingPrivacy
import com.example.ui.theme.LocalJuliusColors
import com.example.util.BrazilianFormatters

@Composable
fun PlanningScreen(
    uiState: FireflyUiState,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onGoToCurrentMonth: () -> Unit,
    onSaveBudget: (BudgetEntity) -> Unit,
    onDeleteBudget: (BudgetEntity) -> Unit,
    onSavePiggyBank: (PiggyBankEntity) -> Unit,
    onDeletePiggyBank: (PiggyBankEntity) -> Unit,
    onAdjustPiggyBank: (PiggyBankEntity, Long, String) -> Unit,
    onSaveBill: (BillEntity) -> Unit,
    onDeleteBill: (BillEntity) -> Unit,
    onPayBill: (BillEntity, Long, Long, Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalJuliusColors.current
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Orçamentos", "Cofrinhos", "Contas a Pagar")

    var editingBudget by remember { mutableStateOf<BudgetEntity?>(null) }
    var showBudgetDialog by remember { mutableStateOf(false) }
    var deletingBudget by remember { mutableStateOf<BudgetEntity?>(null) }

    var editingPiggy by remember { mutableStateOf<PiggyBankEntity?>(null) }
    var showPiggyDialog by remember { mutableStateOf(false) }
    var adjustingPiggy by remember { mutableStateOf<Pair<PiggyBankEntity, Boolean>?>(null) }
    var deletingPiggy by remember { mutableStateOf<PiggyBankEntity?>(null) }

    var editingBill by remember { mutableStateOf<BillEntity?>(null) }
    var showBillDialog by remember { mutableStateOf(false) }
    var payingBill by remember { mutableStateOf<BillDisplay?>(null) }
    var deletingBill by remember { mutableStateOf<BillEntity?>(null) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("planning_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = "Planejamento",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        item {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                tabs.forEachIndexed { index, title ->
                    SegmentedButton(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = tabs.size),
                        modifier = Modifier.testTag("planning_tab_$index")
                    ) {
                        Text(title, maxLines = 1)
                    }
                }
            }
        }

        when (selectedTab) {
            0 -> {
                item {
                    MonthSelectorBar(
                        yearMonth = uiState.selectedYearMonth,
                        onPrevious = onPreviousMonth,
                        onNext = onNextMonth,
                        onGoToCurrentMonth = onGoToCurrentMonth
                    )
                }
                item {
                    val totalLimit = uiState.budgets.sumOf { it.budget.monthlyLimitCents }
                    val totalSpent = uiState.budgets.sumOf { it.spentCents }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Orçado no mês", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            BrlAmountText(cents = totalLimit, style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "Gasto: ${formatBrlRespectingPrivacy(totalSpent)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (totalSpent > totalLimit && totalLimit > 0) colors.expense else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Button(
                            onClick = {
                                editingBudget = null
                                showBudgetDialog = true
                            },
                            modifier = Modifier.testTag("add_budget_button")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Novo Orçamento")
                        }
                    }
                }
                if (uiState.budgets.isEmpty()) {
                    item {
                        EmptyStateCard(
                            title = "Nenhum orçamento mensal criado",
                            description = "Defina tetos de gasto em R$ (ex.: Mercado, Delivery, Lazer) para acompanhar quanto ainda pode gastar por dia no mês.",
                            actionLabel = "Criar primeiro orçamento",
                            onAction = {
                                editingBudget = null
                                showBudgetDialog = true
                            }
                        )
                    }
                } else {
                    items(uiState.budgets, key = { it.budget.id }) { bp ->
                        BudgetCardItem(
                            bp = bp,
                            monthElapsedRatio = uiState.monthElapsedRatio,
                            onEdit = {
                                editingBudget = bp.budget
                                showBudgetDialog = true
                            },
                            onDelete = { deletingBudget = bp.budget }
                        )
                    }
                }
            }

            1 -> {
                item {
                    val totalSaved = uiState.piggyBanks.sumOf { it.piggyBank.currentAmountCents }
                    val totalTarget = uiState.piggyBanks.sumOf { it.piggyBank.targetAmountCents }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Total nos Cofrinhos", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            BrlAmountText(cents = totalSaved, color = EmeraldPrimary, style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "Meta combinada: ${BrazilianFormatters.formatBrl(totalTarget)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Button(
                            onClick = {
                                editingPiggy = null
                                showPiggyDialog = true
                            },
                            modifier = Modifier.testTag("add_piggy_button")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Novo Cofrinho")
                        }
                    }
                }
                if (uiState.piggyBanks.isEmpty()) {
                    item {
                        EmptyStateCard(
                            title = "Crie seus Cofrinhos de metas",
                            description = "Separe dinheiro em R$ para Reserva de Emergência, Viagem, IPVA ou troca de celular e acompanhe cada aporte.",
                            actionLabel = "Criar cofrinho",
                            onAction = {
                                editingPiggy = null
                                showPiggyDialog = true
                            }
                        )
                    }
                } else {
                    items(uiState.piggyBanks, key = { it.piggyBank.id }) { display ->
                        PiggyBankCardItem(
                            display = display,
                            onDeposit = { adjustingPiggy = display.piggyBank to true },
                            onWithdraw = { adjustingPiggy = display.piggyBank to false },
                            onEdit = {
                                editingPiggy = display.piggyBank
                                showPiggyDialog = true
                            },
                            onDelete = { deletingPiggy = display.piggyBank }
                        )
                    }
                }
            }

            2 -> {
                item {
                    val totalMonthlyBills = uiState.bills.filter { it.bill.active }.sumOf { it.averageAmountCents }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Contas e Assinaturas", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            BrlAmountText(cents = totalMonthlyBills, style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "${uiState.bills.count { it.bill.active }} conta(s) ativa(s)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Button(
                            onClick = {
                                editingBill = null
                                showBillDialog = true
                            },
                            modifier = Modifier.testTag("add_bill_button")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Nova Conta")
                        }
                    }
                }
                if (uiState.bills.isEmpty()) {
                    item {
                        EmptyStateCard(
                            title = "Nenhuma conta a pagar cadastrada",
                            description = "Cadastre aluguel, luz, internet, condomínio ou assinaturas para controlar vencimentos e quitar com um toque.",
                            actionLabel = "Cadastrar conta a pagar",
                            onAction = {
                                editingBill = null
                                showBillDialog = true
                            }
                        )
                    }
                } else {
                    items(uiState.bills, key = { it.bill.id }) { display ->
                        BillCardItem(
                            display = display,
                            onPay = { payingBill = display },
                            onEdit = {
                                editingBill = display.bill
                                showBillDialog = true
                            },
                            onDelete = { deletingBill = display.bill }
                        )
                    }
                }
            }
        }
    }

    if (showBudgetDialog) {
        BudgetEditorDialog(
            initial = editingBudget,
            categories = uiState.categories,
            onSave = {
                onSaveBudget(it)
                showBudgetDialog = false
            },
            onDismiss = { showBudgetDialog = false }
        )
    }

    deletingBudget?.let { b ->
        ConfirmDeleteDialog(
            title = "Excluir orçamento?",
            message = "Remover '${b.name}'? Suas transações existentes continuarão intactas.",
            onConfirm = {
                onDeleteBudget(b)
                deletingBudget = null
            },
            onDismiss = { deletingBudget = null }
        )
    }

    if (showPiggyDialog) {
        PiggyBankEditorDialog(
            initial = editingPiggy,
            accounts = uiState.rawAccounts,
            onSave = {
                onSavePiggyBank(it)
                showPiggyDialog = false
            },
            onDismiss = { showPiggyDialog = false }
        )
    }

    adjustingPiggy?.let { (pb, isDeposit) ->
        PiggyBankAdjustDialog(
            piggyBank = pb,
            isDeposit = isDeposit,
            onConfirm = { delta, note ->
                onAdjustPiggyBank(pb, delta, note)
                adjustingPiggy = null
            },
            onDismiss = { adjustingPiggy = null }
        )
    }

    deletingPiggy?.let { pb ->
        ConfirmDeleteDialog(
            title = "Excluir cofrinho?",
            message = "Deseja excluir a meta '${pb.name}' e seu histórico de aportes?",
            onConfirm = {
                onDeletePiggyBank(pb)
                deletingPiggy = null
            },
            onDismiss = { deletingPiggy = null }
        )
    }

    if (showBillDialog) {
        BillEditorDialog(
            initial = editingBill,
            accounts = uiState.rawAccounts,
            categories = uiState.categories,
            onSave = {
                onSaveBill(it)
                showBillDialog = false
            },
            onDismiss = { showBillDialog = false }
        )
    }

    payingBill?.let { bd ->
        PayBillDialog(
            billDisplay = bd,
            accounts = uiState.rawAccounts,
            onConfirm = { amountCents, accountId, epochDay ->
                onPayBill(bd.bill, amountCents, accountId, epochDay)
                payingBill = null
            },
            onDismiss = { payingBill = null }
        )
    }

    deletingBill?.let { bill ->
        ConfirmDeleteDialog(
            title = "Excluir conta a pagar?",
            message = "Deseja remover '${bill.name}' da lista de vencimentos?",
            onConfirm = {
                onDeleteBill(bill)
                deletingBill = null
            },
            onDismiss = { deletingBill = null }
        )
    }
}

@Composable
private fun BudgetCardItem(
    bp: BudgetProgress,
    monthElapsedRatio: Float,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = LocalJuliusColors.current
    val barColor = when {
        bp.ratio >= 1f -> colors.expense
        bp.ratio >= 0.75f -> colors.warning
        else -> MaterialTheme.colorScheme.primary
    }
    val pct = (bp.ratio * 100).toInt()
    val monthPct = (monthElapsedRatio * 100).toInt()

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("budget_card_${bp.budget.id}"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(bp.budget.name, style = MaterialTheme.typography.titleMedium)
                        bp.linkedCategoryName?.let { catName ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = "Auto: $catName",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = "Limite: ${formatBrlRespectingPrivacy(bp.budget.monthlyLimitCents)} • $pct% usado" +
                            if (monthPct in 1..99) " (mês $monthPct%)" else "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row {
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Filled.Edit, contentDescription = "Editar orçamento", modifier = Modifier.size(20.dp))
                    }
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Filled.Delete, contentDescription = "Excluir orçamento", tint = colors.expense, modifier = Modifier.size(20.dp))
                    }
                }
            }

            LinearProgressIndicator(
                progress = { bp.ratio.coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(999.dp)),
                color = barColor,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                strokeCap = StrokeCap.Round
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Gasto: ${formatBrlRespectingPrivacy(bp.spentCents)}",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = barColor
                )
                Text(
                    text = if (bp.remainingCents >= 0) {
                        "Restam ${formatBrlRespectingPrivacy(bp.remainingCents)} (${formatBrlRespectingPrivacy(bp.dailySuggestedCents)}/dia)"
                    } else {
                        "Excedido em ${formatBrlRespectingPrivacy(-bp.remainingCents)}"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (bp.remainingCents < 0) colors.expense else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun PiggyBankCardItem(
    display: PiggyBankDisplay,
    onDeposit: () -> Unit,
    onWithdraw: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val pb = display.piggyBank
    val accent = Color(pb.colorHex)
    val pct = (display.progressRatio * 100).toInt()

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("piggy_card_${pb.id}"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(accent.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.Savings, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(pb.name, style = MaterialTheme.typography.titleMedium)
                    val metaInfo = buildString {
                        display.accountName?.let { append(it) }
                        pb.targetEpochDay?.let {
                            if (isNotEmpty()) append(" • ")
                            append("Prazo ${BrazilianFormatters.formatDateBr(it)}")
                        }
                    }
                    if (metaInfo.isNotEmpty()) {
                        Text(metaInfo, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                IconButton(onClick = onEdit) {
                    Icon(Icons.Filled.Edit, contentDescription = "Editar cofrinho", modifier = Modifier.size(20.dp))
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Filled.Delete, contentDescription = "Excluir cofrinho", tint = ExpenseCoral, modifier = Modifier.size(20.dp))
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                BrlAmountText(cents = pb.currentAmountCents, color = accent, style = MaterialTheme.typography.titleLarge)
                Text(
                    text = "$pct% de ${BrazilianFormatters.formatBrl(pb.targetAmountCents)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            LinearProgressIndicator(
                progress = { display.progressRatio },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(999.dp)),
                color = accent,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                strokeCap = StrokeCap.Round
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FilledTonalButton(
                    onClick = onDeposit,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("piggy_deposit_${pb.id}")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Aportar")
                }
                OutlinedButton(
                    onClick = onWithdraw,
                    enabled = pb.currentAmountCents > 0L,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("piggy_withdraw_${pb.id}")
                ) {
                    Icon(Icons.Filled.Remove, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Resgatar")
                }
            }
        }
    }
}

@Composable
private fun BillCardItem(
    display: BillDisplay,
    onPay: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val bill = display.bill
    val (badgeBg, badgeFg) = when (display.status) {
        BillStatus.PAID_THIS_CYCLE -> IncomeGreenSoft to IncomeGreen
        BillStatus.OVERDUE -> ExpenseCoralSoft to ExpenseCoral
        BillStatus.DUE_SOON -> FireflyAmberContainer to OnFireflyAmberContainer
        BillStatus.UPCOMING -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
    }

    val amountLabel = if (bill.minAmountCents == bill.maxAmountCents) {
        BrazilianFormatters.formatBrl(bill.minAmountCents)
    } else {
        "${BrazilianFormatters.formatBrl(bill.minAmountCents)} – ${BrazilianFormatters.formatBrl(bill.maxAmountCents)}"
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("bill_card_${bill.id}"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(bill.name, style = MaterialTheme.typography.titleMedium)
                        Surface(shape = RoundedCornerShape(8.dp), color = badgeBg) {
                            Text(
                                text = display.status.labelPt,
                                style = MaterialTheme.typography.labelSmall,
                                color = badgeFg,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${bill.frequency.labelPt} • Vence em ${BrazilianFormatters.formatDateBr(bill.nextDueEpochDay)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (display.categoryName != null || display.accountName != null) {
                        Text(
                            text = listOfNotNull(display.categoryName, display.accountName).joinToString(" • "),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Row {
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Filled.Edit, contentDescription = "Editar conta", modifier = Modifier.size(20.dp))
                    }
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Filled.Delete, contentDescription = "Excluir conta", tint = ExpenseCoral, modifier = Modifier.size(20.dp))
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = amountLabel,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Button(
                    onClick = onPay,
                    modifier = Modifier.testTag("pay_bill_button_${bill.id}")
                ) {
                    Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Pagar agora")
                }
            }
        }
    }
}
