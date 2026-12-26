package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.ui.theme.ChampagneDeep
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ChampagneLight
import kotlin.math.roundToInt

/**
 * Identificadores estáveis dos 6 passos do Tutorial Guiado de Primeiro Acesso (Coachmarks).
 */
enum class JuliusTourStepId {
    APP_MENU_ICON,
    MONTHLY_SAVINGS_CARD,
    ADD_TRANSACTION_BUTTON,
    ACCOUNTS_CAROUSEL,
    PLANNING_TAB,
    MORE_TAB
}

data class JuliusTourStep(
    val id: JuliusTourStepId,
    val stepNumber: Int,
    val title: String,
    val description: String,
    val cornerRadiusDp: Float = 18f,
    val paddingDp: Float = 6f,
    val dashboardItemIndex: Int? = null
)

/**
 * Máquina de estados pura e testável do roteiro de 6 passos do tutorial guiado.
 */
object JuliusGuidedTourScript {
    val steps: List<JuliusTourStep> = listOf(
        JuliusTourStep(
            id = JuliusTourStepId.APP_MENU_ICON,
            stepNumber = 1,
            title = "Menu de ajustes e segurança",
            description = "Toque no ícone J para abrir o menu lateral com tema, modo privacidade, biometria, backup e atalhos rápidos.",
            cornerRadiusDp = 16f,
            paddingDp = 6f,
            dashboardItemIndex = 0
        ),
        JuliusTourStep(
            id = JuliusTourStepId.MONTHLY_SAVINGS_CARD,
            stepNumber = 2,
            title = "Economia mensal inteligente",
            description = "Acompanhe seu saldo estimado do mês. Toque em Receitas ou Despesas para abrir a lista completa de cada composição.",
            cornerRadiusDp = 24f,
            paddingDp = 4f,
            dashboardItemIndex = 2
        ),
        JuliusTourStep(
            id = JuliusTourStepId.ADD_TRANSACTION_BUTTON,
            stepNumber = 3,
            title = "Novo lançamento em segundos",
            description = "Use o botão + metálico para registrar despesas, receitas, séries fixas ou compras parceladas com prévia automática.",
            cornerRadiusDp = 28f,
            paddingDp = 6f,
            dashboardItemIndex = null
        ),
        JuliusTourStep(
            id = JuliusTourStepId.ACCOUNTS_CAROUSEL,
            stepNumber = 4,
            title = "Suas contas e cartões",
            description = "Toque em qualquer conta ou cartão para ver a fatura, gerar cobrança PDF/Pix ou marcar como Cartão de terceiro.",
            cornerRadiusDp = 20f,
            paddingDp = 6f,
            dashboardItemIndex = 5
        ),
        JuliusTourStep(
            id = JuliusTourStepId.PLANNING_TAB,
            stepNumber = 5,
            title = "Planejar orçamentos e metas",
            description = "Defina limites mensais por categoria e acompanhe a evolução dos seus cofrinhos em tempo real.",
            cornerRadiusDp = 22f,
            paddingDp = 4f,
            dashboardItemIndex = null
        ),
        JuliusTourStep(
            id = JuliusTourStepId.MORE_TAB,
            stepNumber = 6,
            title = "Notificações e nuvem",
            description = "Ative a captura automática de notificações bancárias, limpe duplicados e sincronize seus dados com segurança.",
            cornerRadiusDp = 22f,
            paddingDp = 4f,
            dashboardItemIndex = null
        )
    )

    val totalSteps: Int get() = steps.size

    fun stepAt(index: Int): JuliusTourStep = steps[index.coerceIn(0, steps.lastIndex)]

    fun isLastStep(index: Int): Boolean = index >= steps.lastIndex

    fun nextIndex(currentIndex: Int): Int? =
        if (isLastStep(currentIndex)) null else (currentIndex + 1).coerceAtMost(steps.lastIndex)

    fun previousIndex(currentIndex: Int): Int =
        (currentIndex - 1).coerceAtLeast(0)
}

/**
 * Registro leve de âncoras de layout (`boundsInRoot`) para evitar acoplamento entre telas e o overlay.
 */
class TourTargetRegistry {
    private val boundsMap = mutableStateMapOf<JuliusTourStepId, Rect>()

    fun register(id: JuliusTourStepId, boundsInRoot: Rect) {
        if (boundsInRoot.width > 0f && boundsInRoot.height > 0f) {
            boundsMap[id] = boundsInRoot
        }
    }

    fun get(id: JuliusTourStepId): Rect? = boundsMap[id]

    fun clear() {
        boundsMap.clear()
    }
}

val LocalTourTargetRegistry = compositionLocalOf<TourTargetRegistry?> { null }

/**
 * Registra as coordenadas globais do Composable como alvo de um passo do tutorial guiado.
 */
