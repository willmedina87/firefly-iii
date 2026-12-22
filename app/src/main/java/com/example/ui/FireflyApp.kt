package com.example.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.data.model.AccountEntity
import com.example.data.model.AccountType
import com.example.data.model.BillDisplay
import com.example.data.model.CapturedNotificationEntity
import com.example.data.model.LaunchNature
import com.example.data.model.PdfReportTemplate
import com.example.data.model.ReportRange
import com.example.data.model.TransactionEntity
import com.example.data.model.TransactionType
import com.example.data.model.UnifiedFilterCriteria
import com.example.ui.components.AccountEditorDialog
import com.example.ui.components.PayBillDialog
import com.example.ui.components.PdfExportDialog
import com.example.ui.components.TransactionEditorSheet
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.MoreScreen
import com.example.ui.screens.PlanningScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.TransactionsScreen
import com.example.util.BrazilianFormatters
import com.example.util.FireflyPdfExporter
import com.example.util.PdfExportRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable

@Serializable
data object DashboardRoute

@Serializable
data object TransactionsRoute

@Serializable
data object PlanningRoute

@Serializable
data object ReportsRoute

@Serializable
data object MoreRoute

private data class NavItem(
    val labelRes: Int,
    val route: Any,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private data class PdfExportModalState(
    val template: PdfReportTemplate,
    val initialCriteria: UnifiedFilterCriteria
)

@Composable
fun FireflyApp(
    viewModel: FireflyViewModel,
    onSignOut: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var showTransactionSheet by remember { mutableStateOf(false) }
    var editingTransaction by remember { mutableStateOf<TransactionEntity?>(null) }
    var editingFromNotificationId by remember { mutableStateOf<Long?>(null) }
    var defaultNewTxType by remember { mutableStateOf(TransactionType.EXPENSE) }

    var quickEditingAccount by remember { mutableStateOf<AccountEntity?>(null) }
    var quickPayingBill by remember { mutableStateOf<BillDisplay?>(null) }
    var moreInitialTab by remember { mutableIntStateOf(0) }

    var pdfExportModal by remember { mutableStateOf<PdfExportModalState?>(null) }
    var pendingPdfSaveRequest by remember { mutableStateOf<PdfExportRequest?>(null) }

    val createPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        val req = pendingPdfSaveRequest
        pendingPdfSaveRequest = null
        if (uri != null && req != null) {
            coroutineScope.launch {
                val result = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openOutputStream(uri)?.use { stream ->
                            FireflyPdfExporter.writePdfToStream(stream, req)
                        } ?: error("Não foi possível abrir o destino selecionado.")
                    }
                }
                if (result.isSuccess) {
                    viewModel.showMessage("PDF '${req.template.labelPt}' salvo com sucesso!")
                } else {
                    viewModel.showMessage("Erro ao salvar PDF: ${result.exceptionOrNull()?.localizedMessage ?: "tente novamente"}")
                }
            }
        }
    }

    LaunchedEffect(uiState.snackbarMessage) {
        uiState.snackbarMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    val navItems = remember {
        listOf(
            NavItem(R.string.nav_dashboard, DashboardRoute, Icons.Filled.Home, Icons.Outlined.Home, "nav_dashboard"),
            NavItem(R.string.nav_transactions, TransactionsRoute, Icons.AutoMirrored.Filled.ReceiptLong, Icons.AutoMirrored.Outlined.ReceiptLong, "nav_transactions"),
            NavItem(R.string.nav_planning, PlanningRoute, Icons.Filled.Savings, Icons.Outlined.Savings, "nav_planning"),
            NavItem(R.string.nav_reports, ReportsRoute, Icons.Filled.BarChart, Icons.Outlined.BarChart, "nav_reports"),
            NavItem(R.string.nav_more, MoreRoute, Icons.Filled.GridView, Icons.Outlined.GridView, "nav_more")
        )
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination

    fun navigateTopLevel(route: Any) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val useNavRail = maxWidth >= 720.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (useNavRail) {
                NavigationRail(
                    containerColor = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxHeight()
                ) {
                    navItems.forEach { item ->
                        val selected = currentDestination?.hasRoute(item.route::class) == true
                        val label = stringResource(item.labelRes)
                        val pendingBadgeCount = if (item.route == MoreRoute) uiState.pendingNotifications.size else 0
                        NavigationRailItem(
                            selected = selected,
                            onClick = { navigateTopLevel(item.route) },
                            icon = {
                                BadgedBox(
                                    badge = {
                                        if (pendingBadgeCount > 0) {
                                            Badge { Text(pendingBadgeCount.coerceAtMost(99).toString()) }
                                        }
                                    }
                                ) {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = label
                                    )
                                }
                            },
                            label = { Text(label) },
                            modifier = Modifier.testTag(item.testTag)
                        )
                    }
                }
            }

            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                floatingActionButton = {
                    FloatingActionButton(
                        onClick = {
                            editingFromNotificationId = null
                            editingTransaction = null
                            defaultNewTxType = TransactionType.EXPENSE
                            showTransactionSheet = true
                        },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.testTag("fab_new_transaction")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = stringResource(R.string.cd_add_transaction),
                            modifier = Modifier.size(26.dp)
                        )
                    }
                },
                bottomBar = {
                    if (!useNavRail) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            navItems.forEach { item ->
                                val selected = currentDestination?.hasRoute(item.route::class) == true
                                val label = stringResource(item.labelRes)
                                val pendingBadgeCount = if (item.route == MoreRoute) uiState.pendingNotifications.size else 0
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateTopLevel(item.route) },
                                    icon = {
                                        BadgedBox(
                                            badge = {
                                                if (pendingBadgeCount > 0) {
                                                    Badge { Text(pendingBadgeCount.coerceAtMost(99).toString()) }
                                                }
                                            }
                                        ) {
                                            Icon(
                                                imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                                contentDescription = label
                                            )
                                        }
                                    },
                                    label = { Text(label, maxLines = 1) },
                                    modifier = Modifier.testTag(item.testTag)
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.TopCenter
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = DashboardRoute,
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 840.dp)
                    ) {
                        composable<DashboardRoute> {
                            DashboardScreen(
                                uiState = uiState,
                                onPreviousMonth = viewModel::previousMonth,
                                onNextMonth = viewModel::nextMonth,
                                onQuickNewTransaction = { type ->
                                    editingFromNotificationId = null
                                    editingTransaction = null
                                    defaultNewTxType = type
                                    showTransactionSheet = true
                                },
                                onEditTransaction = { txDisplay ->
                                    editingFromNotificationId = null
                                    editingTransaction = txDisplay.transaction
                                    defaultNewTxType = txDisplay.transaction.type
                                    showTransactionSheet = true
                                },
                                onToggleSettled = viewModel::toggleTransactionSettled,
                                onEditAccount = { acc -> quickEditingAccount = acc },
                                onOpenTransactions = { navigateTopLevel(TransactionsRoute) },
                                onOpenPlanning = { navigateTopLevel(PlanningRoute) },
                                onOpenAccounts = {
                                    moreInitialTab = 0
                                    navigateTopLevel(MoreRoute)
                                },
                                onOpenNotifications = {
                                    moreInitialTab = 4
                                    navigateTopLevel(MoreRoute)
                                },
                                onOpenSync = {
                                    moreInitialTab = 5
                                    navigateTopLevel(MoreRoute)
                                },
                                onQuickPayBill = { bill -> quickPayingBill = bill }
                            )
                        }

                        composable<TransactionsRoute> {
                            TransactionsScreen(
                                uiState = uiState,
                                onPreviousMonth = viewModel::previousMonth,
                                onNextMonth = viewModel::nextMonth,
                                onUpdateFilter = viewModel::updateFilter,
                                onClearFilters = viewModel::clearFilters,
                                onEditTransaction = { txDisplay ->
                                    editingFromNotificationId = null
                                    editingTransaction = txDisplay.transaction
                                    defaultNewTxType = txDisplay.transaction.type
                                    showTransactionSheet = true
                                },
                                onToggleSettled = viewModel::toggleTransactionSettled,
                                onNewTransaction = { type ->
                                    editingFromNotificationId = null
                                    editingTransaction = null
                                    defaultNewTxType = type
                                    showTransactionSheet = true
                                },
                                onOpenPdfExport = {
                                    val f = uiState.filter
                                    val (mStart, mEnd) = BrazilianFormatters.yearMonthBounds(uiState.selectedYearMonth)
                                    val tpl = when (f.type) {
                                        TransactionType.EXPENSE -> PdfReportTemplate.EXPENSES
                                        TransactionType.INCOME -> PdfReportTemplate.INCOMES
                                        else -> PdfReportTemplate.STATEMENT
                                    }
                                    pdfExportModal = PdfExportModalState(
                                        template = tpl,
                                        initialCriteria = UnifiedFilterCriteria(
                                            query = f.query,
                                            startEpochDay = if (f.onlySelectedMonth) mStart else f.startEpochDay,
                                            endEpochDay = if (f.onlySelectedMonth) mEnd else f.endEpochDay,
                                            tag = f.tag,
                                            settlementFilter = f.settlementFilter,
                                            accountId = f.accountId,
                                            categoryId = f.categoryId,
                                            type = f.type
                                        )
                                    )
                                },
                                onOpenNotifications = {
                                    moreInitialTab = 4
                                    navigateTopLevel(MoreRoute)
                                }
                            )
                        }

                        composable<PlanningRoute> {
                            PlanningScreen(
                                uiState = uiState,
                                onPreviousMonth = viewModel::previousMonth,
                                onNextMonth = viewModel::nextMonth,
                                onSaveBudget = viewModel::saveBudget,
                                onDeleteBudget = viewModel::deleteBudget,
                                onSavePiggyBank = viewModel::savePiggyBank,
                                onDeletePiggyBank = viewModel::deletePiggyBank,
                                onAdjustPiggyBank = viewModel::adjustPiggyBank,
                                onSaveBill = viewModel::saveBill,
                                onDeleteBill = viewModel::deleteBill,
                                onPayBill = viewModel::payBill
                            )
                        }

                        composable<ReportsRoute> {
                            ReportsScreen(
                                uiState = uiState,
                                onPreviousMonth = viewModel::previousMonth,
                                onNextMonth = viewModel::nextMonth,
                                onUpdateReportFilter = viewModel::updateReportFilter,
                                onClearReportFilters = viewModel::clearReportFilters,
                                onOpenPdfExport = { tpl ->
                                    val rf = uiState.reportFilter
                                    val (mStart, mEnd) = BrazilianFormatters.yearMonthBounds(uiState.selectedYearMonth)
                                    val (startDay, endDay) = if (rf.range == ReportRange.CUSTOM) {
                                        (rf.customStartEpochDay ?: mStart) to (rf.customEndEpochDay ?: mEnd)
                                    } else {
                                        val monthsCount = rf.range.months.coerceAtLeast(1)
                                        val s = uiState.selectedYearMonth.minusMonths((monthsCount - 1).toLong()).atDay(1).toEpochDay()
                                        s to mEnd
                                    }
                                    pdfExportModal = PdfExportModalState(
                                        template = tpl,
                                        initialCriteria = UnifiedFilterCriteria(
                                            query = rf.query,
                                            startEpochDay = startDay,
                                            endEpochDay = endDay,
                                            tag = rf.tag,
                                            settlementFilter = rf.settlementFilter,
                                            accountId = rf.accountId,
                                            categoryId = rf.categoryId,
                                            type = null
                                        )
                                    )
                                }
                            )
                        }

                        composable<MoreRoute> {
                            MoreScreen(
                                uiState = uiState,
                                initialTab = moreInitialTab,
                                onSaveAccount = viewModel::saveAccount,
                                onDeleteAccount = viewModel::deleteAccount,
                                onOpenAccountTransactions = { accId ->
                                    viewModel.updateFilter {
                                        it.copy(accountId = accId, tag = null, onlySelectedMonth = false)
                                    }
                                    navigateTopLevel(TransactionsRoute)
                                },
                                onSaveCategory = { cat -> viewModel.saveCategory(cat) },
                                onDeleteCategory = viewModel::deleteCategory,
                                onSaveSubcategory = { sub -> viewModel.saveSubcategory(sub) },
                                onDeleteSubcategory = viewModel::deleteSubcategory,
                                onSaveRecurrence = viewModel::saveRecurrence,
                                onDeleteRecurrence = viewModel::deleteRecurrence,
                                onToggleRecurrenceActive = viewModel::toggleRecurrenceActive,
                                onTriggerRecurrenceNow = viewModel::triggerRecurrenceNow,
                                onSaveTag = viewModel::saveTag,
                                onDeleteTag = viewModel::deleteTag,
                                onOpenTagTransactions = { tag ->
                                    viewModel.updateFilter {
                                        it.copy(tag = tag, accountId = null, onlySelectedMonth = false)
                                    }
                                    navigateTopLevel(TransactionsRoute)
                                },
                                onApproveNotification = { item ->
                                    viewModel.approveNotification(item)
                                },
                                onEditNotificationBeforeApprove = { item ->
                                    editingFromNotificationId = item.id
                                    editingTransaction = buildDraftFromCapturedNotification(item, uiState.rawAccounts)
                                    defaultNewTxType = item.parsedType
                                    showTransactionSheet = true
                                },
                                onDismissNotification = viewModel::dismissNotification,
                                onSimulateNotification = viewModel::simulateNotification,
                                onJoinByInviteCode = viewModel::joinByInviteCode,
                                onRegenerateInviteCode = viewModel::regenerateInviteCode,
                                onLeaveSharedLedger = viewModel::leaveSharedLedger,
                                onShowMessage = viewModel::showMessage,
                                onSignOut = onSignOut
                            )
                        }
                    }
                }
            }
        }
    }

    if (showTransactionSheet) {
        TransactionEditorSheet(
            initialTransaction = editingTransaction,
            initialType = defaultNewTxType,
            accounts = uiState.rawAccounts,
            categories = uiState.categories,
            subcategories = uiState.subcategories,
            budgets = uiState.rawBudgets,
            availableTags = uiState.tagSummaries,
            onCreateCategoryInline = { cat, onSaved ->
                viewModel.saveCategory(cat, onSaved)
            },
            onCreateSubcategoryInline = { sub, onSaved ->
                viewModel.saveSubcategory(sub, onSaved)
            },
            onSave = { tx, installmentCount ->
                viewModel.saveTransaction(tx, installmentCount)
                editingFromNotificationId?.let { notifId ->
                    viewModel.markNotificationApproved(notifId)
                }
                editingFromNotificationId = null
                showTransactionSheet = false
            },
            onDelete = if (editingTransaction != null && editingTransaction?.id != 0L) {
                { tx ->
                    viewModel.deleteTransaction(tx)
                    editingFromNotificationId = null
                    showTransactionSheet = false
                }
            } else null,
            onDismiss = {
                editingFromNotificationId = null
                showTransactionSheet = false
            }
        )
    }

    pdfExportModal?.let { modal ->
        PdfExportDialog(
            initialTemplate = modal.template,
            initialCriteria = modal.initialCriteria,
            selectedYearMonth = uiState.selectedYearMonth,
            accounts = uiState.accounts,
            categories = uiState.categories,
            availableTags = uiState.tagSummaries,
            onFilterTransactions = { criteria ->
                viewModel.applyUnifiedFilter(uiState.allTransactions, criteria)
            },
            onSaveToDevice = { request ->
                pendingPdfSaveRequest = request
                pdfExportModal = null
                createPdfLauncher.launch(FireflyPdfExporter.suggestedFileName(request.template))
            },
            onSharePdf = { request ->
                pdfExportModal = null
                coroutineScope.launch {
                    val shareResult = withContext(Dispatchers.IO) {
                        runCatching { FireflyPdfExporter.createShareIntent(context, request) }
                    }
                    shareResult.onSuccess { intent ->
                        runCatching { context.startActivity(intent) }
                            .onFailure {
                                viewModel.showMessage("Nenhum aplicativo disponível para compartilhar PDF.")
                            }
                    }.onFailure {
                        viewModel.showMessage("Erro ao gerar PDF: ${it.localizedMessage ?: "tente novamente"}")
                    }
                }
            },
            onDismiss = { pdfExportModal = null }
        )
    }

    quickEditingAccount?.let { acc ->
        AccountEditorDialog(
            initial = acc,
            onSave = { updated ->
                viewModel.saveAccount(updated)
                quickEditingAccount = null
            },
            onDismiss = { quickEditingAccount = null }
        )
    }

    quickPayingBill?.let { billDisplay ->
        PayBillDialog(
            billDisplay = billDisplay,
            accounts = uiState.rawAccounts,
            onConfirm = { amount, accId, epochDay ->
                viewModel.payBill(billDisplay.bill, amount, accId, epochDay)
                quickPayingBill = null
            },
            onDismiss = { quickPayingBill = null }
        )
    }
}

