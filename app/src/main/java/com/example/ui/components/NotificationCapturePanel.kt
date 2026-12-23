package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import com.example.data.model.AccountEntity
import com.example.data.model.CapturedNotificationEntity
import com.example.data.model.CapturedNotificationStatus
import com.example.data.model.CategoryEntity
import com.example.data.model.MerchantRuleEntity
import com.example.data.model.TransactionType
import com.example.notifications.NotificationCapturePreferences
import com.example.notifications.NotificationSource
import com.example.notifications.NotificationSourceRegistry
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.LocalJuliusColors
import com.example.util.BrazilianFormatters

@Composable
fun PendingNotificationsBanner(
    pendingCount: Int,
    onReviewClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (pendingCount <= 0) return
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("pending_notifications_banner"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.NotificationsActive,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = if (pendingCount == 1) {
                            "1 notificação bancária pendente"
                        } else {
                            "$pendingCount notificações bancárias pendentes"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = "Revise e confirme seus gastos ou Pix em 1 toque",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Button(
                onClick = onReviewClick,
                modifier = Modifier.testTag("review_pending_notifications_button")
            ) {
                Text("Revisar")
            }
        }
    }
}

@Composable
fun NotificationCapturePanel(
    pendingNotifications: List<CapturedNotificationEntity>,
    allNotifications: List<CapturedNotificationEntity> = pendingNotifications,
    merchantRules: List<MerchantRuleEntity> = emptyList(),
    accounts: List<AccountEntity>,
    categories: List<CategoryEntity>,
    onApprove: (CapturedNotificationEntity) -> Unit,
    onApproveAll: () -> Unit = {},
    onDismissAll: () -> Unit = {},
    onEditBeforeApprove: (CapturedNotificationEntity) -> Unit,
    onDismiss: (Long) -> Unit,
    onRestore: (Long) -> Unit = {},
    onDeleteRule: (MerchantRuleEntity) -> Unit = {},
    onSimulate: (sourceKey: String, title: String, body: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val colors = LocalJuliusColors.current
    val prefs = remember(context) { NotificationCapturePreferences(context) }

    var hasPermission by remember {
        mutableStateOf(NotificationCapturePreferences.isNotificationListenerEnabled(context))
    }
    var masterEnabled by remember { mutableStateOf(prefs.isMasterEnabled()) }
    var prefsVersion by remember { mutableIntStateOf(0) }
    var showSimulatorDialog by remember { mutableStateOf(false) }
    var queueTab by remember { mutableIntStateOf(0) } // 0 = Pendentes, 1 = Histórico, 2 = Regras

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        hasPermission = NotificationCapturePreferences.isNotificationListenerEnabled(context)
    }

    val accountMap = remember(accounts) { accounts.associateBy { it.id } }
    val categoryMap = remember(categories) { categories.associateBy { it.id } }
    val historyItems = remember(allNotifications) {
        allNotifications.filter { it.status != CapturedNotificationStatus.PENDING }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Permission status card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = if (hasPermission) MaterialTheme.colorScheme.primaryContainer else colors.warningContainer,
            border = BorderStroke(
                1.dp,
                if (hasPermission) MaterialTheme.colorScheme.primary.copy(alpha = 0.35f) else colors.warning.copy(alpha = 0.4f)
            )
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = if (hasPermission) Icons.Filled.CheckCircle else Icons.Filled.NotificationsOff,
                        contentDescription = null,
                        tint = if (hasPermission) MaterialTheme.colorScheme.primary else colors.warning,
                        modifier = Modifier.size(24.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (hasPermission) {
                                "Leitura de notificações ativa"
                            } else {
                                "Permissão de notificações pendente"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            color = if (hasPermission) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                colors.onWarningContainer
                            }
                        )
                        Text(
                            text = if (hasPermission) {
                                "Compras, Pix e SMS de bancos aparecem na fila abaixo para confirmação em 1 toque."
                            } else {
                                "Ative o Julius em 'Acesso a notificações' do Android para capturar alertas de bancos e SMS automaticamente."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (hasPermission) {
                                MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                            } else {
                                colors.onWarningContainer.copy(alpha = 0.9f)
                            }
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            runCatching {
                                context.startActivity(
                                    NotificationCapturePreferences.openNotificationListenerSettingsIntent()
                                )
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("open_notification_permission_settings")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Settings,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (hasPermission) "Configurar" else "Ativar acesso")
                    }
                    OutlinedButton(
                        onClick = { showSimulatorDialog = true },
                        modifier = Modifier.testTag("open_notification_simulator_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Science,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Testar")
                    }
                }
            }
        }

        // Sub-tabs: Pendentes / Histórico / Regras aprendidas
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            val labels = listOf(
                "Fila (${pendingNotifications.size})",
                "Histórico (${historyItems.size})",
                "Regras (${merchantRules.size})"
            )
            labels.forEachIndexed { idx, lbl ->
                SegmentedButton(
                    selected = queueTab == idx,
                    onClick = { queueTab = idx },
                    shape = SegmentedButtonDefaults.itemShape(index = idx, count = labels.size)
                ) {
                    Text(lbl, maxLines = 1)
                }
            }
        }

        when (queueTab) {
            0 -> {
                if (pendingNotifications.size > 1) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilledTonalButton(
                            onClick = onApproveAll,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("approve_all_notifications_button")
                        ) {
                            Icon(Icons.Filled.DoneAll, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Confirmar todas")
                        }
                        OutlinedButton(
                            onClick = onDismissAll,
                            modifier = Modifier.testTag("dismiss_all_notifications_button")
                        ) {
                            Text("Ignorar todas")
                        }
                    }
                }

                if (pendingNotifications.isEmpty()) {
                    EmptyStateCard(
                        title = "Nenhuma notificação pendente",
                        description = "Quando chegar uma notificação de compra no cartão, Pix ou SMS de banco, ela aparecerá aqui pronta para confirmar.",
                        actionLabel = "Simular notificação de teste",
                        onAction = { showSimulatorDialog = true }
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        pendingNotifications.forEach { item ->
                            CapturedNotificationCard(
                                item = item,
                                accountName = item.suggestedAccountId?.let { accountMap[it]?.name },
                                categoryName = item.suggestedCategoryId?.let { categoryMap[it]?.name },
                                onApprove = { onApprove(item) },
                                onEdit = { onEditBeforeApprove(item) },
                                onDismiss = { onDismiss(item.id) }
                            )
                        }
                    }
                }
            }

            1 -> {
                if (historyItems.isEmpty()) {
                    EmptyStateCard(
                        title = "Histórico vazio",
                        description = "Notificações confirmadas ou ignoradas aparecem aqui para consulta ou restauração.",
                        showIllustration = false
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        historyItems.take(30).forEach { item ->
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = item.parsedDescription,
                                            style = MaterialTheme.typography.titleSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${item.sourceName} • ${item.status.labelPt} • ${formatBrlRespectingPrivacy(item.parsedAmountCents)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (item.status == CapturedNotificationStatus.DISMISSED) {
                                        TextButton(onClick = { onRestore(item.id) }) {
                                            Icon(Icons.Filled.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Restaurar")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            2 -> {
                if (merchantRules.isEmpty()) {
                    EmptyStateCard(
                        title = "Nenhuma regra aprendida ainda",
                        description = "Ao editar uma notificação antes de confirmar, o Julius memoriza automaticamente a categoria e conta do estabelecimento para futuras compras.",
                        showIllustration = false
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        merchantRules.forEach { rule ->
                            val catName = rule.categoryId?.let { categoryMap[it]?.name }
                            val accName = rule.accountId?.let { accountMap[it]?.name }
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.AutoAwesome,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column {
                                            Text(rule.displayPattern, style = MaterialTheme.typography.titleSmall)
                                            Text(
                                                text = listOfNotNull(catName?.let { "Cat.: $it" }, accName?.let { "Conta: $it" }).joinToString(" • "),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    IconButton(onClick = { onDeleteRule(rule) }) {
                                        Icon(
                                            imageVector = Icons.Filled.Delete,
                                            contentDescription = "Remover regra",
                                            tint = colors.expense,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Configurable Bank & SMS Sources
        Surface(
            modifier = Modifier.fillMaxWidth(),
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
                        Text(
                            text = "Fontes monitoradas",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Bancos brasileiros populares e alertas SMS",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = masterEnabled,
                        onCheckedChange = { enabled ->
                            masterEnabled = enabled
                            prefs.setMasterEnabled(enabled)
                        },
                        modifier = Modifier.testTag("notifications_master_switch")
                    )
                }

                HorizontalDivider()

                // Force recomposition when per-source prefs change
                @Suppress("UNUSED_VARIABLE")
                val version = prefsVersion

                NotificationSourceRegistry.sources.forEachIndexed { idx, source ->
                    NotificationSourceRow(
                        source = source,
                        enabled = masterEnabled && prefs.isSourceEnabled(source.key),
                        masterEnabled = masterEnabled,
                        accounts = accounts,
                        selectedAccountId = prefs.getDefaultAccountId(source.key),
                        onToggleEnabled = { checked ->
                            prefs.setSourceEnabled(source.key, checked)
                            prefsVersion++
                        },
                        onSelectDefaultAccount = { accId ->
                            prefs.setDefaultAccountId(source.key, accId)
                            prefsVersion++
                        }
                    )
                    if (idx < NotificationSourceRegistry.sources.lastIndex) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    }
                }
            }
        }
    }

    if (showSimulatorDialog) {
        NotificationSimulatorDialog(
            onSimulate = { sourceKey, title, body ->
                onSimulate(sourceKey, title, body)
                showSimulatorDialog = false
            },
            onDismiss = { showSimulatorDialog = false }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CapturedNotificationCard(
    item: CapturedNotificationEntity,
    accountName: String?,
    categoryName: String?,
    onApprove: () -> Unit,
    onEdit: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalJuliusColors.current
    val amountColor = if (item.parsedType == TransactionType.INCOME) colors.income else colors.expense
    val sign = if (item.parsedType == TransactionType.INCOME) "+" else "-"

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("captured_notification_card_${item.id}"),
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
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Text(
                        text = item.sourceName,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Text(
                    text = BrazilianFormatters.formatDateBr(item.parsedEpochDay),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.parsedDescription,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (item.rawBody.isNotBlank()) {
                        Text(
                            text = item.rawBody,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "$sign${BrazilianFormatters.formatBrl(item.parsedAmountCents)}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = amountColor
                    )
                    if (item.suggestedInstallments > 1) {
                        Text(
                            text = "${item.suggestedInstallments}x parcelas",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (!accountName.isNullOrBlank()) {
                    SuggestionPill(label = "Conta: $accountName")
                }
                if (!categoryName.isNullOrBlank()) {
                    SuggestionPill(label = "Cat.: $categoryName")
                }
                SuggestionPill(label = item.parsedType.labelPt)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onApprove,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("approve_notification_${item.id}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Confirmar")
                }
                FilledTonalButton(
                    onClick = onEdit,
                    modifier = Modifier.testTag("edit_notification_${item.id}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Edit,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Editar")
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("dismiss_notification_${item.id}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Ignorar notificação",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SuggestionPill(label: String) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun NotificationSourceRow(
    source: NotificationSource,
    enabled: Boolean,
    masterEnabled: Boolean,
    accounts: List<AccountEntity>,
    selectedAccountId: Long?,
    onToggleEnabled: (Boolean) -> Unit,
    onSelectDefaultAccount: (Long?) -> Unit
) {
    var accountMenuOpen by remember { mutableStateOf(false) }
    val selectedAccName = accounts.firstOrNull { it.id == selectedAccountId }?.name ?: "Automática"

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (source.isSms) Icons.Filled.Sms else Icons.Filled.AccountBalance,
                contentDescription = null,
                tint = if (enabled) EmeraldPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = source.displayName,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = source.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = enabled,
                enabled = masterEnabled,
                onCheckedChange = onToggleEnabled,
                modifier = Modifier.testTag("source_switch_${source.key}")
            )
        }
        if (enabled && accounts.isNotEmpty()) {
            Box {
                TextButton(
                    onClick = { accountMenuOpen = true },
                    modifier = Modifier.testTag("source_account_picker_${source.key}")
                ) {
                    Text(
                        text = "Conta padrão: $selectedAccName",
                        style = MaterialTheme.typography.labelMedium
                    )
                }
                DropdownMenu(
                    expanded = accountMenuOpen,
                    onDismissRequest = { accountMenuOpen = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("Automática (detectar pelo banco)") },
                        onClick = {
                            onSelectDefaultAccount(null)
                            accountMenuOpen = false
                        }
                    )
                    accounts.forEach { acc ->
                        DropdownMenuItem(
                            text = { Text(acc.name) },
                            onClick = {
                                onSelectDefaultAccount(acc.id)
                                accountMenuOpen = false
                            }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NotificationSimulatorDialog(
    onSimulate: (sourceKey: String, title: String, body: String) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedSourceKey by remember { mutableStateOf("nubank") }
    var title by remember { mutableStateOf("Compra aprovada") }
    var body by remember { mutableStateOf("Compra de R$ 89,90 aprovada em iFood com o cartão de crédito.") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Simular notificação bancária") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Escolha um exemplo pronto ou edite o texto para testar a leitura:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    FilterChip(
                        selected = selectedSourceKey == "nubank",
                        onClick = {
                            selectedSourceKey = "nubank"
                            title = "Compra aprovada"
                            body = "Compra de R$ 89,90 aprovada em iFood com o cartão de crédito."
                        },
                        label = { Text("Nubank") }
                    )
                    FilterChip(
                        selected = selectedSourceKey == "inter",
                        onClick = {
                            selectedSourceKey = "inter"
                            title = "Pix recebido"
                            body = "Você recebeu um Pix de R$ 450,00 de Ana Clara."
                        },
                        label = { Text("Inter Pix") }
                    )
                    FilterChip(
                        selected = selectedSourceKey == "sms",
                        onClick = {
                            selectedSourceKey = "sms"
                            title = "Itaú SMS"
                            body = "Compra aprovada no cartao final 4321 em Supermercado Extra de R$ 360,00 em 3x."
                        },
                        label = { Text("SMS 3x") }
                    )
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Título da notificação") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = body,
                    onValueChange = { body = it },
                    label = { Text("Texto da notificação") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSimulate(selectedSourceKey, title, body) },
                enabled = body.isNotBlank(),
                modifier = Modifier.testTag("confirm_simulate_notification_button")
            ) {
                Text("Enviar para fila")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}
