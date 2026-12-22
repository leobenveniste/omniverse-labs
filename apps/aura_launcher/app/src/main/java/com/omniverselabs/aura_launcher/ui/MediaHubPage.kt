package com.omniverselabs.aura_launcher.ui

import android.content.Intent
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.provider.Settings
import androidx.compose.animation.core.animateFloat
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.VolumeDown
import androidx.compose.material.icons.automirrored.rounded.VolumeMute
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Watch
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.omniverselabs.aura_launcher.data.AppEntry
import com.omniverselabs.aura_launcher.data.ConnectedDeviceKind
import com.omniverselabs.aura_launcher.data.MediaPlayerState
import com.omniverselabs.aura_launcher.data.SystemTogglesState
import com.omniverselabs.aura_launcher.ui.components.AuraActionIconButton
import com.omniverselabs.aura_launcher.ui.components.AuraSubPageHeader
import com.omniverselabs.aura_launcher.ui.components.auraGroupedCardShape
import com.omniverselabs.aura_launcher.ui.theme.AppCircleIcon
import com.omniverselabs.aura_launcher.ui.theme.AuraMotion
import com.omniverselabs.aura_launcher.ui.theme.AuraSpacing
import com.omniverselabs.aura_launcher.ui.theme.DetentType
import com.omniverselabs.aura_launcher.ui.theme.auraInteractive

