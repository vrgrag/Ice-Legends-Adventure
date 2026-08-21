package com.icelegendsadventure.icelegendsgame.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.icelegendsadventure.icelegendsgame.GameStore
import com.icelegendsadventure.icelegendsgame.audio.Sfx
import com.icelegendsadventure.icelegendsgame.ui.Routes
import com.icelegendsadventure.icelegendsgame.ui.components.AssetImage
import com.icelegendsadventure.icelegendsgame.ui.components.BalancePill
import com.icelegendsadventure.icelegendsgame.ui.components.JackpotStrip
import com.icelegendsadventure.icelegendsgame.ui.components.PillButton
import com.icelegendsadventure.icelegendsgame.ui.components.PillTone
import com.icelegendsadventure.icelegendsgame.ui.components.RoundIconButton
import com.icelegendsadventure.icelegendsgame.ui.components.SceneBackdrop
import com.icelegendsadventure.icelegendsgame.ui.components.rememberInfinitePulse
import com.icelegendsadventure.icelegendsgame.ui.theme.Gold
import com.icelegendsadventure.icelegendsgame.ui.theme.Ice

@Composable
fun MainMenuScreen(store: GameStore, sfx: Sfx, open: (String) -> Unit) {
    var showDisclaimer by remember { mutableStateOf(false) }
    LaunchedEffect(store.seenDisclaimer) {
        if (!store.seenDisclaimer) showDisclaimer = true
    }

    val motion = rememberInfiniteTransition(label = "hub")
    val zeusBob by motion.animateFloat(
        initialValue = 0f, targetValue = -10f,
        animationSpec = infiniteRepeatable(tween(2200), RepeatMode.Reverse),
        label = "zeus",
    )
    val jokerBob by motion.animateFloat(
        initialValue = 0f, targetValue = 10f,
        animationSpec = infiniteRepeatable(tween(1900), RepeatMode.Reverse),
        label = "joker",
    )
    val gemSpin by motion.animateFloat(
        initialValue = -8f, targetValue = 8f,
        animationSpec = infiniteRepeatable(tween(2600, easing = LinearEasing), RepeatMode.Reverse),
        label = "gem",
    )
    val pulse = rememberInfinitePulse(900)

    SceneBackdrop(store.backgroundAsset, 0.34f) {
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 14.dp, vertical = 8.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BalancePill(
                    coins = store.coins,
                    level = store.level,
                    title = store.levelTitle,
                    onClick = { open(Routes.SHOP) },
                )
                Spacer(Modifier.weight(1f))
                if (store.canClaimDaily) {
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(percent = 50))
                            .background(Gold.copy(alpha = 0.16f + 0.14f * pulse))
                            .border(1.2.dp, Gold, RoundedCornerShape(percent = 50))
                            .clickable { open(Routes.DAILY) }
                            .padding(horizontal = 11.dp, vertical = 8.dp),
                    ) {
                        Text(
                            "GIFT READY",
                            color = Gold,
                            fontWeight = FontWeight.Black,
                            fontSize = 11.sp,
                            letterSpacing = 0.8.sp,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                }
                RoundIconButton(
                    Icons.Filled.Settings,
                    "Settings",
                    onClick = { open(Routes.SETTINGS) },
                    sfx = sfx,
                    haptic = store.hapticOn,
                )
            }

            Spacer(Modifier.height(10.dp))
            JackpotStrip(store.bet)

            Box(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(top = 6.dp),
            ) {
                AssetImage(
                    "sliced/zeus.png",
                    Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxHeight(0.94f)
                        .fillMaxWidth(0.46f)
                        .clipToBounds()
                        .offset(x = (-8).dp, y = zeusBob.dp),
                    contentScale = ContentScale.Fit,
                    alignment = Alignment.BottomCenter,
                )
                AssetImage(
                    "sliced/joker.png",
                    Modifier
                        .align(Alignment.BottomEnd)
                        .fillMaxHeight(0.94f)
                        .fillMaxWidth(0.46f)
                        .clipToBounds()
                        .offset(x = 8.dp, y = jokerBob.dp),
                    contentScale = ContentScale.Fit,
                    alignment = Alignment.BottomCenter,
                )
                AssetImage(
                    "sliced/gem_blue.png",
                    Modifier
                        .align(Alignment.TopCenter)
                        .size((50 + 8 * pulse).dp)
                        .rotate(gemSpin),
                )
                AssetImage(
                    "sliced/crown.png",
                    Modifier
                        .align(Alignment.CenterStart)
                        .padding(start = 6.dp, bottom = 80.dp)
                        .size(42.dp)
                        .offset(y = (zeusBob / 2).dp),
                )

                FeaturedMachine(
                    sfx = sfx,
                    haptic = store.hapticOn,
                    glow = pulse,
                    onPlay = { open(Routes.SLOT) },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(bottom = 6.dp),
                )
            }

            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PillButton(
                    "DAILY GIFT",
                    { open(Routes.DAILY) },
                    Modifier.weight(1f),
                    icon = Icons.Filled.CardGiftcard,
                    tone = if (store.canClaimDaily) PillTone.GOLD else PillTone.BLUE,
                    fontSize = 13.sp,
                    sfx = sfx,
                    haptic = store.hapticOn,
                )
                PillButton(
                    "ICE BANK",
                    { open(Routes.SHOP) },
                    Modifier.weight(1f),
                    icon = Icons.Filled.Storefront,
                    tone = PillTone.BLUE,
                    fontSize = 13.sp,
                    sfx = sfx,
                    haptic = store.hapticOn,
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PillButton(
                    "RECORDS",
                    { open(Routes.RECORDS) },
                    Modifier.weight(1f),
                    icon = Icons.Filled.EmojiEvents,
                    tone = PillTone.DARK,
                    fontSize = 13.sp,
                    sfx = sfx,
                    haptic = store.hapticOn,
                )
                PillButton(
                    "PAYTABLE",
                    { open(Routes.PAYTABLE) },
                    Modifier.weight(1f),
                    icon = Icons.Filled.TableChart,
                    tone = PillTone.DARK,
                    fontSize = 13.sp,
                    sfx = sfx,
                    haptic = store.hapticOn,
                )
            }
            Spacer(Modifier.height(6.dp))
        }
    }

    if (showDisclaimer) {
        AlertDialog(
            onDismissRequest = {},
            title = { Text("Virtual Casino") },
            text = {
                Text("Ice Legends Adventure is a social casino for entertainment only. Credits are virtual and have no real-world value. No real-money gambling.")
            },
            confirmButton = {
                TextButton(onClick = {
                    store.acknowledgeDisclaimer()
                    showDisclaimer = false
                }) { Text("CONTINUE", color = Gold, fontWeight = FontWeight.Bold) }
            },
        )
    }
}

@Composable
private fun FeaturedMachine(
    sfx: Sfx,
    haptic: Boolean,
    glow: Float,
    onPlay: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(26.dp)
    Box(
        modifier
            .clip(shape)
            .border(1.6.dp, Gold.copy(alpha = 0.55f + 0.35f * glow), shape),
    ) {
        AssetImage("bg1_asset.webp", Modifier.matchParentSize(), ContentScale.Crop)
        Box(
            Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0x33000000), Color(0xF2060D18)),
                    ),
                ),
        )
        Column(Modifier.padding(16.dp)) {
            Text(
                "OLYMPUS ICE",
                color = Gold,
                fontWeight = FontWeight.Black,
                fontSize = 22.sp,
                letterSpacing = 1.6.sp,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                "5 reels  ·  20 lines  ·  Joker Wild",
                color = Ice.copy(alpha = 0.9f),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(12.dp))
            PillButton(
                "PLAY",
                onPlay,
                Modifier.fillMaxWidth(),
                icon = Icons.Filled.Casino,
                tone = PillTone.GOLD,
                height = 52.dp,
                fontSize = 17.sp,
                sfx = sfx,
                haptic = haptic,
            )
        }
    }
}
