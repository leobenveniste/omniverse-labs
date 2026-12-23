package com.omniverselabs.reel.ui.components

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.omniverselabs.reel.data.trakt.TraktUserStats
import com.omniverselabs.reel.ui.theme.LocalReelMetricsFontFamily
import com.omniverselabs.reel.ui.theme.NimblePalette
import com.omniverselabs.reel.ui.theme.ReelSpacing
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate

/**
 * Shareable Monthly / Year-in-Review stats summary card (#9).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatsShareSheet(
    username: String,
    stats: TraktUserStats,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var mode by remember { mutableStateOf("Year in Review") }
    val year = remember { LocalDate.now().year }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = ReelSpacing.md, vertical = ReelSpacing.sm),
            verticalArrangement = Arrangement.spacedBy(ReelSpacing.md)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(ReelSpacing.xs)) {
                listOf("This Month", "Year in Review").forEach { label ->
                    ReelSectionChip(
                        label = label,
                        selected = mode == label,
                        onClick = { mode = label }
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(NimblePalette.ForestPrimary, NimblePalette.ForestPrimaryMid)
                        )
                    )
                    .padding(ReelSpacing.lg),
                verticalArrangement = Arrangement.spacedBy(ReelSpacing.sm)
            ) {
                Text(
                    text = if (mode == "Year in Review") "REEL · $year IN REVIEW" else "REEL · THIS MONTH",
                    style = MaterialTheme.typography.labelMedium,
                    fontFamily = LocalReelMetricsFontFamily.current,
                    color = NimblePalette.SoftMint
                )
                Text(
                    text = "@$username",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(ReelSpacing.xs))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    ShareStatCell("${stats.episodesWatched}", "Episodes")
                    ShareStatCell("${stats.moviesWatched}", "Movies")
                    ShareStatCell("${stats.totalHours}h", "Watch time")
                }
            }

            Button(
                onClick = {
                    shareStatsImage(context, username, mode, year, stats)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Icon(Icons.Rounded.Share, contentDescription = null)
                Spacer(modifier = Modifier.width(ReelSpacing.xs))
                Text("Share Stats Card")
            }
            Spacer(modifier = Modifier.height(ReelSpacing.md))
        }
    }
}

@Composable
private fun ShareStatCell(value: String, label: String) {
    Column {
        Text(
            text = value,
            style = MaterialTheme.typography.displayLarge,
            fontFamily = LocalReelMetricsFontFamily.current,
            color = Color.White
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = NimblePalette.SoftMint
        )
    }
}

private fun shareStatsImage(
    context: Context,
    username: String,
    mode: String,
    year: Int,
    stats: TraktUserStats
) {
    runCatching {
        val width = 1080
        val height = 720
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF004632.toInt() }
        canvas.drawRoundRect(RectF(0f, 0f, width.toFloat(), height.toFloat()), 48f, 48f, bgPaint)

        val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF215E48.toInt() }
        canvas.drawCircle(width.toFloat(), 0f, 420f, accentPaint)

        val mintPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF98D5B9.toInt()
            textSize = 36f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFFFFFF.toInt()
            textSize = 68f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val numPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFFFFFF.toInt()
            textSize = 96f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }

        val header = if (mode == "Year in Review") "REEL · $year IN REVIEW" else "REEL · THIS MONTH"
        canvas.drawText(header, 80f, 130f, mintPaint)
        canvas.drawText("@$username", 80f, 220f, titlePaint)

        canvas.drawText("${stats.episodesWatched}", 80f, 430f, numPaint)
        canvas.drawText("Episodes", 80f, 485f, mintPaint)

        canvas.drawText("${stats.moviesWatched}", 420f, 430f, numPaint)
        canvas.drawText("Movies", 420f, 485f, mintPaint)

        canvas.drawText("${stats.totalHours}h", 740f, 430f, numPaint)
        canvas.drawText("Watch time", 740f, 485f, mintPaint)

        val barBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF98D5B9.toInt() }
        val barFg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFE07A5F.toInt() }
        canvas.drawRoundRect(RectF(80f, 570f, 560f, 616f), 23f, 23f, barBg)
        canvas.drawRoundRect(RectF(80f, 570f, 390f, 616f), 23f, 23f, barFg)

        val dir = File(context.cacheDir, "shared_stats").apply { mkdirs() }
        val file = File(dir, "reel_stats.png")
        FileOutputStream(file).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }

        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Share Reel stats"))
    }
}
