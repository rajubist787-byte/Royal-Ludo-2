package com.example

import com.example.game.GameMode
import com.example.game.LudoEngine
import com.example.game.MoveOutcome
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LudoEngineTest {

    @Test
    fun rollSixUnlocksYardAndGrantsBonusTurn() {
        val state = LudoEngine.newMatch(GameMode.LOCAL, 4, "u1", "Alice", 0)
        val (rolled, canMove) = LudoEngine.applyDiceRoll(state, 6)
        assertTrue(canMove)
        val outcome = LudoEngine.applyMove(rolled, 0) as MoveOutcome.Applied
        assertEquals(0, outcome.toProgress)
        assertTrue(outcome.bonusTurn)
        assertEquals(0, outcome.nextState.turnIndex)
    }

    @Test
    fun threeConsecutiveSixesForfeitsTurn() {
        val state = LudoEngine.newMatch(GameMode.LOCAL, 4, "u1", "Alice", 0)
            .copy(consecutiveSixes = 2)
        val (next, canMove) = LudoEngine.applyDiceRoll(state, 6)
        assertFalse(canMove)
        assertEquals(1, next.turnIndex)
        assertEquals(0, next.consecutiveSixes)
    }

    @Test
    fun captureOpponentSendsBackToYardAndGrantsBonus() {
        val base = LudoEngine.newMatch(GameMode.LOCAL, 4, "u1", "Alice", 0)
        val pos = MutableList(16) { -1 }
        // RED at progress 3 -> abs track index 3
        pos[0] = 3
        // GREEN startOffset is 13; progress 44 -> (13+44)%52 = 5
        pos[4] = 44
        val ready = base.copy(positions = pos, turnIndex = 0, diceValue = 2, diceRolled = true)
        val outcome = LudoEngine.applyMove(ready, 0) as MoveOutcome.Applied
        assertEquals(1, outcome.capturedTokens.size)
        assertEquals(-1, outcome.nextState.positions[4])
        assertTrue(outcome.bonusTurn)
    }

    @Test
    fun safeZonePreventsCapture() {
        val base = LudoEngine.newMatch(GameMode.LOCAL, 4, "u1", "Alice", 0)
        val pos = MutableList(16) { -1 }
        // RED at progress 6 -> rolls 2 -> progress 8 (star safe tile!)
        pos[0] = 6
        // GREEN at progress 47 -> (13+47)%52 = 8 (same star safe tile)
        pos[4] = 47
        val ready = base.copy(positions = pos, turnIndex = 0, diceValue = 2, diceRolled = true)
        val outcome = LudoEngine.applyMove(ready, 0) as MoveOutcome.Applied
        assertTrue(outcome.capturedTokens.isEmpty())
        assertEquals(47, outcome.nextState.positions[4])
    }

    @Test
    fun winnerDetectedWhenAllFourTokensReachHome() {
        val base = LudoEngine.newMatch(GameMode.LOCAL, 2, "u1", "Alice", 0)
        val pos = MutableList(16) { -1 }
        pos[0] = 56
        pos[1] = 56
        pos[2] = 56
        pos[3] = 54
        val ready = base.copy(positions = pos, turnIndex = 0, diceValue = 2, diceRolled = true)
        val outcome = LudoEngine.applyMove(ready, 3) as MoveOutcome.Applied
        assertTrue(outcome.winnerDeclared)
        assertEquals(0, outcome.nextState.winnerSeat)
        assertTrue(outcome.nextState.isFinished)
    }
}
