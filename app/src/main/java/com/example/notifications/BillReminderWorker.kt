package com.example.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.MainActivity
import com.example.R
import com.example.data.local.AppPreferences
import com.example.data.local.FireflyDatabase
import com.example.data.model.AccountType
import com.example.data.model.TransactionType
import com.example.util.BrazilianFormatters
import com.example.util.SeriesProjectionEngine
import java.util.concurrent.TimeUnit

/**
 * Worker periódico diário que verifica despesas pendentes (Fixas, Parceladas ou Variáveis)
 * vencendo hoje, amanhã ou atrasadas e dispara uma notificação local amigável.
 */
class BillReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val prefs = AppPreferences(applicationContext)
        if (!prefs.settings.value.billRemindersEnabled) return Result.success()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return Result.success()
        }

        val db = FireflyDatabase.getInstance(applicationContext)
        val today = BrazilianFormatters.currentEpochDay()
        val accountsById = db.accountDao().getAllOnce().associateBy { it.id }
        val realTxs = db.transactionDao().getAllOnce()
        val series = db.recurrenceDao().getAllOnce()
        val projected = SeriesProjectionEngine.projectSeriesForRange(
            seriesList = series,
            realTransactions = realTxs,
            accountsById = accountsById,
            rangeStartEpochDay = today - 30L,
            rangeEndEpochDay = today + 1L
        )
        val urgentExpenses = (realTxs + projected)
            .filter { tx ->
                val acc = accountsById[tx.sourceAccountId]
                acc?.excludeFromBudget != true &&
                    tx.type == TransactionType.EXPENSE &&
                    !tx.isSettled &&
                    run {
                        val isCard = acc?.type == AccountType.CREDIT_CARD
                        val eff = if (isCard) tx.dueEpochDay else tx.epochDay
                        eff in (today - 30L)..(today + 1L)
                    }
            }
            .sortedBy { tx ->
                val isCard = accountsById[tx.sourceAccountId]?.type == AccountType.CREDIT_CARD
                if (isCard) tx.dueEpochDay else tx.epochDay
            }

        if (urgentExpenses.isEmpty()) return Result.success()

        ensureChannel(applicationContext)

        val title = if (urgentExpenses.size == 1) {
            "Vencimento próximo: ${urgentExpenses.first().description}"
        } else {
            "${urgentExpenses.size} despesas pendentes próximas ou atrasadas"
        }
        val body = urgentExpenses.take(3).joinToString(" • ") { tx ->
            "${tx.description} (${BrazilianFormatters.formatBrl(tx.amountCents)})"
        }

        val openIntent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_SHORTCUT_ACTION, SHORTCUT_TRANSACTIONS_PENDING)
        }
        val pendingIntent = PendingIntent.getActivity(
            applicationContext,
            1001,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(applicationContext).notify(NOTIFICATION_ID, notification)
        }
        return Result.success()
    }

    companion object {
        private const val WORK_NAME = "julius_daily_bill_reminders"
        private const val CHANNEL_ID = "julius_bill_reminders"
        private const val NOTIFICATION_ID = 4201
        const val EXTRA_SHORTCUT_ACTION = "julius_shortcut_action"
        const val SHORTCUT_NEW_EXPENSE = "shortcut_new_expense"
        const val SHORTCUT_NEW_INCOME = "shortcut_new_income"
        const val SHORTCUT_NOTIFICATIONS = "shortcut_notifications"
        const val SHORTCUT_PLANNING = "shortcut_planning"
        const val SHORTCUT_TRANSACTIONS_PENDING = "shortcut_transactions_pending"

        private fun ensureChannel(context: Context) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Lembretes de Contas a Pagar",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Alertas sobre boletos e assinaturas vencendo em breve no Julius."
            }
            nm.createNotificationChannel(channel)
        }

        fun syncSchedule(context: Context, enabled: Boolean) {
            val wm = WorkManager.getInstance(context.applicationContext)
            if (enabled) {
                val request = PeriodicWorkRequestBuilder<BillReminderWorker>(24, TimeUnit.HOURS).build()
                wm.enqueueUniquePeriodicWork(
                    WORK_NAME,
                    ExistingPeriodicWorkPolicy.KEEP,
                    request
                )
            } else {
                wm.cancelUniqueWork(WORK_NAME)
            }
        }
    }
}
