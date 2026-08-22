package com.icelegendsadventure.icelegendsgame.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.icelegendsadventure.icelegendsgame.AssetBitmaps
import com.icelegendsadventure.icelegendsgame.audio.Sfx
import com.icelegendsadventure.icelegendsgame.ui.theme.Gold
import com.icelegendsadventure.icelegendsgame.ui.theme.Ice
import com.icelegendsadventure.icelegendsgame.ui.theme.formatCoins

@Composable
fun AssetImage(
    path: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Fit,
    alignment: Alignment = Alignment.Center,
) {
    val context = LocalContext.current
    val image = remember(path) {
        AssetBitmaps.get(context, path)
        AssetBitmaps.imageBitmap(path)
    }
    image?.let {
        Image(
            bitmap = it,
            contentDescription = null,
            modifier = modifier,
            contentScale = contentScale,
            alignment = alignment,
        )
    }
}

@Composable
fun SceneBackdrop(asset: String, scrim: Float = 0.38f, content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize()) {
        AssetImage(asset, Modifier.fillMaxSize(), ContentScale.Crop)
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = scrim)))
        content()
    }
}

@Composable
fun FrostPanel(
    modifier: Modifier = Modifier,
    gold: Boolean = false,
    padding: PaddingValues = PaddingValues(16.dp),
    content: @Composable () -> Unit,
) {
    val shape = RoundedCornerShape(20.dp)
    Box(
        modifier
            .shadow(12.dp, shape)
            .clip(shape)
            .background(Brush.verticalGradient(listOf(Color(0xF2122236), Color(0xF2060C17))))
            .border(1.4.dp, if (gold) Gold.copy(alpha = 0.8f) else Ice.copy(alpha = 0.32f), shape)
            .padding(padding),
    ) { content() }
}

@Composable
fun IceButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    primary: Boolean = false,
    enabled: Boolean = true,
    sfx: Sfx,
    haptic: Boolean = true,
) {
    PillButton(
        label = label,
        onClick = onClick,
        modifier = modifier,
        icon = icon,
        tone = if (primary) PillTone.GOLD else PillTone.BLUE,
        enabled = enabled,
        height = 48.dp,
        fontSize = 14.sp,
        sfx = sfx,
        haptic = haptic,
    )
}

@Composable
fun CoinChip(coins: Int, onClick: (() -> Unit)? = null) {
    val shape = RoundedCornerShape(percent = 50)
    Row(
        Modifier
            .clip(shape)
            .background(Brush.verticalGradient(listOf(Color(0xFF16213A), Color(0xFF070C17))))
            .border(1.5.dp, Gold.copy(alpha = 0.85f), shape)
            .clickable(enabled = onClick != null) { onClick?.invoke() }
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Filled.MonetizationOn, null, tint = Gold, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(6.dp))
        Text(formatCoins(coins), color = Color.White, fontWeight = FontWeight.Black, fontSize = 16.sp)
        if (onClick != null) {
            Spacer(Modifier.width(4.dp))
            Icon(Icons.Filled.AddCircle, null, tint = Ice, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
fun BackChip(onClick: () -> Unit) {
    RoundIconButton(
        icon = Icons.AutoMirrored.Filled.ArrowBack,
        description = "Back",
        onClick = onClick,
        size = 44.dp,
    )
}

@Composable
fun ScreenHeader(
    title: String,
    back: () -> Unit,
    modifier: Modifier = Modifier,
    light: Boolean = false,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        BackChip(back)
        Spacer(Modifier.width(10.dp))
        Text(
            title.uppercase(),
            color = if (light) Color(0xFF111111) else Color.White,
            fontSize = 20.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 1.4.sp,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        trailing?.invoke()
    }
}

fun Modifier.fullButton(): Modifier = this.fillMaxWidth()
