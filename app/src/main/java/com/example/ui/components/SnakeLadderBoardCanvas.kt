package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.PlayerColor
import com.example.game.SnakeLadderEngine
import com.example.game.SnakeLadderJump
import com.example.game.SnakeLadderState
import com.example.ui.theme.RoyalGold300
import com.example.ui.theme.RoyalGold400
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

private val SnakePalettes = listOf(
    Color(0xFF16A34A) to Color(0xFF86EFAC), // Emerald
    Color(0xFFDC2626) to Color(0xFFFCA5A5), // Crimson
    Color(0xFF7C3AED) to Color(0xFFC4B5FD), // Royal Violet
    Color(0xFFEA580C) to Color(0xFFFDBA74), // Amber-Orange
    Color(0xFF0284C7) to Color(0xFF7DD3FC), // Ocean Teal
    Color(0xFFBE123C) to Color(0xFFFDA4AF), // Ruby
    Color(0xFF0D9488) to Color(0xFF99F6E4), // Jade
    Color(0xFF9333EA) to Color(0xFFE9D5FF)  // Amethyst
)

private val BoardTileColors = listOf(
    Color(0xFFFFFFFF), // Crisp white
    Color(0xFFFFF3C4), // Soft sunlit cream
    Color(0xFFDDF5E8), // Soft mint
    Color(0xFFDBEAFE), // Soft sky
    Color(0xFFFEE2E2)  // Soft rose
)

/**
 * High-craft 10x10 Snakes & Ladders board:
 *  - Bright colorful checkerboard tiles with bold 1..100 numbers and crown finish on #100
 *  - 3D bamboo/gold ladders with side rails, rungs, and drop shadows
 *  - Smooth sinusoidal curved snakes with scale diamonds, head eyes & forked tongue
 *  - Exact Ludo-King white-outlined map-pin teardrop gotti matching the main Ludo board!
 */
@Composable
fun SnakeLadderBoardCanvas(
    state: SnakeLadderState,
    visualPositions: Map<Int, Int>,
    modifier: Modifier = Modifier
) {
    val textMeasurer = rememberTextMeasurer()
    val pulse = rememberInfiniteTransition(label = "sl_pulse")
    val glowPulse by pulse.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(620, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "sl_glow"
    )

    val numStyle = remember {
        TextStyle(
            fontSize = 9.5.sp,
            fontWeight = FontWeight.ExtraBold,
            color = Color(0xFF283448)
        )
    }

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .shadow(14.dp, RoundedCornerShape(10.dp))
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFF6B4212))
            .border(3.5.dp, RoyalGold400, RoundedCornerShape(10.dp))
            .padding(3.dp)
            .clip(RoundedCornerShape(7.dp))
            .background(Color.White)
            .testTag("snake_ladder_board_canvas")
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cell = size.width / SnakeLadderEngine.BOARD_DIM
            val gridLine = Color(0xFF9AA3AD)

            // 1. Draw 10x10 numbered tiles
            for (square in 1..100) {
                val (row, col) = SnakeLadderEngine.squareToRowCol(square)
                val topLeft = Offset(col * cell, row * cell)
                val tileColor = when {
                    square == 100 -> Color(0xFFFDE047)
                    square == 1 -> Color(0xFFBBF7D0)
                    else -> BoardTileColors[(row * 3 + col) % BoardTileColors.size]
                }
                drawRect(color = tileColor, topLeft = topLeft, size = Size(cell, cell))
                drawRect(color = gridLine, topLeft = topLeft, size = Size(cell, cell), style = Stroke(width = 1.2f))

                // Subtle golden glow on square 100
                if (square == 100) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xFFF59E0B).copy(alpha = 0.45f), Color.Transparent),
                            center = Offset(topLeft.x + cell * 0.5f, topLeft.y + cell * 0.5f),
                            radius = cell * 0.65f
                        ),
                        radius = cell * 0.6f,
                        center = Offset(topLeft.x + cell * 0.5f, topLeft.y + cell * 0.5f)
                    )
                    drawMiniCrown(
                        center = Offset(topLeft.x + cell * 0.5f, topLeft.y + cell * 0.62f),
                        width = cell * 0.58f
                    )
                }

                // Draw square number cleanly in top-left corner
                val measured = textMeasurer.measure(
                    text = square.toString(),
                    style = numStyle.copy(
                        fontSize = (cell * 0.27f).coerceIn(8f, 13f).toSp(),
                        color = if (square == 100) Color(0xFF78350F) else Color(0xFF1E293B)
                    )
                )
                drawText(
                    textLayoutResult = measured,
                    topLeft = Offset(topLeft.x + cell * 0.08f, topLeft.y + cell * 0.05f)
                )
            }

            // 2. Draw Ladders underneath snakes & tokens
            SnakeLadderEngine.LADDERS.forEach { ladder ->
                drawWoodenLadder(ladder, cell)
            }

            // 3. Draw curved colorful Snakes
            SnakeLadderEngine.SNAKES.forEach { snake ->
                drawCurvedSnake(snake, cell, glowPulse)
            }

            // 4. Draw Player map-pin teardrop gotti grouped by tile so overlapping pins fan out cleanly
            val activePlayers = state.players.filter { it.isActive }
            val posMap = activePlayers.associate { p ->
                p.seatIndex to (visualPositions[p.seatIndex] ?: p.position)
            }
            val grouped = mutableMapOf<Int, MutableList<Int>>()
            activePlayers.forEach { p ->
                val sq = posMap[p.seatIndex] ?: 0
                grouped.getOrPut(sq) { mutableListOf() }.add(p.seatIndex)
            }

            data class TokenDraw(val seat: Int, val offset: Offset, val scale: Float, val isTurn: Boolean)
            val queue = mutableListOf<TokenDraw>()

            grouped.forEach { (square, seats) ->
                val (nx, ny) = SnakeLadderEngine.squareCenter(square)
                val baseX = (nx * cell).coerceIn(cell * 0.38f, size.width - cell * 0.38f)
                val baseY = (ny * cell).coerceIn(cell * 0.45f, size.height - cell * 0.28f)
                val spread = if (seats.size > 1) cell * 0.22f else 0f
                seats.forEachIndexed { i, seat ->
                    val angle = (2.0 * PI * i) / seats.size.coerceAtLeast(1)
                    val cx = baseX + (cos(angle) * spread).toFloat()
                    val cy = baseY + (sin(angle) * spread).toFloat()
                    val isTurn = !state.isFinished && state.turnIndex == seat
                    queue.add(TokenDraw(seat, Offset(cx, cy), if (seats.size > 1) 0.92f else 1.15f, isTurn))
                }
            }

            queue.sortedWith(compareBy<TokenDraw> { it.offset.y }.thenBy { if (it.isTurn) 1 else 0 })
                .forEach { item ->
                    drawSnakePinGotti(
                        point = item.offset,
                        cell = cell * item.scale,
                        color = PlayerColor.fromSeat(item.seat),
                        isTurn = item.isTurn,
                        pulse = glowPulse
                    )
                }

            // Outer frame hairline
            drawRect(color = Color(0xFF78350F), topLeft = Offset.Zero, size = size, style = Stroke(width = 2.5f))
        }
    }
}

