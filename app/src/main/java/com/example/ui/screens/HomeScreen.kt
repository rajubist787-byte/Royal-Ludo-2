package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import kotlinx.coroutines.delay
import com.example.data.AppNotification
import com.example.data.LocalizedStrings
import com.example.data.MatchEconomy
import com.example.data.PaymentRegions
import com.example.data.UserProfile
import com.example.game.GameMode
import com.example.ui.components.RoyalAvatar
import com.example.ui.components.RoyalCard
import com.example.ui.components.RoyalGoldButton
import com.example.ui.components.formatCoins
import com.example.ui.theme.DangerCrimson
import com.example.ui.theme.LudoBlue
import com.example.ui.theme.LudoBlueDark
import com.example.ui.theme.LudoGreen
import com.example.ui.theme.LudoGreenDark
import com.example.ui.theme.LudoRed
import com.example.ui.theme.LudoRedDark
import com.example.ui.theme.LudoYellow
import com.example.ui.theme.LudoYellowDark
import com.example.ui.theme.RoyalGold200
import com.example.ui.theme.RoyalGold300
import com.example.ui.theme.RoyalGold400
import com.example.ui.theme.RoyalGold600
import com.example.ui.theme.RoyalNavy850
import com.example.ui.theme.RoyalNavy900
import com.example.ui.theme.RoyalNavy950
import com.example.ui.theme.SuccessEmerald

/**
 * Ludo King inspired Royal Lobby Dashboard:
 * - Compact royal HUD top bar (Avatar, Coin pill with '+', Settings, Alerts, Admin)
 * - Centered glowing Royal Ludo crown emblem & live online badge
 * - Iconic 2x2 glossy beveled 3D mode tiles (Online, Friends, Computer, Pass N Play)
 * - Bottom quick-reward strip (Daily Chest, Leaderboard, Rooms)
 */
