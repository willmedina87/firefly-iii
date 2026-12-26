package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.EventRepeat
import androidx.compose.material.icons.outlined.MonetizationOn
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import kotlin.math.roundToInt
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
import com.example.ui.FireflyViewModel
import com.example.ui.components.AccountBrandBadge
import com.example.ui.components.BrlAmountText
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.MonthSelectorBar
import com.example.ui.components.PendingNotificationsBanner
import com.example.ui.components.SectionHeader
import com.example.ui.components.SwipeableTransactionRow
import com.example.ui.components.formatBrlRespectingPrivacy
import androidx.compose.runtime.remember
import com.example.ui.theme.ChampagneDeep
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ChampagneLight
import com.example.ui.theme.LocalHideAmounts
import com.example.ui.theme.LocalJuliusColors
import com.example.ui.theme.ObsidianHeroBottom
import com.example.ui.theme.ObsidianHeroMid
import com.example.ui.theme.ObsidianHeroTop
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.LaunchedEffect
import com.example.ui.components.JuliusTourStepId
import com.example.ui.components.tourTarget
import com.example.util.BrazilianFormatters

@Composable
fun DashboardScreen(
    uiState: FireflyUiState,
    activeTourStepId: JuliusTourStepId? = null,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onGoToCurrentMonth: () -> Unit,
    onToggleHideAmounts: () -> Unit,
    onOpenSettingsDrawer: () -> Unit,
    onInspectMonthlyFlow: (TransactionType) -> Unit,
    onQuickNewTransaction: (TransactionType) -> Unit,
    onEditTransaction: (TransactionDisplay) -> Unit,
    onToggleSettled: (TransactionEntity) -> Unit,
    onInspectAccount: (AccountWithBalance) -> Unit,
    onOpenTransactions: () -> Unit,
    onOpenPlanning: () -> Unit,
    onOpenAccounts: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenSync: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalJuliusColors.current
    val hideAmounts = LocalHideAmounts.current
    val listState = rememberLazyListState()
    val todayEpoch = BrazilianFormatters.currentEpochDay()
    val upcomingDueExpenses = uiState.upcomingDueExpenses
    val liquidAccounts = uiState.accounts.filter {
        it.account.active && (
            it.account.type == AccountType.CHECKING_PIX ||
                it.account.type == AccountType.CASH
            )
    }
    val monthIncomeCount = uiState.monthTransactions.count { !it.isExcludedFromBudget && it.transaction.type == TransactionType.INCOME }
    val monthExpenseCount = uiState.monthTransactions.count { !it.isExcludedFromBudget && it.transaction.type == TransactionType.EXPENSE }

    // Rola suavemente até o elemento focado durante o tutorial guiado
    LaunchedEffect(activeTourStepId, uiState.pendingNotifications.isNotEmpty(), liquidAccounts.isNotEmpty()) {
        if (activeTourStepId == null) return@LaunchedEffect
        val hasPendingNotif = uiState.pendingNotifications.isNotEmpty()
        val hasLiquid = liquidAccounts.isNotEmpty()
        val targetIndex = when (activeTourStepId) {
            JuliusTourStepId.APP_MENU_ICON -> 0
            JuliusTourStepId.MONTHLY_SAVINGS_CARD -> if (hasPendingNotif) 3 else 2
            JuliusTourStepId.ACCOUNTS_CAROUSEL -> {
                var idx = 2 // header + monthSelector
                if (hasPendingNotif) idx++
                idx++ // hero card
                if (hasLiquid) idx++
                idx++ // quick actions
                idx
            }
            else -> null
        }
        if (targetIndex != null) {
            runCatching { listState.animateScrollToItem(targetIndex) }
        }
    }

    LazyColumn(
        state = listState,
        modifier = modifier
            .fillMaxSize()
            .testTag("dashboard_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Editorial Brand Header (toque no ícone do app abre o menu lateral de ajustes)
        item(key = "tour_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(onClick = onOpenSettingsDrawer)
                        .padding(end = 6.dp, top = 2.dp, bottom = 2.dp)
                        .testTag("dashboard_app_icon_menu")
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_julius_monogram),
                        contentDescription = "Abrir menu de ajustes do Julius",
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .tourTarget(JuliusTourStepId.APP_MENU_ICON),
                        contentScale = ContentScale.Fit
                    )
                    Spacer(modifier = Modifier.width(11.dp))
                    Column {
                        Text(
                            text = "Julius",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        val syncSubtitle = when {
                            uiState.cloudSyncStatus.isSharedWithPartner ->
                                "Compartilhado • ${uiState.cloudSyncStatus.memberUids.size} aparelhos"
                            uiState.cloudSyncStatus.isConnected ->
                                "Nuvem sincronizada"
                            else ->
                                "Finanças pessoais • R$"
                        }
                        Text(
                            text = syncSubtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IconButton(
                        onClick = onToggleHideAmounts,
                        modifier = Modifier.testTag("privacy_mode_toggle")
                    ) {
                        Icon(
                            imageVector = if (hideAmounts) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                            contentDescription = if (hideAmounts) "Mostrar valores" else "Ocultar valores",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .clickable(onClick = onOpenSync)
                            .testTag("dashboard_sync_badge")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Sync,
                                contentDescription = null,
                                tint = if (uiState.cloudSyncStatus.isConnected) colors.champagne else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = if (uiState.cloudSyncStatus.isSharedWithPartner) {
                                    "${uiState.cloudSyncStatus.memberUids.size} sync"
                                } else {
                                    "Sync"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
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

        // Hero Card: Economia Mensal (Receitas - Despesas do mês, incluindo estimativas pendentes)
        item {
            MonthlySavingsHeroCard(
                monthlySavingsCents = uiState.monthNetCents,
                settledNetCents = uiState.monthSettledNetCents,
                monthIncomeCents = uiState.monthIncomeCents,
                monthExpenseCents = uiState.monthExpenseCents,
                incomeCount = monthIncomeCount,
                expenseCount = monthExpenseCount,
                onIncomeClick = { onInspectMonthlyFlow(TransactionType.INCOME) },
                onExpenseClick = { onInspectMonthlyFlow(TransactionType.EXPENSE) }
            )
        }

        // Contêiner separado com valores em Conta Corrente e Carteira
        if (liquidAccounts.isNotEmpty()) {
            item {
                LiquidAccountsSummaryCard(
                    liquidAccounts = liquidAccounts,
                    totalLiquidCents = uiState.liquidBalanceCents,
                    reserveBalanceCents = uiState.reserveBalanceCents,
                    onInspectAccount = onInspectAccount
                )
            }
        }

        // Quick Actions Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickActionTile(
                    label = "Despesa",
                    icon = Icons.Outlined.MonetizationOn,
                    tint = colors.champagne,
                    onClick = { onQuickNewTransaction(TransactionType.EXPENSE) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_action_expense")
                )
                QuickActionTile(
                    label = "Receita",
                    icon = Icons.Outlined.AddCircleOutline,
                    tint = colors.champagne,
                    onClick = { onQuickNewTransaction(TransactionType.INCOME) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_action_income")
                )
                QuickActionTile(
                    label = "Transferir",
                    icon = Icons.Outlined.SwapHoriz,
                    tint = colors.champagne,
                    onClick = { onQuickNewTransaction(TransactionType.TRANSFER) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_action_transfer")
                )
                QuickActionTile(
                    label = "Contas",
                    icon = Icons.Outlined.CreditCard,
                    tint = colors.champagne,
                    onClick = onOpenAccounts,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_action_accounts")
                )
            }
        }

        // Accounts carousel
        item(key = "tour_accounts_carousel") {
            Column(
                modifier = Modifier.tourTarget(JuliusTourStepId.ACCOUNTS_CAROUSEL),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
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

        // Vencimentos próximos / atrasados (despesas fixas, parceladas ou variáveis pendentes)
        if (upcomingDueExpenses.isNotEmpty()) {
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
                                imageVector = Icons.Outlined.NotificationsActive,
                                contentDescription = null,
                                tint = colors.warning,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Vencimentos próximos (${upcomingDueExpenses.size})",
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.onWarningContainer
                            )
                        }
                        upcomingDueExpenses.take(3).forEach { txDisplay ->
                            val effDate = if (txDisplay.isCreditCard) txDisplay.transaction.dueEpochDay else txDisplay.transaction.epochDay
                            val statusText = when {
                                effDate < todayEpoch -> "Atrasada"
                                effDate == todayEpoch -> "Vence hoje"
                                else -> "Vence ${BrazilianFormatters.formatDateBr(effDate)}"
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onEditTransaction(txDisplay) }
                                    .padding(vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = txDisplay.transaction.description,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.onWarningContainer,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "$statusText • ${formatBrlRespectingPrivacy(txDisplay.transaction.amountCents)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.onWarningContainer.copy(alpha = 0.85f)
                                    )
                                }
                                FilledTonalButton(
                                    onClick = { onToggleSettled(txDisplay.transaction) },
                                    modifier = Modifier.testTag("dashboard_settle_due_${txDisplay.transaction.id}")
                                ) {
                                    Text("Efetivar")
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
                                .clip(CircleShape)
                                .background(colors.champagne.copy(alpha = 0.12f))
                                .border(1.dp, colors.champagne.copy(alpha = 0.28f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Savings,
                                contentDescription = null,
                                tint = colors.champagne,
                                modifier = Modifier.size(21.dp)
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
            val (variableMonthTxs, fixedInstallmentMonthTxs) = FireflyViewModel.partitionVariableAndRecurring(uiState.monthTransactions)
            items(variableMonthTxs.take(6), key = { "dash_var_${it.transaction.id}" }) { item ->
                SwipeableTransactionRow(
                    item = item,
                    onClick = { onEditTransaction(item) },
                    onToggleSettled = { onToggleSettled(item.transaction) }
                )
            }
            if (fixedInstallmentMonthTxs.isNotEmpty()) {
                item(key = "dash_fixed_installment_header") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp, bottom = 2.dp, start = 4.dp, end = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Fixas e Parceladas",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.champagne
                        )
                        Text(
                            text = "${fixedInstallmentMonthTxs.size} lançamento(s)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                items(fixedInstallmentMonthTxs.take(6), key = { "dash_rec_${it.transaction.id}" }) { item ->
                    SwipeableTransactionRow(
                        item = item,
                        onClick = { onEditTransaction(item) },
                        onToggleSettled = { onToggleSettled(item.transaction) }
                    )
                }
            }
        }
    }
}

@Composable
private fun MonthlySavingsHeroCard(
    monthlySavingsCents: Long,
    settledNetCents: Long,
    monthIncomeCents: Long,
    monthExpenseCents: Long,
    incomeCount: Int,
    expenseCount: Int,
    onIncomeClick: () -> Unit,
    onExpenseClick: () -> Unit
) {
    val hideAmounts = LocalHideAmounts.current
    val badgeText = when {
        hideAmounts -> "Privado"
        monthIncomeCents > 0L -> {
            val rate = ((monthlySavingsCents.toDouble() / monthIncomeCents.toDouble()) * 100.0).roundToInt()
            "Poupança: $rate%"
        }
        monthExpenseCents > 0L -> "Sem receitas"
        else -> "Saldo zerado"
    }

    val heroShape = RoundedCornerShape(24.dp)
    val rimBrush = Brush.linearGradient(
        colors = listOf(
            ChampagneLight.copy(alpha = 0.78f),
            ChampagneDeep.copy(alpha = 0.32f),
            ChampagneGold.copy(alpha = 0.72f)
        )
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(heroShape)
            .background(
                brush = Brush.linearGradient(
                    colors = listOf(ObsidianHeroTop, ObsidianHeroMid, ObsidianHeroBottom)
                )
            )
            .border(width = 1.2.dp, brush = rimBrush, shape = heroShape)
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(ChampagneGold.copy(alpha = 0.14f), Color.Transparent),
                        center = Offset(size.width * 0.52f, size.height * 0.04f),
                        radius = size.width * 0.55f
                    ),
                    radius = size.width * 0.55f,
                    center = Offset(size.width * 0.52f, size.height * 0.04f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF475A78).copy(alpha = 0.16f), Color.Transparent),
                        center = Offset(size.width * 0.88f, size.height * 0.28f),
                        radius = size.width * 0.44f
                    ),
                    radius = size.width * 0.44f,
                    center = Offset(size.width * 0.88f, size.height * 0.28f)
                )
            }
            .padding(20.dp)
            .tourTarget(JuliusTourStepId.MONTHLY_SAVINGS_CARD)
            .testTag("dashboard_monthly_savings_card")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Economia mensal",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color(0xFFB6C0D0)
                )
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = ChampagneGold.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.34f))
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall,
                        color = ChampagneLight,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                BrlAmountText(
                    cents = monthlySavingsCents,
                    color = Color(0xFFF6F8FB),
                    style = MaterialTheme.typography.displaySmall.copy(fontSize = 32.sp, letterSpacing = (-0.6).sp),
                    fontWeight = FontWeight.Bold
                )
                if (settledNetCents != monthlySavingsCents) {
                    Text(
                        text = "Efetivado até agora: ${formatBrlRespectingPrivacy(settledNetCents)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF9AA4B4)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HeroFlowPill(
                    label = "Receitas",
                    count = incomeCount,
                    amountCents = monthIncomeCents,
                    amountColor = Color(0xFF52C992),
                    showPlusSign = true,
                    onClick = onIncomeClick,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("dashboard_income_pill")
                )
                HeroFlowPill(
                    label = "Despesas",
                    count = expenseCount,
                    amountCents = monthExpenseCents,
                    amountColor = Color(0xFFE86C6C),
                    isExpense = true,
                    onClick = onExpenseClick,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("dashboard_expense_pill")
                )
            }
        }
    }
}

