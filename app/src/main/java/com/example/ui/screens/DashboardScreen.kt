package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.EventRepeat
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.AccountType
import com.example.data.model.AccountWithBalance
import com.example.data.model.BillDisplay
import com.example.data.model.BillStatus
import com.example.data.model.BudgetProgress
import com.example.data.model.TransactionDisplay
import com.example.data.model.TransactionEntity
import com.example.data.model.TransactionType
import com.example.ui.FireflyUiState
import com.example.ui.components.AccountBrandBadge
import com.example.ui.components.BrlAmountText
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.MonthSelectorBar
import com.example.ui.components.PendingNotificationsBanner
import com.example.ui.components.SectionHeader
import com.example.ui.components.TransactionRowItem
import com.example.ui.components.formatBrlRespectingPrivacy
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.FireflyAmberLight
import com.example.ui.theme.LocalHideAmounts
import com.example.ui.theme.LocalJuliusColors
import com.example.util.BrazilianFormatters

@Composable
fun DashboardScreen(
    uiState: FireflyUiState,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onGoToCurrentMonth: () -> Unit,
    onToggleHideAmounts: () -> Unit,
    onQuickNewTransaction: (TransactionType) -> Unit,
    onEditTransaction: (TransactionDisplay) -> Unit,
    onToggleSettled: (TransactionEntity) -> Unit,
    onInspectAccount: (AccountWithBalance) -> Unit,
    onOpenTransactions: () -> Unit,
    onOpenPlanning: () -> Unit,
    onOpenAccounts: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenSync: () -> Unit,
    onQuickPayBill: (BillDisplay) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalJuliusColors.current
    val hideAmounts = LocalHideAmounts.current
    val urgentBills = uiState.bills.filter {
        it.bill.active && (it.status == BillStatus.OVERDUE || it.status == BillStatus.DUE_SOON)
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("dashboard_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Editorial Brand Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.julius_savings_icon_1797959727486),
                        contentDescription = stringResource(R.string.cd_app_logo),
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp)),
                        contentScale = ContentScale.Crop
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Julius",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        val syncSubtitle = when {
                            uiState.cloudSyncStatus.isSharedWithPartner ->
                                "Real (R$) • Compartilhado (${uiState.cloudSyncStatus.memberUids.size} aparelhos)"
                            uiState.cloudSyncStatus.isConnected ->
                                "Real (R$) • Nuvem sincronizada"
                            else ->
                                "Finanças pessoais • Real (R$)"
                        }
                        Text(
                            text = syncSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(
                        onClick = onToggleHideAmounts,
                        modifier = Modifier.testTag("privacy_mode_toggle")
                    ) {
                        Icon(
                            imageVector = if (hideAmounts) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                            contentDescription = if (hideAmounts) "Mostrar valores" else "Ocultar valores",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onOpenSync)
                            .testTag("dashboard_sync_badge")
                    ) {
                        Text(
                            text = if (uiState.cloudSyncStatus.isSharedWithPartner) {
                                "${uiState.cloudSyncStatus.memberUids.size} sync"
                            } else {
                                "Sincronizar"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        if (uiState.pendingNotifications.isNotEmpty()) {
            item {
                PendingNotificationsBanner(
                    pendingCount = uiState.pendingNotifications.size,
                    onReviewClick = onOpenNotifications
                )
            }
        }

        // Month selector
        item {
            MonthSelectorBar(
                yearMonth = uiState.selectedYearMonth,
                onPrevious = onPreviousMonth,
                onNext = onNextMonth,
                onGoToCurrentMonth = onGoToCurrentMonth
            )
        }

        // Hero Net Worth Card
        item {
            NetWorthHeroCard(
                netWorthCents = uiState.netWorthCents,
                projectedMonthEndCents = uiState.projectedMonthEndNetWorthCents,
                monthIncomeCents = uiState.monthIncomeCents,
                monthExpenseCents = uiState.monthExpenseCents,
                monthNetCents = uiState.monthNetCents
            )
        }

        // Quick Actions Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickActionTile(
                    label = "Despesa",
                    icon = Icons.Filled.ArrowDownward,
                    tint = colors.expense,
                    onClick = { onQuickNewTransaction(TransactionType.EXPENSE) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_action_expense")
                )
                QuickActionTile(
                    label = "Receita",
                    icon = Icons.Filled.ArrowUpward,
                    tint = colors.income,
                    onClick = { onQuickNewTransaction(TransactionType.INCOME) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_action_income")
                )
                QuickActionTile(
                    label = "Transferir",
                    icon = Icons.Filled.SwapHoriz,
                    tint = colors.transfer,
                    onClick = { onQuickNewTransaction(TransactionType.TRANSFER) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_action_transfer")
                )
                QuickActionTile(
                    label = "Contas",
                    icon = Icons.Filled.Tune,
                    tint = MaterialTheme.colorScheme.primary,
                    onClick = onOpenAccounts,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_action_accounts")
                )
            }
        }

        // Accounts carousel
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionHeader(
                    title = "Minhas Contas",
                    actionLabel = "Gerenciar",
                    onActionClick = onOpenAccounts
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(uiState.accounts, key = { it.account.id }) { item ->
                        AccountMiniCard(
                            item = item,
                            onClick = { onInspectAccount(item) }
                        )
                    }
                }
            }
        }

        // Urgent bills alert banner
        if (urgentBills.isNotEmpty()) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = colors.warningContainer,
                    border = BorderStroke(1.dp, colors.warning.copy(alpha = 0.35f))
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.NotificationsActive,
                                contentDescription = null,
                                tint = colors.warning,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Contas a pagar próximas",
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.onWarningContainer
                            )
                        }
                        urgentBills.take(2).forEach { billDisplay ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = billDisplay.bill.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.onWarningContainer
                                    )
                                    Text(
                                        text = "${billDisplay.status.labelPt} • Venc. ${BrazilianFormatters.formatDateBr(billDisplay.bill.nextDueEpochDay)} • ${formatBrlRespectingPrivacy(billDisplay.averageAmountCents)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.onWarningContainer.copy(alpha = 0.85f)
                                    )
                                }
                                FilledTonalButton(
                                    onClick = { onQuickPayBill(billDisplay) },
                                    modifier = Modifier.testTag("dashboard_pay_bill_${billDisplay.bill.id}")
                                ) {
                                    Text("Pagar")
                                }
                            }
                        }
                    }
                }
            }
        }

        // Active Budgets summary
        if (uiState.budgets.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionHeader(
                        title = "Orçamentos do Mês",
                        actionLabel = "Ver todos",
                        onActionClick = onOpenPlanning
                    )
                    uiState.budgets.take(3).forEach { bp ->
                        DashboardBudgetStrip(bp = bp, onClick = onOpenPlanning)
                    }
                }
            }
        }

        // Piggy banks quick summary if any
        if (uiState.piggyBanks.isNotEmpty()) {
            item {
                val totalSaved = uiState.piggyBanks.sumOf { it.piggyBank.currentAmountCents }
                val totalTarget = uiState.piggyBanks.sumOf { it.piggyBank.targetAmountCents }
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(onClick = onOpenPlanning),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Savings,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Cofrinhos (${uiState.piggyBanks.size})",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = "Meta total: ${formatBrlRespectingPrivacy(totalTarget)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        BrlAmountText(
                            cents = totalSaved,
                            color = MaterialTheme.colorScheme.primary,
                            style = MaterialTheme.typography.titleSmall
                        )
                    }
                }
            }
        }

        // Active recurrences badge if any
        if (uiState.recurrences.any { it.recurrence.active }) {
            item {
                val activeCount = uiState.recurrences.count { it.recurrence.active }
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.EventRepeat,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "$activeCount transação(ões) recorrente(s) ativa(s) monitorada(s)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Recent transactions header
        item {
            SectionHeader(
                title = "Movimentações do Mês",
                actionLabel = "Ver extrato",
                onActionClick = onOpenTransactions
            )
        }

        if (uiState.monthTransactions.isEmpty()) {
            item {
                EmptyStateCard(
                    title = stringResource(R.string.empty_transactions_title),
                    description = stringResource(R.string.empty_transactions_desc),
                    actionLabel = "Registrar primeira transação",
                    onAction = { onQuickNewTransaction(TransactionType.EXPENSE) }
                )
            }
        } else {
            items(uiState.monthTransactions.take(6), key = { it.transaction.id }) { item ->
                TransactionRowItem(
                    item = item,
                    onClick = { onEditTransaction(item) },
                    onToggleSettled = { onToggleSettled(item.transaction) }
                )
            }
        }
    }
}