private fun DrawScope.drawWoodenLadder(ladder: SnakeLadderJump, cell: Float) {
    val (sx, sy) = SnakeLadderEngine.squareCenter(ladder.from)
    val (ex, ey) = SnakeLadderEngine.squareCenter(ladder.to)
    val start = Offset(sx * cell, sy * cell)
    val end = Offset(ex * cell, ey * cell)

    val dx = end.x - start.x
    val dy = end.y - start.y
    val len = hypot(dx, dy).coerceAtLeast(1f)
    val nx = -dy / len
    val ny = dx / len
    val halfWidth = cell * 0.22f

    val rail1Start = Offset(start.x + nx * halfWidth, start.y + ny * halfWidth)
    val rail1End = Offset(end.x + nx * halfWidth, end.y + ny * halfWidth)
    val rail2Start = Offset(start.x - nx * halfWidth, start.y - ny * halfWidth)
    val rail2End = Offset(end.x - nx * halfWidth, end.y - ny * halfWidth)

    val railWidth = cell * 0.11f
    val shadowOffset = Offset(cell * 0.06f, cell * 0.08f)

    // Drop shadow
    drawLine(Color.Black.copy(alpha = 0.22f), rail1Start + shadowOffset, rail1End + shadowOffset, railWidth, StrokeCap.Round)
    drawLine(Color.Black.copy(alpha = 0.22f), rail2Start + shadowOffset, rail2End + shadowOffset, railWidth, StrokeCap.Round)

    // Rungs
    val rungCount = (len / (cell * 0.42f)).toInt().coerceIn(4, 14)
    for (i in 1 until rungCount) {
        val t = i.toFloat() / rungCount
        val p1 = Offset(rail1Start.x + (rail1End.x - rail1Start.x) * t, rail1Start.y + (rail1End.y - rail1Start.y) * t)
        val p2 = Offset(rail2Start.x + (rail2End.x - rail2Start.x) * t, rail2Start.y + (rail2End.y - rail2Start.y) * t)
        drawLine(Color.Black.copy(alpha = 0.18f), p1 + shadowOffset, p2 + shadowOffset, cell * 0.085f, StrokeCap.Round)
        drawLine(Color(0xFF92400E), p1, p2, cell * 0.095f, StrokeCap.Round)
        drawLine(Color(0xFFFBBF24), p1, p2, cell * 0.05f, StrokeCap.Round)
    }

    // Side rails (dark wood base + warm gold highlight)
    listOf(rail1Start to rail1End, rail2Start to rail2End).forEach { (a, b) ->
        drawLine(Color(0xFF5C2D09), a, b, railWidth * 1.25f, StrokeCap.Round)
        drawLine(Color(0xFFB45309), a, b, railWidth * 0.9f, StrokeCap.Round)
        drawLine(Color(0xFFFDE68A), a, b, railWidth * 0.34f, StrokeCap.Round)
    }
}

