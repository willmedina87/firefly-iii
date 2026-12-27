package com.example.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.data.local.AppSettingsState
import com.example.data.local.ReportCardId
import com.example.data.local.ThemeMode
import com.example.data.model.AccountEntity
import com.example.data.model.AccountType
import com.example.data.model.AccountWithBalance
import com.example.data.model.BillDisplay
import com.example.data.model.CapturedNotificationEntity
import com.example.data.model.LaunchNature
import com.example.data.model.PdfReportTemplate
import com.example.data.model.RecurrenceFrequency
import com.example.data.model.ReportRange
import com.example.data.model.SeriesEditScope
import com.example.data.model.SettlementFilter
import com.example.data.model.TransactionDisplay
import com.example.data.model.TransactionEntity
import com.example.data.model.TransactionType
import com.example.data.model.UnifiedFilterCriteria
import com.example.notifications.BillReminderWorker
import androidx.compose.runtime.CompositionLocalProvider
import com.example.ai.AiAnalysisMode
import com.example.ai.AiPrivacyLevel
import com.example.ai.AiProviderKind
import com.example.ui.components.AccountEditorDialog
import com.example.ui.components.AiAssistantSheet
import com.example.ui.components.CreditCardInvoiceSheet
import com.example.ui.components.DuplicateCleanupDialog
import com.example.ui.components.JuliusGuidedTourOverlay
import com.example.ui.components.JuliusGuidedTourScript
import com.example.ui.components.JuliusSettingsDrawerSheet
import com.example.ui.components.JuliusTourStepId
import com.example.ui.components.LocalTourTargetRegistry
import com.example.ui.components.MonthlyFlowBreakdownSheet
import com.example.ui.components.PayBillDialog
import com.example.ui.components.PdfExportDialog
import com.example.ui.components.StatementAnalyzingDialog
import com.example.ui.components.StatementImportPreviewDialog
import com.example.ui.components.StatementImportProgressDialog
import com.example.ui.components.TourTargetRegistry
import com.example.ui.components.TransactionEditorSheet
import com.example.ui.components.tourTarget
import kotlinx.coroutines.delay
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.MoreScreen
import com.example.ui.screens.PlanningScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.TransactionsScreen
import com.example.ui.theme.ChampagneDeep
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ChampagneLight
import com.example.ui.theme.LocalJuliusColors
import com.example.util.BrazilianFormatters
import com.example.util.DataPortabilityManager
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
    appSettings: AppSettingsState = AppSettingsState(),
    isOfflineMode: Boolean = false,
    initialShortcutAction: String? = null,
    onConsumeShortcutAction: () -> Unit = {},
    onSelectThemeMode: (ThemeMode) -> Unit = {},
    onToggleHideAmounts: (Boolean) -> Unit = {},
    onToggleBiometricLock: (Boolean) -> Unit = {},
    onToggleBillReminders: (Boolean) -> Unit = {},
    onSaveReportCardsOrder: (List<ReportCardId>) -> Unit = {},
    onResetReportCardsOrder: () -> Unit = {},
    onCompleteOnboardingTour: () -> Unit = {},
    onResetOnboardingTour: () -> Unit = {},
    onSelectAiMode: (AiAnalysisMode) -> Unit = {},
    onSelectAiPrivacyLevel: (AiPrivacyLevel) -> Unit = {},
    onSaveAiApiConfig: (AiProviderKind, String, String, String) -> Unit = { _, _, _, _ -> },
    onClearAiApiKey: () -> Unit = {},
    onReadAiApiKey: () -> String = { "" },
    onConnectGoogleAccount: () -> Unit = {},
    onSignOut: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val isAnalyzingStatement by viewModel.isAnalyzingStatement.collectAsStateWithLifecycle()
    val statementImportPreview by viewModel.statementImportPreview.collectAsStateWithLifecycle()
    val statementImportProgress by viewModel.statementImportProgress.collectAsStateWithLifecycle()
    val duplicateGroups by viewModel.duplicateGroups.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    val tourRegistry = remember { TourTargetRegistry() }
    var isTourActive by remember { mutableStateOf(false) }
    var tourStepIndex by remember { mutableIntStateOf(0) }
    var tourDismissedThisSession by remember { mutableStateOf(false) }
    var showAiAssistantSheet by remember { mutableStateOf(false) }

    var showTransactionSheet by remember { mutableStateOf(false) }
    var editingTransaction by remember { mutableStateOf<TransactionEntity?>(null) }
    var editingFromNotificationId by remember { mutableStateOf<Long?>(null) }
    var defaultNewTxType by remember { mutableStateOf(TransactionType.EXPENSE) }

    var quickEditingAccount by remember { mutableStateOf<AccountEntity?>(null) }
    var inspectingAccountId by remember { mutableStateOf<Long?>(null) }
    var inspectingFlowType by remember { mutableStateOf<TransactionType?>(null) }
    var quickPayingBill by remember { mutableStateOf<BillDisplay?>(null) }
    var moreInitialTab by remember { mutableIntStateOf(0) }
    var moreTabNonce by remember { mutableIntStateOf(0) }

    var pdfExportModal by remember { mutableStateOf<PdfExportModalState?>(null) }
    var pendingPdfSaveRequest by remember { mutableStateOf<PdfExportRequest?>(null) }
    var pendingCsvTransactions by remember { mutableStateOf<List<TransactionDisplay>>(emptyList()) }
    var pendingImportAccountId by remember { mutableLongStateOf(0L) }

    fun navigateTopLevel(route: Any) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun openMoreTab(tabIndex: Int) {
        moreInitialTab = tabIndex
        moreTabNonce++
        navigateTopLevel(MoreRoute)
    }

    fun startGuidedTour() {
        onResetOnboardingTour()
        tourDismissedThisSession = false
        navigateTopLevel(DashboardRoute)
        tourStepIndex = 0
        isTourActive = true
    }

    fun finishGuidedTour() {
        isTourActive = false
        tourDismissedThisSession = true
        onCompleteOnboardingTour()
    }

    // Dispara automaticamente no primeiro acesso (quando autenticado/offline, pronto e sem shortcut pendente)
    LaunchedEffect(uiState.isReady, appSettings.hasCompletedOnboardingTour, initialShortcutAction) {
        if (uiState.isReady &&
            !appSettings.hasCompletedOnboardingTour &&
            !tourDismissedThisSession &&
            initialShortcutAction == null
        ) {
            delay(450L)
            if (!isTourActive && !drawerState.isOpen && !showTransactionSheet) {
                navigateTopLevel(DashboardRoute)
                tourStepIndex = 0
                isTourActive = true
            }
        }
    }

    // Handle Android App Shortcuts & Bill Reminder Notification clicks
    LaunchedEffect(initialShortcutAction) {
        when (initialShortcutAction) {
            BillReminderWorker.SHORTCUT_NEW_EXPENSE -> {
                editingFromNotificationId = null
                editingTransaction = null
                defaultNewTxType = TransactionType.EXPENSE
                showTransactionSheet = true
                onConsumeShortcutAction()
            }
            BillReminderWorker.SHORTCUT_NEW_INCOME -> {
                editingFromNotificationId = null
                editingTransaction = null
                defaultNewTxType = TransactionType.INCOME
                showTransactionSheet = true
                onConsumeShortcutAction()
            }
            BillReminderWorker.SHORTCUT_NOTIFICATIONS -> {
                openMoreTab(3)
                onConsumeShortcutAction()
            }
            BillReminderWorker.SHORTCUT_PLANNING -> {
                navigateTopLevel(PlanningRoute)
                onConsumeShortcutAction()
            }
            BillReminderWorker.SHORTCUT_TRANSACTIONS_PENDING -> {
                viewModel.updateFilter {
                    it.copy(
                        type = TransactionType.EXPENSE,
                        settlementFilter = SettlementFilter.PENDING,
                        onlySelectedMonth = true
                    )
                }
                navigateTopLevel(TransactionsRoute)
                onConsumeShortcutAction()
            }
        }
    }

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

    val createCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        val txs = pendingCsvTransactions
        pendingCsvTransactions = emptyList()
        if (uri != null) {
            coroutineScope.launch {
                val res = withContext(Dispatchers.IO) {
                    runCatching {
                        val csv = DataPortabilityManager.exportTransactionsCsv(txs)
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(csv.toByteArray(Charsets.UTF_8))
                        } ?: error("Não foi possível gravar o arquivo CSV.")
                    }
                }
                viewModel.showMessage(
                    if (res.isSuccess) "Planilha CSV (${txs.size} lançamentos) salva!"
                    else "Erro ao exportar CSV: ${res.exceptionOrNull()?.localizedMessage ?: "tente novamente"}"
                )
            }
        }
    }

    val createBackupJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            coroutineScope.launch {
                val res = withContext(Dispatchers.IO) {
                    runCatching {
                        val json = viewModel.exportBackupJson()
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(json.toByteArray(Charsets.UTF_8))
                        } ?: error("Não foi possível gravar o backup.")
                    }
                }
                viewModel.showMessage(
                    if (res.isSuccess) "Backup completo JSON salvo com sucesso!"
                    else "Erro ao salvar backup: ${res.exceptionOrNull()?.localizedMessage ?: "tente novamente"}"
                )
            }
        }
    }

    val openBackupJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            coroutineScope.launch {
                val text = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.readText()
                    }.getOrNull()
                }
                if (!text.isNullOrBlank()) {
                    viewModel.restoreBackupJson(text)
                } else {
                    viewModel.showMessage("Não foi possível ler o arquivo de backup.")
                }
            }
        }
    }

    val openStatementImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        val targetAccId = pendingImportAccountId
        if (uri != null && targetAccId > 0L) {
            coroutineScope.launch {
                val text = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.readText()
                    }.getOrNull()
                }
                if (!text.isNullOrBlank()) {
                    viewModel.importStatementFile(text, targetAccId)
                } else {
                    viewModel.showMessage("Não foi possível ler o arquivo CSV/OFX selecionado.")
                }
            }
        }
    }

    fun launchCsvExport(txs: List<TransactionDisplay>) {
        pendingCsvTransactions = txs
        val stamp = BrazilianFormatters.formatNowFileStamp()
        createCsvLauncher.launch("Julius-Extrato-$stamp.csv")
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
            NavItem(R.string.nav_planning, PlanningRoute, Icons.Filled.CalendarMonth, Icons.Outlined.CalendarMonth, "nav_planning"),
            NavItem(R.string.nav_reports, ReportsRoute, Icons.Filled.BarChart, Icons.Outlined.BarChart, "nav_reports"),
            NavItem(R.string.nav_more, MoreRoute, Icons.Filled.MoreHoriz, Icons.Outlined.MoreHoriz, "nav_more")
        )
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination

    val isOnDashboard = currentDestination?.hasRoute(DashboardRoute::class) == true

    CompositionLocalProvider(LocalTourTargetRegistry provides tourRegistry) {
    Box(modifier = Modifier.fillMaxSize()) {
    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = !isTourActive && (drawerState.isOpen || isOnDashboard),
        drawerContent = {
            JuliusSettingsDrawerSheet(
                appSettings = appSettings,
                cloudSyncStatus = uiState.cloudSyncStatus,
                isOfflineMode = isOfflineMode,
                pendingNotificationsCount = uiState.pendingNotifications.size,
                onSelectThemeMode = onSelectThemeMode,
                onToggleHideAmounts = onToggleHideAmounts,
                onToggleBiometricLock = onToggleBiometricLock,
                onToggleBillReminders = onToggleBillReminders,
                onExportCsv = {
                    coroutineScope.launch { drawerState.close() }
                    launchCsvExport(uiState.allTransactions)
                },
                onExportJsonBackup = {
                    coroutineScope.launch { drawerState.close() }
                    val stamp = BrazilianFormatters.formatNowFileStamp()
                    createBackupJsonLauncher.launch("Julius-Backup-$stamp.json")
                },
                onRestoreJsonBackup = {
                    coroutineScope.launch { drawerState.close() }
                    openBackupJsonLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                },
                onOpenImportStatement = {
                    coroutineScope.launch { drawerState.close() }
                    openMoreTab(5)
                },
                onScanDuplicates = {
                    coroutineScope.launch { drawerState.close() }
                    viewModel.scanDuplicateTransactions()
                },
                onOpenAiAssistant = {
                    coroutineScope.launch { drawerState.close() }
                    showAiAssistantSheet = true
                },
                onOpenAccounts = {
                    coroutineScope.launch { drawerState.close() }
                    openMoreTab(0)
                },
                onOpenCategories = {
                    coroutineScope.launch { drawerState.close() }
                    openMoreTab(1)
                },
                onOpenRecurrences = {
                    coroutineScope.launch { drawerState.close() }
                    viewModel.updateFilter {
                        it.copy(
                            query = "",
                            type = null,
                            launchNature = LaunchNature.FIXED,
                            accountId = null,
                            categoryId = null,
                            tag = null,
                            onlySelectedMonth = true
                        )
                    }
                    navigateTopLevel(TransactionsRoute)
                },
                onOpenNotifications = {
                    coroutineScope.launch { drawerState.close() }
                    openMoreTab(3)
                },
                onOpenSync = {
                    coroutineScope.launch { drawerState.close() }
                    openMoreTab(4)
                },
                onOpenFullSettings = {
                    coroutineScope.launch { drawerState.close() }
                    openMoreTab(5)
                },
                onRestartGuidedTour = {
                    coroutineScope.launch { drawerState.close() }
                    startGuidedTour()
                },
                onConnectGoogleAccount = {
                    coroutineScope.launch { drawerState.close() }
                    onConnectGoogleAccount()
                },
                onSignOut = {
                    coroutineScope.launch { drawerState.close() }
                    onSignOut()
                }
            )
        }
    ) {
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
                        val tourStepForItem = when (item.route) {
                            PlanningRoute -> JuliusTourStepId.PLANNING_TAB
                            MoreRoute -> JuliusTourStepId.MORE_TAB
                            else -> null
                        }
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
                            modifier = Modifier
                                .then(if (tourStepForItem != null) Modifier.tourTarget(tourStepForItem) else Modifier)
                                .testTag(item.testTag)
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
                    if (useNavRail) {
                        FloatingActionButton(
                            onClick = {
                                editingFromNotificationId = null
                                editingTransaction = null
                                defaultNewTxType = TransactionType.EXPENSE
                                showTransactionSheet = true
                            },
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier
                                .tourTarget(JuliusTourStepId.ADD_TRANSACTION_BUTTON)
                                .testTag("fab_new_transaction")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = stringResource(R.string.cd_add_transaction),
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                },
                bottomBar = {
                    if (!useNavRail) {
                        JuliusFloatingGlassBottomBar(
                            navItems = navItems,
                            currentDestination = currentDestination,
                            pendingNotificationCount = uiState.pendingNotifications.size,
                            onSelectRoute = ::navigateTopLevel,
                            onAddClick = {
                                editingFromNotificationId = null
                                editingTransaction = null
                                defaultNewTxType = TransactionType.EXPENSE
                                showTransactionSheet = true
                            }
                        )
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
                                activeTourStepId = if (isTourActive) JuliusGuidedTourScript.stepAt(tourStepIndex).id else null,
                                onPreviousMonth = viewModel::previousMonth,
                                onNextMonth = viewModel::nextMonth,
                                onGoToCurrentMonth = viewModel::goToCurrentMonth,
                                onToggleHideAmounts = { onToggleHideAmounts(!appSettings.hideAmounts) },
                                onOpenSettingsDrawer = {
                                    coroutineScope.launch { drawerState.open() }
                                },
                                onInspectMonthlyFlow = { flowType ->
                                    inspectingFlowType = flowType
                                },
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
                                onInspectAccount = { accItem -> inspectingAccountId = accItem.account.id },
                                onOpenTransactions = { navigateTopLevel(TransactionsRoute) },
                                onOpenPlanning = { navigateTopLevel(PlanningRoute) },
                                onOpenAccounts = { openMoreTab(0) },
                                onOpenNotifications = { openMoreTab(3) },
                                onOpenSync = { openMoreTab(if (isOfflineMode) 5 else 4) }
                            )
                        }

                        composable<TransactionsRoute> {
                            TransactionsScreen(
                                uiState = uiState,
                                onPreviousMonth = viewModel::previousMonth,
                                onNextMonth = viewModel::nextMonth,
                                onGoToCurrentMonth = viewModel::goToCurrentMonth,
                                onUpdateFilter = viewModel::updateFilter,
                                onClearFilters = viewModel::clearFilters,
                                onEditTransaction = { txDisplay ->
                                    editingFromNotificationId = null
                                    editingTransaction = txDisplay.transaction
                                    defaultNewTxType = txDisplay.transaction.type
                                    showTransactionSheet = true
                                },
                                onToggleSettled = viewModel::toggleTransactionSettled,
                                onSwipeDeleteTransaction = { deletedTx, scope ->
                                    val isUndoableSingle = scope == SeriesEditScope.ONLY_THIS &&
                                        !deletedTx.isVirtualProjection &&
                                        deletedTx.launchNature != LaunchNature.FIXED
                                    viewModel.deleteTransactionWithScope(
                                        transaction = deletedTx,
                                        scope = scope,
                                        showSnackbar = !isUndoableSingle
                                    )
                                    if (isUndoableSingle) {
                                        coroutineScope.launch {
                                            val res = snackbarHostState.showSnackbar(
                                                message = "'${deletedTx.description}' excluída",
                                                actionLabel = "Desfazer",
                                                duration = SnackbarDuration.Short
                                            )
                                            if (res == SnackbarResult.ActionPerformed) {
                                                viewModel.restoreTransaction(deletedTx)
                                            }
                                        }
                                    }
                                },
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
                                            type = f.type,
                                            launchNature = f.launchNature
                                        )
                                    )
                                },
                                onExportCsv = { launchCsvExport(uiState.filteredTransactions) },
                                onOpenNotifications = { openMoreTab(3) }
                            )
                        }

                        composable<PlanningRoute> {
                            PlanningScreen(
                                uiState = uiState,
                                onPreviousMonth = viewModel::previousMonth,
                                onNextMonth = viewModel::nextMonth,
                                onGoToCurrentMonth = viewModel::goToCurrentMonth,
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
                                cardOrder = appSettings.reportCardsOrder,
                                onSaveCardOrder = onSaveReportCardsOrder,
                                onResetCardOrder = onResetReportCardsOrder,
                                onPreviousMonth = viewModel::previousMonth,
                                onNextMonth = viewModel::nextMonth,
                                onGoToCurrentMonth = viewModel::goToCurrentMonth,
                                onUpdateReportFilter = viewModel::updateReportFilter,
                                onClearReportFilters = viewModel::clearReportFilters,
                                onOpenCategoryTransactions = { catId ->
                                    viewModel.updateFilter {
                                        it.copy(categoryId = catId, accountId = null, tag = null)
                                    }
                                    navigateTopLevel(TransactionsRoute)
                                },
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
                                },
                                onExportCsv = { launchCsvExport(uiState.reportTransactions) },
                                onOpenAiAssistant = { showAiAssistantSheet = true }
                            )
                        }

                        composable<MoreRoute> {
                            MoreScreen(
                                uiState = uiState,
                                appSettings = appSettings,
                                isOfflineMode = isOfflineMode,
                                initialTab = moreInitialTab,
                                tabSelectionNonce = moreTabNonce,
                                onSaveAccount = viewModel::saveAccount,
                                onDeleteAccount = viewModel::deleteAccount,
                                onInspectAccount = { accItem -> inspectingAccountId = accItem.account.id },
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
                                onApproveNotification = { item -> viewModel.approveNotification(item) },
                                onApproveAllNotifications = viewModel::approveAllNotifications,
                                onDismissAllNotifications = viewModel::dismissAllNotifications,
                                onEditNotificationBeforeApprove = { item ->
                                    editingFromNotificationId = item.id
                                    editingTransaction = buildDraftFromCapturedNotification(item, uiState.rawAccounts)
                                    defaultNewTxType = item.parsedType
                                    showTransactionSheet = true
                                },
                                onDismissNotification = viewModel::dismissNotification,
                                onRestoreNotification = viewModel::restoreNotification,
                                onDeleteMerchantRule = viewModel::deleteMerchantRule,
                                onSimulateNotification = viewModel::simulateNotification,
                                onJoinByInviteCode = viewModel::joinByInviteCode,
                                onRegenerateInviteCode = viewModel::regenerateInviteCode,
                                onLeaveSharedLedger = viewModel::leaveSharedLedger,
                                onSelectThemeMode = onSelectThemeMode,
                                onToggleHideAmounts = onToggleHideAmounts,
                                onToggleBiometricLock = onToggleBiometricLock,
                                onToggleBillReminders = onToggleBillReminders,
                                onExportCsv = { launchCsvExport(uiState.allTransactions) },
                                onExportJsonBackup = {
                                    val stamp = BrazilianFormatters.formatNowFileStamp()
                                    createBackupJsonLauncher.launch("Julius-Backup-$stamp.json")
                                },
                                onRestoreJsonBackup = {
                                    openBackupJsonLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                                },
                                onImportStatement = { accId ->
                                    pendingImportAccountId = accId
                                    openStatementImportLauncher.launch(arrayOf("text/*", "application/octet-stream", "*/*"))
                                },
                                onScanDuplicates = viewModel::scanDuplicateTransactions,
                                onRestartGuidedTour = { startGuidedTour() },
                                onConnectGoogleAccount = onConnectGoogleAccount,
                                onShowMessage = viewModel::showMessage,
                                onSignOut = onSignOut
                            )
                        }
                    }
                }
            }
        }
    }
    }

    if (isTourActive) {
        JuliusGuidedTourOverlay(
            stepIndex = tourStepIndex,
            registry = tourRegistry,
            onNext = {
                val next = JuliusGuidedTourScript.nextIndex(tourStepIndex)
                if (next == null) {
                    finishGuidedTour()
                } else {
                    tourStepIndex = next
                }
            },
            onPrevious = {
                tourStepIndex = JuliusGuidedTourScript.previousIndex(tourStepIndex)
            },
            onSkip = { finishGuidedTour() }
        )
    }
    }
    }

    inspectingFlowType?.let { flowType ->
        val flowTransactions = uiState.monthTransactions.filter {
            !it.isExcludedFromBudget && it.transaction.type == flowType
        }
        MonthlyFlowBreakdownSheet(
            type = flowType,
            yearMonth = uiState.selectedYearMonth,
            transactions = flowTransactions,
            onEditTransaction = { txDisplay ->
                inspectingFlowType = null
                editingFromNotificationId = null
                editingTransaction = txDisplay.transaction
                defaultNewTxType = txDisplay.transaction.type
                showTransactionSheet = true
            },
            onToggleSettled = viewModel::toggleTransactionSettled,
            onAddTransaction = { type ->
                inspectingFlowType = null
                editingFromNotificationId = null
                editingTransaction = null
                defaultNewTxType = type
                showTransactionSheet = true
            },
            onOpenInLedger = { type ->
                inspectingFlowType = null
                viewModel.updateFilter {
                    it.copy(
                        query = "",
                        type = type,
                        accountId = null,
                        categoryId = null,
                        tag = null,
                        onlySelectedMonth = true
                    )
                }
                navigateTopLevel(TransactionsRoute)
            },
            onDismiss = { inspectingFlowType = null }
        )
    }

    if (showTransactionSheet) {
        val initialFreq = editingTransaction?.recurrenceId?.let { rid ->
            uiState.rawRecurrences.firstOrNull { it.id == rid }?.frequency
        } ?: RecurrenceFrequency.MONTHLY
        TransactionEditorSheet(
            initialTransaction = editingTransaction,
            initialType = defaultNewTxType,
            initialFixedFrequency = initialFreq,
            accounts = uiState.rawAccounts,
            categories = uiState.categories,
            subcategories = uiState.subcategories,
            budgets = uiState.rawBudgets,
            availableTags = uiState.tagSummaries,
            isFromNotification = editingFromNotificationId != null,
            onCreateCategoryInline = { cat, onSaved ->
                viewModel.saveCategory(cat, onSaved)
            },
            onCreateSubcategoryInline = { sub, onSaved ->
                viewModel.saveSubcategory(sub, onSaved)
            },
            onSave = { tx, startInst, installmentCount, amountIsTotal, fixedFreq, saveAsRule, editScope ->
                viewModel.saveTransaction(
                    transaction = tx,
                    startInstallment = startInst,
                    installmentCount = installmentCount,
                    amountIsTotal = amountIsTotal,
                    fixedFrequency = fixedFreq,
                    editScope = editScope
                )
                if (saveAsRule) {
                    viewModel.learnMerchantRule(tx.description, tx.categoryId, tx.sourceAccountId)
                }
                editingFromNotificationId?.let { notifId ->
                    viewModel.markNotificationApproved(notifId)
                }
                editingFromNotificationId = null
                showTransactionSheet = false
            },
            onDuplicate = { original ->
                val today = BrazilianFormatters.currentEpochDay()
                editingFromNotificationId = null
                editingTransaction = original.copy(
                    id = 0L,
                    epochDay = today,
                    dueEpochDay = today,
                    settledEpochDay = if (original.isSettled) today else null,
                    recurrenceId = null,
                    installmentIndex = null,
                    installmentTotal = null
                )
                defaultNewTxType = original.type
                viewModel.showMessage("Cópia preparada — ajuste se quiser e toque em Salvar.")
            },
            onDelete = if (editingTransaction != null && editingTransaction?.id != 0L) {
                { tx, scope ->
                    viewModel.deleteTransactionWithScope(tx, scope)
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

    inspectingAccountId?.let { accId ->
        val inspectedItem: AccountWithBalance? = uiState.accounts.firstOrNull { it.account.id == accId }
        if (inspectedItem != null) {
            val invoiceTxs = uiState.monthTransactions.filter {
                it.transaction.sourceAccountId == accId || it.transaction.destinationAccountId == accId
            }
            val virtualInvoiceTxs = invoiceTxs
                .map { it.transaction }
                .filter { it.isVirtualProjection && it.type == TransactionType.EXPENSE && !it.isSettled }
            val paymentSources = uiState.rawAccounts.filter {
                it.id != accId && it.type != AccountType.CREDIT_CARD
            }
            CreditCardInvoiceSheet(
                accountItem = inspectedItem,
                selectedYearMonth = uiState.selectedYearMonth,
                invoiceTransactions = invoiceTxs,
                paymentSourceAccounts = paymentSources,
                onPayInvoice = { sourceAccId, paidEpochDay, txIds, amountCents ->
                    viewModel.payCreditCardInvoice(
                        cardAccount = inspectedItem.account,
                        sourceAccountId = sourceAccId,
                        invoiceYearMonth = uiState.selectedYearMonth,
                        paidEpochDay = paidEpochDay,
                        invoiceTransactionIds = txIds,
                        paidAmountCents = amountCents,
                        virtualInvoiceTransactions = virtualInvoiceTxs
                    )
                    inspectingAccountId = null
                },
                onSaveBillingPdf = { request ->
                    pendingPdfSaveRequest = request
                    createPdfLauncher.launch(FireflyPdfExporter.suggestedFileName(request.template))
                },
                onShareBillingPdf = { request ->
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
                onShowMessage = viewModel::showMessage,
                onOpenFullLedger = {
                    inspectingAccountId = null
                    viewModel.updateFilter {
                        it.copy(accountId = accId, tag = null, onlySelectedMonth = true)
                    }
                    navigateTopLevel(TransactionsRoute)
                },
                onEditAccount = {
                    inspectingAccountId = null
                    quickEditingAccount = inspectedItem.account
                },
                onDismiss = { inspectingAccountId = null }
            )
        } else {
            inspectingAccountId = null
        }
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

    if (isAnalyzingStatement) {
        StatementAnalyzingDialog()
    }

    statementImportPreview?.let { preview ->
        StatementImportPreviewDialog(
            preview = preview,
            onDismiss = viewModel::dismissStatementImportPreview,
            onConfirm = viewModel::confirmStatementImport
        )
    }

    statementImportProgress?.let { progress ->
        StatementImportProgressDialog(progress = progress)
    }

    duplicateGroups?.let { groups ->
        if (groups.isNotEmpty()) {
            DuplicateCleanupDialog(
                groups = groups,
                onDismiss = viewModel::dismissDuplicateCleanup,
                onConfirmDelete = viewModel::confirmRemoveDuplicates
            )
        }
    }

    if (showAiAssistantSheet) {
        AiAssistantSheet(
            uiState = uiState,
            appSettings = appSettings,
            onSelectMode = onSelectAiMode,
            onSelectPrivacyLevel = onSelectAiPrivacyLevel,
            onSaveApiConfig = onSaveAiApiConfig,
            onClearApiKey = onClearAiApiKey,
            onReadApiKey = onReadAiApiKey,
            onShowMessage = viewModel::showMessage,
            onDismiss = { showAiAssistantSheet = false }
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
    val tags = com.example.notifications.BrazilianNotificationParser.buildAutoTags(
        rawTitle = item.rawTitle,
        rawBody = item.rawBody,
        installments = installments
    ).joinToString(",")

    return TransactionEntity(
        id = 0L,
        description = item.parsedDescription,
        amountCents = item.parsedAmountCents,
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

@Composable
private fun JuliusFloatingGlassBottomBar(
    navItems: List<NavItem>,
    currentDestination: androidx.navigation.NavDestination?,
    pendingNotificationCount: Int,
    onSelectRoute: (Any) -> Unit,
    onAddClick: () -> Unit
) {
    val colors = LocalJuliusColors.current
    val pillShape = RoundedCornerShape(32.dp)
    val pillBg = if (colors.isDark) {
        Color(0xFF141822).copy(alpha = 0.95f)
    } else {
        MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)
    }
    val pillBorderBrush = Brush.linearGradient(
        colors = listOf(
            if (colors.isDark) ChampagneGold.copy(alpha = 0.34f) else MaterialTheme.colorScheme.outline,
            if (colors.isDark) Color.White.copy(alpha = 0.08f) else MaterialTheme.colorScheme.outlineVariant,
            if (colors.isDark) ChampagneGold.copy(alpha = 0.24f) else MaterialTheme.colorScheme.outline
        )
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .shadow(
                    elevation = if (colors.isDark) 18.dp else 10.dp,
                    shape = pillShape,
                    ambientColor = Color.Black.copy(alpha = 0.45f),
                    spotColor = Color.Black.copy(alpha = 0.45f)
                )
                .border(width = 1.dp, brush = pillBorderBrush, shape = pillShape),
            shape = pillShape,
            color = pillBg
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 6.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                navItems.forEach { item ->
                    val selected = currentDestination?.hasRoute(item.route::class) == true
                    val label = stringResource(item.labelRes)
                    val pendingBadgeCount = if (item.route == MoreRoute) pendingNotificationCount else 0
                    val interactionSource = remember { MutableInteractionSource() }
                    val tourStepForItem = when (item.route) {
                        PlanningRoute -> JuliusTourStepId.PLANNING_TAB
                        MoreRoute -> JuliusTourStepId.MORE_TAB
                        else -> null
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .then(if (tourStepForItem != null) Modifier.tourTarget(tourStepForItem) else Modifier)
                            .clip(RoundedCornerShape(24.dp))
                            .background(
                                if (selected) {
                                    Brush.radialGradient(
                                        colors = listOf(
                                            colors.champagne.copy(alpha = if (colors.isDark) 0.24f else 0.18f),
                                            Color.Transparent
                                        )
                                    )
                                } else {
                                    Brush.linearGradient(listOf(Color.Transparent, Color.Transparent))
                                }
                            )
                            .clickable(
                                interactionSource = interactionSource,
                                indication = null,
                                onClick = { onSelectRoute(item.route) }
                            )
                            .padding(vertical = 6.dp)
                            .testTag(item.testTag),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            BadgedBox(
                                badge = {
                                    if (pendingBadgeCount > 0) {
                                        Badge(
                                            containerColor = colors.champagne,
                                            contentColor = Color(0xFF14110B)
                                        ) {
                                            Text(
                                                text = pendingBadgeCount.coerceAtMost(99).toString(),
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                    contentDescription = label,
                                    tint = if (selected) colors.champagne else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (selected) colors.champagne else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Hairline separator between tabs and docked champagne "+" action button
                Box(
                    modifier = Modifier
                        .padding(horizontal = 4.dp)
                        .width(1.dp)
                        .height(28.dp)
                        .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.65f))
                )

                // Docked metallic brushed-champagne "+" button
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .tourTarget(JuliusTourStepId.ADD_TRANSACTION_BUTTON)
                        .clip(CircleShape)
                        .background(
                            brush = Brush.linearGradient(
                                colors = listOf(ChampagneLight, ChampagneGold, ChampagneDeep)
                            )
                        )
                        .border(
                            width = 1.dp,
                            color = Color.White.copy(alpha = 0.35f),
                            shape = CircleShape
                        )
                        .clickable(onClick = onAddClick)
                        .testTag("fab_new_transaction"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = stringResource(R.string.cd_add_transaction),
                        tint = Color(0xFF14110B),
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }
    }
}