@Composable
private fun NetWorthHeroCard(
    netWorthCents: Long,
    projectedMonthEndCents: Long,
    monthIncomeCents: Long,
    monthExpenseCents: Long,
    monthNetCents: Long
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(
                brush = Brush.linearGradient(
                    colors = listOf(EmeraldPrimary, EmeraldDark)
                )
            )
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(FireflyAmberLight.copy(alpha = 0.28f), Color.Transparent),
                        center = Offset(size.width * 0.88f, size.height * 0.16f),
                        radius = size.width * 0.42f
                    ),
                    radius = size.width * 0.42f,
                    center = Offset(size.width * 0.88f, size.height * 0.16f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(EmeraldBright.copy(alpha = 0.18f), Color.Transparent),
                        center = Offset(size.width * 0.12f, size.height * 0.92f),
                        radius = size.width * 0.36f
                    ),
                    radius = size.width * 0.36f,
                    center = Offset(size.width * 0.12f, size.height * 0.92f)
                )
            }
            .padding(20.dp)
            .testTag("dashboard_net_worth_card")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Patrimônio Líquido",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White.copy(alpha = 0.84f)
                )
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color.White.copy(alpha = 0.16f)
                ) {
                    Text(
                        text = "Balanço: ${formatBrlRespectingPrivacy(monthNetCents, showPlusSign = true)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                BrlAmountText(
                    cents = netWorthCents,
                    color = Color.White,
                    style = MaterialTheme.typography.displaySmall.copy(fontSize = 30.sp),
                    fontWeight = FontWeight.Bold
                )
                if (projectedMonthEndCents != netWorthCents) {
                    Text(
                        text = "Previsto fim do mês: ${formatBrlRespectingPrivacy(projectedMonthEndCents)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.78f)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HeroFlowPill(
                    label = "Receitas",
                    amountCents = monthIncomeCents,
                    dotColor = Color(0xFF6EE7B7),
                    modifier = Modifier.weight(1f)
                )
                HeroFlowPill(
                    label = "Despesas",
                    amountCents = monthExpenseCents,
                    dotColor = Color(0xFFFCA5A5),
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun HeroFlowPill(
    label: String,
    amountCents: Long,
    dotColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = Color.White.copy(alpha = 0.12f)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.85f)
                )
            }
            BrlAmountText(
                cents = amountCents,
                color = Color.White,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun QuickActionTile(
    label: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(tint.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = tint,
                    modifier = Modifier.size(20.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun AccountMiniCard(
    item: AccountWithBalance,
    onClick: () -> Unit
) {
    val colors = LocalJuliusColors.current
    val acc = item.account
    val isCard = acc.type == AccountType.CREDIT_CARD
    val accent = Color(acc.colorHex)
    val usageRatio = if (isCard && acc.creditLimitCents > 0L) {
        (item.usedCreditCents.toFloat() / acc.creditLimitCents.toFloat()).coerceIn(0f, 1f)
    } else 0f

    Surface(
        modifier = Modifier
            .width(if (isCard) 206.dp else 176.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("dashboard_account_card_${acc.id}"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                AccountBrandBadge(account = acc, size = 36.dp)
                Text(
                    text = if (isCard) {
                        val f = acc.closingDay?.let { "F.$it" }
                        val v = acc.dueDay?.let { "V.$it" }
                        listOfNotNull(f, v).joinToString(" • ").ifEmpty { "Cartão" }
                    } else {
                        "Ativo"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = acc.name,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (isCard) {
                    BrlAmountText(
                        cents = item.currentInvoiceCents,
                        color = if (item.currentInvoiceCents > 0L) colors.expense else MaterialTheme.colorScheme.onSurface,
                        style = MaterialTheme.typography.titleMedium
                    )
                    if (acc.creditLimitCents > 0L) {
                        Text(
                            text = "Disp.: ${formatBrlRespectingPrivacy(item.availableCreditCents)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        LinearProgressIndicator(
                            progress = { usageRatio },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp)
                                .height(5.dp)
                                .clip(RoundedCornerShape(999.dp)),
                            color = if (usageRatio >= 0.85f) colors.expense else accent,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                            strokeCap = StrokeCap.Round
                        )
                    }
                } else {
                    BrlAmountText(
                        cents = item.currentBalanceCents,
                        color = if (item.currentBalanceCents < 0) colors.expense else MaterialTheme.colorScheme.onSurface,
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }
        }
    }
}

@Composable
private fun DashboardBudgetStrip(
    bp: BudgetProgress,
    onClick: () -> Unit
) {
    val colors = LocalJuliusColors.current
    val barColor = when {
        bp.ratio >= 1f -> colors.expense
        bp.ratio >= 0.75f -> colors.warning
        else -> MaterialTheme.colorScheme.primary
    }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = bp.budget.name,
                    style = MaterialTheme.typography.titleSmall
                )
                Text(
                    text = "${formatBrlRespectingPrivacy(bp.spentCents)} / ${formatBrlRespectingPrivacy(bp.budget.monthlyLimitCents)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            LinearProgressIndicator(
                progress = { bp.ratio.coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(999.dp)),
                color = barColor,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                strokeCap = StrokeCap.Round
            )
        }
    }
}
