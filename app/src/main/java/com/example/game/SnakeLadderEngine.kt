package com.example.game

import kotlin.random.Random

/**
 * Classic 10x10 Snakes & Ladders (साँप र भर्‍याङ) rules engine.
 * Squares are numbered 1..100 in boustrophedon (zig-zag) order from bottom-left (1) to top-left (100).
 * Position 0 represents a player waiting right off square 1 before their first roll.
 */
data class SnakeLadderJump(
    val from: Int,
    val to: Int,
    val variantIndex: Int = 0
)

data class SnakeLadderPlayer(
    val seatIndex: Int,
    val name: String,
    val avatarId: Int,
    val isBot: Boolean,
    val position: Int = 0,
    val isActive: Boolean = true
)

data class SnakeLadderState(
    val vsComputer: Boolean = true,
    val playerCount: Int = 2,
    val entryFee: Long = 0L,
    val userWinsMatch: Boolean = true,
    val players: List<SnakeLadderPlayer> = emptyList(),
    val turnIndex: Int = 0,
    val diceValue: Int = 1,
    val lastJumpFrom: Int? = null,
    val lastJumpTo: Int? = null,
    val lastJumpKind: JumpKind = JumpKind.NONE,
    val winnerSeat: Int = -1,
    val lastAction: String = "Roll the dice to climb to 100!",
    val turnSeq: Long = 0L,
    val startedAtMillis: Long = System.currentTimeMillis()
) {
    val isFinished: Boolean get() = winnerSeat >= 0
    val currentPlayer: SnakeLadderPlayer get() = players[turnIndex]
    val activeSeats: List<Int> get() = players.filter { it.isActive }.map { it.seatIndex }
}

enum class JumpKind { NONE, LADDER, SNAKE }

data class SnakeRollResult(
    val nextState: SnakeLadderState,
    val pathSteps: List<Int>,
    val jumpKind: JumpKind,
    val jumpedFrom: Int?,
    val jumpedTo: Int?,
    val bounced: Boolean,
    val bonusTurn: Boolean,
    val winnerDeclared: Boolean
)

object SnakeLadderEngine {
    const val BOARD_DIM = 10
    const val WIN_SQUARE = 100

    /**
     * 8 well-spaced ladders climbing upward across the board (from < to).
     */
    val LADDERS: List<SnakeLadderJump> = listOf(
        SnakeLadderJump(4, 25, 0),
        SnakeLadderJump(13, 46, 1),
        SnakeLadderJump(27, 53, 2),
        SnakeLadderJump(33, 49, 3),
        SnakeLadderJump(42, 63, 4),
        SnakeLadderJump(50, 69, 5),
        SnakeLadderJump(62, 81, 6),
        SnakeLadderJump(74, 92, 7)
    )

    /**
     * 8 distinct snakes sliding downward across the board (from > to).
     */
    val SNAKES: List<SnakeLadderJump> = listOf(
        SnakeLadderJump(28, 9, 0),
        SnakeLadderJump(43, 18, 1),
        SnakeLadderJump(54, 31, 2),
        SnakeLadderJump(66, 45, 3),
        SnakeLadderJump(76, 58, 4),
        SnakeLadderJump(89, 53, 5),
        SnakeLadderJump(95, 75, 6),
        SnakeLadderJump(99, 41, 7)
    )

    private val ladderMap: Map<Int, Int> = LADDERS.associate { it.from to it.to }
    private val snakeMap: Map<Int, Int> = SNAKES.associate { it.from to it.to }

    fun newMatch(
        vsComputer: Boolean = true,
        playerCount: Int = 2,
        entryFee: Long = 0L,
        localUsername: String = "Player 1",
        localAvatarId: Int = 0,
        userWinsMatch: Boolean = true
    ): SnakeLadderState {
        val count = playerCount.coerceIn(2, 4)
        val botPool = listOf("Rahul Sharma", "Maya Thapa", "Rohit Verma", "Sneha Shrestha", "Bikash Gurung", "RoyalKing", "Cobra AI", "LudoMaster", "Pooja Karki")
        val shuffledBots = botPool.shuffled()
        val players = List(4) { seat ->
            val active = when (count) {
                2 -> seat == 0 || seat == 2 // Yellow (BL) vs Red (TR)
                3 -> seat == 0 || seat == 1 || seat == 2
                else -> true
            }
            val isHuman = seat == 0 || (!vsComputer && active)
            val name = when {
                seat == 0 -> localUsername.ifBlank { "Player 1" }
                !active -> "Empty"
                vsComputer -> shuffledBots.getOrElse(seat - 1) { "Bot ${seat + 1}" }
                else -> "Player ${seat + 1}"
            }
            val avatar = if (seat == 0) localAvatarId else (seat + 2) % 8
            SnakeLadderPlayer(
                seatIndex = seat,
                name = name,
                avatarId = avatar,
                isBot = active && !isHuman,
                position = 0,
                isActive = active
            )
        }
        val firstTurn = players.first { it.isActive }.seatIndex
        return SnakeLadderState(
            vsComputer = vsComputer,
            playerCount = count,
            entryFee = entryFee,
            userWinsMatch = userWinsMatch,
            players = players,
            turnIndex = firstTurn,
            lastAction = "${players[firstTurn].name}'s turn! Roll the dice."
        )
    }

