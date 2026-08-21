package com.icelegendsadventure.icelegendsgame.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.icelegendsadventure.icelegendsgame.GameStore
import com.icelegendsadventure.icelegendsgame.audio.Sfx
import com.icelegendsadventure.icelegendsgame.ui.components.CoinChip
import com.icelegendsadventure.icelegendsgame.ui.components.FrostPanel
import com.icelegendsadventure.icelegendsgame.ui.components.IceButton
import com.icelegendsadventure.icelegendsgame.ui.components.SceneBackdrop
import com.icelegendsadventure.icelegendsgame.ui.components.ScreenHeader
import com.icelegendsadventure.icelegendsgame.ui.theme.Gold
import com.icelegendsadventure.icelegendsgame.ui.theme.formatCoins

@Composable
fun ShopScreen(store: GameStore, sfx: Sfx, back: () -> Unit) {
    SceneBackdrop(store.backgroundAsset) {
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(16.dp),
        ) {
            ScreenHeader("Ice Bank", back) { CoinChip(store.coins) }
            Spacer(Modifier.height(12.dp))
            FrostPanel {
                Text(
                    "These packs add virtual credits only. They cannot be cashed out.",
                    color = Color.White.copy(0.86f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Spacer(Modifier.height(14.dp))
            LazyColumn(modifier = Modifier.weight(1f)) {
                itemsIndexed(GameStore.SHOP_PACKS) { index, pack ->
                    FrostPanel(modifier = Modifier.padding(bottom = 10.dp), gold = index == GameStore.SHOP_PACKS.lastIndex) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Savings, null, tint = Gold)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(pack.label, color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                                Text("+${formatCoins(pack.coins)} credits", color = Color.White)
                            }
                            IceButton("GET", {
                                store.buyPack(pack.code)
                                sfx.coin()
                            }, primary = true, sfx = sfx, haptic = store.hapticOn)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun RecordsScreen(store: GameStore, back: () -> Unit) {
    SceneBackdrop(store.backgroundAsset) {
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(16.dp),
        ) {
            ScreenHeader("Records", back)
            Spacer(Modifier.height(18.dp))
            FrostPanel(gold = true) {
                Column {
                    RecordRow("Balance", formatCoins(store.coins))
                    RecordRow("Total spins", formatCoins(store.totalSpins))
                    RecordRow("Biggest win", formatCoins(store.biggestWin))
                    RecordRow("Credits won", formatCoins(store.lifetimeWon))
                    RecordRow("Daily streak", "${store.dailyStreak} / 7")
                }
            }
            Spacer(Modifier.weight(1f))
            FrostPanel {
                Text("Play for fun. Virtual credits never convert to real money.", color = Color.White, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
private fun RecordRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        Text(label, color = Color.White, modifier = Modifier.weight(1f))
        Text(value, color = Color.White, fontWeight = FontWeight.ExtraBold)
    }
}
