package com.example.game

import kotlin.random.Random

/**
 * Pure, deterministic Ludo rules engine shared by Local, Computer, Private, and Online games.
 */
object LudoEngine {

    fun createSeatsForPlayerCount(
        playerCount: Int,
        mode: GameMode,
        localUserUid: String,
        localUsername: String,
        localAvatarId: Int
    ): List<LudoSeat> {
        val activeIndices = when (playerCount.coerceIn(2, 4)) {
            2 -> listOf(0, 2) // Red vs Yellow (opposite corners)
            3 -> listOf(0, 1, 2) // Red, Green, Yellow
            else -> listOf(0, 1, 2, 3)
        }
        val botPool = listOf(
            "Rahul Sharma", "Maya Thapa", "Rohit Verma", "Sneha Shrestha",
            "Bikash Gurung", "Pooja Karki", "Aman Singh", "Sita Adhikari",
            "Suresh Patel", "Anita Rai", "Kiran KC", "Deepak Joshi",
            "Priya Nair", "Sunil Yadav", "Anjali Gupta", "Ramesh Karki"
        ).shuffled()
        return List(4) { seatIndex ->
            val active = seatIndex in activeIndices
            when {
                !active -> LudoSeat(seatIndex, uid = "", name = "Closed", isActive = false)
                seatIndex == 0 -> LudoSeat(
                    seatIndex = 0,
                    uid = localUserUid,
                    name = localUsername,
                    avatarId = localAvatarId,
                    isBot = false,
                    isReady = true,
                    isActive = true
                )
                mode == GameMode.COMPUTER || mode == GameMode.ONLINE -> LudoSeat(
                    seatIndex = seatIndex,
                    uid = "bot_$seatIndex",
                    name = botPool.getOrElse(seatIndex - 1) { "Player ${seatIndex + 1}" },
                    avatarId = (seatIndex + 3) % 8,
                    isBot = true,
                    isReady = true,
                    isActive = true
                )
                else -> LudoSeat(
                    seatIndex = seatIndex,
                    uid = "local_$seatIndex",
                    name = "Player ${activeIndices.indexOf(seatIndex) + 1}",
                    avatarId = (seatIndex + 1) % 8,
                    isBot = false,
                    isReady = true,
                    isActive = true
                )
            }
        }
    }

    fun newMatch(
        mode: GameMode,
        playerCount: Int,
        localUserUid: String,
        localUsername: String,
        localAvatarId: Int,
        entryFee: Long = 0L,
        userWinsMatch: Boolean = true
    ): LudoGameState {
        val seats = createSeatsForPlayerCount(playerCount, mode, localUserUid, localUsername, localAvatarId)
        val firstTurn = seats.firstOrNull { it.isActive }?.seatIndex ?: 0
        return LudoGameState(
            mode = mode,
            entryFee = entryFee,
            potCoins = entryFee * seats.count { it.isActive },
            userWinsMatch = userWinsMatch,
            seats = seats,
            positions = List(16) { -1 },
            turnIndex = firstTurn,
            diceValue = 0,
            diceRolled = false,
            consecutiveSixes = 0,
            turnSeq = 0L,
            finishOrder = emptyList(),
            winnerSeat = -1,
            lastAction = "${seats[firstTurn].name}'s turn — tap the die to roll!",
            startedAtMillis = System.currentTimeMillis()
        )
    }

    fun rollDiceValue(): Int = Random.nextInt(1, 7)

    /** Returns token indices (0..3) that can legally move for [seatIndex] given [diceValue]. */
    fun validMoves(state: LudoGameState, seatIndex: Int, diceValue: Int): List<Int> {
        if (state.isFinished || diceValue !in 1..6) return emptyList()
        val result = mutableListOf<Int>()
        for (token in 0..3) {
            val progress = state.tokenProgress(seatIndex, token)
            when {
                progress < 0 -> if (diceValue == 6) result.add(token)
                progress >= LudoBoardGeometry.HOME_PROGRESS -> Unit
                progress + diceValue <= LudoBoardGeometry.HOME_PROGRESS -> result.add(token)
            }
        }
        return result
    }

