package com.icelegendsadventure.icelegendsgame.ui.components

import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.Animatable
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
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.icelegendsadventure.icelegendsgame.audio.Sfx
import com.icelegendsadventure.icelegendsgame.ui.theme.Gold
import com.icelegendsadventure.icelegendsgame.ui.theme.GoldLight
import com.icelegendsadventure.icelegendsgame.ui.theme.Ice
import com.icelegendsadventure.icelegendsgame.ui.theme.formatCoins
import java.util.Locale
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/** Guaranteed payout multiplier: the bonus can never pay less than this. */
const val FISHING_FLOOR = 2f

private const val TOP_MULTIPLIER = 400f

/** How fast the multiplier compounds per second while the line is being reeled in. */
private const val REEL_GROWTH = 0.62f

data class FishingRequest(val id: Long, val fish: Int)

/**
 * Break points the line can snap at. The one for a round is drawn before the player
 * touches the screen, so holding longer never changes the outcome that was rolled.
 */
private val BREAK_POINTS = listOf(
    3f to 20,
    4f to 17,
    5f to 15,
    7f to 13,
    10f to 11,
    15f to 8,
    25f to 6,
    40f to 4,
    75f to 3,
    150f to 2,
    TOP_MULTIPLIER to 1,
)

private fun rollBreakPoint(fish: Int): Float {
    val table = if (fish >= 4) BREAK_POINTS.drop(2) else BREAK_POINTS
    var roll = Random.nextInt(table.sumOf { it.second })
    for ((value, weight) in table) {
        roll -= weight
        if (roll < 0) return value
    }
    return table.last().first
}

private enum class FishPhase { READY, REELING, CAUGHT, SNAPPED }

private class Bubble(val x: Float, val radius: Float, val speed: Float, val phase: Float, val drift: Float)

fun fishingMultiplierLabel(value: Float): String {
    val pattern = if (value >= 100f || value % 1f == 0f) "x%.0f" else "x%.2f"
    return String.format(Locale.US, pattern, value)
}

private fun fishAsset(multiplier: Float): String = when {
    multiplier >= 15f -> "sliced/fish_red.png"
    multiplier >= 5f -> "sliced/fish_gold.png"
    else -> "sliced/fish_ice.png"
}

