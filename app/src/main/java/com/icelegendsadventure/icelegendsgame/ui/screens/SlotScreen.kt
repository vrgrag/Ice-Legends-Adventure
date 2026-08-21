package com.icelegendsadventure.icelegendsgame.ui.screens

import android.view.HapticFeedbackConstants
import android.widget.Toast
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import com.icelegendsadventure.icelegendsgame.AssetBitmaps
import com.icelegendsadventure.icelegendsgame.GameStore
import com.icelegendsadventure.icelegendsgame.audio.Sfx
import com.icelegendsadventure.icelegendsgame.slot.BONUS_FISH
import com.icelegendsadventure.icelegendsgame.slot.BONUS_WILDS
import com.icelegendsadventure.icelegendsgame.slot.Cell
import com.icelegendsadventure.icelegendsgame.slot.JackpotTier
import com.icelegendsadventure.icelegendsgame.slot.SlotEngine
import com.icelegendsadventure.icelegendsgame.slot.SlotSymbol
import com.icelegendsadventure.icelegendsgame.ui.Routes
import com.icelegendsadventure.icelegendsgame.ui.components.AssetImage
import com.icelegendsadventure.icelegendsgame.ui.components.BalancePill
import com.icelegendsadventure.icelegendsgame.ui.components.BetStepper
import com.icelegendsadventure.icelegendsgame.ui.components.BonusRequest
import com.icelegendsadventure.icelegendsgame.ui.components.BonusTeaser
import com.icelegendsadventure.icelegendsgame.ui.components.BonusWheelOverlay
import com.icelegendsadventure.icelegendsgame.ui.components.FeatureTracker
import com.icelegendsadventure.icelegendsgame.ui.components.FishingBonusOverlay
import com.icelegendsadventure.icelegendsgame.ui.components.FishingRequest
import com.icelegendsadventure.icelegendsgame.ui.components.FishingTeaser
import com.icelegendsadventure.icelegendsgame.ui.components.fishingMultiplierLabel
import com.icelegendsadventure.icelegendsgame.ui.components.JackpotStrip
import com.icelegendsadventure.icelegendsgame.ui.components.PillButton
import com.icelegendsadventure.icelegendsgame.ui.components.PillTone
import com.icelegendsadventure.icelegendsgame.ui.components.RoundIconButton
import com.icelegendsadventure.icelegendsgame.ui.components.SceneBackdrop
import com.icelegendsadventure.icelegendsgame.ui.components.SpinButton
import com.icelegendsadventure.icelegendsgame.ui.components.WinBoard
import com.icelegendsadventure.icelegendsgame.ui.components.WinCelebration
import com.icelegendsadventure.icelegendsgame.ui.components.WinEvent
import com.icelegendsadventure.icelegendsgame.ui.components.WinTier
import com.icelegendsadventure.icelegendsgame.ui.components.rememberInfinitePulse
import com.icelegendsadventure.icelegendsgame.ui.theme.Gold
import com.icelegendsadventure.icelegendsgame.ui.theme.Ice
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import kotlin.random.Random

private class ReelState {
    var band by mutableStateOf(listOf(SlotSymbol.CHERRY, SlotSymbol.BANANA, SlotSymbol.WATERMELON))
    val offset = Animatable(0f)
    var rolling by mutableStateOf(false)
}

