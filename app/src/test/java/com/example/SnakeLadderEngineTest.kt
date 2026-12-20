package com.example

import com.example.game.JumpKind
import com.example.game.SnakeLadderEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SnakeLadderEngineTest {

    @Test
    fun squareToRowCol_zigZagMatchesClassicBoard() {
        assertEquals(9 to 0, SnakeLadderEngine.squareToRowCol(1))
        assertEquals(9 to 9, SnakeLadderEngine.squareToRowCol(10))
        assertEquals(8 to 9, SnakeLadderEngine.squareToRowCol(11))
        assertEquals(8 to 0, SnakeLadderEngine.squareToRowCol(20))
        assertEquals(0 to 9, SnakeLadderEngine.squareToRowCol(91))
        assertEquals(0 to 0, SnakeLadderEngine.squareToRowCol(100))
    }

    @Test
    fun ladderClimb_advancesPlayerToTop() {
        val start = SnakeLadderEngine.newMatch(vsComputer = true, playerCount = 2, localUsername = "Hero", localAvatarId = 0)
        val result = SnakeLadderEngine.applyRoll(start, 4) // 0 + 4 = 4 -> ladder to 25
        assertEquals(JumpKind.LADDER, result.jumpKind)
        assertEquals(4, result.jumpedFrom)
        assertEquals(25, result.jumpedTo)
        assertEquals(25, result.nextState.players[0].position)
        assertEquals(2, result.nextState.turnIndex) // 2P uses seats 0 and 2
    }

    @Test
    fun snakeBite_slidesPlayerToTail() {
        val base = SnakeLadderEngine.newMatch(vsComputer = true, playerCount = 2, localUsername = "Hero", localAvatarId = 0)
        val placed = base.copy(players = base.players.map { if (it.seatIndex == 0) it.copy(position = 96) else it })
        val result = SnakeLadderEngine.applyRoll(placed, 3) // 96 + 3 = 99 -> snake to 41
        assertEquals(JumpKind.SNAKE, result.jumpKind)
        assertEquals(99, result.jumpedFrom)
        assertEquals(41, result.jumpedTo)
        assertEquals(41, result.nextState.players[0].position)
    }

    @Test
    fun exactRollTo100_bouncesIfExceededAndWinsWhenExact() {
        val base = SnakeLadderEngine.newMatch(vsComputer = false, playerCount = 2, localUsername = "Hero", localAvatarId = 0)
        val nearEnd = base.copy(players = base.players.map { if (it.seatIndex == 0) it.copy(position = 98) else it })

        val bounce = SnakeLadderEngine.applyRoll(nearEnd, 5)
        assertTrue(bounce.bounced)
        assertFalse(bounce.winnerDeclared)
        assertEquals(98, bounce.nextState.players[0].position)

        val win = SnakeLadderEngine.applyRoll(nearEnd, 2)
        assertTrue(win.winnerDeclared)
        assertEquals(0, win.nextState.winnerSeat)
        assertEquals(100, win.nextState.players[0].position)
    }

    @Test
    fun rollingSix_grantsBonusTurn() {
        val start = SnakeLadderEngine.newMatch(vsComputer = true, playerCount = 4, localUsername = "Hero", localAvatarId = 0)
        val result = SnakeLadderEngine.applyRoll(start, 6)
        assertTrue(result.bonusTurn)
        assertEquals(0, result.nextState.turnIndex)
        assertEquals(6, result.nextState.players[0].position)
    }
}
