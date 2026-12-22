package com.example.notifications

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.provider.Settings

data class NotificationSource(
    val key: String,
    val displayName: String,
    val subtitle: String,
    val isSms: Boolean = false,
    val packages: List<String>,
    val accountHintKeywords: List<String> = emptyList()
)

object NotificationSourceRegistry {
    val sources: List<NotificationSource> = listOf(
        NotificationSource(
            key = "nubank",
            displayName = "Nubank",
            subtitle = "Compras no cartão, Pix e débito",
            packages = listOf("com.nu.production"),
            accountHintKeywords = listOf("nubank", "nu")
        ),
        NotificationSource(
            key = "inter",
            displayName = "Banco Inter",
            subtitle = "Cartão Inter, Pix e transferências",
            packages = listOf("br.com.intermedium"),
            accountHintKeywords = listOf("inter")
        ),
        NotificationSource(
            key = "itau",
            displayName = "Itaú / iti",
            subtitle = "Itaú, Personnalité e iti",
            packages = listOf("com.itau", "com.itau.pers", "com.itau.iti", "com.itau.cartoes"),
            accountHintKeywords = listOf("itau", "itaú", "iti")
        ),
        NotificationSource(
            key = "bradesco",
            displayName = "Bradesco / Next",
            subtitle = "Bradesco, Cartões e Next",
            packages = listOf("com.bradesco", "com.bradesco.cartoes", "com.bradesco.next"),
            accountHintKeywords = listOf("bradesco", "next")
        ),
        NotificationSource(
            key = "bb",
            displayName = "Banco do Brasil",
            subtitle = "BB e Ourocard",
            packages = listOf("br.com.bb.android", "br.com.bb.ourocard"),
            accountHintKeywords = listOf("banco do brasil", "ourocard", "bb")
        ),
        NotificationSource(
            key = "caixa",
            displayName = "Caixa / Caixa Tem",
            subtitle = "Caixa Econômica e Cartões",
            packages = listOf("br.com.gabba.Caixa", "br.gov.caixa.tem", "br.gov.caixa.cartoes"),
            accountHintKeywords = listOf("caixa")
        ),
        NotificationSource(
            key = "santander",
            displayName = "Santander / Way",
            subtitle = "Santander Brasil e Way",
            packages = listOf("com.santander.app", "br.com.santander.way"),
            accountHintKeywords = listOf("santander", "way")
        ),
        NotificationSource(
            key = "c6",
            displayName = "C6 Bank",
            subtitle = "Cartão C6 e Pix",
            packages = listOf("com.c6bank.app"),
            accountHintKeywords = listOf("c6")
        ),
        NotificationSource(
            key = "mercadopago",
            displayName = "Mercado Pago",
            subtitle = "Pagamentos, Pix e cartão",
            packages = listOf("com.mercadopago.wallet"),
            accountHintKeywords = listOf("mercado pago")
        ),
        NotificationSource(
            key = "picpay",
            displayName = "PicPay",
            subtitle = "Carteira digital e Pix",
            packages = listOf("com.picpay"),
            accountHintKeywords = listOf("picpay")
        ),
        NotificationSource(
            key = "btg_xp",
            displayName = "BTG Pactual / XP",
            subtitle = "Conta digital e cartões",
            packages = listOf("com.btgpactual.pactualdigital", "br.com.xp.carteira"),
            accountHintKeywords = listOf("btg", "xp")
        ),
        NotificationSource(
            key = "sms",
            displayName = "SMS / Mensagens",
            subtitle = "Alertas bancários recebidos por SMS",
            isSms = true,
            packages = listOf(
                "com.google.android.apps.messaging",
                "com.samsung.android.messaging",
                "com.android.mms",
                "com.motorola.messaging",
                "com.sonyericsson.conversations",
                "com.oneplus.mms",
                "com.miui.mms",
                "com.asus.message"
            ),
            accountHintKeywords = emptyList()
        )
    )

    fun findByPackage(packageName: String): NotificationSource? {
        return sources.firstOrNull { src -> src.packages.any { it.equals(packageName, ignoreCase = true) } }
    }

    fun findByKey(key: String): NotificationSource? {
        return sources.firstOrNull { it.key == key }
    }
}

class NotificationCapturePreferences(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun isMasterEnabled(): Boolean = prefs.getBoolean(KEY_MASTER_ENABLED, true)

    fun setMasterEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_MASTER_ENABLED, enabled).apply()
    }

    fun isSourceEnabled(sourceKey: String): Boolean {
        return prefs.getBoolean("$KEY_SOURCE_PREFIX$sourceKey", true)
    }

    fun setSourceEnabled(sourceKey: String, enabled: Boolean) {
        prefs.edit().putBoolean("$KEY_SOURCE_PREFIX$sourceKey", enabled).apply()
    }

    fun getDefaultAccountId(sourceKey: String): Long? {
        val id = prefs.getLong("$KEY_ACCOUNT_PREFIX$sourceKey", -1L)
        return if (id > 0L) id else null
    }

    fun setDefaultAccountId(sourceKey: String, accountId: Long?) {
        val editor = prefs.edit()
        if (accountId == null || accountId <= 0L) {
            editor.remove("$KEY_ACCOUNT_PREFIX$sourceKey")
        } else {
            editor.putLong("$KEY_ACCOUNT_PREFIX$sourceKey", accountId)
        }
        editor.apply()
    }

    companion object {
        private const val PREFS_NAME = "julius_notification_capture_prefs"
        private const val KEY_MASTER_ENABLED = "master_enabled"
        private const val KEY_SOURCE_PREFIX = "source_enabled_"
        private const val KEY_ACCOUNT_PREFIX = "source_account_"

        fun isNotificationListenerEnabled(context: Context): Boolean {
            val enabledListeners = Settings.Secure.getString(
                context.contentResolver,
                "enabled_notification_listeners"
            ) ?: return false
            val target = ComponentName(context, JuliusNotificationListenerService::class.java).flattenToString()
            val shortTarget = ComponentName(context, JuliusNotificationListenerService::class.java).flattenToShortString()
            return enabledListeners.split(":").any { entry ->
                entry.equals(target, ignoreCase = true) ||
                    entry.equals(shortTarget, ignoreCase = true) ||
                    entry.contains(JuliusNotificationListenerService::class.java.name)
            }
        }

        fun openNotificationListenerSettingsIntent(): Intent {
            return Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
    }
}
