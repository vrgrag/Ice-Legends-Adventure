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
import androidx.compose.ui.graphics.drawscope.DrawScope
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

private const val TAU = 6.2831855f

/**
 * Looping motion reuses a single 0..1 driver, so every speed multiplier has to be a whole
 * number. Fractional ones make the whole scene jump when the driver wraps back to zero.
 */
private class Bubble(val x: Float, val radius: Float, val speed: Int, val phase: Float, val drift: Float)

private class Star(val x: Float, val y: Float, val radius: Float, val twinkle: Int, val phase: Float)

private class Flake(val x: Float, val radius: Float, val speed: Int, val phase: Float, val drift: Float)

private class Swimmer(val depth: Float, val size: Float, val speed: Int, val phase: Float, val toRight: Boolean)

private class Curtain(
    val base: Float,
    val amp: Float,
    val waves: Float,
    val thickness: Float,
    val drift: Int,
    val tint: Color,
)

/** Hairline cracks around the hole as [startX, startY, spanX, spanY] relative to hole and slab. */
private val CRACKS = listOf(
    floatArrayOf(-1.15f, 0.10f, -0.55f, 0.30f),
    floatArrayOf(-1.05f, 0.55f, -0.75f, -0.20f),
    floatArrayOf(1.10f, 0.20f, 0.70f, 0.35f),
    floatArrayOf(1.20f, 0.62f, 0.50f, -0.25f),
    floatArrayOf(-0.30f, 0.85f, -0.40f, 0.28f),
    floatArrayOf(0.45f, 0.88f, 0.60f, 0.22f),
)

/** Peaks are fractions of the sky height, spread evenly from the left edge to the right. */
private val FAR_RIDGE = floatArrayOf(0.30f, 0.15f, 0.28f, 0.09f, 0.26f, 0.13f, 0.33f, 0.11f, 0.24f, 0.17f, 0.29f)
private val NEAR_RIDGE = floatArrayOf(0.14f, 0.08f, 0.17f, 0.06f, 0.13f, 0.05f, 0.16f, 0.07f, 0.12f, 0.09f, 0.14f)

private class SceneDecor {
    val stars = List(48) {
        Star(
            x = Random.nextFloat(),
            y = Random.nextFloat(),
            radius = 0.8f + Random.nextFloat() * 1.7f,
            twinkle = 1 + Random.nextInt(3),
            phase = Random.nextFloat() * TAU,
        )
    }
    val flakes = List(40) {
        Flake(
            x = Random.nextFloat(),
            radius = 1f + Random.nextFloat() * 2.3f,
            speed = 1 + Random.nextInt(2),
            phase = Random.nextFloat(),
            drift = 6f + Random.nextFloat() * 18f,
        )
    }
    val swimmers = List(4) {
        Swimmer(
            depth = 0.22f + Random.nextFloat() * 0.68f,
            size = 9f + Random.nextFloat() * 15f,
            speed = 1 + Random.nextInt(2),
            phase = Random.nextFloat(),
            toRight = Random.nextBoolean(),
        )
    }
    val curtains = listOf(
        Curtain(0.42f, 0.055f, 0.8f, 0.24f, 1, Color(0xFF8A6BE8)),
        Curtain(0.30f, 0.085f, 1.1f, 0.38f, 1, Color(0xFF3BE38A)),
        Curtain(0.19f, 0.065f, 1.7f, 0.28f, 2, Color(0xFF49D6E8)),
    )
}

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
                speed = 1 + Random.nextInt(2),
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
            .background(Brush.verticalGradient(listOf(Color(0xFF080D26), Color(0xFF01060E))))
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

private fun DrawScope.drawRidge(profile: FloatArray, sky: Float, horizon: Float, color: Color) {
    val path = Path().apply {
        moveTo(0f, horizon)
        profile.forEachIndexed { index, peak ->
            lineTo(index / (profile.size - 1f) * size.width, horizon - peak * sky)
        }
        lineTo(size.width, horizon)
        close()
    }
    drawPath(path, color)
}