@Composable
fun FishingBonusOverlay(
    request: FishingRequest?,
    bet: Int,
    sfx: Sfx,
    haptic: Boolean,
    onCollect: (payout: Int, multiplier: Float, caught: Boolean) -> Unit,
) {
    if (request == null) return
    val view = LocalView.current
    val breakPoint = remember(request.id) { rollBreakPoint(request.fish) }
    var phase by remember(request.id) { mutableStateOf(FishPhase.READY) }
    var multiplier by remember(request.id) { mutableFloatStateOf(FISHING_FLOOR) }
    var holding by remember(request.id) { mutableStateOf(false) }
    val settle = remember(request.id) { Animatable(0f) }
    val pulse = rememberInfinitePulse(620)
    val flow by rememberInfiniteTransition(label = "water").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(5200, easing = LinearEasing), RepeatMode.Restart),
        label = "flow",
    )
    val bubbles = remember(request.id) {
        List(22) {
            Bubble(
                x = Random.nextFloat(),
                radius = 1.6f + Random.nextFloat() * 4.4f,
                speed = 0.6f + Random.nextFloat() * 0.9f,
                phase = Random.nextFloat(),
                drift = 3f + Random.nextFloat() * 9f,
            )
        }
    }

    LaunchedEffect(request.id) { sfx.alert() }

    LaunchedEffect(request.id, holding) {
        if (!holding) return@LaunchedEffect
        var previous = withFrameNanos { it }
        while (true) {
            val now = withFrameNanos { it }
            val dt = ((now - previous) / 1_000_000_000.0).toFloat()
            previous = now
            val next = multiplier * exp(REEL_GROWTH * dt)
            if (next >= breakPoint) {
                multiplier = breakPoint
                phase = FishPhase.SNAPPED
                holding = false
                sfx.error()
                if (haptic) view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                return@LaunchedEffect
            }
            multiplier = next
        }
    }

    LaunchedEffect(phase) {
        if (phase == FishPhase.CAUGHT || phase == FishPhase.SNAPPED) {
            settle.animateTo(1f, tween(620, easing = FastOutSlowInEasing))
        }
    }

    val finished = phase == FishPhase.CAUGHT || phase == FishPhase.SNAPPED
    val paidMultiplier = if (phase == FishPhase.CAUGHT) multiplier else FISHING_FLOOR
    val payout = (bet * paidMultiplier).roundToInt()
    val climb = (ln(multiplier / FISHING_FLOOR) / ln(TOP_MULTIPLIER / FISHING_FLOOR)).coerceIn(0f, 1f)

    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF0B2340), Color(0xFF01060E))))
            .pointerInput(request.id) {
                detectTapGestures(
                    onPress = {
                        if (phase == FishPhase.READY) {
                            phase = FishPhase.REELING
                            holding = true
                            sfx.unlock()
                            if (haptic) view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                        }
                        tryAwaitRelease()
                        if (phase == FishPhase.REELING) {
                            holding = false
                            phase = FishPhase.CAUGHT
                            sfx.reward()
                            if (haptic) view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                        }
                    },
                )
            },
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                "${request.fish} GOLD FISH  ·  BONUS",
                color = Color.White.copy(alpha = 0.7f),
                fontWeight = FontWeight.ExtraBold,
                fontSize = 12.sp,
                letterSpacing = 2.sp,
                maxLines = 1,
            )
            Text(
                if (request.fish >= 4) "DEEP ICE FISHING" else "ICE FISHING",
                color = Ice,
                fontWeight = FontWeight.Black,
                fontSize = 28.sp,
                letterSpacing = 2.sp,
                maxLines = 1,
            )

            IceHole(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                phase = phase,
                multiplier = multiplier,
                climb = climb,
                settle = settle.value,
                flow = flow,
                pulse = pulse,
                bubbles = bubbles,
            )

            FishingFooter(
                phase = phase,
                multiplier = multiplier,
                paidMultiplier = paidMultiplier,
                payout = payout,
                bet = bet,
                pulse = pulse,
                sfx = sfx,
                haptic = haptic,
                onCollect = { onCollect(payout, paidMultiplier, phase == FishPhase.CAUGHT) },
            )
        }

        if (!finished) {
            Text(
                fishingMultiplierLabel(multiplier),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(end = 18.dp, top = 52.dp)
                    .graphicsLayer {
                        val grow = 1f + 0.06f * pulse * climb
                        scaleX = grow
                        scaleY = grow
                    },
                color = tensionColor(climb),
                fontWeight = FontWeight.Black,
                fontSize = 44.sp,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

private fun tensionColor(climb: Float): Color = when {
    climb < 0.34f -> Ice
    climb < 0.67f -> Gold
    else -> Color(0xFFFF6B4A)
}

@Composable
private fun IceHole(
    modifier: Modifier,
    phase: FishPhase,
    multiplier: Float,
    climb: Float,
    settle: Float,
    flow: Float,
    pulse: Float,
    bubbles: List<Bubble>,
) {
    BoxWithConstraints(modifier.clipToBounds()) {
        val height = maxHeight
        val width = maxWidth
        val iceY = height * 0.44f
        val anglerHeight = iceY + 12.dp
        val anglerWidth = anglerHeight * 0.25f
        val anglerX = 10.dp
        val rodTipX = anglerX + anglerWidth * 0.88f
        val rodTipY = anglerHeight * 0.02f
        val holeX = width * 0.46f
        val holeRadius = width * 0.11f

        val restY = (height - 62.dp) + (iceY + 34.dp - (height - 62.dp)) * climb
        val fishY = when (phase) {
            FishPhase.CAUGHT -> restY + (iceY - 58.dp - restY) * settle
            FishPhase.SNAPPED -> restY + (height + 80.dp - restY) * settle
            else -> restY
        }
        val fishSize = 66.dp + 26.dp * (if (phase == FishPhase.CAUGHT) settle else 0f)

        Canvas(Modifier.fillMaxSize()) {
            val icePx = iceY.toPx()
            val holeXPx = holeX.toPx()
            val holeRPx = holeRadius.toPx()
            val slab = 22.dp.toPx()

            drawRect(
                brush = Brush.verticalGradient(
                    0f to Color(0xFF17436F),
                    0.45f to Color(0xFF0B2745),
                    1f to Color(0xFF04101F),
                    startY = icePx,
                    endY = size.height,
                ),
                topLeft = Offset(0f, icePx),
                size = Size(size.width, size.height - icePx),
            )

            val shaft = Path().apply {
                moveTo(holeXPx - holeRPx * 0.8f, icePx)
                lineTo(holeXPx + holeRPx * 0.8f, icePx)
                lineTo(holeXPx + holeRPx * 2.6f, size.height)
                lineTo(holeXPx - holeRPx * 2.6f, size.height)
                close()
            }
            drawPath(shaft, color = Ice.copy(alpha = 0.10f))

            for (bubble in bubbles) {
                val travel = ((flow * bubble.speed + bubble.phase) % 1f)
                val y = size.height - travel * (size.height - icePx)
                val x = bubble.x * size.width + sin(travel * 12f) * bubble.drift
                drawCircle(
                    color = Color.White.copy(alpha = 0.16f * (1f - travel)),
                    radius = bubble.radius,
                    center = Offset(x, y),
                )
            }

            drawRect(
                brush = Brush.verticalGradient(listOf(Color(0xFFE8F5FF), Color(0xFF9FC6E6))),
                topLeft = Offset(0f, icePx - slab),
                size = Size(size.width, slab),
            )
            drawRect(
                brush = Brush.verticalGradient(listOf(Color(0xFF6F9EC4), Color(0xFF2E5578))),
                topLeft = Offset(0f, icePx),
                size = Size(size.width, slab * 0.42f),
            )

            drawOval(
                color = Color(0xFF06182C),
                topLeft = Offset(holeXPx - holeRPx, icePx - slab * 0.9f),
                size = Size(holeRPx * 2f, slab * 1.5f),
            )
            drawOval(
                color = Color.White.copy(alpha = 0.6f),
                topLeft = Offset(holeXPx - holeRPx, icePx - slab * 0.9f),
                size = Size(holeRPx * 2f, slab * 1.5f),
                style = Stroke(width = 2.dp.toPx()),
            )

            val tension = tensionColor(climb)
            val sway = if (phase == FishPhase.REELING) sin(flow * 90f) * (1.5f + 5f * climb) else 0f
            val rodX = rodTipX.toPx()
            val rodY = rodTipY.toPx()
            val entryX = holeXPx + sway
            val entryY = icePx - slab * 0.2f
            val snapped = phase == FishPhase.SNAPPED
            val recoil = if (snapped) settle else 0f
            val line = Path().apply {
                moveTo(rodX, rodY)
                lineTo(
                    entryX + (rodX - entryX) * 0.5f * recoil + sin(recoil * 14f) * 10f * recoil,
                    entryY + (rodY - entryY) * 0.5f * recoil,
                )
                if (!snapped) lineTo(holeXPx + sway * 1.6f, fishY.toPx())
            }
            drawPath(
                line,
                color = Color.White.copy(alpha = 0.55f + 0.35f * climb),
                style = Stroke(width = (1.4f + 1.6f * climb).dp.toPx()),
            )
            if (phase == FishPhase.REELING && climb > 0.4f) {
                drawPath(
                    line,
                    color = tension.copy(alpha = 0.35f * pulse * climb),
                    style = Stroke(width = (6f * climb).dp.toPx()),
                )
            }
            if (snapped) {
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color(0xFFFF6B4A).copy(alpha = 0.75f * (1f - recoil)), Color.Transparent),
                        center = Offset(entryX, entryY),
                        radius = 44.dp.toPx(),
                    ),
                    radius = 44.dp.toPx(),
                    center = Offset(entryX, entryY),
                )
            }

            val gaugeTop = icePx + 26.dp.toPx()
            val gaugeHeight = (size.height - gaugeTop - 26.dp.toPx()).coerceAtLeast(1f)
            val gaugeX = size.width - 18.dp.toPx()
            drawRoundRect(
                color = Color.White.copy(alpha = 0.10f),
                topLeft = Offset(gaugeX, gaugeTop),
                size = Size(6.dp.toPx(), gaugeHeight),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(3.dp.toPx(), 3.dp.toPx()),
            )
            drawRoundRect(
                color = tension.copy(alpha = 0.9f),
                topLeft = Offset(gaugeX, gaugeTop + gaugeHeight * (1f - climb)),
                size = Size(6.dp.toPx(), gaugeHeight * climb),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(3.dp.toPx(), 3.dp.toPx()),
            )
        }

        AssetImage(
            "sliced/angler_side.png",
            Modifier
                .align(Alignment.TopStart)
                .offset(x = anglerX)
                .size(width = anglerWidth, height = anglerHeight),
            contentScale = ContentScale.Fit,
            alignment = Alignment.BottomStart,
        )

        AssetImage(
            fishAsset(multiplier),
            Modifier
                .align(Alignment.TopStart)
                .offset(x = holeX - fishSize / 2, y = fishY - fishSize / 2)
                .size(fishSize)
                .graphicsLayer {
                    alpha = if (phase == FishPhase.SNAPPED) 1f - settle else 1f
                    rotationZ = when (phase) {
                        FishPhase.SNAPPED -> 40f * settle
                        FishPhase.CAUGHT -> -18f * settle
                        else -> sin(flow * 26f) * (4f + 8f * climb)
                    }
                },
        )
    }
}

