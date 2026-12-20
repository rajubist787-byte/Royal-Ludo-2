package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.game.LudoBoardGeometry
import com.example.game.LudoGameState
import com.example.game.PlayerColor
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * Exact screenshot-faithful 15x15 Ludo King board:
 *  - Blue (top-left), Red (top-right), Green (bottom-right), Yellow (bottom-left)
 *  - Crisp pure white square track tiles with thin gray borders
 *  - Outlined white 5-point safe star tiles
 *  - Thin directional arrows entering each home path
 *  - Clean 4-colour solid center home triangles
 *  - Crisp dark-outlined white map-pin teardrop gotti with solid colored head circle
 */
@Composable
fun LudoBoardCanvas(
    state: LudoGameState,
    validTokenIndices: List<Int>,
    canAct: Boolean,
    onTokenTapped: (seatIndex: Int, tokenIndex: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "token_glow")
    val glowPulse by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(580, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow_pulse"
    )

    // Smoothly glide every gotti from square to square instead of snapping
    val animatedCoords = Array(16) { flatIdx ->
        val seatIdx = flatIdx / 4
        val tokIdx = flatIdx % 4
        val pc = PlayerColor.fromSeat(seatIdx)
        val prog = state.tokenProgress(seatIdx, tokIdx)
        val (targetX, targetY) = LudoBoardGeometry.tokenCenter(pc, tokIdx, prog)
        val animX by animateFloatAsState(
            targetValue = targetX,
            animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
            label = "tok_x_$flatIdx"
        )
        val animY by animateFloatAsState(
            targetValue = targetY,
            animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
            label = "tok_y_$flatIdx"
        )
        animX to animY
    }

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .shadow(14.dp, RoundedCornerShape(8.dp))
            .clip(RoundedCornerShape(8.dp))
            .background(Color.White)
            .border(3.dp, Color.White, RoundedCornerShape(8.dp))
            .padding(2.dp)
            .testTag("ludo_board_canvas")
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(state, validTokenIndices, canAct) {
                    detectTapGestures { tapOffset ->
                        if (!canAct || !state.diceRolled || validTokenIndices.isEmpty()) return@detectTapGestures
                        val cellSize = size.width.toFloat() / LudoBoardGeometry.GRID_SIZE
                        val activeSeat = state.turnIndex
                        val color = PlayerColor.fromSeat(activeSeat)

                        val hit = validTokenIndices
                            .map { tokenIdx ->
                                val progress = state.tokenProgress(activeSeat, tokenIdx)
                                val (nx, ny) = LudoBoardGeometry.tokenCenter(color, tokenIdx, progress)
                                val dist = hypot(tapOffset.x - nx * cellSize, tapOffset.y - (ny - 0.25f) * cellSize)
                                tokenIdx to dist
                            }
                            .minByOrNull { it.second }

                        if (hit != null && hit.second <= cellSize * 1.45f) {
                            onTokenTapped(activeSeat, hit.first)
                        }
                    }
                }
        ) {
            val cell = size.width / LudoBoardGeometry.GRID_SIZE
            val borderStroke = (cell * 0.055f).coerceAtLeast(2.2f)
            val boldStroke = (cell * 0.072f).coerceAtLeast(2.8f)
            val gridLine = Color(0xFF283447)
            val innerBevel = Color(0xFFE8EEF5)

            // Crisp pure white base
            drawRect(color = Color.White, size = size)

            // Four colored corner yards with bold crisp borders
            drawScreenshotYard(0, 0, PlayerColor.BLUE, cell, gridLine, borderStroke, state.turnIndex == PlayerColor.BLUE.seatIndex && state.seats[1].isActive, glowPulse)
            drawScreenshotYard(0, 9, PlayerColor.RED, cell, gridLine, borderStroke, state.turnIndex == PlayerColor.RED.seatIndex && state.seats[2].isActive, glowPulse)
            drawScreenshotYard(9, 9, PlayerColor.GREEN, cell, gridLine, borderStroke, state.turnIndex == PlayerColor.GREEN.seatIndex && state.seats[3].isActive, glowPulse)
            drawScreenshotYard(9, 0, PlayerColor.YELLOW, cell, gridLine, borderStroke, state.turnIndex == PlayerColor.YELLOW.seatIndex && state.seats[0].isActive, glowPulse)

            // 52 outer track tiles with crisp, high-contrast square borders
            LudoBoardGeometry.TRACK_COORDS.forEachIndexed { idx, grid ->
                val startColor = LudoBoardGeometry.START_INDICES.entries.firstOrNull { it.value == idx }?.key
                val isStar = idx in LudoBoardGeometry.STAR_INDICES
                val tileFill = when {
                    startColor != null -> startColor.color
                    isStar -> Color(0xFFFFF6D6)
                    idx % 2 == 0 -> Color(0xFFFFFFFF)
                    else -> Color(0xFFF1F5FA)
                }
                val topLeft = Offset(grid.col * cell, grid.row * cell)
                drawRect(color = tileFill, topLeft = topLeft, size = Size(cell, cell))
                if (startColor == null && !isStar) {
                    // Subtle inner frame so every walking box reads clearly like a real wooden board
                    drawRect(
                        color = innerBevel,
                        topLeft = Offset(topLeft.x + borderStroke * 0.8f, topLeft.y + borderStroke * 0.8f),
                        size = Size(cell - borderStroke * 1.6f, cell - borderStroke * 1.6f),
                        style = Stroke(width = (cell * 0.03f).coerceAtLeast(1.2f))
                    )
                } else if (startColor != null) {
                    // Crisp inner white rim inside colored start square
                    drawRect(
                        color = Color.White.copy(alpha = 0.55f),
                        topLeft = Offset(topLeft.x + borderStroke * 1.1f, topLeft.y + borderStroke * 1.1f),
                        size = Size(cell - borderStroke * 2.2f, cell - borderStroke * 2.2f),
                        style = Stroke(width = (cell * 0.035f).coerceAtLeast(1.4f))
                    )
                }
                drawRect(
                    color = gridLine,
                    topLeft = topLeft,
                    size = Size(cell, cell),
                    style = Stroke(width = borderStroke)
                )

                if (isStar) {
                    drawOutlinedStar(
                        center = Offset(topLeft.x + cell * 0.5f, topLeft.y + cell * 0.5f),
                        outerR = cell * 0.39f,
                        innerR = cell * 0.17f,
                        fillColor = Color(0xFFFFFBEB),
                        strokeColor = Color(0xFFB45309),
                        strokeWidth = (cell * 0.052f).coerceAtLeast(2.2f)
                    )
                }
            }

            // Bold crisp directional entry arrows entering each home lane
            drawThinArrow(row = 7, col = 0, angleDeg = 0f, color = PlayerColor.BLUE.darkColor, cell = cell)
            drawThinArrow(row = 0, col = 7, angleDeg = 90f, color = PlayerColor.RED.darkColor, cell = cell)
            drawThinArrow(row = 7, col = 14, angleDeg = 180f, color = PlayerColor.GREEN.darkColor, cell = cell)
            drawThinArrow(row = 14, col = 7, angleDeg = -90f, color = PlayerColor.YELLOW.darkColor, cell = cell)

            // 4 colored home stretches with crisp dark borders + inner white rim
            PlayerColor.entries.forEach { pc ->
                LudoBoardGeometry.homeStretchCells(pc).forEach { grid ->
                    val topLeft = Offset(grid.col * cell, grid.row * cell)
                    drawRect(color = pc.color, topLeft = topLeft, size = Size(cell, cell))
                    drawRect(
                        color = Color.White.copy(alpha = 0.40f),
                        topLeft = Offset(topLeft.x + borderStroke * 0.9f, topLeft.y + borderStroke * 0.9f),
                        size = Size(cell - borderStroke * 1.8f, cell - borderStroke * 1.8f),
                        style = Stroke(width = (cell * 0.03f).coerceAtLeast(1.2f))
                    )
                    drawRect(
                        color = gridLine,
                        topLeft = topLeft,
                        size = Size(cell, cell),
                        style = Stroke(width = borderStroke)
                    )
                }
            }

            // Clean 4-colour solid center triangles with bold crisp divider lines
            drawCenterHomeTriangles(cell, gridLine, boldStroke)

            // Highlight destination cells where movable gottis will land
            if (canAct && state.diceRolled && state.diceValue in 1..6 && validTokenIndices.isNotEmpty()) {
                val activeColor = PlayerColor.fromSeat(state.turnIndex)
                validTokenIndices.forEach { tokIdx ->
                    val fromProg = state.tokenProgress(state.turnIndex, tokIdx)
                    val targetProg = if (fromProg < 0) 0 else fromProg + state.diceValue
                    if (targetProg in 0..55) {
                        val (tx, ty) = LudoBoardGeometry.tokenCenter(activeColor, tokIdx, targetProg)
                        val left = (tx - 0.5f) * cell
                        val top = (ty - 0.5f) * cell
                        drawRect(
                            color = Color(0xFFFFE56B).copy(alpha = 0.28f + 0.28f * glowPulse),
                            topLeft = Offset(left + borderStroke * 0.5f, top + borderStroke * 0.5f),
                            size = Size(cell - borderStroke, cell - borderStroke)
                        )
                        drawRect(
                            color = Color(0xFFFFB703).copy(alpha = 0.85f),
                            topLeft = Offset(left + borderStroke * 0.6f, top + borderStroke * 0.6f),
                            size = Size(cell - borderStroke * 1.2f, cell - borderStroke * 1.2f),
                            style = Stroke(width = (cell * 0.085f).coerceAtLeast(3.0f))
                        )
                    } else if (targetProg == 56) {
                        val (tx, ty) = LudoBoardGeometry.tokenCenter(activeColor, tokIdx, targetProg)
                        drawCircle(
                            color = Color(0xFFFFE56B).copy(alpha = 0.55f + 0.35f * glowPulse),
                            radius = cell * 0.44f,
                            center = Offset(tx * cell, ty * cell)
                        )
                    }
                }
            }

            // Bold outer frame around full 15x15 playing field
            drawRect(color = gridLine, topLeft = Offset.Zero, size = size, style = Stroke(width = boldStroke))

            // Collect tokens grouped by cell so stacked gotti fan out neatly
            data class PinItem(
                val seatIdx: Int,
                val tokIdx: Int,
                val x: Float,
                val y: Float,
                val scale: Float,
                val valid: Boolean
            )

            val grouped = mutableMapOf<Pair<Int, Int>, MutableList<Pair<Int, Int>>>()
            state.activeSeats.forEach { seatIdx ->
                val pc = PlayerColor.fromSeat(seatIdx)
                for (tok in 0..3) {
                    val prog = state.tokenProgress(seatIdx, tok)
                    val (nx, ny) = LudoBoardGeometry.tokenCenter(pc, tok, prog)
                    val key = (nx * 10).toInt() to (ny * 10).toInt()
                    grouped.getOrPut(key) { mutableListOf() }.add(seatIdx to tok)
                }
            }

            val queue = mutableListOf<PinItem>()
            grouped.values.forEach { stack ->
                stack.forEachIndexed { i, (seatIdx, tokIdx) ->
                    val (nx, ny) = animatedCoords[seatIdx * 4 + tokIdx]
                    val spread = if (stack.size > 1) cell * 0.19f else 0f
                    val angle = (2.0 * PI * i) / stack.size.coerceAtLeast(1)
                    val cx = nx * cell + (cos(angle) * spread).toFloat()
                    val cy = ny * cell + (sin(angle) * spread).toFloat()
                    val valid = canAct && state.diceRolled && seatIdx == state.turnIndex && tokIdx in validTokenIndices
                    queue.add(PinItem(seatIdx, tokIdx, cx, cy, if (stack.size > 1) 0.78f else 1f, valid))
                }
            }

            // Sort back-to-front by Y coordinate so pins overlap naturally
            queue.sortedWith(compareBy<PinItem> { it.y }.thenBy { if (it.valid) 1 else 0 })
                .forEach { item ->
                    drawMapPinGotti(
                        point = Offset(item.x, item.y),
                        cell = cell * item.scale,
                        color = PlayerColor.fromSeat(item.seatIdx),
                        highlighted = item.valid,
                        pulse = glowPulse
                    )
                }
        }
    }
}

