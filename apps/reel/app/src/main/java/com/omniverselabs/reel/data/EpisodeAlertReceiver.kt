package com.omniverselabs.reel.data

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.omniverselabs.reel.ReelApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

/**
 * Handles notification quick actions (#14):
 * - Mark Watched directly from the notification shade
 * - Snooze 2 hours via a one-time WorkManager reminder
 */
class EpisodeAlertReceiver : BroadcastReceiver() {

    companion object {
        const val ACTION_MARK_WATCHED = "com.omniverselabs.reel.ACTION_MARK_WATCHED"
        const val ACTION_SNOOZE_2H = "com.omniverselabs.reel.ACTION_SNOOZE_2H"
        const val EXTRA_SHOW_ID = "show_trakt_id"
        const val EXTRA_SEASON = "season"
        const val EXTRA_EPISODE = "episode"
        const val EXTRA_NOTIF_ID = "notif_id"
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onReceive(context: Context, intent: Intent) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val notifId = intent.getIntExtra(EXTRA_NOTIF_ID, 1001)
        when (intent.action) {
            ACTION_MARK_WATCHED -> {
                val showId = intent.getIntExtra(EXTRA_SHOW_ID, 0)
                val season = intent.getIntExtra(EXTRA_SEASON, 0)
                val episode = intent.getIntExtra(EXTRA_EPISODE, 0)
                val app = context.applicationContext as? ReelApplication
                if (app != null && showId > 0 && season > 0 && episode > 0) {
                    val pending = goAsync()
                    scope.launch {
                        try {
                            app.repository.markEpisodeWatchedDirect(showId, season, episode)
                            ReelLibraryProvider.notifyChanged(app)
                        } finally {
                            nm.cancel(notifId)
                            pending.finish()
                        }
                    }
                } else {
                    nm.cancel(notifId)
                }
            }

            ACTION_SNOOZE_2H -> {
                nm.cancel(notifId)
                val req = OneTimeWorkRequestBuilder<EpisodeAlertWorker>()
                    .setInitialDelay(2, TimeUnit.HOURS)
                    .build()
                WorkManager.getInstance(context.applicationContext).enqueue(req)
            }
        }
    }
}
