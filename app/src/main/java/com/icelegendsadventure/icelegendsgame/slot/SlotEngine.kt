package com.icelegendsadventure.icelegendsgame.slot

import kotlin.math.max
import kotlin.random.Random

enum class SlotSymbol(val asset: String, val displayName: String, val pay3: Int, val pay4: Int, val pay5: Int) {
    WILD("sliced/head_joker.png", "Joker Wild", 40, 160, 800),
    CROWN("sliced/crown.png", "Crown", 30, 120, 500),
    CHALICE("sliced/chalice.png", "Chalice", 24, 80, 320),
    RING("sliced/ring.png", "Ring", 20, 70, 250),
    HOURGLASS("sliced/hourglass.png", "Hourglass", 16, 55, 180),
    BAR("sliced/bar.png", "BAR", 14, 45, 140),
    BELLS("sliced/bells.png", "Bells", 12, 36, 110),
    GEM_BLUE("sliced/gem_blue.png", "Ice Gem", 10, 30, 90),
    GEM_RED("sliced/gem_red.png", "Ruby Gem", 10, 28, 80),
    FISH_GOLD("sliced/fish_gold.png", "Gold Fish", 8, 22, 60),
    FISH_ICE("sliced/fish_ice.png", "Ice Fish", 8, 20, 55),
    LOLLIPOP("sliced/lollipop.png", "Lollipop", 6, 16, 40),
    CANDY_HEART("sliced/candy_heart.png", "Candy Heart", 5, 14, 32),
    CHERRY("sliced/cherry.png", "Cherries", 5, 12, 28),
    WATERMELON("sliced/watermelon.png", "Watermelon", 4, 10, 24),
    BANANA("sliced/banana.png", "Bananas", 4, 10, 20);

    fun pay(count: Int): Int = when {
        count >= 5 -> pay5
        count == 4 -> pay4
        count == 3 -> pay3
        else -> 0
    }
}

enum class JackpotTier(val multiplier: Int) {
    NONE(0),
    MINI(20),
    MINOR(50),
    MAJOR(150),
    GRAND(1000);

    fun amount(bet: Int): Int = bet * multiplier
}

data class Cell(val reel: Int, val row: Int)

data class LineWin(
    val line: Int,
    val symbol: SlotSymbol,
    val count: Int,
    val payout: Int,
    val cells: List<Cell>,
)

data class SpinResult(
    val grid: List<List<SlotSymbol>>,
    val lineWins: List<LineWin>,
    val jackpot: JackpotTier,
    val jackpotPayout: Int,
    val totalWin: Int,
) {
    val winningCells: Set<Cell>
        get() = lineWins.flatMap { it.cells }.toSet()

    val wildCount: Int
        get() = grid.sumOf { reel -> reel.count { it == SlotSymbol.WILD } }

    val fishCount: Int
        get() = grid.sumOf { reel -> reel.count { it == SlotSymbol.FISH_GOLD } }

    val bonusTriggered: Boolean
        get() = wildCount >= BONUS_WILDS

    val fishingTriggered: Boolean
        get() = fishCount >= BONUS_FISH
}

const val BONUS_WILDS = 3
const val BONUS_FISH = 3

class SlotEngine(private val rng: Random = Random.Default) {
    fun strip(reel: Int): List<SlotSymbol> = STRIPS[reel]

    fun spin(totalBet: Int): SpinResult {
        val grid = List(REELS) { reel ->
            val strip = STRIPS[reel]
            val start = rng.nextInt(strip.size)
            List(ROWS) { row -> strip[(start + row) % strip.size] }
        }
        return evaluate(grid, totalBet)
    }

    fun evaluate(grid: List<List<SlotSymbol>>, totalBet: Int): SpinResult {
        val lineBet = max(1, totalBet / LINE_COUNT)
        val wins = mutableListOf<LineWin>()
        var jackpot = JackpotTier.NONE
        PAYLINES.forEachIndexed { index, line ->
            val path = List(REELS) { reel -> grid[reel][line[reel]] }
            val resolved = resolve(path) ?: return@forEachIndexed
            val payout = resolved.first.pay(resolved.second) * lineBet
            if (payout <= 0) return@forEachIndexed
            val cells = List(resolved.second) { reel -> Cell(reel, line[reel]) }
            wins += LineWin(index, resolved.first, resolved.second, payout, cells)
            jackpot = upgradeJackpot(jackpot, resolved.first, resolved.second)
        }
        val jackpotPay = jackpot.amount(totalBet)
        return SpinResult(grid, wins, jackpot, jackpotPay, wins.sumOf { it.payout } + jackpotPay)
    }

