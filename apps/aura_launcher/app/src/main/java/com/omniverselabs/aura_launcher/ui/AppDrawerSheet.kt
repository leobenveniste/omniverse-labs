package com.omniverselabs.aura_launcher.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Search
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
import com.omniverselabs.aura_launcher.ui.theme.AppCircleIcon
import com.omniverselabs.aura_launcher.ui.theme.AuraMotion
import com.omniverselabs.aura_launcher.ui.theme.AuraSpacing
import com.omniverselabs.aura_launcher.ui.theme.auraInteractive

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppDrawerSheet(
    allApps: List<AppEntry>,
    hiddenPackages: Set<String>,
    customCategories: Map<String, AppCategory>,
    useMinimalOPack: Boolean,
    autoOpenKeyboard: Boolean,
    onLaunchApp: (String) -> Unit,
    onAppInfo: (String) -> Unit,
    onChangeCategory: (String, AppCategory) -> Unit,
    onToggleHidden: (String) -> Unit,
    onUnlockHiddenVault: ((Boolean) -> Unit) -> Unit,
    onLaunchGoogleSearch: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    var showHiddenVault by remember { mutableStateOf(false) }
    var selectedAppForMenu by remember { mutableStateOf<AppEntry?>(null) }
    val focusRequester = remember { FocusRequester() }
    val expandedCategories = remember {
        mutableStateMapOf(
            AppCategory.SOCIAL to true,
            AppCategory.GAMES to true
        )
    }

    LaunchedEffect(autoOpenKeyboard) {
        if (autoOpenKeyboard) {
            runCatching { focusRequester.requestFocus() }
        }
    }

    val effectiveApps = remember(allApps, hiddenPackages, customCategories, showHiddenVault) {
        allApps
            .filter { app ->
                if (showHiddenVault) app.packageName in hiddenPackages
                else app.packageName !in hiddenPackages
            }
            .map { app ->
                val overrideCat = customCategories[app.packageName]
                if (overrideCat != null) app.copy(category = overrideCat) else app
            }
    }

    val mathResult = remember(query) { CanvasGestureRecognizer.evaluateMathExpression(query) }

    val filtered = remember(effectiveApps, query) {
        if (query.isBlank()) effectiveApps
        else effectiveApps.filter { it.label.contains(query.trim(), ignoreCase = true) }
    }
    val grouped = remember(filtered) {
        AppCategory.entries.mapNotNull { cat ->
            val items = filtered.filter { it.category == cat }
            if (items.isEmpty()) null else cat to items
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = AuraSpacing.md, vertical = AuraSpacing.md)
        ) {
            // Minimal hairline open search bar + Biometric Vault trigger
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = AuraSpacing.xs, bottom = AuraSpacing.xs),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = "Search apps",
                    tint = Color(0xFFA0A0A8),
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(AuraSpacing.sm))
                Box(modifier = Modifier.weight(1f)) {
                    if (query.isEmpty()) {
                        Text(
                            text = if (showHiddenVault) "Hidden Vault..." else "Search apps or 24*7...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFF7A7A84)
                        )
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        textStyle = TextStyle(
                            color = Color(0xFFF4F4F6),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        cursorBrush = SolidColor(Color(0xFFF4F4F6)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(focusRequester)
                    )
                }

                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = "Hidden Apps Vault",
                    tint = if (showHiddenVault) Color(0xFF9BE7B0) else Color(0xFFA0A0A8),
                    modifier = Modifier
                        .size(20.dp)
                        .auraInteractive(onClick = {
                            if (showHiddenVault) {
                                showHiddenVault = false
                            } else {
                                onUnlockHiddenVault { ok ->
                                    if (ok) showHiddenVault = true
                                }
                            }
                        })
                )
                Spacer(modifier = Modifier.width(AuraSpacing.sm))

                if (query.isNotEmpty()) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Clear search",
                        tint = Color(0xFFA0A0A8),
                        modifier = Modifier
                            .size(20.dp)
                            .auraInteractive(onClick = { query = "" })
                    )
                }
            }

            HorizontalDivider(color = Color(0xFF28282E), thickness = 1.dp)

            if (mathResult != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = AuraSpacing.sm)
                        .clip(CircleShape)
                        .background(Color(0xFF23252C))
                        .auraInteractive {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cm.setPrimaryClip(ClipData.newPlainText("Result", mathResult))
                            Toast.makeText(context, "Copied $mathResult", Toast.LENGTH_SHORT).show()
                        }
                        .padding(horizontal = AuraSpacing.md, vertical = AuraSpacing.xs),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(AuraSpacing.xs)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Calculate,
                        contentDescription = "Calculator",
                        tint = Color(0xFF9BE7B0),
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "= $mathResult",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF9BE7B0)
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    Text(
                        text = "Tap to copy",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFFA0A0A8)
                    )
                }
            }

            if (query.isNotBlank() && grouped.isEmpty() && mathResult == null) {
                Box(
                    modifier = Modifier
                        .padding(top = AuraSpacing.md)
                        .clip(CircleShape)
                        .background(Color(0xFF23252C))
                        .auraInteractive(onClick = onLaunchGoogleSearch)
                        .padding(horizontal = AuraSpacing.md, vertical = AuraSpacing.sm)
                ) {
                    Text(
                        text = "Search Google for \"$query\"",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFF4F4F6)
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(vertical = AuraSpacing.sm)
            ) {
                grouped.forEach { (category, apps) ->
                    val isExpanded = query.isNotBlank() || showHiddenVault || (expandedCategories[category] == true)
                    item(key = "header_${category.name}") {
                        CategoryHeaderRow(
                            category = category,
                            count = apps.size,
                            expanded = isExpanded,
                            onToggle = {
                                expandedCategories[category] = !(expandedCategories[category] == true)
                            }
                        )
                    }

                    item(key = "grid_${category.name}") {
                        AnimatedVisibility(
                            visible = isExpanded,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut()
                        ) {
                            OpenCanvasAppGrid(
                                apps = apps,
                                useMinimalOPack = useMinimalOPack,
                                onLaunchApp = onLaunchApp,
                                onLongPressApp = { selectedAppForMenu = it }
                            )
                        }
                    }

                    item(key = "divider_${category.name}") {
                        HorizontalDivider(
                            color = Color(0xFF222228),
                            thickness = 1.dp,
                            modifier = Modifier.padding(vertical = AuraSpacing.xs)
                        )
                    }
                }
            }
        }

        // Long-Press App Action Menu (Recategorize / Hide / App Info)
        if (selectedAppForMenu != null) {
            val target = selectedAppForMenu!!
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
                        AppCategory.entries.forEach { cat ->
                            val active = cat == target.category
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(if (active) cat.badgeColor else Color(0xFF2A2A2F))
                                    .auraInteractive {
                                        onChangeCategory(target.packageName, cat)
                                        selectedAppForMenu = null
                                    }
                                    .padding(horizontal = AuraSpacing.sm, vertical = 6.dp)
                            ) {
                                Text(
                                    text = cat.displayName,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (active) Color(0xFF121214) else Color(0xFFF4F4F6)
                                )
                            }
                        }
                    }
                    HorizontalDivider(color = Color(0xFF2E2E34))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(AuraSpacing.sm)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(CircleShape)
                                .background(Color(0xFF2A2A2F))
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
                                color = Color(0xFFF4F4F6)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(CircleShape)
                                .background(Color(0xFFE4E4EA))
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
}

