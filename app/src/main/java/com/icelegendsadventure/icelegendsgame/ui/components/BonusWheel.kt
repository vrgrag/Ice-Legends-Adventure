package com.icelegendsadventure.icelegendsgame.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.icelegendsadventure.icelegendsgame.audio.Sfx
import com.icelegendsadventure.icelegendsgame.ui.theme.Gold
import com.icelegendsadventure.icelegendsgame.ui.theme.GoldLight
import com.icelegendsadventure.icelegendsgame.ui.theme.Ice
import com.icelegendsadventure.icelegendsgame.ui.theme.formatCoins
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

private const val SEGMENTS = 10
private const val SEGMENT_ANGLE = 360f / SEGMENTS

enum class WheelTier(
    val asset: String,
    val accent: Color,
    val title: String,
    val prizes: List<Int>,
) {
    ICE(
        asset = "sliced/wheel_ice.png",
        accent = Ice,
        title = "ICE WHEEL",
        prizes = listOf(2, 10, 3, 20, 2, 50, 5, 15, 3, 8),
    ),
    EMERALD(
        asset = "sliced/wheel_green.png",
        accent = Color(0xFF57E3A2),
        title = "EMERALD WHEEL",
        prizes = listOf(5, 40, 10, 80, 8, 250, 15, 60, 12, 30),
    ),
}

data class BonusRequest(val id: Long, val jokers: Int) {
    val tier: WheelTier get() = if (jokers >= 4) WheelTier.EMERALD else WheelTier.ICE
}

private fun weightOf(multiplier: Int): Int = when {
    multiplier >= 200 -> 1
    multiplier >= 80 -> 2
    multiplier >= 40 -> 4
    multiplier >= 15 -> 9
    multiplier >= 8 -> 16
    else -> 28
}

private fun pickPrizeIndex(prizes: List<Int>): Int {
    val weights = prizes.map(::weightOf)
    var roll = Random.nextInt(weights.sum())
    weights.forEachIndexed { index, weight ->
        roll -= weight
        if (roll < 0) return index
    }
    return prizes.lastIndex
}

private enum class WheelPhase { READY, SPINNING, RESULT }

private val SpinEase = CubicBezierEasing(0.16f, 0.86f, 0.06f, 1f)

