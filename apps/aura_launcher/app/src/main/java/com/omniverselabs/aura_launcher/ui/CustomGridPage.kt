package com.omniverselabs.aura_launcher.ui

import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.animation.core.animateIntOffsetAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.omniverselabs.aura_launcher.data.AppEntry
import com.omniverselabs.aura_launcher.data.CustomGridPageConfig
import com.omniverselabs.aura_launcher.ui.components.AuraGridMetrics
import com.omniverselabs.aura_launcher.ui.components.HideDialogStatusBar
import com.omniverselabs.aura_launcher.ui.components.LocalAuraGridMetrics
import com.omniverselabs.aura_launcher.ui.theme.AppCircleIcon
import com.omniverselabs.aura_launcher.ui.theme.AuraMotion
import com.omniverselabs.aura_launcher.ui.theme.AuraSpacing
import com.omniverselabs.aura_launcher.ui.theme.DetentType
import com.omniverselabs.aura_launcher.ui.theme.LocalAuraCornerRadius
import com.omniverselabs.aura_launcher.ui.theme.auraInteractive
import kotlin.math.roundToInt

/**
 * Custom empty 9×5 launcher grid page.
 * Users can tap any empty cell to place an app shortcut, long-press + drag to move/swap
 * items between cells, or long-press + release to remove / open App Info.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomGridPage(
    page: CustomGridPageConfig,
    allApps: List<AppEntry>,
    appsByPackage: Map<String, AppEntry>,
    useMinimalOPack: Boolean,
    showIconLabels: Boolean,
    lockHomeLayout: Boolean,
    onLaunchApp: (String, Rect?, View?) -> Unit,
    onAppInfo: (String) -> Unit,
    onSetCell: (row: Int, col: Int, packageName: String?) -> Unit,
    onMoveCell: (fromKey: String, toKey: String) -> Unit,
    onLongPressEmpty: () -> Unit,
    modifier: Modifier = Modifier
) {
    val grid = LocalAuraGridMetrics.current
    val density = LocalDensity.current
    val context = LocalContext.current
    val view = LocalView.current
    val cornerRadius = LocalAuraCornerRadius.current

    var pickerTarget by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var menuTargetKey by remember { mutableStateOf<String?>(null) }
    var draggingKey by remember { mutableStateOf<String?>(null) }
    var dragOrigin by remember { mutableStateOf(Offset.Zero) }
    var dragDelta by remember { mutableStateOf(Offset.Zero) }
    val dragSlopPx = with(density) { 12.dp.toPx() }

    val cellWPx = with(density) { grid.cellWidth.toPx() }
    val cellHPx = with(density) { grid.cellHeight.toPx() }
    val colGapPx = with(density) { grid.colGap.toPx() }
    val rowGapPx = with(density) { grid.rowGap.toPx() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = AuraGridMetrics.HORIZONTAL_PADDING, vertical = 0.dp)
            .padding(bottom = AuraGridMetrics.BOTTOM_PADDING)
    ) {
        // Subtle 9×5 empty grid slots (always tappable to add apps)
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(grid.rowGap)
        ) {
            for (r in 0 until AuraGridMetrics.GRID_ROWS) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(grid.cellHeight),
                    horizontalArrangement = Arrangement.spacedBy(grid.colGap)
                ) {
                    for (c in 0 until AuraGridMetrics.GRID_COLS) {
                        val cellKey = "$r,$c"
                        val isOccupied = cellKey in page.cells
                        val isHovered = if (draggingKey != null) {
                            val centerX = dragOrigin.x + dragDelta.x + cellWPx / 2f
                            val centerY = dragOrigin.y + dragDelta.y + cellHPx / 2f
                            val targetC = (centerX / (cellWPx + colGapPx)).toInt().coerceIn(0, AuraGridMetrics.GRID_COLS - 1)
                            val targetR = (centerY / (cellHPx + rowGapPx)).toInt().coerceIn(0, AuraGridMetrics.GRID_ROWS - 1)
                            targetR == r && targetC == c
                        } else false

                        Box(
                            modifier = Modifier
                                .width(grid.cellWidth)
                                .height(grid.cellHeight)
                                .clip(RoundedCornerShape((cornerRadius * 0.65f).coerceAtLeast(8.dp)))
                                .background(
                                    when {
                                        isHovered -> MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
                                        !isOccupied && draggingKey != null -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f)
                                        else -> androidx.compose.ui.graphics.Color.Transparent
                                    }
                                )
                                .then(
                                    if (!isOccupied) {
                                        Modifier.auraInteractive(
                                            pressedScale = 0.94f,
                                            onLongClick = onLongPressEmpty,
                                            onClick = { pickerTarget = r to c }
                                        )
                                    } else Modifier
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (!isOccupied) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(
                                            MaterialTheme.colorScheme.onSurface.copy(
                                                alpha = if (draggingKey != null) 0.28f else 0.12f
                                            )
                                        )
                                )
                            }
                        }
                    }
                }
            }
        }

        // Placed app shortcuts overlay
        page.cells.forEach { (cellKey, pkg) ->
            val parts = cellKey.split(",")
            val r = parts.getOrNull(0)?.toIntOrNull() ?: return@forEach
            val c = parts.getOrNull(1)?.toIntOrNull() ?: return@forEach
            val app = appsByPackage[pkg] ?: return@forEach

            key(cellKey) {
                val isDragging = draggingKey == cellKey
                val targetX = (c * (cellWPx + colGapPx)).roundToInt()
                val targetY = (r * (cellHPx + rowGapPx)).roundToInt()
                val animOffset by animateIntOffsetAsState(
                    targetValue = if (isDragging) {
                        IntOffset(
                            (dragOrigin.x + dragDelta.x).roundToInt(),
                            (dragOrigin.y + dragDelta.y).roundToInt()
                        )
                    } else {
                        IntOffset(targetX, targetY)
                    },
                    animationSpec = AuraMotion.snappySpec(),
                    label = "custom_cell_$cellKey"
                )

                Box(
                    modifier = Modifier
                        .offset { animOffset }
                        .width(grid.cellWidth)
                        .height(grid.cellHeight)
                        .zIndex(if (isDragging) 20f else 1f)
                        .graphicsLayer {
                            val s = if (isDragging) 1.1f else 1f
                            scaleX = s
                            scaleY = s
                        }
                        .pointerInput(cellKey, lockHomeLayout) {
                            var awaitingMenuOnRelease = false
                            detectDragGesturesAfterLongPress(
                                onDragStart = {
                                    AuraMotion.performDetent(context, DetentType.HEAVY_CLICK)
                                    view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                                    dragOrigin = Offset(targetX.toFloat(), targetY.toFloat())
                                    dragDelta = Offset.Zero
                                    awaitingMenuOnRelease = true
                                },
                                onDrag = { change, amount ->
                                    change.consume()
                                    if (lockHomeLayout) return@detectDragGesturesAfterLongPress
                                    dragDelta += amount
                                    if (draggingKey == null && dragDelta.getDistance() > dragSlopPx) {
                                        awaitingMenuOnRelease = false
                                        menuTargetKey = null
                                        draggingKey = cellKey
                                    }
                                },
                                onDragEnd = {
                                    val wasDragging = draggingKey == cellKey
                                    if (wasDragging) {
                                        val centerX = dragOrigin.x + dragDelta.x + cellWPx / 2f
                                        val centerY = dragOrigin.y + dragDelta.y + cellHPx / 2f
                                        val destC = (centerX / (cellWPx + colGapPx)).toInt().coerceIn(0, AuraGridMetrics.GRID_COLS - 1)
                                        val destR = (centerY / (cellHPx + rowGapPx)).toInt().coerceIn(0, AuraGridMetrics.GRID_ROWS - 1)
                                        val destKey = "$destR,$destC"
                                        if (destKey != cellKey) {
                                            AuraMotion.performDetent(context, DetentType.TICK)
                                            onMoveCell(cellKey, destKey)
                                        }
                                    } else if (awaitingMenuOnRelease) {
                                        menuTargetKey = cellKey
                                    }
                                    awaitingMenuOnRelease = false
                                    draggingKey = null
                                    dragDelta = Offset.Zero
                                },
                                onDragCancel = {
                                    val wasDragging = draggingKey == cellKey
                                    if (!wasDragging && awaitingMenuOnRelease) {
                                        menuTargetKey = cellKey
                                    }
                                    awaitingMenuOnRelease = false
                                    draggingKey = null
                                    dragDelta = Offset.Zero
                                }
                            )
                        }
                        .clickable { onLaunchApp(pkg, null, null) },
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        AppCircleIcon(
                            packageName = app.packageName,
                            label = app.label,
                            bitmap = app.iconBitmap,
                            packBitmap = app.packIconBitmap,
                            useMinimalOPack = useMinimalOPack,
                            fallbackColor = app.fallbackPastel,
                            size = if (showIconLabels) (grid.iconDiameter - 14.dp).coerceAtLeast(36.dp) else grid.iconDiameter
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

    // Long-press + release action dialog for placed shortcut
    val activeMenuKey = menuTargetKey
    val activeMenuPkg = activeMenuKey?.let { page.cells[it] }
    val activeMenuApp = activeMenuPkg?.let { appsByPackage[it] }
    if (activeMenuKey != null && activeMenuApp != null) {
        val parts = activeMenuKey.split(",")
        val mr = parts.getOrNull(0)?.toIntOrNull()
        val mc = parts.getOrNull(1)?.toIntOrNull()
        AlertDialog(
            onDismissRequest = { menuTargetKey = null },
            title = { Text(activeMenuApp.label) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(AuraSpacing.xs)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                menuTargetKey = null
                                onAppInfo(activeMenuApp.packageName)
                            }
                            .padding(vertical = AuraSpacing.xs, horizontal = AuraSpacing.xs),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(AuraSpacing.sm)
                    ) {
                        Icon(Icons.Rounded.Info, contentDescription = null, modifier = Modifier.size(20.dp))
                        Text("App Info", style = MaterialTheme.typography.bodyMedium)
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                menuTargetKey = null
                                if (mr != null && mc != null) onSetCell(mr, mc, null)
                            }
                            .padding(vertical = AuraSpacing.xs, horizontal = AuraSpacing.xs),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(AuraSpacing.sm)
                    ) {
                        Icon(
                            Icons.Rounded.DeleteOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            "Remove from page",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { menuTargetKey = null }) { Text("Close") }
            }
        )
    }

    // Tap empty cell -> searchable app picker bottom sheet
    val targetCell = pickerTarget
    if (targetCell != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val filteredApps = remember(allApps, searchQuery) {
            val q = searchQuery.trim().lowercase()
            val sorted = allApps.sortedBy { it.label.lowercase() }
            if (q.isEmpty()) sorted else sorted.filter { it.label.lowercase().contains(q) }
        }
        ModalBottomSheet(
            onDismissRequest = {
                pickerTarget = null
                searchQuery = ""
            },
            sheetState = sheetState,
            contentWindowInsets = { androidx.compose.foundation.layout.WindowInsets(0) },
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            contentColor = MaterialTheme.colorScheme.onSurface,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        ) {
            HideDialogStatusBar()
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = AuraSpacing.md)
                    .padding(bottom = AuraSpacing.lg),
                verticalArrangement = Arrangement.spacedBy(AuraSpacing.sm)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(AuraSpacing.xs)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Add app to ${page.title}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search apps") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth()
                )
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(360.dp),
                    verticalArrangement = Arrangement.spacedBy(AuraSpacing.xxs)
                ) {
                    items(filteredApps, key = { it.packageName }) { app ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    onSetCell(targetCell.first, targetCell.second, app.packageName)
                                    pickerTarget = null
                                    searchQuery = ""
                                }
                                .padding(horizontal = AuraSpacing.xs, vertical = AuraSpacing.xs),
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
                                size = 40.dp
                            )
                            Text(
                                text = app.label,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}
