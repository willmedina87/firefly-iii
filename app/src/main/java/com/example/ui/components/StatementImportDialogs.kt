package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.TransactionType
import com.example.data.repository.DuplicateTransactionGroup
import com.example.ui.theme.LocalJuliusColors
import com.example.util.BrazilianFormatters
import com.example.util.StatementImportPreview
import com.example.util.StatementImportProgress
import kotlin.math.roundToInt

/**
 * Modal bloqueante exibido enquanto o arquivo OFX/CSV está sendo lido e analisado.
 */
@Composable
fun StatementAnalyzingDialog() {
    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("statement_analyzing_dialog"),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Row(
                modifier = Modifier.padding(22.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(28.dp),
                    strokeWidth = 2.8.dp,
                    color = MaterialTheme.colorScheme.primary
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Analisando arquivo...",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Verificando lançamentos e duplicatas no extrato",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

/**
 * Modal de pré-visualização antes de confirmar a importação OFX/CSV.
 * Destaca duplicatas (desmarcadas e bloqueadas por padrão) e permite escolher os itens novos.
 */
@Composable
fun StatementImportPreviewDialog(
    preview: StatementImportPreview,
    onDismiss: () -> Unit,
    onConfirm: (Set<Int>) -> Unit
) {
    val colors = LocalJuliusColors.current
    var selectedIndices by remember(preview) {
        mutableStateOf(preview.items.filter { !it.isDuplicate }.map { it.index }.toSet())
    }
    val selectableIndices = remember(preview) {
        preview.items.filter { !it.isDuplicate }.map { it.index }.toSet()
    }
    val allSelectableChecked = selectableIndices.isNotEmpty() && selectedIndices.size == selectableIndices.size

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .testTag("statement_import_preview_dialog"),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.UploadFile,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Prévia da Importação",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Destino: ${preview.targetAccountName}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Resumo de novos vs duplicados
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        color = colors.income.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, colors.income.copy(alpha = 0.35f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CheckCircle,
                                contentDescription = null,
                                tint = colors.income,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "${preview.newCount} novo(s)",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.income,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        color = colors.warning.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, colors.warning.copy(alpha = 0.35f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ContentCopy,
                                contentDescription = null,
                                tint = colors.warning,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "${preview.duplicateCount} duplicado(s)",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.warning,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                if (selectableIndices.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${selectedIndices.size} de ${selectableIndices.size} selecionado(s)",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        TextButton(
                            onClick = {
                                selectedIndices = if (allSelectableChecked) emptySet() else selectableIndices
                            }
                        ) {
                            Text(if (allSelectableChecked) "Desmarcar todos" else "Selecionar novos")
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(preview.items, key = { it.index }) { item ->
                        val checked = !item.isDuplicate && item.index in selectedIndices
                        val amountColor = when {
                            item.isDuplicate -> MaterialTheme.colorScheme.onSurfaceVariant
                            item.row.type == TransactionType.INCOME -> colors.income
                            else -> colors.expense
                        }
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = if (item.isDuplicate) {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                            },
                            border = BorderStroke(
                                1.dp,
                                if (item.isDuplicate) colors.warning.copy(alpha = 0.25f)
                                else MaterialTheme.colorScheme.outlineVariant
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = checked,
                                    enabled = !item.isDuplicate,
                                    onCheckedChange = { isChecked ->
                                        selectedIndices = if (isChecked) {
                                            selectedIndices + item.index
                                        } else {
                                            selectedIndices - item.index
                                        }
                                    }
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.row.description,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        color = if (item.isDuplicate) {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val subline = buildString {
                                        append(BrazilianFormatters.formatDateBr(item.row.epochDay))
                                        if (item.isDuplicate && !item.duplicateReason.isNullOrBlank()) {
                                            append(" • ")
                                            append(item.duplicateReason)
                                        } else if (!item.suggestedCategoryName.isNullOrBlank()) {
                                            append(" • ")
                                            append(item.suggestedCategoryName)
                                        }
                                    }
                                    Text(
                                        text = subline,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (item.isDuplicate) colors.warning else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                BrlAmountText(
                                    cents = if (item.row.type == TransactionType.EXPENSE) -item.row.amountCents else item.row.amountCents,
                                    showPlusSign = item.row.type == TransactionType.INCOME,
                                    color = amountColor,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Cancelar")
                    }
                    Button(
                        onClick = { onConfirm(selectedIndices) },
                        enabled = selectedIndices.isNotEmpty(),
                        modifier = Modifier
                            .weight(1.4f)
                            .testTag("statement_import_confirm_button")
                    ) {
                        Text(
                            text = if (selectedIndices.isEmpty()) "Nada a importar"
                            else "Importar (${selectedIndices.size})"
                        )
                    }
                }
            }
        }
    }
}

/**
 * Modal bloqueante com barra de progresso em tempo real durante a gravação dos lançamentos importados.
 */
@Composable
fun StatementImportProgressDialog(
    progress: StatementImportProgress
) {
    val fraction = if (progress.total > 0) {
        (progress.processed.toFloat() / progress.total.toFloat()).coerceIn(0f, 1f)
    } else 0f
    val pct = (fraction * 100f).roundToInt()

    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("statement_import_progress_dialog"),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Importando extrato...",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "$pct%",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                LinearProgressIndicator(
                    progress = { fraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )

                Text(
                    text = "${progress.processed} de ${progress.total} lançamento(s) processado(s)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (progress.currentDescription.isNotBlank()) {
                    Text(
                        text = progress.currentDescription,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * Modal de pré-visualização e limpeza de lançamentos duplicados já presentes no banco.
 */
@Composable
fun DuplicateCleanupDialog(
    groups: List<DuplicateTransactionGroup>,
    onDismiss: () -> Unit,
    onConfirmDelete: (List<Long>) -> Unit
) {
    val colors = LocalJuliusColors.current
    var selectedGroupKeys by remember(groups) {
        mutableStateOf(groups.map { it.key }.toSet())
    }
    val idsToDelete = remember(groups, selectedGroupKeys) {
        groups.filter { it.key in selectedGroupKeys }.flatMap { g -> g.duplicates.map { it.id } }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .testTag("duplicate_cleanup_dialog"),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CleaningServices,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Limpar Duplicados",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${groups.size} grupo(s) encontrado(s) • 1 cópia será mantida por grupo",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(groups, key = { it.key }) { group ->
                        val checked = group.key in selectedGroupKeys
                        val keep = group.keep
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = { isChecked ->
                                        selectedGroupKeys = if (isChecked) {
                                            selectedGroupKeys + group.key
                                        } else {
                                            selectedGroupKeys - group.key
                                        }
                                    }
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = keep.description,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${BrazilianFormatters.formatDateBr(keep.epochDay)} • ${group.accountName}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "Mantém 1 • Remove ${group.duplicates.size} cópia(s)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.warning,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                BrlAmountText(
                                    cents = if (keep.type == TransactionType.EXPENSE) -keep.amountCents else keep.amountCents,
                                    showPlusSign = keep.type == TransactionType.INCOME,
                                    color = if (keep.type == TransactionType.INCOME) colors.income else colors.expense,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Cancelar")
                    }
                    Button(
                        onClick = { onConfirmDelete(idsToDelete) },
                        enabled = idsToDelete.isNotEmpty(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.expense,
                            contentColor = MaterialTheme.colorScheme.onError
                        ),
                        modifier = Modifier
                            .weight(1.4f)
                            .testTag("duplicate_cleanup_confirm_button")
                    ) {
                        Text("Remover (${idsToDelete.size})")
                    }
                }
            }
        }
    }
}
