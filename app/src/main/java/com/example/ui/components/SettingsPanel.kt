package com.example.ui.components

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.AppSettingsState
import com.example.data.local.ThemeMode
import com.example.data.model.AccountEntity

@Composable
fun SettingsPanel(
    settings: AppSettingsState,
    accounts: List<AccountEntity>,
    isOfflineMode: Boolean,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onToggleHideAmounts: (Boolean) -> Unit,
    onToggleBiometricLock: (Boolean) -> Unit,
    onToggleBillReminders: (Boolean) -> Unit,
    onExportCsv: () -> Unit,
    onExportJsonBackup: () -> Unit,
    onRestoreJsonBackup: () -> Unit,
    onImportStatement: (targetAccountId: Long) -> Unit,
    onScanDuplicates: () -> Unit = {},
    onRestartGuidedTour: () -> Unit = {},
    onConnectGoogleAccount: () -> Unit,
    modifier: Modifier = Modifier
) {
    var importAccountId by remember(accounts) {
        mutableStateOf(accounts.firstOrNull()?.id ?: 0L)
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        onToggleBillReminders(granted)
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Aparência (Claro / Escuro / Sistema)
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.DarkMode,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column {
                        Text("Aparência", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "Escolha entre tema claro, escuro ou seguir o Android",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    ThemeMode.entries.forEachIndexed { idx, mode ->
                        SegmentedButton(
                            selected = settings.themeMode == mode,
                            onClick = { onSelectThemeMode(mode) },
                            shape = SegmentedButtonDefaults.itemShape(index = idx, count = ThemeMode.entries.size),
                            modifier = Modifier.testTag("theme_mode_${mode.name.lowercase()}")
                        ) {
                            Text(mode.labelPt, maxLines = 1)
                        }
                    }
                }
            }
        }

        // Privacidade, Segurança e Lembretes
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
                Text("Privacidade & Segurança", style = MaterialTheme.typography.titleMedium)

                SettingsSwitchRow(
                    icon = Icons.Filled.VisibilityOff,
                    title = "Ocultar valores (Modo Privacidade)",
                    subtitle = "Mascara todos os saldos em R$ com bolinhas ao abrir o app",
                    checked = settings.hideAmounts,
                    onCheckedChange = onToggleHideAmounts,
                    testTag = "settings_hide_amounts_switch"
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                SettingsSwitchRow(
                    icon = Icons.Filled.Fingerprint,
                    title = "Bloqueio por Biometria / PIN",
                    subtitle = "Exige digital, rosto ou senha do aparelho ao abrir o Julius",
                    checked = settings.biometricLockEnabled,
                    onCheckedChange = onToggleBiometricLock,
                    testTag = "settings_biometric_switch"
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                SettingsSwitchRow(
                    icon = Icons.Filled.NotificationsActive,
                    title = "Lembretes de Contas a Pagar",
                    subtitle = "Avisa diariamente quando houver boletos vencendo hoje ou amanhã",
                    checked = settings.billRemindersEnabled,
                    onCheckedChange = { enable ->
                        if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            onToggleBillReminders(enable)
                        }
                    },
                    testTag = "settings_bill_reminders_switch"
                )
            }
        }

        // Portabilidade de Dados: CSV, Backup JSON, Importar OFX/CSV
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Backup & Importação", style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "Exporte planilhas para Excel/Sheets, faça backup completo em JSON ou importe extratos OFX/CSV do Nubank, Inter e outros bancos.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                FilledTonalButton(
                    onClick = onExportCsv,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_export_csv_button")
                ) {
                    Icon(Icons.Filled.TableChart, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Exportar transações em CSV (Excel)")
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onExportJsonBackup,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("settings_backup_json_button")
                    ) {
                        Icon(Icons.Filled.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Backup JSON")
                    }
                    OutlinedButton(
                        onClick = onRestoreJsonBackup,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("settings_restore_json_button")
                    ) {
                        Icon(Icons.Filled.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Restaurar")
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                Text("Importar extrato/fatura (CSV ou OFX)", style = MaterialTheme.typography.titleSmall)
                if (accounts.isNotEmpty()) {
                    AccountDropdownField(
                        label = "Conta de destino da importação",
                        accounts = accounts,
                        selectedAccountId = importAccountId,
                        onSelect = { importAccountId = it }
                    )
                }
                Button(
                    onClick = { onImportStatement(importAccountId) },
                    enabled = importAccountId > 0L,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_import_statement_button")
                ) {
                    Icon(Icons.Filled.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Selecionar arquivo CSV ou OFX")
                }

                OutlinedButton(
                    onClick = onScanDuplicates,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_scan_duplicates_button")
                ) {
                    Icon(Icons.Filled.CleaningServices, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Limpar lançamentos duplicados")
                }
            }
        }

        // Ajuda & Tutorial Guiado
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
                Text("Ajuda & Tutorial", style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "Reveja a apresentação interativa com os principais atalhos e recursos do Julius.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedButton(
                    onClick = onRestartGuidedTour,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_restart_tour_button")
                ) {
                    Icon(Icons.Outlined.Explore, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Rever tutorial guiado")
                }
            }
        }

        if (isOfflineMode) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Modo Offline Ativo", style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = "Seus dados estão salvos apenas neste aparelho. Conecte uma conta Google para sincronizar em tempo real com outro celular.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = onConnectGoogleAccount,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Conectar conta Google")
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
            )
            Column {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(modifier = Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}
