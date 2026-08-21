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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.icelegendsadventure.icelegendsgame.audio.Sfx
import com.icelegendsadventure.icelegendsgame.slot.JackpotTier
import com.icelegendsadventure.icelegendsgame.ui.theme.CrimsonBottom
import com.icelegendsadventure.icelegendsgame.ui.theme.CrimsonEdge
import com.icelegendsadventure.icelegendsgame.ui.theme.CrimsonTop
import com.icelegendsadventure.icelegendsgame.ui.theme.Gold
import com.icelegendsadventure.icelegendsgame.ui.theme.GoldLight
import com.icelegendsadventure.icelegendsgame.ui.theme.GrandBottom
import com.icelegendsadventure.icelegendsgame.ui.theme.GrandTop
import com.icelegendsadventure.icelegendsgame.ui.theme.Ice
import com.icelegendsadventure.icelegendsgame.ui.theme.MajorBottom
import com.icelegendsadventure.icelegendsgame.ui.theme.MajorTop
import com.icelegendsadventure.icelegendsgame.ui.theme.MiniBottom
import com.icelegendsadventure.icelegendsgame.ui.theme.MiniTop
import com.icelegendsadventure.icelegendsgame.ui.theme.MinorBottom
import com.icelegendsadventure.icelegendsgame.ui.theme.MinorTop
import com.icelegendsadventure.icelegendsgame.ui.theme.Navy
import com.icelegendsadventure.icelegendsgame.ui.theme.PanelDeep
import com.icelegendsadventure.icelegendsgame.ui.theme.SteelBottom
import com.icelegendsadventure.icelegendsgame.ui.theme.SteelTop
import com.icelegendsadventure.icelegendsgame.ui.theme.formatCoins
import androidx.compose.ui.platform.LocalView
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

enum class PillTone { GOLD, BLUE, RED, DARK }

private class Palette(val top: Color, val bottom: Color, val edge: Color, val content: Color)

private fun PillTone.palette(): Palette = when (this) {
    PillTone.GOLD -> Palette(Color(0xFFFFE59A), Color(0xFFD79A16), GoldLight, Navy)
    PillTone.BLUE -> Palette(SteelTop, SteelBottom, Ice.copy(alpha = 0.55f), Color.White)
    PillTone.RED -> Palette(CrimsonTop, CrimsonBottom, CrimsonEdge.copy(alpha = 0.6f), Color.White)
    PillTone.DARK -> Palette(Color(0xFF1B2436), Color(0xFF0A1120), Color.White.copy(alpha = 0.22f), Color.White)
}