@Composable
fun SlotScreen(store: GameStore, sfx: Sfx, open: (String) -> Unit, back: () -> Unit) {
    val context = LocalContext.current
    val view = LocalView.current
    val engine = remember { SlotEngine() }
    val reels = remember { List(SlotEngine.REELS) { ReelState() } }
    val scope = rememberCoroutineScope()
    var spinning by remember { mutableStateOf(false) }
    var turbo by remember { mutableStateOf(false) }
    var autoLeft by remember { mutableIntStateOf(0) }
    var lastWin by remember { mutableIntStateOf(0) }
    var lastJackpot by remember { mutableStateOf(JackpotTier.NONE) }
    var wins by remember { mutableStateOf(setOf<Cell>()) }
    var celebration by remember { mutableStateOf<WinEvent?>(null) }
    var bonus by remember { mutableStateOf<BonusRequest?>(null) }
    var bonusTeaser by remember { mutableIntStateOf(0) }
    var fishing by remember { mutableStateOf<FishingRequest?>(null) }
    var fishingTeaser by remember { mutableIntStateOf(0) }
    var queuedFish by remember { mutableIntStateOf(0) }
    var board by remember { mutableStateOf(engine.spin(store.bet).grid) }

    LaunchedEffect(Unit) {
        reels.forEachIndexed { index, reel ->
            reel.band = board[index]
            reel.offset.snapTo(0f)
        }
    }

    fun spinOnce() {
        if (spinning) return
        if (store.coins < store.bet) {
            sfx.error()
            autoLeft = 0
            Toast.makeText(context, "Not enough credits. Visit the Ice Bank.", Toast.LENGTH_SHORT).show()
            open(Routes.SHOP)
            return
        }
        spinning = true
        wins = emptySet()
        lastWin = 0
        lastJackpot = JackpotTier.NONE
        celebration = null
        val bet = store.bet
        store.spend(bet)
        store.registerSpin()
        val result = engine.spin(bet)
        scope.launch {
            val jobs = reels.mapIndexed { index, reel ->
                launch {
                    animateReel(reel, engine.strip(index), result.grid[index], index, turbo)
                    sfx.click()
                    if (store.hapticOn) view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                }
            }
            jobs.forEach { it.join() }
            spinning = false
            board = result.grid
            wins = result.winningCells
            lastWin = result.totalWin
            lastJackpot = result.jackpot
            if (result.totalWin > 0) {
                store.credit(result.totalWin)
                val ratio = result.totalWin.toFloat() / bet.coerceAtLeast(1)
                when {
                    result.jackpot != JackpotTier.NONE -> {
                        sfx.success()
                        celebration = WinEvent(
                            id = System.nanoTime(),
                            amount = result.totalWin,
                            tier = WinTier.JACKPOT,
                            title = "${result.jackpot.name} JACKPOT",
                        )
                    }
                    ratio >= 20f -> {
                        sfx.reward()
                        celebration = WinEvent(System.nanoTime(), result.totalWin, WinTier.MEGA, "MEGA WIN")
                    }
                    ratio >= 8f -> {
                        sfx.reward()
                        celebration = WinEvent(System.nanoTime(), result.totalWin, WinTier.BIG, "BIG WIN")
                    }
                    else -> sfx.coin()
                }
            }
            if (result.bonusTriggered) {
                sfx.alert()
                if (store.hapticOn) view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                queuedFish = if (result.fishingTriggered) result.fishCount else 0
                bonusTeaser = result.wildCount
                delay(1000)
                bonusTeaser = 0
                bonus = BonusRequest(System.nanoTime(), result.wildCount)
                return@launch
            }
            if (result.fishingTriggered) {
                sfx.alert()
                if (store.hapticOn) view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                fishingTeaser = result.fishCount
                delay(1000)
                fishingTeaser = 0
                fishing = FishingRequest(System.nanoTime(), result.fishCount)
                return@launch
            }
            if (autoLeft > 0) {
                autoLeft -= 1
                if (autoLeft > 0) {
                    delay(if (turbo) 160 else 520)
                    spinOnce()
                }
            }
        }
    }

    fun resumeAutoplay() {
        if (autoLeft <= 0) return
        autoLeft -= 1
        if (autoLeft > 0) {
            scope.launch {
                delay(1200)
                spinOnce()
            }
        }
    }

    val wildCount = board.sumOf { column -> column.count { it == SlotSymbol.WILD } }
    val goldFishCount = board.sumOf { column -> column.count { it == SlotSymbol.FISH_GOLD } }
    val winPulse = rememberInfinitePulse(760)

    Box(Modifier.fillMaxSize()) {
        SceneBackdrop(store.backgroundAsset, 0.42f) {
            Column(
                Modifier
                    .fillMaxSize()
                    .statusBarsPadding(),
            ) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    RoundIconButton(
                        Icons.Filled.Home,
                        "Home",
                        onClick = back,
                        modifier = Modifier.align(Alignment.CenterStart),
                        sfx = sfx,
                        haptic = store.hapticOn,
                    )
                    BalancePill(
                        coins = store.coins,
                        level = store.level,
                        title = store.levelTitle,
                        modifier = Modifier.align(Alignment.Center),
                        onClick = { open(Routes.SHOP) },
                    )
                    Row(Modifier.align(Alignment.CenterEnd)) {
                        RoundIconButton(
                            Icons.Filled.TableChart,
                            "Paytable",
                            onClick = { open(Routes.PAYTABLE) },
                            sfx = sfx,
                            haptic = store.hapticOn,
                        )
                        Spacer(Modifier.width(8.dp))
                        RoundIconButton(
                            Icons.Filled.Settings,
                            "Settings",
                            onClick = { open(Routes.SETTINGS) },
                            sfx = sfx,
                            haptic = store.hapticOn,
                        )
                    }
                }

                JackpotStrip(store.bet, Modifier.padding(horizontal = 12.dp))
                CharacterStage()
                WinBoard(
                    win = lastWin,
                    jackpotName = lastJackpot.takeIf { it != JackpotTier.NONE }?.name,
                    hint = "3 or more matching symbols from the left pay",
                    modifier = Modifier.padding(horizontal = 12.dp),
                )
                Spacer(Modifier.height(8.dp))

                BoxWithConstraints(
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    val chrome = 20.dp
                    val symbolDp = min(
                        (maxWidth - chrome) / SlotEngine.REELS,
                        (maxHeight - chrome) / SlotEngine.ROWS,
                    ).coerceIn(40.dp, 82.dp)
                    val symbolPx = with(LocalDensity.current) { symbolDp.toPx() }
                    SlotFrame(spinning = spinning, celebrate = wins.isNotEmpty()) {
                        Row {
                            reels.forEachIndexed { reelIndex, reel ->
                                ReelWindow(
                                    reel = reel,
                                    symbolSize = symbolDp,
                                    symbolPx = symbolPx,
                                    reelIndex = reelIndex,
                                    wins = wins,
                                    winPulse = winPulse,
                                )
                            }
                        }
                    }
                    if (bonusTeaser > 0) {
                        BonusTeaser(
                            bonusTeaser,
                            Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = 10.dp),
                        )
                    }
                    if (fishingTeaser > 0) {
                        FishingTeaser(
                            fishingTeaser,
                            Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = 10.dp),
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FeatureTracker(
                        asset = "sliced/head_joker.png",
                        title = "BONUS WHEEL",
                        count = wildCount,
                        target = BONUS_WILDS,
                        modifier = Modifier.weight(1f),
                    )
                    FeatureTracker(
                        asset = "sliced/fish_gold.png",
                        title = "ICE FISHING",
                        count = goldFishCount,
                        target = BONUS_FISH,
                        modifier = Modifier.weight(1f),
                    )
                }

                SlotControls(
                    store = store,
                    sfx = sfx,
                    spinning = spinning,
                    turbo = turbo,
                    autoLeft = autoLeft,
                    onSpin = { spinOnce() },
                    onToggleAuto = {
                        if (autoLeft > 0) {
                            autoLeft = 0
                        } else {
                            autoLeft = 25
                            if (!spinning) spinOnce()
                        }
                    },
                    onToggleTurbo = { if (!spinning) turbo = !turbo },
                )
            }
        }
        BonusWheelOverlay(
            request = bonus,
            bet = store.bet,
            sfx = sfx,
            haptic = store.hapticOn,
            onCollect = { payout, multiplier ->
                bonus = null
                store.credit(payout)
                lastWin += payout
                celebration = WinEvent(
                    id = System.nanoTime(),
                    amount = payout,
                    tier = when {
                        multiplier >= 50 -> WinTier.JACKPOT
                        multiplier >= 15 -> WinTier.MEGA
                        else -> WinTier.BIG
                    },
                    title = "BONUS x$multiplier",
                )
                if (queuedFish >= BONUS_FISH) {
                    fishing = FishingRequest(System.nanoTime(), queuedFish)
                    queuedFish = 0
                } else {
                    resumeAutoplay()
                }
            },
        )
        FishingBonusOverlay(
            request = fishing,
            bet = store.bet,
            sfx = sfx,
            haptic = store.hapticOn,
            onCollect = { payout, multiplier, caught ->
                fishing = null
                store.credit(payout)
                lastWin += payout
                celebration = WinEvent(
                    id = System.nanoTime(),
                    amount = payout,
                    tier = when {
                        multiplier >= 50f -> WinTier.JACKPOT
                        multiplier >= 15f -> WinTier.MEGA
                        else -> WinTier.BIG
                    },
                    title = if (caught) {
                        "CATCH ${fishingMultiplierLabel(multiplier)}"
                    } else {
                        "SAFE ${fishingMultiplierLabel(multiplier)}"
                    },
                )
                resumeAutoplay()
            },
        )
        WinCelebration(celebration) { celebration = null }
    }
}