    private fun upgradeJackpot(current: JackpotTier, symbol: SlotSymbol, count: Int): JackpotTier {
        val next = when {
            symbol == SlotSymbol.WILD && count >= 5 -> JackpotTier.GRAND
            symbol == SlotSymbol.CROWN && count >= 3 -> JackpotTier.MAJOR
            symbol == SlotSymbol.BAR && count >= 3 -> JackpotTier.MINOR
            symbol == SlotSymbol.BELLS && count >= 3 -> JackpotTier.MINI
            else -> JackpotTier.NONE
        }
        return if (next.ordinal > current.ordinal) next else current
    }

    private fun resolve(path: List<SlotSymbol>): Pair<SlotSymbol, Int>? {
        var paying: SlotSymbol? = null
        var count = 0
        for (symbol in path) {
            when {
                symbol == SlotSymbol.WILD -> count += 1
                paying == null -> {
                    paying = symbol
                    count += 1
                }
                symbol == paying -> count += 1
                else -> break
            }
        }
        if (count < 3) return null
        return (paying ?: SlotSymbol.WILD) to count
    }

    companion object {
        const val REELS = 5
        const val ROWS = 3
        const val LINE_COUNT = 20

        val PAYLINES = listOf(
            listOf(1, 1, 1, 1, 1),
            listOf(0, 0, 0, 0, 0),
            listOf(2, 2, 2, 2, 2),
            listOf(0, 1, 2, 1, 0),
            listOf(2, 1, 0, 1, 2),
            listOf(0, 0, 1, 2, 2),
            listOf(2, 2, 1, 0, 0),
            listOf(1, 0, 0, 0, 1),
            listOf(1, 2, 2, 2, 1),
            listOf(0, 1, 1, 1, 0),
            listOf(2, 1, 1, 1, 2),
            listOf(0, 1, 0, 1, 0),
            listOf(2, 1, 2, 1, 2),
            listOf(1, 0, 1, 0, 1),
            listOf(1, 2, 1, 2, 1),
            listOf(0, 0, 0, 1, 2),
            listOf(2, 2, 2, 1, 0),
            listOf(1, 1, 0, 1, 1),
            listOf(1, 1, 2, 1, 1),
            listOf(0, 2, 0, 2, 0),
        )

        private val STRIPS = listOf(
            listOf(
                SlotSymbol.CHERRY, SlotSymbol.BANANA, SlotSymbol.WATERMELON, SlotSymbol.CANDY_HEART,
                SlotSymbol.LOLLIPOP, SlotSymbol.FISH_ICE, SlotSymbol.GEM_BLUE, SlotSymbol.BELLS,
                SlotSymbol.CHERRY, SlotSymbol.BANANA, SlotSymbol.BAR, SlotSymbol.FISH_GOLD,
                SlotSymbol.WILD, SlotSymbol.CANDY_HEART, SlotSymbol.WATERMELON, SlotSymbol.GEM_RED,
                SlotSymbol.HOURGLASS, SlotSymbol.CHERRY, SlotSymbol.LOLLIPOP, SlotSymbol.RING,
                SlotSymbol.BANANA, SlotSymbol.FISH_ICE, SlotSymbol.BELLS, SlotSymbol.CHALICE,
                SlotSymbol.CHERRY, SlotSymbol.WATERMELON, SlotSymbol.CANDY_HEART, SlotSymbol.CROWN,
                SlotSymbol.WILD, SlotSymbol.GEM_BLUE, SlotSymbol.LOLLIPOP, SlotSymbol.FISH_GOLD,
            ),
            listOf(
                SlotSymbol.BANANA, SlotSymbol.CHERRY, SlotSymbol.LOLLIPOP, SlotSymbol.WATERMELON,
                SlotSymbol.FISH_GOLD, SlotSymbol.CANDY_HEART, SlotSymbol.GEM_RED, SlotSymbol.BAR,
                SlotSymbol.WILD, SlotSymbol.CHERRY, SlotSymbol.BANANA, SlotSymbol.BELLS,
                SlotSymbol.FISH_ICE, SlotSymbol.HOURGLASS, SlotSymbol.WATERMELON, SlotSymbol.CANDY_HEART,
                SlotSymbol.GEM_BLUE, SlotSymbol.RING, SlotSymbol.CHERRY, SlotSymbol.LOLLIPOP,
                SlotSymbol.CHALICE, SlotSymbol.BANANA, SlotSymbol.FISH_GOLD, SlotSymbol.BELLS,
                SlotSymbol.CROWN, SlotSymbol.WILD, SlotSymbol.CANDY_HEART, SlotSymbol.GEM_RED,
                SlotSymbol.CHERRY, SlotSymbol.BAR, SlotSymbol.LOLLIPOP, SlotSymbol.FISH_ICE,
            ),
            listOf(
                SlotSymbol.WATERMELON, SlotSymbol.BANANA, SlotSymbol.CHERRY, SlotSymbol.CANDY_HEART,
                SlotSymbol.BELLS, SlotSymbol.LOLLIPOP, SlotSymbol.FISH_ICE, SlotSymbol.GEM_BLUE,
                SlotSymbol.WILD, SlotSymbol.BAR, SlotSymbol.CHERRY, SlotSymbol.HOURGLASS,
                SlotSymbol.BANANA, SlotSymbol.FISH_GOLD, SlotSymbol.RING, SlotSymbol.LOLLIPOP,
                SlotSymbol.WATERMELON, SlotSymbol.CANDY_HEART, SlotSymbol.CHALICE, SlotSymbol.GEM_RED,
                SlotSymbol.BELLS, SlotSymbol.CHERRY, SlotSymbol.CROWN, SlotSymbol.BANANA,
                SlotSymbol.FISH_ICE, SlotSymbol.WILD, SlotSymbol.BAR, SlotSymbol.WATERMELON,
                SlotSymbol.GEM_BLUE, SlotSymbol.CANDY_HEART, SlotSymbol.FISH_GOLD, SlotSymbol.CHERRY,
            ),
            listOf(
                SlotSymbol.CANDY_HEART, SlotSymbol.CHERRY, SlotSymbol.BANANA, SlotSymbol.LOLLIPOP,
                SlotSymbol.WATERMELON, SlotSymbol.GEM_RED, SlotSymbol.FISH_GOLD, SlotSymbol.BELLS,
                SlotSymbol.WILD, SlotSymbol.BAR, SlotSymbol.CHERRY, SlotSymbol.HOURGLASS,
                SlotSymbol.BANANA, SlotSymbol.FISH_ICE, SlotSymbol.RING, SlotSymbol.CANDY_HEART,
                SlotSymbol.LOLLIPOP, SlotSymbol.GEM_BLUE, SlotSymbol.CHALICE, SlotSymbol.WATERMELON,
                SlotSymbol.BELLS, SlotSymbol.CHERRY, SlotSymbol.WATERMELON, SlotSymbol.CROWN,
                SlotSymbol.BANANA, SlotSymbol.BAR, SlotSymbol.WILD, SlotSymbol.CANDY_HEART,
                SlotSymbol.GEM_RED, SlotSymbol.FISH_ICE, SlotSymbol.WATERMELON, SlotSymbol.CHERRY,
            ),
            listOf(
                SlotSymbol.BANANA, SlotSymbol.WATERMELON, SlotSymbol.CHERRY, SlotSymbol.CANDY_HEART,
                SlotSymbol.WILD, SlotSymbol.FISH_ICE, SlotSymbol.BELLS, SlotSymbol.GEM_BLUE,
                SlotSymbol.CHERRY, SlotSymbol.BAR, SlotSymbol.BANANA, SlotSymbol.FISH_GOLD,
                SlotSymbol.HOURGLASS, SlotSymbol.LOLLIPOP, SlotSymbol.WATERMELON, SlotSymbol.RING,
                SlotSymbol.CANDY_HEART, SlotSymbol.GEM_RED, SlotSymbol.CHERRY, SlotSymbol.CHALICE,
                SlotSymbol.WILD, SlotSymbol.BANANA, SlotSymbol.BELLS, SlotSymbol.FISH_ICE,
                SlotSymbol.LOLLIPOP, SlotSymbol.CROWN, SlotSymbol.WATERMELON, SlotSymbol.BAR,
                SlotSymbol.CHERRY, SlotSymbol.CANDY_HEART, SlotSymbol.GEM_BLUE, SlotSymbol.LOLLIPOP,
            ),
        )
    }
}
