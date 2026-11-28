package com.anthwil.sift.work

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
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.anthwil.sift.SiftApp
import com.anthwil.sift.MainActivity
import com.anthwil.sift.R
import com.anthwil.sift.data.isPremium
import com.anthwil.sift.logic.Brokers
import com.anthwil.sift.logic.DeviceCheck
import com.anthwil.sift.logic.FixPlan
import com.anthwil.sift.logic.Score
import com.anthwil.sift.net.XonApi
import java.util.concurrent.TimeUnit

object Notifications {
    const val CHANNEL = "alerts"

    fun createChannel(ctx: Context) {
        val ch = NotificationChannel(CHANNEL, "Breach alerts", NotificationManager.IMPORTANCE_DEFAULT)
        ch.description = "New breaches and your monthly security report"
        ctx.getSystemService(NotificationManager::class.java)?.createNotificationChannel(ch)
    }

    fun show(ctx: Context, id: Int, title: String, text: String) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        val open = PendingIntent.getActivity(
            ctx, 0, Intent(ctx, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val n = NotificationCompat.Builder(ctx, CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(ctx).notify(id, n)
    }
}

/**
 * Runs about once a day (Android decides the exact time to save battery).
 * Re-checks each monitored email and alerts on anything new. Premium only.
 */
class MonitorWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as SiftApp
        val store = app.store
        if (!store.state.value.isPremium) return Result.success()

        val newFinds = mutableListOf<String>()
        for (email in store.state.value.emails) {
            val latest = try {
                XonApi.breachesForEmail(email.address)
            } catch (e: Exception) {
                return if (runAttemptCount < 3) Result.retry() else Result.success()
            }
            val known = email.breaches.map { it.name }.toSet()
            if (email.lastChecked > 0) {
                latest.filter { it.name !in known }.forEach { newFinds += "${it.name} (${email.address})" }
            }
            val now = System.currentTimeMillis()
            store.update { s ->
                s.copy(emails = s.emails.map {
                    if (it.address == email.address) it.copy(breaches = latest, lastChecked = now) else it
                })
            }
        }

        if (newFinds.isNotEmpty()) {
            Notifications.show(
                applicationContext, 1001,
                if (newFinds.size == 1) "New breach found" else "${newFinds.size} new breaches found",
                "You showed up in: ${newFinds.joinToString()}. Open Sift for your fix steps.",
            )
        }

        maybeSendMonthlyReport(app, newFinds.size)
        return Result.success()
    }

    private suspend fun maybeSendMonthlyReport(app: SiftApp, newCount: Int) {
        val state = app.store.state.value
        val now = System.currentTimeMillis()
        val month = 30L * 24 * 60 * 60 * 1000
        if (state.lastReportAt == 0L) {
            // First run: start the clock instead of reporting immediately.
            app.store.update { it.copy(lastReportAt = now) }
            return
        }
        if (now - state.lastReportAt < month) return

        val score = Score.compute(state, DeviceCheck.run(applicationContext))
        val open = FixPlan.build(state).count { it.id !in state.completedTasks }
        val brokersDue = Brokers.all.count { Score.brokerDue(state, it.id, now) }
        val parts = buildList {
            add(if (newCount == 0) "No new breaches." else "$newCount new breach(es).")
            add("Security score: $score.")
            if (open > 0) add("$open task(s) left.")
            if (state.brokerDoneAt.isNotEmpty() && brokersDue > 0) add("$brokersDue people-search site(s) due for a re-check.")
        }
        Notifications.show(applicationContext, 1002, "Your monthly security report", parts.joinToString(" "))
        app.store.update { it.copy(lastReportAt = now) }
    }

    companion object {
        fun schedule(ctx: Context) {
            val req = PeriodicWorkRequestBuilder<MonitorWorker>(1, TimeUnit.DAYS)
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .build()
            WorkManager.getInstance(ctx)
                .enqueueUniquePeriodicWork("breach-monitor", ExistingPeriodicWorkPolicy.KEEP, req)
        }
    }
}
