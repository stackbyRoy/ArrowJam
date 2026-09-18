package com.arrowjam.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val PrimaryBlue = Color(0xFF2F80ED)
val DeepBlue = Color(0xFF1769E0)
val BackgroundLight = Color(0xFFF8FAFC)
val BoardBackground = Color(0xFFFFFFFF)
val ArrowCharcoal = Color(0xFF202124)
val ArrowSelectedBlue = Color(0xFF2F80ED)
val ArrowHintGlow = Color(0xFF2F80ED)
val SuccessGreen = Color(0xFF35B77A)
val StarGold = Color(0xFFFFB800)
val StarEmpty = Color(0xFFE2E8F0)
val GridColor = Color(0x18202124) // 9.5% opacity
val TextPrimary = Color(0xFF1E293B)
val TextSecondary = Color(0xFF64748B)
val BorderSubtle = Color(0xFFE2E8F0)
val CardSurface = Color(0xFFFFFFFF)

private val LightColorScheme = lightColorScheme(
    primary = PrimaryBlue,
    onPrimary = Color.White,
    secondary = DeepBlue,
    onSecondary = Color.White,
    background = BackgroundLight,
    onBackground = TextPrimary,
    surface = CardSurface,
    onSurface = TextPrimary
)

@Composable
fun ArrowJamTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LightColorScheme,
        content = content
    )
}