@Composable
private fun HeroFlowPill(
    label: String,
    count: Int,
    amountCents: Long,
    amountColor: Color,
    showPlusSign: Boolean = false,
    isExpense: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val displayCents = if (isExpense && amountCents > 0L) -amountCents else amountCents
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = Color.White.copy(alpha = 0.055f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.11f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (count > 0) "$label ($count)" else label,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFFA8B3C5),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                    contentDescription = "Ver composição de $label",
                    tint = Color.White.copy(alpha = 0.45f),
                    modifier = Modifier.size(15.dp)
                )
            }
            BrlAmountText(
                cents = displayCents,
                showPlusSign = showPlusSign,
                color = amountColor,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun LiquidAccountsSummaryCard(
    liquidAccounts: List<AccountWithBalance>,
    totalLiquidCents: Long,
    reserveBalanceCents: Long,
    onInspectAccount: (AccountWithBalance) -> Unit
) {
    val colors = LocalJuliusColors.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dashboard_liquid_accounts_card"),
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(colors.champagne.copy(alpha = 0.12f))
                            .border(1.dp, colors.champagne.copy(alpha = 0.28f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AccountBalanceWallet,
                            contentDescription = null,
                            tint = colors.champagne,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Conta Corrente e Carteira",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Saldo disponível",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                BrlAmountText(
                    cents = totalLiquidCents,
                    color = if (totalLiquidCents < 0L) colors.expense else MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                liquidAccounts.forEach { accItem ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onInspectAccount(accItem) }
                            .padding(vertical = 4.dp, horizontal = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            AccountBrandBadge(account = accItem.account, size = 30.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = accItem.account.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = accItem.account.type.labelPt,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        BrlAmountText(
                            cents = accItem.currentBalanceCents,
                            color = if (accItem.currentBalanceCents < 0L) colors.expense else MaterialTheme.colorScheme.onSurface,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            if (reserveBalanceCents != 0L) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Poupança / Investimentos",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    BrlAmountText(
                        cents = reserveBalanceCents,
                        color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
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
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 13.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(tint.copy(alpha = 0.12f))
                    .border(1.dp, tint.copy(alpha = 0.28f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = tint,
                    modifier = Modifier.size(19.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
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
    val usageRatio = if (isCard && acc.creditLimitCents > 0L) {
        (item.usedCreditCents.toFloat() / acc.creditLimitCents.toFloat()).coerceIn(0f, 1f)
    } else 0f

    Surface(
        modifier = Modifier
            .width(if (isCard) 208.dp else 178.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("dashboard_account_card_${acc.id}"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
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
                AccountBrandBadge(account = acc, size = 34.dp)
                if (isCard && acc.excludeFromBudget) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = colors.warningContainer,
                        border = BorderStroke(1.dp, colors.champagne.copy(alpha = 0.35f))
                    ) {
                        Text(
                            text = "Terceiro",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.onWarningContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                } else {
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
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = if (isCard && acc.cardLast4.isNotBlank()) "${acc.name} • ${acc.cardLast4}" else acc.name,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (isCard) {
                    BrlAmountText(
                        cents = item.currentInvoiceCents,
                        color = MaterialTheme.colorScheme.onSurface,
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
                                .height(4.dp)
                                .clip(RoundedCornerShape(999.dp)),
                            color = if (usageRatio >= 0.85f) colors.expense else colors.champagne,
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
