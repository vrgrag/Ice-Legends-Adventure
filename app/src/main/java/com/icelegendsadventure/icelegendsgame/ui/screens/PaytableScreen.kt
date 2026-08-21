package com.icelegendsadventure.icelegendsgame.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.icelegendsadventure.icelegendsgame.GameStore
import com.icelegendsadventure.icelegendsgame.slot.BONUS_FISH
import com.icelegendsadventure.icelegendsgame.slot.BONUS_WILDS
import com.icelegendsadventure.icelegendsgame.slot.JackpotTier
import com.icelegendsadventure.icelegendsgame.slot.SlotEngine
import com.icelegendsadventure.icelegendsgame.slot.SlotSymbol
import com.icelegendsadventure.icelegendsgame.ui.components.AssetImage
import com.icelegendsadventure.icelegendsgame.ui.components.FISHING_FLOOR
import com.icelegendsadventure.icelegendsgame.ui.components.FrostPanel
import com.icelegendsadventure.icelegendsgame.ui.components.SceneBackdrop
import com.icelegendsadventure.icelegendsgame.ui.components.ScreenHeader
import com.icelegendsadventure.icelegendsgame.ui.theme.Gold
import com.icelegendsadventure.icelegendsgame.ui.theme.Ice
import com.icelegendsadventure.icelegendsgame.ui.theme.formatCoins
import kotlin.math.ceil

@Composable
fun PaytableScreen(store: GameStore, back: () -> Unit) {
    val lineBet = ceil(store.bet / SlotEngine.LINE_COUNT.toDouble()).toInt().coerceAtLeast(1)
    SceneBackdrop(store.backgroundAsset) {
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(16.dp),
        ) {
            ScreenHeader("Paytable", back)
            Spacer(Modifier.height(8.dp))
            Text(
                "Pays shown for the current line bet (${formatCoins(lineBet)}). 20 lines. Joker substitutes for all symbols.",
                color = Color.White.copy(0.86f),
            )
            Spacer(Modifier.height(12.dp))
            LazyColumn(modifier = Modifier.weight(1f)) {
                items(SlotSymbol.entries.toList()) { symbol ->
                    FrostPanel(modifier = Modifier.padding(bottom = 8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            AssetImage(symbol.asset, Modifier.size(48.dp))
                            Spacer(Modifier.width(10.dp))
                            Text(symbol.displayName, color = Color.White, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                            PayCell("3x", symbol.pay3 * lineBet)
                            PayCell("4x", symbol.pay4 * lineBet)
                            PayCell("5x", symbol.pay5 * lineBet)
                        }
                    }
                }
                item {
                    FrostPanel(gold = true, modifier = Modifier.padding(bottom = 8.dp)) {
                        Column {
                            Text("Bonus Wheel", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                            Spacer(Modifier.height(8.dp))
                            Text("Land $BONUS_WILDS or more Jokers anywhere to open the Ice Wheel.", color = Color.White)
                            Text("4 or more Jokers upgrade it to the Emerald Wheel.", color = Color.White)
                            Text("The wheel prize multiplies your total bet, up to x250.", color = Ice)
                        }
                    }
                }
                item {
                    FrostPanel(gold = true, modifier = Modifier.padding(bottom = 8.dp)) {
                        Column {
                            Text("Ice Fishing", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                            Spacer(Modifier.height(8.dp))
                            Text("Land $BONUS_FISH or more Gold Fish anywhere to cast a line.", color = Color.White)
                            Text("Hold anywhere on the screen to reel in — the multiplier keeps climbing.", color = Color.White)
                            Text("The line snaps at a break point rolled before the cast; release before it to keep the multiplier.", color = Color.White)
                            Text("A snapped line still pays the guaranteed x${FISHING_FLOOR.toInt()}. 4 or more Gold Fish drop the tightest break points.", color = Ice)
                        }
                    }
                }
                item {
                    FrostPanel(gold = true) {
                        Column {
                            Text("Jackpots", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                            Spacer(Modifier.height(8.dp))
                            Text("MINI — 3 Bells  ·  ${formatCoins(JackpotTier.MINI.amount(store.bet))}", color = Color.White)
                            Text("MINOR — 3 BAR  ·  ${formatCoins(JackpotTier.MINOR.amount(store.bet))}", color = Color.White)
                            Text("MAJOR — 3 Crowns  ·  ${formatCoins(JackpotTier.MAJOR.amount(store.bet))}", color = Color.White)
                            Text("GRAND — 5 Jokers  ·  ${formatCoins(JackpotTier.GRAND.amount(store.bet))}", color = Color.White)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PayCell(label: String, value: Int) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(start = 8.dp)) {
        Text(label, color = Ice, fontSize = 11.sp)
        Text(formatCoins(value), color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
    }
}
