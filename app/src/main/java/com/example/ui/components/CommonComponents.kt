package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LocalHospital
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.Pix
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.AccountEntity
import com.example.data.model.CardBrand
import com.example.data.model.LaunchNature
import com.example.data.model.SeriesEditScope
import com.example.data.model.TransactionDisplay
import com.example.data.model.TransactionType
import com.example.ui.theme.ExpenseCoral
import com.example.ui.theme.LocalHideAmounts
import com.example.ui.theme.LocalJuliusColors
import com.example.ui.theme.PlusJakartaSansFamily
import com.example.ui.theme.PresetColorPalette
import com.example.util.BrazilianFormatters
import java.time.YearMonth

object IconRegistry {
    val categoryIconKeys = listOf(
        "shopping_cart", "restaurant", "directions_car", "home",
        "local_hospital", "movie", "school", "shopping_bag",
        "work", "bolt", "trending_up", "category"
    )

    fun iconFor(key: String?): ImageVector = when (key) {
        "pix" -> Icons.Outlined.Pix
        "credit_card" -> Icons.Outlined.CreditCard
        "wallet" -> Icons.Outlined.AccountBalanceWallet
        "savings" -> Icons.Outlined.Savings
        "shopping_cart" -> Icons.Outlined.ShoppingCart
        "restaurant" -> Icons.Outlined.Restaurant
        "directions_car" -> Icons.Outlined.DirectionsCar
        "home" -> Icons.Outlined.Home
        "local_hospital" -> Icons.Outlined.LocalHospital
        "movie" -> Icons.Outlined.Movie
        "school" -> Icons.Outlined.School
        "shopping_bag" -> Icons.Outlined.ShoppingBag
        "work" -> Icons.Outlined.WorkOutline
        "bolt" -> Icons.Outlined.Bolt
        "trending_up" -> Icons.AutoMirrored.Outlined.TrendingUp
        "transfer" -> Icons.Outlined.SwapHoriz
        "account_balance" -> Icons.Outlined.AccountBalance
        else -> Icons.Outlined.Category
    }
}

@Composable
fun AccountBrandBadge(
    account: AccountEntity,
    size: Dp = 40.dp,
    modifier: Modifier = Modifier
) {
    when {
        account.cardBrand == CardBrand.NUBANK -> {
            Image(
                painter = painterResource(id = R.drawable.ic_card_nubank),
                contentDescription = "Cartão Nubank",
                modifier = modifier
                    .size(size)
                    .clip(RoundedCornerShape(10.dp)),
                contentScale = ContentScale.Fit
            )
        }
        account.cardBrand == CardBrand.INTER -> {
            Image(
                painter = painterResource(id = R.drawable.ic_card_inter),
                contentDescription = "Cartão Inter",
                modifier = modifier
                    .size(size)
                    .clip(RoundedCornerShape(10.dp)),
                contentScale = ContentScale.Fit
            )
        }
        account.cardBrand != CardBrand.NONE && account.cardBrand != CardBrand.GENERIC -> {
            val brandColor = Color(account.cardBrand.brandColorHex)
            Box(
                modifier = modifier
                    .size(size)
                    .clip(RoundedCornerShape(10.dp))
                    .background(brandColor),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = account.cardBrand.shortBadge.ifBlank { account.name.take(2).uppercase() },
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1
                )
            }
        }
        else -> {
            val accent = Color(account.colorHex)
            Box(
                modifier = modifier
                    .size(size)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = IconRegistry.iconFor(account.iconKey),
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(size * 0.54f)
                )
            }
        }
    }
}

@Composable
fun CardBrandIconPreview(
    brand: CardBrand,
    size: Dp = 32.dp
) {
    when (brand) {
        CardBrand.NUBANK -> Image(
            painter = painterResource(id = R.drawable.ic_card_nubank),
            contentDescription = "Nubank",
            modifier = Modifier
                .size(size)
                .clip(RoundedCornerShape(8.dp))
        )
        CardBrand.INTER -> Image(
            painter = painterResource(id = R.drawable.ic_card_inter),
            contentDescription = "Inter",
            modifier = Modifier
                .size(size)
                .clip(RoundedCornerShape(8.dp))
        )
        CardBrand.NONE, CardBrand.GENERIC -> Box(
            modifier = Modifier
                .size(size)
                .clip(RoundedCornerShape(8.dp))
                .background(Color(brand.brandColorHex).copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.CreditCard,
                contentDescription = brand.labelPt,
                tint = Color(brand.brandColorHex),
                modifier = Modifier.size(size * 0.6f)
            )
        }
        else -> Box(
            modifier = Modifier
                .size(size)
                .clip(RoundedCornerShape(8.dp))
                .background(Color(brand.brandColorHex)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = brand.shortBadge,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1
            )
        }
    }
}

