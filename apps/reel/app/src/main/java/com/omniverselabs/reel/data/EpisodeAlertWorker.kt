package com.omniverselabs.reel.data

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.omniverselabs.reel.MainActivity
import com.omniverselabs.reel.R
import com.omniverselabs.reel.ReelApplication
import java.time.Duration
import java.time.Instant
import java.util.concurrent.TimeUnit

/**
 * Periodic WorkManager worker that notifies users when tracked Trakt shows air within 24 hours.
 */
class EpisodeAlertWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    companion object {
        private const val WORK_NAME = "reel_episode_alerts"
        private const val CHANNEL_ID = "reel_new_episodes"

        fun schedule(context: Context, enabled: Boolean) {
            val wm = WorkManager.getInstance(context.applicationContext)
            if (!enabled) {
                wm.cancelUniqueWork(WORK_NAME)
                return
            }
            val request = PeriodicWorkRequestBuilder<EpisodeAlertWorker>(6, TimeUnit.HOURS)
                .build()
            wm.enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }
    }

    override suspend fun doWork(): Result {
        val app = applicationContext as? ReelApplication ?: return Result.success()
        if (!app.tokenStore.episodeAlertsEnabled) return Result.success()

        val now = Instant.now()
        val airingSoon = app.repository.calendar.value.filter { entry ->
            val airTime = runCatching { Instant.parse(entry.firstAired) }.getOrNull() ?: return@filter false
            val hours = Duration.between(now, airTime).toHours()
            hours in -1..24
        }
        if (airingSoon.isEmpty()) return Result.success()

        val nm = app.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, "New Episodes", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "Alerts when tracked TV shows air"
            }
        )

        val openIntent = PendingIntent.getActivity(
            app,
            0,
            Intent(app, MainActivity::class.java).apply { flags = Intent.FLAG_ACTIVITY_SINGLE_TOP },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = if (airingSoon.size == 1) {
            "${airingSoon.first().show.title} ${airingSoon.first().episodeCode}"
        } else {
            "${airingSoon.size} new episodes airing soon"
        }
        val text = if (airingSoon.size == 1) {
            airingSoon.first().episodeTitle
        } else {
            airingSoon.take(3).joinToString(", ") { it.show.title }
        }

        val first = airingSoon.first()
        val markIntent = PendingIntent.getBroadcast(
            app,
            2001,
            Intent(app, EpisodeAlertReceiver::class.java).apply {
                action = EpisodeAlertReceiver.ACTION_MARK_WATCHED
                putExtra(EpisodeAlertReceiver.EXTRA_SHOW_ID, first.show.traktId)
                putExtra(EpisodeAlertReceiver.EXTRA_SEASON, first.season)
                putExtra(EpisodeAlertReceiver.EXTRA_EPISODE, first.episode)
                putExtra(EpisodeAlertReceiver.EXTRA_NOTIF_ID, 1001)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val snoozeIntent = PendingIntent.getBroadcast(
            app,
            2002,
            Intent(app, EpisodeAlertReceiver::class.java).apply {
                action = EpisodeAlertReceiver.ACTION_SNOOZE_2H
                putExtra(EpisodeAlertReceiver.EXTRA_NOTIF_ID, 1001)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(app, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_reel_mark)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(openIntent)
            .addAction(0, "Mark watched", markIntent)
            .addAction(0, "Snooze 2h", snoozeIntent)
            .setAutoCancel(true)
            .build()

        runCatching { nm.notify(1001, notification) }
        return Result.success()
    }
}
