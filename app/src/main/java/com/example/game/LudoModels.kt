package com.example.game

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.LudoBlue
import com.example.ui.theme.LudoBlueDark
import com.example.ui.theme.LudoBlueSoft
import com.example.ui.theme.LudoGreen
import com.example.ui.theme.LudoGreenDark
import com.example.ui.theme.LudoGreenSoft
import com.example.ui.theme.LudoRed
import com.example.ui.theme.LudoRedDark
import com.example.ui.theme.LudoRedSoft
import com.example.ui.theme.LudoYellow
import com.example.ui.theme.LudoYellowDark
import com.example.ui.theme.LudoYellowSoft

enum class PlayerColor(
    val seatIndex: Int,
    val label: String,
    val startOffset: Int,
    val color: Color,
    val darkColor: Color,
    val softColor: Color
) {
    YELLOW(0, "Yellow", 0, LudoYellow, LudoYellowDark, LudoYellowSoft),
    BLUE(1, "Blue", 13, LudoBlue, LudoBlueDark, LudoBlueSoft),
    RED(2, "Red", 26, LudoRed, LudoRedDark, LudoRedSoft),
    GREEN(3, "Green", 39, LudoGreen, LudoGreenDark, LudoGreenSoft);

    companion object {
        fun fromSeat(index: Int): PlayerColor = entries.getOrElse(index.coerceIn(0, 3)) { YELLOW }
    }
}

enum class GameMode(val label: String) {
    ONLINE("Play Online"),
    PRIVATE("Friends Room"),
    COMPUTER("vs Computer"),
    LOCAL("Pass & Play")
}

data class GridCell(val row: Int, val col: Int)

data class LudoSeat(
    val seatIndex: Int,
    val uid: String = "",
    val name: String = "Open",
    val avatarId: Int = seatIndex,
    val isBot: Boolean = false,
    val isReady: Boolean = false,
    val isActive: Boolean = false
) {
    val color: PlayerColor get() = PlayerColor.fromSeat(seatIndex)
}

/**
 * Full immutable snapshot of a Ludo match.
 * `positions` holds 16 ints: index = seatIndex * 4 + tokenIndex.
 *  -1     = inside home yard
 *  0..50  = steps along the 52-cell main track relative to seat startOffset
 *  51..55 = inside colored home stretch
 *  56     = reached the center home triangle
 */
data class LudoGameState(
    val mode: GameMode = GameMode.COMPUTER,
    val roomCode: String? = null,
    val entryFee: Long = 0L,
    val potCoins: Long = 0L,
    val userWinsMatch: Boolean = true,
    val seats: List<LudoSeat> = List(4) { LudoSeat(it) },
    val positions: List<Int> = List(16) { -1 },
    val turnIndex: Int = 0,
    val diceValue: Int = 0,
    val diceRolled: Boolean = false,
    val consecutiveSixes: Int = 0,
    val turnSeq: Long = 0L,
    val finishOrder: List<Int> = emptyList(),
    val winnerSeat: Int = -1,
    val lastAction: String = "Roll the die to begin!",
    val startedAtMillis: Long = System.currentTimeMillis()
) {
    val activeSeats: List<Int> get() = seats.filter { it.isActive }.map { it.seatIndex }
    val activePlayerCount: Int get() = activeSeats.size
    val currentSeat: LudoSeat get() = seats[turnIndex.coerceIn(0, 3)]
    val isFinished: Boolean get() = winnerSeat in 0..3

    fun tokenProgress(seatIndex: Int, tokenIndex: Int): Int =
        positions.getOrElse(seatIndex * 4 + tokenIndex) { -1 }

    fun tokensHomeCount(seatIndex: Int): Int =
        (0..3).count { tokenProgress(seatIndex, it) == 56 }
}

sealed interface MoveOutcome {
    data class Applied(
        val nextState: LudoGameState,
        val movedSeat: Int,
        val movedToken: Int,
        val fromProgress: Int,
        val toProgress: Int,
        val capturedTokens: List<Pair<Int, Int>>,
        val reachedHome: Boolean,
        val bonusTurn: Boolean,
        val winnerDeclared: Boolean
    ) : MoveOutcome

    data class Invalid(val reason: String) : MoveOutcome
}