@Composable
fun PillButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    tone: PillTone = PillTone.BLUE,
    enabled: Boolean = true,
    height: Dp = 46.dp,
    fontSize: TextUnit = 14.sp,
    sfx: Sfx? = null,
    haptic: Boolean = true,
) {
    val view = LocalView.current
    val palette = tone.palette()
    val shape = RoundedCornerShape(percent = 50)
    Box(
        modifier
            .height(height)
            .graphicsLayer { alpha = if (enabled) 1f else 0.42f }
            .clip(shape)
            .background(Brush.verticalGradient(listOf(palette.top, palette.bottom)))
            .border(1.4.dp, palette.edge, shape)
            .clickable(enabled = enabled) {
                if (haptic) view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                if (tone == PillTone.GOLD) sfx?.primary() else sfx?.click()
                onClick()
            }
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) {
                Icon(icon, null, tint = palette.content, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
            }
            Text(
                label,
                color = palette.content,
                fontWeight = FontWeight.ExtraBold,
                fontSize = fontSize,
                letterSpacing = 0.6.sp,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun RoundIconButton(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 46.dp,
    tone: PillTone = PillTone.BLUE,
    sfx: Sfx? = null,
    haptic: Boolean = true,
) {
    val view = LocalView.current
    val palette = tone.palette()
    Box(
        modifier
            .size(size)
            .clip(CircleShape)
            .background(Brush.verticalGradient(listOf(palette.top, palette.bottom)))
            .border(1.4.dp, palette.edge, CircleShape)
            .clickable {
                if (haptic) view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                sfx?.click()
                onClick()
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, description, tint = palette.content, modifier = Modifier.size(size * 0.46f))
    }
}

@Composable
fun BalancePill(
    coins: Int,
    level: Int,
    title: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Row(
            Modifier
                .clip(RoundedCornerShape(percent = 50))
                .background(Brush.verticalGradient(listOf(Color(0xFF16213A), Color(0xFF070C17))))
                .border(1.6.dp, Gold.copy(alpha = 0.85f), RoundedCornerShape(percent = 50))
                .clickable(enabled = onClick != null) { onClick?.invoke() }
                .padding(start = 6.dp, end = 14.dp, top = 5.dp, bottom = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(Brush.verticalGradient(listOf(GoldLight, Color(0xFFD79A16)))),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Filled.Bolt, null, tint = Navy, modifier = Modifier.size(17.dp))
            }
            Spacer(Modifier.width(7.dp))
            AnimatedCoins(coins, fontSize = 18.sp, color = Color.White)
        }
        Spacer(Modifier.height(3.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .clip(RoundedCornerShape(percent = 50))
                    .background(Ice.copy(alpha = 0.22f))
                    .border(1.dp, Ice.copy(alpha = 0.6f), RoundedCornerShape(percent = 50))
                    .padding(horizontal = 6.dp, vertical = 1.dp),
            ) {
                Text("LV $level", color = Ice, fontWeight = FontWeight.ExtraBold, fontSize = 9.sp, maxLines = 1)
            }
            Spacer(Modifier.width(5.dp))
            Text(
                title,
                color = Color.White.copy(alpha = 0.78f),
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

@Composable
fun AnimatedCoins(
    value: Int,
    modifier: Modifier = Modifier,
    fontSize: TextUnit = 18.sp,
    color: Color = Color.White,
) {
    val anim = remember { Animatable(value.toFloat()) }
    LaunchedEffect(value) {
        if (value == 0) anim.snapTo(0f) else anim.animateTo(value.toFloat(), tween(620, easing = FastOutSlowInEasing))
    }
    Text(
        formatCoins(anim.value.roundToInt()),
        modifier = modifier,
        color = color,
        fontWeight = FontWeight.Black,
        fontSize = fontSize,
        maxLines = 1,
        softWrap = false,
    )
}

@Composable
fun JackpotStrip(bet: Int, modifier: Modifier = Modifier) {
    val tiers = listOf(
        Triple("GRAND", JackpotTier.GRAND.amount(bet), GrandTop to GrandBottom),
        Triple("MAJOR", JackpotTier.MAJOR.amount(bet), MajorTop to MajorBottom),
        Triple("MINOR", JackpotTier.MINOR.amount(bet), MinorTop to MinorBottom),
        Triple("MINI", JackpotTier.MINI.amount(bet), MiniTop to MiniBottom),
    )
    Row(modifier.fillMaxWidth()) {
        tiers.forEachIndexed { index, tier ->
            if (index > 0) Spacer(Modifier.width(6.dp))
            JackpotChip(
                label = tier.first,
                amount = tier.second,
                accent = tier.third.first,
                deep = tier.third.second,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun JackpotChip(
    label: String,
    amount: Int,
    accent: Color,
    deep: Color,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier
            .clip(shape)
            .background(Brush.verticalGradient(listOf(deep.copy(alpha = 0.95f), Color(0xF2070C16))))
            .border(1.4.dp, accent.copy(alpha = 0.75f), shape)
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            label,
            color = accent,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 9.sp,
            letterSpacing = 1.1.sp,
            maxLines = 1,
        )
        Text(
            shortMoney(amount),
            color = Color.White,
            fontWeight = FontWeight.Black,
            fontSize = 16.sp,
            maxLines = 1,
            softWrap = false,
        )
    }
}

@Composable
fun WinBoard(
    win: Int,
    jackpotName: String?,
    hint: String,
    modifier: Modifier = Modifier,
) {
    val glow = rememberInfinitePulse(if (win > 0) 900 else 2400)
    val shape = RoundedCornerShape(18.dp)
    val edge = if (win > 0) Gold.copy(alpha = 0.45f + 0.5f * glow) else CrimsonEdge.copy(alpha = 0.35f)
    Column(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Brush.verticalGradient(listOf(Color(0xE62A0D18), Color(0xE6120610))))
            .border(1.5.dp, edge, shape)
            .padding(vertical = 9.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "WIN",
                color = Color.White.copy(alpha = 0.75f),
                fontWeight = FontWeight.ExtraBold,
                fontSize = 14.sp,
                letterSpacing = 1.4.sp,
            )
            Spacer(Modifier.width(10.dp))
            AnimatedCoins(
                win,
                fontSize = 24.sp,
                color = if (win > 0) Gold else Color.White,
            )
            if (jackpotName != null) {
                Spacer(Modifier.width(8.dp))
                Text(
                    jackpotName,
                    color = Gold,
                    fontWeight = FontWeight.Black,
                    fontSize = 12.sp,
                    letterSpacing = 0.8.sp,
                    maxLines = 1,
                )
            }
        }
        Text(
            hint,
            color = Color.White.copy(alpha = 0.55f),
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun FeatureTracker(
    asset: String,
    title: String,
    count: Int,
    target: Int,
    modifier: Modifier = Modifier,
) {
    val ready = count >= target
    val pulse = rememberInfinitePulse(if (ready) 700 else 3000)
    val shape = RoundedCornerShape(14.dp)
    Row(
        modifier
            .clip(shape)
            .background(Brush.verticalGradient(listOf(Color(0xE6141C2C), Color(0xE6080D18))))
            .border(
                1.3.dp,
                if (ready) Gold.copy(alpha = 0.5f + 0.5f * pulse) else Color.White.copy(alpha = 0.14f),
                shape,
            )
            .padding(horizontal = 8.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AssetImage(asset, Modifier.size(26.dp))
        Spacer(Modifier.width(7.dp))
        Column {
            Text(
                title,
                color = if (ready) Gold else Color.White.copy(alpha = 0.9f),
                fontWeight = FontWeight.ExtraBold,
                fontSize = 10.sp,
                letterSpacing = 0.7.sp,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                if (ready) "READY" else "$count of $target on reels",
                color = if (ready) Gold.copy(alpha = 0.9f) else Color.White.copy(alpha = 0.5f),
                fontWeight = FontWeight.Bold,
                fontSize = 9.sp,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun BetStepper(
    bet: Int,
    enabled: Boolean,
    onDown: () -> Unit,
    onUp: () -> Unit,
    modifier: Modifier = Modifier,
    sfx: Sfx? = null,
    haptic: Boolean = true,
) {
    val shape = RoundedCornerShape(percent = 50)
    Row(
        modifier
            .height(44.dp)
            .clip(shape)
            .background(Brush.verticalGradient(listOf(Color(0xFF17223A), Color(0xFF070C17))))
            .border(1.4.dp, CrimsonEdge.copy(alpha = 0.45f), shape)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StepChip(Icons.Filled.Remove, "Lower bet", enabled, onDown, sfx, haptic)
        Column(
            Modifier.weight(1f).padding(horizontal = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                "TOTAL BET",
                color = Color.White.copy(alpha = 0.6f),
                fontWeight = FontWeight.ExtraBold,
                fontSize = 7.5.sp,
                lineHeight = 9.sp,
                letterSpacing = 0.3.sp,
                maxLines = 1,
                softWrap = false,
            )
            Text(
                formatCoins(bet),
                color = Color.White,
                fontWeight = FontWeight.Black,
                fontSize = 15.sp,
                lineHeight = 18.sp,
                maxLines = 1,
                softWrap = false,
            )
        }
        StepChip(Icons.Filled.Add, "Raise bet", enabled, onUp, sfx, haptic)
    }
}

@Composable
private fun StepChip(
    icon: ImageVector,
    description: String,
    enabled: Boolean,
    onClick: () -> Unit,
    sfx: Sfx?,
    haptic: Boolean,
) {
    val view = LocalView.current
    Box(
        Modifier
            .size(32.dp)
            .graphicsLayer { alpha = if (enabled) 1f else 0.4f }
            .clip(CircleShape)
            .background(Brush.verticalGradient(listOf(CrimsonTop, CrimsonBottom)))
            .border(1.2.dp, CrimsonEdge.copy(alpha = 0.7f), CircleShape)
            .clickable(enabled = enabled) {
                if (haptic) view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                sfx?.click()
                onClick()
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, description, tint = Color.White, modifier = Modifier.size(19.dp))
    }
}

@Composable
fun SpinButton(
    spinning: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 104.dp,
    sfx: Sfx? = null,
    haptic: Boolean = true,
) {
    val view = LocalView.current
    val glow = rememberInfinitePulse(1500)
    val sweep by rememberInfiniteTransition(label = "spinner").animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(1100, easing = LinearEasing), RepeatMode.Restart),
        label = "sweep",
    )
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val radius = this.size.minDimension / 2f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Gold.copy(alpha = 0.34f + 0.2f * glow),
                        Color.Transparent,
                    ),
                    center = center,
                    radius = radius,
                ),
                radius = radius,
            )
        }
        Box(
            Modifier
                .size(size * 0.82f)
                .graphicsLayer { alpha = if (enabled) 1f else 0.55f }
                .clip(CircleShape)
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFFFFF0B4), Gold, Color(0xFFD08F0C)),
                    ),
                )
                .border(3.dp, Color.White.copy(alpha = 0.4f), CircleShape)
                .clickable(enabled = enabled) {
                    if (haptic) view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                    sfx?.primary()
                    onClick()
                },
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    Icons.Filled.Sync,
                    null,
                    tint = Navy,
                    modifier = Modifier
                        .size(size * 0.26f)
                        .graphicsLayer { rotationZ = if (spinning) sweep else 0f },
                )
                Text(
                    "SPIN",
                    color = Navy,
                    fontWeight = FontWeight.Black,
                    fontSize = 14.sp,
                    letterSpacing = 1.sp,
                    maxLines = 1,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
fun rememberInfinitePulse(periodMs: Int): Float {
    val pulse by rememberInfiniteTransition(label = "pulse").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(periodMs, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "value",
    )
    return pulse
}

enum class WinTier { BIG, MEGA, JACKPOT }

data class WinEvent(val id: Long, val amount: Int, val tier: WinTier, val title: String)

private class Spark(
    val angle: Float,
    val reach: Float,
    val radius: Float,
    val delay: Float,
    val tint: Color,
)

private fun buildSparks(count: Int): List<Spark> {
    val palette = listOf(Gold, GoldLight, Ice, Color(0xFFFFB347), Color.White)
    return List(count) {
        Spark(
            angle = Random.nextFloat() * 6.2832f,
            reach = 0.35f + Random.nextFloat() * 0.75f,
            radius = 3.5f + Random.nextFloat() * 7f,
            delay = Random.nextFloat() * 0.35f,
            tint = palette[Random.nextInt(palette.size)],
        )
    }
}

@Composable
fun WinCelebration(event: WinEvent?, onFinished: () -> Unit) {
    if (event == null) return
    val duration = when (event.tier) {
        WinTier.BIG -> 2200
        WinTier.MEGA -> 2800
        WinTier.JACKPOT -> 3600
    }
    val progress = remember(event.id) { Animatable(0f) }
    val sparks = remember(event.id) { buildSparks(if (event.tier == WinTier.JACKPOT) 96 else 60) }
    val rays by rememberInfiniteTransition(label = "rays").animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing), RepeatMode.Restart),
        label = "rayspin",
    )
    LaunchedEffect(event.id) {
        progress.snapTo(0f)
        progress.animateTo(1f, tween(duration, easing = LinearEasing))
        onFinished()
    }

    val p = progress.value
    val appear = (p / 0.16f).coerceIn(0f, 1f)
    val exit = ((p - 0.84f) / 0.16f).coerceIn(0f, 1f)
    val alpha = appear * (1f - exit)
    val settle = ((p - 0.16f) / 0.12f).coerceIn(0f, 1f)
    val scale = 0.62f + 0.52f * FastOutSlowInEasing.transform(appear) - 0.12f * settle
    val shown = (event.amount * (p / 0.55f).coerceIn(0f, 1f)).roundToInt()

    Box(
        Modifier
            .fillMaxSize()
            .graphicsLayer { this.alpha = alpha }
            .background(Color.Black.copy(alpha = 0.62f))
            .clickable { onFinished() },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val maxR = size.minDimension * 0.62f
            val rayCount = 16
            for (i in 0 until rayCount) {
                val a = Math.toRadians((rays + i * (360.0 / rayCount))).toFloat()
                val spread = 0.16f
                val tipX = cx + cos(a) * maxR
                val tipY = cy + sin(a) * maxR
                val leftX = cx + cos(a - spread) * maxR * 0.28f
                val leftY = cy + sin(a - spread) * maxR * 0.28f
                val rightX = cx + cos(a + spread) * maxR * 0.28f
                val rightY = cy + sin(a + spread) * maxR * 0.28f
                val path = androidx.compose.ui.graphics.Path().apply {
                    moveTo(cx, cy)
                    lineTo(leftX, leftY)
                    lineTo(tipX, tipY)
                    lineTo(rightX, rightY)
                    close()
                }
                drawPath(path, color = Gold.copy(alpha = 0.07f))
            }
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Gold.copy(alpha = 0.3f), Color.Transparent),
                    center = Offset(cx, cy),
                    radius = maxR * 0.8f,
                ),
                radius = maxR * 0.8f,
                center = Offset(cx, cy),
            )
            for (spark in sparks) {
                val t = ((p - spark.delay) / (0.85f - spark.delay).coerceAtLeast(0.1f)).coerceIn(0f, 1f)
                if (t <= 0f) continue
                val eased = 1f - (1f - t) * (1f - t)
                val dist = maxR * spark.reach * eased
                val x = cx + cos(spark.angle) * dist
                val y = cy + sin(spark.angle) * dist + maxR * 0.42f * t * t
                val fade = (1f - t)
                drawCircle(
                    color = spark.tint.copy(alpha = 0.85f * fade),
                    radius = spark.radius,
                    center = Offset(x, y),
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.7f * fade),
                    radius = spark.radius * 0.35f,
                    center = Offset(x - spark.radius * 0.25f, y - spark.radius * 0.25f),
                )
            }
        }
        Column(
            Modifier.graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                event.title,
                color = Gold,
                fontWeight = FontWeight.Black,
                fontSize = if (event.tier == WinTier.JACKPOT) 34.sp else 30.sp,
                letterSpacing = 2.sp,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(6.dp))
            Box(
                Modifier
                    .clip(RoundedCornerShape(percent = 50))
                    .background(Brush.verticalGradient(listOf(PanelDeep, Color(0xF2050A14))))
                    .border(2.dp, Gold.copy(alpha = 0.8f), RoundedCornerShape(percent = 50))
                    .padding(horizontal = 22.dp, vertical = 10.dp),
            ) {
                Text(
                    "+${formatCoins(shown)}",
                    color = Color.White,
                    fontWeight = FontWeight.Black,
                    fontSize = 30.sp,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
    }
}

fun shortMoney(value: Int): String = when {
    value >= 1_000_000 -> "%.1fM".format(value / 1_000_000.0)
    value >= 10_000 -> "%.0fK".format(value / 1000.0)
    value >= 1_000 -> "%.1fK".format(value / 1000.0)
    else -> value.toString()
}