private fun buildDraftFromCapturedNotification(
    item: CapturedNotificationEntity,
    accounts: List<AccountEntity>
): TransactionEntity {
    val chosenAccount = item.suggestedAccountId?.let { id -> accounts.firstOrNull { it.id == id } }
        ?: accounts.firstOrNull()
    val isCard = chosenAccount?.type == AccountType.CREDIT_CARD
    val dueDay = if (chosenAccount != null && isCard) {
        BrazilianFormatters.calculateCardDueEpochDay(
            purchaseEpochDay = item.parsedEpochDay,
            closingDay = chosenAccount.closingDay,
            dueDay = chosenAccount.dueDay
        )
    } else {
        item.parsedEpochDay
    }
    val installments = item.suggestedInstallments.coerceAtLeast(1)
    val nature = if (installments > 1) LaunchNature.INSTALLMENT else LaunchNature.VARIABLE
    val amountPerInstallment = if (installments > 1) {
        (item.parsedAmountCents / installments).coerceAtLeast(1L)
    } else {
        item.parsedAmountCents
    }
    val tags = buildList {
        if (item.rawBody.contains("pix", ignoreCase = true) || item.rawTitle.contains("pix", ignoreCase = true)) {
            add("pix")
        }
        if (installments > 1) add("parcelado")
    }.joinToString(",")

    return TransactionEntity(
        id = 0L,
        description = item.parsedDescription,
        amountCents = amountPerInstallment,
        type = item.parsedType,
        epochDay = item.parsedEpochDay,
        dueEpochDay = dueDay,
        isSettled = !isCard,
        settledEpochDay = if (!isCard) item.parsedEpochDay else null,
        launchNature = nature,
        installmentTotal = if (installments > 1) installments else null,
        sourceAccountId = chosenAccount?.id ?: 0L,
        categoryId = item.suggestedCategoryId,
        tagsCsv = tags,
        notes = "Capturado via notificação (${item.sourceName}): ${item.rawBody.take(180)}"
    )
}