private val STREAMING_PACKAGES = setOf(
    "com.spotify.music",
    "com.google.android.apps.youtube.music",
    "com.google.android.youtube",
    "com.netflix.mediaclient",
    "com.disney.disneyplus",
    "com.amazon.avod.thirdpartyclient",
    "com.wbd.stream",
    "com.hbo.hbonow",
    "com.apple.android.music",
    "tv.twitch.android.app",
    "com.plexapp.android",
    "com.crunchyroll.crunchyroid",
    "com.cbs.ott",
    "com.paramount.plus",
    "com.disney.starplus",
    "tv.pluto.android",
    "com.aspiro.tidal",
    "deezer.android.app",
    "com.soundcloud.android",
    "au.com.shiftyjelly.pocketcasts",
    "com.audible.application",
    "org.videolan.vlc",
    "com.mubi",
    "com.apple.atve.androidtv.appletv",
    "com.vix.tvi",
    "com.dazn",
    "com.espn.score_center",
    "com.tubitv",
    "com.stremio.one"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MediaHubPage(
    mediaState: MediaPlayerState,
    toggles: SystemTogglesState,
    allApps: List<AppEntry>,
    hiddenPackages: Set<String> = emptySet(),
    mediaAppOrder: List<String> = emptyList(),
    onSetMediaAppOrder: (List<String>) -> Unit = {},
    useMinimalOPack: Boolean,
    showIconLabels: Boolean = false,
    accentColor: Color = Color.Unspecified,
    onTogglePlayPause: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onOpenMediaApp: () -> Unit,
    onLaunchApp: (String) -> Unit,
    onToggleAppHidden: (String) -> Unit = {},
    onLongPressEmpty: () -> Unit,
    isVisible: Boolean = true,
    idleAnimationsEnabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showAppFilterSheet by remember { mutableStateOf(false) }
    var isShuffleOn by remember { mutableStateOf(false) }
    var isLiked by remember { mutableStateOf(false) }
    var isRepeatOn by remember { mutableStateOf(false) }
    var hasCastReceiver by remember { mutableStateOf(false) }
    val resolvedAccent = if (accentColor != Color.Unspecified) accentColor else MaterialTheme.colorScheme.primary

    // Battery-friendly mDNS discovery: only scan while the Media page is actively visible,
    // and stop automatically once a Cast receiver is found or after 10 seconds.
    LaunchedEffect(context, isVisible) {
        if (!isVisible || hasCastReceiver) return@LaunchedEffect
        val nsd = context.getSystemService(android.content.Context.NSD_SERVICE) as? NsdManager ?: return@LaunchedEffect
        val listener = object : NsdManager.DiscoveryListener {
            override fun onDiscoveryStarted(regType: String?) = Unit
            override fun onServiceFound(service: NsdServiceInfo?) {
                hasCastReceiver = true
            }
            override fun onServiceLost(service: NsdServiceInfo?) = Unit
            override fun onDiscoveryStopped(serviceType: String?) = Unit
            override fun onStartDiscoveryFailed(serviceType: String?, errorCode: Int) = Unit
            override fun onStopDiscoveryFailed(serviceType: String?, errorCode: Int) = Unit
        }
        runCatching { nsd.discoverServices("_googlecast._tcp.", NsdManager.PROTOCOL_DNS_SD, listener) }
        try {
            kotlinx.coroutines.delay(10_000L)
        } finally {
            runCatching { nsd.stopServiceDiscovery(listener) }
        }
    }

    val detectedStreamingApps = remember(allApps, mediaAppOrder) {
        val base = allApps.filter { app ->
            val pkg = app.packageName.lowercase()
            val lbl = app.label.lowercase()
            pkg in STREAMING_PACKAGES ||
                pkg.contains("music") ||
                pkg.contains("spotify") ||
                pkg.contains("netflix") ||
                pkg.contains("disney") ||
                pkg.contains("twitch") ||
                pkg.contains("podcast") ||
                lbl.contains("netflix") ||
                lbl.contains("disney") ||
                lbl.contains("prime video") ||
                (lbl.contains("max") && pkg.contains("wbd")) ||
                lbl.contains("youtube")
        }
        val orderIndex = mediaAppOrder.withIndex().associate { it.value to it.index }
        base.sortedWith(
            compareBy<AppEntry> { orderIndex[it.packageName] ?: Int.MAX_VALUE }
                .thenBy { it.label.lowercase() }
        )
    }
    val visibleStreamingApps = remember(detectedStreamingApps, hiddenPackages) {
        detectedStreamingApps.filterNot { it.packageName in hiddenPackages }
    }

    val openAudioOutput: () -> Unit = {
        val outIntent = Intent("com.android.settings.panel.action.MEDIA_OUTPUT")
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val ok = runCatching { context.startActivity(outIntent) }.isSuccess
        if (!ok) {
            runCatching {
                context.startActivity(
                    Intent(Settings.ACTION_BLUETOOTH_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }
        }
    }

    val grid = com.omniverselabs.aura_launcher.ui.components.LocalAuraGridMetrics.current
    val playerRows = if (toggles.connectedDevices.isNotEmpty()) 5 else 6
    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .auraInteractive(
                    pressedScale = 1f,
                    onLongClick = onLongPressEmpty,
                    onClick = {}
                )
                .padding(start = AuraSpacing.md, end = AuraSpacing.md, top = 0.dp, bottom = AuraSpacing.md),
            verticalArrangement = Arrangement.spacedBy(grid.rowGap)
        ) {
            AuraSubPageHeader(
                title = "Media",
                accentColor = resolvedAccent,
                leadingIcon = Icons.Rounded.GraphicEq,
                actions = {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .auraInteractive(pressedScale = 0.92f) { showAppFilterSheet = true },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = "Choose streaming apps",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    if (hasCastReceiver) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .auraInteractive(pressedScale = 0.92f) {
                                    // Open active media player so user can use its native Cast bottom sheet
                                    // (Android does not expose another app's internal Cast sheet via API)
                                    onOpenMediaApp()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Cast,
                                contentDescription = "Cast",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    } else {
                        Spacer(modifier = Modifier.size(40.dp))
                    }
                }
            )

            val cardRadius = com.omniverselabs.aura_launcher.ui.theme.LocalAuraCornerRadius.current
            // Main player card with translucent, filtered, blurred album cover backdrop
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(grid.spanHeight(playerRows))
                    .clip(RoundedCornerShape(cardRadius))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.90f))
            ) {
                if (mediaState.albumArt != null) {
                    Image(
                        bitmap = mediaState.albumArt,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .matchParentSize()
                            .blur(32.dp)
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.62f))
                    )
                }
                // Calm soundwave-style play ripples (thin, many, slow, faded) behind album art & controls
                if (isVisible && idleAnimationsEnabled && mediaState.isPlaying) {
                    val rippleTr = androidx.compose.animation.core.rememberInfiniteTransition(label = "card_soundwaves")
                    val baseT = rippleTr.animateFloat(
                        initialValue = 0f,
                        targetValue = 1f,
                        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
                            animation = androidx.compose.animation.core.tween(5600, easing = androidx.compose.animation.core.LinearEasing),
                            repeatMode = androidx.compose.animation.core.RepeatMode.Restart
                        ),
                        label = "wave_t"
                    ).value
                    androidx.compose.foundation.Canvas(modifier = Modifier.matchParentSize()) {
                        val center = androidx.compose.ui.geometry.Offset(size.width / 2f, size.height * 0.72f)
                        val maxR = kotlin.math.hypot(size.width.toDouble(), size.height.toDouble()).toFloat() * 0.85f
                        val waveCount = 5
                        for (i in 0 until waveCount) {
                            val t = (baseT + i.toFloat() / waveCount.toFloat()) % 1f
                            val radius = maxR * (0.08f + 0.92f * t)
                            val alpha = ((1f - t) * (1f - t) * 0.14f).coerceIn(0f, 0.14f)
                            drawCircle(
                                color = resolvedAccent.copy(alpha = alpha),
                                radius = radius,
                                center = center,
                                style = androidx.compose.ui.graphics.drawscope.Stroke(width = (1.5f + (1f - t) * 1.2f).dp.toPx())
                            )
                        }
                    }
                }
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(AuraSpacing.md),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(AuraSpacing.sm)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f, fill = true)
                            .aspectRatio(1f, matchHeightConstraintsFirst = true)
                            .clip(RoundedCornerShape(cardRadius))
                            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                            .auraInteractive(pressedScale = 0.98f, onClick = onOpenMediaApp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (mediaState.albumArt != null) {
                            Image(
                                bitmap = mediaState.albumArt,
                                contentDescription = mediaState.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.MusicNote,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                                modifier = Modifier.size(72.dp)
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                    val eqActive = isVisible && idleAnimationsEnabled && mediaState.isPlaying
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (eqActive) {
                            com.omniverselabs.aura_launcher.ui.components.MiniEqualizerBars(
                                color = resolvedAccent,
                                active = true,
                                modifier = Modifier.padding(end = 8.dp)
                            )
                        }
                        Text(
                            text = mediaState.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }
                        Text(
                            text = mediaState.artist,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }

                    // Transport buttons below album art
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(AuraSpacing.md, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.85f))
                                .auraInteractive(pressedScale = 0.92f) {
                                    AuraMotion.performDetent(context, DetentType.CLICK)
                                    onPrevious()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SkipPrevious,
                                contentDescription = "Previous",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        val haloPulse = if (isVisible && idleAnimationsEnabled && mediaState.isPlaying) {
                            androidx.compose.animation.core.rememberInfiniteTransition(label = "media_halo")
                                .animateFloat(
                                    initialValue = 0.16f,
                                    targetValue = 0.42f,
                                    animationSpec = androidx.compose.animation.core.infiniteRepeatable(
                                        animation = androidx.compose.animation.core.tween(1300),
                                        repeatMode = androidx.compose.animation.core.RepeatMode.Reverse
                                    ),
                                    label = "media_halo_a"
                                ).value
                        } else 0f
                        Box(
                            modifier = Modifier
                                .height(56.dp)
                                .width(96.dp)
                                .clip(CircleShape)
                                .then(
                                    if (haloPulse > 0f) {
                                        Modifier.background(MaterialTheme.colorScheme.primary.copy(alpha = haloPulse))
                                    } else Modifier
                                )
                                .padding(if (haloPulse > 0f) 3.dp else 0.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary)
                                .auraInteractive(pressedScale = 0.92f) {
                                    AuraMotion.performDetent(context, DetentType.CLICK)
                                    onTogglePlayPause()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (mediaState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (mediaState.isPlaying) "Pause" else "Play",
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.85f))
                                .auraInteractive(pressedScale = 0.92f) {
                                    AuraMotion.performDetent(context, DetentType.CLICK)
                                    onNext()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SkipNext,
                                contentDescription = "Next",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }

                    // Secondary controls row: Repeat, Shuffle, Like, Share
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = AuraSpacing.xxs),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isRepeatOn) resolvedAccent.copy(alpha = 0.22f)
                                    else Color.Transparent
                                )
                                .auraInteractive(pressedScale = 0.9f) {
                                    AuraMotion.performDetent(context, DetentType.CLICK)
                                    isRepeatOn = !isRepeatOn
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Repeat,
                                contentDescription = "Repeat",
                                tint = if (isRepeatOn) resolvedAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isShuffleOn) resolvedAccent.copy(alpha = 0.22f)
                                    else Color.Transparent
                                )
                                .auraInteractive(pressedScale = 0.9f) {
                                    AuraMotion.performDetent(context, DetentType.CLICK)
                                    isShuffleOn = !isShuffleOn
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Shuffle,
                                contentDescription = "Shuffle",
                                tint = if (isShuffleOn) resolvedAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isLiked) resolvedAccent.copy(alpha = 0.22f)
                                    else Color.Transparent
                                )
                                .auraInteractive(pressedScale = 0.9f) {
                                    AuraMotion.performDetent(context, DetentType.CLICK)
                                    isLiked = !isLiked
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isLiked) Icons.Rounded.ThumbUp else Icons.Outlined.ThumbUp,
                                contentDescription = "Like",
                                tint = if (isLiked) resolvedAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .auraInteractive(pressedScale = 0.9f) {
                                    AuraMotion.performDetent(context, DetentType.CLICK)
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, "${mediaState.title} — ${mediaState.artist}")
                                    }
                                    runCatching {
                                        context.startActivity(
                                            Intent.createChooser(shareIntent, "Share track")
                                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        )
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Share,
                                contentDescription = "Share",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            // Volume Slider + Working Sleep Timer card (fills gap between Player & Streaming Apps)
            val audioMgr = remember(context) {
                context.getSystemService(android.content.Context.AUDIO_SERVICE) as android.media.AudioManager
            }
            val maxVol = remember(audioMgr) { audioMgr.getStreamMaxVolume(android.media.AudioManager.STREAM_MUSIC).coerceAtLeast(1) }
            var currentVol by remember(audioMgr, isVisible) {
                androidx.compose.runtime.mutableIntStateOf(audioMgr.getStreamVolume(android.media.AudioManager.STREAM_MUSIC))
            }
            var sleepRemainingSec by remember { androidx.compose.runtime.mutableIntStateOf(0) }
            var showSleepMenu by remember { mutableStateOf(false) }
            LaunchedEffect(sleepRemainingSec > 0) {
                while (sleepRemainingSec > 0) {
                    kotlinx.coroutines.delay(1000L)
                    sleepRemainingSec = (sleepRemainingSec - 1).coerceAtLeast(0)
                    if (sleepRemainingSec == 0 && mediaState.isPlaying) {
                        onTogglePlayPause()
                    }
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(grid.cellHeight)
                    .clip(RoundedCornerShape(cardRadius))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.92f))
                    .padding(horizontal = AuraSpacing.md, vertical = AuraSpacing.xs),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(AuraSpacing.xs)
            ) {
                val volPct = ((currentVol * 100f) / maxVol).toInt()
                val volIcon = when {
                    volPct <= 0 -> Icons.AutoMirrored.Rounded.VolumeOff
                    volPct <= 33 -> Icons.AutoMirrored.Rounded.VolumeMute
                    volPct <= 66 -> Icons.AutoMirrored.Rounded.VolumeDown
                    else -> Icons.AutoMirrored.Rounded.VolumeUp
                }
                Icon(
                    imageVector = volIcon,
                    contentDescription = "Volume $volPct%",
                    tint = resolvedAccent,
                    modifier = Modifier.size(20.dp)
                )
                androidx.compose.material3.Slider(
                    value = currentVol.toFloat(),
                    onValueChange = { next ->
                        val v = next.toInt().coerceIn(0, maxVol)
                        currentVol = v
                        audioMgr.setStreamVolume(android.media.AudioManager.STREAM_MUSIC, v, 0)
                    },
                    valueRange = 0f..maxVol.toFloat(),
                    colors = androidx.compose.material3.SliderDefaults.colors(
                        thumbColor = resolvedAccent,
                        activeTrackColor = resolvedAccent,
                        inactiveTrackColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.28f)
                    ),
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "$volPct%",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Box(
                    modifier = Modifier
                        .height((grid.cellHeight - 16.dp).coerceAtLeast(40.dp))
                ) {
                    Row(
                        modifier = Modifier
                            .height((grid.cellHeight - 16.dp).coerceAtLeast(40.dp))
                            .then(
                                if (sleepRemainingSec > 0) Modifier
                                else Modifier.aspectRatio(1f)
                            )
                            .clip(CircleShape)
                            .auraInteractive(pressedScale = 0.90f) { showSleepMenu = true }
                            .padding(horizontal = if (sleepRemainingSec > 0) 6.dp else 0.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Timer,
                            contentDescription = "Sleep timer",
                            tint = if (sleepRemainingSec > 0) resolvedAccent
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp)
                        )
                        if (sleepRemainingSec > 0) {
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = String.format(
                                    java.util.Locale.getDefault(),
                                    "%d:%02d",
                                    sleepRemainingSec / 60,
                                    sleepRemainingSec % 60
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = resolvedAccent
                            )
                        }
                    }
                    androidx.compose.material3.DropdownMenu(
                        expanded = showSleepMenu,
                        onDismissRequest = { showSleepMenu = false }
                    ) {
                        listOf(0 to "Off", 15 to "15 minutes", 30 to "30 minutes", 60 to "1 hour").forEach { (mins, lbl) ->
                            androidx.compose.material3.DropdownMenuItem(
                                text = { Text(lbl) },
                                onClick = {
                                    sleepRemainingSec = mins * 60
                                    showSleepMenu = false
                                }
                            )
                        }
                    }
                }
            }

            // Connected audio devices chips (if any)
            if (toggles.connectedDevices.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(grid.cellHeight),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(AuraSpacing.xs)
                ) {
                    toggles.connectedDevices.forEach { dev ->
                        val icon = when (dev.kind) {
                            ConnectedDeviceKind.HEADPHONES -> Icons.Rounded.Headphones
                            ConnectedDeviceKind.WATCH -> Icons.Rounded.Watch
                            ConnectedDeviceKind.SPEAKER -> Icons.Rounded.Speaker
                        }
                        Row(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.secondaryContainer)
                                .auraInteractive(onClick = openAudioOutput)
                                .padding(horizontal = AuraSpacing.sm, vertical = AuraSpacing.xs),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(AuraSpacing.xxs)
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = dev.name,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (dev.batteryPercent != null) "${dev.name} · ${dev.batteryPercent}%" else dev.name,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Streaming apps on their own 1-row card — exact 5-column fit inside card padding (no 5th-icon cutoff)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(grid.cellHeight)
                    .clip(RoundedCornerShape(cardRadius))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.94f))
                    .padding(horizontal = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                if (visibleStreamingApps.isEmpty()) {
                    Text(
                        text = "Tap the filter button above to choose which streaming apps to show.",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(AuraSpacing.xs)
                    )
                } else {
                    androidx.compose.foundation.layout.BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        val innerGap = grid.colGap
                        val slotW = (maxWidth - innerGap * 4) / 5f
                        val iconSize = minOf(slotW, grid.cellHeight - 12.dp).coerceIn(38.dp, 56.dp)
                        androidx.compose.foundation.lazy.LazyRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(innerGap, Alignment.Start),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            items(visibleStreamingApps.size) { index ->
                                val app = visibleStreamingApps[index]
                                Column(
                                    modifier = Modifier
                                        .width(slotW)
                                        .auraInteractive(onClick = { onLaunchApp(app.packageName) }),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    AppCircleIcon(
                                        packageName = app.packageName,
                                        label = app.label,
                                        bitmap = app.iconBitmap,
                                        packBitmap = app.packIconBitmap,
                                        useMinimalOPack = useMinimalOPack,
                                        fallbackColor = app.fallbackPastel,
                                        size = if (showIconLabels) (iconSize - 12.dp).coerceAtLeast(30.dp) else iconSize
                                    )
                                    if (showIconLabels) {
                                        Text(
                                            text = app.label,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (showAppFilterSheet) {
            val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            ModalBottomSheet(
                onDismissRequest = { showAppFilterSheet = false },
                sheetState = sheetState,
                contentWindowInsets = { androidx.compose.foundation.layout.WindowInsets(0) },
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                contentColor = MaterialTheme.colorScheme.onSurface,
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
            ) {
                com.omniverselabs.aura_launcher.ui.components.HideDialogStatusBar()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = AuraSpacing.md)
                        .padding(bottom = AuraSpacing.lg),
                    verticalArrangement = Arrangement.spacedBy(AuraSpacing.sm)
                ) {
                    Text(
                        text = "Streaming Apps",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                        contentPadding = PaddingValues(bottom = AuraSpacing.sm)
                    ) {
                        itemsIndexed(detectedStreamingApps, key = { _, it -> it.packageName }) { idx, app ->
                            val isShown = app.packageName !in hiddenPackages
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(auraGroupedCardShape(idx, detectedStreamingApps.size))
                                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                    .auraInteractive(pressedScale = 0.98f) { onToggleAppHidden(app.packageName) }
                                    .padding(horizontal = AuraSpacing.md, vertical = AuraSpacing.xs),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(AuraSpacing.sm)
                            ) {
                                AppCircleIcon(
                                    packageName = app.packageName,
                                    label = app.label,
                                    bitmap = app.iconBitmap,
                                    packBitmap = app.packIconBitmap,
                                    useMinimalOPack = useMinimalOPack,
                                    fallbackColor = app.fallbackPastel,
                                    size = 36.dp
                                )
                                Text(
                                    text = app.label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Icon(
                                    imageVector = Icons.Rounded.KeyboardArrowUp,
                                    contentDescription = "Move up",
                                    tint = if (idx > 0) MaterialTheme.colorScheme.onSurface
                                    else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.25f),
                                    modifier = Modifier
                                        .size(28.dp)
                                        .then(
                                            if (idx > 0) Modifier.auraInteractive(pressedScale = 0.88f) {
                                                val pkgs = detectedStreamingApps.map { it.packageName }.toMutableList()
                                                val moved = pkgs.removeAt(idx)
                                                pkgs.add(idx - 1, moved)
                                                onSetMediaAppOrder(pkgs)
                                            } else Modifier
                                        )
                                )
                                Icon(
                                    imageVector = Icons.Rounded.KeyboardArrowDown,
                                    contentDescription = "Move down",
                                    tint = if (idx < detectedStreamingApps.lastIndex) MaterialTheme.colorScheme.onSurface
                                    else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.25f),
                                    modifier = Modifier
                                        .size(28.dp)
                                        .then(
                                            if (idx < detectedStreamingApps.lastIndex) Modifier.auraInteractive(pressedScale = 0.88f) {
                                                val pkgs = detectedStreamingApps.map { it.packageName }.toMutableList()
                                                val moved = pkgs.removeAt(idx)
                                                pkgs.add(idx + 1, moved)
                                                onSetMediaAppOrder(pkgs)
                                            } else Modifier
                                        )
                                )
                                Switch(
                                    checked = isShown,
                                    onCheckedChange = { onToggleAppHidden(app.packageName) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
