package com.omniverselabs.reel.data

import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.omniverselabs.reel.MainActivity
import com.omniverselabs.reel.ReelApplication

/**
 * #15: Quick Settings Tile showing the next episode in the shade and opening Reel on tap.
 */
class ReelQuickSettingsTile : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        val app = applicationContext as? ReelApplication ?: return
        val next = app.repository.upNext.value.firstOrNull()
        qsTile?.apply {
            state = if (next != null) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
            label = "Reel"
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                subtitle = if (next != null) {
                    "${next.show.title} ${next.episodeCode}"
                } else {
                    "Up Next"
                }
            }
            updateTile()
        }
    }

    override fun onClick() {
        super.onClick()
        val intent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val pi = android.app.PendingIntent.getActivity(
                this, 0, intent, android.app.PendingIntent.FLAG_IMMUTABLE
            )
            startActivityAndCollapse(pi)
        } else {
            @Suppress("DEPRECATION")
            startActivityAndCollapse(intent)
        }
    }
}
