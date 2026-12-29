package com.smartwake.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val SlateBg = Color(0xFF0B1120)
val SlateCard = Color(0xFF131C31)
val SlateCardBorder = Color(0xFF23304A)
val TealAccent = Color(0xFF14B8A6)
val TealBright = Color(0xFF2DD4BF)
val SkyAccent = Color(0xFF38BDF8)
val AmberAccent = Color(0xFFFBBF24)
val TextPrimary = Color(0xFFF8FAFC)
val TextSecondary = Color(0xFF94A3B8)

private val SmartWakeColorScheme = darkColorScheme(
    primary = TealAccent,
    onPrimary = Color(0xFF042F2E),
    secondary = SkyAccent,
    tertiary = AmberAccent,
    background = SlateBg,
    onBackground = TextPrimary,
    surface = SlateCard,
    onSurface = TextPrimary,
    surfaceVariant = Color(0xFF1E293B),
    onSurfaceVariant = TextSecondary,
    outline = SlateCardBorder
)

@Composable
fun SmartWakeTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = SmartWakeColorScheme,
        content = content
    )
}
