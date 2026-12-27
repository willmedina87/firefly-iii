package com.example.ui.components

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.EventRepeat
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material3.Badge
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.data.cloud.CloudSyncStatus
import com.example.data.local.AppSettingsState
import com.example.data.local.ThemeMode

@Composable
fun JuliusSettingsDrawerSheet(
    appSettings: AppSettingsState,
    cloudSyncStatus: CloudSyncStatus,
    isOfflineMode: Boolean,
    pendingNotificationsCount: Int,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onToggleHideAmounts: (Boolean) -> Unit,
    onToggleBiometricLock: (Boolean) -> Unit,
    onToggleBillReminders: (Boolean) -> Unit,
    onExportCsv: () -> Unit,
    onExportJsonBackup: () -> Unit,
    onRestoreJsonBackup: () -> Unit,
    onOpenImportStatement: () -> Unit,
    onScanDuplicates: () -> Unit = {},
    onOpenAiAssistant: () -> Unit = {},
    onOpenAccounts: () -> Unit,
    onOpenCategories: () -> Unit,
    onOpenRecurrences: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenSync: () -> Unit,
    onOpenFullSettings: () -> Unit,
    onRestartGuidedTour: () -> Unit = {},
    onConnectGoogleAccount: () -> Unit,
    onSignOut: () -> Unit
) {
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        onToggleBillReminders(granted)
    }

    ModalDrawerSheet(
        modifier = Modifier
            .fillMaxHeight()
            .width(316.dp)
            .testTag("settings_navigation_drawer"),
        drawerContainerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header com ícone do app e perfil
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 4.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_julius_monogram),
                    contentDescription = stringResource(R.string.cd_app_logo),
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(14.dp)),
                    contentScale = ContentScale.Fit
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Julius",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = "v${BuildConfig.VERSION_NAME}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        text = when {
                            isOfflineMode -> "Modo offline local"
                            cloudSyncStatus.userEmail.isNotBlank() -> cloudSyncStatus.userEmail
                            cloudSyncStatus.userDisplayName.isNotBlank() -> cloudSyncStatus.userDisplayName
                            else -> "Ajustes e configurações"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Aparência (Claro / Escuro / Sistema)
            DrawerSectionLabel(text = "Aparência")
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.DarkMode,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Tema do aplicativo",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    ThemeMode.entries.forEachIndexed { idx, mode ->
                        SegmentedButton(
                            selected = appSettings.themeMode == mode,
                            onClick = { onSelectThemeMode(mode) },
                            shape = SegmentedButtonDefaults.itemShape(
                                index = idx,
                                count = ThemeMode.entries.size
                            ),
                            modifier = Modifier.testTag("drawer_theme_${mode.name.lowercase()}")
                        ) {
                            Text(
                                text = mode.labelPt,
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Privacidade & Segurança
            DrawerSectionLabel(text = "Privacidade & Alertas")
            DrawerSwitchItem(
                icon = Icons.Filled.VisibilityOff,
                title = "Ocultar valores (R$)",
                subtitle = "Modo privacidade na tela",
                checked = appSettings.hideAmounts,
                onCheckedChange = onToggleHideAmounts,
                testTag = "drawer_hide_amounts_switch"
            )
            DrawerSwitchItem(
                icon = Icons.Filled.Fingerprint,
                title = "Biometria / PIN",
                subtitle = "Proteger ao abrir o app",
                checked = appSettings.biometricLockEnabled,
                onCheckedChange = onToggleBiometricLock,
                testTag = "drawer_biometric_switch"
            )
            DrawerSwitchItem(
                icon = Icons.Filled.NotificationsActive,
                title = "Lembretes de boletos",
                subtitle = "Aviso diário de vencimentos",
                checked = appSettings.billRemindersEnabled,
                onCheckedChange = { enable ->
                    if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        onToggleBillReminders(enable)
                    }
                },
                testTag = "drawer_bill_reminders_switch"
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Dados & Backup
            DrawerSectionLabel(text = "Dados & Portabilidade")
            DrawerActionItem(
                icon = Icons.Filled.TableChart,
                label = "Exportar planilha CSV (Excel)",
                onClick = onExportCsv,
                testTag = "drawer_export_csv"
            )
            DrawerActionItem(
                icon = Icons.Filled.CloudDownload,
                label = "Fazer backup completo (JSON)",
                onClick = onExportJsonBackup,
                testTag = "drawer_backup_json"
            )
            DrawerActionItem(
                icon = Icons.Filled.CloudUpload,
                label = "Restaurar backup (JSON)",
                onClick = onRestoreJsonBackup,
                testTag = "drawer_restore_json"
            )
            DrawerActionItem(
                icon = Icons.Filled.UploadFile,
                label = "Importar extrato (OFX / CSV)",
                onClick = onOpenImportStatement,
                testTag = "drawer_import_statement"
            )
            DrawerActionItem(
                icon = Icons.Filled.CleaningServices,
                label = "Limpar lançamentos duplicados",
                onClick = onScanDuplicates,
                testTag = "drawer_scan_duplicates"
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Configurações e Gestão
            DrawerSectionLabel(text = "Configurações & Gestão")
            DrawerActionItem(
                icon = Icons.Outlined.AutoAwesome,
                label = "Análise com IA",
                onClick = onOpenAiAssistant,
                testTag = "drawer_open_ai_assistant"
            )
            NavigationDrawerItem(
                icon = { Icon(Icons.Filled.NotificationsActive, contentDescription = null) },
                label = { Text("Notificações bancárias") },
                badge = if (pendingNotificationsCount > 0) {
                    { Badge { Text(pendingNotificationsCount.coerceAtMost(99).toString()) } }
                } else null,
                selected = false,
                onClick = onOpenNotifications,
                modifier = Modifier
                    .padding(NavigationDrawerItemDefaults.ItemPadding)
                    .testTag("drawer_nav_notifications")
            )
            DrawerActionItem(
                icon = Icons.Filled.CloudSync,
                label = if (isOfflineMode) "Conectar conta Google" else "Sincronização na nuvem",
                onClick = if (isOfflineMode) onConnectGoogleAccount else onOpenSync,
                testTag = "drawer_nav_sync"
            )
            DrawerActionItem(
                icon = Icons.Filled.AccountBalanceWallet,
                label = "Contas e cartões",
                onClick = onOpenAccounts,
                testTag = "drawer_nav_accounts"
            )
            DrawerActionItem(
                icon = Icons.Filled.Category,
                label = "Categorias e subcategorias",
                onClick = onOpenCategories,
                testTag = "drawer_nav_categories"
            )
            DrawerActionItem(
                icon = Icons.Filled.EventRepeat,
                label = "Despesas e receitas fixas",
                onClick = onOpenRecurrences,
                testTag = "drawer_nav_fixed"
            )
            DrawerActionItem(
                icon = Icons.Filled.Settings,
                label = "Todos os ajustes",
                onClick = onOpenFullSettings,
                testTag = "drawer_nav_settings"
            )
            DrawerActionItem(
                icon = Icons.Outlined.Explore,
                label = "Rever tutorial guiado",
                onClick = onRestartGuidedTour,
                testTag = "drawer_restart_tour"
            )

            if (!isOfflineMode) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                DrawerActionItem(
                    icon = Icons.AutoMirrored.Filled.Logout,
                    label = "Sair da conta",
                    onClick = onSignOut,
                    testTag = "drawer_sign_out"
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun DrawerSectionLabel(text: String) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
    )
}

@Composable
private fun DrawerActionItem(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    testTag: String
) {
    NavigationDrawerItem(
        icon = { Icon(icon, contentDescription = null) },
        label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        selected = false,
        onClick = onClick,
        modifier = Modifier
            .padding(NavigationDrawerItemDefaults.ItemPadding)
            .testTag(testTag)
    )
}

@Composable
private fun DrawerSwitchItem(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}
