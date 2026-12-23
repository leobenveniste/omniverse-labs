package com.omniverselabs.reel.widget

import android.content.Context
import android.content.Intent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.omniverselabs.reel.MainActivity
import com.omniverselabs.reel.ReelApplication
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val PARAM_SHOW_ID = ActionParameters.Key<Int>("show_id")
private val PARAM_SEASON = ActionParameters.Key<Int>("season")
private val PARAM_EPISODE = ActionParameters.Key<Int>("episode")

private val WidgetBg = ColorProvider(Color(0xFF111614))
private val WidgetCardBg = ColorProvider(Color(0xFF1F2A25))
private val WidgetInk = ColorProvider(Color(0xFFEDF2EF))
private val WidgetMint = ColorProvider(Color(0xFF98D5B9))
private val WidgetForest = ColorProvider(Color(0xFF004632))

class MarkWatchedWidgetAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val app = context.applicationContext as? ReelApplication ?: return
        val showId = parameters[PARAM_SHOW_ID] ?: return
        val season = parameters[PARAM_SEASON] ?: return
        val episode = parameters[PARAM_EPISODE] ?: return
        val match = app.repository.upNext.value.firstOrNull {
            it.show.traktId == showId && it.nextSeason == season && it.nextEpisode == episode
        }
        withContext(Dispatchers.IO) {
            if (match != null) {
                app.repository.markEpisodeWatchedOptimistic(match)
            }
            UpNextCompactWidget().updateAll(context)
            UpNextStripWidget().updateAll(context)
        }
    }
}

/** #11: 2x2 Compact Up Next Home Screen Widget. */
class UpNextCompactWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = context.applicationContext as? ReelApplication
        val next = app?.repository?.upNext?.value?.firstOrNull()
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }

        provideContent {
            Column(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .background(WidgetBg)
                    .cornerRadius(20.dp)
                    .padding(14.dp)
                    .clickable(actionStartActivity(openIntent)),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "REEL · UP NEXT",
                    style = TextStyle(color = WidgetMint, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                )
                Spacer(modifier = GlanceModifier.height(6.dp))
                if (next == null) {
                    Text(
                        text = "All caught up",
                        style = TextStyle(color = WidgetInk, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    )
                } else {
                    Text(
                        text = next.show.title,
                        style = TextStyle(color = WidgetInk, fontSize = 15.sp, fontWeight = FontWeight.Bold),
                        maxLines = 2
                    )
                    Text(
                        text = "S%02d · E%02d".format(next.nextSeason, next.nextEpisode),
                        style = TextStyle(color = WidgetMint, fontSize = 12.sp)
                    )
                    Spacer(modifier = GlanceModifier.height(10.dp))
                    Box(
                        modifier = GlanceModifier
                            .fillMaxWidth()
                            .height(34.dp)
                            .background(WidgetForest)
                            .cornerRadius(10.dp)
                            .clickable(
                                actionRunCallback<MarkWatchedWidgetAction>(
                                    actionParametersOf(
                                        PARAM_SHOW_ID to next.show.traktId,
                                        PARAM_SEASON to next.nextSeason,
                                        PARAM_EPISODE to next.nextEpisode
                                    )
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "✓ Mark watched",
                            style = TextStyle(color = WidgetInk, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }
        }
    }
}

/** #11: 4x1 Horizontal Up Next Strip Widget. */
class UpNextStripWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = context.applicationContext as? ReelApplication
        val items = app?.repository?.upNext?.value?.take(3).orEmpty()
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }

        provideContent {
            Row(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .background(WidgetBg)
                    .cornerRadius(20.dp)
                    .padding(horizontal = 10.dp, vertical = 8.dp)
                    .clickable(actionStartActivity(openIntent)),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (items.isEmpty()) {
                    Text(
                        text = "Reel · Open to sync your shows",
                        style = TextStyle(color = WidgetInk, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    )
                } else {
                    items.forEachIndexed { idx, item ->
                        Column(
                            modifier = GlanceModifier
                                .defaultWeight()
                                .background(WidgetCardBg)
                                .cornerRadius(12.dp)
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                                .clickable(
                                    actionRunCallback<MarkWatchedWidgetAction>(
                                        actionParametersOf(
                                            PARAM_SHOW_ID to item.show.traktId,
                                            PARAM_SEASON to item.nextSeason,
                                            PARAM_EPISODE to item.nextEpisode
                                        )
                                    )
                                )
                        ) {
                            Text(
                                text = item.show.title,
                                style = TextStyle(color = WidgetInk, fontSize = 12.sp, fontWeight = FontWeight.Bold),
                                maxLines = 1
                            )
                            Text(
                                text = "S%02d·E%02d  ✓".format(item.nextSeason, item.nextEpisode),
                                style = TextStyle(color = WidgetMint, fontSize = 10.sp)
                            )
                        }
                        if (idx < items.lastIndex) {
                            Spacer(modifier = GlanceModifier.width(6.dp))
                        }
                    }
                }
            }
        }
    }
}

class UpNextCompactWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = UpNextCompactWidget()
}

class UpNextStripWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = UpNextStripWidget()
}