@Composable
fun BonusWheelOverlay(
    request: BonusRequest?,
    bet: Int,
    sfx: Sfx,
    haptic: Boolean,
    onCollect: (Int, Int) -> Unit,
) {
    if (request == null) return
    val tier = request.tier
    val prizes = tier.prizes
    val rotation = remember(request.id) { Animatable(0f) }
    var phase by remember(request.id) { mutableStateOf(WheelPhase.READY) }
    var landed by remember(request.id) { mutableIntStateOf(-1) }
    val scope = rememberCoroutineScope()
    val glow = rememberInfinitePulse(1100)

    LaunchedEffect(request.id) {
        sfx.unlock()
        while (phase == WheelPhase.READY) {
            rotation.animateTo(rotation.value + 360f, tween(26000, easing = LinearEasing))
        }
    }

    fun launchSpin() {
        if (phase != WheelPhase.READY) return
        phase = WheelPhase.SPINNING
        val index = pickPrizeIndex(prizes)
        scope.launch {
            val current = rotation.value
            val desired = ((-(index * SEGMENT_ANGLE + SEGMENT_ANGLE / 2f)) % 360f + 360f) % 360f
            var target = current - (current % 360f) + desired
            if (target <= current) target += 360f
            target += 360f * 5
            rotation.animateTo(target + 6f, tween(4300, easing = SpinEase))
            rotation.animateTo(target, tween(440, easing = FastOutSlowInEasing))
            landed = index
            phase = WheelPhase.RESULT
            sfx.reward()
        }
    }

    val prize = prizes.getOrNull(landed) ?: 0
    val payout = prize * bet

    Box(
        Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    listOf(Color(0xE610203A), Color(0xF503060D)),
                ),
            ),
        contentAlignment = Alignment.Center,
    ) {
        AssetImage(
            "sliced/angler.png",
            Modifier
                .align(Alignment.BottomStart)
                .size(width = 122.dp, height = 250.dp),
            contentScale = ContentScale.Fit,
            alignment = Alignment.BottomCenter,
        )
        AssetImage(
            "sliced/rod.png",
            Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 6.dp)
                .size(width = 66.dp, height = 220.dp)
                .graphicsLayer { rotationZ = 14f },
            contentScale = ContentScale.Fit,
            alignment = Alignment.BottomCenter,
        )

        BoxWithConstraints(
            Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp),
            contentAlignment = Alignment.Center,
        ) {
            val wheelSize = (maxWidth - 40.dp).coerceAtMost(320.dp)
            Column(
                Modifier.offset(y = (-16).dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    "${request.jokers} JOKERS  ·  BONUS",
                    color = Color.White.copy(alpha = 0.72f),
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 12.sp,
                    letterSpacing = 2.sp,
                    maxLines = 1,
                )
                Text(
                    tier.title,
                    color = tier.accent,
                    fontWeight = FontWeight.Black,
                    fontSize = 30.sp,
                    letterSpacing = 2.sp,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                )
                Spacer(Modifier.height(14.dp))

                WheelFace(
                    tier = tier,
                    prizes = prizes,
                    rotation = rotation.value,
                    size = wheelSize,
                    highlight = phase == WheelPhase.RESULT,
                    glow = glow,
                )

                Spacer(Modifier.height(16.dp))
                if (phase == WheelPhase.RESULT) {
                    Text(
                        "x$prize",
                        color = Gold,
                        fontWeight = FontWeight.Black,
                        fontSize = 40.sp,
                        letterSpacing = 1.sp,
                        maxLines = 1,
                    )
                    Text(
                        "+${formatCoins(payout)}",
                        color = Color.White,
                        fontWeight = FontWeight.Black,
                        fontSize = 22.sp,
                        maxLines = 1,
                    )
                } else {
                    Text(
                        if (phase == WheelPhase.SPINNING) "GOOD LUCK" else "Your bet is multiplied by the prize",
                        color = Color.White.copy(alpha = 0.66f),
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        letterSpacing = 1.sp,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                    )
                    Text(
                        "BET ${formatCoins(bet)}",
                        color = Ice,
                        fontWeight = FontWeight.Black,
                        fontSize = 18.sp,
                        maxLines = 1,
                    )
                }

                Spacer(Modifier.height(16.dp))
                PillButton(
                    label = when (phase) {
                        WheelPhase.READY -> "SPIN THE WHEEL"
                        WheelPhase.SPINNING -> "SPINNING..."
                        WheelPhase.RESULT -> "COLLECT"
                    },
                    onClick = {
                        when (phase) {
                            WheelPhase.READY -> launchSpin()
                            WheelPhase.SPINNING -> Unit
                            WheelPhase.RESULT -> onCollect(payout, prize)
                        }
                    },
                    modifier = Modifier.width(230.dp),
                    tone = PillTone.GOLD,
                    enabled = phase != WheelPhase.SPINNING,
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
private fun WheelFace(
    tier: WheelTier,
    prizes: List<Int>,
    rotation: Float,
    size: androidx.compose.ui.unit.Dp,
    highlight: Boolean,
    glow: Float,
) {
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(tier.accent.copy(alpha = 0.28f + 0.16f * glow), Color.Transparent),
                    center = center,
                    radius = this.size.minDimension * 0.62f,
                ),
                radius = this.size.minDimension * 0.62f,
            )
        }

        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer { rotationZ = rotation },
        ) {
            AssetImage(tier.asset, Modifier.fillMaxSize())
            val labelRadius = size.value * 0.315f
            val chip = (size.value * 0.158f).dp
            prizes.forEachIndexed { index, multiplier ->
                val angle = index * SEGMENT_ANGLE + SEGMENT_ANGLE / 2f
                val radians = Math.toRadians(angle.toDouble())
                Box(
                    Modifier
                        .align(Alignment.Center)
                        .offset {
                            IntOffset(
                                (labelRadius * sin(radians).toFloat() * density).roundToInt(),
                                (-labelRadius * cos(radians).toFloat() * density).roundToInt(),
                            )
                        }
                        .size(chip)
                        .graphicsLayer { rotationZ = -rotation }
                        .clip(CircleShape)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xF41B2A45), Color(0xF4070D18)),
                            ),
                        )
                        .border(1.6.dp, tier.accent.copy(alpha = 0.85f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        "x$multiplier",
                        color = Gold,
                        fontWeight = FontWeight.Black,
                        fontSize = (size.value * 0.048f).sp,
                        letterSpacing = 0.sp,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }

        Canvas(Modifier.fillMaxSize()) {
            val radius = this.size.minDimension / 2f
            if (highlight) {
                val inset = radius * 0.14f
                drawArc(
                    color = Gold.copy(alpha = 0.28f + 0.28f * glow),
                    startAngle = -90f - SEGMENT_ANGLE / 2f,
                    sweepAngle = SEGMENT_ANGLE,
                    useCenter = true,
                    topLeft = Offset(inset, inset),
                    size = Size(this.size.width - inset * 2, this.size.height - inset * 2),
                )
            }
            val pointer = Path().apply {
                moveTo(center.x, center.y - radius * 0.80f)
                lineTo(center.x - radius * 0.10f, center.y - radius * 1.02f)
                lineTo(center.x + radius * 0.10f, center.y - radius * 1.02f)
                close()
            }
            drawPath(pointer, color = Gold)
            drawPath(pointer, color = GoldLight.copy(alpha = 0.85f), style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.dp.toPx()))
        }
    }
}

@Composable
fun BonusTeaser(jokers: Int, modifier: Modifier = Modifier) {
    val pulse = rememberInfinitePulse(650)
    val shape = RoundedCornerShape(percent = 50)
    Box(
        modifier
            .clip(shape)
            .background(Brush.horizontalGradient(listOf(Color(0xE6301048), Color(0xE60C1830))))
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Text(
            "BONUS WHEEL  ·  $jokers JOKERS",
            color = Gold.copy(alpha = 0.7f + 0.3f * pulse),
            fontWeight = FontWeight.Black,
            fontSize = 13.sp,
            letterSpacing = 1.4.sp,
            maxLines = 1,
            softWrap = false,
        )
    }
}