@Composable
private fun FishingFooter(
    phase: FishPhase,
    multiplier: Float,
    paidMultiplier: Float,
    payout: Int,
    bet: Int,
    pulse: Float,
    sfx: Sfx,
    haptic: Boolean,
    onCollect: () -> Unit,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        when (phase) {
            FishPhase.READY -> {
                HoldPrompt("HOLD ANYWHERE TO REEL IN", pulse)
                Spacer(Modifier.height(6.dp))
                Text(
                    "The line snaps at a break point rolled before the cast. " +
                        "Release in time to keep the multiplier.",
                    color = Color.White.copy(alpha = 0.6f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "SAFE ${fishingMultiplierLabel(FISHING_FLOOR)}  ·  BET ${formatCoins(bet)}",
                    color = Ice,
                    fontWeight = FontWeight.Black,
                    fontSize = 14.sp,
                    maxLines = 1,
                )
            }

            FishPhase.REELING -> {
                HoldPrompt("RELEASE TO CATCH", pulse)
                Spacer(Modifier.height(6.dp))
                Text(
                    "+${formatCoins((bet * multiplier).roundToInt())}",
                    color = Color.White,
                    fontWeight = FontWeight.Black,
                    fontSize = 24.sp,
                    maxLines = 1,
                )
            }

            else -> {
                val caught = phase == FishPhase.CAUGHT
                Text(
                    if (caught) "NICE CATCH" else "LINE SNAPPED AT ${fishingMultiplierLabel(multiplier)}",
                    color = if (caught) Gold else Color(0xFFFF6B4A),
                    fontWeight = FontWeight.Black,
                    fontSize = 20.sp,
                    letterSpacing = 1.sp,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                )
                Text(
                    if (caught) fishingMultiplierLabel(paidMultiplier) else "SAFE ${fishingMultiplierLabel(paidMultiplier)}",
                    color = if (caught) GoldLight else Ice,
                    fontWeight = FontWeight.Black,
                    fontSize = 34.sp,
                    maxLines = 1,
                )
                Text(
                    "+${formatCoins(payout)}",
                    color = Color.White,
                    fontWeight = FontWeight.Black,
                    fontSize = 22.sp,
                    maxLines = 1,
                )
                Spacer(Modifier.height(10.dp))
                PillButton(
                    label = "COLLECT",
                    onClick = onCollect,
                    modifier = Modifier.width(230.dp),
                    tone = PillTone.GOLD,
                    height = 54.dp,
                    fontSize = 16.sp,
                    sfx = sfx,
                    haptic = haptic,
                )
            }
        }
    }
}

