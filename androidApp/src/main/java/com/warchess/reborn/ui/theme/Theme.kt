package com.warchess.reborn.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val PurpleDeep = Color(0xFF1A0F2E)
val PurpleMid = Color(0xFF3B1E63)
val Gold = Color(0xFFFFD700)
val LightSquare = Color(0xFFEADFC8)
val DarkSquare = Color(0xFF7A5A3A)
val Highlight = Color(0xFF6EC6FF)
val Selected = Color(0xFFFFD700)
val Danger = Color(0xFFE53935)
val Success = Color(0xFF4CAF50)

private val scheme = darkColorScheme(
    primary = Gold,
    onPrimary = PurpleDeep,
    secondary = PurpleMid,
    background = PurpleDeep,
    surface = Color(0xFF241536),
    onSurface = Color(0xFFEADFC8)
)

@Composable
fun WarChessTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = scheme, content = content)
}
