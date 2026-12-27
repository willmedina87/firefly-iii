package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ai.AiAnalysisMode
import com.example.ai.AiAnalysisResult
import com.example.ai.AiCapability
import com.example.ai.AiInsight
import com.example.ai.AiInsightSeverity
import com.example.ai.AiPrivacyLevel
import com.example.ai.AiProviderKind
import com.example.ai.DirectApiAiProvider
import com.example.ai.FinancialContextBuilder
import com.example.ai.FinancialPromptFormatter
import com.example.ai.LocalFinancialAnalyzer
import com.example.data.local.AppSettingsState
import com.example.ui.FireflyUiState
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ChampagneLight
import com.example.ui.theme.LocalJuliusColors
import kotlinx.coroutines.launch

/**
 * Central de Análise Financeira com IA do Julius (Obsidiana & Champanhe).
 * Oferece 3 modos livres à escolha do usuário:
 * 1) Local (Offline / Grátis)
 * 2) Minha IA (Prompt pronto para ChatGPT, Gemini, Claude, DeepSeek, etc. sem API)
 * 3) API Direta opcional (chave própria salva somente no aparelho)
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AiAssistantSheet(
    uiState: FireflyUiState,
    appSettings: AppSettingsState,
    onSelectMode: (AiAnalysisMode) -> Unit,
    onSelectPrivacyLevel: (AiPrivacyLevel) -> Unit,
    onSaveApiConfig: (provider: AiProviderKind, apiKey: String, model: String, baseUrl: String) -> Unit,
    onClearApiKey: () -> Unit,
    onReadApiKey: () -> String,
    onShowMessage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalJuliusColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val mode = appSettings.aiAnalysisMode
    val privacyLevel = appSettings.aiPrivacyLevel

    var selectedCapability by remember { mutableStateOf(AiCapability.MONTHLY_HEALTH_CHECK) }
    var customQuestion by remember { mutableStateOf("") }
    var showPromptPreview by remember { mutableStateOf(false) }

    var isRunning by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var analysisResult by remember { mutableStateOf<AiAnalysisResult?>(null) }
    var freeformAnswer by remember { mutableStateOf<String?>(null) }

    // Configuração opcional da API Direta
    var showApiConfigEditor by remember { mutableStateOf(!appSettings.aiHasApiKey) }
    var selectedApiProvider by remember(appSettings.aiApiProvider) { mutableStateOf(appSettings.aiApiProvider) }
    var apiKeyInput by remember { mutableStateOf("") }
    var apiModelInput by remember(appSettings.aiApiModel, selectedApiProvider) {
        mutableStateOf(appSettings.aiApiModel.ifBlank { selectedApiProvider.defaultModel })
    }
    var apiBaseUrlInput by remember(appSettings.aiApiBaseUrl, selectedApiProvider) {
        mutableStateOf(appSettings.aiApiBaseUrl.ifBlank { selectedApiProvider.defaultBaseUrl })
    }

    val snapshot = remember(uiState.reportTransactions, uiState.monthTransactions, uiState.budgets, uiState.monthlyCashFlow, uiState.reportFilter, privacyLevel) {
        FinancialContextBuilder.buildSnapshot(uiState = uiState, privacyLevel = privacyLevel)
    }
    val generatedPrompt = remember(snapshot, selectedCapability, customQuestion) {
        FinancialPromptFormatter.buildPrompt(
            snapshot = snapshot,
            capability = selectedCapability,
            customQuestion = customQuestion
        )
    }

    fun copyToClipboard(label: String, text: String, feedback: String) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        cm?.setPrimaryClip(ClipData.newPlainText(label, text))
        onShowMessage(feedback)
    }

    fun sharePromptToExternalAi(text: String) {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Análise financeira Julius — ${snapshot.periodLabel}")
            putExtra(Intent.EXTRA_TEXT, text)
        }
        val chooser = Intent.createChooser(sendIntent, "Enviar para sua IA favorita")
        runCatching { context.startActivity(chooser) }
            .onFailure { onShowMessage("Não foi possível abrir o compartilhamento neste aparelho.") }
    }

    fun runLocalAnalysis() {
        scope.launch {
            isRunning = true
            errorMessage = null
            analysisResult = null
            freeformAnswer = null
            val analyzer = LocalFinancialAnalyzer()
            if (selectedCapability == AiCapability.FREEFORM_QA) {
                if (customQuestion.isBlank()) {
                    errorMessage = "Digite sua pergunta antes de consultar."
                } else {
                    analyzer.ask(snapshot, customQuestion).fold(
                        onSuccess = { freeformAnswer = it },
                        onFailure = { errorMessage = it.localizedMessage ?: "Erro na análise local." }
                    )
                }
            } else {
                analyzer.analyze(snapshot, selectedCapability).fold(
                    onSuccess = { analysisResult = it },
                    onFailure = { errorMessage = it.localizedMessage ?: "Erro na análise local." }
                )
            }
            isRunning = false
        }
    }

    fun runDirectApiAnalysis() {
        val key = onReadApiKey()
        if (key.isBlank()) {
            showApiConfigEditor = true
            errorMessage = "Informe e salve sua chave de API abaixo para usar o modo API Direta."
            return
        }
        if (selectedCapability == AiCapability.FREEFORM_QA && customQuestion.isBlank()) {
            errorMessage = "Digite sua pergunta antes de enviar para a IA."
            return
        }
        scope.launch {
            isRunning = true
            errorMessage = null
            analysisResult = null
            freeformAnswer = null
            val provider = DirectApiAiProvider(
                kind = appSettings.aiApiProvider,
                apiKey = key,
                modelOverride = appSettings.aiApiModel,
                baseUrlOverride = appSettings.aiApiBaseUrl
            )
            if (selectedCapability == AiCapability.FREEFORM_QA) {
                provider.ask(snapshot, customQuestion).fold(
                    onSuccess = { freeformAnswer = it },
                    onFailure = { errorMessage = it.localizedMessage ?: "Falha na consulta à IA." }
                )
            } else {
                provider.analyze(snapshot, selectedCapability).fold(
                    onSuccess = { analysisResult = it },
                    onFailure = { errorMessage = it.localizedMessage ?: "Falha na análise com IA." }
                )
            }
            isRunning = false
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
                .padding(bottom = 28.dp)
                .testTag("ai_assistant_sheet"),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Cabeçalho
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(ChampagneGold.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AutoAwesome,
                        contentDescription = null,
                        tint = ChampagneGold,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Análise com IA",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${snapshot.periodLabel} • ${snapshot.transactionCount} lançamento(s)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Seletor de Modo (Local | Minha IA | API Direta)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Como deseja analisar?",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    AiAnalysisMode.entries.forEachIndexed { idx, item ->
                        SegmentedButton(
                            selected = mode == item,
                            onClick = {
                                onSelectMode(item)
                                errorMessage = null
                            },
                            shape = SegmentedButtonDefaults.itemShape(idx, AiAnalysisMode.entries.size),
                            modifier = Modifier.testTag("ai_mode_${item.name.lowercase()}")
                        ) {
                            Text(
                                text = item.shortLabelPt,
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1
                            )
                        }
                    }
                }
                val modeHint = when (mode) {
                    AiAnalysisMode.LOCAL_OFFLINE -> "100% gratuito e offline direto no aparelho, sem internet nem chave de API."
                    AiAnalysisMode.EXTERNAL_PROMPT -> "Gera um resumo pronto para enviar no app que você já usa (ChatGPT, Gemini, Claude, DeepSeek, etc.)."
                    AiAnalysisMode.DIRECT_API -> "Consulta direto no Julius usando sua chave de API (Gemini e Groq possuem plano gratuito)."
                }
                Text(
                    text = modeHint,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Objetivo da análise
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Objetivo",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AiCapability.entries.forEach { cap ->
                        FilterChip(
                            selected = selectedCapability == cap,
                            onClick = {
                                selectedCapability = cap
                                errorMessage = null
                            },
                            label = { Text(cap.shortLabelPt) },
                            modifier = Modifier.testTag("ai_cap_${cap.name.lowercase()}")
                        )
                    }
                }
            }

            // Campo de pergunta livre
            if (selectedCapability == AiCapability.FREEFORM_QA) {
                OutlinedTextField(
                    value = customQuestion,
                    onValueChange = { customQuestion = it },
                    label = { Text("Sua pergunta sobre finanças") },
                    placeholder = { Text("Ex.: Onde posso cortar gastos para sobrar R$ 500 por mês?") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ai_custom_question_field")
                )
            }

            // Privacidade dos dados
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Lock,
                            contentDescription = null,
                            tint = colors.champagne,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Privacidade dos dados (cartões de terceiro sempre excluídos)",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AiPrivacyLevel.entries.forEach { level ->
                            FilterChip(
                                selected = privacyLevel == level,
                                onClick = { onSelectPrivacyLevel(level) },
                                label = {
                                    Text(
                                        text = if (level == AiPrivacyLevel.AGGREGATED_ONLY) "Somente resumo" else "Resumo + itens",
                                        maxLines = 1
                                    )
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    Text(
                        text = privacyLevel.descriptionPt,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Prévia expansível do prompt (para transparência antes de enviar)
            if (mode != AiAnalysisMode.LOCAL_OFFLINE) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showPromptPreview = !showPromptPreview }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Prévia do texto a enviar (${generatedPrompt.length} caracteres)",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.champagne,
                                fontWeight = FontWeight.Medium
                            )
                            Icon(
                                imageVector = if (showPromptPreview) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        if (showPromptPreview) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                            Text(
                                text = generatedPrompt,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }
            }

            // Configuração opcional para API Direta
            if (mode == AiAnalysisMode.DIRECT_API) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showApiConfigEditor = !showApiConfigEditor },
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Key,
                                    contentDescription = null,
                                    tint = colors.champagne,
                                    modifier = Modifier.size(18.dp)
                                )
                                Column {
                                    Text(
                                        text = if (appSettings.aiHasApiKey) "Chave salva: ${appSettings.aiApiProvider.labelPt}" else "Configurar chave de API (opcional)",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "Salva somente neste aparelho, nunca na nuvem",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Icon(
                                imageVector = if (showApiConfigEditor) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        if (showApiConfigEditor) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                AiProviderKind.apiProviders.forEach { provider ->
                                    val label = if (provider.hasFreeTierHint) "${provider.labelPt} ★" else provider.labelPt
                                    FilterChip(
                                        selected = selectedApiProvider == provider,
                                        onClick = {
                                            selectedApiProvider = provider
                                            apiModelInput = provider.defaultModel
                                            apiBaseUrlInput = provider.defaultBaseUrl
                                        },
                                        label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                                    )
                                }
                            }
                            Text(
                                text = "★ Possui opção com plano gratuito pelo provedor.",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.champagne
                            )
                            OutlinedTextField(
                                value = apiKeyInput,
                                onValueChange = { apiKeyInput = it },
                                label = {
                                    Text(
                                        if (appSettings.aiHasApiKey) "Nova chave de API (deixe vazio para manter atual)"
                                        else "Cole sua chave de API"
                                    )
                                },
                                visualTransformation = PasswordVisualTransformation(),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = apiModelInput,
                                onValueChange = { apiModelInput = it },
                                label = { Text("Modelo (opcional)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            if (selectedApiProvider == AiProviderKind.OPENAI_COMPATIBLE) {
                                OutlinedTextField(
                                    value = apiBaseUrlInput,
                                    onValueChange = { apiBaseUrlInput = it },
                                    label = { Text("URL do endpoint (Chat Completions)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (appSettings.aiHasApiKey) {
                                    OutlinedButton(
                                        onClick = {
                                            onClearApiKey()
                                            apiKeyInput = ""
                                            onShowMessage("Chave de API removida do aparelho.")
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Outlined.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Limpar chave")
                                    }
                                }
                                Button(
                                    onClick = {
                                        onSaveApiConfig(
                                            selectedApiProvider,
                                            apiKeyInput,
                                            apiModelInput,
                                            apiBaseUrlInput
                                        )
                                        apiKeyInput = ""
                                        showApiConfigEditor = false
                                        onShowMessage("Configuração de IA salva neste aparelho.")
                                    },
                                    enabled = apiKeyInput.isNotBlank() || appSettings.aiHasApiKey,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Salvar config.")
                                }
                            }
                        }
                    }
                }
            }

            // Botões principais de execução conforme o modo
            when (mode) {
                AiAnalysisMode.LOCAL_OFFLINE -> {
                    Button(
                        onClick = { runLocalAnalysis() },
                        enabled = !isRunning,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ChampagneGold,
                            contentColor = Color(0xFF14110B)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ai_run_local_button")
                    ) {
                        Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (selectedCapability == AiCapability.FREEFORM_QA) "Consultar diagnóstico local" else "Gerar diagnóstico agora",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                AiAnalysisMode.EXTERNAL_PROMPT -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                copyToClipboard(
                                    label = "Prompt Julius",
                                    text = generatedPrompt,
                                    feedback = "Prompt copiado! Cole no ChatGPT, Gemini, Claude ou DeepSeek."
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("ai_copy_prompt_button")
                        ) {
                            Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Copiar prompt")
                        }
                        Button(
                            onClick = { sharePromptToExternalAi(generatedPrompt) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ChampagneGold,
                                contentColor = Color(0xFF14110B)
                            ),
                            modifier = Modifier
                                .weight(1.2f)
                                .testTag("ai_share_prompt_button")
                        ) {
                            Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Enviar para IA", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                AiAnalysisMode.DIRECT_API -> {
                    Button(
                        onClick = { runDirectApiAnalysis() },
                        enabled = !isRunning,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ChampagneGold,
                            contentColor = Color(0xFF14110B)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ai_run_api_button")
                    ) {
                        if (isRunning) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = Color(0xFF14110B)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Analisando...", fontWeight = FontWeight.Bold)
                        } else {
                            Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Analisar com ${appSettings.aiApiProvider.labelPt}", fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }

            // Erro amigável
            errorMessage?.let { err ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = colors.expense.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, colors.expense.copy(alpha = 0.38f))
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ErrorOutline,
                            contentDescription = null,
                            tint = colors.expense,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = err,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            // Resultado estruturado (Local ou API Direta)
            analysisResult?.let { result ->
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = result.headline,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            if (result.providerLabel.isNotBlank()) {
                                Text(
                                    text = result.providerLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.champagne
                                )
                            }
                        }
                        if (result.rawMarkdown.isNotBlank()) {
                            TextButton(
                                onClick = {
                                    copyToClipboard("Análise Julius", result.rawMarkdown, "Resposta copiada!")
                                }
                            ) {
                                Text("Copiar")
                            }
                        }
                    }

                    result.insights.forEach { insight ->
                        AiInsightCard(insight = insight)
                    }

                    if (result.rawMarkdown.isNotBlank()) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.28f))
                        ) {
                            Text(
                                text = result.rawMarkdown,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }
                }
            }

            // Resposta de Pergunta Livre
            freeformAnswer?.let { answer ->
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.32f))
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
                            Text(
                                text = "Resposta",
                                style = MaterialTheme.typography.titleSmall,
                                color = ChampagneLight,
                                fontWeight = FontWeight.SemiBold
                            )
                            TextButton(
                                onClick = { copyToClipboard("Resposta Julius", answer, "Resposta copiada!") }
                            ) {
                                Text("Copiar")
                            }
                        }
                        Text(
                            text = answer,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

@Composable
private fun AiInsightCard(insight: AiInsight) {
    val colors = LocalJuliusColors.current
    val (accent, icon) = when (insight.severity) {
        AiInsightSeverity.POSITIVE -> colors.income to Icons.Outlined.CheckCircle
        AiInsightSeverity.WARNING -> colors.warning to Icons.Outlined.WarningAmber
        AiInsightSeverity.CRITICAL -> colors.expense to Icons.Outlined.ErrorOutline
        AiInsightSeverity.INFO -> colors.champagne to Icons.Outlined.Info
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = insight.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                insight.estimatedImpactCents?.let { impact ->
                    if (impact != 0L) {
                        BrlAmountText(
                            cents = impact,
                            color = accent,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
            Text(
                text = insight.summary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (insight.recommendation.isNotBlank()) {
                Text(
                    text = "Ação: ${insight.recommendation}",
                    style = MaterialTheme.typography.labelMedium,
                    color = accent
                )
            }
        }
    }
}