@Composable
private fun HoldPrompt(label: String, pulse: Float) {
    val shape = RoundedCornerShape(percent = 50)
    Box(
        Modifier
            .clip(shape)
            .background(Brush.horizontalGradient(listOf(Color(0xE6123354), Color(0xE6071426))))
            .border(1.6.dp, Ice.copy(alpha = 0.4f + 0.5f * pulse), shape)
            .padding(horizontal = 22.dp, vertical = 11.dp),
    ) {
        Text(
            label,
            color = Color.White,
            fontWeight = FontWeight.Black,
            fontSize = 15.sp,
            letterSpacing = 1.4.sp,
            maxLines = 1,
            softWrap = false,
        )
    }
}

@Composable
fun FishingTeaser(fish: Int, modifier: Modifier = Modifier) {
    val pulse = rememberInfinitePulse(650)
    val shape = RoundedCornerShape(percent = 50)
    Box(
        modifier
            .clip(shape)
            .background(Brush.horizontalGradient(listOf(Color(0xE60E3C5A), Color(0xE6071426))))
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Text(
            "ICE FISHING  ·  $fish GOLD FISH",
            color = Ice.copy(alpha = 0.7f + 0.3f * pulse),
            fontWeight = FontWeight.Black,
            fontSize = 13.sp,
            letterSpacing = 1.4.sp,
            maxLines = 1,
            softWrap = false,
        )
    }
}