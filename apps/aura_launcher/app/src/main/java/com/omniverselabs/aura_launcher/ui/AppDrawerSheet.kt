package com.omniverselabs.aura_launcher.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.background
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import com.omniverselabs.aura_launcher.data.DrawerViewMode
import com.omniverselabs.aura_launcher.ui.components.AuraActionIconButton
import com.omniverselabs.aura_launcher.ui.components.AuraSectionChip
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shop
import androidx.compose.material.icons.rounded.SortByAlpha
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.omniverselabs.aura_launcher.data.AppCategory
import com.omniverselabs.aura_launcher.data.AppEntry
import com.omniverselabs.aura_launcher.data.CanvasGestureRecognizer
import com.omniverselabs.aura_launcher.data.CategoryConfig
import com.omniverselabs.aura_launcher.data.CategoryIconRegistry
import com.omniverselabs.aura_launcher.ui.theme.AppCircleIcon
import com.omniverselabs.aura_launcher.ui.theme.AuraMotion
import com.omniverselabs.aura_launcher.ui.theme.AuraSpacing
import com.omniverselabs.aura_launcher.ui.theme.auraInteractive

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppDrawerSheet(
    allApps: List<AppEntry>,
    categories: List<CategoryConfig>,
    hiddenPackages: Set<String>,
    customCategories: Map<String, String>,
    useMinimalOPack: Boolean,
    drawerViewMode: DrawerViewMode = DrawerViewMode.GROUPED,
    expandedCategoryIds: Set<String> = setOf("SOCIAL", "GAMES"),
    onToggleCategoryExpanded: (String) -> Unit = {},
    onSetDrawerViewMode: (DrawerViewMode) -> Unit = {},
    onLaunchApp: (String) -> Unit,
    onAppInfo: (String) -> Unit,
    onAddToHome: (String) -> Unit = {},
    onStartDrawerDrag: (AppEntry, Offset) -> Unit = { _, _ -> },
    onUpdateDrawerDrag: (Offset) -> Unit = {},
    onEndDrawerDrag: () -> Unit = {},
    onChangeCategory: (String, String) -> Unit,
    onSaveCategory: (CategoryConfig) -> Unit,
    onDeleteCategory: (String) -> Unit,
    onToggleHidden: (String) -> Unit,
    onUnlockHiddenVault: ((Boolean) -> Unit) -> Unit,
    onLaunchGoogleSearch: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val listState = rememberLazyListState()
    var pullDownPx by remember { mutableStateOf(0f) }
    val pullDownCloseConnection = remember(listState, onClose) {
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: androidx.compose.ui.geometry.Offset,
                available: androidx.compose.ui.geometry.Offset,
                source: NestedScrollSource
            ): androidx.compose.ui.geometry.Offset {
                if (source == NestedScrollSource.UserInput &&
                    listState.firstVisibleItemIndex == 0 &&
                    listState.firstVisibleItemScrollOffset == 0 &&
                    available.y > 0f
                ) {
                    pullDownPx = (pullDownPx + available.y).coerceAtMost(240f)
                    if (pullDownPx > 140f) {
                        pullDownPx = 0f
                        onClose()
                    }
                    return available
                }
                return androidx.compose.ui.geometry.Offset.Zero
            }

            override suspend fun onPostFling(
                consumed: androidx.compose.ui.unit.Velocity,
                available: androidx.compose.ui.unit.Velocity
            ): androidx.compose.ui.unit.Velocity {
                if (pullDownPx > 100f) onClose()
                pullDownPx = 0f
                return androidx.compose.ui.unit.Velocity.Zero
            }
        }
    }
    val pullScale by androidx.compose.animation.core.animateFloatAsState(
        targetValue = (1f - (pullDownPx / 240f) * 0.06f).coerceIn(0.92f, 1f),
        label = "drawer_pull_scale"
    )
    val pullAlpha by androidx.compose.animation.core.animateFloatAsState(
        targetValue = (1f - (pullDownPx / 240f) * 0.25f).coerceIn(0.7f, 1f),
        label = "drawer_pull_alpha"
    )
    var query by remember { mutableStateOf("") }
    var showHiddenVault by remember { mutableStateOf(false) }
    var selectedAppForMenu by remember { mutableStateOf<AppEntry?>(null) }
    var editingCategory by remember { mutableStateOf<CategoryConfig?>(null) }
    var isCreatingCategory by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }

    val activeIds = remember(categories) { categories.map { it.id }.toSet() }
    val fallbackCatId = remember(categories) {
        categories.firstOrNull { it.id == AppCategory.UTILITIES.name }?.id
            ?: categories.lastOrNull()?.id
            ?: AppCategory.UTILITIES.name
    }

    val effectiveApps = remember(allApps, hiddenPackages, showHiddenVault) {
        allApps.filter { app ->
            if (showHiddenVault) app.packageName in hiddenPackages
            else app.packageName !in hiddenPackages
        }
    }

    val mathResult = remember(query) { CanvasGestureRecognizer.evaluateMathExpression(query) }
    val unitResult = remember(query) { evaluateUnitConversion(query) }
    val matchingSettings = remember(query) { findMatchingSettingsShortcuts(query) }

    val filtered = remember(effectiveApps, query) {
        if (query.isBlank()) effectiveApps
        else effectiveApps.filter { it.label.contains(query.trim(), ignoreCase = true) }
    }
    val grouped = remember(filtered, categories, customCategories, activeIds, fallbackCatId) {
        val buckets = linkedMapOf<String, MutableList<AppEntry>>()
        categories.forEach { buckets[it.id] = mutableListOf() }
        filtered.forEach { app ->
            val assigned = customCategories[app.packageName]?.takeIf { it in activeIds }
                ?: app.category.name.takeIf { it in activeIds }
                ?: fallbackCatId
            buckets.getOrPut(assigned) { mutableListOf() }.add(app)
        }
        categories.mapNotNull { cat ->
            val items = buckets[cat.id].orEmpty()
            // Keep empty custom categories visible so user can see/edit them; hide empty built-ins
            if (items.isEmpty() && cat.isBuiltIn) null else cat to items
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
    ) {
        val cardRadius = com.omniverselabs.aura_launcher.ui.theme.LocalAuraCornerRadius.current
        Column(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = pullScale
                    scaleY = pullScale
                    alpha = pullAlpha
                }
                .padding(horizontal = AuraSpacing.md, vertical = AuraSpacing.md)
        ) {
            // Unified page header card matching Calendar, Media, Health & Smart Home
            val gridMetrics = com.omniverselabs.aura_launcher.ui.components.LocalAuraGridMetrics.current
            var showMoreMenu by remember { mutableStateOf(false) }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(gridMetrics.cellHeight)
                    .clip(RoundedCornerShape(cardRadius))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.94f))
                    .padding(horizontal = AuraSpacing.sm),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(AuraSpacing.sm)
            ) {
                Box(
                    modifier = Modifier.size(40.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Apps,
                        contentDescription = "Apps",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(26.dp)
                    )
                }

                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (query.isEmpty()) {
                        Text(
                            text = if (showHiddenVault) "Hidden Vault..." else "Search apps or 24*7...",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        textStyle = TextStyle(
                            color = MaterialTheme.colorScheme.onSurface,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(focusRequester)
                    )
                }

                if (query.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .auraInteractive(onClick = { query = "" }),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Clear search",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(AuraSpacing.xs),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .auraInteractive(pressedScale = 0.92f) { onLaunchApp("com.android.vending") },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shop,
                            contentDescription = "Play Store",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Box {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .auraInteractive(pressedScale = 0.92f) { showMoreMenu = true },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MoreVert,
                                contentDescription = "Drawer options",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        DropdownMenu(
                            expanded = showMoreMenu,
                            onDismissRequest = { showMoreMenu = false },
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            shape = RoundedCornerShape(20.dp)
                        ) {
                            DropdownMenuItem(
                                text = { Text("New category") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = null
                                    )
                                },
                                onClick = {
                                    showMoreMenu = false
                                    isCreatingCategory = true
                                    editingCategory = CategoryConfig(
                                        id = "custom_${System.currentTimeMillis()}",
                                        name = "",
                                        iconKey = "star",
                                        colorArgb = CategoryIconRegistry.colorChoices.first(),
                                        isBuiltIn = false
                                    )
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(if (showHiddenVault) "Exit hidden apps" else "Hidden apps") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Lock,
                                        contentDescription = null
                                    )
                                },
                                onClick = {
                                    showMoreMenu = false
                                    if (showHiddenVault) {
                                        showHiddenVault = false
                                    } else {
                                        onUnlockHiddenVault { ok ->
                                            if (ok) showHiddenVault = true
                                        }
                                    }
                                }
                            )
                            HorizontalDivider()
                            val nextMode = if (drawerViewMode == DrawerViewMode.GROUPED) DrawerViewMode.AZ_LIST else DrawerViewMode.GROUPED
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        if (drawerViewMode == DrawerViewMode.GROUPED) "Sort: A–Z"
                                        else "Sort: Grouped"
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.SortByAlpha,
                                        contentDescription = null
                                    )
                                },
                                onClick = {
                                    showMoreMenu = false
                                    onSetDrawerViewMode(nextMode)
                                }
                            )
                        }
                    }
                }
            }

            // Quick math, unit conversions, settings shortcuts & fallback web chips directly below header
            if (unitResult != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = AuraSpacing.xs)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.secondaryContainer)
                        .auraInteractive {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cm.setPrimaryClip(ClipData.newPlainText("Conversion", unitResult))
                            Toast.makeText(context, "Copied: $unitResult", Toast.LENGTH_SHORT).show()
                        }
                        .padding(horizontal = AuraSpacing.md, vertical = AuraSpacing.xs),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(AuraSpacing.xs)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Calculate,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = unitResult,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }
            if (matchingSettings.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = AuraSpacing.xs),
                    horizontalArrangement = Arrangement.spacedBy(AuraSpacing.xs)
                ) {
                    matchingSettings.take(3).forEach { (label, action) ->
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                .auraInteractive {
                                    runCatching {
                                        context.startActivity(
                                            android.content.Intent(action).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                                        )
                                    }
                                    onClose()
                                }
                                .padding(horizontal = AuraSpacing.sm, vertical = AuraSpacing.xs)
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
            if (mathResult != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = AuraSpacing.xs)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.secondaryContainer)
                        .auraInteractive {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cm.setPrimaryClip(ClipData.newPlainText("Result", mathResult))
                            Toast.makeText(context, "Copied $mathResult", Toast.LENGTH_SHORT).show()
                        }
                        .padding(horizontal = AuraSpacing.md, vertical = AuraSpacing.sm),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(AuraSpacing.xs)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Calculate,
                        contentDescription = "Calculator",
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "= $mathResult",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    Text(
                        text = "Tap to copy",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (query.isNotBlank() && grouped.isEmpty() && mathResult == null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = AuraSpacing.xs),
                    horizontalArrangement = Arrangement.spacedBy(AuraSpacing.xs)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            .auraInteractive(onClick = {
                                val u = android.net.Uri.parse("https://www.google.com/search?q=" + android.net.Uri.encode(query))
                                val ok = runCatching {
                                    context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, u).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
                                }.isSuccess
                                if (!ok) onLaunchGoogleSearch()
                            })
                            .padding(horizontal = AuraSpacing.sm, vertical = AuraSpacing.xs)
                    ) {
                        Text(text = "Google", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
                    }
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            .auraInteractive(onClick = {
                                val market = android.net.Uri.parse("market://search?q=" + android.net.Uri.encode(query))
                                val ok = runCatching {
                                    context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, market).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
                                }.isSuccess
                                if (!ok) {
                                    val web = android.net.Uri.parse("https://play.google.com/store/search?q=" + android.net.Uri.encode(query))
                                    runCatching { context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, web).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) }
                                }
                            })
                            .padding(horizontal = AuraSpacing.sm, vertical = AuraSpacing.xs)
                    ) {
                        Text(text = "Play Store", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    }
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.secondaryContainer)
                            .auraInteractive(onClick = {
                                val web = android.net.Uri.parse("https://gemini.google.com/app?q=" + android.net.Uri.encode(query))
                                runCatching { context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, web).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) }
                            })
                            .padding(horizontal = AuraSpacing.sm, vertical = AuraSpacing.xs)
                    ) {
                        Text(text = "Gemini", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSecondaryContainer)
                    }
                }
            }

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .nestedScroll(pullDownCloseConnection),
                contentPadding = PaddingValues(vertical = AuraSpacing.sm),
                verticalArrangement = Arrangement.spacedBy(AuraSpacing.xs)
            ) {
                if (drawerViewMode == DrawerViewMode.AZ_LIST) {
                    val byLetter = filtered
                        .sortedBy { it.label.lowercase() }
                        .groupBy { app ->
                            val ch = app.label.firstOrNull()?.uppercaseChar() ?: '#'
                            if (ch.isLetter()) ch.toString() else "#"
                        }
                        .entries
                        .toList()
                    byLetter.forEach { (letter, apps) ->
                        item(key = "az_card_$letter") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(cardRadius))
                                    .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.90f))
                                    .padding(horizontal = AuraSpacing.sm, vertical = AuraSpacing.xs)
                            ) {
                                AuraSectionChip(
                                    label = letter,
                                    highlighted = false,
                                    modifier = Modifier.padding(bottom = AuraSpacing.xxs)
                                )
                                OpenCanvasAppGrid(
                                    apps = apps,
                                    useMinimalOPack = useMinimalOPack,
                                    onLaunchApp = onLaunchApp,
                                    onLongPressApp = { selectedAppForMenu = it },
                                    onStartDrawerDrag = onStartDrawerDrag,
                                    onUpdateDrawerDrag = onUpdateDrawerDrag,
                                    onEndDrawerDrag = onEndDrawerDrag
                                )
                            }
                        }
                    }
                } else {
                    grouped.forEach { (category, apps) ->
                        val isExpanded = query.isNotBlank() || showHiddenVault || (category.id in expandedCategoryIds)
                        item(key = "cat_card_${category.id}") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(cardRadius))
                                    .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.90f))
                                    .padding(horizontal = AuraSpacing.sm, vertical = AuraSpacing.xxs)
                            ) {
                                CategoryHeaderRow(
                                    category = category,
                                    count = apps.size,
                                    expanded = isExpanded,
                                    onToggle = {
                                        onToggleCategoryExpanded(category.id)
                                    },
                                    onLongPress = {
                                        isCreatingCategory = false
                                        editingCategory = category
                                    }
                                )
                                AnimatedVisibility(
                                    visible = isExpanded,
                                    enter = expandVertically(AuraMotion.expressiveSpec()) + fadeIn(),
                                    exit = shrinkVertically(AuraMotion.expressiveSpec()) + fadeOut()
                                ) {
                                    if (apps.isEmpty()) {
                                        Text(
                                            text = "Long-press any app to move it here",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(vertical = AuraSpacing.xs)
                                        )
                                    } else {
                                        OpenCanvasAppGrid(
                                            apps = apps,
                                            useMinimalOPack = useMinimalOPack,
                                            onLaunchApp = onLaunchApp,
                                            onLongPressApp = { selectedAppForMenu = it },
                                            onStartDrawerDrag = onStartDrawerDrag,
                                            onUpdateDrawerDrag = onUpdateDrawerDrag,
                                            onEndDrawerDrag = onEndDrawerDrag
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Long-Press App Action Menu (Recategorize / Hide / App Info)
        var lastSelectedApp by remember { mutableStateOf<AppEntry?>(null) }
        if (selectedAppForMenu != null) lastSelectedApp = selectedAppForMenu
        AnimatedVisibility(
            visible = selectedAppForMenu != null,
            enter = fadeIn(androidx.compose.animation.core.tween(180)),
            exit = fadeOut(androidx.compose.animation.core.tween(180))
        ) {
            val target = lastSelectedApp
            if (target != null) {
                val isHidden = target.packageName in hiddenPackages
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.6f))
                        .auraInteractive(pressedScale = 1f, onClick = { selectedAppForMenu = null }),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    Column(
                        modifier = Modifier
                            .animateEnterExit(
                                enter = androidx.compose.animation.slideInVertically(
                                    animationSpec = androidx.compose.animation.core.spring(
                                        dampingRatio = 0.82f,
                                        stiffness = androidx.compose.animation.core.Spring.StiffnessMedium
                                    )
                                ) { it } + fadeIn(androidx.compose.animation.core.tween(160)),
                                exit = androidx.compose.animation.slideOutVertically(
                                    animationSpec = androidx.compose.animation.core.tween(200)
                                ) { it } + fadeOut(androidx.compose.animation.core.tween(160))
                            )
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                            .background(Color(0xFF1E1E22))
                            .padding(AuraSpacing.md),
                        verticalArrangement = Arrangement.spacedBy(AuraSpacing.sm)
                    ) {
                    Text(
                        text = target.label,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color(0xFFF4F4F6)
                    )
                    Text(
                        text = "Move to Category",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFFA0A0A8)
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(AuraSpacing.xs),
                        verticalArrangement = Arrangement.spacedBy(AuraSpacing.xs)
                    ) {
                        val currentAssignedId = customCategories[target.packageName] ?: target.category.name
                        categories.forEach { cat ->
                            val active = cat.id == currentAssignedId
                            val badgeColor = CategoryIconRegistry.colorFromArgb(cat.colorArgb)
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(if (active) badgeColor else Color(0xFF2A2A2F))
                                    .auraInteractive {
                                        onChangeCategory(target.packageName, cat.id)
                                        selectedAppForMenu = null
                                    }
                                    .padding(horizontal = AuraSpacing.sm, vertical = 6.dp)
                            ) {
                                Text(
                                    text = cat.name,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (active) Color(0xFF121214) else Color(0xFFF4F4F6)
                                )
                            }
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary)
                            .auraInteractive {
                                onAddToHome(target.packageName)
                                selectedAppForMenu = null
                                onClose()
                            }
                            .padding(vertical = AuraSpacing.sm),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Add to Home",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(AuraSpacing.sm)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                                .auraInteractive {
                                    onToggleHidden(target.packageName)
                                    selectedAppForMenu = null
                                }
                                .padding(vertical = AuraSpacing.sm),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (isHidden) "Unhide App" else "Hide App",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.secondaryContainer)
                                .auraInteractive {
                                    onAppInfo(target.packageName)
                                    selectedAppForMenu = null
                                }
                                .padding(vertical = AuraSpacing.sm),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "App Info",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFF121214)
                            )
                        }
                    }
                    }
                }
            }
        }
        // Create / Edit Category Modal Sheet
        var lastEditingCategory by remember { mutableStateOf<CategoryConfig?>(null) }
        if (editingCategory != null) lastEditingCategory = editingCategory
        AnimatedVisibility(
            visible = editingCategory != null,
            enter = fadeIn(androidx.compose.animation.core.tween(180)),
            exit = fadeOut(androidx.compose.animation.core.tween(180))
        ) {
            val initial = lastEditingCategory
            if (initial != null) {
                var draftName by remember(initial.id) { mutableStateOf(initial.name) }
                var draftIconKey by remember(initial.id) { mutableStateOf(initial.iconKey) }
                var draftColorArgb by remember(initial.id) { mutableStateOf(initial.colorArgb) }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.65f))
                        .auraInteractive(pressedScale = 1f, onClick = { editingCategory = null }),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    Column(
                        modifier = Modifier
                            .animateEnterExit(
                                enter = androidx.compose.animation.slideInVertically(
                                    animationSpec = androidx.compose.animation.core.spring(
                                        dampingRatio = 0.82f,
                                        stiffness = androidx.compose.animation.core.Spring.StiffnessMedium
                                    )
                                ) { it } + fadeIn(androidx.compose.animation.core.tween(160)),
                                exit = androidx.compose.animation.slideOutVertically(
                                    animationSpec = androidx.compose.animation.core.tween(200)
                                ) { it } + fadeOut(androidx.compose.animation.core.tween(160))
                            )
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                            .background(Color(0xFF1E1E22))
                            .padding(AuraSpacing.md),
                        verticalArrangement = Arrangement.spacedBy(AuraSpacing.sm)
                    ) {
                    Text(
                        text = if (isCreatingCategory) "New Category" else "Edit Category",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color(0xFFF4F4F6)
                    )
                    val inputRadius = (com.omniverselabs.aura_launcher.ui.theme.LocalAuraCornerRadius.current * 0.7f).coerceAtLeast(8.dp)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(inputRadius))
                            .background(Color(0xFF2A2A2F))
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        if (draftName.isEmpty()) {
                            Text(
                                text = "Category name...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFF7A7A84)
                            )
                        }
                        BasicTextField(
                            value = draftName,
                            onValueChange = { draftName = it },
                            singleLine = true,
                            textStyle = TextStyle(
                                color = Color(0xFFF4F4F6),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            cursorBrush = SolidColor(Color(0xFFF4F4F6)),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Text(
                        text = "Icon",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFFA0A0A8)
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(AuraSpacing.xs),
                        verticalArrangement = Arrangement.spacedBy(AuraSpacing.xs)
                    ) {
                        CategoryIconRegistry.options.forEach { (key, vec) ->
                            val active = draftIconKey == key
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (active) CategoryIconRegistry.colorFromArgb(draftColorArgb)
                                        else Color(0xFF2A2A2F)
                                    )
                                    .auraInteractive { draftIconKey = key },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = vec,
                                    contentDescription = key,
                                    tint = if (active) Color(0xFF141418) else Color(0xFFE4E4EA),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    Text(
                        text = "Color",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFFA0A0A8)
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(AuraSpacing.xs),
                        verticalArrangement = Arrangement.spacedBy(AuraSpacing.xs)
                    ) {
                        CategoryIconRegistry.colorChoices.forEach { argb ->
                            val active = draftColorArgb == argb
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(CategoryIconRegistry.colorFromArgb(argb))
                                    .auraInteractive { draftColorArgb = argb },
                                contentAlignment = Alignment.Center
                            ) {
                                if (active) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFF141418))
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = AuraSpacing.xs),
                        horizontalArrangement = Arrangement.spacedBy(AuraSpacing.sm)
                    ) {
                        if (!isCreatingCategory && categories.size > 1) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(CircleShape)
                                    .background(Color(0xFF3A1E22))
                                    .auraInteractive {
                                        onDeleteCategory(initial.id)
                                        editingCategory = null
                                    }
                                    .padding(vertical = AuraSpacing.sm),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Delete",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color(0xFFF79489)
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(CircleShape)
                                .background(Color(0xFFE4E4EA))
                                .auraInteractive {
                                    val cleanName = draftName.trim()
                                    if (cleanName.isNotEmpty()) {
                                        onSaveCategory(
                                            initial.copy(
                                                name = cleanName,
                                                iconKey = draftIconKey,
                                                colorArgb = draftColorArgb
                                            )
                                        )
                                        editingCategory = null
                                    }
                                }
                                .padding(vertical = AuraSpacing.sm),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Save",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF121214)
                            )
                        }
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun CategoryHeaderRow(
    category: CategoryConfig,
    count: Int,
    expanded: Boolean,
    onToggle: () -> Unit,
    onLongPress: () -> Unit
) {
    val rotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = AuraMotion.expressiveSpring,
        label = "chevron_rot"
    )
    val badgeColor = CategoryIconRegistry.colorFromArgb(category.colorArgb)
    val iconVec = CategoryIconRegistry.iconFor(category.iconKey)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .auraInteractive(pressedScale = 0.98f, onLongClick = onLongPress, onClick = onToggle)
            .padding(vertical = AuraSpacing.xs),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.size(28.dp),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = iconVec,
                contentDescription = category.name,
                tint = badgeColor,
                modifier = Modifier.size(26.dp)
            )
        }

        Spacer(modifier = Modifier.width(AuraSpacing.sm))

        Text(
            text = category.name,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )

        Spacer(modifier = Modifier.width(AuraSpacing.xs))

        Text(
            text = "$count",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.weight(1f))

        Icon(
            imageVector = Icons.Rounded.KeyboardArrowDown,
            contentDescription = if (expanded) "Collapse" else "Expand",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .size(20.dp)
                .graphicsLayer { rotationZ = rotation }
        )
    }
}

