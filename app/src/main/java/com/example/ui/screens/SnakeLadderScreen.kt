package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.MusicOff
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.PlayerColor
import com.example.game.SnakeLadderState
import com.example.ui.components.AnimatedDiceButton
import com.example.ui.components.RoyalAvatar
import com.example.ui.components.RoyalCard
import com.example.ui.components.RoyalGoldButton
import com.example.ui.components.SnakeLadderBoardCanvas
import com.example.ui.theme.RoyalGold200
import com.example.ui.theme.RoyalGold300
import com.example.ui.theme.RoyalGold400
import com.example.ui.theme.RoyalNavy950

/**
 * Full-screen Snakes & Ladders arena matching the Ludo King screenshot aesthetic:
 * - Diagonal patterned royal blue backdrop
 * - Adaptive portrait/landscape layout with gold-bordered player cards & integrated Dice Box
 * - Colorful 10x10 Snakes & Ladders board with live step-by-step map-pin gotti animation
 */
@Composable
fun SnakeLadderScreen(
    state: SnakeLadderState,
    visualPositions: Map<Int, Int>,
    canAct: Boolean,
    isDiceRolling: Boolean,
    isAnimatingMove: Boolean,
    rollingDisplayValue: Int,
    soundEnabled: Boolean,
    musicEnabled: Boolean,
    onRollDice: () -> Unit,
    onToggleSound: () -> Unit,
    onToggleMusic: () -> Unit,
    onPlayAgain: () -> Unit,
    onExit: () -> Unit
) {
    var showExitConfirm by remember { mutableStateOf(false) }
    BackHandler { showExitConfirm = true }

    val displayedDice = if (isDiceRolling) rollingDisplayValue else state.diceValue.coerceIn(1, 6)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(Color(0xFF1F8756), Color(0xFF115E3F), Color(0xFF0A3927)),
                    radius = 1400f
                )
            )
    ) {
        // Diagonal subtle patterned table backdrop
        Canvas(modifier = Modifier.fillMaxSize()) {
            val tile = 84f
            rotate(-18f, pivot = center) {
                var y = -size.height
                var row = 0
                while (y < size.height * 2f) {
                    var x = -size.width
                    var col = 0
                    while (x < size.width * 2f) {
                        val alpha = if ((row + col) % 2 == 0) 0.06f else 0.025f
                        drawRect(
                            color = Color.White.copy(alpha = alpha),
                            topLeft = Offset(x, y),
                            size = Size(tile - 4f, tile - 4f)
                        )
                        x += tile
                        col++
                    }
                    y += tile
                    row++
                }
            }
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 8.dp, vertical = 6.dp)
        ) {
            val isLandscape = maxWidth > maxHeight

            Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
                // Top utility bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(onClick = { showExitConfirm = true }) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Leave game", tint = Color.White)
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color(0xFF072E1E).copy(alpha = 0.88f),
                        border = BorderStroke(1.dp, RoyalGold400.copy(alpha = 0.75f)),
                        modifier = Modifier.weight(1f, fill = false).padding(horizontal = 6.dp)
                    ) {
                        Text(
                            text = state.lastAction,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onToggleSound) {
                            Icon(
                                if (soundEnabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                                contentDescription = "Sound",
                                tint = if (soundEnabled) RoyalGold300 else Color.White.copy(alpha = 0.45f)
                            )
                        }
                        IconButton(onClick = onToggleMusic) {
                            Icon(
                                if (musicEnabled) Icons.Rounded.MusicNote else Icons.Rounded.MusicOff,
                                contentDescription = "Music",
                                tint = if (musicEnabled) RoyalGold300 else Color.White.copy(alpha = 0.45f)
                            )
                        }
                    }
                }

                if (isLandscape) {
                    Row(
                        modifier = Modifier.fillMaxSize().weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            SnakePlayerCard(
                                state = state, seatIndex = 1, visualPos = visualPositions[1] ?: state.players[1].position,
                                diceLeft = false, canAct = canAct && !isAnimatingMove,
                                isDiceRolling = isDiceRolling, displayedDice = displayedDice,
                                onRollDice = onRollDice
                            )
                            SnakePlayerCard(
                                state = state, seatIndex = 0, visualPos = visualPositions[0] ?: state.players[0].position,
                                diceLeft = false, canAct = canAct && !isAnimatingMove,
                                isDiceRolling = isDiceRolling, displayedDice = displayedDice,
                                onRollDice = onRollDice
                            )
                        }

                        SnakeLadderBoardCanvas(
                            state = state,
                            visualPositions = visualPositions,
                            modifier = Modifier.fillMaxHeight().aspectRatio(1f)
                        )

                        Column(
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            SnakePlayerCard(
                                state = state, seatIndex = 2, visualPos = visualPositions[2] ?: state.players[2].position,
                                diceLeft = true, canAct = canAct && !isAnimatingMove,
                                isDiceRolling = isDiceRolling, displayedDice = displayedDice,
                                onRollDice = onRollDice
                            )
                            SnakePlayerCard(
                                state = state, seatIndex = 3, visualPos = visualPositions[3] ?: state.players[3].position,
                                diceLeft = true, canAct = canAct && !isAnimatingMove,
                                isDiceRolling = isDiceRolling, displayedDice = displayedDice,
                                onRollDice = onRollDice
                            )
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxSize().weight(1f),
                        verticalArrangement = Arrangement.SpaceEvenly,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SnakePlayerCard(
                                state = state, seatIndex = 1, visualPos = visualPositions[1] ?: state.players[1].position,
                                diceLeft = false, canAct = canAct && !isAnimatingMove,
                                isDiceRolling = isDiceRolling, displayedDice = displayedDice,
                                onRollDice = onRollDice, modifier = Modifier.weight(1f)
                            )
                            SnakePlayerCard(
                                state = state, seatIndex = 2, visualPos = visualPositions[2] ?: state.players[2].position,
                                diceLeft = true, canAct = canAct && !isAnimatingMove,
                                isDiceRolling = isDiceRolling, displayedDice = displayedDice,
                                onRollDice = onRollDice, modifier = Modifier.weight(1f)
                            )
                        }

                        SnakeLadderBoardCanvas(
                            state = state,
                            visualPositions = visualPositions,
                            modifier = Modifier.fillMaxWidth().widthIn(max = 520.dp)
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SnakePlayerCard(
                                state = state, seatIndex = 0, visualPos = visualPositions[0] ?: state.players[0].position,
                                diceLeft = false, canAct = canAct && !isAnimatingMove,
                                isDiceRolling = isDiceRolling, displayedDice = displayedDice,
                                onRollDice = onRollDice, modifier = Modifier.weight(1f)
                            )
                            SnakePlayerCard(
                                state = state, seatIndex = 3, visualPos = visualPositions[3] ?: state.players[3].position,
                                diceLeft = true, canAct = canAct && !isAnimatingMove,
                                isDiceRolling = isDiceRolling, displayedDice = displayedDice,
                                onRollDice = onRollDice, modifier = Modifier.weight(1f)
                            )
                        }

                        // Friendly mini legend pill
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color(0xFF072E1E).copy(alpha = 0.85f),
                            border = BorderStroke(1.dp, RoyalGold400.copy(alpha = 0.55f))
                        ) {
                            Text(
                                text = "SNAKES & LADDERS  •  Roll 6 for Bonus Turn  •  Exact 100 Wins",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.SemiBold),
                                color = RoyalGold200,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }

        // Victory Podium Overlay
        AnimatedVisibility(
            visible = state.isFinished,
            enter = fadeIn() + slideInVertically { it / 2 },
            exit = fadeOut() + slideOutVertically { it / 2 }
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(RoyalNavy950.copy(alpha = 0.86f)),
                contentAlignment = Alignment.Center
            ) {
                val winner = state.players.getOrNull(state.winnerSeat)
                RoyalCard(
                    borderColor = RoyalGold400,
                    modifier = Modifier.fillMaxWidth(0.88f).widthIn(max = 400.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            Icons.Rounded.EmojiEvents,
                            contentDescription = "Winner trophy",
                            tint = RoyalGold400,
                            modifier = Modifier.size(72.dp)
                        )
                        Spacer(Modifier.height(10.dp))
                        Text("WINNER!", style = MaterialTheme.typography.displaySmall, color = RoyalGold400)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "${winner?.name ?: "Champion"} reached 100 first!",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (state.vsComputer && state.winnerSeat == 0) {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = "Bonus Reward: +150 Royal Coins",
                                style = MaterialTheme.typography.labelLarge,
                                color = RoyalGold200
                            )
                        }
                        Spacer(Modifier.height(22.dp))
                        RoyalGoldButton(
                            text = "Play Again",
                            icon = Icons.Rounded.Refresh,
                            shimmer = true,
                            onClick = onPlayAgain,
                            modifier = Modifier.fillMaxWidth().testTag("snake_play_again_button")
                        )
                        Spacer(Modifier.height(10.dp))
                        TextButton(onClick = onExit) {
                            Text("Back to Lobby", color = RoyalGold400)
                        }
                    }
                }
            }
        }
    }

    if (showExitConfirm) {
        AlertDialog(
            onDismissRequest = { showExitConfirm = false },
            title = { Text("Leave Snakes & Ladders?") },
            text = { Text("Return to the Royal Ludo lobby? Current game progress will be lost.") },
            confirmButton = {
                TextButton(onClick = { showExitConfirm = false; onExit() }) { Text("Leave") }
            },
            dismissButton = {
                TextButton(onClick = { showExitConfirm = false }) { Text("Keep Playing") }
            }
        )
    }
}