private fun DrawScope.drawScreenshotYard(
    startRow: Int,
    startCol: Int,
    pc: PlayerColor,
    cell: Float,
    borderColor: Color,
    borderStroke: Float,
    isActiveTurn: Boolean,
    pulse: Float
) {
    val left = startCol * cell
    val top = startRow * cell
    val yardSize = 6f * cell

    // Solid vibrant Ludo King yard color
    drawRect(color = pc.color, topLeft = Offset(left, top), size = Size(yardSize, yardSize))
    drawRect(color = borderColor, topLeft = Offset(left, top), size = Size(yardSize, yardSize), style = Stroke(width = borderStroke * 1.15f))

    // Subtle pulsing active turn inner highlight
    if (isActiveTurn) {
        drawRect(
            color = Color.White.copy(alpha = 0.40f + 0.45f * pulse),
            topLeft = Offset(left + cell * 0.16f, top + cell * 0.16f),
            size = Size(yardSize - cell * 0.32f, yardSize - cell * 0.32f),
            style = Stroke(width = cell * 0.20f)
        )
    }

    // Crisp pure-white inner square with dark frame
    val pad = cell * 0.96f
    drawRect(
        color = Color.White,
        topLeft = Offset(left + pad, top + pad),
        size = Size(yardSize - pad * 2f, yardSize - pad * 2f)
    )
    drawRect(
        color = borderColor,
        topLeft = Offset(left + pad, top + pad),
        size = Size(yardSize - pad * 2f, yardSize - pad * 2f),
        style = Stroke(width = borderStroke)
    )

    // 4 solid colored circles inside the white square with crisp dark rims
    for (t in 0..3) {
        val (nx, ny) = LudoBoardGeometry.yardSlotCenter(pc, t)
        val center = Offset(nx * cell, ny * cell)
        drawCircle(
            color = pc.color,
            radius = cell * 0.50f,
            center = center
        )
        drawCircle(
            color = borderColor.copy(alpha = 0.8f),
            radius = cell * 0.50f,
            center = center,
            style = Stroke(width = borderStroke * 0.9f)
        )
    }
}