private fun DrawScope.drawNightSky(horizon: Float, decor: SceneDecor, flow: Float, glow: Float) {
    if (horizon <= 0f) return
    drawRect(
        brush = Brush.verticalGradient(
            0f to Color(0xFF080D26),
            0.5f to Color(0xFF102A52),
            1f to Color(0xFF275F82),
            startY = 0f,
            endY = horizon,
        ),
        size = Size(size.width, horizon),
    )

    for (star in decor.stars) {
        val twinkle = 0.35f + 0.65f * (0.5f + 0.5f * sin(flow * TAU * star.twinkle + star.phase))
        drawCircle(
            color = Color.White.copy(alpha = 0.6f * twinkle * (1f - star.y * 0.55f)),
            radius = star.radius,
            center = Offset(star.x * size.width, star.y * horizon * 0.8f),
        )
    }

    val moon = Offset(size.width * 0.72f, horizon * 0.27f)
    val moonRadius = horizon * 0.08f
    drawCircle(
        brush = Brush.radialGradient(
            listOf(Color(0xFFCFE8FF).copy(alpha = 0.26f), Color.Transparent),
            center = moon,
            radius = moonRadius * 4.6f,
        ),
        radius = moonRadius * 4.6f,
        center = moon,
    )
    drawCircle(Color(0xFFEDF5FF), radius = moonRadius, center = moon)
    drawCircle(
        Color(0xFFC5D9EE).copy(alpha = 0.7f),
        radius = moonRadius * 0.24f,
        center = Offset(moon.x - moonRadius * 0.3f, moon.y - moonRadius * 0.18f),
    )
    drawCircle(
        Color(0xFFC5D9EE).copy(alpha = 0.5f),
        radius = moonRadius * 0.15f,
        center = Offset(moon.x + moonRadius * 0.28f, moon.y + moonRadius * 0.3f),
    )

    for (curtain in decor.curtains) {
        val drift = flow * TAU * curtain.drift
        val path = Path()
        val steps = 28
        for (step in 0..steps) {
            val t = step / steps.toFloat()
            val y = horizon * (curtain.base + sin(drift + t * TAU * curtain.waves) * curtain.amp)
            if (step == 0) path.moveTo(0f, y) else path.lineTo(t * size.width, y)
        }
        for (step in steps downTo 0) {
            val t = step / steps.toFloat()
            val y = horizon *
                (curtain.base + sin(drift + t * TAU * curtain.waves) * curtain.amp + curtain.thickness)
            path.lineTo(t * size.width, y)
        }
        path.close()
        drawPath(
            path,
            brush = Brush.verticalGradient(
                0f to curtain.tint.copy(alpha = 0.40f * glow),
                0.5f to curtain.tint.copy(alpha = 0.16f * glow),
                1f to Color.Transparent,
                startY = horizon * (curtain.base - curtain.amp),
                endY = horizon * (curtain.base + curtain.amp + curtain.thickness),
            ),
        )
    }

    drawRidge(FAR_RIDGE, horizon, horizon, Color(0xFF1E3D62))
    drawRidge(NEAR_RIDGE, horizon, horizon, Color(0xFF122642))
    drawRect(
        brush = Brush.verticalGradient(
            listOf(Color.Transparent, Color(0xFF9FC6E6).copy(alpha = 0.22f)),
            startY = horizon * 0.82f,
            endY = horizon,
        ),
        topLeft = Offset(0f, horizon * 0.82f),
        size = Size(size.width, horizon * 0.18f),
    )

    for (flake in decor.flakes) {
        val fall = (flow * flake.speed + flake.phase) % 1f
        drawCircle(
            color = Color.White.copy(alpha = 0.5f * (1f - fall * 0.45f)),
            radius = flake.radius,
            center = Offset(
                flake.x * size.width + sin(fall * TAU * 2f) * flake.drift,
                fall * horizon,
            ),
        )
    }
}

