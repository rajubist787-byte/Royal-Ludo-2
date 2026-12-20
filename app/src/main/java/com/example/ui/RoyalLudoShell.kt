package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AppStrings
import com.example.data.MatchEconomy
import com.example.data.PaymentRegions
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.signOutUser
import com.example.ui.components.RoyalCard
import com.example.ui.components.RoyalGoldButton
import com.example.ui.screens.AdminScreen
import com.example.ui.screens.GameScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.RanksScreen
import com.example.ui.screens.RoomsScreen
import com.example.ui.screens.SnakeLadderScreen
import com.example.ui.screens.WaitingRoomScreen
import com.example.ui.screens.WalletScreen
import com.example.ui.theme.RoyalGold400
import com.example.ui.theme.RoyalNavy950
import com.example.viewmodel.RoyalLudoViewModel

private data class NavTab(val label: String, val icon: ImageVector)

@Composable
fun RoyalLudoShell(viewModel: RoyalLudoViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val transactionsState by viewModel.transactionsState.collectAsStateWithLifecycle()
    val matchesState by viewModel.matchesState.collectAsStateWithLifecycle()
    val leaderboardState by viewModel.leaderboardState.collectAsStateWithLifecycle()
    val publicRoomsState by viewModel.publicRoomsState.collectAsStateWithLifecycle()
    val myRoomsState by viewModel.myRoomsState.collectAsStateWithLifecycle()

    val gameState by viewModel.gameState.collectAsStateWithLifecycle()
    val activeRoom by viewModel.activeRoom.collectAsStateWithLifecycle()
    val roomMessages by viewModel.roomMessages.collectAsStateWithLifecycle()
    val localChat by viewModel.localChat.collectAsStateWithLifecycle()
    val isDiceRolling by viewModel.isDiceRolling.collectAsStateWithLifecycle()
    val rollingValue by viewModel.rollingDisplayValue.collectAsStateWithLifecycle()
    val inGame by viewModel.inGameScreen.collectAsStateWithLifecycle()
    val inWaitingRoom by viewModel.inWaitingRoom.collectAsStateWithLifecycle()
    val inSnakeScreen by viewModel.inSnakeScreen.collectAsStateWithLifecycle()
    val snakeState by viewModel.snakeState.collectAsStateWithLifecycle()
    val snakeVisualPositions by viewModel.snakeVisualPositions.collectAsStateWithLifecycle()
    val isSnakeAnimating by viewModel.isSnakeAnimating.collectAsStateWithLifecycle()
    val toast by viewModel.toastMessage.collectAsStateWithLifecycle()
    val rewardPopup by viewModel.rewardPopupCoins.collectAsStateWithLifecycle()
    val reactions by viewModel.floatingReactions.collectAsStateWithLifecycle()
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

    val adminUsers by viewModel.adminUsers.collectAsStateWithLifecycle()
    val adminReports by viewModel.adminReports.collectAsStateWithLifecycle()
    val adminRooms by viewModel.adminRooms.collectAsStateWithLifecycle()
    val adminWalletRequests by viewModel.adminWalletRequests.collectAsStateWithLifecycle()
    val adminCommissions by viewModel.adminCommissions.collectAsStateWithLifecycle()
    val walletRequestsState by viewModel.walletRequestsState.collectAsStateWithLifecycle()

    var currentTab by remember { mutableIntStateOf(0) }
    var showAdmin by remember { mutableStateOf(false) }
    var showWallet by remember { mutableStateOf(false) }

    LaunchedEffect(toast) {
        if (toast != null) {
            snackbarHostState.showSnackbar(toast!!)
            viewModel.clearToast()
        }
    }

    val strings = AppStrings.forLang(settings.language)
    val tabs = listOf(
        NavTab(strings.home, Icons.Rounded.Home),
        NavTab(strings.rooms, Icons.Rounded.Groups),
        NavTab(strings.ranks, Icons.Rounded.EmojiEvents),
        NavTab(strings.profile, Icons.Rounded.Person)
    )

    val profile = (profileState as? UiState.Success)?.data
        ?: UserProfile(userId = viewModel.currentUserId, username = "RoyalPlayer", country = settings.country)
    val activeCountry = PaymentRegions.normalizeCountry(
        (profileState as? UiState.Success)?.data?.country ?: settings.country
    )
    val epochDay = System.currentTimeMillis() / 86_400_000L
    val canClaimDaily = profile.lastDailyClaimDay < epochDay
    val leaderboardCount = (leaderboardState as? UiState.Success)?.data?.size ?: 0
    val onlineCount = maxOf(1, leaderboardCount, (publicRoomsState as? UiState.Success)?.data?.sumOf { it.memberUids.size } ?: 1)

    // Full-screen Game Overlay
    if (inGame && gameState != null) {
        val state = gameState!!
        val validMoves = viewModel.validMovesForCurrentTurn()
        GameScreen(
            state = state,
            validTokenIndices = validMoves,
            canAct = viewModel.canCurrentUserAct(),
            isDiceRolling = isDiceRolling,
            rollingDisplayValue = rollingValue,
            soundEnabled = settings.soundEnabled,
            musicEnabled = settings.musicEnabled,
            chatMessages = if (activeRoom != null) roomMessages else localChat,
            floatingReactions = reactions,
            onRollDice = { viewModel.rollDice() },
            onMoveToken = { seat, tok -> viewModel.moveToken(seat, tok) },
            onSendChat = { text, kind -> viewModel.sendChat(text, kind) },
            onToggleSound = { viewModel.toggleSound(!settings.soundEnabled) },
            onToggleMusic = { viewModel.toggleMusic(!settings.musicEnabled) },
            onPlayAgain = {
                if (activeRoom != null) {
                    viewModel.exitRoomOrGame()
                    currentTab = 1
                } else {
                    val rematchFee = if (state.mode == com.example.game.GameMode.COMPUTER && state.entryFee == 0L) {
                        0L
                    } else {
                        state.entryFee.coerceAtLeast(MatchEconomy.MIN_PAID_ENTRY_FEE)
                    }
                    viewModel.startOfflineMatch(state.mode, state.activePlayerCount, rematchFee)
                }
            },
            onExit = { viewModel.exitRoomOrGame() },
            country = activeCountry
        )
        RewardBurstDialog(rewardPopup, activeCountry) { viewModel.dismissRewardPopup() }
        return
    }

    // Full-screen Snakes & Ladders Overlay
    if (inSnakeScreen && snakeState != null) {
        val state = snakeState!!
        SnakeLadderScreen(
            state = state,
            visualPositions = snakeVisualPositions,
            canAct = viewModel.canCurrentUserActSnake(),
            isDiceRolling = isDiceRolling,
            isAnimatingMove = isSnakeAnimating,
            rollingDisplayValue = rollingValue,
            soundEnabled = settings.soundEnabled,
            musicEnabled = settings.musicEnabled,
            onRollDice = { viewModel.rollSnakeDice() },
            onToggleSound = { viewModel.toggleSound(!settings.soundEnabled) },
            onToggleMusic = { viewModel.toggleMusic(!settings.musicEnabled) },
            onPlayAgain = { viewModel.startSnakeLadder(state.playerCount, state.entryFee) },
            onExit = { viewModel.exitSnakeLadder() }
        )
        RewardBurstDialog(rewardPopup, activeCountry) { viewModel.dismissRewardPopup() }
        return
    }

    // Waiting Room Overlay
    if (inWaitingRoom && activeRoom != null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            WaitingRoomScreen(
                room = activeRoom!!,
                currentUserId = viewModel.currentUserId,
                country = activeCountry,
                onToggleReady = { viewModel.toggleReadyInRoom() },
                onAddBot = { viewModel.addBotToRoom() },
                onStartMatch = { viewModel.startMultiplayerMatch() },
                onExit = { viewModel.exitRoomOrGame() }
            )
        }
        return
    }

    // Main Scaffold with Bottom Navigation Bar
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            if (!showAdmin && !showWallet) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    windowInsets = WindowInsets.navigationBars
                ) {
                    tabs.forEachIndexed { index, tab ->
                        NavigationBarItem(
                            selected = currentTab == index,
                            onClick = { currentTab = index },
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = { Text(tab.label, maxLines = 1) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = RoyalNavy950,
                                selectedTextColor = RoyalGold400,
                                indicatorColor = RoyalGold400,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when {
                showAdmin -> AdminScreen(
                    isAdmin = viewModel.isAdmin,
                    users = adminUsers,
                    rooms = adminRooms,
                    reports = adminReports,
                    walletRequests = adminWalletRequests,
                    commissions = adminCommissions,
                    onStartObservers = { viewModel.startAdminObservers() },
                    onAdjustCoins = { u, d -> viewModel.adminAdjustCoins(u, d) },
                    onResolveReport = { viewModel.resolveReport(it) },
                    onReviewWalletRequest = { req, approve, note -> viewModel.reviewWalletRequest(req, approve, note) },
                    onRefundRoom = { viewModel.adminRefundRoom(it) },
                    onBack = { showAdmin = false }
                )
                showWallet -> WalletScreen(
                    profile = profile,
                    walletRequestsState = walletRequestsState,
                    isBusy = isBusy,
                    onSubmitRequest = { kind, country, method, amt, acc, ref, ok ->
                        viewModel.submitWalletRequest(kind, country, method, amt, acc, ref, ok)
                    },
                    onBack = { showWallet = false },
                    initialCountry = activeCountry,
                    onCountryChange = { viewModel.setUserCountry(it) }
                )
                profileState is UiState.Loading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(color = RoyalGold400)
                            Spacer(Modifier.height(10.dp))
                            Text("Loading your Royal Profile...", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
                currentTab == 0 -> HomeScreen(
                    profile = profile,
                    strings = strings,
                    onlineCount = onlineCount,
                    notifications = notifications,
                    isAdmin = viewModel.isAdmin,
                    canClaimDaily = canClaimDaily,
                    onStartOffline = { mode, players, fee -> viewModel.startOfflineMatch(mode, players, fee) },
                    onQuickOnline = { fee -> viewModel.quickMatchmaking(fee) },
                    onStartOnlineMatch = { count, fee -> viewModel.startOnlineMatch(count, fee) },
                    onOpenRooms = { currentTab = 1 },
                    onOpenRanks = { currentTab = 2 },
                    onOpenProfile = { currentTab = 3 },
                    onOpenSettings = { currentTab = 3 },
                    onOpenAdmin = { showAdmin = true },
                    onClaimDaily = { viewModel.claimDailyReward() },
                    onMarkNotificationsRead = { viewModel.markAllNotificationsRead() },
                    onStartSnakeLadder = { count, fee -> viewModel.startSnakeLadder(count, fee) },
                    onOpenWallet = { showWallet = true },
                    onCreateRoom = { mode, maxP, fee, pub -> viewModel.createMultiplayerRoom(mode, maxP, fee, pub) },
                    onJoinCode = { viewModel.joinRoomByCode(it) },
                    country = activeCountry,
                    onCountryChange = { viewModel.setUserCountry(it) }
                )
                currentTab == 1 -> RoomsScreen(
                    strings = strings,
                    currentCoins = profile.coins,
                    publicRoomsState = publicRoomsState,
                    myRoomsState = myRoomsState,
                    isBusy = isBusy,
                    onCreateRoom = { mode, maxP, fee, pub -> viewModel.createMultiplayerRoom(mode, maxP, fee, pub) },
                    onJoinCode = { viewModel.joinRoomByCode(it) },
                    onOpenRoom = { viewModel.openRoom(it) },
                    onQuickMatchmaking = { viewModel.quickMatchmaking(it) },
                    onOpenWallet = { showWallet = true },
                    country = activeCountry,
                    onCountryChange = { viewModel.setUserCountry(it) }
                )
                currentTab == 2 -> RanksScreen(
                    strings = strings,
                    currentUserId = viewModel.currentUserId,
                    leaderboardState = leaderboardState,
                    matchesState = matchesState,
                    country = activeCountry
                )
                currentTab == 3 -> ProfileScreen(
                    profile = profile,
                    strings = strings,
                    settings = settings,
                    transactionsState = transactionsState,
                    isAdmin = viewModel.isAdmin,
                    canClaimDaily = canClaimDaily,
                    onUpdateProfile = { name, avatar -> viewModel.updateProfile(name, avatar) },
                    onClaimDaily = { viewModel.claimDailyReward() },
                    onToggleDarkTheme = { viewModel.toggleDarkTheme(it) },
                    onToggleSound = { viewModel.toggleSound(it) },
                    onToggleMusic = { viewModel.toggleMusic(it) },
                    onToggleNotifications = { viewModel.toggleNotifications(it) },
                    onSetLanguage = { viewModel.setLanguage(it) },
                    onSubmitReport = { cat, msg -> viewModel.submitSupportReport(cat, msg) },
                    onOpenAdmin = { showAdmin = true },
                    onOpenWallet = { showWallet = true },
                    onSignOut = {
                        signOutUser(credentialManager, scope)
                    },
                    country = activeCountry,
                    onCountryChange = { viewModel.setUserCountry(it) }
                )
            }
        }
    }

    RewardBurstDialog(rewardPopup, activeCountry) { viewModel.dismissRewardPopup() }
}

@Composable
private fun RewardBurstDialog(coins: Long?, country: String = PaymentRegions.COUNTRY_NEPAL, onDismiss: () -> Unit) {
    AnimatedVisibility(
        visible = coins != null,
        enter = fadeIn() + scaleIn(initialScale = 0.8f),
        exit = fadeOut()
    ) {
        if (coins != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.65f)),
                contentAlignment = Alignment.Center
            ) {
                RoyalCard(
                    borderColor = RoyalGold400,
                    modifier = Modifier.fillMaxWidth(0.84f).widthIn(max = 360.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            Icons.Rounded.CardGiftcard,
                            contentDescription = "Coin reward",
                            tint = RoyalGold400,
                            modifier = Modifier.size(64.dp)
                        )
                        Text("ROYAL REWARD!", style = MaterialTheme.typography.headlineLarge, color = RoyalGold400)
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = PaymentRegions.formatSignedLocalFromCoins(country, coins),
                                style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "(+$coins Coins)",
                                style = MaterialTheme.typography.labelLarge,
                                color = RoyalGold400
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        RoyalGoldButton(text = "Collect", shimmer = true, onClick = onDismiss, modifier = Modifier.fillMaxWidth())
                    }
                }
            }
        }
    }
}