private val ReelEase = CubicBezierEasing(0.12f, 0.82f, 0.0f, 1.0f)

private suspend fun animateReel(
    reel: ReelState,
    strip: List<SlotSymbol>,
    landing: List<SlotSymbol>,
    index: Int,
    turbo: Boolean,
) {
    val fillerCount = if (turbo) 18 else 36
    val lead = reel.band.take(3).ifEmpty { landing }
    val filler = List(fillerCount) { strip[Random.nextInt(strip.size)] }
    reel.band = lead + filler + landing + listOf(landing.last())
    reel.offset.snapTo(0f)
    reel.rolling = true

    val end = (lead.size + fillerCount).toFloat()
    val duration = if (turbo) 480 + index * 90 else 980 + index * 160
    reel.offset.animateTo(end, tween(duration, easing = ReelEase))
    reel.offset.animateTo(end + 0.1f, tween(if (turbo) 50 else 80, easing = LinearEasing))
    reel.offset.animateTo(end, tween(if (turbo) 70 else 110, easing = FastOutSlowInEasing))

    reel.rolling = false
    reel.band = landing
    reel.offset.snapTo(0f)
}

@Composable
private fun CharacterStage() {
    val motion = rememberInfiniteTransition(label = "stage")
    val jokerBob by motion.animateFloat(
        initialValue = 0f,
        targetValue = -6f,
        animationSpec = infiniteRepeatable(tween(1900), RepeatMode.Reverse),
        label = "joker",
    )
    val zeusBob by motion.animateFloat(
        initialValue = -6f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(tween(2300), RepeatMode.Reverse),
        label = "zeus",
    )
    Box(
        Modifier
            .fillMaxWidth()
            .height(126.dp)
            .padding(horizontal = 10.dp),
    ) {
        AssetImage(
            "sliced/joker.png",
            Modifier
                .align(Alignment.BottomStart)
                .size(width = 100.dp, height = 122.dp)
                .offset(y = jokerBob.dp),
            contentScale = ContentScale.Crop,
            alignment = Alignment.TopCenter,
        )
        AssetImage(
            "sliced/zeus.png",
            Modifier
                .align(Alignment.BottomEnd)
                .size(width = 100.dp, height = 122.dp)
                .offset(y = zeusBob.dp),
            contentScale = ContentScale.Crop,
            alignment = Alignment.TopCenter,
        )
        Column(
            Modifier
                .align(Alignment.Center)
                .padding(horizontal = 104.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            AssetImage("sliced/crown.png", Modifier.size(34.dp))
            Text(
                "OLYMPUS",
                color = Gold,
                fontWeight = FontWeight.Black,
                fontSize = 22.sp,
                letterSpacing = 3.sp,
                maxLines = 1,
                softWrap = false,
            )
            Text(
                "ICE",
                color = Ice,
                fontWeight = FontWeight.Black,
                fontSize = 26.sp,
                letterSpacing = 6.sp,
                maxLines = 1,
                softWrap = false,
            )
            Text(
                "20 LINES",
                color = Color.White.copy(alpha = 0.62f),
                fontWeight = FontWeight.ExtraBold,
                fontSize = 9.sp,
                letterSpacing = 2.sp,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

@Composable
private fun SlotControls(
    store: GameStore,
    sfx: Sfx,
    spinning: Boolean,
    turbo: Boolean,
    autoLeft: Int,
    onSpin: () -> Unit,
    onToggleAuto: () -> Unit,
    onToggleTurbo: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(start = 12.dp, end = 12.dp, top = 10.dp, bottom = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            BetStepper(
                bet = store.bet,
                enabled = !spinning,
                onDown = { store.cycleBet(-1) },
                onUp = { store.cycleBet(1) },
                modifier = Modifier.fillMaxWidth(),
                sfx = sfx,
                haptic = store.hapticOn,
            )
            PillButton(
                "MAX BET",
                onClick = { store.maxBet() },
                modifier = Modifier.fillMaxWidth(),
                tone = PillTone.DARK,
                enabled = !spinning,
                height = 44.dp,
                fontSize = 13.sp,
                sfx = sfx,
                haptic = store.hapticOn,
            )
        }
        Spacer(Modifier.width(10.dp))
        SpinButton(
            spinning = spinning,
            enabled = !spinning,
            onClick = onSpin,
            size = 104.dp,
            sfx = sfx,
            haptic = store.hapticOn,
        )
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            PillButton(
                if (autoLeft > 0) "STOP $autoLeft" else "AUTO",
                onClick = onToggleAuto,
                modifier = Modifier.fillMaxWidth(),
                icon = Icons.Filled.Autorenew,
                tone = PillTone.RED,
                height = 44.dp,
                fontSize = 13.sp,
                sfx = sfx,
                haptic = store.hapticOn,
            )
            PillButton(
                if (turbo) "TURBO ON" else "TURBO",
                onClick = onToggleTurbo,
                modifier = Modifier.fillMaxWidth(),
                icon = Icons.Filled.Bolt,
                tone = PillTone.BLUE,
                enabled = !spinning,
                height = 44.dp,
                fontSize = 13.sp,
                sfx = sfx,
                haptic = store.hapticOn,
            )
        }
    }
}

@Composable
private fun SlotFrame(spinning: Boolean, celebrate: Boolean, content: @Composable () -> Unit) {
    val pulse = rememberInfinitePulse(840)
    val shape = RoundedCornerShape(24.dp)
    val edge = when {
        celebrate -> Gold.copy(alpha = 0.55f + 0.45f * pulse)
        spinning -> Gold.copy(alpha = 0.85f)
        else -> Gold.copy(alpha = 0.55f)
    }
    Box(
        Modifier
            .clip(shape)
            .background(Brush.verticalGradient(listOf(Color(0xFF7E2231), Color(0xFF3C0D18))))
            .border(2.dp, edge, shape)
            .padding(7.dp),
    ) {
        Box(
            Modifier
                .graphicsLayer {
                    clip = true
                    compositingStrategy = CompositingStrategy.Offscreen
                    this.shape = RoundedCornerShape(17.dp)
                }
                .background(Color(0xF2160710)),
        ) { content() }
    }
}

@Composable
private fun ReelWindow(
    reel: ReelState,
    symbolSize: Dp,
    symbolPx: Float,
    reelIndex: Int,
    wins: Set<Cell>,
    winPulse: Float,
) {
    val offset = reel.offset.value
    val band = reel.band
    val rolling = reel.rolling
    val hasWins = wins.isNotEmpty()
    val images = remember(band) { band.map { AssetBitmaps.imageBitmap(it.asset) } }
    Canvas(
        Modifier
            .width(symbolSize)
            .height(symbolSize * SlotEngine.ROWS)
            .graphicsLayer {
                clip = true
                compositingStrategy = CompositingStrategy.Offscreen
            },
    ) {
        val cell = symbolPx
        val inset = 3.dp.toPx()
        val pad = 5.dp.toPx()
        val radius = 13.dp.toPx()
        val quality = if (rolling) FilterQuality.Low else FilterQuality.Medium
        val first = kotlin.math.floor(offset).toInt().coerceAtLeast(0)
        val last = kotlin.math.ceil(offset + SlotEngine.ROWS).toInt().coerceAtMost(band.lastIndex)
        for (index in first..last) {
            val y = (index - offset) * cell
            val row = index - kotlin.math.round(offset).toInt()
            val won = !rolling && row in 0..2 && wins.contains(Cell(reelIndex, row))
            val dimmed = hasWins && !rolling && !won
            drawRoundRect(
                color = if (won) {
                    Gold.copy(alpha = 0.12f + 0.18f * winPulse)
                } else {
                    Color.White.copy(alpha = 0.045f)
                },
                topLeft = Offset(inset, y + inset),
                size = Size(cell - inset * 2, cell - inset * 2),
                cornerRadius = CornerRadius(radius, radius),
            )
            if (won) {
                drawRoundRect(
                    color = Gold.copy(alpha = 0.55f + 0.45f * winPulse),
                    topLeft = Offset(inset, y + inset),
                    size = Size(cell - inset * 2, cell - inset * 2),
                    cornerRadius = CornerRadius(radius, radius),
                    style = Stroke(width = 2.4.dp.toPx()),
                )
            }
            val image = images.getOrNull(index) ?: continue
            val grow = if (won) 1f + 0.09f * winPulse else 1f
            val side = (cell - pad * 2) * grow
            val left = (cell - side) / 2f
            val top = y + (cell - side) / 2f
            drawImage(
                image = image,
                dstOffset = IntOffset(left.roundToInt(), top.roundToInt()),
                dstSize = IntSize(side.roundToInt().coerceAtLeast(1), side.roundToInt().coerceAtLeast(1)),
                alpha = if (dimmed) 0.4f else 1f,
                filterQuality = quality,
            )
        }
        drawRect(
            brush = Brush.verticalGradient(
                0f to Color.Black.copy(alpha = 0.5f),
                0.15f to Color.Transparent,
                0.85f to Color.Transparent,
                1f to Color.Black.copy(alpha = 0.5f),
            ),
        )
    }
}
