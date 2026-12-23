package com.omniverselabs.reel.ui.screens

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.omniverselabs.reel.data.trakt.TraktUserProfile
import com.omniverselabs.reel.data.trakt.TraktUserStats
import com.omniverselabs.reel.ui.components.ReelBrandHeader
import com.omniverselabs.reel.ui.components.ReelSectionChip
import com.omniverselabs.reel.ui.components.ReelTonalCard
import com.omniverselabs.reel.ui.components.StatsShareSheet
import com.omniverselabs.reel.ui.theme.LocalReelMetricsFontFamily
import com.omniverselabs.reel.ui.theme.NimblePalette
import com.omniverselabs.reel.ui.theme.ReelSpacing
import com.omniverselabs.reel.ui.theme.ThemePreference
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ProfileScreen(
    isSignedIn: Boolean,
    isSyncing: Boolean,
    profile: TraktUserProfile?,
    stats: TraktUserStats?,
    lastSyncAtMillis: Long,
    syncWithNimble: Boolean,
    isNimbleConnected: Boolean,
    localThemePref: ThemePreference,
    spoilerFreePosters: Boolean,
    pinFavoritesToTop: Boolean,
    episodeAlertsEnabled: Boolean,
    clientIdOverride: String,
    activeClientIdMasked: String,
    onSearchClick: () -> Unit,
    onSignInClick: () -> Unit,
    onSignOutClick: () -> Unit,
    onSyncClick: () -> Unit,
    onToggleSyncWithNimble: (Boolean) -> Unit,
    onSelectLocalTheme: (ThemePreference) -> Unit,
    onToggleSpoilerFree: (Boolean) -> Unit,
    onTogglePinFavorites: (Boolean) -> Unit,
    onToggleEpisodeAlerts: (Boolean) -> Unit,
    onSaveClientIdOverride: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var clientIdInput by remember(clientIdOverride) { mutableStateOf(clientIdOverride) }
    var showTraktConfig by remember { mutableStateOf(false) }
    var showStatsShare by remember { mutableStateOf(false) }

    val lastSyncLabel = remember(lastSyncAtMillis) {
        if (lastSyncAtMillis <= 0L) "Not synced yet"
        else "Synced " + SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()).format(Date(lastSyncAtMillis))
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = ReelSpacing.xl),
        verticalArrangement = Arrangement.spacedBy(ReelSpacing.xs)
    ) {
        item {
            ReelBrandHeader(
                title = "Profile",
                isSyncing = isSyncing,
                onSyncClick = onSyncClick,
                onSearchClick = onSearchClick
            )
        }

        // User Card
        item {
            ReelTonalCard(
                shape = RoundedCornerShape(16.dp),
                containerColor = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.padding(horizontal = ReelSpacing.md)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(ReelSpacing.md)
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Person,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isSignedIn) (profile?.name ?: "Trakt Member") else "Connect Trakt.tv",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (isSignedIn) {
                                buildString {
                                    profile?.username?.takeIf { it.isNotBlank() }?.let { append("@$it · ") }
                                    append(if (isSyncing) "Syncing..." else lastSyncLabel)
                                }
                            } else {
                                "Sign in with OAuth 2.0 PKCE"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (!isSignedIn) {
                        Button(
                            onClick = onSignInClick,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            )
                        ) {
                            Text("Sign in")
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(ReelSpacing.xxs))
        }

        // 3-Column Stat Tiles
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = ReelSpacing.md),
                horizontalArrangement = Arrangement.spacedBy(ReelSpacing.xs)
            ) {
                StitchStatTile(
                    label = "Episodes",
                    value = "${stats?.episodesWatched ?: 0}",
                    modifier = Modifier.weight(1f)
                )
                StitchStatTile(
                    label = "Movies",
                    value = "${stats?.moviesWatched ?: 0}",
                    modifier = Modifier.weight(1f)
                )
                StitchStatTile(
                    label = "Watch time",
                    value = "${stats?.totalHours ?: 0}h",
                    modifier = Modifier.weight(1f)
                )
            }
            if (isSignedIn && stats != null) {
                Spacer(modifier = Modifier.height(ReelSpacing.xs))
                ReelTonalCard(
                    shape = RoundedCornerShape(14.dp),
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    onClick = { showStatsShare = true },
                    modifier = Modifier.padding(horizontal = ReelSpacing.md)
                ) {
                    Text(
                        text = "Share Monthly / Year-in-Review Card",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            Spacer(modifier = Modifier.height(ReelSpacing.sm))
        }

        // Preferences Section
        item {
            Text(
                text = "Preferences",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = ReelSpacing.md, vertical = ReelSpacing.xxs)
            )
        }

        item {
            PreferenceToggleCard(
                title = "Spoiler-free posters",
                subtitle = "Use show posters instead of episode stills",
                checked = spoilerFreePosters,
                onCheckedChange = onToggleSpoilerFree
            )
        }
        item {
            PreferenceToggleCard(
                title = "Pin favorites to top",
                subtitle = "Keep starred shows and movies first",
                checked = pinFavoritesToTop,
                onCheckedChange = onTogglePinFavorites
            )
        }
        item {
            PreferenceToggleCard(
                title = "New episode alerts",
                subtitle = "Notify when tracked shows air",
                checked = episodeAlertsEnabled,
                onCheckedChange = onToggleEpisodeAlerts
            )
        }

        // Library & Account Section
        item {
            Spacer(modifier = Modifier.height(ReelSpacing.sm))
            Text(
                text = "Library & Account",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = ReelSpacing.md, vertical = ReelSpacing.xxs)
            )
        }

        item {
            ReelTonalCard(
                shape = RoundedCornerShape(16.dp),
                containerColor = MaterialTheme.colorScheme.surfaceContainer,
                onClick = { showTraktConfig = !showTraktConfig },
                modifier = Modifier.padding(horizontal = ReelSpacing.md)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(ReelSpacing.sm)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Sync,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Trakt.tv sync",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (activeClientIdMasked.isBlank()) "Configure Client ID" else "Client ID: $activeClientIdMasked",
                            style = MaterialTheme.typography.labelMedium,
                            fontFamily = LocalReelMetricsFontFamily.current,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (showTraktConfig) {
                    Spacer(modifier = Modifier.height(ReelSpacing.sm))
                    OutlinedTextField(
                        value = clientIdInput,
                        onValueChange = { clientIdInput = it },
                        label = { Text("Client ID override (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(ReelSpacing.xs))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(ReelSpacing.xs, Alignment.End)
                    ) {
                        if (isSignedIn) {
                            Button(onClick = onSyncClick, enabled = !isSyncing) {
                                Text("Sync now")
                            }
                        }
                        Button(
                            onClick = {
                                onSaveClientIdOverride(clientIdInput.trim())
                                showTraktConfig = false
                            }
                        ) {
                            Text("Save")
                        }
                    }
                }
            }
        }

        item {
            ReelTonalCard(
                shape = RoundedCornerShape(16.dp),
                containerColor = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.padding(horizontal = ReelSpacing.md)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(ReelSpacing.sm)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Palette,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Sync with Nimble Launcher",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (isNimbleConnected && syncWithNimble) "Connected live" else "Using Reel defaults",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = syncWithNimble,
                        onCheckedChange = onToggleSyncWithNimble,
                        colors = SwitchDefaults.colors(checkedTrackColor = MaterialTheme.colorScheme.primary)
                    )
                }
                if (!syncWithNimble || !isNimbleConnected) {
                    Spacer(modifier = Modifier.height(ReelSpacing.xs))
                    Row(horizontalArrangement = Arrangement.spacedBy(ReelSpacing.xs)) {
                        ThemePreference.entries.forEach { pref ->
                            ReelSectionChip(
                                label = pref.label,
                                selected = localThemePref == pref,
                                onClick = { onSelectLocalTheme(pref) }
                            )
                        }
                    }
                }
            }
        }

        if (isSignedIn) {
            item {
                Spacer(modifier = Modifier.height(ReelSpacing.sm))
                ReelTonalCard(
                    shape = RoundedCornerShape(16.dp),
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                    onClick = onSignOutClick,
                    modifier = Modifier.padding(horizontal = ReelSpacing.md)
                ) {
                    Text(
                        text = "Sign out",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = NimblePalette.Terracotta,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = ReelSpacing.xxs)
                    )
                }
            }
        }
    }

    if (showStatsShare && stats != null) {
        StatsShareSheet(
            username = profile?.username?.ifBlank { "reel_user" } ?: "reel_user",
            stats = stats,
            onDismiss = { showStatsShare = false }
        )
    }
}

@Composable
private fun StitchStatTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    ReelTonalCard(
        shape = RoundedCornerShape(16.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        modifier = modifier
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(ReelSpacing.xxs))
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontFamily = LocalReelMetricsFontFamily.current,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun PreferenceToggleCard(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    ReelTonalCard(
        shape = RoundedCornerShape(16.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.padding(horizontal = ReelSpacing.md)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(checkedTrackColor = MaterialTheme.colorScheme.primary)
            )
        }
    }
}
