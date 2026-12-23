package com.omniverselabs.aura_launcher.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.omniverselabs.aura_launcher.data.ReelLibraryObserver
import com.omniverselabs.aura_launcher.ui.components.AuraActionIconButton
import com.omniverselabs.aura_launcher.ui.components.AuraEmptyStateCard
import com.omniverselabs.aura_launcher.ui.components.AuraSectionChip
import com.omniverselabs.aura_launcher.ui.components.AuraSubPageHeader
import com.omniverselabs.aura_launcher.ui.components.AuraTonalCard
import com.omniverselabs.aura_launcher.ui.components.auraGroupedCardShape
import com.omniverselabs.aura_launcher.ui.theme.AuraSpacing
import com.omniverselabs.aura_launcher.ui.theme.LocalAuraMetricsFontFamily

/**
 * Companion TV & Movies page shown in Nimble Launcher when Reel is installed.
 * Mirrors Reel's Up Next queue and Upcoming episodes with one-tap ✓ mark-watched sync.
 */
@Composable
fun TvMoviesPage(
    observer: ReelLibraryObserver,
    modifier: Modifier = Modifier
) {
    val upNext by observer.upNext.collectAsState()
    val upcoming by observer.upcoming.collectAsState()

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = AuraSpacing.md),
        contentPadding = PaddingValues(top = AuraSpacing.sm, bottom = AuraSpacing.xl),
        verticalArrangement = Arrangement.spacedBy(AuraSpacing.xs)
    ) {
        item {
            AuraSubPageHeader(
                title = "TV & Movies",
                accentColor = MaterialTheme.colorScheme.primary,
                leadingIcon = Icons.Rounded.LiveTv,
                actions = {
                    AuraActionIconButton(
                        icon = Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = "Open Reel",
                        onClick = { observer.launchReel() }
                    )
                }
            )
            Spacer(modifier = Modifier.height(AuraSpacing.xs))
        }

        if (upcoming.isNotEmpty()) {
            item {
                Text(
                    text = "Upcoming",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(AuraSpacing.xs)) {
                    itemsIndexed(upcoming.take(10), key = { index, it -> "${index}_${it.traktId}-${it.episodeCode}" }) { _, item ->
                        Column(
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.92f))
                                .padding(horizontal = AuraSpacing.sm, vertical = AuraSpacing.xs)
                        ) {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1
                            )
                            Text(
                                text = "${item.episodeCode} · ${item.firstAired.take(10)}",
                                style = MaterialTheme.typography.labelMedium,
                                fontFamily = LocalAuraMetricsFontFamily.current,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(AuraSpacing.xs))
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Up Next",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (upNext.isNotEmpty()) {
                    AuraSectionChip(label = "${upNext.size} shows", highlighted = true)
                }
            }
        }

        if (upNext.isEmpty()) {
            item {
                AuraEmptyStateCard(
                    icon = Icons.Rounded.LiveTv,
                    title = "Open Reel to sync your shows",
                    subtitle = "Your Up Next queue and upcoming episodes will appear here automatically.",
                    actionLabel = "Open",
                    onAction = { observer.launchReel() }
                )
            }
        } else {
            itemsIndexed(upNext.take(12), key = { index, it -> "${index}_${it.traktId}" }) { index, card ->
                AuraTonalCard(
                    shape = auraGroupedCardShape(index, minOf(upNext.size, 12)),
                    onClick = { observer.launchReel() }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(AuraSpacing.sm)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = card.title,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${card.episodeCode} · ${card.episodeTitle}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (card.totalAired > 0) {
                                Spacer(modifier = Modifier.height(4.dp))
                                LinearProgressIndicator(
                                    progress = { card.progress },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(4.dp)
                                        .clip(RoundedCornerShape(2.dp)),
                                    color = MaterialTheme.colorScheme.primary,
                                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                    strokeCap = StrokeCap.Round
                                )
                            }
                        }
                        AuraActionIconButton(
                            icon = Icons.Rounded.Check,
                            contentDescription = "Mark ${card.episodeCode} watched",
                            emphasized = true,
                            onClick = { observer.markEpisodeWatched(card) }
                        )
                    }
                }
            }
        }
    }
}
