package com.example.data.local

import android.content.Context
import com.example.ai.AiAnalysisMode
import com.example.ai.AiPrivacyLevel
import com.example.ai.AiProviderKind
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ThemeMode(val labelPt: String) {
    SYSTEM("Sistema"),
    LIGHT("Claro"),
    DARK("Escuro")
}

enum class ReportCardId(val titlePt: String) {
    SUMMARY_KPIS("Receitas e Despesas"),
    EXPENSE_METRICS("Resumo de Despesas"),
    INCOME_METRICS("Resumo de Receitas"),
    NET_CASH_FLOW("Fluxo de Caixa Líquido"),
    CASH_FLOW_CHART("Receitas x Despesas"),
    CATEGORY_DONUT("Despesas por Categoria"),
    ACCOUNT_DISTRIBUTION("Distribuição por Conta e Cartão")
}

data class AppSettingsState(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val hideAmounts: Boolean = false,
    val biometricLockEnabled: Boolean = false,
    val billRemindersEnabled: Boolean = true,
    val offlineOnlyMode: Boolean = false,
    val reportCardsOrder: List<ReportCardId> = ReportCardId.entries,
    val hasCompletedOnboardingTour: Boolean = false,
    val aiAnalysisMode: AiAnalysisMode = AiAnalysisMode.LOCAL_OFFLINE,
    val aiPrivacyLevel: AiPrivacyLevel = AiPrivacyLevel.AGGREGATED_ONLY,
    val aiApiProvider: AiProviderKind = AiProviderKind.GEMINI_BYOK,
    val aiApiModel: String = "",
    val aiApiBaseUrl: String = "",
    val aiHasApiKey: Boolean = false
)

/**
 * Gerenciador reativo de preferências locais do Julius (tema, privacidade, segurança, lembretes, ordem dos relatórios, tutorial guiado e IA).
 */
