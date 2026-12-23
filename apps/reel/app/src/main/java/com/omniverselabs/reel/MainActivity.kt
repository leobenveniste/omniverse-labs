package com.omniverselabs.reel

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.LiveTv
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import com.omniverselabs.reel.data.trakt.MediaItem
import com.omniverselabs.reel.data.trakt.MediaType
import com.omniverselabs.reel.ui.components.ActiveCheckInBar
import com.omniverselabs.reel.ui.components.ActiveCheckInState
import com.omniverselabs.reel.ui.components.ReelPosterImage
import com.omniverselabs.reel.ui.components.ReelTonalCard
import com.omniverselabs.reel.ui.screens.HistoryScreen
import com.omniverselabs.reel.ui.screens.MediaDetailScreen
import com.omniverselabs.reel.ui.screens.MoviesScreen
import com.omniverselabs.reel.ui.screens.MyShowsScreen
import com.omniverselabs.reel.ui.screens.ProfileScreen
import com.omniverselabs.reel.ui.theme.ReelSpacing
import com.omniverselabs.reel.ui.theme.ReelTheme
import com.omniverselabs.reel.ui.theme.ThemePreference
import com.omniverselabs.reel.ui.theme.reelInteractive
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class ReelTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    SHOWS("Shows", Icons.Rounded.LiveTv, Icons.Outlined.LiveTv),
    MOVIES("Movies", Icons.Rounded.Movie, Icons.Outlined.Movie),
    HISTORY("History", Icons.Rounded.History, Icons.Outlined.History),
    PROFILE("Profile", Icons.Rounded.Person, Icons.Outlined.Person)
}

class MainActivity : ComponentActivity() {

    private val app by lazy { application as ReelApplication }
    private val pendingMessage = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIntent(intent)

