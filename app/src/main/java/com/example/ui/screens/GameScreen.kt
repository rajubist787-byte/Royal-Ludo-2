package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.MusicOff
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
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
import com.example.data.ChatMessage
import com.example.data.MatchEconomy
import com.example.data.PaymentRegions
import com.example.game.LudoGameState
import com.example.game.PlayerColor
import com.example.ui.components.AnimatedDiceButton
import com.example.ui.components.LudoBoardCanvas
import com.example.ui.components.RoyalAvatar
import com.example.ui.components.RoyalCard
import com.example.ui.components.RoyalGoldButton
import com.example.ui.components.formatCoins
import com.example.ui.theme.DangerCrimson
import com.example.ui.theme.RoyalGold200
import com.example.ui.theme.RoyalGold300
import com.example.ui.theme.RoyalGold400
import com.example.ui.theme.RoyalNavy950
import com.example.ui.theme.SuccessEmerald
import com.example.viewmodel.FloatingReaction

private val QuickEmojis = listOf("👑", "🔥", "😂", "👏", "😮", "GG!")

/**
 * Screenshot-faithful Ludo King match dashboard:
 * - Royal blue diagonal patterned game-table background
 * - Gold-bordered player dashboard cards placed around the 4 corners:
 *     Top-Left = Blue (seat 1)     Top-Right = Red (seat 2)
 *     Bottom-Left = Yellow (seat 0) Bottom-Right = Green (seat 3)
 * - Each card includes Avatar, Name, Level, Gift icon, 4 progress dots, and integrated Dice Box!
 * - Responsive: portrait stacks cards neatly above/below board; wide/landscape places them left/right exactly like the screenshot!
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GameScreen(
    state: LudoGameState,
    validTokenIndices: List<Int>,
    canAct: Boolean,
    isDiceRolling: Boolean,
    rollingDisplayValue: Int,
    soundEnabled: Boolean,
    musicEnabled: Boolean,
    chatMessages: List<ChatMessage>,
    floatingReactions: List<FloatingReaction>,
    onRollDice: () -> Unit,
    onMoveToken: (seatIndex: Int, tokenIndex: Int) -> Unit,
    onSendChat: (String, String) -> Unit,
    onToggleSound: () -> Unit,
    onToggleMusic: () -> Unit,
    onPlayAgain: () -> Unit,
    onExit: () -> Unit,
    country: String = PaymentRegions.COUNTRY_NEPAL
) {
    var showChatSheet by remember { mutableStateOf(false) }
    var showExitConfirm by remember { mutableStateOf(false) }
    var draftMessage by remember { mutableStateOf("") }

    BackHandler { showExitConfirm = true }

    val displayedDice = if (isDiceRolling) rollingDisplayValue else state.diceValue.coerceIn(1, 6)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(Color(0xFF2179DB), Color(0xFF1355A8), Color(0xFF0C3473)),
                    radius = 1400f
                )
            )
    ) {
        // Subtle diagonal patterned blue Ludo backdrop (matching screenshot!)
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
                // Compact top utility strip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(onClick = { showExitConfirm = true }) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Leave match", tint = Color.White)
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color(0xFF0A2454).copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, RoyalGold400.copy(alpha = 0.7f)),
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
                        IconButton(onClick = { showChatSheet = true }, modifier = Modifier.testTag("open_chat_button")) {
                            Icon(Icons.Rounded.ChatBubble, contentDescription = "Live chat", tint = Color.White)
                        }
                    }
                }

                if (isLandscape) {
                    // EXACT LANDSCAPE SCREENSHOT LAYOUT: Left [Blue, Yellow] | Center [Board] | Right [Red, Green]
                    Row(
                        modifier = Modifier.fillMaxSize().weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            LudoKingPlayerDashboard(
                                state = state, seatIndex = 1, diceLeft = false, country = country,
                                canAct = canAct, isDiceRolling = isDiceRolling, displayedDice = displayedDice,
                                onRollDice = onRollDice, onOpenChat = { showChatSheet = true }, showChatBubble = false
                            )
                            LudoKingPlayerDashboard(
                                state = state, seatIndex = 0, diceLeft = false, country = country,
                                canAct = canAct, isDiceRolling = isDiceRolling, displayedDice = displayedDice,
                                onRollDice = onRollDice, onOpenChat = { showChatSheet = true }, showChatBubble = true
                            )
                        }

                        BoardWithReactions(
                            state = state,
                            validTokenIndices = validTokenIndices,
                            canAct = canAct,
                            floatingReactions = floatingReactions,
                            onMoveToken = onMoveToken,
                            modifier = Modifier.fillMaxHeight().aspectRatio(1f)
                        )

                        Column(
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            LudoKingPlayerDashboard(
                                state = state, seatIndex = 2, diceLeft = true, country = country,
                                canAct = canAct, isDiceRolling = isDiceRolling, displayedDice = displayedDice,
                                onRollDice = onRollDice, onOpenChat = { showChatSheet = true }, showChatBubble = false
                            )
                            LudoKingPlayerDashboard(
                                state = state, seatIndex = 3, diceLeft = true, country = country,
                                canAct = canAct, isDiceRolling = isDiceRolling, displayedDice = displayedDice,
                                onRollDice = onRollDice, onOpenChat = { showChatSheet = true }, showChatBubble = false
                            )
                        }
                    }
                } else {
                    // PORTRAIT PHONE LAYOUT: Top Pair [Blue, Red] | Center [Board] | Bottom Pair [Yellow, Green]
                    Column(
                        modifier = Modifier.fillMaxSize().weight(1f),
                        verticalArrangement = Arrangement.SpaceEvenly,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            LudoKingPlayerDashboard(
                                state = state, seatIndex = 1, diceLeft = false, country = country,
                                canAct = canAct, isDiceRolling = isDiceRolling, displayedDice = displayedDice,
                                onRollDice = onRollDice, onOpenChat = { showChatSheet = true }, showChatBubble = false,
                                modifier = Modifier.weight(1f)
                            )
                            LudoKingPlayerDashboard(
                                state = state, seatIndex = 2, diceLeft = true, country = country,
                                canAct = canAct, isDiceRolling = isDiceRolling, displayedDice = displayedDice,
                                onRollDice = onRollDice, onOpenChat = { showChatSheet = true }, showChatBubble = false,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        BoardWithReactions(
                            state = state,
                            validTokenIndices = validTokenIndices,
                            canAct = canAct,
                            floatingReactions = floatingReactions,
                            onMoveToken = onMoveToken,
                            modifier = Modifier.fillMaxWidth().widthIn(max = 520.dp)
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            LudoKingPlayerDashboard(
                                state = state, seatIndex = 0, diceLeft = false, country = country,
                                canAct = canAct, isDiceRolling = isDiceRolling, displayedDice = displayedDice,
                                onRollDice = onRollDice, onOpenChat = { showChatSheet = true }, showChatBubble = true,
                                modifier = Modifier.weight(1f)
                            )
                            LudoKingPlayerDashboard(
                                state = state, seatIndex = 3, diceLeft = true, country = country,
                                canAct = canAct, isDiceRolling = isDiceRolling, displayedDice = displayedDice,
                                onRollDice = onRollDice, onOpenChat = { showChatSheet = true }, showChatBubble = false,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        // Compact quick emoji reaction bar
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            QuickEmojis.forEach { emoji ->
                                Surface(
                                    onClick = { onSendChat(emoji, "EMOJI") },
                                    shape = CircleShape,
                                    color = Color(0xFF0A2A66).copy(alpha = 0.85f),
                                    border = BorderStroke(1.dp, RoyalGold400.copy(alpha = 0.6f)),
                                    modifier = Modifier.minimumInteractiveComponentSize().size(36.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(emoji, fontSize = if (emoji.length > 2) 10.sp else 16.sp, color = Color.White)
                                    }
                                }
                            }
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
                val winner = state.seats.getOrNull(state.winnerSeat)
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
                        Text("VICTORY!", style = MaterialTheme.typography.displaySmall, color = RoyalGold400)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "${winner?.name ?: "Champion"} claims the crown!",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        val totalPot = if (state.potCoins > 0L) state.potCoins else state.entryFee * state.activePlayerCount
                        if (totalPot > 0L) {
                            val adminFee = MatchEconomy.commissionFor(totalPot)
                            val netPrize = MatchEconomy.winnerPrizeFor(totalPot)
                            val localPot = PaymentRegions.formatLocalFromCoins(country, totalPot)
                            val localFee = PaymentRegions.formatLocalFromCoins(country, adminFee)
                            val localPrize = PaymentRegions.formatLocalFromCoins(country, netPrize)
                            val localEntry = PaymentRegions.formatLocalFromCoins(country, state.entryFee)
                            Spacer(Modifier.height(12.dp))
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = RoyalNavy950.copy(alpha = 0.85f),
                                border = BorderStroke(1.dp, RoyalGold400.copy(alpha = 0.5f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "${PaymentRegions.flagFor(country)} Total Pot: $localPot ($totalPot coins)",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = RoyalGold200
                                    )
                                    Text(
                                        text = "Admin Commission (15%): -$localFee (-$adminFee coins)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = DangerCrimson
                                    )
                                    Text(
                                        text = "Winner Prize (85%): +$localPrize (+$netPrize coins)",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                        color = SuccessEmerald
                                    )
                                    if (state.entryFee > 0L) {
                                        Text(
                                            text = "Entry deducted: -$localEntry (-${state.entryFee} coins)",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(22.dp))
                        RoyalGoldButton(
                            text = "Play Again",
                            icon = Icons.Rounded.Refresh,
                            shimmer = true,
                            onClick = onPlayAgain,
                            modifier = Modifier.fillMaxWidth()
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
            title = { Text("Leave Match?") },
            text = { Text("Return to the Royal Ludo lobby? Offline match progress will be lost.") },
            confirmButton = {
                TextButton(onClick = { showExitConfirm = false; onExit() }) { Text("Leave") }
            },
            dismissButton = {
                TextButton(onClick = { showExitConfirm = false }) { Text("Keep Playing") }
            }
        )
    }

    if (showChatSheet) {
        ModalBottomSheet(onDismissRequest = { showChatSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Live Table Chat", style = MaterialTheme.typography.titleLarge, color = RoyalGold400)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    QuickEmojis.forEach { emoji ->
                        Surface(
                            onClick = { onSendChat(emoji, "EMOJI") },
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh
                        ) {
                            Text(emoji, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
                        }
                    }
                }
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().height(190.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (chatMessages.isEmpty()) {
                        item {
                            Text(
                                "Say hello or drop a quick reaction!",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    items(chatMessages) { msg ->
                        Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                            Column(modifier = Modifier.fillMaxWidth().padding(10.dp)) {
                                Text(msg.senderName, style = MaterialTheme.typography.labelSmall, color = RoyalGold400)
                                Text(msg.text, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = draftMessage,
                        onValueChange = { draftMessage = it.take(160) },
                        placeholder = { Text("Send message...") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = {
                        if (draftMessage.isNotBlank()) {
                            onSendChat(draftMessage, "CHAT")
                            draftMessage = ""
                        }
                    }) {
                        Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send message", tint = RoyalGold400)
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun BoardWithReactions(
    state: LudoGameState,
    validTokenIndices: List<Int>,
    canAct: Boolean,
    floatingReactions: List<FloatingReaction>,
    onMoveToken: (Int, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        LudoBoardCanvas(
            state = state,
            validTokenIndices = validTokenIndices,
            canAct = canAct,
            onTokenTapped = onMoveToken,
            modifier = Modifier.fillMaxWidth()
        )
        Column(
            modifier = Modifier.align(Alignment.TopEnd).padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            horizontalAlignment = Alignment.End
        ) {
            floatingReactions.takeLast(3).forEach { r ->
                Surface(
                    shape = RoundedCornerShape(50),
                    color = RoyalNavy950.copy(alpha = 0.92f),
                    border = BorderStroke(1.dp, RoyalGold400)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(r.senderName.take(8), style = MaterialTheme.typography.labelSmall, color = RoyalGold200)
                        Text(r.emoji, fontSize = 16.sp)
                    }
                }
            }
        }
    }
}

/**
 * Exact screenshot Ludo King Player Dashboard Card:
 * - Royal blue rounded frame bordered in bright metallic gold
 * - Square white-framed Avatar + dark Name strip + Level label + Gift badge
 * - Adjacent integrated Dice Box (tinted pink when idle, glowing solid player color + live Dice when active!)
 * - 4 mini token-home progress dots underneath the dice box
 */