class AppPreferences(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(loadSettings())
    val settings: StateFlow<AppSettingsState> = _settings.asStateFlow()

    private fun loadSettings(): AppSettingsState {
        val themeName = prefs.getString(KEY_THEME_MODE, ThemeMode.DARK.name)
        val themeMode = ThemeMode.entries.firstOrNull { it.name == themeName } ?: ThemeMode.DARK
        val savedOrderCsv = prefs.getString(KEY_REPORT_CARDS_ORDER, null)
        val aiModeName = prefs.getString(KEY_AI_ANALYSIS_MODE, AiAnalysisMode.LOCAL_OFFLINE.name)
        val aiMode = AiAnalysisMode.entries.firstOrNull { it.name == aiModeName } ?: AiAnalysisMode.LOCAL_OFFLINE
        val aiPrivacyName = prefs.getString(KEY_AI_PRIVACY_LEVEL, AiPrivacyLevel.AGGREGATED_ONLY.name)
        val aiPrivacy = AiPrivacyLevel.entries.firstOrNull { it.name == aiPrivacyName } ?: AiPrivacyLevel.AGGREGATED_ONLY
        val aiProviderName = prefs.getString(KEY_AI_API_PROVIDER, AiProviderKind.GEMINI_BYOK.name)
        val aiProvider = AiProviderKind.apiProviders.firstOrNull { it.name == aiProviderName } ?: AiProviderKind.GEMINI_BYOK
        val savedApiKey = prefs.getString(KEY_AI_API_KEY, "").orEmpty()
        return AppSettingsState(
            themeMode = themeMode,
            hideAmounts = prefs.getBoolean(KEY_HIDE_AMOUNTS, false),
            biometricLockEnabled = prefs.getBoolean(KEY_BIOMETRIC_LOCK, false),
            billRemindersEnabled = prefs.getBoolean(KEY_BILL_REMINDERS, true),
            offlineOnlyMode = prefs.getBoolean(KEY_OFFLINE_ONLY, false),
            reportCardsOrder = parseReportCardsOrderCsv(savedOrderCsv),
            hasCompletedOnboardingTour = prefs.getBoolean(KEY_ONBOARDING_TOUR_COMPLETED, false),
            aiAnalysisMode = aiMode,
            aiPrivacyLevel = aiPrivacy,
            aiApiProvider = aiProvider,
            aiApiModel = prefs.getString(KEY_AI_API_MODEL, "").orEmpty(),
            aiApiBaseUrl = prefs.getString(KEY_AI_API_BASE_URL, "").orEmpty(),
            aiHasApiKey = savedApiKey.isNotBlank()
        )
    }

    fun setThemeMode(mode: ThemeMode) {
        prefs.edit().putString(KEY_THEME_MODE, mode.name).apply()
        _settings.value = _settings.value.copy(themeMode = mode)
    }

    fun setHideAmounts(hide: Boolean) {
        prefs.edit().putBoolean(KEY_HIDE_AMOUNTS, hide).apply()
        _settings.value = _settings.value.copy(hideAmounts = hide)
    }

    fun toggleHideAmounts(): Boolean {
        val next = !_settings.value.hideAmounts
        setHideAmounts(next)
        return next
    }

    fun setBiometricLockEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_BIOMETRIC_LOCK, enabled).apply()
        _settings.value = _settings.value.copy(biometricLockEnabled = enabled)
    }

    fun setBillRemindersEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_BILL_REMINDERS, enabled).apply()
        _settings.value = _settings.value.copy(billRemindersEnabled = enabled)
    }

    fun setOfflineOnlyMode(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_OFFLINE_ONLY, enabled).apply()
        _settings.value = _settings.value.copy(offlineOnlyMode = enabled)
    }

    fun setReportCardsOrder(order: List<ReportCardId>) {
        val normalized = normalizeReportCardsOrder(order)
        prefs.edit().putString(KEY_REPORT_CARDS_ORDER, normalized.joinToString(",") { it.name }).apply()
        _settings.value = _settings.value.copy(reportCardsOrder = normalized)
    }

    fun resetReportCardsOrder() {
        prefs.edit().remove(KEY_REPORT_CARDS_ORDER).apply()
        _settings.value = _settings.value.copy(reportCardsOrder = ReportCardId.entries)
    }

    fun setOnboardingTourCompleted(completed: Boolean) {
        prefs.edit().putBoolean(KEY_ONBOARDING_TOUR_COMPLETED, completed).apply()
        _settings.value = _settings.value.copy(hasCompletedOnboardingTour = completed)
    }

    fun setAiAnalysisMode(mode: AiAnalysisMode) {
        prefs.edit().putString(KEY_AI_ANALYSIS_MODE, mode.name).apply()
        _settings.value = _settings.value.copy(aiAnalysisMode = mode)
    }

    fun setAiPrivacyLevel(level: AiPrivacyLevel) {
        prefs.edit().putString(KEY_AI_PRIVACY_LEVEL, level.name).apply()
        _settings.value = _settings.value.copy(aiPrivacyLevel = level)
    }

    fun saveAiApiConfig(
        provider: AiProviderKind,
        apiKey: String,
        model: String,
        baseUrl: String
    ) {
        val safeProvider = if (provider in AiProviderKind.apiProviders) provider else AiProviderKind.GEMINI_BYOK
        val trimmedKey = apiKey.trim()
        val trimmedModel = model.trim()
        val trimmedBaseUrl = baseUrl.trim()
        val editor = prefs.edit()
            .putString(KEY_AI_API_PROVIDER, safeProvider.name)
            .putString(KEY_AI_API_MODEL, trimmedModel)
            .putString(KEY_AI_API_BASE_URL, trimmedBaseUrl)
        if (trimmedKey.isNotBlank()) {
            editor.putString(KEY_AI_API_KEY, trimmedKey)
        }
        editor.apply()
        val hasKey = trimmedKey.isNotBlank() || prefs.getString(KEY_AI_API_KEY, "").orEmpty().isNotBlank()
        _settings.value = _settings.value.copy(
            aiApiProvider = safeProvider,
            aiApiModel = trimmedModel,
            aiApiBaseUrl = trimmedBaseUrl,
            aiHasApiKey = hasKey
        )
    }

    fun clearAiApiKey() {
        prefs.edit().remove(KEY_AI_API_KEY).apply()
        _settings.value = _settings.value.copy(aiHasApiKey = false)
    }

    fun getAiApiKey(): String = prefs.getString(KEY_AI_API_KEY, "").orEmpty()

    companion object {
        private const val PREFS_NAME = "julius_app_settings_v1"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_HIDE_AMOUNTS = "hide_amounts"
        private const val KEY_BIOMETRIC_LOCK = "biometric_lock"
        private const val KEY_BILL_REMINDERS = "bill_reminders"
        private const val KEY_OFFLINE_ONLY = "offline_only_mode"
        private const val KEY_REPORT_CARDS_ORDER = "report_cards_order"
        private const val KEY_ONBOARDING_TOUR_COMPLETED = "onboarding_tour_completed"
        private const val KEY_AI_ANALYSIS_MODE = "ai_analysis_mode"
        private const val KEY_AI_PRIVACY_LEVEL = "ai_privacy_level"
        private const val KEY_AI_API_PROVIDER = "ai_api_provider"
        private const val KEY_AI_API_MODEL = "ai_api_model"
        private const val KEY_AI_API_BASE_URL = "ai_api_base_url"
        private const val KEY_AI_API_KEY = "ai_api_key_local_only"

        fun normalizeReportCardsOrder(raw: List<ReportCardId>): List<ReportCardId> {
            val distinct = raw.distinct().toMutableList()
            for (card in ReportCardId.entries) {
                if (card !in distinct) distinct.add(card)
            }
            return distinct
        }

        fun parseReportCardsOrderCsv(csv: String?): List<ReportCardId> {
            if (csv.isNullOrBlank()) return ReportCardId.entries
            val parsed = csv.split(",")
                .mapNotNull { token ->
                    ReportCardId.entries.firstOrNull { it.name == token.trim() }
                }
            return normalizeReportCardsOrder(parsed)
        }
    }
}