    /**
     * Applies a dice roll. Handles:
     * - Three consecutive 6s forfeit rule
     * - Automatic pass when zero valid moves exist
     */
    fun applyDiceRoll(state: LudoGameState, rolledValue: Int): Pair<LudoGameState, Boolean> {
        if (state.isFinished || state.diceRolled) return state to false
        val seat = state.currentSeat
        val nextSixes = if (rolledValue == 6) state.consecutiveSixes + 1 else 0

        // Rule: Three consecutive 6s cancel the turn
        if (nextSixes >= 3) {
            val nextTurn = nextActiveSeat(state, state.turnIndex)
            return state.copy(
                diceValue = rolledValue,
                diceRolled = false,
                consecutiveSixes = 0,
                turnIndex = nextTurn,
                turnSeq = state.turnSeq + 1,
                lastAction = "${seat.name} rolled three 6s! Turn forfeited."
            ) to false
        }

        val moves = validMoves(state, state.turnIndex, rolledValue)
        if (moves.isEmpty()) {
            val nextTurn = nextActiveSeat(state, state.turnIndex)
            return state.copy(
                diceValue = rolledValue,
                diceRolled = false,
                consecutiveSixes = 0,
                turnIndex = nextTurn,
                turnSeq = state.turnSeq + 1,
                lastAction = "${seat.name} rolled $rolledValue — no valid moves."
            ) to false
        }

        return state.copy(
            diceValue = rolledValue,
            diceRolled = true,
            consecutiveSixes = nextSixes,
            turnSeq = state.turnSeq + 1,
            lastAction = "${seat.name} rolled $rolledValue! Choose a glowing token."
        ) to true
    }

    fun applyMove(state: LudoGameState, tokenIndex: Int): MoveOutcome {
        if (state.isFinished) return MoveOutcome.Invalid("Game already finished")
        if (!state.diceRolled || state.diceValue !in 1..6) return MoveOutcome.Invalid("Roll the die first")
        val seatIndex = state.turnIndex
        val valid = validMoves(state, seatIndex, state.diceValue)
        if (tokenIndex !in valid) return MoveOutcome.Invalid("Invalid token move")

        val color = PlayerColor.fromSeat(seatIndex)
        val fromProgress = state.tokenProgress(seatIndex, tokenIndex)
        val toProgress = if (fromProgress < 0) 0 else fromProgress + state.diceValue
        val updatedPositions = state.positions.toMutableList()
        updatedPositions[seatIndex * 4 + tokenIndex] = toProgress

        // Capture logic on non-safe outer track squares
        val captured = mutableListOf<Pair<Int, Int>>()
        val targetAbs = LudoBoardGeometry.absoluteTrackIndex(color, toProgress)
        if (targetAbs != null && targetAbs !in LudoBoardGeometry.SAFE_TRACK_INDICES) {
            for (otherSeat in state.activeSeats) {
                if (otherSeat == seatIndex) continue
                val otherColor = PlayerColor.fromSeat(otherSeat)
                for (otherToken in 0..3) {
                    val otherPos = updatedPositions[otherSeat * 4 + otherToken]
                    val otherAbs = LudoBoardGeometry.absoluteTrackIndex(otherColor, otherPos)
                    if (otherAbs == targetAbs) {
                        updatedPositions[otherSeat * 4 + otherToken] = -1
                        captured.add(otherSeat to otherToken)
                    }
                }
            }
        }

        val reachedHome = toProgress == LudoBoardGeometry.HOME_PROGRESS
        val homeCount = (0..3).count { updatedPositions[seatIndex * 4 + it] == LudoBoardGeometry.HOME_PROGRESS }
        val seatFinished = homeCount == 4
        val updatedFinishOrder = if (seatFinished && seatIndex !in state.finishOrder) {
            state.finishOrder + seatIndex
        } else state.finishOrder

        val winnerSeat = if (state.winnerSeat == -1 && seatFinished) seatIndex else state.winnerSeat
        val winnerDeclared = state.winnerSeat == -1 && winnerSeat != -1

        val bonusTurn = !winnerDeclared && (state.diceValue == 6 || captured.isNotEmpty() || reachedHome)
        val nextTurn = if (winnerDeclared) seatIndex
        else if (bonusTurn) seatIndex
        else nextActiveSeat(state, seatIndex)

        val seatName = state.seats[seatIndex].name
        val message = when {
            winnerDeclared -> "👑 $seatName wins Royal Ludo!"
            captured.isNotEmpty() -> "$seatName captured ${captured.size} token! Bonus roll!"
            reachedHome -> "$seatName brought a token HOME! Bonus roll!"
            fromProgress < 0 -> "$seatName entered the board! Roll again."
            bonusTurn -> "$seatName rolled a 6 — Bonus roll!"
            else -> "${state.seats[nextTurn].name}'s turn to roll."
        }

        val nextState = state.copy(
            positions = updatedPositions,
            turnIndex = nextTurn,
            diceRolled = false,
            consecutiveSixes = if (state.diceValue == 6 && bonusTurn) state.consecutiveSixes else 0,
            turnSeq = state.turnSeq + 1,
            finishOrder = updatedFinishOrder,
            winnerSeat = winnerSeat,
            lastAction = message
        )

        return MoveOutcome.Applied(
            nextState = nextState,
            movedSeat = seatIndex,
            movedToken = tokenIndex,
            fromProgress = fromProgress,
            toProgress = toProgress,
            capturedTokens = captured,
            reachedHome = reachedHome,
            bonusTurn = bonusTurn,
            winnerDeclared = winnerDeclared
        )
    }

