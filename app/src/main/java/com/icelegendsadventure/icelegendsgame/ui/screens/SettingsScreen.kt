package com.icelegendsadventure.icelegendsgame.ui.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.icelegendsadventure.icelegendsgame.GameStore
import com.icelegendsadventure.icelegendsgame.audio.Sfx
import com.icelegendsadventure.icelegendsgame.ui.Routes
import com.icelegendsadventure.icelegendsgame.ui.components.AssetImage
import com.icelegendsadventure.icelegendsgame.ui.components.FrostPanel
import com.icelegendsadventure.icelegendsgame.ui.components.SceneBackdrop
import com.icelegendsadventure.icelegendsgame.ui.components.ScreenHeader
import com.icelegendsadventure.icelegendsgame.ui.screens.WebPages
import com.icelegendsadventure.icelegendsgame.ui.theme.Gold
import com.icelegendsadventure.icelegendsgame.ui.theme.Ice

@Composable
fun SettingsScreen(store: GameStore, sfx: Sfx, open: (String) -> Unit, back: () -> Unit) {
    SceneBackdrop(store.backgroundAsset) {
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(16.dp),
        ) {
            ScreenHeader("Settings", back)
            Spacer(Modifier.height(18.dp))
            FrostPanel {
                Column {
                    SettingRow("Sound effects", "Buttons, wins and alerts", store.soundOn) {
                        store.setSound(it)
                        sfx.enabled = it
                        if (it) sfx.click()
                    }
                    SettingRow("Haptics", "Light vibration on actions", store.hapticOn, store::setHaptic)
                }
            }
            Spacer(Modifier.height(16.dp))
            Text("Table background", color = Color.White, fontWeight = FontWeight.ExtraBold)
            Spacer(Modifier.height(10.dp))
            Row {
                GameStore.BACKGROUNDS.forEachIndexed { index, path ->
                    AssetImage(
                        path,
                        Modifier
                            .weight(1f)
                            .height(96.dp)
                            .padding(end = if (index == 2) 0.dp else 8.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .border(2.dp, if (store.backgroundIndex == index) Gold else Color.White.copy(0.24f), RoundedCornerShape(16.dp))
                            .clickable {
                                sfx.click()
                                store.setBackground(index)
                            },
                        ContentScale.Crop,
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            FrostPanel {
                Column {
                    LegalLink("Privacy Policy", "How we handle your data") {
                        sfx.click()
                        open("${Routes.WEB}/${WebPages.PRIVACY}")
                    }
                    LegalLink("Support", "Help, contact, and FAQs") {
                        sfx.click()
                        open("${Routes.WEB}/${WebPages.SUPPORT}")
                    }
                }
            }
            Spacer(Modifier.weight(1f))
            FrostPanel {
                Text(
                    "Virtual credits only. Package com.icelegendsadventure.icelegendsgame",
                    color = Color.White.copy(0.75f),
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun LegalLink(title: String, subtitle: String, onClick: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
    ) {
        Text(title, color = Color.White, fontWeight = FontWeight.Bold)
        Text(subtitle, color = Ice.copy(alpha = 0.85f), fontSize = 13.sp)
    }
}

@Composable
private fun SettingRow(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, color = Color.White, fontWeight = FontWeight.Bold)
            Text(subtitle, color = Color.White.copy(0.7f), fontSize = 13.sp)
        }
        Switch(checked, onChange, colors = SwitchDefaults.colors(checkedThumbColor = Gold, checkedTrackColor = Gold.copy(0.45f)))
    }
}
