package com.icelegendsadventure.icelegendsgame.slot

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class SlotEngineTest {
    @Test
    fun bonusWheelTriggersRegularly() {
        val engine = SlotEngine(Random(20260821))
        val spins = 200_000
        val hits = (1..spins).count { engine.spin(100).bonusTriggered }
        val rate = hits.toDouble() / spins
        assertTrue("bonus rate was $rate", rate in 0.03..0.08)
    }

    @Test
    fun fishingStaysRarerThanTheWheel() {
        val engine = SlotEngine(Random(20260821))
        val spins = 200_000
        var wheel = 0
        var fishing = 0
        repeat(spins) {
            val result = engine.spin(100)
            if (result.bonusTriggered) wheel += 1
            if (result.fishingTriggered) fishing += 1
        }
        val rate = fishing.toDouble() / spins
        assertTrue("fishing rate was $rate", rate in 0.015..0.04)
        assertTrue("fishing $fishing should be rarer than wheel $wheel", fishing < wheel)
    }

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