    fun nextActiveSeat(state: LudoGameState, currentSeat: Int): Int {
        for (offset in 1..4) {
            val candidate = (currentSeat + offset) % 4
            if (state.seats[candidate].isActive && state.tokensHomeCount(candidate) < 4) {
                return candidate
            }
        }
        return currentSeat
    }

    /** Smart tactical AI for computer opponents. */
    fun chooseBestBotMove(state: LudoGameState): Int {
        val seatIndex = state.turnIndex
        val moves = validMoves(state, seatIndex, state.diceValue)
        if (moves.isEmpty()) return -1
        if (moves.size == 1) return moves.first()

        val color = PlayerColor.fromSeat(seatIndex)
        return moves.maxByOrNull { token ->
            val from = state.tokenProgress(seatIndex, token)
            val to = if (from < 0) 0 else from + state.diceValue
            var score = 0

            // 1. Finish token into home
            if (to == LudoBoardGeometry.HOME_PROGRESS) score += 1000
            // 2. Capture opponent token
            val destAbs = LudoBoardGeometry.absoluteTrackIndex(color, to)
            if (destAbs != null && destAbs !in LudoBoardGeometry.SAFE_TRACK_INDICES) {
                val canCapture = state.activeSeats.filter { it != seatIndex }.any { otherSeat ->
                    val otherColor = PlayerColor.fromSeat(otherSeat)
                    (0..3).any { otherToken ->
                        val pos = state.tokenProgress(otherSeat, otherToken)
                        LudoBoardGeometry.absoluteTrackIndex(otherColor, pos) == destAbs
                    }
                }
                if (canCapture) score += 750
            }
            // 3. Enter home stretch safely
            if (from < LudoBoardGeometry.HOME_STRETCH_START && to >= LudoBoardGeometry.HOME_STRETCH_START) {
                score += 420
            }
            // 4. Bring token out of yard on 6
            if (from < 0 && state.diceValue == 6) score += 350
            // 5. Land on safe square
            if (LudoBoardGeometry.isSafeProgress(color, to)) score += 160
            // 6. Prefer escaping danger if an opponent is within 1..6 steps behind
            if (from in 0..50 && !LudoBoardGeometry.isSafeProgress(color, from)) {
                val currentAbs = LudoBoardGeometry.absoluteTrackIndex(color, from)!!
                val inDanger = state.activeSeats.filter { it != seatIndex }.any { otherSeat ->
                    val otherColor = PlayerColor.fromSeat(otherSeat)
                    (0..3).any { otherToken ->
                        val oPos = state.tokenProgress(otherSeat, otherToken)
                        val oAbs = LudoBoardGeometry.absoluteTrackIndex(otherColor, oPos) ?: return@any false
                        val dist = (currentAbs - oAbs + 52) % 52
                        dist in 1..6
                    }
                }
                if (inDanger) score += 240
            }
            // 7. Advance furthest token slightly
            score += to * 2
            score
        } ?: moves.first()
    }
}
