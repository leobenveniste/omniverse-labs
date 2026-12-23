package com.omniverselabs.reel.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.omniverselabs.reel.data.tmdb.ArtworkOption
import com.omniverselabs.reel.ui.theme.ReelSpacing
import com.omniverselabs.reel.ui.theme.reelInteractive

/**
 * #10: Alternate poster gallery bottom sheet backed by TMDB /images.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArtworkPickerSheet(
    title: String,
    options: List<ArtworkOption>,
    isLoading: Boolean,
    onSelectPoster: (String) -> Unit,
    onResetDefault: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(480.dp)
                .padding(horizontal = ReelSpacing.md)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Artwork · $title",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                TextButton(onClick = onResetDefault) {
                    Text("Reset")
                }
            }
            Spacer(modifier = Modifier.height(ReelSpacing.xs))

            if (isLoading) {
                ReelShimmerPosterGrid(rows = 2)
            } else if (options.isEmpty()) {
                Text(
                    text = "No alternate posters found.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = ReelSpacing.lg)
                )
            } else {
                val rows = options.chunked(3)
                LazyColumn(verticalArrangement = Arrangement.spacedBy(ReelSpacing.xs)) {
                    items(rows.size) { rowIdx ->
                        val triplet = rows[rowIdx]
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(ReelSpacing.xs)
                        ) {
                            triplet.forEach { opt ->
                                ReelPosterImage(
                                    url = opt.url,
                                    title = title,
                                    cornerRadiusDp = 10,
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(2f / 3f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .reelInteractive(onClick = { onSelectPoster(opt.url) })
                                )
                            }
                            repeat(3 - triplet.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }
}
