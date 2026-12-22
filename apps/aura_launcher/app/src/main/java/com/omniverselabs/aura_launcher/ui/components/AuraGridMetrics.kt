package com.omniverselabs.aura_launcher.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Shared 9×5 grid metrics computed once per screen below the status bar so every
 * launcher page (Home, Smart Home, Calendar, Media, Health & Activity, and custom
 * empty 9×5 pages) shares identical row heights, column widths, and gaps.
 */
@Immutable
data class AuraGridMetrics(
    val rows: Int = GRID_ROWS,
    val cols: Int = GRID_COLS,
    val cellWidth: Dp,
    val cellHeight: Dp,
    val colGap: Dp = COL_GAP,
    val rowGap: Dp = ROW_GAP,
    val iconDiameter: Dp,
    val edgeInset: Dp
) {
    /** Exact height occupied by [rowCount] consecutive rows plus inner row gaps. */
    fun spanHeight(rowCount: Int): Dp {
        if (rowCount <= 0) return 0.dp
        return cellHeight * rowCount + rowGap * (rowCount - 1)
    }

    /** Exact width occupied by [colCount] consecutive columns plus inner column gaps. */
    fun spanWidth(colCount: Int): Dp {
        if (colCount <= 0) return 0.dp
        return cellWidth * colCount + colGap * (colCount - 1)
    }

    companion object {
        const val GRID_ROWS = 9
        const val GRID_COLS = 5
        val COL_GAP: Dp = 8.dp
        val ROW_GAP: Dp = 12.dp
        val HORIZONTAL_PADDING: Dp = 16.dp
        val TOP_BAR_OFFSET: Dp = 52.dp
        val BOTTOM_PADDING: Dp = 16.dp

        val Default = AuraGridMetrics(
            cellWidth = 65.2.dp,
            cellHeight = 65.2.dp,
            colGap = COL_GAP,
            rowGap = ROW_GAP,
            iconDiameter = 65.2.dp,
            edgeInset = 0.dp
        )
    }
}

val LocalAuraGridMetrics = compositionLocalOf { AuraGridMetrics.Default }

/**
 * Computes a dynamic 9×5 grid that fills [availableWidth] × [availableHeight] evenly.
 */
@Composable
fun rememberAuraGridMetrics(
    availableWidth: Dp,
    availableHeight: Dp,
    rows: Int = AuraGridMetrics.GRID_ROWS,
    cols: Int = AuraGridMetrics.GRID_COLS,
    colGap: Dp = AuraGridMetrics.COL_GAP,
    rowGap: Dp = AuraGridMetrics.ROW_GAP
): AuraGridMetrics = remember(availableWidth, availableHeight, rows, cols, colGap, rowGap) {
    val safeW = availableWidth.coerceAtLeast(160.dp)
    val safeH = availableHeight.coerceAtLeast(360.dp)
    val cellW = (safeW - colGap * (cols - 1)) / cols.toFloat()
    val cellH = (safeH - rowGap * (rows - 1)) / rows.toFloat()
    val iconD = minOf(cellW, cellH).coerceAtLeast(36.dp)
    val inset = ((cellW - iconD) / 2f).coerceAtLeast(0.dp)
    AuraGridMetrics(
        rows = rows,
        cols = cols,
        cellWidth = cellW,
        cellHeight = cellH,
        colGap = colGap,
        rowGap = rowGap,
        iconDiameter = iconD,
        edgeInset = inset
    )
}

/** Placement of a single item on the 5-column Home page grid area (6 rows tall). */
data class HomeGridPlacement(
    val id: String,
    val col: Int,
    val row: Int,
    val colSpan: Int,
    val rowSpan: Int
)

const val HOME_GRID_ROWS = 9
const val HOME_GRID_COLS = 5

fun homeItemDimensions(id: String): Pair<Int, Int> = when (id) {
    "widget:clock" -> 5 to 3
    "widget:media" -> 3 to 2
    "widget:duolingo" -> 2 to 2
    "pill:battery", "pill:google_gemini" -> 2 to 1
    "toggle:sound" -> 1 to 2
    else -> 1 to 1
}

/**
 * Resolves placements on the Home grid while honoring explicit pinned positions
 * ([positions]: `itemId -> "row,col"`). Items without an explicit position are packed
 * into the first free slot that fits without moving any already-pinned item.
 *
 * When [positions] is empty, default items pack into the bottom 5 rows of the 6-row grid
 * (shifted down by 1 row so row 0 right under the clock is free).
 */