        setContent {
            val nimbleTokens by app.nimbleThemeObserver.tokens.collectAsState()
            val isNimbleConnected by app.nimbleThemeObserver.isConnected.collectAsState()
            var syncWithNimble by remember { mutableStateOf(app.tokenStore.syncWithNimble) }
            var localThemePref by remember {
                mutableStateOf(
                    runCatching { ThemePreference.valueOf(app.tokenStore.localThemePref) }
                        .getOrDefault(ThemePreference.SYSTEM)
                )
            }
            var clientIdOverride by remember { mutableStateOf(app.tokenStore.clientIdOverride) }

            ReelTheme(
                syncWithNimble = syncWithNimble,
                nimbleTokens = nimbleTokens,
                localPreference = localThemePref
            ) {
                ReelAppShell(
                    app = app,
                    pendingMessage = pendingMessage.value,
                    onConsumePendingMessage = { pendingMessage.value = null },
                    syncWithNimble = syncWithNimble,
                    isNimbleConnected = isNimbleConnected,
                    localThemePref = localThemePref,
                    clientIdOverride = clientIdOverride,
                    onToggleSyncWithNimble = { enabled ->
                        syncWithNimble = enabled
                        app.tokenStore.syncWithNimble = enabled
                        if (enabled) app.nimbleThemeObserver.refresh()
                    },
                    onSelectLocalTheme = { pref ->
                        localThemePref = pref
                        app.tokenStore.localThemePref = pref.name
                    },
                    onSaveClientIdOverride = { id ->
                        clientIdOverride = id
                        app.tokenStore.clientIdOverride = id
                    },
                    onStartTraktLogin = {
                        app.authManager.launchLogin(this@MainActivity).onFailure { err ->
                            pendingMessage.value = err.message ?: "Unable to open Trakt sign-in"
                        }
                    }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        app.nimbleThemeObserver.start()
    }

    override fun onPause() {
        app.nimbleThemeObserver.stop()
        super.onPause()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        val data = intent?.data ?: return
        if (data.scheme == "reel" && data.host == "auth" && data.path == "/callback") {
            lifecycleScope.launch {
                app.authManager.handleAuthCallback(data)
                    .onSuccess {
                        pendingMessage.value = "Signed in to Trakt.tv!"
                        app.repository.syncAll()
                    }
                    .onFailure { err ->
                        pendingMessage.value = err.message ?: "Trakt sign-in failed"
                    }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReelAppShell(
    app: ReelApplication,
    pendingMessage: String?,
    onConsumePendingMessage: () -> Unit,
    syncWithNimble: Boolean,
    isNimbleConnected: Boolean,
    localThemePref: ThemePreference,
    clientIdOverride: String,
    onToggleSyncWithNimble: (Boolean) -> Unit,
    onSelectLocalTheme: (ThemePreference) -> Unit,
    onSaveClientIdOverride: (String) -> Unit,
    onStartTraktLogin: () -> Unit
) {
    val repo = app.repository
    val isSignedIn by repo.isSignedIn.collectAsState()
    val isSyncing by repo.isSyncing.collectAsState()
    val syncProgressLabel by repo.syncProgressLabel.collectAsState()
    val lastError by repo.lastError.collectAsState()
    val upNext by repo.upNext.collectAsState()
    val watchlist by repo.watchlist.collectAsState()
    val history by repo.history.collectAsState()
    val calendar by repo.calendar.collectAsState()
    val profile by repo.profile.collectAsState()
    val stats by repo.stats.collectAsState()
    val lastSyncAt by repo.lastSyncAt.collectAsState()

    var selectedTab by remember { mutableIntStateOf(0) }
    var detailStack by remember { mutableStateOf<List<MediaItem>>(emptyList()) }
    var showSearchSheet by remember { mutableStateOf(false) }
    var activeCheckIn by remember { mutableStateOf<ActiveCheckInState?>(null) }

    val activeDetailMedia = detailStack.lastOrNull()
    val openMedia: (MediaItem) -> Unit = { media ->
        detailStack = detailStack + media
    }
    val popDetail: () -> Unit = {
        if (detailStack.isNotEmpty()) {
            detailStack = detailStack.dropLast(1)
        }
    }

    // Native Android back gesture & button navigation:
    // 1. Search sheet open -> handled by ModalBottomSheet
    // 2. Detail screen stack -> pop back to previous detail or originating tab
    // 3. Secondary tab -> return to My Shows (tab 0)
    // 4. My Shows -> let system exit app
    BackHandler(enabled = detailStack.isNotEmpty() || selectedTab != 0) {
        if (detailStack.isNotEmpty()) {
            popDetail()
        } else if (selectedTab != 0) {
            selectedTab = 0
        }
    }

    var favorites by remember { mutableStateOf(app.tokenStore.favoriteMediaKeys) }
    var spoilerFree by remember { mutableStateOf(app.tokenStore.spoilerFreePosters) }
    var pinFavorites by remember { mutableStateOf(app.tokenStore.pinFavoritesToTop) }
    var episodeAlerts by remember { mutableStateOf(app.tokenStore.episodeAlertsEnabled) }

    var discoverShows by remember { mutableStateOf<List<MediaItem>>(emptyList()) }
    var discoverMovies by remember { mutableStateOf<List<MediaItem>>(emptyList()) }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        discoverShows = repo.loadDiscover("Trending", MediaType.SHOW)
        discoverMovies = repo.loadDiscover("Trending", MediaType.MOVIE)
    }

    LaunchedEffect(isSignedIn) {
        if (isSignedIn) repo.syncAll()
    }

    LaunchedEffect(pendingMessage) {
        if (!pendingMessage.isNullOrBlank()) {
            snackbarHostState.showSnackbar(pendingMessage)
            onConsumePendingMessage()
        }
    }

    val toggleFavorite: (String) -> Unit = { key ->
        val next = if (key in favorites) favorites - key else favorites + key
        favorites = next
        app.tokenStore.favoriteMediaKeys = next
    }

    val maskedClientId = remember(clientIdOverride) {
        val id = app.authManager.activeClientId()
        if (id.length <= 8) id else "${id.take(4)}…${id.takeLast(4)}"
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.background)
            ) {
                ActiveCheckInBar(
                    state = activeCheckIn,
                    onCancel = {
                        activeCheckIn = null
                        scope.launch { repo.cancelCheckIn() }
                    },
                    onFinish = {
                        activeCheckIn = null
                        scope.launch { snackbarHostState.showSnackbar("Finished check-in") }
                    }
                )
                HorizontalDivider(
                    thickness = 0.5.dp,
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ReelTab.entries.forEachIndexed { idx, tab ->
                        val isSelected = activeDetailMedia == null && selectedTab == idx
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .reelInteractive {
                                    detailStack = emptyList()
                                    selectedTab = idx
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isSelected) tab.selectedIcon else tab.unselectedIcon,
                                contentDescription = tab.label,
                                tint = if (isSelected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            AnimatedContent(
                targetState = activeDetailMedia,
                transitionSpec = {
                    if (targetState != null) {
                        (slideInHorizontally(tween(240)) { it / 4 } + fadeIn(tween(220))) togetherWith
                            (slideOutHorizontally(tween(200)) { -it / 6 } + fadeOut(tween(180)))
                    } else {
                        (slideInHorizontally(tween(220)) { -it / 6 } + fadeIn(tween(200))) togetherWith
                            (slideOutHorizontally(tween(240)) { it / 4 } + fadeOut(tween(180)))
                    }
                },
                label = "detail_screen_transition"
            ) { detail ->
                if (detail != null) {
                    MediaDetailScreen(
                        initialMedia = detail,
                        repository = repo,
                        tmdbClient = app.tmdbClient,
                        isSignedIn = isSignedIn,
                        isInWatchlist = watchlist.any { it.media.key == detail.key },
                        isFavorite = detail.key in favorites,
                        spoilerFreeMode = spoilerFree,
                        relatedMovies = discoverMovies,
                        onToggleFavorite = toggleFavorite,
                        onStartCheckIn = { title, subtitle, mins ->
                            activeCheckIn = ActiveCheckInState(
                                title = title,
                                subtitle = subtitle,
                                endsAtMillis = System.currentTimeMillis() + (mins * 60_000L)
                            )
                        },
                        onBack = popDetail,
                        onOpenMedia = openMedia,
                        onMessage = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } }
                    )
                } else {
                    AnimatedContent(
                        targetState = ReelTab.entries[selectedTab],
                        transitionSpec = {
                            fadeIn(tween(200)) togetherWith fadeOut(tween(160))
                        },
                        label = "tab_crossfade"
                    ) { currentTab ->
                        when (currentTab) {
                            ReelTab.SHOWS -> MyShowsScreen(
                                isSignedIn = isSignedIn,
                                isSyncing = isSyncing,
                                syncProgressLabel = syncProgressLabel,
                                lastError = lastError,
                                upNext = upNext,
                                calendar = calendar,
                                discoverFallback = discoverShows,
                                favorites = favorites,
                                pinFavoritesToTop = pinFavorites,
                                onSearchClick = { showSearchSheet = true },
                                onSyncClick = { scope.launch { repo.syncAll() } },
                                onSignInClick = onStartTraktLogin,
                                onToggleFavorite = toggleFavorite,
                                onMarkWatched = { item ->
                                    scope.launch {
                                        val prev = repo.markEpisodeWatchedOptimistic(item)
                                        val res = snackbarHostState.showSnackbar(
                                            message = "Marked ${item.show.title} ${item.episodeCode} watched",
                                            actionLabel = "Undo",
                                            duration = SnackbarDuration.Short
                                        )
                                        if (res == SnackbarResult.ActionPerformed) {
                                            repo.undoMarkEpisodeWatched(prev)
                                        }
                                    }
                                },
                                onOpenMedia = openMedia
                            )

                            ReelTab.MOVIES -> MoviesScreen(
                                isSyncing = isSyncing,
                                syncProgressLabel = syncProgressLabel,
                                lastError = lastError,
                                watchlist = watchlist,
                                history = history,
                                discoverMovies = discoverMovies,
                                favorites = favorites,
                                pinFavoritesToTop = pinFavorites,
                                onSearchClick = { showSearchSheet = true },
                                onSyncClick = { scope.launch { repo.syncAll() } },
                                onToggleFavorite = toggleFavorite,
                                onMarkMovieWatched = { movie ->
                                    if (!isSignedIn) {
                                        scope.launch { snackbarHostState.showSnackbar("Sign in to Trakt to track movies") }
                                    } else {
                                        scope.launch {
                                            repo.markMovieWatched(movie.traktId)
                                            snackbarHostState.showSnackbar("Marked ${movie.title} watched")
                                        }
                                    }
                                },
                                onOpenMedia = openMedia
                            )

                            ReelTab.HISTORY -> HistoryScreen(
                                isSignedIn = isSignedIn,
                                isSyncing = isSyncing,
                                syncProgressLabel = syncProgressLabel,
                                lastError = lastError,
                                history = history,
                                onSearchClick = { showSearchSheet = true },
                                onSyncClick = { scope.launch { repo.syncAll() } },
                                onSignInClick = onStartTraktLogin,
                                onOpenMedia = openMedia
                            )

                            ReelTab.PROFILE -> ProfileScreen(
                                isSignedIn = isSignedIn,
                                isSyncing = isSyncing,
                                profile = profile,
                                stats = stats,
                                lastSyncAtMillis = lastSyncAt,
                                syncWithNimble = syncWithNimble,
                                isNimbleConnected = isNimbleConnected,
                                localThemePref = localThemePref,
                                spoilerFreePosters = spoilerFree,
                                pinFavoritesToTop = pinFavorites,
                                episodeAlertsEnabled = episodeAlerts,
                                clientIdOverride = clientIdOverride,
                                activeClientIdMasked = maskedClientId,
                                onSearchClick = { showSearchSheet = true },
                                onSignInClick = onStartTraktLogin,
                                onSignOutClick = {
                                    scope.launch {
                                        repo.signOut()
                                        snackbarHostState.showSnackbar("Signed out of Trakt.tv")
                                    }
                                },
                                onSyncClick = { scope.launch { repo.syncAll() } },
                                onToggleSyncWithNimble = onToggleSyncWithNimble,
                                onSelectLocalTheme = onSelectLocalTheme,
                                onToggleSpoilerFree = {
                                    spoilerFree = it
                                    app.tokenStore.spoilerFreePosters = it
                                },
                                onTogglePinFavorites = {
                                    pinFavorites = it
                                    app.tokenStore.pinFavoritesToTop = it
                                },
                                onToggleEpisodeAlerts = {
                                    episodeAlerts = it
                                    app.tokenStore.episodeAlertsEnabled = it
                                    com.omniverselabs.reel.data.EpisodeAlertWorker.schedule(app, it)
                                },
                                onSaveClientIdOverride = onSaveClientIdOverride
                            )
                        }
                    }
                }
            }
        }
    }

    if (showSearchSheet) {
        SearchBottomSheet(
            repository = repo,
            onDismiss = { showSearchSheet = false },
            onSelectMedia = { media ->
                showSearchSheet = false
                openMedia(media)
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SearchBottomSheet(
    repository: com.omniverselabs.reel.data.TraktRepository,
    onDismiss: () -> Unit,
    onSelectMedia: (MediaItem) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<MediaItem>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }

    LaunchedEffect(query) {
        if (query.isBlank()) {
            results = emptyList()
            loading = false
            return@LaunchedEffect
        }
        loading = true
        delay(350)
        results = repository.search(query).getOrDefault(emptyList())
        loading = false
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(520.dp)
                .padding(horizontal = ReelSpacing.md)
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search shows & movies on Trakt...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(ReelSpacing.sm))
            if (loading) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(ReelSpacing.lg),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp))
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(ReelSpacing.xs)) {
                    items(results, key = { it.key }) { item ->
                        ReelTonalCard(
                            shape = RoundedCornerShape(14.dp),
                            containerColor = MaterialTheme.colorScheme.surfaceContainer,
                            onClick = { onSelectMedia(item) }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(ReelSpacing.sm)
                            ) {
                                ReelPosterImage(
                                    url = item.images.posterUrl,
                                    title = item.title,
                                    cornerRadiusDp = 10,
                                    modifier = Modifier.width(44.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = buildString {
                                            append(item.type.label)
                                            item.year?.let { append(" · $it") }
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
