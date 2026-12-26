package com.example.data.local

import android.content.Context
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
    val hasCompletedOnboardingTour: Boolean = false
)

/**
 * Gerenciador reativo de preferências locais do Julius (tema, privacidade, segurança, lembretes, ordem dos relatórios e tutorial guiado).
 */
class AppPreferences(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(loadSettings())
    val settings: StateFlow<AppSettingsState> = _settings.asStateFlow()

    private fun loadSettings(): AppSettingsState {
        val themeName = prefs.getString(KEY_THEME_MODE, ThemeMode.DARK.name)
        val themeMode = ThemeMode.entries.firstOrNull { it.name == themeName } ?: ThemeMode.DARK
        val savedOrderCsv = prefs.getString(KEY_REPORT_CARDS_ORDER, null)
        return AppSettingsState(
            themeMode = themeMode,
            hideAmounts = prefs.getBoolean(KEY_HIDE_AMOUNTS, false),
            biometricLockEnabled = prefs.getBoolean(KEY_BIOMETRIC_LOCK, false),
            billRemindersEnabled = prefs.getBoolean(KEY_BILL_REMINDERS, true),
            offlineOnlyMode = prefs.getBoolean(KEY_OFFLINE_ONLY, false),
            reportCardsOrder = parseReportCardsOrderCsv(savedOrderCsv),
            hasCompletedOnboardingTour = prefs.getBoolean(KEY_ONBOARDING_TOUR_COMPLETED, false)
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

    companion object {
        private const val PREFS_NAME = "julius_app_settings_v1"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_HIDE_AMOUNTS = "hide_amounts"
        private const val KEY_BIOMETRIC_LOCK = "biometric_lock"
        private const val KEY_BILL_REMINDERS = "bill_reminders"
        private const val KEY_OFFLINE_ONLY = "offline_only_mode"
        private const val KEY_REPORT_CARDS_ORDER = "report_cards_order"
        private const val KEY_ONBOARDING_TOUR_COMPLETED = "onboarding_tour_completed"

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