fun Modifier.tourTarget(id: JuliusTourStepId): Modifier = composed {
    val registry = LocalTourTargetRegistry.current
    if (registry == null) {
        this
    } else {
        this.onGloballyPositioned { coords ->
            if (coords.isAttached) {
                registry.register(id, coords.boundsInRoot())
            }
        }
    }
}

/**
 * Overlay fullscreen de Coachmarks no estilo Obsidiana & Champanhe.
 * Recorta um holofote luminoso com borda champanhe (`#D4AF6A`) exatamente sobre o elemento destacado
 * e posiciona dinamicamente o cartão explicativo acima ou abaixo conforme o espaço disponível.
 */
@Composable
fun JuliusGuidedTourOverlay(
    stepIndex: Int,
    registry: TourTargetRegistry,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val step = JuliusGuidedTourScript.stepAt(stepIndex)
    val isLast = JuliusGuidedTourScript.isLastStep(stepIndex)

    var overlayOffsetInRoot by remember { mutableStateOf(Offset.Zero) }
    var overlaySize by remember { mutableStateOf(IntSize.Zero) }
    var cardSize by remember { mutableStateOf(IntSize.Zero) }

    val targetBoundsInRoot = registry.get(step.id)
    val padPx = with(density) { step.paddingDp.dp.toPx() }
    val localTargetRect = remember(targetBoundsInRoot, overlayOffsetInRoot, padPx) {
        targetBoundsInRoot?.let { r ->
            Rect(
                left = (r.left - overlayOffsetInRoot.x - padPx).coerceAtLeast(0f),
                top = (r.top - overlayOffsetInRoot.y - padPx).coerceAtLeast(0f),
                right = r.right - overlayOffsetInRoot.x + padPx,
                bottom = r.bottom - overlayOffsetInRoot.y + padPx
            )
        }
    }

    // Anima suavemente o retângulo do holofote ao transitar entre passos
    val hasRect = localTargetRect != null && localTargetRect.width > 0f && localTargetRect.height > 0f
    val animSpec = spring<Float>(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)
    val fallbackLeft = overlaySize.width * 0.2f
    val fallbackTop = overlaySize.height * 0.4f
    val animLeft by animateFloatAsState(localTargetRect?.left ?: fallbackLeft, animSpec, label = "tour_left")
    val animTop by animateFloatAsState(localTargetRect?.top ?: fallbackTop, animSpec, label = "tour_top")
    val animRight by animateFloatAsState(localTargetRect?.right ?: (overlaySize.width * 0.8f), animSpec, label = "tour_right")
    val animBottom by animateFloatAsState(localTargetRect?.bottom ?: (overlaySize.height * 0.5f), animSpec, label = "tour_bottom")
    val animCornerPx by animateFloatAsState(
        with(density) { step.cornerRadiusDp.dp.toPx() },
        tween(260),
        label = "tour_corner"
    )
    val spotlightAlpha by animateFloatAsState(if (hasRect) 1f else 0f, tween(220), label = "tour_spot_alpha")

    val scrimColor = Color(0xFF05070B).copy(alpha = 0.80f)
    val gapPx = with(density) { 16.dp.toPx() }
    val safeMarginPx = with(density) { 18.dp.toPx() }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .zIndex(50f)
            .onGloballyPositioned { coords ->
                overlayOffsetInRoot = coords.positionInRoot()
            }
            .onSizeChanged { overlaySize = it }
            .pointerInput(stepIndex, localTargetRect) {
                detectTapGestures { tap ->
                    // Permite tocar diretamente no elemento destacado para avançar no tutorial
                    if (localTargetRect != null && localTargetRect.contains(tap)) {
                        onNext()
                    }
                }
            }
            .testTag("guided_tour_overlay")
    ) {
        // Scrim + recorte transparente (BlendMode.Clear) + borda champanhe luminosa
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
        ) {
            drawRect(color = scrimColor)

            if (spotlightAlpha > 0.01f && animRight > animLeft && animBottom > animTop) {
                val rectTopLeft = Offset(animLeft, animTop)
                val rectSize = Size(animRight - animLeft, animBottom - animTop)
                val corner = CornerRadius(animCornerPx, animCornerPx)

                // Recorta o holofote sobre o componente real
                drawRoundRect(
                    color = Color.Transparent,
                    topLeft = rectTopLeft,
                    size = rectSize,
                    cornerRadius = corner,
                    blendMode = BlendMode.Clear
                )

                // Halo externo suave em ouro champanhe
                drawRoundRect(
                    color = ChampagneGold.copy(alpha = 0.28f * spotlightAlpha),
                    topLeft = Offset(rectTopLeft.x - 4f, rectTopLeft.y - 4f),
                    size = Size(rectSize.width + 8f, rectSize.height + 8f),
                    cornerRadius = CornerRadius(animCornerPx + 4f, animCornerPx + 4f),
                    style = Stroke(width = 6.dp.toPx())
                )

                // Borda fina metálica champanhe
                drawRoundRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            ChampagneLight.copy(alpha = spotlightAlpha),
                            ChampagneGold.copy(alpha = spotlightAlpha),
                            ChampagneDeep.copy(alpha = spotlightAlpha)
                        )
                    ),
                    topLeft = rectTopLeft,
                    size = rectSize,
                    cornerRadius = corner,
                    style = Stroke(width = 2.dp.toPx())
                )
            }
        }

        // Calcula posição vertical ideal do cartão explicativo (acima ou abaixo do holofote)
        val containerHeightPx = constraints.maxHeight.toFloat()
        val measuredCardHeight = if (cardSize.height > 0) cardSize.height.toFloat() else with(density) { 215.dp.toPx() }
        val targetCenterY = localTargetRect?.center?.y ?: (containerHeightPx * 0.5f)
        val showAbove = targetCenterY > containerHeightPx * 0.52f
        val safeTopPx = safeMarginPx + with(density) { 36.dp.toPx() }
        val safeBottomPx = safeMarginPx + with(density) { 32.dp.toPx() }

        val cardTopPx = if (!hasRect) {
            ((containerHeightPx - measuredCardHeight) / 2f).coerceIn(safeTopPx, (containerHeightPx - measuredCardHeight - safeBottomPx).coerceAtLeast(safeTopPx))
        } else if (showAbove) {
            (localTargetRect!!.top - gapPx - measuredCardHeight)
                .coerceAtLeast(safeTopPx)
        } else {
            (localTargetRect!!.bottom + gapPx)
                .coerceAtMost((containerHeightPx - measuredCardHeight - safeBottomPx).coerceAtLeast(safeTopPx))
        }

        // Cartão explicativo Obsidiana & Champanhe
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset(x = 0, y = cardTopPx.roundToInt()) }
                .padding(horizontal = 16.dp),
            contentAlignment = Alignment.TopCenter
        ) {
            Surface(
                modifier = Modifier
                    .widthIn(max = 440.dp)
                    .fillMaxWidth()
                    .onSizeChanged { cardSize = it }
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {} // Evita que cliques dentro do cartão fechem ou avancem sem querer
                    )
                    .testTag("guided_tour_card"),
                shape = RoundedCornerShape(22.dp),
                color = Color(0xFF131722),
                shadowElevation = 18.dp,
                border = BorderStroke(
                    width = 1.2.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            ChampagneLight.copy(alpha = 0.72f),
                            ChampagneDeep.copy(alpha = 0.35f),
                            ChampagneGold.copy(alpha = 0.65f)
                        )
                    )
                )
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Cabeçalho: "Passo X de 6" + indicadores de progresso
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = ChampagneGold.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.40f))
                        ) {
                            Text(
                                text = "Passo ${step.stepNumber} de ${JuliusGuidedTourScript.totalSteps}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = ChampagneLight,
                                modifier = Modifier
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                                    .testTag("guided_tour_step_label")
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            JuliusGuidedTourScript.steps.forEachIndexed { idx, _ ->
                                val active = idx == stepIndex
                                Box(
                                    modifier = Modifier
                                        .height(6.dp)
                                        .width(if (active) 18.dp else 6.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (active) ChampagneGold
                                            else if (idx < stepIndex) ChampagneGold.copy(alpha = 0.48f)
                                            else Color.White.copy(alpha = 0.18f)
                                        )
                                )
                            }
                        }
                    }

                    // Conteúdo animado entre passos
                    AnimatedContent(
                        targetState = step,
                        transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
                        label = "tour_step_content"
                    ) { currentStep ->
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = currentStep.title,
                                style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp),
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFF6F8FB)
                            )
                            Text(
                                text = currentStep.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFFB6C0D0)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(2.dp))

                    // Ações: Pular • Voltar • Próximo / Concluir
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = onSkip,
                            modifier = Modifier.testTag("guided_tour_skip_button")
                        ) {
                            Text(
                                text = "Pular",
                                color = Color(0xFF9AA4B4),
                                fontWeight = FontWeight.Medium
                            )
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (stepIndex > 0) {
                                TextButton(
                                    onClick = onPrevious,
                                    modifier = Modifier.testTag("guided_tour_prev_button")
                                ) {
                                    Text(
                                        text = "Voltar",
                                        color = ChampagneLight,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                            Button(
                                onClick = onNext,
                                shape = RoundedCornerShape(999.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ChampagneGold,
                                    contentColor = Color(0xFF14110B)
                                ),
                                modifier = Modifier.testTag("guided_tour_next_button")
                            ) {
                                Text(
                                    text = if (isLast) "Concluir" else "Próximo",
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
