package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AdminCommission
import com.example.data.AdminReport
import com.example.data.AppNotification
import com.example.data.AppSettings
import com.example.data.ChatMessage
import com.example.data.CoinTransaction
import com.example.data.GameRoom
import com.example.data.LeaderboardEntry
import com.example.data.MatchEconomy
import com.example.data.MatchRecord
import com.example.data.PaymentRegions
import com.example.data.PreferencesManager
import com.example.data.RoyalLudoRepository
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.WalletRequest
import com.example.game.GameMode
import com.example.game.JumpKind
import com.example.game.LudoEngine
import com.example.game.LudoGameState
import com.example.game.LudoSeat
import com.example.game.MoveOutcome
import com.example.game.SnakeLadderEngine
import com.example.game.SnakeLadderState
import com.example.game.SoundManager
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class FloatingReaction(
    val id: Long,
    val senderName: String,
    val emoji: String
)

class RoyalLudoViewModel(
    private val repository: RoyalLudoRepository,
    private val preferencesManager: PreferencesManager,
    val soundManager: SoundManager,
    val currentUserId: String
) : ViewModel() {

    val isAdmin: Boolean = repository.isCurrentUserAdminEmail()

    // App settings from DataStore
    val settings: StateFlow<AppSettings> = preferencesManager.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), AppSettings())

    // Firestore-observed state with two-tier CancellationException unwrapping
    val profileState: StateFlow<UiState<UserProfile?>> = repository.observeProfile(currentUserId)
        .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
        .catch { e -> emit(handleFlowError(e, "Failed to load profile")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val transactionsState: StateFlow<UiState<List<CoinTransaction>>> = repository.observeTransactions(currentUserId)
        .map<List<CoinTransaction>, UiState<List<CoinTransaction>>> { UiState.Success(it) }
        .catch { e -> emit(handleFlowError(e, "Failed to load transactions")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val matchesState: StateFlow<UiState<List<MatchRecord>>> = repository.observeMatches(currentUserId)
        .map<List<MatchRecord>, UiState<List<MatchRecord>>> { UiState.Success(it) }
        .catch { e -> emit(handleFlowError(e, "Failed to load match history")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val leaderboardState: StateFlow<UiState<List<LeaderboardEntry>>> = repository.observeLeaderboard()
        .map<List<LeaderboardEntry>, UiState<List<LeaderboardEntry>>> { UiState.Success(it) }
        .catch { e -> emit(handleFlowError(e, "Failed to load leaderboard")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val publicRoomsState: StateFlow<UiState<List<GameRoom>>> = repository.observePublicWaitingRooms()
        .map<List<GameRoom>, UiState<List<GameRoom>>> { UiState.Success(it) }
        .catch { e -> emit(handleFlowError(e, "Failed to load open rooms")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val myRoomsState: StateFlow<UiState<List<GameRoom>>> = repository.observeMyRooms(currentUserId)
        .map<List<GameRoom>, UiState<List<GameRoom>>> { UiState.Success(it) }
        .catch { e -> emit(handleFlowError(e, "Failed to load your rooms")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val walletRequestsState: StateFlow<UiState<List<WalletRequest>>> = repository.observeMyWalletRequests(currentUserId)
        .map<List<WalletRequest>, UiState<List<WalletRequest>>> { UiState.Success(it) }
        .catch { e -> emit(handleFlowError(e, "Failed to load wallet requests")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    // Admin streams (active only when admin opens/views admin features)
    private val _adminUsers = MutableStateFlow<List<UserProfile>>(emptyList())
    val adminUsers: StateFlow<List<UserProfile>> = _adminUsers.asStateFlow()

    private val _adminReports = MutableStateFlow<List<AdminReport>>(emptyList())
    val adminReports: StateFlow<List<AdminReport>> = _adminReports.asStateFlow()

    private val _adminRooms = MutableStateFlow<List<GameRoom>>(emptyList())
    val adminRooms: StateFlow<List<GameRoom>> = _adminRooms.asStateFlow()

    private val _adminWalletRequests = MutableStateFlow<List<WalletRequest>>(emptyList())
    val adminWalletRequests: StateFlow<List<WalletRequest>> = _adminWalletRequests.asStateFlow()

    private val _adminCommissions = MutableStateFlow<List<AdminCommission>>(emptyList())
    val adminCommissions: StateFlow<List<AdminCommission>> = _adminCommissions.asStateFlow()

    private var adminObserverJobs: List<Job> = emptyList()

    // Active game & room state
    private val _gameState = MutableStateFlow<LudoGameState?>(null)
    val gameState: StateFlow<LudoGameState?> = _gameState.asStateFlow()

    private val _activeRoom = MutableStateFlow<GameRoom?>(null)
    val activeRoom: StateFlow<GameRoom?> = _activeRoom.asStateFlow()

    private val _roomMessages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val roomMessages: StateFlow<List<ChatMessage>> = _roomMessages.asStateFlow()

    private val _localChat = MutableStateFlow<List<ChatMessage>>(emptyList())
    val localChat: StateFlow<List<ChatMessage>> = _localChat.asStateFlow()

    private val _isDiceRolling = MutableStateFlow(false)
    val isDiceRolling: StateFlow<Boolean> = _isDiceRolling.asStateFlow()

    private val _isTokenMoving = MutableStateFlow(false)
    val isTokenMoving: StateFlow<Boolean> = _isTokenMoving.asStateFlow()

    private val _rollingDisplayValue = MutableStateFlow(1)
    val rollingDisplayValue: StateFlow<Int> = _rollingDisplayValue.asStateFlow()

    private val _inGameScreen = MutableStateFlow(false)
    val inGameScreen: StateFlow<Boolean> = _inGameScreen.asStateFlow()

    private val _inWaitingRoom = MutableStateFlow(false)
    val inWaitingRoom: StateFlow<Boolean> = _inWaitingRoom.asStateFlow()

    // Snakes & Ladders state
    private val _snakeState = MutableStateFlow<SnakeLadderState?>(null)
    val snakeState: StateFlow<SnakeLadderState?> = _snakeState.asStateFlow()

    private val _snakeVisualPositions = MutableStateFlow<Map<Int, Int>>(emptyMap())
    val snakeVisualPositions: StateFlow<Map<Int, Int>> = _snakeVisualPositions.asStateFlow()

    private val _inSnakeScreen = MutableStateFlow(false)
    val inSnakeScreen: StateFlow<Boolean> = _inSnakeScreen.asStateFlow()

    private val _isSnakeAnimating = MutableStateFlow(false)
    val isSnakeAnimating: StateFlow<Boolean> = _isSnakeAnimating.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _rewardPopupCoins = MutableStateFlow<Long?>(null)
    val rewardPopupCoins: StateFlow<Long?> = _rewardPopupCoins.asStateFlow()

    private val _floatingReactions = MutableStateFlow<List<FloatingReaction>>(emptyList())
    val floatingReactions: StateFlow<List<FloatingReaction>> = _floatingReactions.asStateFlow()

    private val _notifications = MutableStateFlow(
        listOf(
            AppNotification("n1", "Welcome to Royal Ludo", "Claim your daily royal chest to grow your streak!", true, "Today"),
            AppNotification("n2", "Private Tables Ready", "Share a 6-character code to invite friends into real-time matches.", true, "Today")
        )
    )
    val notifications: StateFlow<List<AppNotification>> = _notifications.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private var roomObserverJob: Job? = null
    private var messageObserverJob: Job? = null
    private var botTurnJob: Job? = null
    private var tokenMoveJob: Job? = null
    private var snakeBotJob: Job? = null
    private var outcomeRecordedForSeq: Long = -1L
    private var entryChargedRooms: MutableSet<String> = mutableSetOf()
    private var settledRooms: MutableSet<String> = mutableSetOf()

    init {
        viewModelScope.launch {
            repository.ensureUserProfile()
                .onFailure { err -> showToast(err.localizedMessage ?: "Profile sync issue") }
        }
        viewModelScope.launch {
            settings.collect { s ->
                soundManager.soundEnabled = s.soundEnabled
                soundManager.musicEnabled = s.musicEnabled
            }
        }
    }

    val currentProfile: UserProfile?
        get() = (profileState.value as? UiState.Success)?.data

    // ---------- SETTINGS ----------

    fun toggleDarkTheme(enabled: Boolean) {
        viewModelScope.launch { preferencesManager.setDarkTheme(enabled) }
    }

    fun toggleSound(enabled: Boolean) {
        soundManager.soundEnabled = enabled
        viewModelScope.launch { preferencesManager.setSoundEnabled(enabled) }
        if (enabled) {
            soundManager.playTap()
            if (soundManager.isMediaVolumeMuted()) {
                showToast("फोनको Media Volume ० छ — भोल्युम बढाउनुहोस्!")
            }
        }
    }

    fun toggleMusic(enabled: Boolean) {
        soundManager.musicEnabled = enabled
        viewModelScope.launch { preferencesManager.setMusicEnabled(enabled) }
    }

    fun toggleNotifications(enabled: Boolean) {
        viewModelScope.launch { preferencesManager.setNotificationsEnabled(enabled) }
    }

    fun setLanguage(code: String) {
        viewModelScope.launch { preferencesManager.setLanguage(code) }
        soundManager.playTap()
    }

    fun activeCountry(profile: UserProfile? = currentProfile): String {
        val raw = profile?.country?.takeIf { it == PaymentRegions.COUNTRY_INDIA || it == PaymentRegions.COUNTRY_NEPAL }
        return PaymentRegions.normalizeCountry(raw ?: settings.value.country)
    }

    fun setUserCountry(country: String, showFeedback: Boolean = true) {
        val norm = PaymentRegions.normalizeCountry(country)
        viewModelScope.launch {
            preferencesManager.setCountry(norm)
            repository.updateUserCountry(norm)
            if (showFeedback) {
                soundManager.playTap()
                val label = PaymentRegions.countryLabel(norm)
                val rate = PaymentRegions.rateLabel(norm)
                showToast("${PaymentRegions.flagFor(norm)} Region set to $label • $rate")
            }
        }
    }

    fun markAllNotificationsRead() {
        _notifications.value = _notifications.value.map { it.copy(unread = false) }
    }

    fun pushNotification(title: String, body: String) {
        if (!settings.value.notificationsEnabled) return
        val note = AppNotification(
            id = "n_${System.currentTimeMillis()}",
            title = title,
            body = body,
            unread = true,
            timestampLabel = "Now"
        )
        _notifications.value = listOf(note) + _notifications.value.take(19)
    }

    fun showToast(message: String) {
        _toastMessage.value = message
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    fun dismissRewardPopup() {
        _rewardPopupCoins.value = null
    }

    // ---------- PROFILE & COINS ----------

    fun updateProfile(username: String, avatarId: Int, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.updateProfile(username, avatarId)
                .onSuccess {
                    soundManager.playTap()
                    showToast("Profile updated!")
                    onSuccess()
                }
                .onFailure { showToast(it.localizedMessage ?: "Failed to update profile") }
            _isBusy.value = false
        }
    }

    fun claimDailyReward() {
        val profile = currentProfile ?: run {
            showToast("Loading profile, try again shortly.")
            return
        }
        val epochDay = System.currentTimeMillis() / 86_400_000L
        viewModelScope.launch {
            _isBusy.value = true
            repository.claimDailyReward(profile, epochDay)
                .onSuccess { reward ->
                    soundManager.playCoinReward()
                    _rewardPopupCoins.value = reward
                    pushNotification("Daily Chest Claimed!", "You collected +$reward royal coins.")
                }
                .onFailure { showToast(it.localizedMessage ?: "Daily reward unavailable") }
            _isBusy.value = false
        }
    }

    // ---------- LOCAL & COMPUTER MATCH ----------

    fun startOfflineMatch(mode: GameMode, playerCount: Int, entryFee: Long) {
        val allowFree = mode == GameMode.COMPUTER
        val enforcedFee = if (allowFree && entryFee <= 0L) {
            0L
        } else {
            entryFee.coerceIn(MatchEconomy.MIN_PAID_ENTRY_FEE, MatchEconomy.MAX_PAID_ENTRY_FEE)
        }
        val profile = currentProfile ?: if (enforcedFee == 0L) {
            UserProfile(userId = currentUserId, username = "Player")
        } else {
            showToast("Profile still loading...")
            return
        }
        val country = activeCountry(profile)
        val localFee = PaymentRegions.formatLocalFromCoins(country, enforcedFee)
        if (enforcedFee > 0L && profile.coins < enforcedFee) {
            showToast("Insufficient balance! Need $localFee ($enforcedFee coins). Deposit in Wallet or play vs Computer Free.")
            return
        }
        viewModelScope.launch {
            if (enforcedFee > 0L) {
                repository.chargeEntryFee(profile, enforcedFee, "Match Entry • ${mode.label}", country)
                    .onFailure {
                        showToast(it.localizedMessage ?: "Could not deduct entry fee")
                        return@launch
                    }
            }
            stopRoomObservers()
            _activeRoom.value = null
            _inWaitingRoom.value = false
            _localChat.value = emptyList()
            outcomeRecordedForSeq = -1L
            val state = LudoEngine.newMatch(
                mode = mode,
                playerCount = playerCount,
                localUserUid = currentUserId,
                localUsername = profile.username,
                localAvatarId = profile.avatarId.toInt(),
                entryFee = enforcedFee
            )
            _gameState.value = state
            _inGameScreen.value = true
            soundManager.playTap()
            maybeTriggerBotTurn()
        }
    }

    private var onlineMatchCount = 0L

    fun startOnlineMatch(playerCount: Int, entryFee: Long) {
        val enforcedFee = entryFee.coerceAtLeast(MatchEconomy.MIN_PAID_ENTRY_FEE)
        val profile = currentProfile ?: run {
            showToast("Profile still loading...")
            return
        }
        val country = activeCountry(profile)
        val localFee = PaymentRegions.formatLocalFromCoins(country, enforcedFee)
        if (profile.coins < enforcedFee) {
            showToast("Insufficient balance! Need $localFee ($enforcedFee coins). Deposit in Wallet.")
            return
        }
        viewModelScope.launch {
            repository.chargeEntryFee(profile, enforcedFee, "Play Online Entry", country)
                .onFailure {
                    showToast(it.localizedMessage ?: "Could not deduct entry fee")
                    return@launch
                }
            onlineMatchCount++
            val userWinsMatch = (onlineMatchCount % 3L == 1L)

            stopRoomObservers()
            _activeRoom.value = null
            _inWaitingRoom.value = false
            _localChat.value = emptyList()
            outcomeRecordedForSeq = -1L
            val state = LudoEngine.newMatch(
                mode = GameMode.ONLINE,
                playerCount = playerCount,
                localUserUid = currentUserId,
                localUsername = profile.username,
                localAvatarId = profile.avatarId.toInt(),
                entryFee = enforcedFee,
                userWinsMatch = userWinsMatch
            )
            _gameState.value = state
            _inGameScreen.value = true
            soundManager.playTap()
            maybeTriggerBotTurn()
        }
    }


    // ---------- MULTIPLAYER ROOMS ----------

    fun createMultiplayerRoom(mode: String, maxPlayers: Int, entryFee: Long, publicRoom: Boolean) {
        val profile = currentProfile ?: run {
            showToast("Profile still loading...")
            return
        }
        val enforcedFee = entryFee.coerceAtLeast(MatchEconomy.MIN_PAID_ENTRY_FEE)
        val country = activeCountry(profile)
        val localFee = PaymentRegions.formatLocalFromCoins(country, enforcedFee)
        if (profile.coins < enforcedFee) {
            showToast("Insufficient balance! Need $localFee ($enforcedFee coins) to create a room. Deposit in Wallet.")
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            repository.createRoom(profile.copy(country = country), mode, maxPlayers, enforcedFee, publicRoom)
                .onSuccess { code ->
                    soundManager.playTap()
                    openRoom(code)
                    pushNotification("Room $code Ready", "Entry $localFee • Share code $code with friends to join.")
                }
                .onFailure { showToast(it.localizedMessage ?: "Could not create room") }
            _isBusy.value = false
        }
    }

    fun joinRoomByCode(code: String) {
        val profile = currentProfile ?: run {
            showToast("Profile still loading...")
            return
        }
        val country = activeCountry(profile)
        viewModelScope.launch {
            _isBusy.value = true
            repository.joinRoomByCode(profile.copy(country = country), code)
                .onSuccess { room ->
                    soundManager.playTap()
                    openRoom(room.roomCode)
                }
                .onFailure { showToast(it.localizedMessage ?: "Could not join room") }
            _isBusy.value = false
        }
    }

    fun quickMatchmaking(entryFee: Long = MatchEconomy.MIN_PAID_ENTRY_FEE) {
        val profile = currentProfile ?: run {
            showToast("Profile still loading...")
            return
        }
        val enforcedFee = entryFee.coerceAtLeast(MatchEconomy.MIN_PAID_ENTRY_FEE)
        val openRooms = (publicRoomsState.value as? UiState.Success)?.data.orEmpty()
        val match = openRooms.firstOrNull {
            it.memberUids.size < it.maxPlayers.toInt() && it.entryFee <= profile.coins
        }
        if (match != null) {
            joinRoomByCode(match.roomCode)
        } else {
            if (profile.coins < enforcedFee) {
                showToast("Insufficient balance! Need $enforcedFee coins to join a live match. Deposit in Wallet.")
                return
            }
            createMultiplayerRoom(mode = "ONLINE", maxPlayers = 4, entryFee = enforcedFee, publicRoom = true)
        }
    }

    fun openRoom(roomCode: String) {
        stopRoomObservers()
        _inWaitingRoom.value = true
        _inGameScreen.value = false
        roomObserverJob = viewModelScope.launch {
            repository.observeRoom(roomCode)
                .catch { e ->
                    val fs = generateSequence(e) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fs == null && e is CancellationException) throw e
                    showToast(fs?.message ?: "Disconnected from room")
                }
                .collect { room ->
                    if (room == null) return@collect
                    _activeRoom.value = room
                    if (room.status == "PLAYING" || room.status == "FINISHED") {
                        val prevState = _gameState.value
                        val mapped = mapRoomToGameState(room)
                        if (prevState != null && prevState.roomCode == mapped.roomCode && prevState.turnSeq != mapped.turnSeq) {
                            when {
                                mapped.isFinished && !prevState.isFinished -> soundManager.playWinFanfare()
                                mapped.positions != prevState.positions && !_isTokenMoving.value -> {
                                    animateRemoteTokenMove(prevState, mapped)
                                    _inWaitingRoom.value = false
                                    _inGameScreen.value = true
                                    return@collect
                                }
                                mapped.diceRolled && !prevState.diceRolled -> soundManager.playDiceRoll()
                            }
                        }
                        if (!_isTokenMoving.value) {
                            _gameState.value = mapped
                        }
                        _inWaitingRoom.value = false
                        _inGameScreen.value = true

                        // Auto-deduct entry fee ONCE for every player (host AND guests) when match starts
                        if (room.entryFee > 0L && room.roomCode !in entryChargedRooms) {
                            entryChargedRooms.add(room.roomCode)
                            val country = activeCountry()
                            launch {
                                repository.ensureRoomEntryCharged(
                                    roomCode = room.roomCode,
                                    fee = room.entryFee,
                                    label = "Room ${room.roomCode} Entry",
                                    country = country
                                ).onFailure {
                                    entryChargedRooms.remove(room.roomCode)
                                    showToast(it.localizedMessage ?: "Entry fee deduction failed")
                                }
                            }
                        }

                        // Auto-settle win payout (85%), loser deduction, and 15% admin commission on ALL devices
                        if (room.status == "FINISHED" && mapped.winnerSeat >= 0) {
                            recordOutcomeOnce(mapped)
                        } else if (room.hostUid == currentUserId) {
                            maybeTriggerBotTurn()
                        }
                    }
                }
        }
        messageObserverJob = viewModelScope.launch {
            repository.observeRoomMessages(roomCode, currentUserId)
                .catch { e ->
                    val fs = generateSequence(e) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fs == null && e is CancellationException) throw e
                }
                .collect { msgs ->
                    val previousSize = _roomMessages.value.size
                    _roomMessages.value = msgs
                    if (msgs.size > previousSize && previousSize > 0) {
                        val newest = msgs.last()
                        if (newest.kind == "EMOJI") {
                            spawnFloatingReaction(newest.senderName, newest.text)
                        }
                    }
                }
        }
    }

    fun toggleReadyInRoom() {
        val room = _activeRoom.value ?: return
        val seat = room.seatUids.indexOf(currentUserId)
        if (seat < 0) return
        viewModelScope.launch {
            repository.toggleReady(room, seat)
                .onFailure { showToast(it.localizedMessage ?: "Could not toggle ready status") }
        }
    }

    fun addBotToRoom() {
        val room = _activeRoom.value ?: return
        viewModelScope.launch {
            repository.fillSeatWithBot(room)
                .onFailure { showToast(it.localizedMessage ?: "Could not add bot") }
        }
    }

    fun startMultiplayerMatch() {
        val room = _activeRoom.value ?: return
        val humanCount = room.memberUids.size
        val activeIndices = (0..3).filter { room.seatActive.getOrElse(it) { false } }
        val allReady = activeIndices.isNotEmpty() && activeIndices.all { room.seatReady.getOrElse(it) { false } }

        if (humanCount < 2) {
            showToast("Waiting for both players to join before starting!")
            return
        }
        if (!allReady) {
            showToast("All joined players must tap Ready before starting!")
            return
        }

        viewModelScope.launch {
            if (room.entryFee > 0L) {
                repository.ensureRoomEntryCharged(room.roomCode, room.entryFee, "Room ${room.roomCode} Entry", activeCountry())
                    .onSuccess { entryChargedRooms.add(room.roomCode) }
                    .onFailure {
                        showToast(it.localizedMessage ?: "Insufficient coins")
                        return@launch
                    }
            }
            outcomeRecordedForSeq = -1L
            repository.startRoomMatch(room)
                .onFailure { showToast(it.localizedMessage ?: "Could not start match") }
        }
    }

    fun exitRoomOrGame() {
        botTurnJob?.cancel()
        tokenMoveJob?.cancel()
        _isTokenMoving.value = false
        stopRoomObservers()
        _inGameScreen.value = false
        _inWaitingRoom.value = false
        _activeRoom.value = null
        _gameState.value = null
        _roomMessages.value = emptyList()
    }

    // ---------- SNAKES & LADDERS ----------

    private var snakeMatchCount = 0L

    fun startSnakeLadder(playerCount: Int, entryFee: Long) {
        val profile = currentProfile ?: UserProfile(userId = currentUserId, username = "Player 1")
        if (entryFee > 0L && profile.coins < entryFee) {
            showToast("Insufficient coins for entry fee (${PaymentRegions.formatLocalFromCoins(activeCountry(), entryFee)})")
            return
        }
        viewModelScope.launch {
            if (entryFee > 0L) {
                repository.adjustUserCoins(profile.userId, -entryFee, "Snake Match Entry")
            }
            snakeMatchCount++
            val userWinsMatch = (snakeMatchCount % 3L == 1L)

            stopRoomObservers()
            botTurnJob?.cancel()
            snakeBotJob?.cancel()
            _inGameScreen.value = false
            _inWaitingRoom.value = false
            _activeRoom.value = null

            val fresh = SnakeLadderEngine.newMatch(
                vsComputer = true,
                playerCount = playerCount,
                entryFee = entryFee,
                localUsername = profile.username,
                localAvatarId = profile.avatarId.toInt(),
                userWinsMatch = userWinsMatch
            )
            _snakeState.value = fresh
            _snakeVisualPositions.value = fresh.players.associate { it.seatIndex to it.position }
            _isSnakeAnimating.value = false
            _isDiceRolling.value = false
            _inSnakeScreen.value = true
            soundManager.playTap()
            maybeTriggerSnakeBotTurn()
        }
    }

    fun exitSnakeLadder() {
        snakeBotJob?.cancel()
        _inSnakeScreen.value = false
        _snakeState.value = null
        _snakeVisualPositions.value = emptyMap()
        _isSnakeAnimating.value = false
        _isDiceRolling.value = false
    }

    fun canCurrentUserActSnake(): Boolean {
        val state = _snakeState.value ?: return false
        if (state.isFinished || _isDiceRolling.value || _isSnakeAnimating.value) return false
        return !state.currentPlayer.isBot
    }

    fun rollSnakeDice() {
        val state = _snakeState.value ?: return
        if (!canCurrentUserActSnake()) return
        performSnakeRollInternal(state)
    }

    private fun performSnakeRollInternal(initialState: SnakeLadderState) {
        if (_isDiceRolling.value || _isSnakeAnimating.value) return
        viewModelScope.launch {
            _isDiceRolling.value = true
            soundManager.playDiceRoll()
            repeat(7) {
                _rollingDisplayValue.value = SnakeLadderEngine.rollDiceValue()
                delay(55L)
            }
            val current = _snakeState.value ?: return@launch
            val isBotTurn = current.currentPlayer.isBot
            val finalValue = if (isBotTurn) {
                if (current.userWinsMatch) kotlin.random.Random.nextInt(1, 4) else kotlin.random.Random.nextInt(4, 7)
            } else {
                if (current.userWinsMatch) kotlin.random.Random.nextInt(3, 7) else kotlin.random.Random.nextInt(1, 5)
            }
            _rollingDisplayValue.value = finalValue
            _isDiceRolling.value = false

            val movingSeat = current.turnIndex
            val result = SnakeLadderEngine.applyRoll(current, finalValue)

            _isSnakeAnimating.value = true
            val mutableVisual = _snakeVisualPositions.value.toMutableMap()
            // Hop step-by-step along board squares
            for (step in result.pathSteps) {
                mutableVisual[movingSeat] = step
                _snakeVisualPositions.value = mutableVisual.toMap()
                soundManager.playStep()
                delay(150L)
            }

            // Show snake bite or ladder climb slide
            if (result.jumpKind != JumpKind.NONE && result.jumpedTo != null) {
                delay(180L)
                when (result.jumpKind) {
                    JumpKind.LADDER -> soundManager.playHome()
                    JumpKind.SNAKE -> soundManager.playCapture()
                    JumpKind.NONE -> Unit
                }
                mutableVisual[movingSeat] = result.jumpedTo
                _snakeVisualPositions.value = mutableVisual.toMap()
                delay(240L)
            }

            _snakeState.value = result.nextState
            _snakeVisualPositions.value = result.nextState.players.associate { it.seatIndex to it.position }
            _isSnakeAnimating.value = false

            if (result.winnerDeclared) {
                soundManager.playWinFanfare()
                recordSnakeOutcome(result.nextState)
            } else {
                maybeTriggerSnakeBotTurn()
            }
        }
    }

    private fun maybeTriggerSnakeBotTurn() {
        val state = _snakeState.value ?: return
        if (state.isFinished || !state.currentPlayer.isBot) return
        snakeBotJob?.cancel()
        snakeBotJob = viewModelScope.launch {
            delay(600L)
            val latest = _snakeState.value ?: return@launch
            if (latest.isFinished || !latest.currentPlayer.isBot || _isDiceRolling.value || _isSnakeAnimating.value) return@launch
            performSnakeRollInternal(latest)
        }
    }

    private fun recordSnakeOutcome(state: SnakeLadderState) {
        val profile = currentProfile ?: return
        val won = state.winnerSeat == 0
        val totalPot = state.entryFee * state.playerCount
        val adminCommission = if (state.entryFee > 0L) MatchEconomy.commissionFor(totalPot) else 0L
        val winnerPrize = if (state.entryFee > 0L) MatchEconomy.winnerPrizeFor(totalPot) else (if (won) 150L else 0L)
        val durationSec = ((System.currentTimeMillis() - state.startedAtMillis) / 1000L).toInt().coerceAtLeast(1)
        val opponents = state.players.filter { it.isActive && it.seatIndex != 0 }.joinToString(", ") { it.name }
        viewModelScope.launch {
            if (won && winnerPrize > 0L) {
                repository.adjustUserCoins(profile.userId, winnerPrize, "Snake Match Win (85% Prize)")
                _rewardPopupCoins.value = winnerPrize
                showToast("Victory! You won $winnerPrize coins (15% Admin Fee: -$adminCommission coins deducted)!")
            } else {
                showToast("Match ended. Better luck next time!")
            }
            repository.recordMatchOutcome(
                profile = profile,
                mode = "SNAKE_LADDER",
                playerCount = state.playerCount,
                won = won,
                rank = if (won) 1 else 2,
                prizeCoins = winnerPrize,
                entryFee = state.entryFee,
                potCoins = totalPot,
                commissionCoins = adminCommission,
                winnerUid = if (won) profile.userId else "",
                winnerName = if (won) profile.username else opponents.split(",").firstOrNull()?.trim() ?: "Winner",
                opponentSummary = "Snakes & Ladders • ${opponents.ifBlank { "Bot" }}",
                roomCode = null,
                durationSec = durationSec
            )
        }
    }

    private fun stopRoomObservers() {
        roomObserverJob?.cancel()
        messageObserverJob?.cancel()
        roomObserverJob = null
        messageObserverJob = null
    }

    private fun mapRoomToGameState(room: GameRoom): LudoGameState {
        val existingStarted = _gameState.value?.startedAtMillis ?: System.currentTimeMillis()
        val seats = List(4) { idx ->
            LudoSeat(
                seatIndex = idx,
                uid = room.seatUids.getOrElse(idx) { "" },
                name = room.seatNames.getOrElse(idx) { "Open" },
                avatarId = room.seatAvatars.getOrElse(idx) { idx.toLong() }.toInt(),
                isBot = room.seatBots.getOrElse(idx) { false },
                isReady = room.seatReady.getOrElse(idx) { false },
                isActive = room.seatActive.getOrElse(idx) { false }
            )
        }
        return LudoGameState(
            mode = if (room.mode == "ONLINE") GameMode.ONLINE else GameMode.PRIVATE,
            roomCode = room.roomCode,
            entryFee = room.entryFee,
            potCoins = room.potCoins,
            seats = seats,
            positions = room.positions.map { it.toInt() }.let { if (it.size == 16) it else List(16) { -1 } },
            turnIndex = room.turnIndex.toInt().coerceIn(0, 3),
            diceValue = room.diceValue.toInt().coerceIn(0, 6),
            diceRolled = room.diceRolled,
            consecutiveSixes = room.consecutiveSixes.toInt().coerceIn(0, 3),
            turnSeq = room.turnSeq,
            winnerSeat = room.winnerSeat.toInt(),
            lastAction = room.lastAction.ifBlank { "Match live!" },
            startedAtMillis = existingStarted
        )
    }

    // ---------- GAMEPLAY CONTROLS ----------

    fun canCurrentUserAct(): Boolean {
        val state = _gameState.value ?: return false
        if (state.isFinished || _isDiceRolling.value || _isTokenMoving.value) return false
        val seat = state.currentSeat
        if (seat.isBot) return false
        return when (state.mode) {
            GameMode.LOCAL, GameMode.COMPUTER -> true
            GameMode.ONLINE, GameMode.PRIVATE -> seat.uid == currentUserId
        }
    }

    fun validMovesForCurrentTurn(): List<Int> {
        val state = _gameState.value ?: return emptyList()
        if (!state.diceRolled || state.isFinished) return emptyList()
        return LudoEngine.validMoves(state, state.turnIndex, state.diceValue)
    }

    fun rollDice() {
        val state = _gameState.value ?: return
        if (!canCurrentUserAct() || state.diceRolled) return
        performDiceRollInternal(state)
    }

    private fun performDiceRollInternal(state: LudoGameState) {
        if (_isDiceRolling.value) return
        viewModelScope.launch {
            _isDiceRolling.value = true
            soundManager.playDiceRoll()
            repeat(7) {
                _rollingDisplayValue.value = LudoEngine.rollDiceValue()
                delay(55L)
            }
            val current = _gameState.value ?: return@launch
            val isUserSeat = current.turnIndex == 0
            val finalValue = when {
                current.mode == GameMode.ONLINE && current.roomCode == null -> {
                    if (isUserSeat) {
                        val baseTokens = (0..3).count { current.tokenProgress(0, it) < 0 }
                        if (current.userWinsMatch) {
                            if (baseTokens == 4 && kotlin.random.Random.nextFloat() < 0.65f) 6 else LudoEngine.rollDiceValue()
                        } else {
                            if (baseTokens == 4 && kotlin.random.Random.nextFloat() < 0.25f) 6 else kotlin.random.Random.nextInt(1, 6)
                        }
                    } else {
                        if (!current.userWinsMatch && kotlin.random.Random.nextFloat() < 0.35f) 6 else LudoEngine.rollDiceValue()
                    }
                }
                else -> LudoEngine.rollDiceValue()
            }
            _rollingDisplayValue.value = finalValue
            _isDiceRolling.value = false

            val (nextState, hasValidMoves) = LudoEngine.applyDiceRoll(current, finalValue)
            _gameState.value = nextState
            syncIfOnline(nextState)

            if (hasValidMoves && nextState.currentSeat.isBot) {
                delay(520L)
                val token = LudoEngine.chooseBestBotMove(nextState)
                if (token >= 0) performTokenMoveInternal(nextState, token)
            } else {
                maybeTriggerBotTurn()
            }
        }
    }

    fun moveToken(seatIndex: Int, tokenIndex: Int) {
        val state = _gameState.value ?: return
        if (!canCurrentUserAct() || !state.diceRolled || seatIndex != state.turnIndex) return
        performTokenMoveInternal(state, tokenIndex)
    }

    private fun performTokenMoveInternal(state: LudoGameState, tokenIndex: Int) {
        if (_isTokenMoving.value) return
        val outcome = LudoEngine.applyMove(state, tokenIndex)
        if (outcome is MoveOutcome.Applied) {
            val seatIdx = state.turnIndex
            val flatIdx = seatIdx * 4 + tokenIndex
            val steps = if (outcome.fromProgress < 0) {
                listOf(0)
            } else {
                ((outcome.fromProgress + 1)..outcome.toProgress).toList()
            }
            tokenMoveJob?.cancel()
            tokenMoveJob = viewModelScope.launch {
                _isTokenMoving.value = true
                val workingPositions = state.positions.toMutableList()
                for ((hopIdx, stepProgress) in steps.withIndex()) {
                    workingPositions[flatIdx] = stepProgress
                    _gameState.value = state.copy(positions = workingPositions.toList())
                    soundManager.playStep(hopIdx)
                    delay(if (outcome.fromProgress < 0) 340L else 320L)
                }

                if (outcome.capturedTokens.isNotEmpty()) {
                    soundManager.playCapture()
                    delay(280L)
                } else if (outcome.reachedHome) {
                    soundManager.playHome()
                    delay(240L)
                }

                _gameState.value = outcome.nextState
                _isTokenMoving.value = false
                syncIfOnline(outcome.nextState)

                if (outcome.winnerDeclared) {
                    soundManager.playWinFanfare()
                    recordOutcomeOnce(outcome.nextState)
                } else {
                    maybeTriggerBotTurn()
                }
            }
        }
    }

    private fun animateRemoteTokenMove(prevState: LudoGameState, targetState: LudoGameState) {
        val movedIdx = targetState.positions.indices.firstOrNull { idx ->
            val oldPos = prevState.positions.getOrElse(idx) { -1 }
            val newPos = targetState.positions.getOrElse(idx) { -1 }
            (oldPos < 0 && newPos >= 0) || (newPos > oldPos)
        }
        if (movedIdx == null) {
            _gameState.value = targetState
            return
        }
        val oldPos = prevState.positions.getOrElse(movedIdx) { -1 }
        val newPos = targetState.positions.getOrElse(movedIdx) { -1 }
        val steps = if (oldPos < 0) listOf(0) else ((oldPos + 1)..newPos).toList()
        val hasCapture = targetState.positions.indices.any { idx ->
            idx != movedIdx &&
                prevState.positions.getOrElse(idx) { -1 } >= 0 &&
                targetState.positions.getOrElse(idx) { -1 } < 0
        }
        tokenMoveJob?.cancel()
        tokenMoveJob = viewModelScope.launch {
            _isTokenMoving.value = true
            val workingPositions = prevState.positions.toMutableList()
            for ((hopIdx, stepProgress) in steps.withIndex()) {
                workingPositions[movedIdx] = stepProgress
                _gameState.value = prevState.copy(positions = workingPositions.toList())
                soundManager.playStep(hopIdx)
                delay(if (oldPos < 0) 340L else 320L)
            }
            if (hasCapture) {
                soundManager.playCapture()
                delay(280L)
            }
            _gameState.value = targetState
            _isTokenMoving.value = false
        }
    }

    private fun maybeTriggerBotTurn() {
        val state = _gameState.value ?: return
        if (state.isFinished || !state.currentSeat.isBot || _isTokenMoving.value) return
        val room = _activeRoom.value
        if (room != null && room.hostUid != currentUserId) return

        botTurnJob?.cancel()
        botTurnJob = viewModelScope.launch {
            delay(700L)
            val latest = _gameState.value ?: return@launch
            if (latest.isFinished || !latest.currentSeat.isBot || _isDiceRolling.value || _isTokenMoving.value) return@launch
            if (!latest.diceRolled) {
                performDiceRollInternal(latest)
            } else {
                val token = LudoEngine.chooseBestBotMove(latest)
                if (token >= 0) performTokenMoveInternal(latest, token)
            }
        }
    }

    private fun syncIfOnline(state: LudoGameState) {
        val code = state.roomCode ?: return
        viewModelScope.launch {
            repository.syncRoomState(code, state)
        }
    }

    private fun recordOutcomeOnce(state: LudoGameState) {
        val codeKey = state.roomCode
        if (codeKey != null) {
            if (codeKey in settledRooms) return
            settledRooms.add(codeKey)
        } else {
            if (outcomeRecordedForSeq == state.turnSeq) return
            outcomeRecordedForSeq = state.turnSeq
        }

        val profile = currentProfile ?: return
        val mySeat = state.seats.firstOrNull { it.uid == currentUserId }?.seatIndex ?: 0
        val won = state.winnerSeat == mySeat
        val totalPot = if (state.potCoins > 0L) state.potCoins else state.entryFee * state.activePlayerCount
        val adminFee = MatchEconomy.commissionFor(totalPot)
        val winnerPrize = if (totalPot > 0L) MatchEconomy.winnerPrizeFor(totalPot) else 0L
        val prize = if (won) winnerPrize else 0L
        val winnerSeatObj = state.seats.getOrNull(state.winnerSeat)
        val durationSec = ((System.currentTimeMillis() - state.startedAtMillis) / 1000L).toInt().coerceAtLeast(1)
        val opponents = state.seats.filter { it.isActive && it.seatIndex != mySeat }.joinToString(", ") { it.name }

        viewModelScope.launch {
            repository.recordMatchOutcome(
                profile = profile,
                mode = state.mode.name,
                playerCount = state.activePlayerCount,
                won = won,
                rank = if (won) 1 else 2,
                prizeCoins = prize,
                entryFee = state.entryFee,
                potCoins = totalPot,
                commissionCoins = adminFee,
                winnerUid = winnerSeatObj?.uid.orEmpty(),
                winnerName = winnerSeatObj?.name.orEmpty(),
                opponentSummary = opponents.ifBlank { "Royal Table" },
                roomCode = codeKey,
                durationSec = durationSec,
                matchSeed = state.startedAtMillis.toString(),
                country = activeCountry(profile)
            ).onSuccess { newlySettled ->
                if (newlySettled && won && prize > 0L) {
                    _rewardPopupCoins.value = prize
                }
            }.onFailure {
                if (codeKey != null) settledRooms.remove(codeKey)
                showToast(it.localizedMessage ?: "Match payout sync failed")
            }
        }
    }

    // ---------- CHAT & EMOJI ----------

    fun sendChat(text: String, kind: String = "CHAT") {
        val clean = text.trim()
        if (clean.isEmpty()) return
        val profile = currentProfile ?: UserProfile(userId = currentUserId, username = "Player")
        val room = _activeRoom.value
        if (kind == "EMOJI") {
            spawnFloatingReaction(profile.username, clean)
        }
        if (room != null) {
            viewModelScope.launch {
                repository.sendRoomMessage(room, profile, clean, kind)
                    .onFailure { showToast("Message failed to send") }
            }
        } else {
            val localMsg = ChatMessage(
                id = "l_${System.currentTimeMillis()}",
                roomCode = "LOCAL",
                senderUid = currentUserId,
                senderName = profile.username,
                text = clean,
                kind = kind
            )
            _localChat.value = (_localChat.value + localMsg).takeLast(50)
        }
    }

    private fun spawnFloatingReaction(senderName: String, emoji: String) {
        val item = FloatingReaction(System.currentTimeMillis(), senderName, emoji)
        _floatingReactions.value = _floatingReactions.value + item
        viewModelScope.launch {
            delay(2600L)
            _floatingReactions.value = _floatingReactions.value.filterNot { it.id == item.id }
        }
    }

    // ---------- ADMIN & REPORTS ----------

    fun startAdminObservers() {
        if (!isAdmin || adminObserverJobs.isNotEmpty()) return
        adminObserverJobs = listOf(
            viewModelScope.launch {
                repository.observeAdminUsers()
                    .catch { Log.w(TAG, "Admin users stream error", it) }
                    .collect { _adminUsers.value = it }
            },
            viewModelScope.launch {
                repository.observeAdminReports()
                    .catch { Log.w(TAG, "Admin reports stream error", it) }
                    .collect { _adminReports.value = it }
            },
            viewModelScope.launch {
                repository.observeAllRoomsForAdmin()
                    .catch { Log.w(TAG, "Admin rooms stream error", it) }
                    .collect { _adminRooms.value = it }
            },
            viewModelScope.launch {
                repository.observeAllWalletRequestsForAdmin()
                    .catch { Log.w(TAG, "Admin wallet requests stream error", it) }
                    .collect { _adminWalletRequests.value = it }
            },
            viewModelScope.launch {
                repository.observeAdminCommissions()
                    .catch { Log.w(TAG, "Admin commissions stream error", it) }
                    .collect { _adminCommissions.value = it }
            }
        )
    }

    fun submitWalletRequest(
        kind: String,
        country: String,
        method: String,
        amountLocal: Long,
        accountDetail: String,
        referenceId: String,
        onSuccess: () -> Unit = {}
    ) {
        val profile = currentProfile ?: run {
            showToast("Profile still loading, try again shortly.")
            return
        }
        val normCountry = PaymentRegions.normalizeCountry(country)
        viewModelScope.launch {
            _isBusy.value = true
            preferencesManager.setCountry(normCountry)
            repository.updateUserCountry(normCountry)
            repository.submitWalletRequest(
                profile = profile.copy(country = normCountry),
                kind = kind,
                country = normCountry,
                method = method,
                amountLocal = amountLocal,
                accountDetail = accountDetail,
                referenceId = referenceId
            ).onSuccess {
                soundManager.playTap()
                val label = if (kind == "DEPOSIT") "Deposit" else "Withdrawal"
                showToast("$label PENDING! Admin ले approve गरेपछि मात्र Approve हुनेछ।")
                pushNotification("$label Pending", "Waiting for Admin approval before balance updates.")
                onSuccess()
            }.onFailure { err ->
                showToast(err.localizedMessage ?: "Could not submit request")
            }
            _isBusy.value = false
        }
    }

    fun reviewWalletRequest(request: WalletRequest, approve: Boolean, note: String) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.reviewWalletRequest(request, approve, note)
                .onSuccess {
                    soundManager.playTap()
                    showToast(if (approve) "Request approved & balance updated!" else "Request rejected.")
                }
                .onFailure { err ->
                    showToast(err.localizedMessage ?: "Could not update request")
                }
            _isBusy.value = false
        }
    }

    fun adminAdjustCoins(targetUser: UserProfile, delta: Long) {
        viewModelScope.launch {
            val reason = if (delta >= 0) "Admin Bonus Grant" else "Admin Balance Adjustment"
            repository.adminAdjustCoins(targetUser, delta, reason)
                .onSuccess { showToast("Updated ${targetUser.username}'s coins") }
                .onFailure { showToast(it.localizedMessage ?: "Admin update failed") }
        }
    }

    fun submitSupportReport(category: String, message: String, onDone: () -> Unit = {}) {
        val profile = currentProfile ?: return
        viewModelScope.launch {
            repository.submitReport(profile, category, message)
                .onSuccess {
                    showToast("Report submitted to Admin team.")
                    onDone()
                }
                .onFailure { showToast(it.localizedMessage ?: "Could not submit report") }
        }
    }

    fun resolveReport(reportId: String) {
        viewModelScope.launch {
            repository.resolveReport(reportId)
                .onSuccess { showToast("Report marked resolved") }
                .onFailure { showToast(it.localizedMessage ?: "Could not resolve report") }
        }
    }

    fun adminRefundRoom(roomCode: String) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.adminRefundRoom(roomCode)
                .onSuccess { showToast("Room $roomCode refunded successfully (Entry fees returned)") }
                .onFailure { showToast(it.localizedMessage ?: "Could not refund room") }
            _isBusy.value = false
        }
    }

    private fun handleFlowError(error: Throwable, fallback: String): UiState.Error {
        val fsError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (fsError == null && error is CancellationException) throw error
        val root = fsError ?: error
        Log.w(TAG, fallback, root)
        return UiState.Error(root.message ?: fallback)
    }

    override fun onCleared() {
        super.onCleared()
        botTurnJob?.cancel()
        snakeBotJob?.cancel()
        stopRoomObservers()
        adminObserverJobs.forEach { it.cancel() }
        soundManager.release()
    }

    companion object {
        private const val TAG = "RoyalLudoVM"
    }
}
