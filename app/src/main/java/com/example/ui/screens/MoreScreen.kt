package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.unit.dp
import com.example.data.local.AppSettingsState
import com.example.data.local.ThemeMode
import com.example.data.model.AccountEntity
import com.example.data.model.AccountType
import com.example.data.model.AccountWithBalance
import com.example.data.model.CapturedNotificationEntity
import com.example.data.model.CategoryEntity
import com.example.data.model.CategoryWithSubcategories
import com.example.data.model.MerchantRuleEntity
import com.example.data.model.RecurrenceDisplay
import com.example.data.model.RecurrenceEntity
import com.example.data.model.SubcategoryEntity
import com.example.data.model.TagEntity
import com.example.data.model.TagSummary
import com.example.data.model.TransactionType
import com.example.ui.FireflyUiState
import com.example.ui.components.AccountBrandBadge
import com.example.ui.components.AccountEditorDialog
import com.example.ui.components.BrlAmountText
import com.example.ui.components.CategoryEditorDialog
import com.example.ui.components.CloudSyncPanel
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.IconRegistry
import com.example.ui.components.NotificationCapturePanel
import com.example.ui.components.RecurrenceEditorDialog
import com.example.ui.components.SettingsPanel
import com.example.ui.components.SubcategoryEditorDialog
import com.example.ui.components.TagEditorDialog
import com.example.ui.theme.ExpenseCoral
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.TransferBlue
import com.example.util.BrazilianFormatters