    fun rollDiceValue(): Int = Random.nextInt(1, 7)

    /**
     * Converts a 1..100 board square into (row, col) grid coordinates where:
     * row 0 is the top row (squares 91..100), row 9 is the bottom row (squares 1..10).
     */
    fun squareToRowCol(square: Int): Pair<Int, Int> {
        val s = square.coerceIn(1, 100) - 1
        val rowFromBottom = s / BOARD_DIM
        val colInRow = s % BOARD_DIM
        val col = if (rowFromBottom % 2 == 0) colInRow else (BOARD_DIM - 1 - colInRow)
        val row = (BOARD_DIM - 1) - rowFromBottom
        return row to col
    }

    /**
     * Returns normalized center (x, y) in grid-cell units for a player token.
     * Position 0 sits cleanly just outside square 1 at the bottom-left edge.
     */
    fun squareCenter(square: Int): Pair<Float, Float> {
        if (square <= 0) return -0.35f to 9.5f
        val (row, col) = squareToRowCol(square)
        return (col + 0.5f) to (row + 0.5f)
    }

    fun applyRoll(state: SnakeLadderState, roll: Int): SnakeRollResult {
        if (state.isFinished) {
            return SnakeRollResult(state, emptyList(), JumpKind.NONE, null, null, false, false, true)
        }
        val clampedRoll = roll.coerceIn(1, 6)
        val player = state.currentPlayer
        val startPos = player.position
        val candidate = startPos + clampedRoll

        if (candidate > WIN_SQUARE) {
            val need = WIN_SQUARE - startPos
            val bonusTurn = clampedRoll == 6
            val nextTurn = if (bonusTurn) state.turnIndex else nextActiveSeat(state, state.turnIndex)
            val nextState = state.copy(
                diceValue = clampedRoll,
                turnIndex = nextTurn,
                lastJumpFrom = null,
                lastJumpTo = null,
                lastJumpKind = JumpKind.NONE,
                lastAction = "${player.name} needs exact $need! Rolled $clampedRoll." +
                    if (bonusTurn) " Roll again!" else "",
                turnSeq = state.turnSeq + 1L
            )
            return SnakeRollResult(
                nextState = nextState,
                pathSteps = emptyList(),
                jumpKind = JumpKind.NONE,
                jumpedFrom = null,
                jumpedTo = null,
                bounced = true,
                bonusTurn = bonusTurn,
                winnerDeclared = false
            )
        }

        val steps = ((startPos + 1)..candidate).toList()
        var finalPos = candidate
        var jumpKind = JumpKind.NONE
        var jumpedFrom: Int? = null
        var jumpedTo: Int? = null

        val ladderTop = ladderMap[candidate]
        val snakeTail = snakeMap[candidate]
        if (ladderTop != null) {
            finalPos = ladderTop
            jumpKind = JumpKind.LADDER
            jumpedFrom = candidate
            jumpedTo = ladderTop
        } else if (snakeTail != null) {
            finalPos = snakeTail
            jumpKind = JumpKind.SNAKE
            jumpedFrom = candidate
            jumpedTo = snakeTail
        }

        val updatedPlayers = state.players.toMutableList()
        updatedPlayers[player.seatIndex] = player.copy(position = finalPos)

        val won = finalPos == WIN_SQUARE
        val bonusTurn = !won && clampedRoll == 6
        val nextTurn = when {
            won -> state.turnIndex
            bonusTurn -> state.turnIndex
            else -> nextActiveSeat(state, state.turnIndex)
        }

        val actionText = when {
            won -> "🏆 ${player.name} reached 100 and WINS!"
            jumpKind == JumpKind.LADDER -> "🪜 ${player.name} climbed $jumpedFrom → $jumpedTo!" + if (bonusTurn) " Bonus roll!" else ""
            jumpKind == JumpKind.SNAKE -> "🐍 Snake bit ${player.name}! $jumpedFrom → $jumpedTo" + if (bonusTurn) " (rolled 6!)" else ""
            bonusTurn -> "🎲 ${player.name} rolled 6! Move to $finalPos & roll again!"
            else -> "${player.name} rolled $clampedRoll → #$finalPos"
        }

        val nextState = state.copy(
            players = updatedPlayers,
            diceValue = clampedRoll,
            turnIndex = nextTurn,
            lastJumpFrom = jumpedFrom,
            lastJumpTo = jumpedTo,
            lastJumpKind = jumpKind,
            winnerSeat = if (won) player.seatIndex else -1,
            lastAction = actionText,
            turnSeq = state.turnSeq + 1L
        )

        return SnakeRollResult(
            nextState = nextState,
            pathSteps = steps,
            jumpKind = jumpKind,
            jumpedFrom = jumpedFrom,
            jumpedTo = jumpedTo,
            bounced = false,
            bonusTurn = bonusTurn,
            winnerDeclared = won
        )
    }

    private fun nextActiveSeat(state: SnakeLadderState, fromSeat: Int): Int {
        for (offset in 1..4) {
            val idx = (fromSeat + offset) % 4
            if (state.players[idx].isActive) return idx
        }
        return fromSeat
    }
}
