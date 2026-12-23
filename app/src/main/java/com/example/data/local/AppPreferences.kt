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

data class AppSettingsState(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val hideAmounts: Boolean = false,
    val biometricLockEnabled: Boolean = false,
    val billRemindersEnabled: Boolean = true,
    val offlineOnlyMode: Boolean = false
)

/**
 * Gerenciador reativo de preferências locais do Julius (tema, privacidade, segurança e lembretes).
 */
class AppPreferences(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(loadSettings())
    val settings: StateFlow<AppSettingsState> = _settings.asStateFlow()

    private fun loadSettings(): AppSettingsState {
        val themeName = prefs.getString(KEY_THEME_MODE, ThemeMode.SYSTEM.name)
        val themeMode = ThemeMode.entries.firstOrNull { it.name == themeName } ?: ThemeMode.SYSTEM
        return AppSettingsState(
            themeMode = themeMode,
            hideAmounts = prefs.getBoolean(KEY_HIDE_AMOUNTS, false),
            biometricLockEnabled = prefs.getBoolean(KEY_BIOMETRIC_LOCK, false),
            billRemindersEnabled = prefs.getBoolean(KEY_BILL_REMINDERS, true),
            offlineOnlyMode = prefs.getBoolean(KEY_OFFLINE_ONLY, false)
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

    companion object {
        private const val PREFS_NAME = "julius_app_settings_v1"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_HIDE_AMOUNTS = "hide_amounts"
        private const val KEY_BIOMETRIC_LOCK = "biometric_lock"
        private const val KEY_BILL_REMINDERS = "bill_reminders"
        private const val KEY_OFFLINE_ONLY = "offline_only_mode"
    }
}
