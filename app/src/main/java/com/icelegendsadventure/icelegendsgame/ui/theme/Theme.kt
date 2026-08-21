package com.icelegendsadventure.icelegendsgame.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Navy = Color(0xFF071526)
val Deep = Color(0xFF0B2A4A)
val Ice = Color(0xFF7FE7FF)
val IceDim = Color(0xFF3AA0C8)
val Gold = Color(0xFFFFD45A)
val GoldDeep = Color(0xFFC48A12)
val Panel = Color(0xCC082033)

val GoldLight = Color(0xFFFFF0B4)
val PanelDeep = Color(0xF00A1220)
val SteelTop = Color(0xFF1E4670)
val SteelBottom = Color(0xFF0B1A2B)
val CrimsonTop = Color(0xFF9C2038)
val CrimsonBottom = Color(0xFF3A0A16)
val CrimsonEdge = Color(0xFFE0637C)

val GrandTop = Color(0xFFFFD36A)
val GrandBottom = Color(0xFF6A4207)
val MajorTop = Color(0xFF63E39B)
val MajorBottom = Color(0xFF0B5236)
val MinorTop = Color(0xFF77D6FF)
val MinorBottom = Color(0xFF0A466E)
val MiniTop = Color(0xFFC79BFF)
val MiniBottom = Color(0xFF391C66)

private val scheme = darkColorScheme(
    primary = Gold,
    secondary = Ice,
    background = Navy,
    surface = Deep,
    onPrimary = Navy,
    onSecondary = Navy,
    onBackground = Color.White,
    onSurface = Color.White,
)

@Composable
fun IceTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = scheme, content = content)
}

fun formatCoins(value: Int): String =
    "%,d".format(value)