@Composable
fun HomeScreen(
    profile: UserProfile,
    strings: LocalizedStrings,
    onlineCount: Int,
    notifications: List<AppNotification>,
    isAdmin: Boolean,
    canClaimDaily: Boolean,
    onStartOffline: (GameMode, Int, Long) -> Unit,
    onQuickOnline: (Long) -> Unit,
    onStartOnlineMatch: (playerCount: Int, entryFee: Long) -> Unit,
    onOpenRooms: () -> Unit,
    onOpenRanks: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAdmin: () -> Unit,
    onClaimDaily: () -> Unit,
    onMarkNotificationsRead: () -> Unit,
    onStartSnakeLadder: (playerCount: Int, entryFee: Long) -> Unit,
    onOpenWallet: () -> Unit,
    onCreateRoom: (mode: String, maxPlayers: Int, entryFee: Long, publicRoom: Boolean) -> Unit,
    onJoinCode: (String) -> Unit,
    country: String = PaymentRegions.COUNTRY_NEPAL,
    onCountryChange: (String) -> Unit = {}
) {
    var setupMode by remember { mutableStateOf<GameMode?>(null) }
    var showOnlineSetup by remember { mutableStateOf(false) }
    var onlineSearching by remember { mutableStateOf(false) }
    var onlinePlayers by remember { mutableIntStateOf(2) }
    var onlineFee by remember { mutableLongStateOf(20L) }
    var showSnakeSetup by remember { mutableStateOf(false) }
    var snakeSearching by remember { mutableStateOf(false) }
    var snakePlayers by remember { mutableIntStateOf(2) }
    var snakeFee by remember { mutableLongStateOf(50L) }
    var showFriendsDialog by remember { mutableStateOf(false) }
    var showNotifications by remember { mutableStateOf(false) }
    val unreadCount = notifications.count { it.unread }

    val pulse = rememberInfiniteTransition(label = "lobby_pulse")
    val crownScale by pulse.animateFloat(
        initialValue = 1f,
        targetValue = 1.045f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "crown_scale"
    )
    val giftBounce by pulse.animateFloat(
        initialValue = 1f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(680, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "gift_bounce"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(Color(0xFF1A2F63), RoyalNavy900, RoyalNavy950),
                    radius = 1350f
                )
            ),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp),
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // ---------- 1. LUDO KING STYLE TOP HUD BAR ----------
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // Left: Player Avatar Pill
                    Surface(
                        onClick = onOpenProfile,
                        shape = RoundedCornerShape(50),
                        color = RoyalNavy850.copy(alpha = 0.92f),
                        border = BorderStroke(1.5.dp, RoyalGold400.copy(alpha = 0.7f)),
                        modifier = Modifier.testTag("hud_profile_pill")
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 4.dp, end = 12.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RoyalAvatar(avatarId = profile.avatarId.toInt(), size = 38.dp, borderWidth = 2.dp)
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = profile.username,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.widthIn(max = 90.dp)
                                )
                                Text(
                                    text = "LV ${(profile.totalMatches / 3L) + 1L}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = RoyalGold300
                                )
                            }
                        }
                    }

                    // Center: Ludo King style Coin Bar with '+' button (opens Deposit/Withdraw Wallet)
                    Surface(
                        onClick = onOpenWallet,
                        shape = RoundedCornerShape(50),
                        color = Color(0xFF0A142C),
                        border = BorderStroke(1.5.dp, RoyalGold400),
                        modifier = Modifier.testTag("coin_balance_pill")
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(Brush.linearGradient(listOf(RoyalGold200, RoyalGold600))),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (country == PaymentRegions.COUNTRY_INDIA) "₹" else "रु",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = RoyalNavy950
                                )
                            }
                            Text(
                                text = PaymentRegions.formatLocalFromCoins(country, profile.coins),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = RoyalGold200,
                                maxLines = 1
                            )
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(Brush.verticalGradient(listOf(LudoGreen, LudoGreenDark)))
                                    .border(1.dp, Color.White.copy(alpha = 0.7f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = "Get coins", tint = Color.White, modifier = Modifier.size(16.dp))
                            }
                        }
                    }

                    // Right: Alerts + Settings
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (isAdmin) {
                            IconButton(onClick = onOpenAdmin, modifier = Modifier.testTag("open_admin_button")) {
                                Icon(Icons.Rounded.AdminPanelSettings, contentDescription = strings.adminPanel, tint = RoyalGold400)
                            }
                        }
                        IconButton(onClick = { showNotifications = true }, modifier = Modifier.testTag("notifications_button")) {
                            Box {
                                Icon(Icons.Rounded.Notifications, contentDescription = "Notifications", tint = RoyalGold200)
                                if (unreadCount > 0) {
                                    Box(
                                        modifier = Modifier
                                            .size(9.dp)
                                            .align(Alignment.TopEnd)
                                            .clip(CircleShape)
                                            .background(LudoRed)
                                    )
                                }
                            }
                        }
                        IconButton(onClick = onOpenSettings, modifier = Modifier.testTag("hud_settings_button")) {
                            Icon(Icons.Rounded.Settings, contentDescription = strings.settings, tint = RoyalGold200)
                        }
                    }
                }
            }

            // ---------- 2. CENTERED LUDO KING CROWN LOGO & ONLINE BADGE ----------
            item {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(top = 2.dp, bottom = 2.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        // Subtle glowing gold halo behind crest
                        Box(
                            modifier = Modifier
                                .size(126.dp)
                                .scale(crownScale)
                                .clip(CircleShape)
                                .background(
                                    Brush.radialGradient(
                                        colors = listOf(RoyalGold400.copy(alpha = 0.42f), Color.Transparent)
                                    )
                                )
                        )
                        Box(
                            modifier = Modifier
                                .size(98.dp)
                                .scale(crownScale)
                                .shadow(18.dp, CircleShape, ambientColor = RoyalGold400, spotColor = RoyalGold400)
                                .clip(CircleShape)
                                .border(
                                    width = 3.dp,
                                    brush = Brush.linearGradient(listOf(RoyalGold200, RoyalGold400, RoyalGold600)),
                                    shape = CircleShape
                                )
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_royal_crown_crest),
                                contentDescription = "Royal Ludo Crest",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    Text(
                        text = "ROYAL LUDO",
                        style = MaterialTheme.typography.displayLarge.copy(
                            color = RoyalGold300,
                            fontSize = 34.sp,
                            letterSpacing = 2.5.sp
                        ),
                        textAlign = TextAlign.Center
                    )

                    Spacer(Modifier.height(6.dp))

                    // Live 4-color star divider + Online pill
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(LudoRed, LudoGreen, LudoYellow, LudoBlue).forEach { c ->
                            Box(
                                Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(c)
                                    .border(1.dp, Color.White.copy(alpha = 0.7f), CircleShape)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = RoyalNavy850,
                            border = BorderStroke(1.dp, SuccessEmerald.copy(alpha = 0.65f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Box(Modifier.size(7.dp).clip(CircleShape).background(SuccessEmerald))
                                Text(
                                    text = "$onlineCount ${strings.onlinePlayers}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }

            // ---------- 3. ICONIC 2x2 GLOSSY LUDO KING MODE TILES ----------
            item {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        LudoKingModeTile(
                            title = "PLAY\nONLINE",
                            badgeText = "LIVE",
                            icon = Icons.Rounded.Public,
                            topColor = Color(0xFF3B82F6),
                            bottomColor = Color(0xFF1D4ED8),
                            rimColor = Color(0xFF93C5FD),
                            onClick = { showOnlineSetup = true },
                            modifier = Modifier.weight(1f).testTag("mode_online_card")
                        )
                        LudoKingModeTile(
                            title = "PLAY WITH\nFRIENDS",
                            badgeText = "CODE",
                            icon = Icons.Rounded.Groups,
                            topColor = Color(0xFF10B981),
                            bottomColor = Color(0xFF047857),
                            rimColor = Color(0xFF6EE7B7),
                            onClick = { showFriendsDialog = true },
                            modifier = Modifier.weight(1f).testTag("mode_friends_card")
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        LudoKingModeTile(
                            title = "VS\nCOMPUTER",
                            badgeText = "AI BOT",
                            icon = Icons.Rounded.SmartToy,
                            topColor = Color(0xFFEF4444),
                            bottomColor = Color(0xFFB91C1C),
                            rimColor = Color(0xFFFCA5A5),
                            onClick = { setupMode = GameMode.COMPUTER },
                            modifier = Modifier.weight(1f).testTag("mode_computer_card")
                        )
                        LudoKingModeTile(
                            title = "PASS N\nPLAY",
                            badgeText = "2–4 P",
                            icon = Icons.Rounded.Person,
                            topColor = Color(0xFFF59E0B),
                            bottomColor = Color(0xFFB45309),
                            rimColor = Color(0xFFFDE68A),
                            onClick = { setupMode = GameMode.LOCAL },
                            modifier = Modifier.weight(1f).testTag("mode_local_card")
                        )
                    }
                    // Iconic Ludo King companion game: Snakes & Ladders banner tile
                    SnakeLadderLobbyTile(
                        onClick = { showSnakeSetup = true },
                        modifier = Modifier.fillMaxWidth().testTag("mode_snake_ladder_card")
                    )
                }
            }

            // ---------- 4. QUICK PLAY BUTTON ----------
            item {
                RoyalGoldButton(
                    text = strings.playNow.uppercase(),
                    icon = Icons.Rounded.PlayArrow,
                    shimmer = true,
                    onClick = { setupMode = GameMode.COMPUTER },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .testTag("play_now_button")
                )
            }

            // ---------- 5. LUDO KING BOTTOM DOCK: DAILY REWARD, LEADERBOARD, ROOMS ----------
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Daily Treasure Chest button
                    LobbyShortcutCard(
                        title = if (canClaimDaily) "CLAIM GIFT" else "STREAK D${profile.dailyStreak}",
                        subtitle = if (canClaimDaily) "Free Coins!" else "Claimed",
                        icon = Icons.Rounded.CardGiftcard,
                        accent = if (canClaimDaily) RoyalGold300 else Color(0xFF94A3B8),
                        badgeDot = canClaimDaily,
                        scaleEffect = if (canClaimDaily) giftBounce else 1f,
                        onClick = if (canClaimDaily) onClaimDaily else onOpenProfile,
                        modifier = Modifier.weight(1f).testTag("daily_reward_card")
                    )
                    LobbyShortcutCard(
                        title = "RANKS",
                        subtitle = "Top Kings",
                        icon = Icons.Rounded.EmojiEvents,
                        accent = RoyalGold400,
                        onClick = onOpenRanks,
                        modifier = Modifier.weight(1f)
                    )
                    LobbyShortcutCard(
                        title = "ROOMS",
                        subtitle = "Join Code",
                        icon = Icons.Rounded.Star,
                        accent = LudoBlue,
                        onClick = onOpenRooms,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // ---------- 6. COMPACT TREASURE BANNER ----------
            item {
                Surface(
                    onClick = if (canClaimDaily) onClaimDaily else onOpenProfile,
                    shape = RoundedCornerShape(18.dp),
                    color = RoyalNavy850,
                    border = BorderStroke(1.dp, RoyalGold400.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_daily_treasure),
                            contentDescription = strings.dailyRewards,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(60.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .border(1.dp, RoyalGold400.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.dailyRewards.uppercase(),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold, letterSpacing = 0.6.sp),
                                color = RoyalGold300
                            )
                            Text(
                                text = if (canClaimDaily) "Tap to unlock Day ${(profile.dailyStreak % 7L) + 1L} bonus coins!"
                                else "Streak Day ${profile.dailyStreak} active • Come back tomorrow.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFB7C3DF),
                                maxLines = 2
                            )
                        }
                        if (canClaimDaily) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = RoyalGold400
                            ) {
                                Text(
                                    text = "OPEN",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = RoyalNavy950,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (setupMode != null) {
        MatchSetupDialog(
            mode = setupMode!!,
            currentCoins = profile.coins,
            country = country,
            onCountryChange = onCountryChange,
            onDismiss = { setupMode = null },
            onOpenWallet = {
                setupMode = null
                onOpenWallet()
            },
            onStart = { players, fee ->
                val chosen = setupMode!!
                setupMode = null
                onStartOffline(chosen, players, fee)
            }
        )
    }

    if (showOnlineSetup) {
        OnlineLudoSetupDialog(
            currentCoins = profile.coins,
            country = country,
            onDismiss = { showOnlineSetup = false },
            onStartSearch = { players, fee ->
                showOnlineSetup = false
                onlinePlayers = players
                onlineFee = fee
                onlineSearching = true
            }
        )
    }

    if (onlineSearching) {
        AlertDialog(
            onDismissRequest = {},
            title = { Text("Finding Opponents...", color = RoyalGold400) },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    CircularProgressIndicator(color = RoyalGold400)
                    Text("Connecting to live Royal Ludo table...", style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
                    Text("• Rahul Sharma 🇮🇳 (Joined)\n• Maya Thapa 🇳🇵 (Joined)\n• Rohit Verma 🇮🇳 (Joined)", style = MaterialTheme.typography.bodySmall, color = RoyalGold200, textAlign = TextAlign.Center)
                }
            },
            confirmButton = {}
        )
        LaunchedEffect(Unit) {
            delay(2500L)
            onlineSearching = false
            onStartOnlineMatch(onlinePlayers, onlineFee)
        }
    }

    if (showSnakeSetup) {
        SnakeLadderSetupDialog(
            currentCoins = profile.coins,
            country = country,
            onDismiss = { showSnakeSetup = false },
            onStartSearch = { players, fee ->
                showSnakeSetup = false
                snakePlayers = players
                snakeFee = fee
                snakeSearching = true
            }
        )
    }

    if (snakeSearching) {
        AlertDialog(
            onDismissRequest = {},
            title = { Text("Finding Opponents...", color = RoyalGold400) },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    CircularProgressIndicator(color = RoyalGold400)
                    Text("Searching for online players (Snakes & Ladders)...", style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
                    Text("• Rahul Sharma (Ready)\n• Maya Thapa (Ready)\n• Rohit Verma (Ready)", style = MaterialTheme.typography.bodySmall, color = RoyalGold200, textAlign = TextAlign.Center)
                }
            },
            confirmButton = {}
        )
        LaunchedEffect(Unit) {
            delay(2500L)
            snakeSearching = false
            onStartSnakeLadder(snakePlayers, snakeFee)
        }
    }

    if (showFriendsDialog) {
        FriendsRoomQuickDialog(
            currentCoins = profile.coins,
            country = country,
            onCountryChange = onCountryChange,
            onDismiss = { showFriendsDialog = false },
            onOpenWallet = {
                showFriendsDialog = false
                onOpenWallet()
            },
            onCreate = { players, fee ->
                showFriendsDialog = false
                onCreateRoom("PRIVATE", players, fee, false)
            },
            onJoin = { code ->
                showFriendsDialog = false
                onJoinCode(code)
            },
            onOpenLobby = {
                showFriendsDialog = false
                onOpenRooms()
            }
        )
    }

    if (showNotifications) {
        AlertDialog(
            onDismissRequest = {
                showNotifications = false
                onMarkNotificationsRead()
            },
            title = { Text("Notifications", style = MaterialTheme.typography.headlineSmall) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    notifications.take(6).forEach { note ->
                        RoyalCard(borderColor = if (note.unread) RoyalGold400.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)) {
                            Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(note.title, style = MaterialTheme.typography.titleSmall, color = RoyalGold400)
                                    Text(note.timestampLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Spacer(Modifier.height(3.dp))
                                Text(note.body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    showNotifications = false
                    onMarkNotificationsRead()
                }) { Text("Close") }
            }
        )
    }
}

/**
 * Glossy, beveled 3D game-lobby tile modeled after Ludo King's iconic mode buttons.
 */
@Composable
private fun LudoKingModeTile(
    title: String,
    badgeText: String,
    icon: ImageVector,
    topColor: Color,
    bottomColor: Color,
    rimColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(132.dp)
            .shadow(12.dp, RoundedCornerShape(22.dp), ambientColor = bottomColor, spotColor = bottomColor)
            .clip(RoundedCornerShape(22.dp))
            .background(bottomColor.copy(alpha = 0.95f))
            .padding(bottom = 5.dp) // 3D pressed lip thickness
            .clip(RoundedCornerShape(20.dp))
            .background(Brush.verticalGradient(listOf(topColor, bottomColor)))
            .border(
                width = 2.dp,
                brush = Brush.verticalGradient(listOf(rimColor, RoyalGold300.copy(alpha = 0.65f))),
                shape = RoundedCornerShape(20.dp)
            )
            .clickable(onClick = onClick)
    ) {
        // Glossy top specular sheen
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.White.copy(alpha = 0.30f), Color.Transparent)
                    )
                )
        )

        // Small corner tag pill
        Surface(
            shape = RoundedCornerShape(50),
            color = Color.Black.copy(alpha = 0.28f),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.4f)),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(8.dp)
        ) {
            Text(
                text = badgeText,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold, fontSize = 9.sp),
                color = Color.White,
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .shadow(6.dp, CircleShape)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.24f))
                    .border(1.5.dp, Color.White.copy(alpha = 0.72f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title.replace("\n", " "),
                    tint = Color.White,
                    modifier = Modifier.size(30.dp)
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.ExtraBold,
                    lineHeight = 16.sp,
                    letterSpacing = 0.7.sp
                ),
                color = Color.White,
                textAlign = TextAlign.Center,
                maxLines = 2
            )
        }
    }
}

