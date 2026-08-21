package com.icelegendsadventure.icelegendsgame

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.time.LocalDate

data class ShopPack(val label: String, val coins: Int, val code: String)

class GameStore private constructor(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences("ice_legends", Context.MODE_PRIVATE)

    var coins by mutableIntStateOf(prefs.getInt("coins", STARTING_COINS))
        private set
    var betIndex by mutableIntStateOf(prefs.getInt("betIndex", 2))
        private set
    var backgroundIndex by mutableIntStateOf(prefs.getInt("bg", 0))
        private set
    var soundOn by mutableStateOf(prefs.getBoolean("sound", true))
        private set
    var hapticOn by mutableStateOf(prefs.getBoolean("haptic", true))
        private set
    var dailyStreak by mutableIntStateOf(prefs.getInt("streak", 0))
        private set
    var lastClaimDay by mutableStateOf(prefs.getString("lastClaim", "").orEmpty())
        private set
    var totalSpins by mutableIntStateOf(prefs.getInt("spins", 0))
        private set
    var biggestWin by mutableIntStateOf(prefs.getInt("biggest", 0))
        private set
    var lifetimeWon by mutableIntStateOf(prefs.getInt("won", 0))
        private set
    var seenDisclaimer by mutableStateOf(prefs.getBoolean("disclaimer", false))
        private set

    val bet: Int get() = BET_STEPS[betIndex.coerceIn(0, BET_STEPS.lastIndex)]
    val backgroundAsset: String get() = BACKGROUNDS[backgroundIndex]
    val canClaimDaily: Boolean get() = lastClaimDay != todayKey()
    val level: Int get() = 1 + totalSpins / 40
    val levelTitle: String
        get() = LEVEL_TITLES[((level - 1) / 4).coerceIn(0, LEVEL_TITLES.lastIndex)]

    fun setSound(value: Boolean) {
        soundOn = value
        save()
    }

    fun setHaptic(value: Boolean) {
        hapticOn = value
        save()
    }

    fun setBackground(index: Int) {
        backgroundIndex = index.coerceIn(0, 2)
        save()
    }

    fun cycleBet(delta: Int) {
        betIndex = (betIndex + delta).coerceIn(0, BET_STEPS.lastIndex)
        save()
    }

    fun maxBet() {
        betIndex = BET_STEPS.lastIndex
        save()
    }

    fun spend(amount: Int): Boolean {
        if (amount > coins) return false
        coins -= amount
        save()
        return true
    }

    fun credit(amount: Int) {
        if (amount <= 0) return
        coins += amount
        lifetimeWon += amount
        if (amount > biggestWin) biggestWin = amount
        save()
    }

    fun registerSpin() {
        totalSpins += 1
        save()
    }

    fun claimDaily(): Int? {
        if (!canClaimDaily) return null
        dailyStreak = if (lastClaimDay.isEmpty() || !isYesterday(lastClaimDay)) {
            1
        } else if (dailyStreak >= 7) {
            1
        } else {
            dailyStreak + 1
        }
        val reward = DAILY_REWARDS[(dailyStreak - 1).coerceIn(0, 6)]
        lastClaimDay = todayKey()
        coins += reward
        save()
        return reward
    }

    fun buyPack(code: String) {
        val pack = SHOP_PACKS.first { it.code == code }
        coins += pack.coins
        save()
    }

    fun acknowledgeDisclaimer() {
        seenDisclaimer = true
        save()
    }

    fun isTodaySlot(day: Int): Boolean {
        if (!canClaimDaily) return false
        if (lastClaimDay.isEmpty()) return day == 1
        if (dailyStreak >= 7) return day == 1
        return day == dailyStreak + 1
    }

    private fun save() {
        prefs.edit()
            .putInt("coins", coins)
            .putInt("betIndex", betIndex)
            .putInt("bg", backgroundIndex)
            .putBoolean("sound", soundOn)
            .putBoolean("haptic", hapticOn)
            .putInt("streak", dailyStreak)
            .putString("lastClaim", lastClaimDay)
            .putInt("spins", totalSpins)
            .putInt("biggest", biggestWin)
            .putInt("won", lifetimeWon)
            .putBoolean("disclaimer", seenDisclaimer)
            .apply()
    }

    companion object {
        const val STARTING_COINS = 12_500
        val BET_STEPS = listOf(20, 40, 80, 100, 200, 400, 800, 1600)
        val DAILY_REWARDS = listOf(500, 800, 1200, 2000, 3500, 6000, 12000)
        val SHOP_PACKS = listOf(
            ShopPack("Frost Pouch", 2500, "pouch"),
            ShopPack("Ice Chest", 8000, "chest"),
            ShopPack("Legend Vault", 25000, "vault"),
            ShopPack("Olympian Bank", 80000, "bank"),
        )
        val BACKGROUNDS = listOf("bg1_asset.webp", "bg2_asset.webp", "bg3_asset.webp")
        val LEVEL_TITLES = listOf(
            "Ice Rookie",
            "Frost Scout",
            "Snow Duelist",
            "Glacier Knight",
            "Storm Herald",
            "Olympian",
        )

        @Volatile
        private var instance: GameStore? = null

        fun get(context: Context): GameStore =
            instance ?: synchronized(this) {
                instance ?: GameStore(context.applicationContext).also { instance = it }
            }

        fun todayKey(): String = LocalDate.now().toString()

        fun isYesterday(key: String): Boolean {
            return try {
                LocalDate.parse(key) == LocalDate.now().minusDays(1)
            } catch (_: Exception) {
                false
            }
        }
    }
}