@Composable
private fun CategoryHeaderRow(
    category: AppCategory,
    count: Int,
    expanded: Boolean,
    onToggle: () -> Unit
) {
    val rotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = AuraMotion.expressiveSpring,
        label = "chevron_rot"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .auraInteractive(pressedScale = 0.98f, onClick = onToggle)
            .padding(vertical = AuraSpacing.xs),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(category.badgeColor),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = category.icon,
                contentDescription = category.displayName,
                tint = Color(0xFF141418),
                modifier = Modifier.size(16.dp)
            )
        }

        Spacer(modifier = Modifier.width(AuraSpacing.sm))

        Text(
            text = category.displayName,
            style = MaterialTheme.typography.titleMedium,
            color = Color(0xFFF4F4F6)
        )

        Spacer(modifier = Modifier.width(AuraSpacing.xs))

        Text(
            text = "$count",
            style = MaterialTheme.typography.labelMedium,
            color = Color(0xFF8C8C96)
        )

        Spacer(modifier = Modifier.weight(1f))

        Icon(
            imageVector = Icons.Rounded.KeyboardArrowDown,
            contentDescription = if (expanded) "Collapse" else "Expand",
            tint = Color(0xFFA0A0A8),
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
    onLongPressApp: (AppEntry) -> Unit
) {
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
                horizontalArrangement = Arrangement.spacedBy(AuraSpacing.sm)
            ) {
                rowApps.forEach { app ->
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .auraInteractive(
                                onLongClick = { onLongPressApp(app) },
                                onClick = { onLaunchApp(app.packageName) }
                            ),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        AppCircleIcon(
                            packageName = app.packageName,
                            label = app.label,
                            bitmap = app.iconBitmap,
                            useMinimalOPack = useMinimalOPack,
                            fallbackColor = app.fallbackPastel,
                            size = 52.dp
                        )
                        Spacer(modifier = Modifier.height(AuraSpacing.xxs))
                        Text(
                            text = app.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = Color(0xFFDCDCE2),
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