@Composable
private fun LobbyShortcutCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    badgeDot: Boolean = false,
    scaleEffect: Float = 1f,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = RoyalNavy850,
        border = BorderStroke(1.2.dp, accent.copy(alpha = 0.6f)),
        modifier = modifier
    ) {
        Box(modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp)) {
            if (badgeDot) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .align(Alignment.TopEnd)
                        .offset(x = (-2).dp, y = (-4).dp)
                        .clip(CircleShape)
                        .background(LudoRed)
                        .border(1.dp, Color.White, CircleShape)
                )
            }
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accent,
                    modifier = Modifier
                        .size(26.dp)
                        .scale(scaleEffect)
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                    color = Color(0xFF9FB0D1),
                    maxLines = 1
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MatchSetupDialog(
    mode: GameMode,
    currentCoins: Long,
    country: String,
    onCountryChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onOpenWallet: () -> Unit,
    onStart: (Int, Long) -> Unit
) {
    val isComputerMode = mode == GameMode.COMPUTER
    val normCountry = PaymentRegions.normalizeCountry(country)
    val sym = PaymentRegions.symbolFor(normCountry)
    val currency = PaymentRegions.currencyFor(normCountry)
    val minLocal = PaymentRegions.minPaidLocal(normCountry)
    val maxLocal = PaymentRegions.maxPaidLocal(normCountry)

    var players by remember { mutableIntStateOf(4) }
    var feeLocal by remember { mutableLongStateOf(if (isComputerMode) 0L else 20L) }
    var customFeeText by remember { mutableStateOf(if (isComputerMode) "" else "20") }
    val feeOptions = PaymentRegions.paidFeeOptionsFor(normCountry)
    val isFree = isComputerMode && feeLocal == 0L
    val feeCoins = if (isFree) 0L else PaymentRegions.localToCoins(normCountry, feeLocal)
    val isValidFee = isFree || (feeCoins in MatchEconomy.MIN_PAID_ENTRY_FEE..MatchEconomy.MAX_PAID_ENTRY_FEE)
    val potCoins = if (isFree) 0L else feeCoins * players
    val adminCutCoins = MatchEconomy.commissionFor(potCoins)
    val winnerPrizeCoins = MatchEconomy.winnerPrizeFor(potCoins)
    val canAfford = isFree || currentCoins >= feeCoins

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = mode.label,
                style = MaterialTheme.typography.headlineLarge,
                color = RoyalGold400
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    FilterChip(
                        selected = normCountry == PaymentRegions.COUNTRY_NEPAL,
                        onClick = { onCountryChange(PaymentRegions.COUNTRY_NEPAL) },
                        label = { Text("🇳🇵 Nepal (NPR)") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = RoyalGold400,
                            selectedLabelColor = RoyalNavy950
                        ),
                        modifier = Modifier.weight(1f).testTag("match_country_nepal")
                    )
                    FilterChip(
                        selected = normCountry == PaymentRegions.COUNTRY_INDIA,
                        onClick = { onCountryChange(PaymentRegions.COUNTRY_INDIA) },
                        label = { Text("🇮🇳 India (INR)") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = RoyalGold400,
                            selectedLabelColor = RoyalNavy950
                        ),
                        modifier = Modifier.weight(1f).testTag("match_country_india")
                    )
                }
                Text(
                    text = "Balance: ${PaymentRegions.formatLocalFromCoins(normCountry, currentCoins)} $currency (${formatCoins(currentCoins)} Coins)",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (canAfford) SuccessEmerald else DangerCrimson
                )
                Text("Select Players", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(2, 3, 4).forEach { count ->
                        FilterChip(
                            selected = players == count,
                            onClick = { players = count },
                            label = { Text("${count}P") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = RoyalGold400,
                                selectedLabelColor = RoyalNavy950
                            ),
                            modifier = Modifier.testTag("player_count_$count")
                        )
                    }
                }
                Text(
                    text = if (isComputerMode) "Entry Fee (Free or $sym$minLocal–$sym${formatCoins(maxLocal)})" else "Entry Fee ($sym$minLocal–$sym${formatCoins(maxLocal)} $currency)",
                    style = MaterialTheme.typography.titleSmall
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    if (isComputerMode) {
                        FilterChip(
                            selected = feeLocal == 0L,
                            onClick = {
                                feeLocal = 0L
                                customFeeText = ""
                            },
                            label = { Text("Free") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = SuccessEmerald,
                                selectedLabelColor = RoyalNavy950
                            ),
                            modifier = Modifier.testTag("fee_chip_free")
                        )
                    }
                    feeOptions.forEach { optionLocal ->
                        val optCoins = PaymentRegions.localToCoins(normCountry, optionLocal)
                        FilterChip(
                            selected = feeLocal == optionLocal,
                            onClick = {
                                feeLocal = optionLocal
                                customFeeText = optionLocal.toString()
                            },
                            enabled = optCoins <= currentCoins,
                            label = { Text("$sym$optionLocal") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = RoyalGold400,
                                selectedLabelColor = RoyalNavy950
                            ),
                            modifier = Modifier.testTag("fee_chip_$optionLocal")
                        )
                    }
                }
                OutlinedTextField(
                    value = customFeeText,
                    onValueChange = { raw ->
                        val digits = raw.filter { it.isDigit() }.take(6)
                        customFeeText = digits
                        feeLocal = digits.toLongOrNull() ?: 0L
                    },
                    label = { Text(if (isComputerMode) "Custom $currency (blank = Free)" else "Custom $currency (min $sym$minLocal)") },
                    placeholder = { Text("e.g. 20, 100, 500") },
                    prefix = { Text("$sym ") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    isError = !isValidFee && customFeeText.isNotEmpty(),
                    supportingText = {
                        if (!isValidFee && customFeeText.isNotEmpty()) {
                            Text("Enter between $sym$minLocal and $sym${formatCoins(maxLocal)}", color = DangerCrimson)
                        } else if (!isFree && normCountry == PaymentRegions.COUNTRY_INDIA) {
                            Text("Deducts $feeCoins Coins (₹1 INR = 1.6 Coins)", color = RoyalGold200)
                        }
                    },
                    modifier = Modifier.fillMaxWidth().testTag("custom_fee_input")
                )
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = RoyalNavy950.copy(alpha = 0.8f),
                    border = BorderStroke(
                        1.dp,
                        if (isFree) SuccessEmerald.copy(alpha = 0.55f) else RoyalGold400.copy(alpha = 0.4f)
                    )
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        if (isFree) {
                            Text(
                                text = "Free practice vs Computer",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = SuccessEmerald
                            )
                            Text(
                                text = "$sym 0 deducted • 0% fee • Play anytime even with 0 balance",
                                style = MaterialTheme.typography.labelSmall,
                                color = RoyalGold200
                            )
                        } else if (isValidFee) {
                            Text(
                                "Deducted: ${PaymentRegions.formatLocalFromCoins(normCountry, feeCoins)} ($feeCoins Coins)",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = Color.White
                            )
                            Text(
                                "Total Pot ($players×): ${PaymentRegions.formatLocalFromCoins(normCountry, potCoins)} ($potCoins Coins)",
                                style = MaterialTheme.typography.labelSmall,
                                color = RoyalGold200
                            )
                            Text(
                                "Admin Commission (15%): -${PaymentRegions.formatLocalFromCoins(normCountry, adminCutCoins)} (-$adminCutCoins Coins)",
                                style = MaterialTheme.typography.labelSmall,
                                color = DangerCrimson
                            )
                            Text(
                                "Winner Prize (85%): +${PaymentRegions.formatLocalFromCoins(normCountry, winnerPrizeCoins)} (+$winnerPrizeCoins Coins)",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = SuccessEmerald
                            )
                        } else {
                            Text(
                                text = "Minimum paid entry fee is $sym$minLocal $currency (20 Coins).",
                                style = MaterialTheme.typography.labelSmall,
                                color = DangerCrimson
                            )
                        }
                    }
                }
                if (isValidFee && !canAfford) {
                    Text(
                        text = if (isComputerMode) {
                            "Insufficient balance for ${PaymentRegions.formatLocalFromCoins(normCountry, feeCoins)}! Pick Free or deposit."
                        } else {
                            "Insufficient balance! Deposit $currency in Wallet to play."
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = DangerCrimson
                    )
                }
            }
        },
        confirmButton = {
            if (isValidFee && canAfford) {
                RoyalGoldButton(
                    text = if (isFree) "Play Free" else "Start ($sym$feeLocal)",
                    onClick = { onStart(players, if (isFree) 0L else feeCoins) },
                    modifier = Modifier.testTag("start_match_dialog_button")
                )
            } else if (!canAfford && isValidFee) {
                RoyalGoldButton(
                    text = "Deposit $currency",
                    onClick = onOpenWallet,
                    modifier = Modifier.testTag("deposit_required_button")
                )
            } else {
                RoyalGoldButton(
                    text = "Enter $sym$minLocal+",
                    enabled = false,
                    onClick = {},
                    modifier = Modifier.testTag("start_match_dialog_button")
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

/**
 * Glossy emerald-teal Snakes & Ladders banner tile styled to match the Ludo King 2x2 mode grid.
 */
@Composable
private fun SnakeLadderLobbyTile(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(92.dp)
            .shadow(10.dp, RoundedCornerShape(22.dp), ambientColor = Color(0xFF047857), spotColor = Color(0xFF047857))
            .clip(RoundedCornerShape(22.dp))
            .background(Color(0xFF065F46))
            .padding(bottom = 5.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(
                Brush.horizontalGradient(
                    listOf(Color(0xFF059669), Color(0xFF0D9488), Color(0xFF0284C7))
                )
            )
            .border(
                width = 2.dp,
                brush = Brush.verticalGradient(listOf(RoyalGold200, RoyalGold400)),
                shape = RoundedCornerShape(20.dp)
            )
            .clickable(onClick = onClick)
    ) {
        // Glossy top sheen
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp)
                .background(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.28f), Color.Transparent)))
        )

        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Custom mini snake + ladder illustration emblem
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .shadow(6.dp, RoundedCornerShape(14.dp))
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFFFEF3C7))
                    .border(2.dp, RoyalGold400, RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(46.dp)) {
                    val w = size.width
                    val h = size.height
                    // Mini golden wooden ladder
                    drawLine(Color(0xFF92400E), Offset(w * 0.20f, h * 0.88f), Offset(w * 0.42f, h * 0.14f), 5f, StrokeCap.Round)
                    drawLine(Color(0xFF92400E), Offset(w * 0.42f, h * 0.88f), Offset(w * 0.64f, h * 0.14f), 5f, StrokeCap.Round)
                    for (t in listOf(0.28f, 0.46f, 0.64f, 0.80f)) {
                        val lx1 = w * (0.20f + 0.22f * t)
                        val ly = h * (0.88f - 0.74f * t)
                        drawLine(Color(0xFFF59E0B), Offset(lx1, ly), Offset(lx1 + w * 0.22f, ly), 4f, StrokeCap.Round)
                    }
                    // Curved emerald snake
                    val sPath = Path().apply {
                        moveTo(w * 0.74f, h * 0.22f)
                        cubicTo(w * 0.96f, h * 0.40f, w * 0.44f, h * 0.62f, w * 0.76f, h * 0.88f)
                    }
                    drawPath(sPath, Color(0xFF14532D), style = Stroke(width = 11f, cap = StrokeCap.Round))
                    drawPath(sPath, Color(0xFF22C55E), style = Stroke(width = 7f, cap = StrokeCap.Round))
                    drawCircle(Color(0xFF14532D), radius = 8f, center = Offset(w * 0.74f, h * 0.22f))
                    drawCircle(Color(0xFF22C55E), radius = 6f, center = Offset(w * 0.74f, h * 0.22f))
                    drawCircle(Color.White, radius = 2.2f, center = Offset(w * 0.70f, h * 0.19f))
                    drawCircle(Color.Black, radius = 1.1f, center = Offset(w * 0.70f, h * 0.19f))
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "SNAKES & LADDERS",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.sp
                    ),
                    color = Color.White,
                    maxLines = 1
                )
                Text(
                    text = "Classic 1–100 Board  •  vs Bot or 2–4 Players",
                    style = MaterialTheme.typography.labelSmall,
                    color = RoyalGold200,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Surface(
                shape = RoundedCornerShape(50),
                color = RoyalGold300,
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.8f))
            ) {
                Text(
                    text = "PLAY",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = RoyalNavy950,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SnakeLadderSetupDialog(
    currentCoins: Long,
    country: String,
    onDismiss: () -> Unit,
    onStartSearch: (players: Int, entryFee: Long) -> Unit
) {
    val normCountry = PaymentRegions.normalizeCountry(country)
    val sym = PaymentRegions.symbolFor(normCountry)
    val currency = PaymentRegions.currencyFor(normCountry)
    val minLocal = PaymentRegions.minPaidLocal(normCountry)
    val maxLocal = PaymentRegions.maxPaidLocal(normCountry)

    var players by remember { mutableIntStateOf(2) }
    var feeLocal by remember { mutableLongStateOf(50L) }
    var customFeeText by remember { mutableStateOf("50") }
    val feeCoins = PaymentRegions.localToCoins(normCountry, feeLocal)
    val isValidFee = feeCoins in MatchEconomy.MIN_PAID_ENTRY_FEE..MatchEconomy.MAX_PAID_ENTRY_FEE
    val canAfford = isValidFee && currentCoins >= feeCoins

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Snakes & Ladders Match",
                style = MaterialTheme.typography.headlineSmall,
                color = RoyalGold400
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Balance: ${PaymentRegions.formatLocalFromCoins(normCountry, currentCoins)} $currency (${formatCoins(currentCoins)} Coins)",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (canAfford) SuccessEmerald else DangerCrimson
                )

                Text("Select Players", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(2, 3, 4).forEach { count ->
                        FilterChip(
                            selected = players == count,
                            onClick = { players = count },
                            label = { Text("${count}P") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = RoyalGold400,
                                selectedLabelColor = RoyalNavy950
                            ),
                            modifier = Modifier.testTag("snake_players_$count")
                        )
                    }
                }

                Text("Entry Fee ($sym$minLocal–$sym${formatCoins(maxLocal)} $currency)", style = MaterialTheme.typography.titleSmall)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    PaymentRegions.paidFeeOptionsFor(normCountry).forEach { optLocal ->
                        val optCoins = PaymentRegions.localToCoins(normCountry, optLocal)
                        FilterChip(
                            selected = feeLocal == optLocal,
                            onClick = {
                                feeLocal = optLocal
                                customFeeText = optLocal.toString()
                            },
                            enabled = optCoins <= currentCoins,
                            label = { Text("$sym$optLocal") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = RoyalGold400,
                                selectedLabelColor = RoyalNavy950
                            )
                        )
                    }
                }

                OutlinedTextField(
                    value = customFeeText,
                    onValueChange = { raw ->
                        val digits = raw.filter { it.isDigit() }.take(6)
                        customFeeText = digits
                        feeLocal = digits.toLongOrNull() ?: 0L
                    },
                    label = { Text("Custom entry fee ($currency)") },
                    prefix = { Text("$sym ") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    isError = !isValidFee,
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = "System: Win 1 match, lose 2 matches in sequence. Pot: ${PaymentRegions.formatLocalFromCoins(normCountry, feeCoins * players)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = RoyalGold400
                )
            }
        },
        confirmButton = {
            when {
                !isValidFee -> RoyalGoldButton(text = "Enter Valid Fee", enabled = false, onClick = {})
                !canAfford -> RoyalGoldButton(text = "Deposit in Wallet", onClick = onDismiss)
                else -> RoyalGoldButton(
                    text = "Find Match ($sym$feeLocal)",
                    onClick = { onStartSearch(players, feeCoins) },
                    modifier = Modifier.testTag("snake_start_button")
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OnlineLudoSetupDialog(
    currentCoins: Long,
    country: String,
    onDismiss: () -> Unit,
    onStartSearch: (players: Int, entryFee: Long) -> Unit
) {
    val normCountry = PaymentRegions.normalizeCountry(country)
    val sym = PaymentRegions.symbolFor(normCountry)
    val currency = PaymentRegions.currencyFor(normCountry)
    val minLocal = PaymentRegions.minPaidLocal(normCountry)
    val maxLocal = PaymentRegions.maxPaidLocal(normCountry)

    var players by remember { mutableIntStateOf(2) }
    var feeLocal by remember { mutableLongStateOf(20L) }
    var customFeeText by remember { mutableStateOf("20") }
    val feeCoins = PaymentRegions.localToCoins(normCountry, feeLocal)
    val isValidFee = feeCoins in MatchEconomy.MIN_PAID_ENTRY_FEE..MatchEconomy.MAX_PAID_ENTRY_FEE
    val canAfford = isValidFee && currentCoins >= feeCoins
    val potCoins = if (isValidFee) feeCoins * players else 0L
    val adminCut = MatchEconomy.commissionFor(potCoins)
    val winnerPrize = MatchEconomy.winnerPrizeFor(potCoins)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Play Online Ludo",
                style = MaterialTheme.typography.headlineSmall,
                color = RoyalGold400
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Balance: ${PaymentRegions.formatLocalFromCoins(normCountry, currentCoins)} $currency (${formatCoins(currentCoins)} Coins)",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (canAfford) SuccessEmerald else DangerCrimson
                )

                Text("Players", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(2, 4).forEach { count ->
                        FilterChip(
                            selected = players == count,
                            onClick = { players = count },
                            label = { Text("${count}P") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = RoyalGold400,
                                selectedLabelColor = RoyalNavy950
                            )
                        )
                    }
                }

                Text("Entry Fee ($sym$minLocal–$sym${formatCoins(maxLocal)} $currency)", style = MaterialTheme.typography.titleSmall)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    PaymentRegions.paidFeeOptionsFor(normCountry).forEach { optLocal ->
                        val optCoins = PaymentRegions.localToCoins(normCountry, optLocal)
                        FilterChip(
                            selected = feeLocal == optLocal,
                            onClick = {
                                feeLocal = optLocal
                                customFeeText = optLocal.toString()
                            },
                            enabled = optCoins <= currentCoins,
                            label = { Text("$sym$optLocal") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = RoyalGold400,
                                selectedLabelColor = RoyalNavy950
                            )
                        )
                    }
                }

                OutlinedTextField(
                    value = customFeeText,
                    onValueChange = { raw ->
                        val digits = raw.filter { it.isDigit() }.take(6)
                        customFeeText = digits
                        feeLocal = digits.toLongOrNull() ?: 0L
                    },
                    label = { Text("Custom entry fee ($currency)") },
                    prefix = { Text("$sym ") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    isError = !isValidFee,
                    modifier = Modifier.fillMaxWidth()
                )

                if (isValidFee) {
                    Text(
                        text = "Total Pot: ${PaymentRegions.formatLocalFromCoins(normCountry, potCoins)} • 15% Fee: ${PaymentRegions.formatLocalFromCoins(normCountry, adminCut)} • Winner (85%): ${PaymentRegions.formatLocalFromCoins(normCountry, winnerPrize)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = SuccessEmerald
                    )
                }
            }
        },
        confirmButton = {
            when {
                !isValidFee -> RoyalGoldButton(text = "Enter Valid Fee", enabled = false, onClick = {})
                !canAfford -> RoyalGoldButton(text = "Deposit in Wallet", onClick = onDismiss)
                else -> RoyalGoldButton(
                    text = "Find Match ($sym$feeLocal)",
                    onClick = { onStartSearch(players, feeCoins) },
                    modifier = Modifier.testTag("online_start_button")
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FriendsRoomQuickDialog(
    currentCoins: Long,
    country: String,
    onCountryChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onOpenWallet: () -> Unit,
    onCreate: (players: Int, entryFee: Long) -> Unit,
    onJoin: (code: String) -> Unit,
    onOpenLobby: () -> Unit
) {
    val normCountry = PaymentRegions.normalizeCountry(country)
    val sym = PaymentRegions.symbolFor(normCountry)
    val currency = PaymentRegions.currencyFor(normCountry)
    val minLocal = PaymentRegions.minPaidLocal(normCountry)
    val maxLocal = PaymentRegions.maxPaidLocal(normCountry)

    var joinTab by remember { mutableStateOf(false) }
    var players by remember { mutableIntStateOf(2) }
    var feeLocal by remember { mutableLongStateOf(20L) }
    var customFeeText by remember { mutableStateOf("20") }
    var code by remember { mutableStateOf("") }
    val feeCoins = PaymentRegions.localToCoins(normCountry, feeLocal)
    val isValidFee = feeCoins in MatchEconomy.MIN_PAID_ENTRY_FEE..MatchEconomy.MAX_PAID_ENTRY_FEE
    val potCoins = if (isValidFee) feeCoins * players else 0L
    val adminCutCoins = MatchEconomy.commissionFor(potCoins)
    val winnerPrizeCoins = MatchEconomy.winnerPrizeFor(potCoins)
    val canAfford = isValidFee && currentCoins >= feeCoins

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Friends Room Code", color = RoyalGold400, style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    FilterChip(
                        selected = normCountry == PaymentRegions.COUNTRY_NEPAL,
                        onClick = { onCountryChange(PaymentRegions.COUNTRY_NEPAL) },
                        label = { Text("🇳🇵 NPR") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = RoyalGold400,
                            selectedLabelColor = RoyalNavy950
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = normCountry == PaymentRegions.COUNTRY_INDIA,
                        onClick = { onCountryChange(PaymentRegions.COUNTRY_INDIA) },
                        label = { Text("🇮🇳 INR") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = RoyalGold400,
                            selectedLabelColor = RoyalNavy950
                        ),
                        modifier = Modifier.weight(1f)
                    )
                }
                Text(
                    text = "Balance: ${PaymentRegions.formatLocalFromCoins(normCountry, currentCoins)} $currency (${formatCoins(currentCoins)} Coins)",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (canAfford || joinTab) SuccessEmerald else DangerCrimson
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !joinTab,
                        onClick = { joinTab = false },
                        label = { Text("Create Code") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = RoyalGold400,
                            selectedLabelColor = RoyalNavy950
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = joinTab,
                        onClick = { joinTab = true },
                        label = { Text("Join Code") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = RoyalGold400,
                            selectedLabelColor = RoyalNavy950
                        ),
                        modifier = Modifier.weight(1f)
                    )
                }

                if (!joinTab) {
                    Text("Players", style = MaterialTheme.typography.titleSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(2, 3, 4).forEach { count ->
                            FilterChip(
                                selected = players == count,
                                onClick = { players = count },
                                label = { Text("${count}P") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = RoyalGold400,
                                    selectedLabelColor = RoyalNavy950
                                )
                            )
                        }
                    }
                    Text("Entry Fee ($sym$minLocal–$sym${formatCoins(maxLocal)} $currency)", style = MaterialTheme.typography.titleSmall)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        PaymentRegions.paidFeeOptionsFor(normCountry).forEach { optLocal ->
                            val optCoins = PaymentRegions.localToCoins(normCountry, optLocal)
                            FilterChip(
                                selected = feeLocal == optLocal,
                                onClick = {
                                    feeLocal = optLocal
                                    customFeeText = optLocal.toString()
                                },
                                enabled = optCoins <= currentCoins,
                                label = { Text("$sym$optLocal") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = RoyalGold400,
                                    selectedLabelColor = RoyalNavy950
                                )
                            )
                        }
                    }
                    OutlinedTextField(
                        value = customFeeText,
                        onValueChange = { raw ->
                            val digits = raw.filter { it.isDigit() }.take(6)
                            customFeeText = digits
                            feeLocal = digits.toLongOrNull() ?: 0L
                        },
                        label = { Text("Custom entry fee ($currency, min $sym$minLocal)") },
                        placeholder = { Text("e.g. 20, 100, 500") },
                        prefix = { Text("$sym ") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        isError = !isValidFee,
                        supportingText = {
                            if (!isValidFee) {
                                Text("Enter between $sym$minLocal and $sym${formatCoins(maxLocal)}", color = DangerCrimson)
                            } else if (normCountry == PaymentRegions.COUNTRY_INDIA) {
                                Text("Deducts $feeCoins Coins (₹1 INR = 1.6 Coins)", color = RoyalGold200)
                            }
                        },
                        modifier = Modifier.fillMaxWidth().testTag("quick_custom_fee_input")
                    )
                    if (isValidFee) {
                        Text(
                            text = "Pot ${PaymentRegions.formatLocalFromCoins(normCountry, potCoins)}  •  15% Fee: ${PaymentRegions.formatLocalFromCoins(normCountry, adminCutCoins)}  •  Win: ${PaymentRegions.formatLocalFromCoins(normCountry, winnerPrizeCoins)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = RoyalGold300
                        )
                    }
                } else {
                    Text("Enter friend's 6-character code", style = MaterialTheme.typography.titleSmall)
                    OutlinedTextField(
                        value = code,
                        onValueChange = { code = it.uppercase().filter { ch -> ch.isLetterOrDigit() }.take(6) },
                        placeholder = { Text("e.g. RL8K2P") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("quick_join_code_input")
                    )
                }
            }
        },
        confirmButton = {
            when {
                !joinTab && !isValidFee -> RoyalGoldButton(text = "Enter $sym$minLocal+", enabled = false, onClick = {})
                !joinTab && !canAfford -> RoyalGoldButton(text = "Deposit", onClick = onOpenWallet)
                !joinTab -> RoyalGoldButton(text = "Create ($sym$feeLocal)", onClick = { onCreate(players, feeCoins) })
                else -> RoyalGoldButton(text = "Join Room", enabled = code.length == 6, onClick = { onJoin(code) })
            }
        },
        dismissButton = {
            TextButton(onClick = onOpenLobby) { Text("All Rooms") }
        }
    )
}