@Composable
fun formatBrlRespectingPrivacy(cents: Long, showPlusSign: Boolean = false): String {
    return if (LocalHideAmounts.current) {
        "R$ •••••"
    } else {
        BrazilianFormatters.formatBrl(cents, showPlusSign = showPlusSign)
    }
}

@Composable
fun BrlAmountText(
    cents: Long,
    modifier: Modifier = Modifier,
    showPlusSign: Boolean = false,
    color: Color = MaterialTheme.colorScheme.onSurface,
    style: TextStyle = MaterialTheme.typography.titleMedium,
    fontWeight: FontWeight = FontWeight.Bold
) {
    val hideAmounts = LocalHideAmounts.current
    Text(
        text = if (hideAmounts) "R$ •••••" else BrazilianFormatters.formatBrl(cents, showPlusSign = showPlusSign),
        modifier = modifier,
        color = color,
        style = style.copy(
            fontFamily = PlusJakartaSansFamily,
            fontFeatureSettings = "tnum",
            fontWeight = fontWeight
        ),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
fun MonthSelectorBar(
    yearMonth: YearMonth,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onGoToCurrentMonth: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val isCurrentMonth = yearMonth == BrazilianFormatters.currentYearMonth()
    val colors = LocalJuliusColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        IconButton(
            onClick = onPrevious,
            modifier = Modifier
                .size(36.dp)
                .testTag("month_previous_button")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                contentDescription = stringResource(R.string.cd_previous_month),
                modifier = Modifier.size(22.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.width(6.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = BrazilianFormatters.formatMonthYearBr(yearMonth),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = colors.champagne,
                modifier = Modifier.testTag("month_selector_label")
            )
            if (!isCurrentMonth && onGoToCurrentMonth != null) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    border = BorderStroke(1.dp, colors.champagne.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .clickable(onClick = onGoToCurrentMonth)
                        .testTag("month_today_button")
                ) {
                    Text(
                        text = "Hoje",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.width(6.dp))
        IconButton(
            onClick = onNext,
            modifier = Modifier
                .size(36.dp)
                .testTag("month_next_button")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                contentDescription = stringResource(R.string.cd_next_month),
                modifier = Modifier.size(22.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        if (actionLabel != null && onActionClick != null) {
            TextButton(
                onClick = onActionClick,
                modifier = Modifier.testTag("section_action_${title.lowercase().replace(" ", "_")}")
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
fun TransactionRowItem(
    item: TransactionDisplay,
    onClick: () -> Unit,
    onToggleSettled: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val tx = item.transaction
    val today = BrazilianFormatters.currentEpochDay()
    val colors = LocalJuliusColors.current
    val (accentColor, badgeBg, signedCents, showPlus) = when (tx.type) {
        TransactionType.INCOME -> Quad(colors.income, colors.incomeSoft, tx.amountCents, true)
        TransactionType.EXPENSE -> Quad(colors.expense, colors.expenseSoft, -tx.amountCents, false)
        TransactionType.TRANSFER -> Quad(colors.transfer, colors.transferSoft, tx.amountCents, false)
    }

    val iconTint = item.categoryColorHex?.let { Color(it) } ?: accentColor
    val iconVector = if (tx.type == TransactionType.TRANSFER) {
        Icons.Outlined.SwapHoriz
    } else {
        IconRegistry.iconFor(item.categoryIconKey)
    }

    val isOverduePending = !tx.isSettled && tx.dueEpochDay < today
    val statusDotColor = when {
        tx.isSettled -> colors.income
        isOverduePending -> colors.expense
        else -> colors.warning
    }
    val statusLabel = when {
        tx.isSettled -> "Efetivada"
        isOverduePending -> "Vencida"
        item.isVirtualProjection -> "Prevista"
        else -> "Pendente"
    }
    val statusBg = when {
        tx.isSettled -> colors.incomeSoft
        isOverduePending -> colors.expenseSoft
        else -> colors.warningContainer
    }
    val statusFg = when {
        tx.isSettled -> colors.income
        isOverduePending -> colors.expense
        else -> colors.onWarningContainer
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("transaction_item_${tx.id}"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (item.sourceCardBrand != CardBrand.NONE && item.sourceCardBrand != CardBrand.GENERIC) {
                CardBrandIconPreview(brand = item.sourceCardBrand, size = 42.dp)
            } else {
                val wellTint = if (item.categoryColorHex != null) iconTint else colors.champagne
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(wellTint.copy(alpha = if (colors.isDark) 0.13f else 0.12f))
                        .border(1.dp, wellTint.copy(alpha = 0.28f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = iconVector,
                        contentDescription = null,
                        tint = wellTint,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(statusDotColor)
                    )
                    Text(
                        text = tx.description,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                val categoryPath = listOfNotNull(item.categoryName, item.subcategoryName).joinToString(" › ")
                val subtitle = when (tx.type) {
                    TransactionType.TRANSFER -> "${item.sourceAccountName} → ${item.destinationAccountName.orEmpty()}"
                    else -> listOf(categoryPath, item.sourceAccountName).filter { it.isNotBlank() }.joinToString(" • ")
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = statusBg,
                        modifier = if (onToggleSettled != null) {
                            Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable(onClick = onToggleSettled)
                                .testTag("toggle_settled_${tx.id}")
                        } else Modifier
                    ) {
                        Text(
                            text = statusLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = statusFg,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    if (tx.launchNature == LaunchNature.FIXED) {
                        MiniTagPill(
                            label = "Fixa",
                            background = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    } else if (tx.launchNature == LaunchNature.INSTALLMENT && tx.installmentTotal != null) {
                        MiniTagPill(
                            label = "${tx.installmentIndex ?: 1}/${tx.installmentTotal}",
                            background = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                    if (item.isExcludedFromBudget) {
                        MiniTagPill(
                            label = "Terceiro",
                            background = colors.warningContainer,
                            contentColor = colors.onWarningContainer
                        )
                    }
                    item.tags.take(2).forEach { tag ->
                        MiniTagPill(
                            label = "#$tag",
                            background = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Column(horizontalAlignment = Alignment.End) {
                BrlAmountText(
                    cents = signedCents,
                    showPlusSign = showPlus,
                    color = accentColor,
                    style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.sp),
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(2.dp))
                val dateLabel = if (tx.dueEpochDay != tx.epochDay) {
                    "Venc. ${BrazilianFormatters.formatDateShortBr(tx.dueEpochDay)}"
                } else {
                    BrazilianFormatters.formatDateShortBr(tx.epochDay)
                }
                Text(
                    text = dateLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

private data class Quad<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)

@Composable
fun MiniTagPill(
    label: String,
    background: Color,
    contentColor: Color
) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = background
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = contentColor,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun EmptyStateCard(
    title: String,
    description: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    showIllustration: Boolean = true,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (showIllustration) {
                Image(
                    painter = painterResource(id = R.drawable.img_empty_finance_1797956480107),
                    contentDescription = stringResource(R.string.cd_empty_illustration),
                    modifier = Modifier
                        .height(132.dp)
                        .clip(RoundedCornerShape(16.dp)),
                    contentScale = ContentScale.Fit
                )
                Spacer(modifier = Modifier.height(16.dp))
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            if (actionLabel != null && onAction != null) {
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = onAction,
                    modifier = Modifier.testTag("empty_state_action_button")
                ) {
                    Text(actionLabel)
                }
            }
        }
    }
}

@Composable
fun ColorPickerRow(
    selectedColorHex: Long,
    onColorSelected: (Long) -> Unit
) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(PresetColorPalette) { hex ->
            val selected = hex == selectedColorHex
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(Color(hex))
                    .border(
                        width = if (selected) 3.dp else 1.dp,
                        color = if (selected) MaterialTheme.colorScheme.onSurface else Color.White.copy(alpha = 0.6f),
                        shape = CircleShape
                    )
                    .clickable { onColorSelected(hex) },
                contentAlignment = Alignment.Center
            ) {
                if (selected) {
                    Icon(
                        imageVector = Icons.Outlined.Check,
                        contentDescription = "Cor selecionada",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun ConfirmDeleteDialog(
    title: String,
    message: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, style = MaterialTheme.typography.titleLarge) },
        text = { Text(message, style = MaterialTheme.typography.bodyMedium) },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = ExpenseCoral),
                modifier = Modifier.testTag("confirm_delete_button")
            ) {
                Text("Excluir")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}

@Composable
fun SeriesScopeSelectionDialog(
    title: String,
    description: String,
    isDestructive: Boolean = false,
    onSelectScope: (SeriesEditScope) -> Unit,
    onDismiss: () -> Unit
) {
    val accent = if (isDestructive) ExpenseCoral else MaterialTheme.colorScheme.primary
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                SeriesEditScope.entries.forEach { scope ->
                    val sub = if (isDestructive) {
                        when (scope) {
                            SeriesEditScope.ONLY_THIS -> "Remove ou pula somente esta ocorrência"
                            SeriesEditScope.THIS_AND_FOLLOWING -> "Encerra a série a partir deste mês, mantendo meses passados"
                            SeriesEditScope.ALL -> "Apaga todos os lançamentos da série, inclusive anteriores"
                        }
                    } else {
                        scope.subtitlePt
                    }
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onSelectScope(scope) }
                            .testTag("series_scope_${scope.name.lowercase()}"),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = scope.labelPt,
                                style = MaterialTheme.typography.titleSmall,
                                color = if (isDestructive && scope == SeriesEditScope.ALL) ExpenseCoral else MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = sub,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}

/**
 * Linha de transação com deslize bidirecional:
 * - Deslizar para a direita (StartToEnd): alterna instantaneamente entre Pendente e Efetivada
 *   com cor/ícone indicando a ação atual ("Efetivar" em verde ou "Tornar pendente" em âmbar).
 * - Deslizar para a esquerda (EndToStart, opcional): aciona exclusão quando `onSwipeDelete` é informado.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SwipeableTransactionRow(
    item: TransactionDisplay,
    onClick: () -> Unit,
    onToggleSettled: () -> Unit,
    onSwipeDelete: (() -> Boolean)? = null,
    modifier: Modifier = Modifier
) {
    val colors = LocalJuliusColors.current
    val currentOnToggleSettled by rememberUpdatedState(onToggleSettled)
    val currentOnSwipeDelete by rememberUpdatedState(onSwipeDelete)
    val isSettled = item.transaction.isSettled

    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            when (value) {
                SwipeToDismissBoxValue.StartToEnd -> {
                    currentOnToggleSettled()
                    false
                }
                SwipeToDismissBoxValue.EndToStart -> {
                    currentOnSwipeDelete?.invoke() ?: false
                }
                SwipeToDismissBoxValue.Settled -> false
            }
        }
    )

    SwipeToDismissBox(
        state = dismissState,
        modifier = modifier,
        enableDismissFromStartToEnd = true,
        enableDismissFromEndToStart = onSwipeDelete != null,
        backgroundContent = {
            val direction = dismissState.dismissDirection
            val startActionColor = if (isSettled) colors.warning else colors.income
            val bgColor = when (direction) {
                SwipeToDismissBoxValue.StartToEnd -> startActionColor.copy(alpha = 0.22f)
                SwipeToDismissBoxValue.EndToStart -> colors.expense.copy(alpha = 0.22f)
                SwipeToDismissBoxValue.Settled -> Color.Transparent
            }
            val alignment = when (direction) {
                SwipeToDismissBoxValue.StartToEnd -> Alignment.CenterStart
                else -> Alignment.CenterEnd
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(16.dp))
                    .background(bgColor)
                    .padding(horizontal = 20.dp),
                contentAlignment = alignment
            ) {
                if (direction == SwipeToDismissBoxValue.StartToEnd) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (isSettled) Icons.Outlined.Schedule else Icons.Outlined.CheckCircle,
                            contentDescription = if (isSettled) "Tornar pendente" else "Efetivar",
                            tint = startActionColor,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = if (isSettled) "Tornar pendente" else "Efetivar",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = startActionColor
                        )
                    }
                } else if (direction == SwipeToDismissBoxValue.EndToStart && onSwipeDelete != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Excluir",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.expense
                        )
                        Icon(
                            imageVector = Icons.Outlined.Delete,
                            contentDescription = "Excluir",
                            tint = colors.expense,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    ) {
        TransactionRowItem(
            item = item,
            onClick = onClick,
            onToggleSettled = onToggleSettled
        )
    }
}
