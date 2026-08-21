package com.icelegendsadventure.icelegendsgame.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.icelegendsadventure.icelegendsgame.GameStore
import com.icelegendsadventure.icelegendsgame.audio.Sfx
import com.icelegendsadventure.icelegendsgame.ui.Routes
import com.icelegendsadventure.icelegendsgame.ui.components.AssetImage
import com.icelegendsadventure.icelegendsgame.ui.components.CoinChip
import com.icelegendsadventure.icelegendsgame.ui.components.IceButton
import com.icelegendsadventure.icelegendsgame.ui.components.SceneBackdrop
import com.icelegendsadventure.icelegendsgame.ui.components.ScreenHeader
import com.icelegendsadventure.icelegendsgame.ui.theme.Gold

@Composable
fun LobbyScreen(store: GameStore, sfx: Sfx, open: (String) -> Unit, back: () -> Unit) {
    SceneBackdrop(store.backgroundAsset) {
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(16.dp),
        ) {
            ScreenHeader("Machines", back) { CoinChip(store.coins) { open(Routes.SHOP) } }
            Spacer(Modifier.height(18.dp))
            Column(Modifier.verticalScroll(rememberScrollState())) {
                MachineCard("Olympus Ice", "5 reels · 20 lines · Joker Wild", "bg1_asset.webp", true, sfx, store.hapticOn) { open(Routes.SLOT) }
                Spacer(Modifier.height(14.dp))
                MachineCard("Candy Court", "Coming soon", "bg2_asset.webp", false, sfx, store.hapticOn)
                Spacer(Modifier.height(14.dp))
                MachineCard("Ruby Depths", "Coming soon", "bg3_asset.webp", false, sfx, store.hapticOn)
            }
        }
    }
}

@Composable
private fun MachineCard(
    title: String,
    subtitle: String,
    background: String,
    unlocked: Boolean,
    sfx: Sfx,
    haptic: Boolean,
    onPlay: (() -> Unit)? = null,
) {
    Box(
        Modifier
            .fillMaxWidth()
            .height(168.dp)
            .clip(RoundedCornerShape(24.dp)),
    ) {
        AssetImage(background, Modifier.fillMaxSize(), ContentScale.Crop)
        Box(Modifier.fillMaxSize().background(Color.Black.copy(if (unlocked) 0.28f else 0.55f)))
        Column(Modifier.padding(16.dp).fillMaxSize()) {
            Text(title, color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
            Text(subtitle, color = Color.White.copy(0.85f))
            Spacer(Modifier.weight(1f))
            if (unlocked && onPlay != null) {
                IceButton("ENTER", onPlay, icon = null, primary = true, sfx = sfx, haptic = haptic)
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Lock, null, tint = Gold)
                    Spacer(Modifier.width(6.dp))
                    Text("Locked", color = Gold, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