@Composable
private fun OpenCanvasAppGrid(
    apps: List<AppEntry>,
    useMinimalOPack: Boolean,
    onLaunchApp: (String) -> Unit,
    onLongPressApp: (AppEntry) -> Unit,
    onStartDrawerDrag: (AppEntry, Offset) -> Unit = { _, _ -> },
    onUpdateDrawerDrag: (Offset) -> Unit = {},
    onEndDrawerDrag: () -> Unit = {}
) {
    val context = LocalContext.current
    val newPackages = remember(apps) {
        val now = System.currentTimeMillis()
        val windowMs = 48L * 60 * 60 * 1000L
        val pm = context.packageManager
        apps.mapNotNull { app ->
            val installedAt = runCatching { pm.getPackageInfo(app.packageName, 0).firstInstallTime }.getOrDefault(0L)
            if (installedAt > 0L && (now - installedAt) in 0L..windowMs) app.packageName else null
        }.toSet()
    }
    val rows = remember(apps) { apps.chunked(4) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = AuraSpacing.xs, bottom = AuraSpacing.xs),
        verticalArrangement = Arrangement.spacedBy(AuraSpacing.md)
    ) {
        rows.forEach { rowApps ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(AuraSpacing.xs)
            ) {
                rowApps.forEach { app ->
                    val isNew = app.packageName in newPackages
                    var itemRootPos by remember { mutableStateOf(Offset.Zero) }
                    var isDraggingToHome by remember { mutableStateOf(false) }
                    var dragDelta by remember { mutableStateOf(Offset.Zero) }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .onGloballyPositioned { coords ->
                                itemRootPos = coords.positionInRoot()
                            }
                            .pointerInput(app.packageName) {
                                detectDragGesturesAfterLongPress(
                                    onDragStart = {
                                        isDraggingToHome = false
                                        dragDelta = Offset.Zero
                                    },
                                    onDrag = { change, amount ->
                                        change.consume()
                                        dragDelta += amount
                                        if (!isDraggingToHome && dragDelta.y < -36f) {
                                            isDraggingToHome = true
                                            onStartDrawerDrag(app, itemRootPos + Offset(size.width / 2f, size.height / 2f) + dragDelta)
                                        } else if (isDraggingToHome) {
                                            onUpdateDrawerDrag(itemRootPos + Offset(size.width / 2f, size.height / 2f) + dragDelta)
                                        }
                                    },
                                    onDragEnd = {
                                        if (isDraggingToHome) {
                                            onEndDrawerDrag()
                                        } else {
                                            onLongPressApp(app)
                                        }
                                        isDraggingToHome = false
                                        dragDelta = Offset.Zero
                                    },
                                    onDragCancel = {
                                        if (isDraggingToHome) onEndDrawerDrag()
                                        isDraggingToHome = false
                                        dragDelta = Offset.Zero
                                    }
                                )
                            }
                            .auraInteractive(
                                onLongClick = { onLongPressApp(app) },
                                onClick = { onLaunchApp(app.packageName) }
                            ),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box {
                            AppCircleIcon(
                                packageName = app.packageName,
                                label = app.label,
                                bitmap = app.iconBitmap,
                                packBitmap = app.packIconBitmap,
                                useMinimalOPack = useMinimalOPack,
                                fallbackColor = app.fallbackPastel,
                                size = 62.dp
                            )
                            if (isNew) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(2.dp)
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF9BE7B0))
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(AuraSpacing.xxs))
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
                repeat(4 - rowApps.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

private fun evaluateUnitConversion(raw: String): String? {
    val q = raw.trim().lowercase()
    val m = Regex("""^(-?\d+(?:\.\d+)?)\s*(km|mi|c|f|kg|lb|cm|in)$""").matchEntire(q) ?: return null
    val value = m.groupValues[1].toDoubleOrNull() ?: return null
    return when (m.groupValues[2]) {
        "km" -> String.format("%.2f km = %.2f mi", value, value * 0.621371)
        "mi" -> String.format("%.2f mi = %.2f km", value, value * 1.60934)
        "c" -> String.format("%.1f °C = %.1f °F", value, value * 9.0 / 5.0 + 32.0)
        "f" -> String.format("%.1f °F = %.1f °C", value, (value - 32.0) * 5.0 / 9.0)
        "kg" -> String.format("%.2f kg = %.2f lb", value, value * 2.20462)
        "lb" -> String.format("%.2f lb = %.2f kg", value, value * 0.453592)
        "cm" -> String.format("%.2f cm = %.2f in", value, value / 2.54)
        "in" -> String.format("%.2f in = %.2f cm", value, value * 2.54)
        else -> null
    }
}

private fun findMatchingSettingsShortcuts(raw: String): List<Pair<String, String>> {
    val q = raw.trim().lowercase()
    if (q.length < 2) return emptyList()
    val catalog = listOf(
        "Wi-Fi" to android.provider.Settings.ACTION_WIFI_SETTINGS,
        "Bluetooth" to android.provider.Settings.ACTION_BLUETOOTH_SETTINGS,
        "Display" to android.provider.Settings.ACTION_DISPLAY_SETTINGS,
        "Sound" to android.provider.Settings.ACTION_SOUND_SETTINGS,
        "Battery" to android.content.Intent.ACTION_POWER_USAGE_SUMMARY,
        "Apps" to android.provider.Settings.ACTION_APPLICATION_SETTINGS
    )
    return catalog.filter { it.first.lowercase().contains(q) }
}