private fun DrawScope.drawThinArrow(row: Int, col: Int, angleDeg: Float, color: Color, cell: Float) {
    val cx = (col + 0.5f) * cell
    val cy = (row + 0.5f) * cell
    val rad = angleDeg * (PI / 180.0)
    val cosA = cos(rad).toFloat()
    val sinA = sin(rad).toFloat()
    fun rot(dx: Float, dy: Float): Offset = Offset(cx + dx * cosA - dy * sinA, cy + dx * sinA + dy * cosA)

    val s = cell * 0.30f
    val stroke = Stroke(width = (cell * 0.11f).coerceAtLeast(2.6f), cap = StrokeCap.Round, join = StrokeJoin.Round)
    drawLine(color = color, start = rot(-s, 0f), end = rot(s, 0f), strokeWidth = stroke.width, cap = StrokeCap.Round)
    val head = Path().apply {
        moveTo(rot(s * 0.25f, -s * 0.68f).x, rot(s * 0.25f, -s * 0.68f).y)
        lineTo(rot(s, 0f).x, rot(s, 0f).y)
        lineTo(rot(s * 0.25f, s * 0.68f).x, rot(s * 0.25f, s * 0.68f).y)
    }
    drawPath(head, color, style = stroke)
}

private fun DrawScope.drawCenterHomeTriangles(cell: Float, borderColor: Color, boldStroke: Float) {
    val left = 6f * cell
    val top = 6f * cell
    val right = 9f * cell
    val bottom = 9f * cell
    val center = Offset(7.5f * cell, 7.5f * cell)

    fun tri(p1: Offset, p2: Offset, color: Color) {
        val path = Path().apply {
            moveTo(p1.x, p1.y)
            lineTo(p2.x, p2.y)
            lineTo(center.x, center.y)
            close()
        }
        drawPath(path, color)
        drawPath(path, borderColor, style = Stroke(width = boldStroke * 0.85f, join = StrokeJoin.Round))
    }

    tri(Offset(left, top), Offset(left, bottom), PlayerColor.BLUE.color)
    tri(Offset(left, top), Offset(right, top), PlayerColor.RED.color)
    tri(Offset(right, top), Offset(right, bottom), PlayerColor.GREEN.color)
    tri(Offset(left, bottom), Offset(right, bottom), PlayerColor.YELLOW.color)
    drawRect(color = borderColor, topLeft = Offset(left, top), size = Size(cell * 3f, cell * 3f), style = Stroke(width = boldStroke))
    drawCircle(color = Color.White, radius = cell * 0.16f, center = center)
    drawCircle(color = borderColor, radius = cell * 0.16f, center = center, style = Stroke(width = boldStroke * 0.7f))
}

