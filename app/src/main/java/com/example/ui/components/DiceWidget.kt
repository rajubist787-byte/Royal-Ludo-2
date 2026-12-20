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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.RoyalGold200
import com.example.ui.theme.RoyalGold400
import com.example.ui.theme.RoyalGold600
import com.example.ui.theme.RoyalNavy950

@Composable
fun AnimatedDiceButton(
    value: Int,
    isRolling: Boolean,
    enabled: Boolean,
    accentColor: Color,
    size: Dp = 66.dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "dice_pulse")
    val pulse by infinite.animateFloat(
        initialValue = 1f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(
            animation = tween(680, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )
    val spin by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(260),
            repeatMode = RepeatMode.Restart
        ),
        label = "spin"
    )
    val displayValue = value.coerceIn(1, 6)

    Box(
        modifier = modifier
            .size(size)
            .scale(if (enabled && !isRolling) pulse else 1f)
            .rotate(if (isRolling) spin else 0f)
            .shadow(if (enabled) 12.dp else 3.dp, RoundedCornerShape(16.dp), ambientColor = accentColor, spotColor = accentColor)
            .clip(RoundedCornerShape(16.dp))
            .background(
                Brush.linearGradient(
                    colors = if (enabled) listOf(Color(0xFFFFFDF7), Color(0xFFF3E7C8))
                    else listOf(Color(0xFFD5D7DD), Color(0xFFB4B9C4))
                )
            )
            .border(
                width = if (enabled) 2.5.dp else 1.5.dp,
                brush = Brush.linearGradient(
                    if (enabled) listOf(RoyalGold200, accentColor, RoyalGold600)
                    else listOf(Color.Gray, Color.DarkGray)
                ),
                shape = RoundedCornerShape(16.dp)
            )
            .clickable(enabled = enabled && !isRolling, onClick = onClick)
            .semantics { contentDescription = "Roll dice, showing $displayValue" }
            .testTag("roll_dice_button"),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size * 0.78f)) {
            val w = this.size.width
            val h = this.size.height
            val pipR = w * 0.11f
            val pipColor = if (displayValue == 6 || displayValue == 1) Color(0xFFB91C1C) else RoyalNavy950

            // Inner soft bevel
            drawRoundRect(
                color = RoyalGold400.copy(alpha = 0.12f),
                topLeft = Offset(0f, 0f),
                size = Size(w, h),
                cornerRadius = CornerRadius(w * 0.16f)
            )

            val coords = when (displayValue) {
                1 -> listOf(0.5f to 0.5f)
                2 -> listOf(0.24f to 0.24f, 0.76f to 0.76f)
                3 -> listOf(0.24f to 0.24f, 0.5f to 0.5f, 0.76f to 0.76f)
                4 -> listOf(0.24f to 0.24f, 0.76f to 0.24f, 0.24f to 0.76f, 0.76f to 0.76f)
                5 -> listOf(0.24f to 0.24f, 0.76f to 0.24f, 0.5f to 0.5f, 0.24f to 0.76f, 0.76f to 0.76f)
                else -> listOf(0.24f to 0.2f, 0.76f to 0.2f, 0.24f to 0.5f, 0.76f to 0.5f, 0.24f to 0.8f, 0.76f to 0.8f)
            }
            coords.forEach { (fx, fy) ->
                val center = Offset(w * fx, h * fy)
                drawCircle(color = Color.Black.copy(alpha = 0.25f), radius = pipR * 1.05f, center = center + Offset(0f, 1.5f))
                drawCircle(color = pipColor, radius = pipR, center = center)
                drawCircle(color = Color.White.copy(alpha = 0.35f), radius = pipR * 0.32f, center = center + Offset(-pipR * 0.25f, -pipR * 0.25f))
            }
        }
    }
}
