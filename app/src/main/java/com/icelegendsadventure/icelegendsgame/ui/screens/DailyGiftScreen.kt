package com.icelegendsadventure.icelegendsgame.ui.screens

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.icelegendsadventure.icelegendsgame.GameStore
import com.icelegendsadventure.icelegendsgame.audio.Sfx
import com.icelegendsadventure.icelegendsgame.ui.components.FrostPanel
import com.icelegendsadventure.icelegendsgame.ui.components.IceButton
import com.icelegendsadventure.icelegendsgame.ui.components.SceneBackdrop
import com.icelegendsadventure.icelegendsgame.ui.components.ScreenHeader
import com.icelegendsadventure.icelegendsgame.ui.components.fullButton
import com.icelegendsadventure.icelegendsgame.ui.theme.Gold
import com.icelegendsadventure.icelegendsgame.ui.theme.Ice
import com.icelegendsadventure.icelegendsgame.ui.theme.formatCoins

@Composable
fun DailyGiftScreen(store: GameStore, sfx: Sfx, back: () -> Unit) {
    val context = LocalContext.current
    SceneBackdrop(store.backgroundAsset) {
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(16.dp),
        ) {
            ScreenHeader("Daily Gift", back)
            Spacer(Modifier.height(18.dp))
            FrostPanel(gold = true) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    Text("Login seven days in a row to climb the ice vault.", color = Color.White, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(8.dp))
                    Text("Current streak: ${store.dailyStreak} / 7", color = Gold, fontWeight = FontWeight.ExtraBold)
                }
            }
            Spacer(Modifier.height(16.dp))
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(7) { index ->
                    val day = index + 1
                    val isToday = store.isTodaySlot(day)
                    val claimed = !isToday && day <= store.dailyStreak && !(store.canClaimDaily && store.dailyStreak >= 7 && day == 7)
                    FrostPanel(gold = isToday) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                            Text("DAY $day", color = Color.White, fontWeight = FontWeight.ExtraBold)
                            Spacer(Modifier.height(6.dp))
                            Text("+${formatCoins(GameStore.DAILY_REWARDS[index])}", color = Gold, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                when {
                                    claimed -> "Claimed"
                                    isToday -> "Ready"
                                    else -> "Locked"
                                },
                                color = when {
                                    claimed -> Ice
                                    isToday -> Gold
                                    else -> Color.White.copy(0.54f)
                                },
                            )
                        }
                    }
                }
            }
            IceButton(
                if (store.canClaimDaily) "CLAIM GIFT" else "ALREADY CLAIMED",
                onClick = {
                    val reward = store.claimDaily() ?: return@IceButton
                    sfx.reward()
                    Toast.makeText(context, "You collected ${formatCoins(reward)} credits!", Toast.LENGTH_SHORT).show()
                },
                modifier = Modifier.fullButton(),
                icon = Icons.Filled.CardGiftcard,
                primary = true,
                enabled = store.canClaimDaily,
                sfx = sfx,
                haptic = store.hapticOn,
            )
        }
    }
}