@Composable
private fun LudoKingPlayerDashboard(
    state: LudoGameState,
    seatIndex: Int,
    diceLeft: Boolean,
    country: String = PaymentRegions.COUNTRY_NEPAL,
    canAct: Boolean,
    isDiceRolling: Boolean,
    displayedDice: Int,
    onRollDice: () -> Unit,
    onOpenChat: () -> Unit,
    showChatBubble: Boolean,
    modifier: Modifier = Modifier
) {
    val seat = state.seats[seatIndex]
    val pc = PlayerColor.fromSeat(seatIndex)
    val isTurn = seat.isActive && state.turnIndex == seatIndex && !state.isFinished
    val homeCount = state.tokensHomeCount(seatIndex)
    val pulse = rememberInfiniteTransition(label = "card_turn")
    val glowAlpha by pulse.animateFloat(
        initialValue = 0.55f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(650), RepeatMode.Reverse),
        label = "glow_a"
    )

    Column(
        modifier = modifier,
        horizontalAlignment = if (diceLeft) Alignment.End else Alignment.Start
    ) {
        // Mini top row: coin chip + chat icon (matching screenshot!)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
        ) {
            if (showChatBubble) {
                Surface(
                    onClick = onOpenChat,
                    shape = CircleShape,
                    color = Color.White,
                    border = BorderStroke(1.5.dp, Color(0xFF0A2A66)),
                    modifier = Modifier.size(22.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text("•••", fontSize = 8.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF0A2A66))
                    }
                }
            }
            if (seat.isActive) {
                val potLabel = if (state.potCoins > 0L) {
                    "Pot ${PaymentRegions.formatLocalFromCoins(country, state.potCoins)}"
                } else {
                    "Free"
                }
                Text(
                    text = potLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
                    color = RoyalGold200
                )
            }
        }

        // Gold-bordered royal blue player card
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = Color(0xFF1565C0).copy(alpha = if (seat.isActive) 0.96f else 0.45f),
            border = BorderStroke(
                width = if (isTurn) 2.5.dp else 1.8.dp,
                color = if (isTurn) RoyalGold200.copy(alpha = glowAlpha) else RoyalGold400.copy(alpha = 0.85f)
            ),
            modifier = Modifier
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
                                .size(48.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color.White)
                                .border(2.dp, pc.color, RoundedCornerShape(8.dp))
                                .padding(3.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            RoyalAvatar(avatarId = seat.avatarId, size = 38.dp, borderWidth = 1.dp)
                            if (seat.isActive) {
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .align(Alignment.TopEnd)
                                        .clip(CircleShape)
                                        .background(Color(0xFFB91C1C))
                                        .border(1.dp, Color.White, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.CardGiftcard, contentDescription = null, tint = RoyalGold300, modifier = Modifier.size(10.dp))
                                }
                            }
                        }
                        Spacer(Modifier.height(2.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color(0xFF0A2454).copy(alpha = 0.88f))
                                .padding(horizontal = 4.dp, vertical = 1.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (seat.isActive) seat.name else "Empty",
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
                                .clickable(enabled = isTurn && canAct && !state.diceRolled && !isDiceRolling, onClick = onRollDice),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isTurn) {
                                AnimatedDiceButton(
                                    value = displayedDice,
                                    isRolling = isDiceRolling,
                                    enabled = canAct && !state.diceRolled,
                                    accentColor = pc.color,
                                    size = 42.dp,
                                    onClick = onRollDice
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .clip(CircleShape)
                                        .background(pc.color.copy(alpha = 0.35f))
                                )
                            }
                        }
                        // 4 mini progress pips (match screenshot green/yellow indicator strip)
                        Row(horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Lv${(seatIndex + 1)}",
                                fontSize = 8.sp,
                                color = RoyalGold200,
                                fontWeight = FontWeight.Bold
                            )
                            repeat(4) { i ->
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(if (i < homeCount) Color(0xFF4ADE80) else Color(0xFF0A2454))
                                        .border(0.6.dp, Color.White.copy(alpha = 0.7f), CircleShape)
                                )
                            }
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
}
