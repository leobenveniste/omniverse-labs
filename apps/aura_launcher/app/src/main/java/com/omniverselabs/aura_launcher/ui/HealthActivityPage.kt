package com.omniverselabs.aura_launcher.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.omniverselabs.aura_launcher.data.HealthSnapshot
import com.omniverselabs.aura_launcher.data.HydrationUnit
import com.omniverselabs.aura_launcher.ui.components.AuraSubPageHeader
import com.omniverselabs.aura_launcher.ui.components.HideDialogStatusBar
import com.omniverselabs.aura_launcher.ui.theme.AuraMotion
import com.omniverselabs.aura_launcher.ui.theme.AuraSpacing
import com.omniverselabs.aura_launcher.ui.theme.DetentType
import com.omniverselabs.aura_launcher.ui.theme.LocalAuraCornerRadius
import com.omniverselabs.aura_launcher.ui.theme.auraInteractive
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HealthActivityPage(
    state: HealthSnapshot,
    isVisible: Boolean,
    idleAnimationsEnabled: Boolean = true,
    onRequestPermissions: () -> Unit,
    onRefresh: () -> Unit,
    onOpenGoogleFit: () -> Unit,
    onAddWater: (Int) -> Unit,
    onSetHydrationUnit: (HydrationUnit) -> Unit = {},
    onSetWaterGoal: (Int) -> Unit = {},
    onSetReminderMinutes: (Int) -> Unit = {},
    onSetStepGoal: (Long) -> Unit = {},
    onSetMoveMinutesGoal: (Int) -> Unit = {},
    onLongPressEmpty: () -> Unit,
    accentColor: androidx.compose.ui.graphics.Color = androidx.compose.ui.graphics.Color.Unspecified,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var animateTrigger by remember { mutableStateOf(false) }
    var showSettingsSheet by remember { mutableStateOf(false) }

    LaunchedEffect(isVisible) {
        if (isVisible) {
            animateTrigger = true
            onRefresh()
        } else {
            animateTrigger = false
        }
    }

    val stepsTarget = if (animateTrigger && state.stepGoal > 0) {
        (state.steps.toFloat() / state.stepGoal.toFloat()).coerceIn(0f, 1f)
    } else 0f
    val moveTarget = if (animateTrigger && state.moveMinutesGoal > 0) {
        (state.moveMinutes.toFloat() / state.moveMinutesGoal.toFloat()).coerceIn(0f, 1f)
    } else 0f
    val waterTarget = if (animateTrigger && state.waterGoal > 0) {
        (state.waterCount.toFloat() / state.waterGoal.toFloat()).coerceIn(0f, 1f)
    } else 0f

    val stepsProgress by animateFloatAsState(
        targetValue = stepsTarget,
        animationSpec = tween(durationMillis = 850),
        label = "health_steps_ring"
    )
    val moveProgress by animateFloatAsState(
        targetValue = moveTarget,
        animationSpec = tween(durationMillis = 950, delayMillis = 80),
        label = "health_move_ring"
    )
    val waterProgress by animateFloatAsState(
        targetValue = waterTarget,
        animationSpec = AuraMotion.expressiveSpec(),
        label = "health_water_bar"
    )

    val resolvedAccent = if (accentColor != androidx.compose.ui.graphics.Color.Unspecified) {
        accentColor
    } else MaterialTheme.colorScheme.primary
    val stepsColor = resolvedAccent
    val moveColor = MaterialTheme.colorScheme.tertiary
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
    val cardRadius = LocalAuraCornerRadius.current

    val grid = com.omniverselabs.aura_launcher.ui.components.LocalAuraGridMetrics.current
    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .auraInteractive(
                    pressedScale = 1f,
                    onLongClick = onLongPressEmpty,
                    onClick = {}
                )
                .padding(start = AuraSpacing.md, end = AuraSpacing.md, top = 0.dp, bottom = AuraSpacing.md)
        ) {
            AuraSubPageHeader(
                title = "Health & Activity",
                accentColor = resolvedAccent,
                leadingIcon = Icons.Rounded.Favorite,
                actions = {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .auraInteractive(pressedScale = 0.92f) { showSettingsSheet = true },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = "Health settings",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    val fitAppIcon = remember(context) {
                        runCatching {
                            val d = context.packageManager.getApplicationIcon("com.google.android.apps.fitness")
                            d.toBitmap(96, 96).asImageBitmap()
                        }.getOrNull()
                    }
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .auraInteractive(pressedScale = 0.92f, onClick = onOpenGoogleFit),
                        contentAlignment = Alignment.Center
                    ) {
                        if (fitAppIcon != null) {
                            androidx.compose.foundation.Image(
                                bitmap = fitAppIcon,
                                contentDescription = "Open Google Fit",
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Favorite,
                                contentDescription = "Open Google Fit",
                                tint = resolvedAccent,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            )

            Spacer(modifier = Modifier.height(grid.rowGap))

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(bottom = 0.dp),
                verticalArrangement = Arrangement.spacedBy(grid.rowGap)
            ) {
                if (!state.hasPermissions) {
                    item(key = "health_connect_cta") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(grid.cellHeight)
                                .clip(RoundedCornerShape(cardRadius))
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                .padding(horizontal = AuraSpacing.md, vertical = AuraSpacing.xs),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(AuraSpacing.sm)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Sync Google Fit",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = resolvedAccent,
                                    maxLines = 1
                                )
                                Text(
                                    text = "Connect Health Connect",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                            Button(
                                onClick = if (state.isAvailable) onRequestPermissions else onOpenGoogleFit
                            ) {
                                Text("Connect")
                            }
                        }
                    }
                }

                // 2-Ring Activity Card (Steps + Move Minutes — exact 2 rows)
                item(key = "activity_rings") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(grid.spanHeight(2))
                            .clip(RoundedCornerShape(cardRadius))
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            .padding(AuraSpacing.md),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(AuraSpacing.md)
                    ) {
                        Box(
                            modifier = Modifier.size(128.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val stroke = 14.dp.toPx()
                                val gap = 8.dp.toPx()
                                val rings = listOf(
                                    Triple(0f, stepsColor, stepsProgress),
                                    Triple(stroke + gap, moveColor, moveProgress)
                                )
                                rings.forEach { (inset, color, progress) ->
                                    val arcInset = inset + stroke / 2f
                                    val arcSize = Size(
                                        width = (size.width - arcInset * 2f).coerceAtLeast(8f),
                                        height = (size.height - arcInset * 2f).coerceAtLeast(8f)
                                    )
                                    val topLeft = Offset(arcInset, arcInset)
                                    drawArc(
                                        color = trackColor,
                                        startAngle = -90f,
                                        sweepAngle = 360f,
                                        useCenter = false,
                                        topLeft = topLeft,
                                        size = arcSize,
                                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                                    )
                                    if (progress > 0.005f) {
                                        drawArc(
                                            color = color,
                                            startAngle = -90f,
                                            sweepAngle = 360f * progress,
                                            useCenter = false,
                                            topLeft = topLeft,
                                            size = arcSize,
                                            style = Stroke(width = stroke, cap = StrokeCap.Round)
                                        )
                                    }
                                }
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "${(stepsProgress * state.stepGoal).toInt()}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "steps",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(AuraSpacing.md)
                        ) {
                            RingLegendRow(
                                color = stepsColor,
                                icon = Icons.AutoMirrored.Rounded.DirectionsWalk,
                                label = "Steps",
                                value = "${state.steps} / ${state.stepGoal}"
                            )
                            RingLegendRow(
                                color = moveColor,
                                icon = Icons.Rounded.Timer,
                                label = "Move min",
                                value = "${state.moveMinutes} / ${state.moveMinutesGoal} min"
                            )
                        }
                    }
                }

                // Stats Duo: Move Minutes + Distance (exact 1 row)
                item(key = "stats_duo") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(grid.cellHeight),
                        horizontalArrangement = Arrangement.spacedBy(grid.colGap)
                    ) {
                        StatMiniCard(
                            label = "Move min",
                            value = "${state.moveMinutes} min",
                            modifier = Modifier.weight(1f).fillMaxHeight()
                        )
                        StatMiniCard(
                            label = "Distance",
                            value = String.format(Locale.getDefault(), "%.1f km", state.distanceKm),
                            modifier = Modifier.weight(1f).fillMaxHeight()
                        )
                    }
                }

                // Last 7 days Steps bar chart (exact 2 rows)
                item(key = "weekly_steps_chart") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(grid.spanHeight(2))
                            .clip(RoundedCornerShape(cardRadius))
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            .padding(AuraSpacing.md),
                        verticalArrangement = Arrangement.spacedBy(AuraSpacing.xs)
                    ) {
                        val bars = if (state.weeklySteps.isNotEmpty()) state.weeklySteps else {
                            listOf("M", "T", "W", "T", "F", "S", "S").mapIndexed { idx, l ->
                                com.omniverselabs.aura_launcher.data.DailyStepsBar(l, 0L, idx == 6)
                            }
                        }
                        val activeDays = bars.count { it.steps >= state.stepGoal }
                        var currentStreak = 0
                        for (b in bars.asReversed()) {
                            if (b.steps >= state.stepGoal) currentStreak++ else break
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Last 7 days",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "$activeDays of 7 hit goal · ${currentStreak}d streak",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = "Goal ${state.stepGoal}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        val maxVal = maxOf(state.stepGoal, bars.maxOfOrNull { it.steps } ?: 0L, 1L)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            bars.forEach { bar ->
                                val targetFrac = if (animateTrigger) {
                                    (bar.steps.toFloat() / maxVal.toFloat()).coerceIn(0.06f, 1f)
                                } else 0.06f
                                val barFrac by animateFloatAsState(
                                    targetValue = targetFrac,
                                    animationSpec = tween(650),
                                    label = "step_bar_${bar.dayLetter}"
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxWidth(),
                                        contentAlignment = Alignment.BottomCenter
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxHeight(barFrac)
                                                .fillMaxWidth(0.46f)
                                                .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                                                .background(
                                                    if (bar.isToday) resolvedAccent
                                                    else MaterialTheme.colorScheme.surfaceContainerHighest
                                                )
                                        )
                                    }
                                    val hitGoal = bar.steps >= state.stepGoal
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (hitGoal) resolvedAccent
                                                else MaterialTheme.colorScheme.surfaceContainerHighest
                                            )
                                    )
                                    Text(
                                        text = bar.dayLetter,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (bar.isToday) FontWeight.Bold else FontWeight.Normal,
                                        color = if (bar.isToday) resolvedAccent else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                // Interactive Hydration Tracker (exact 2 rows)
                item(key = "water_tracker") {
                    val unitWord = if (state.waterGoal == 1) state.hydrationUnit.unitSingular else state.hydrationUnit.unitPlural
                    val totalLiters = (state.waterCount * state.hydrationUnit.mlEach) / 1000.0
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(grid.spanHeight(2))
                            .clip(RoundedCornerShape(cardRadius))
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            .padding(AuraSpacing.md),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(AuraSpacing.xs)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.WaterDrop,
                                    contentDescription = "Hydration",
                                    tint = resolvedAccent,
                                    modifier = Modifier.size(24.dp)
                                )
                                Column {
                                    Text(
                                        text = "Hydration",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    val lastWaterLabel = remember(state.lastWaterAddedAtMillis, isVisible) {
                                        if (state.lastWaterAddedAtMillis <= 0L) {
                                            "No water logged yet"
                                        } else {
                                            val elapsedMin = ((System.currentTimeMillis() - state.lastWaterAddedAtMillis) / 60_000L).coerceAtLeast(0L)
                                            when {
                                                elapsedMin < 1L -> "Last: just now"
                                                elapsedMin < 60L -> "Last: ${elapsedMin}m ago"
                                                else -> {
                                                    val hrs = elapsedMin / 60L
                                                    val mins = elapsedMin % 60L
                                                    if (mins == 0L) "Last: ${hrs}h ago" else "Last: ${hrs}h ${mins}m ago"
                                                }
                                            }
                                        }
                                    }
                                    Text(
                                        text = String.format(
                                            Locale.getDefault(),
                                            "%d of %d %s (%.1f L)",
                                            state.waterCount,
                                            state.waterGoal,
                                            unitWord,
                                            totalLiters
                                        ),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = lastWaterLabel,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f)
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(AuraSpacing.xs)) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                                        .auraInteractive(pressedScale = 0.9f) {
                                            AuraMotion.performDetent(context, DetentType.CLICK)
                                            onAddWater(-1)
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Remove,
                                        contentDescription = "Remove",
                                        tint = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .height(36.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary)
                                        .auraInteractive(pressedScale = 0.9f) {
                                            AuraMotion.performDetent(context, DetentType.CLICK)
                                            onAddWater(1)
                                        }
                                        .padding(horizontal = AuraSpacing.sm),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Add,
                                            contentDescription = "Add",
                                            tint = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = "1 ${state.hydrationUnit.unitSingular}",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onPrimary
                                        )
                                    }
                                }
                            }
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(waterProgress.coerceIn(0f, 1f))
                                    .height(10.dp)
                                    .clip(CircleShape)
                                    .background(resolvedAccent)
                            ) {
                                if (isVisible && idleAnimationsEnabled && waterProgress > 0.02f) {
                                    com.omniverselabs.aura_launcher.ui.components.LiquidWaveLine(
                                        color = androidx.compose.ui.graphics.Color.White.copy(alpha = if (waterProgress >= 1f) 0.35f else 0.22f),
                                        active = true,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                        }
                        // Quick-add chips + goal pace hint
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            val remaining = (state.waterGoal - state.waterCount).coerceAtLeast(0)
                            Text(
                                text = if (remaining == 0) "Daily goal reached ✓" else "$remaining left today",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (remaining == 0) resolvedAccent else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(AuraSpacing.xxs)) {
                                listOf(1 to "+1", 2 to "+2").forEach { (delta, lbl) ->
                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                                            .auraInteractive(pressedScale = 0.9f) {
                                                AuraMotion.performDetent(context, DetentType.CLICK)
                                                onAddWater(delta)
                                            }
                                            .padding(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = lbl,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (showSettingsSheet) {
            val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            ModalBottomSheet(
                onDismissRequest = { showSettingsSheet = false },
                sheetState = sheetState,
                contentWindowInsets = { androidx.compose.foundation.layout.WindowInsets(0) },
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                contentColor = MaterialTheme.colorScheme.onSurface,
                shape = RoundedCornerShape(topStart = cardRadius, topEnd = cardRadius)
            ) {
                HideDialogStatusBar()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = AuraSpacing.md)
                        .padding(bottom = AuraSpacing.lg),
                    verticalArrangement = Arrangement.spacedBy(AuraSpacing.md)
                ) {
                    Text(
                        text = "Health Settings",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    // Hydration unit toggle
                    Column(verticalArrangement = Arrangement.spacedBy(AuraSpacing.xs)) {
                        Text(
                            text = "Hydration Unit",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(AuraSpacing.xs)
                        ) {
                            HydrationUnit.entries.forEach { unit ->
                                val selected = state.hydrationUnit == unit
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(CircleShape)
                                        .background(
                                            if (selected) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.surfaceContainerHigh
                                        )
                                        .auraInteractive { onSetHydrationUnit(unit) }
                                        .padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = unit.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimary
                                        else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }

                    // Hydration goal stepper
                    GoalStepperRow(
                        label = "Daily hydration goal",
                        valueText = "${state.waterGoal} ${state.hydrationUnit.unitPlural}",
                        onDecrease = { onSetWaterGoal(state.waterGoal - 1) },
                        onIncrease = { onSetWaterGoal(state.waterGoal + 1) }
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(AuraSpacing.xs)) {
                        Text(
                            text = "Hydration Reminder",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Pauses at night (22:00–08:00) and after hitting your daily goal.",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        val reminderOptions = listOf(
                            0 to "Off",
                            60 to "1h",
                            90 to "1.5h",
                            120 to "2h",
                            180 to "3h",
                            240 to "4h"
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(AuraSpacing.xs)
                        ) {
                            reminderOptions.forEach { (mins, label) ->
                                val selected = state.hydrationReminderMinutes == mins
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(CircleShape)
                                        .background(
                                            if (selected) resolvedAccent
                                            else MaterialTheme.colorScheme.surfaceContainerHighest
                                        )
                                        .auraInteractive(pressedScale = 0.94f) {
                                            onSetReminderMinutes(mins)
                                        }
                                        .padding(vertical = AuraSpacing.xs),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                    GoalStepperRow(
                        label = "Daily step goal",
                        valueText = "${state.stepGoal}",
                        onDecrease = { onSetStepGoal(state.stepGoal - 1000L) },
                        onIncrease = { onSetStepGoal(state.stepGoal + 1000L) }
                    )
                    GoalStepperRow(
                        label = "Daily move min goal",
                        valueText = "${state.moveMinutesGoal} min",
                        onDecrease = { onSetMoveMinutesGoal(state.moveMinutesGoal - 10) },
                        onIncrease = { onSetMoveMinutesGoal(state.moveMinutesGoal + 10) }
                    )
                }
            }
        }
    }
}

@Composable
private fun GoalStepperRow(
    label: String,
    valueText: String,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AuraSpacing.xs)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .auraInteractive(onClick = onDecrease),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Remove, contentDescription = "Decrease", modifier = Modifier.size(18.dp))
            }
            Text(
                text = valueText,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .auraInteractive(onClick = onIncrease),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Increase", modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun RingLegendRow(
    color: androidx.compose.ui.graphics.Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AuraSpacing.xs)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(18.dp)
        )
        Column {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun StatMiniCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val cardRadius = LocalAuraCornerRadius.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(cardRadius))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(horizontal = AuraSpacing.sm, vertical = AuraSpacing.xs),
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
