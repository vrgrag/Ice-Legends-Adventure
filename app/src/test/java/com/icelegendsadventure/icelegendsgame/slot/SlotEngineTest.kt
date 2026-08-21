package com.icelegendsadventure.icelegendsgame.slot

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SlotEngineTest {
    @Test
    fun jackpotScalesWithBet() {
        assertEquals(2000, JackpotTier.MINI.amount(100))
        assertEquals(80_000, JackpotTier.GRAND.amount(80))
    }

    @Test
    fun threeCherriesOnCenterLinePay() {
        val engine = SlotEngine()
        val grid = MutableList(5) {
            mutableListOf(SlotSymbol.BANANA, SlotSymbol.CHERRY, SlotSymbol.LOLLIPOP)
        }
        grid[0][1] = SlotSymbol.CHERRY
        grid[1][1] = SlotSymbol.CHERRY
        grid[2][1] = SlotSymbol.CHERRY
        val result = engine.evaluate(grid, 100)
        assertTrue(result.totalWin > 0)
        assertTrue(result.lineWins.isNotEmpty())
    }
}