fun resolveHomeGridPlacements(
    order: List<String>,
    positions: Map<String, String> = emptyMap(),
    totalRows: Int = HOME_GRID_ROWS,
    cols: Int = HOME_GRID_COLS
): List<HomeGridPlacement> {
    val grid = Array(totalRows) { BooleanArray(cols) }
    val placements = mutableListOf<HomeGridPlacement>()
    val unpinned = mutableListOf<String>()

    fun canFit(r: Int, c: Int, cw: Int, ch: Int): Boolean {
        if (r < 0 || c < 0 || r + ch > totalRows || c + cw > cols) return false
        for (dr in 0 until ch) {
            for (dc in 0 until cw) {
                if (grid[r + dr][c + dc]) return false
            }
        }
        return true
    }

    fun occupy(r: Int, c: Int, cw: Int, ch: Int) {
        for (dr in 0 until ch) {
            for (dc in 0 until cw) {
                grid[r + dr][c + dc] = true
            }
        }
    }

    // Normalize order so widget:clock is present on the unified 9x5 grid
    val normalizedOrder = if (totalRows == HOME_GRID_ROWS && "widget:clock" !in order) {
        listOf("widget:clock") + order
    } else {
        order
    }

    // Legacy 6-row migration: if saved positions don't include widget:clock, reserve rows 0..2
    // for the clock and shift existing pinned items down by +3 rows when they fit.
    val effectivePositions = if (
        totalRows == HOME_GRID_ROWS &&
        positions.isNotEmpty() &&
        "widget:clock" !in positions
    ) {
        val hasHighRow = positions.values.any { raw ->
            (raw.split(",").getOrNull(0)?.toIntOrNull() ?: 0) >= 6
        }
        if (hasHighRow) {
            positions
        } else {
            val shifted = mutableMapOf("widget:clock" to "0,0")
            positions.forEach { (id, raw) ->
                val parts = raw.split(",")
                val pr = parts.getOrNull(0)?.toIntOrNull()
                val pc = parts.getOrNull(1)?.toIntOrNull()
                val (_, ch) = homeItemDimensions(id)
                if (pr != null && pc != null) {
                    shifted[id] = "${(pr + 3).coerceIn(0, totalRows - ch)},$pc"
                }
            }
            shifted
        }
    } else {
        positions
    }

    // First pass: place explicitly pinned items so nothing moves them
    for (id in normalizedOrder) {
        val raw = effectivePositions[id]
        if (raw != null) {
            val parts = raw.split(",")
            val pr = parts.getOrNull(0)?.toIntOrNull()
            val pc = parts.getOrNull(1)?.toIntOrNull()
            val (cw, ch) = homeItemDimensions(id)
            if (pr != null && pc != null && canFit(pr, pc, cw, ch)) {
                occupy(pr, pc, cw, ch)
                placements.add(HomeGridPlacement(id, pc, pr, cw, ch))
                continue
            }
        }
        unpinned.add(id)
    }

    // Keep widget:clock pinned at top (rows 0..2) in default layout
    if ("widget:clock" in unpinned) {
        val (cw, ch) = homeItemDimensions("widget:clock")
        if (canFit(0, 0, cw, ch)) {
            occupy(0, 0, cw, ch)
            placements.add(HomeGridPlacement("widget:clock", 0, 0, cw, ch))
            unpinned.remove("widget:clock")
        }
    }

    // Second pass: pack remaining unpinned items without overlapping pinned ones.
    // When default layout is used (no saved positions), anchor app/widget rows to the bottom.
    val packStartRow = if (effectivePositions.isEmpty()) {
        val neededHeight = packNeededRows(unpinned, cols)
        (totalRows - neededHeight).coerceAtLeast(0)
    } else 0

    for (id in unpinned) {
        val (cw, ch) = homeItemDimensions(id)
        var placed = false
        for (r in packStartRow until totalRows - ch + 1) {
            for (c in 0..cols - cw) {
                if (canFit(r, c, cw, ch)) {
                    occupy(r, c, cw, ch)
                    placements.add(HomeGridPlacement(id, c, r, cw, ch))
                    placed = true
                    break
                }
            }
            if (placed) break
        }
        if (!placed && packStartRow > 0) {
            for (r in 0 until packStartRow) {
                for (c in 0..cols - cw) {
                    if (canFit(r, c, cw, ch)) {
                        occupy(r, c, cw, ch)
                        placements.add(HomeGridPlacement(id, c, r, cw, ch))
                        placed = true
                        break
                    }
                }
                if (placed) break
            }
        }
    }
    return placements
}

private fun packNeededRows(order: List<String>, cols: Int): Int {
    val maxR = 12
    val grid = Array(maxR) { BooleanArray(cols) }
    var highest = 0
    for (id in order) {
        val (cw, ch) = homeItemDimensions(id)
        var placed = false
        for (r in 0 until maxR - ch + 1) {
            for (c in 0..cols - cw) {
                var fits = true
                for (dr in 0 until ch) {
                    for (dc in 0 until cw) {
                        if (grid[r + dr][c + dc]) { fits = false; break }
                    }
                    if (!fits) break
                }
                if (fits) {
                    for (dr in 0 until ch) {
                        for (dc in 0 until cw) grid[r + dr][c + dc] = true
                    }
                    if (r + ch > highest) highest = r + ch
                    placed = true
                    break
                }
            }
            if (placed) break
        }
    }
    return highest
}

/** Finds the first unoccupied 1×1 cell (row, col) on the Home grid without disturbing existing items. */
fun findFirstEmptyHomeSlot(
    order: List<String>,
    positions: Map<String, String>,
    totalRows: Int = HOME_GRID_ROWS,
    cols: Int = HOME_GRID_COLS
): Pair<Int, Int>? {
    val placed = resolveHomeGridPlacements(order, positions, totalRows, cols)
    val occupied = Array(totalRows) { BooleanArray(cols) }
    for (p in placed) {
        for (dr in 0 until p.rowSpan) {
            for (dc in 0 until p.colSpan) {
                val rr = p.row + dr
                val cc = p.col + dc
                if (rr in 0 until totalRows && cc in 0 until cols) occupied[rr][cc] = true
            }
        }
    }
    for (r in 0 until totalRows) {
        for (c in 0 until cols) {
            if (!occupied[r][c]) return r to c
        }
    }
    return null
}

fun freezeHomeGridPositions(
    order: List<String>,
    positions: Map<String, String>
): Map<String, String> {
    val resolved = resolveHomeGridPlacements(order, positions)
    return resolved.associate { it.id to "${it.row},${it.col}" }
}