@Composable
fun MoreScreen(
    uiState: FireflyUiState,
    appSettings: AppSettingsState = AppSettingsState(),
    isOfflineMode: Boolean = false,
    initialTab: Int = 0,
    tabSelectionNonce: Int = 0,
    onSaveAccount: (AccountEntity) -> Unit,
    onDeleteAccount: (AccountEntity) -> Unit,
    onInspectAccount: (AccountWithBalance) -> Unit = {},
    onOpenAccountTransactions: (Long) -> Unit,
    onSaveCategory: (CategoryEntity) -> Unit,
    onDeleteCategory: (CategoryEntity) -> Unit,
    onSaveSubcategory: (SubcategoryEntity) -> Unit,
    onDeleteSubcategory: (SubcategoryEntity) -> Unit,
    onSaveRecurrence: (RecurrenceEntity) -> Unit,
    onDeleteRecurrence: (RecurrenceEntity) -> Unit,
    onToggleRecurrenceActive: (RecurrenceEntity) -> Unit,
    onTriggerRecurrenceNow: (RecurrenceEntity) -> Unit,
    onSaveTag: (TagEntity) -> Unit,
    onDeleteTag: (TagEntity) -> Unit,
    onOpenTagTransactions: (String) -> Unit,
    onApproveNotification: (CapturedNotificationEntity) -> Unit,
    onApproveAllNotifications: () -> Unit = {},
    onDismissAllNotifications: () -> Unit = {},
    onEditNotificationBeforeApprove: (CapturedNotificationEntity) -> Unit,
    onDismissNotification: (Long) -> Unit,
    onRestoreNotification: (Long) -> Unit = {},
    onDeleteMerchantRule: (MerchantRuleEntity) -> Unit = {},
    onSimulateNotification: (String, String, String) -> Unit,
    onJoinByInviteCode: (String) -> Unit,
    onRegenerateInviteCode: () -> Unit,
    onLeaveSharedLedger: () -> Unit,
    onSelectThemeMode: (ThemeMode) -> Unit = {},
    onToggleHideAmounts: (Boolean) -> Unit = {},
    onToggleBiometricLock: (Boolean) -> Unit = {},
    onToggleBillReminders: (Boolean) -> Unit = {},
    onExportCsv: () -> Unit = {},
    onExportJsonBackup: () -> Unit = {},
    onRestoreJsonBackup: () -> Unit = {},
    onImportStatement: (Long) -> Unit = {},
    onConnectGoogleAccount: () -> Unit = {},
    onShowMessage: (String) -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember(initialTab, tabSelectionNonce) { mutableIntStateOf(initialTab) }
    val pendingCount = uiState.pendingNotifications.size
    val notifTabLabel = if (pendingCount > 0) "Notificações ($pendingCount)" else "Notificações"
    val tabs = listOf("Contas", "Categorias", "Recorr.", "Tags", notifTabLabel, "Sincronizar", "Ajustes")

    var editingAccount by remember { mutableStateOf<AccountEntity?>(null) }
    var showAccountDialog by remember { mutableStateOf(false) }
    var deletingAccount by remember { mutableStateOf<AccountEntity?>(null) }

    var editingCategory by remember { mutableStateOf<CategoryEntity?>(null) }
    var showCategoryDialog by remember { mutableStateOf(false) }
    var deletingCategory by remember { mutableStateOf<CategoryEntity?>(null) }

    var subcategoryParent by remember { mutableStateOf<CategoryEntity?>(null) }
    var deletingSubcategory by remember { mutableStateOf<SubcategoryEntity?>(null) }

    var editingRecurrence by remember { mutableStateOf<RecurrenceEntity?>(null) }
    var showRecurrenceDialog by remember { mutableStateOf(false) }
    var deletingRecurrence by remember { mutableStateOf<RecurrenceEntity?>(null) }

    var editingTag by remember { mutableStateOf<TagEntity?>(null) }
    var showTagDialog by remember { mutableStateOf(false) }
    var deletingTag by remember { mutableStateOf<TagEntity?>(null) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("more_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "Gerenciar",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        item {
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                itemsIndexed(tabs) { idx, label ->
                    FilterChip(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        label = { Text(label, maxLines = 1) },
                        modifier = Modifier.testTag("more_tab_$idx")
                    )
                }
            }
        }

        when (selectedTab) {
            // CONTAS E CARTÕES
            0 -> {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Contas e Cartões", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "Configure limite, fechamento, vencimento e pague faturas",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                editingAccount = null
                                showAccountDialog = true
                            },
                            modifier = Modifier.testTag("add_account_button")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Nova")
                        }
                    }
                }
                items(uiState.accounts, key = { it.account.id }) { item ->
                    AccountManageCard(
                        item = item,
                        onOpenLedger = {
                            if (item.account.type == AccountType.CREDIT_CARD) {
                                onInspectAccount(item)
                            } else {
                                onOpenAccountTransactions(item.account.id)
                            }
                        },
                        onEdit = {
                            editingAccount = item.account
                            showAccountDialog = true
                        },
                        onDelete = { deletingAccount = item.account }
                    )
                }
            }

            // CATEGORIAS E SUBCATEGORIAS
            1 -> {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Categorias (${uiState.categories.size})",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "${uiState.subcategories.size} subcategoria(s) cadastradas",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Button(
                            onClick = {
                                editingCategory = null
                                showCategoryDialog = true
                            },
                            modifier = Modifier.testTag("add_category_button")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Nova")
                        }
                    }
                }
                items(uiState.categoriesWithSubcategories, key = { it.category.id }) { cws ->
                    CategoryManageCard(
                        item = cws,
                        onEdit = {
                            editingCategory = cws.category
                            showCategoryDialog = true
                        },
                        onDelete = { deletingCategory = cws.category },
                        onAddSubcategory = { subcategoryParent = cws.category },
                        onDeleteSubcategory = { deletingSubcategory = it }
                    )
                }
            }

            // RECORRÊNCIAS
            2 -> {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Transações Recorrentes", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "Lançamentos automáticos no vencimento",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Button(
                            onClick = {
                                editingRecurrence = null
                                showRecurrenceDialog = true
                            },
                            modifier = Modifier.testTag("add_recurrence_button")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Nova")
                        }
                    }
                }
                if (uiState.recurrences.isEmpty()) {
                    item {
                        EmptyStateCard(
                            title = "Nenhuma transação recorrente",
                            description = "Automatize lançamentos como Salário, Aluguel, Condomínio ou Academia em R$ com periodicidade personalizada.",
                            actionLabel = "Criar recorrência",
                            onAction = {
                                editingRecurrence = null
                                showRecurrenceDialog = true
                            }
                        )
                    }
                } else {
                    items(uiState.recurrences, key = { it.recurrence.id }) { display ->
                        RecurrenceManageCard(
                            display = display,
                            onToggleActive = { onToggleRecurrenceActive(display.recurrence) },
                            onTriggerNow = { onTriggerRecurrenceNow(display.recurrence) },
                            onEdit = {
                                editingRecurrence = display.recurrence
                                showRecurrenceDialog = true
                            },
                            onDelete = { deletingRecurrence = display.recurrence }
                        )
                    }
                }
            }

            // TAGS
            3 -> {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Tags (${uiState.tagSummaries.size})", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "Toque em uma tag para filtrar seu extrato",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Button(
                            onClick = {
                                editingTag = null
                                showTagDialog = true
                            },
                            modifier = Modifier.testTag("add_tag_button")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Nova")
                        }
                    }
                }
                items(uiState.tagSummaries, key = { it.tag.id }) { summary ->
                    TagManageCard(
                        summary = summary,
                        onOpenFiltered = { onOpenTagTransactions(summary.tag.name) },
                        onEdit = {
                            editingTag = summary.tag
                            showTagDialog = true
                        },
                        onDelete = { deletingTag = summary.tag }
                    )
                }
            }

            // NOTIFICAÇÕES BANCÁRIAS E SMS
            4 -> {
                item {
                    NotificationCapturePanel(
                        pendingNotifications = uiState.pendingNotifications,
                        allNotifications = uiState.allNotifications,
                        merchantRules = uiState.merchantRules,
                        accounts = uiState.rawAccounts,
                        categories = uiState.categories,
                        onApprove = onApproveNotification,
                        onApproveAll = onApproveAllNotifications,
                        onDismissAll = onDismissAllNotifications,
                        onEditBeforeApprove = onEditNotificationBeforeApprove,
                        onDismiss = onDismissNotification,
                        onRestore = onRestoreNotification,
                        onDeleteRule = onDeleteMerchantRule,
                        onSimulate = onSimulateNotification
                    )
                }
            }

            // SINCRONIZAÇÃO EM TEMPO REAL (2 APARELHOS)
            5 -> {
                item {
                    CloudSyncPanel(
                        status = uiState.cloudSyncStatus,
                        onJoinByInviteCode = onJoinByInviteCode,
                        onRegenerateInviteCode = onRegenerateInviteCode,
                        onLeaveSharedLedger = onLeaveSharedLedger,
                        onShowMessage = onShowMessage,
                        onSignOut = onSignOut
                    )
                }
            }

            // AJUSTES (TEMA, PRIVACIDADE, BIOMETRIA, BACKUP & IMPORTAÇÃO)
            6 -> {
                item {
                    SettingsPanel(
                        settings = appSettings,
                        accounts = uiState.rawAccounts,
                        isOfflineMode = isOfflineMode,
                        onSelectThemeMode = onSelectThemeMode,
                        onToggleHideAmounts = onToggleHideAmounts,
                        onToggleBiometricLock = onToggleBiometricLock,
                        onToggleBillReminders = onToggleBillReminders,
                        onExportCsv = onExportCsv,
                        onExportJsonBackup = onExportJsonBackup,
                        onRestoreJsonBackup = onRestoreJsonBackup,
                        onImportStatement = onImportStatement,
                        onConnectGoogleAccount = onConnectGoogleAccount
                    )
                }
            }
        }
    }

    if (showAccountDialog) {
        AccountEditorDialog(
            initial = editingAccount,
            onSave = {
                onSaveAccount(it)
                showAccountDialog = false
            },
            onDismiss = { showAccountDialog = false }
        )
    }

    deletingAccount?.let { acc ->
        ConfirmDeleteDialog(
            title = "Excluir conta?",
            message = "Remover '${acc.name}'? Transações antigas vinculadas ficarão marcadas como conta removida.",
            onConfirm = {
                onDeleteAccount(acc)
                deletingAccount = null
            },
            onDismiss = { deletingAccount = null }
        )
    }

    if (showCategoryDialog) {
        CategoryEditorDialog(
            initial = editingCategory,
            onSave = {
                onSaveCategory(it)
                showCategoryDialog = false
            },
            onDismiss = { showCategoryDialog = false }
        )
    }

    deletingCategory?.let { cat ->
        ConfirmDeleteDialog(
            title = "Excluir categoria?",
            message = "Remover a categoria '${cat.name}' e suas subcategorias?",
            onConfirm = {
                onDeleteCategory(cat)
                deletingCategory = null
            },
            onDismiss = { deletingCategory = null }
        )
    }

    subcategoryParent?.let { parent ->
        SubcategoryEditorDialog(
            categoryId = parent.id,
            categoryName = parent.name,
            onSave = { sub ->
                onSaveSubcategory(sub)
                subcategoryParent = null
            },
            onDismiss = { subcategoryParent = null }
        )
    }

    deletingSubcategory?.let { sub ->
        ConfirmDeleteDialog(
            title = "Excluir subcategoria?",
            message = "Remover a subcategoria '${sub.name}'?",
            onConfirm = {
                onDeleteSubcategory(sub)
                deletingSubcategory = null
            },
            onDismiss = { deletingSubcategory = null }
        )
    }

    if (showRecurrenceDialog) {
        RecurrenceEditorDialog(
            initial = editingRecurrence,
            accounts = uiState.rawAccounts,
            categories = uiState.categories,
            budgets = uiState.rawBudgets,
            onSave = {
                onSaveRecurrence(it)
                showRecurrenceDialog = false
            },
            onDismiss = { showRecurrenceDialog = false }
        )
    }

    deletingRecurrence?.let { rec ->
        ConfirmDeleteDialog(
            title = "Excluir recorrência?",
            message = "Remover a recorrência '${rec.title}'? Lançamentos já criados não serão apagados.",
            onConfirm = {
                onDeleteRecurrence(rec)
                deletingRecurrence = null
            },
            onDismiss = { deletingRecurrence = null }
        )
    }

    if (showTagDialog) {
        TagEditorDialog(
            initial = editingTag,
            onSave = {
                onSaveTag(it)
                showTagDialog = false
            },
            onDismiss = { showTagDialog = false }
        )
    }

    deletingTag?.let { t ->
        ConfirmDeleteDialog(
            title = "Excluir tag?",
            message = "Remover a tag #${t.name}?",
            onConfirm = {
                onDeleteTag(t)
                deletingTag = null
            },
            onDismiss = { deletingTag = null }
        )
    }
}

