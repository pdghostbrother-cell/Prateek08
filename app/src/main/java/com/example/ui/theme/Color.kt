package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import com.example.model.VisualThemeId

data class ChronoPalette(
    val bg: Color,
    val surface: Color,
    val surface2: Color,
    val text: Color,
    val textMuted: Color,
    val accent: Color,
    val accent2: Color,
    val border: Color,
    val danger: Color,
    val success: Color,
    val stageBg: Color,
    val isDark: Boolean
)

val ParchmentPalette = ChronoPalette(
    bg = Color(0xFFF5F0E6),
    surface = Color(0xFFFBF8F2),
    surface2 = Color(0xFFEDE6D8),
    text = Color(0xFF2C363F),
    textMuted = Color(0xFF5E6A73),
    accent = Color(0xFF3D7A6E),
    accent2 = Color(0xFFC47C38),
    border = Color(0xFFD5CBB8),
    danger = Color(0xFFB84A4A),
    success = Color(0xFF3C8256),
    stageBg = Color(0xFFEFE8DA),
    isDark = false
)

val NordicPalette = ChronoPalette(
    bg = Color(0xFFEEF3F7),
    surface = Color(0xFFFFFFFF),
    surface2 = Color(0xFFDFEAF2),
    text = Color(0xFF1C2B38),
    textMuted = Color(0xFF54697A),
    accent = Color(0xFF2563EB),
    accent2 = Color(0xFF0EA5A4),
    border = Color(0xFFC6D5E3),
    danger = Color(0xFFDC2626),
    success = Color(0xFF16A34A),
    stageBg = Color(0xFFE5EEF5),
    isDark = false
)

val TerracottaPalette = ChronoPalette(
    bg = Color(0xFFF7ECE4),
    surface = Color(0xFFFFF9F5),
    surface2 = Color(0xFFEED9CC),
    text = Color(0xFF38251E),
    textMuted = Color(0xFF72554A),
    accent = Color(0xFFB85335),
    accent2 = Color(0xFF3D7B74),
    border = Color(0xFFD9BFB0),
    danger = Color(0xFFA83232),
    success = Color(0xFF3E7A4D),
    stageBg = Color(0xFFF1E1D6),
    isDark = false
)

val MidnightPalette = ChronoPalette(
    bg = Color(0xFF0E141F),
    surface = Color(0xFF161F2F),
    surface2 = Color(0xFF212E45),
    text = Color(0xFFE6EEF8),
    textMuted = Color(0xFF93A6C2),
    accent = Color(0xFF38BDF8),
    accent2 = Color(0xFFF59E0B),
    border = Color(0xFF2E3E5C),
    danger = Color(0xFFF87171),
    success = Color(0xFF34D399),
    stageBg = Color(0xFF0B1019),
    isDark = true
)

fun paletteForTheme(themeId: VisualThemeId): ChronoPalette = when (themeId) {
    VisualThemeId.PARCHMENT -> ParchmentPalette
    VisualThemeId.NORDIC -> NordicPalette
    VisualThemeId.TERRACOTTA -> TerracottaPalette
    VisualThemeId.MIDNIGHT -> MidnightPalette
}