private fun DrawScope.drawCurvedSnake(snake: SnakeLadderJump, cell: Float, pulse: Float) {
    val (hx, hy) = SnakeLadderEngine.squareCenter(snake.from)
    val (tx, ty) = SnakeLadderEngine.squareCenter(snake.to)
    val head = Offset(hx * cell, hy * cell)
    val tail = Offset(tx * cell, ty * cell)

    val (primary, stripe) = SnakePalettes[snake.variantIndex % SnakePalettes.size]

    val dx = tail.x - head.x
    val dy = tail.y - head.y
    val len = hypot(dx, dy).coerceAtLeast(1f)
    val nx = -dy / len
    val ny = dx / len
    val dirSign = if (snake.variantIndex % 2 == 0) 1f else -1f
    val amp = (cell * 0.72f).coerceAtMost(len * 0.28f) * dirSign

    val c1 = Offset(head.x + dx * 0.32f + nx * amp, head.y + dy * 0.32f + ny * amp)
    val c2 = Offset(head.x + dx * 0.68f - nx * amp, head.y + dy * 0.68f - ny * amp)

    val bodyPath = Path().apply {
        moveTo(head.x, head.y)
        cubicTo(c1.x, c1.y, c2.x, c2.y, tail.x, tail.y)
    }
    val shadowPath = Path().apply {
        val sx = cell * 0.08f
        val sy = cell * 0.10f
        moveTo(head.x + sx, head.y + sy)
        cubicTo(c1.x + sx, c1.y + sy, c2.x + sx, c2.y + sy, tail.x + sx, tail.y + sy)
    }

    // Soft cast shadow
    drawPath(shadowPath, Color.Black.copy(alpha = 0.22f), style = Stroke(width = cell * 0.30f, cap = StrokeCap.Round))
    // Crisp dark outline
    drawPath(bodyPath, Color(0xFF1A202C), style = Stroke(width = cell * 0.30f, cap = StrokeCap.Round))
    // Vibrant snake body fill
    drawPath(bodyPath, primary, style = Stroke(width = cell * 0.22f, cap = StrokeCap.Round))

    // Scale spots along the Bezier curve
    val spots = 9
    for (i in 1 until spots) {
        val t = i.toFloat() / spots
        val pt = evalCubic(head, c1, c2, tail, t)
        val r = cell * (0.095f * (1f - t * 0.48f))
        drawCircle(color = stripe.copy(alpha = 0.85f), radius = r, center = pt)
    }

    // Forked crimson tongue peeking from head
    val angle = atan2(c1.y - head.y, c1.x - head.x)
    val outAngle = angle + PI.toFloat()
    val tongueLen = cell * (0.34f + 0.06f * pulse)
    val tongueTip = Offset(head.x + cos(outAngle) * tongueLen, head.y + sin(outAngle) * tongueLen)
    drawLine(Color(0xFFEF4444), head, tongueTip, strokeWidth = cell * 0.045f, cap = StrokeCap.Round)
    val fork1 = Offset(tongueTip.x + cos(outAngle + 0.55f) * cell * 0.13f, tongueTip.y + sin(outAngle + 0.55f) * cell * 0.13f)
    val fork2 = Offset(tongueTip.x + cos(outAngle - 0.55f) * cell * 0.13f, tongueTip.y + sin(outAngle - 0.55f) * cell * 0.13f)
    drawLine(Color(0xFFEF4444), tongueTip, fork1, strokeWidth = cell * 0.036f, cap = StrokeCap.Round)
    drawLine(Color(0xFFEF4444), tongueTip, fork2, strokeWidth = cell * 0.036f, cap = StrokeCap.Round)

    // Rounded snake head
    val headR = cell * 0.24f
    drawCircle(Color(0xFF1A202C), radius = headR * 1.18f, center = head)
    drawCircle(primary, radius = headR, center = head)

    // Expressive eyes
    val eyePerp = outAngle + (PI / 2.0).toFloat()
    val eyeForward = cell * 0.06f
    val eyeSpread = cell * 0.11f
    val e1 = Offset(head.x + cos(outAngle) * eyeForward + cos(eyePerp) * eyeSpread, head.y + sin(outAngle) * eyeForward + sin(eyePerp) * eyeSpread)
    val e2 = Offset(head.x + cos(outAngle) * eyeForward - cos(eyePerp) * eyeSpread, head.y + sin(outAngle) * eyeForward - sin(eyePerp) * eyeSpread)
    listOf(e1, e2).forEach { eye ->
        drawCircle(Color.White, radius = cell * 0.075f, center = eye)
        drawCircle(Color(0xFF111827), radius = cell * 0.038f, center = eye)
    }
}

