package com.example.game

/**
 * Exact 15x15 Ludo board coordinate system matching the user's reference screenshot:
 *   BLUE   -> top-left     (rows 0..5, cols 0..5)   startOffset 13 -> (6,1)
 *   RED    -> top-right    (rows 0..5, cols 9..14)  startOffset 26 -> (1,8)
 *   GREEN  -> bottom-right (rows 9..14, cols 9..14) startOffset 39 -> (8,13)
 *   YELLOW -> bottom-left  (rows 9..14, cols 0..5)  startOffset 0  -> (13,6)
 * Center home triangles occupy rows 6..8, cols 6..8.
 */
object LudoBoardGeometry {
    const val GRID_SIZE = 15
    const val TRACK_LENGTH = 52
    const val HOME_STRETCH_START = 51
    const val HOME_PROGRESS = 56

    // Clockwise 52-cell outer loop starting at YELLOW's entry tile (13, 6).
    val TRACK_COORDS: List<GridCell> = listOf(
        // 0..4: YELLOW arm going UP (0 = YELLOW start at 13,6)
        GridCell(13, 6), GridCell(12, 6), GridCell(11, 6), GridCell(10, 6), GridCell(9, 6),
        // 5..10: bottom of BLUE arm going LEFT (8 = star at 8,2)
        GridCell(8, 5), GridCell(8, 4), GridCell(8, 3), GridCell(8, 2), GridCell(8, 1), GridCell(8, 0),
        // 11: left edge center
        GridCell(7, 0),
        // 12..17: top of BLUE arm going RIGHT (13 = BLUE start at 6,1)
        GridCell(6, 0), GridCell(6, 1), GridCell(6, 2), GridCell(6, 3), GridCell(6, 4), GridCell(6, 5),
        // 18..23: left of RED arm going UP (21 = star at 2,6)
        GridCell(5, 6), GridCell(4, 6), GridCell(3, 6), GridCell(2, 6), GridCell(1, 6), GridCell(0, 6),
        // 24: top edge center
        GridCell(0, 7),
        // 25..30: right of RED arm going DOWN (26 = RED start at 1,8)
        GridCell(0, 8), GridCell(1, 8), GridCell(2, 8), GridCell(3, 8), GridCell(4, 8), GridCell(5, 8),
        // 31..36: top of GREEN arm going RIGHT (34 = star at 6,12)
        GridCell(6, 9), GridCell(6, 10), GridCell(6, 11), GridCell(6, 12), GridCell(6, 13), GridCell(6, 14),
        // 37: right edge center
        GridCell(7, 14),
        // 38..43: bottom of GREEN arm going LEFT (39 = GREEN start at 8,13)
        GridCell(8, 14), GridCell(8, 13), GridCell(8, 12), GridCell(8, 11), GridCell(8, 10), GridCell(8, 9),
        // 44..49: right of YELLOW arm going DOWN (47 = star at 12,8)
        GridCell(9, 8), GridCell(10, 8), GridCell(11, 8), GridCell(12, 8), GridCell(13, 8), GridCell(14, 8),
        // 50: bottom edge center
        GridCell(14, 7),
        // 51: bottom-left before YELLOW entry
        GridCell(14, 6)
    )

    // 8 traditional safe tiles: 4 start squares + 4 star squares
    val SAFE_TRACK_INDICES: Set<Int> = setOf(0, 8, 13, 21, 26, 34, 39, 47)
    val STAR_INDICES: Set<Int> = setOf(8, 21, 34, 47)
    val START_INDICES: Map<PlayerColor, Int> = mapOf(
        PlayerColor.YELLOW to 0,
        PlayerColor.BLUE to 13,
        PlayerColor.RED to 26,
        PlayerColor.GREEN to 39
    )

    private val HOME_STRETCH: Map<PlayerColor, List<GridCell>> = mapOf(
        PlayerColor.YELLOW to listOf(GridCell(13, 7), GridCell(12, 7), GridCell(11, 7), GridCell(10, 7), GridCell(9, 7)),
        PlayerColor.BLUE to listOf(GridCell(7, 1), GridCell(7, 2), GridCell(7, 3), GridCell(7, 4), GridCell(7, 5)),
        PlayerColor.RED to listOf(GridCell(1, 7), GridCell(2, 7), GridCell(3, 7), GridCell(4, 7), GridCell(5, 7)),
        PlayerColor.GREEN to listOf(GridCell(7, 13), GridCell(7, 12), GridCell(7, 11), GridCell(7, 10), GridCell(7, 9))
    )

    // Token yard resting spots inside each white inner square (normalized 0f..15f)
    fun yardSlotCenter(color: PlayerColor, tokenIndex: Int): Pair<Float, Float> {
        val (baseRow, baseCol) = when (color) {
            PlayerColor.BLUE -> 0f to 0f
            PlayerColor.RED -> 0f to 9f
            PlayerColor.GREEN -> 9f to 9f
            PlayerColor.YELLOW -> 9f to 0f
        }
        val slotOffsets = listOf(
            2.15f to 2.10f,
            2.15f to 3.90f,
            3.85f to 2.10f,
            3.85f to 3.90f
        )
        val (dr, dc) = slotOffsets[tokenIndex.coerceIn(0, 3)]
        return (baseCol + dc) to (baseRow + dr)
    }

    fun homeFinishCenter(color: PlayerColor, tokenIndex: Int): Pair<Float, Float> {
        val offset = (tokenIndex - 1.5f) * 0.24f
        return when (color) {
            PlayerColor.YELLOW -> (7.5f + offset) to 8.38f
            PlayerColor.BLUE -> 6.62f to (7.5f + offset)
            PlayerColor.RED -> (7.5f + offset) to 6.62f
            PlayerColor.GREEN -> 8.38f to (7.5f + offset)
        }
    }

    fun absoluteTrackIndex(color: PlayerColor, progress: Int): Int? {
        if (progress !in 0..50) return null
        return (color.startOffset + progress) % TRACK_LENGTH
    }

    fun isSafeProgress(color: PlayerColor, progress: Int): Boolean {
        if (progress < 0 || progress >= HOME_STRETCH_START) return true
        val abs = absoluteTrackIndex(color, progress) ?: return true
        return abs in SAFE_TRACK_INDICES
    }

    fun tokenCenter(color: PlayerColor, tokenIndex: Int, progress: Int): Pair<Float, Float> {
        return when {
            progress < 0 -> yardSlotCenter(color, tokenIndex)
            progress in 0..50 -> {
                val cell = TRACK_COORDS[(color.startOffset + progress) % TRACK_LENGTH]
                (cell.col + 0.5f) to (cell.row + 0.5f)
            }
            progress in HOME_STRETCH_START until HOME_PROGRESS -> {
                val stretch = HOME_STRETCH[color]!!
                val cell = stretch[(progress - HOME_STRETCH_START).coerceIn(0, 4)]
                (cell.col + 0.5f) to (cell.row + 0.5f)
            }
            else -> homeFinishCenter(color, tokenIndex)
        }
    }

    fun homeStretchCells(color: PlayerColor): List<GridCell> = HOME_STRETCH[color].orEmpty()
}