@Composable
private fun AccountManageCard(
    item: AccountWithBalance,
    onOpenLedger: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val acc = item.account
    val isCard = acc.type == AccountType.CREDIT_CARD
    val accent = Color(acc.colorHex)
    val usageRatio = if (isCard && acc.creditLimitCents > 0L) {
        (item.usedCreditCents.toFloat() / acc.creditLimitCents.toFloat()).coerceIn(0f, 1f)
    } else 0f

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onOpenLedger)
            .testTag("manage_account_${acc.id}"),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AccountBrandBadge(account = acc, size = 44.dp)
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(acc.name, style = MaterialTheme.typography.titleSmall)
                    val details = buildList {
                        add(acc.type.labelPt)
                        if (acc.institution.isNotBlank() && acc.institution != acc.name) add(acc.institution)
                        if (isCard && acc.closingDay != null && acc.dueDay != null) {
                            add("Fecha dia ${acc.closingDay} • Vence dia ${acc.dueDay}")
                        }
                    }.joinToString(" • ")
                    Text(
                        text = details,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (!isCard) {
                        BrlAmountText(
                            cents = item.currentBalanceCents,
                            color = if (item.currentBalanceCents < 0) ExpenseCoral else MaterialTheme.colorScheme.onSurface,
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }
                IconButton(onClick = onEdit) {
                    Icon(Icons.Filled.Edit, contentDescription = "Editar conta", modifier = Modifier.size(20.dp))
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Filled.Delete, contentDescription = "Excluir conta", tint = ExpenseCoral, modifier = Modifier.size(20.dp))
                }
            }

            if (isCard) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("Limite", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        BrlAmountText(cents = acc.creditLimitCents, style = MaterialTheme.typography.bodyMedium)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Lim. disponível", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        BrlAmountText(cents = item.availableCreditCents, color = IncomeGreen, style = MaterialTheme.typography.bodyMedium)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("Fatura mês", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        BrlAmountText(
                            cents = item.currentInvoiceCents,
                            color = if (item.currentInvoiceCents > 0L) ExpenseCoral else MaterialTheme.colorScheme.onSurface,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
                if (acc.creditLimitCents > 0L) {
                    LinearProgressIndicator(
                        progress = { usageRatio },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(999.dp)),
                        color = if (usageRatio >= 0.85f) ExpenseCoral else accent,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                        strokeCap = StrokeCap.Round
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CategoryManageCard(
    item: CategoryWithSubcategories,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onAddSubcategory: () -> Unit,
    onDeleteSubcategory: (SubcategoryEntity) -> Unit
) {
    val category = item.category
    val accent = Color(category.colorHex)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("manage_category_${category.id}"),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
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
                    Icon(
                        imageVector = IconRegistry.iconFor(category.iconKey),
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(category.name, style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = "${category.scope.labelPt} • ${item.subcategories.size} subcategoria(s)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onEdit) {
                    Icon(Icons.Filled.Edit, contentDescription = "Editar categoria", modifier = Modifier.size(20.dp))
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Filled.Delete, contentDescription = "Excluir categoria", tint = ExpenseCoral, modifier = Modifier.size(20.dp))
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                item.subcategories.forEach { sub ->
                    InputChip(
                        selected = false,
                        onClick = { onDeleteSubcategory(sub) },
                        label = { Text(sub.name, style = MaterialTheme.typography.labelSmall) },
                        trailingIcon = {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Remover subcategoria ${sub.name}",
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    )
                }
                TextButton(
                    onClick = onAddSubcategory,
                    modifier = Modifier.testTag("add_subcategory_${category.id}")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Subcategoria")
                }
            }
        }
    }
}

@Composable
private fun RecurrenceManageCard(
    display: RecurrenceDisplay,
    onToggleActive: () -> Unit,
    onTriggerNow: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val rec = display.recurrence
    val typeColor = when (rec.type) {
        TransactionType.INCOME -> IncomeGreen
        TransactionType.EXPENSE -> ExpenseCoral
        TransactionType.TRANSFER -> TransferBlue
    }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("manage_recurrence_${rec.id}"),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(rec.title, style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "${rec.type.labelPt} • ${rec.frequency.labelPt} • Próx.: ${BrazilianFormatters.formatDateBr(rec.nextRunEpochDay)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = listOfNotNull(display.sourceAccountName, display.categoryName).joinToString(" • "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = rec.active,
                    onCheckedChange = { onToggleActive() }
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                BrlAmountText(cents = rec.amountCents, color = typeColor, style = MaterialTheme.typography.titleMedium)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    FilledTonalButton(
                        onClick = onTriggerNow,
                        modifier = Modifier.testTag("trigger_recurrence_${rec.id}")
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Lançar")
                    }
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Filled.Edit, contentDescription = "Editar recorrência", modifier = Modifier.size(20.dp))
                    }
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Filled.Delete, contentDescription = "Excluir recorrência", tint = ExpenseCoral, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun TagManageCard(
    summary: TagSummary,
    onOpenFiltered: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val accent = Color(summary.tag.colorHex)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onOpenFiltered)
            .testTag("manage_tag_${summary.tag.id}"),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.Tag, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("#${summary.tag.name}", style = MaterialTheme.typography.titleSmall)
                Text(
                    text = "${summary.transactionCount} lançamento(s) • Desp.: ${BrazilianFormatters.formatBrl(summary.totalExpenseCents)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onEdit) {
                Icon(Icons.Filled.Edit, contentDescription = "Editar tag", modifier = Modifier.size(20.dp))
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Filled.Delete, contentDescription = "Excluir tag", tint = ExpenseCoral, modifier = Modifier.size(20.dp))
            }
        }
    }
}