private fun DrawScope.drawDeepWater(horizon: Float, decor: SceneDecor, flow: Float) {
    val depth = size.height - horizon
    if (depth <= 0f) return

    drawRect(
        brush = Brush.verticalGradient(
            0f to Color(0xFF1B5580),
            0.4f to Color(0xFF0B2745),
            1f to Color(0xFF030C18),
            startY = horizon,
            endY = size.height,
        ),
        topLeft = Offset(0f, horizon),
        size = Size(size.width, depth),
    )

    for (swimmer in decor.swimmers) {
        val travel = (flow * swimmer.speed + swimmer.phase) % 1f
        val span = size.width + swimmer.size * 6f
        val x = if (swimmer.toRight) travel * span - swimmer.size * 3f else span * (1f - travel) - swimmer.size * 3f
        val y = horizon + depth * swimmer.depth + sin(travel * TAU * 2f) * swimmer.size * 0.4f
        val heading = if (swimmer.toRight) 1f else -1f
        val tint = Color(0xFF071B31).copy(alpha = 0.5f)
        drawOval(
            tint,
            topLeft = Offset(x - swimmer.size, y - swimmer.size * 0.4f),
            size = Size(swimmer.size * 2f, swimmer.size * 0.8f),
        )
        val tail = Path().apply {
            moveTo(x - heading * swimmer.size * 0.9f, y)
            lineTo(x - heading * swimmer.size * 1.7f, y - swimmer.size * 0.52f)
            lineTo(x - heading * swimmer.size * 1.7f, y + swimmer.size * 0.52f)
            close()
        }
        drawPath(tail, tint)
    }

    drawRect(
        brush = Brush.verticalGradient(
            listOf(Ice.copy(alpha = 0.20f), Color.Transparent),
            startY = horizon,
            endY = horizon + depth * 0.22f,
        ),
        topLeft = Offset(0f, horizon),
        size = Size(size.width, depth * 0.22f),
    )
    drawRect(
        brush = Brush.verticalGradient(
            listOf(Color.Transparent, Color(0xFF01060E).copy(alpha = 0.85f)),
            startY = horizon + depth * 0.6f,
            endY = size.height,
        ),
        topLeft = Offset(0f, horizon + depth * 0.6f),
        size = Size(size.width, depth * 0.4f),
    )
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
    val decor = remember { SceneDecor() }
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

            drawNightSky(icePx - slab, decor, flow, 0.7f + 0.3f * pulse)
            drawDeepWater(icePx, decor, flow)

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
                val x = bubble.x * size.width + sin(travel * TAU * 2f) * bubble.drift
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

            for (crack in CRACKS) {
                val start = Offset(holeXPx + holeRPx * crack[0], icePx - slab * 0.1f + slab * crack[1])
                drawLine(
                    color = Color(0xFF9FC6E6).copy(alpha = 0.5f),
                    start = start,
                    end = Offset(start.x + holeRPx * crack[2], start.y + slab * crack[3]),
                    strokeWidth = 1.2.dp.toPx(),
                )
            }

            drawOval(
                color = Color(0xFF06182C),
                topLeft = Offset(holeXPx - holeRPx, icePx - slab * 0.9f),
                size = Size(holeRPx * 2f, slab * 1.5f),
            )
            drawOval(
                brush = Brush.verticalGradient(
                    listOf(Ice.copy(alpha = 0.55f), Color.Transparent),
                    startY = icePx - slab * 0.9f,
                    endY = icePx + slab * 0.6f,
                ),
                topLeft = Offset(holeXPx - holeRPx, icePx - slab * 0.9f),
                size = Size(holeRPx * 2f, slab * 1.5f),
            )
            drawOval(
                color = Color.White.copy(alpha = 0.75f),
                topLeft = Offset(holeXPx - holeRPx, icePx - slab * 0.9f),
                size = Size(holeRPx * 2f, slab * 1.5f),
                style = Stroke(width = 2.dp.toPx()),
            )

            val tension = tensionColor(climb)
            val sway = if (phase == FishPhase.REELING) sin(flow * TAU * 14f) * (1.5f + 5f * climb) else 0f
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
                        else -> sin(flow * TAU * 4f) * (4f + 8f * climb)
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