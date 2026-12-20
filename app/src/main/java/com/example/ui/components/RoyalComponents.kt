package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.MilitaryTech
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AvatarColors
import com.example.ui.theme.RoyalGold200
import com.example.ui.theme.RoyalGold300
import com.example.ui.theme.RoyalGold400
import com.example.ui.theme.RoyalGold500
import com.example.ui.theme.RoyalGold600
import com.example.ui.theme.RoyalGold700
import com.example.ui.theme.RoyalNavy850
import com.example.ui.theme.RoyalNavy900
import com.example.ui.theme.RoyalNavy950
import java.text.NumberFormat
import java.util.Locale

private val AvatarIcons = listOf(
    Icons.Rounded.WorkspacePremium,
    Icons.Rounded.Shield,
    Icons.Rounded.Star,
    Icons.Rounded.Diamond,
    Icons.Rounded.MilitaryTech,
    Icons.Rounded.EmojiEvents,
    Icons.Rounded.Casino,
    Icons.Rounded.AutoAwesome
)

@Composable
fun RoyalAvatar(
    avatarId: Int,
    size: Dp = 44.dp,
    borderWidth: Dp = 2.dp,
    modifier: Modifier = Modifier
) {
    val safeId = ((avatarId % AvatarColors.size) + AvatarColors.size) % AvatarColors.size
    val color = AvatarColors[safeId]
    val icon = AvatarIcons[safeId]
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(
                Brush.radialGradient(
                    colors = listOf(color.copy(alpha = 0.92f), color.copy(alpha = 0.45f))
                )
            )
            .border(
                width = borderWidth,
                brush = Brush.linearGradient(listOf(RoyalGold200, RoyalGold500, RoyalGold700)),
                shape = CircleShape
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = "Player avatar",
            tint = Color.White,
            modifier = Modifier.size(size * 0.56f)
        )
    }
}

@Composable
fun CoinBalancePill(
    coins: Long,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, RoyalGold400.copy(alpha = 0.65f)),
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .testTag("coin_balance_pill")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.MonetizationOn,
                contentDescription = "Royal coins",
                tint = RoyalGold400,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = formatCoins(coins),
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun RoyalGoldButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    shimmer: Boolean = false
) {
    val transition = rememberInfiniteTransition(label = "gold_shimmer")
    val shift by transition.animateFloat(
        initialValue = 0f,
        targetValue = 700f,
        animationSpec = infiniteRepeatable(
            animation = tween(2400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_shift"
    )
    val gradient = if (shimmer && enabled) {
        Brush.linearGradient(
            colors = listOf(RoyalGold600, RoyalGold400, RoyalGold200, RoyalGold400, RoyalGold600),
            start = Offset(shift - 350f, 0f),
            end = Offset(shift + 150f, 200f)
        )
    } else if (enabled) {
        Brush.linearGradient(listOf(RoyalGold300, RoyalGold500))
    } else {
        Brush.linearGradient(listOf(Color.Gray.copy(alpha = 0.5f), Color.DarkGray.copy(alpha = 0.5f)))
    }

    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 52.dp)
            .shadow(if (enabled) 10.dp else 0.dp, RoundedCornerShape(16.dp), ambientColor = RoyalGold500, spotColor = RoyalGold500)
            .clip(RoundedCornerShape(16.dp))
            .background(gradient)
            .border(1.dp, RoyalGold200.copy(alpha = if (enabled) 0.7f else 0.2f), RoundedCornerShape(16.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = RoyalNavy950,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.8.sp
                ),
                color = RoyalNavy950,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun RoyalCard(
    modifier: Modifier = Modifier,
    borderColor: Color = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f),
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val shape = RoundedCornerShape(20.dp)
    if (onClick != null) {
        Surface(
            onClick = onClick,
            shape = shape,
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, borderColor),
            tonalElevation = 2.dp,
            modifier = modifier
        ) {
            content()
        }
    } else {
        Surface(
            shape = shape,
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, borderColor),
            tonalElevation = 2.dp,
            modifier = modifier
        ) {
            content()
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    subtitle: String? = null,
    trailing: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (subtitle != null) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        trailing?.invoke()
    }
}

@Composable
fun StatBadge(
    label: String,
    value: String,
    accent: Color = RoyalGold400,
    modifier: Modifier = Modifier
) {
    RoyalCard(modifier = modifier, borderColor = accent.copy(alpha = 0.35f)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.ExtraBold
                ),
                color = accent,
                maxLines = 1
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun RoyalDarkBackdropBrush(): Brush = Brush.verticalGradient(
    colors = listOf(RoyalNavy900, RoyalNavy950, RoyalNavy850)
)

fun formatCoins(value: Long): String {
    return if (value >= 100_000L) {
        String.format(Locale.US, "%.1fK", value / 1000.0)
    } else {
        NumberFormat.getNumberInstance(Locale.US).format(value)
    }
}
