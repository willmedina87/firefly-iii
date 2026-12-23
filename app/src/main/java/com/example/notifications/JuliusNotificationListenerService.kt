package com.example.notifications

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
import com.example.data.local.FireflyDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Captura notificações de aplicativos bancários brasileiros e SMS bancários
 * em conformidade com a Política do Google Play (sem permissões READ_SMS/RECEIVE_SMS).
 * Todos os itens capturados entram na Fila de Revisão do Julius para confirmação em 1 toque.
 */
class JuliusNotificationListenerService : NotificationListenerService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null) return
        val pkg = sbn.packageName ?: return
        if (pkg == applicationContext.packageName) return

        val notification = sbn.notification ?: return
        if ((notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0) return
        if ((notification.flags and Notification.FLAG_ONGOING_EVENT) != 0) return

        val prefs = NotificationCapturePreferences(applicationContext)
        if (!prefs.isMasterEnabled()) return

        val source = NotificationSourceRegistry.findByPackage(pkg) ?: return
        if (!prefs.isSourceEnabled(source.key)) return

        val extras = notification.extras ?: return
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()
        val body = (bigText ?: extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()).orEmpty()
        if (title.isBlank() && body.isBlank()) return

        serviceScope.launch {
            try {
                val db = FireflyDatabase.getInstance(applicationContext)
                val accounts = db.accountDao().getAllOnce()
                val categories = db.categoryDao().getAllOnce()
                val learnedRules = db.merchantRuleDao().getAllOnce()
                val preferredAccId = prefs.getDefaultAccountId(source.key)

                val captured = BrazilianNotificationParser.buildCapturedEntity(
                    source = source,
                    sourcePackage = pkg,
                    rawTitle = title,
                    rawBody = body,
                    accounts = accounts,
                    categories = categories,
                    preferredAccountId = preferredAccId,
                    learnedRules = learnedRules
                ) ?: return@launch

                val fiveMinutesAgo = System.currentTimeMillis() - 5 * 60 * 1000L
                val recentDuplicates = db.capturedNotificationDao()
                    .countRecentByHash(captured.dedupHash, fiveMinutesAgo)
                if (recentDuplicates == 0) {
                    db.capturedNotificationDao().insert(captured)
                }
            } catch (e: Exception) {
                Log.w(TAG, "Falha ao processar notificação capturada: ${e.message}")
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
    }

    private companion object {
        const val TAG = "JuliusNotifListener"
    }
}