/**
 * Exact screenshot map-pin teardrop gotti:
 * - Thin flat colored base halo ring touching the tile point
 * - Crisp white teardrop map-pin body with clean dark charcoal stroke
 * - Solid vibrant colored inner circle inside the circular pin head
 * - Subtle bounce + glowing ring when movable
 */
private fun DrawScope.drawMapPinGotti(
    point: Offset,
    cell: Float,
    color: PlayerColor,
    highlighted: Boolean,
    pulse: Float
) {
    val bounceY = if (highlighted) -pulse * cell * 0.24f else 0f
    val tip = Offset(point.x, point.y + cell * 0.14f + bounceY)

    // Flat pulsing target ring when this gotti can move
    if (highlighted) {
        drawOval(
            color = Color(0xFFFFE56B).copy(alpha = 0.55f + 0.35f * pulse),
            topLeft = Offset(point.x - cell * 0.58f, point.y - cell * 0.22f),
            size = Size(cell * 1.16f, cell * 0.62f)
        )
        drawOval(
            color = Color(0xFF1A2230),
            topLeft = Offset(point.x - cell * 0.52f, point.y - cell * 0.18f),
            size = Size(cell * 1.04f, cell * 0.54f),
            style = Stroke(width = 2.4f)
        )
    }

    // Crisp colored ring base sitting flat on tile (exact match to screenshot yard pins!)
    drawOval(
        color = Color(0xFF1A2230).copy(alpha = 0.22f),
        topLeft = Offset(point.x - cell * 0.44f, point.y - cell * 0.10f),
        size = Size(cell * 0.88f, cell * 0.40f)
    )
    drawOval(
        color = color.darkColor.copy(alpha = 0.85f),
        topLeft = Offset(point.x - cell * 0.40f, point.y - cell * 0.08f),
        size = Size(cell * 0.80f, cell * 0.36f),
        style = Stroke(width = cell * 0.14f)
    )

    // Map-pin teardrop head dimensions
    val headR = cell * 0.45f
    val headCenter = Offset(tip.x, tip.y - cell * 0.72f)

    // Crisp white teardrop silhouette
    val pinPath = Path().apply {
        moveTo(tip.x, tip.y)
        cubicTo(
            tip.x - headR * 0.30f, tip.y - cell * 0.22f,
            headCenter.x - headR, headCenter.y + headR * 0.58f,
            headCenter.x - headR, headCenter.y
        )
        arcTo(
            rect = Rect(
                headCenter.x - headR,
                headCenter.y - headR,
                headCenter.x + headR,
                headCenter.y + headR
            ),
            startAngleDegrees = 180f,
            sweepAngleDegrees = 180f,
            forceMoveTo = false
        )
        cubicTo(
            headCenter.x + headR, headCenter.y + headR * 0.58f,
            tip.x + headR * 0.30f, tip.y - cell * 0.22f,
            tip.x, tip.y
        )
        close()
    }

    // White pin body + dark crisp outline (exact match to screenshot!)
    drawPath(pinPath, Color.White)
    drawPath(
        pinPath,
        Color(0xFF1F2733),
        style = Stroke(width = cell * 0.065f, join = StrokeJoin.Round)
    )

    // Solid vibrant colored inner circle inside pin head with crisp dark rim
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(color.color, color.darkColor.copy(alpha = 0.92f)),
            center = Offset(headCenter.x - headR * 0.20f, headCenter.y - headR * 0.20f),
            radius = headR * 1.1f
        ),
        radius = headR * 0.64f,
        center = headCenter
    )
    drawCircle(
        color = Color(0xFF1F2733).copy(alpha = 0.55f),
        radius = headR * 0.64f,
        center = headCenter,
        style = Stroke(width = cell * 0.032f)
    )

    // Crisp subtle top-left glossy specular dot
    drawCircle(
        color = Color.White.copy(alpha = 0.62f),
        radius = headR * 0.16f,
        center = Offset(headCenter.x - headR * 0.20f, headCenter.y - headR * 0.22f)
    )
}

private fun DrawScope.drawOutlinedStar(
    center: Offset,
    outerR: Float,
    innerR: Float,
    fillColor: Color = Color.White,
    strokeColor: Color,
    strokeWidth: Float = 2.4f
) {
    val path = Path()
    for (i in 0 until 10) {
        val r = if (i % 2 == 0) outerR else innerR
        val angle = -PI / 2.0 + i * (PI / 5.0)
        val x = center.x + (r * cos(angle)).toFloat()
        val y = center.y + (r * sin(angle)).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path, fillColor)
    drawPath(path, strokeColor, style = Stroke(width = strokeWidth, join = StrokeJoin.Round))
}