private fun evalCubic(p0: Offset, p1: Offset, p2: Offset, p3: Offset, t: Float): Offset {
    val u = 1f - t
    val tt = t * t
    val uu = u * u
    val uuu = uu * u
    val ttt = tt * t
    return Offset(
        x = uuu * p0.x + 3f * uu * t * p1.x + 3f * u * tt * p2.x + ttt * p3.x,
        y = uuu * p0.y + 3f * uu * t * p1.y + 3f * u * tt * p2.y + ttt * p3.y
    )
}

private fun DrawScope.drawMiniCrown(center: Offset, width: Float) {
    val h = width * 0.56f
    val left = center.x - width * 0.5f
    val right = center.x + width * 0.5f
    val bottom = center.y + h * 0.42f
    val top = center.y - h * 0.58f
    val path = Path().apply {
        moveTo(left, bottom)
        lineTo(left, top + h * 0.25f)
        lineTo(left + width * 0.25f, center.y)
        lineTo(center.x, top)
        lineTo(right - width * 0.25f, center.y)
        lineTo(right, top + h * 0.25f)
        lineTo(right, bottom)
        close()
    }
    drawPath(path, RoyalGold300)
    drawPath(path, Color(0xFF92400E), style = Stroke(width = 1.8f, join = StrokeJoin.Round))
}

/**
 * Exact screenshot-matching map-pin teardrop gotti used on Snakes & Ladders too!
 */
private fun DrawScope.drawSnakePinGotti(
    point: Offset,
    cell: Float,
    color: PlayerColor,
    isTurn: Boolean,
    pulse: Float
) {
    val bounceY = if (isTurn) -pulse * cell * 0.18f else 0f
    val tip = Offset(point.x, point.y + cell * 0.14f + bounceY)

    if (isTurn) {
        drawOval(
            color = Color(0xFFFFE56B).copy(alpha = 0.55f + 0.35f * pulse),
            topLeft = Offset(point.x - cell * 0.46f, point.y - cell * 0.14f),
            size = Size(cell * 0.92f, cell * 0.46f)
        )
    }

    drawOval(
        color = Color(0xFF1A2230).copy(alpha = 0.25f),
        topLeft = Offset(point.x - cell * 0.32f, point.y - cell * 0.06f),
        size = Size(cell * 0.64f, cell * 0.28f)
    )
    drawOval(
        color = color.darkColor.copy(alpha = 0.88f),
        topLeft = Offset(point.x - cell * 0.28f, point.y - cell * 0.04f),
        size = Size(cell * 0.56f, cell * 0.24f),
        style = Stroke(width = cell * 0.10f)
    )

    val headR = cell * 0.34f
    val headCenter = Offset(tip.x, tip.y - cell * 0.56f)

    val pinPath = Path().apply {
        moveTo(tip.x, tip.y)
        cubicTo(
            tip.x - headR * 0.30f, tip.y - cell * 0.18f,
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
            tip.x + headR * 0.30f, tip.y - cell * 0.18f,
            tip.x, tip.y
        )
        close()
    }

    drawPath(pinPath, Color.White)
    drawPath(pinPath, Color(0xFF1F2733), style = Stroke(width = cell * 0.055f, join = StrokeJoin.Round))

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
        style = Stroke(width = cell * 0.028f)
    )
    drawCircle(
        color = Color.White.copy(alpha = 0.65f),
        radius = headR * 0.16f,
        center = Offset(headCenter.x - headR * 0.20f, headCenter.y - headR * 0.22f)
    )
}