@Composable
private fun SnakePlayerCard(
    state: SnakeLadderState,
    seatIndex: Int,
    visualPos: Int,
    diceLeft: Boolean,
    canAct: Boolean,
    isDiceRolling: Boolean,
    displayedDice: Int,
    onRollDice: () -> Unit,
    modifier: Modifier = Modifier
) {
    val player = state.players[seatIndex]
    val pc = PlayerColor.fromSeat(seatIndex)
    val isTurn = player.isActive && state.turnIndex == seatIndex && !state.isFinished
    val pulse = rememberInfiniteTransition(label = "snake_card_turn")
    val glowAlpha by pulse.animateFloat(
        initialValue = 0.55f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(650), RepeatMode.Reverse),
        label = "snake_glow_a"
    )

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFF0E4D36).copy(alpha = if (player.isActive) 0.96f else 0.42f),
        border = BorderStroke(
            width = if (isTurn) 2.5.dp else 1.8.dp,
            color = if (isTurn) RoyalGold200.copy(alpha = glowAlpha) else RoyalGold400.copy(alpha = 0.8f)
        ),
        modifier = modifier
            .fillMaxWidth()
            .shadow(if (isTurn) 10.dp else 3.dp, RoundedCornerShape(14.dp), ambientColor = pc.color, spotColor = pc.color)
    ) {
        Row(
            modifier = Modifier.padding(6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            val avatarBlock: @Composable () -> Unit = {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.widthIn(min = 54.dp, max = 78.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color.White)
                            .border(2.dp, pc.color, RoundedCornerShape(8.dp))
                            .padding(3.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        RoyalAvatar(avatarId = player.avatarId, size = 36.dp, borderWidth = 1.dp)
                    }
                    Spacer(Modifier.height(2.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color(0xFF062519).copy(alpha = 0.9f))
                            .padding(horizontal = 4.dp, vertical = 1.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (player.isActive) player.name else "Empty",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            val diceBlock: @Composable () -> Unit = {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                if (isTurn) Brush.verticalGradient(listOf(pc.color, pc.darkColor))
                                else Brush.verticalGradient(listOf(Color(0xFFF6DADF), Color(0xFFE7B8C0)))
                            )
                            .border(
                                width = 1.8.dp,
                                color = if (isTurn) Color.White else RoyalGold400.copy(alpha = 0.7f),
                                shape = RoundedCornerShape(10.dp)
                            )
                            .clickable(enabled = isTurn && canAct && !isDiceRolling, onClick = onRollDice)
                            .testTag("snake_dice_seat_$seatIndex"),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isTurn) {
                            AnimatedDiceButton(
                                value = displayedDice,
                                isRolling = isDiceRolling,
                                enabled = canAct,
                                accentColor = pc.color,
                                size = 42.dp,
                                onClick = onRollDice
                            )
                        } else {
                            Text(
                                text = if (player.isActive) "#$visualPos" else "-",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold, fontSize = 11.sp),
                                color = Color(0xFF334155)
                            )
                        }
                    }

                    // Progress indicator to square 100
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        LinearProgressIndicator(
                            progress = { (visualPos.coerceIn(0, 100)) / 100f },
                            color = RoyalGold300,
                            trackColor = Color(0xFF062519),
                            modifier = Modifier
                                .width(50.dp)
                                .height(4.dp)
                                .clip(RoundedCornerShape(50))
                        )
                        Text(
                            text = if (player.isActive) "$visualPos/100" else "—",
                            fontSize = 8.sp,
                            color = RoyalGold200,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            if (diceLeft) {
                diceBlock()
                Spacer(Modifier.width(6.dp))
                avatarBlock()
            } else {
                avatarBlock()
                Spacer(Modifier.width(6.dp))
                diceBlock()
            }
        }
    }
}
