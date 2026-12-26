package com.example.cardvault

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import java.time.Duration
import java.time.YearMonth
import java.time.ZonedDateTime

/** Android can deliver a generic reminder while locked without opening the vault. */
class ExpiryReviewJob : JobService() {
    override fun onStartJob(params: JobParameters): Boolean {
        if (enabled(this)) notifyReview(this)
        return false
    }

    override fun onStopJob(params: JobParameters) = false

    companion object {
        private const val ID = 418
        private const val CHANNEL = "expiry_review"
        private fun prefs(context: Context) = context.getSharedPreferences(CHANNEL, Context.MODE_PRIVATE)
        fun enabled(context: Context) = prefs(context).getBoolean("enabled", false)

        fun allowed(context: Context): Boolean {
            val manager = context.getSystemService(NotificationManager::class.java) ?: return false
            return manager.areNotificationsEnabled() &&
                manager.getNotificationChannel(CHANNEL)?.importance != NotificationManager.IMPORTANCE_NONE
        }

        fun disable(context: Context) {
            prefs(context).edit().putBoolean("enabled", false).apply()
            context.getSystemService(JobScheduler::class.java)?.cancel(ID)
            context.getSystemService(NotificationManager::class.java)?.cancel(ID)
        }

        fun enable(context: Context, entries: List<VaultStore.Entry>): Boolean {
            if (!allowed(context)) return false
            prefs(context).edit().putBoolean("enabled", true).apply()
            if (!sync(context, entries)) {
                disable(context)
                return false
            }
            if (entries.any { it.kind == "Card" && cardAlert(it.expiry) != null }) notifyReview(context)
            return true
        }

        fun sync(context: Context, entries: List<VaultStore.Entry>): Boolean {
            if (!enabled(context)) return true
            val scheduler = context.getSystemService(JobScheduler::class.java) ?: return false
            val now = ZonedDateTime.now()
            val dates = entries.filter { it.kind == "Card" }.mapNotNull { expiryMonth(it.expiry) }
            val month = YearMonth.from(now)
            if (dates.none { it <= month.plusMonths(2) }) {
                context.getSystemService(NotificationManager::class.java)?.cancel(ID)
            }
            val next = nextReview(dates, month)
            if (next == null) {
                scheduler.cancel(ID)
                return true
            }
            val due = next.atDay(1).atTime(9, 0).atZone(now.zone)
            val delay = Duration.between(now, due).toMillis()
            val job = JobInfo.Builder(ID, ComponentName(context, ExpiryReviewJob::class.java))
                .setMinimumLatency(delay)
                .setOverrideDeadline(delay + Duration.ofDays(1).toMillis())
                .setPersisted(true)
                .build()
            return runCatching { scheduler.schedule(job) == JobScheduler.RESULT_SUCCESS }.getOrDefault(false)
        }

        private fun notifyReview(context: Context) {
            if (!allowed(context)) return
            val manager = context.getSystemService(NotificationManager::class.java) ?: return
            manager.createNotificationChannel(NotificationChannel(
                CHANNEL, "Card expiry reminders", NotificationManager.IMPORTANCE_DEFAULT
            ))
            val open = PendingIntent.getActivity(context, ID,
                Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
            val reminder = Notification.Builder(context, CHANNEL)
                .setSmallIcon(R.drawable.ic_wallet)
                .setContentTitle("Aura Vault")
                .setContentText("Open Wallet to review card expiry alerts.")
                .setVisibility(Notification.VISIBILITY_SECRET)
                .setContentIntent(open)
                .setAutoCancel(true)
                .build()
            try {
                manager.notify(ID, reminder)
            } catch (_: SecurityException) {
                // The user may revoke notifications while the job is running.
            }
        }
    }
}
