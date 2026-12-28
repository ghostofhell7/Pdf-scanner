package com.example.pdfscanner

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

/** Satu tema = satu palet lengkap (latar, kartu, ikon, tombol). */
class AppTheme(
    val name: String,
    val sub: String,
    val dark: Boolean,
    val bg: List<Color>,
    val primary: Color,
    val onPrimary: Color,
    val surface: Color,
    val card: Color,
    val onSurface: Color,
    val muted: Color,
    val ink: Color,
    val hero: List<Color>,
    val fab: List<Color>
) {
    fun scheme(): ColorScheme =
        if (dark) darkColorScheme(
            primary = primary, onPrimary = onPrimary, secondary = muted,
            background = bg[1], onBackground = onSurface,
            surface = surface, onSurface = onSurface,
            surfaceVariant = card, onSurfaceVariant = muted
        ) else lightColorScheme(
            primary = primary, onPrimary = onPrimary, secondary = muted,
            background = bg[1], onBackground = onSurface,
            surface = surface, onSurface = onSurface,
            surfaceVariant = card, onSurfaceVariant = muted
        )

    /** Menyesuaikan warna aksen ikon agar kontras dengan latar tema. */
    fun accent(base: Color): Color =
        if (dark) lerp(base, Color.White, 0.20f) else lerp(base, Color.Black, 0.06f)
}

val THEMES = listOf(
    AppTheme(
        "Dark Blue", "Elegan", true,
        listOf(Color(0xFF0F2A66), Color(0xFF070D20), Color(0xFF04060E)),
        Color(0xFF3B82FF), Color.White, Color(0xFF10182E), Color(0xFF121B36),
        Color(0xFFEAF0FF), Color(0xFF9FB0D6), Color(0xFFE6EEFF),
        listOf(Color(0xFF1B2F6B), Color(0xFF16295E), Color(0xFF2147A8)),
        listOf(Color(0xFF3A8BFF), Color(0xFF0B4BD6))
    ),
    AppTheme(
        "Dark Black", "Modern", true,
        listOf(Color(0xFF1E1E24), Color(0xFF0D0D10), Color(0xFF000000)),
        Color(0xFF6AA2FF), Color(0xFF06122B), Color(0xFF141418), Color(0xFF1A1A20),
        Color(0xFFF1F1F4), Color(0xFFA3A3AE), Color(0xFFF2F2F6),
        listOf(Color(0xFF2A2A33), Color(0xFF1D1D24), Color(0xFF22222B)),
        listOf(Color(0xFF4F8DFF), Color(0xFF2F63E8))
    ),
    AppTheme(
        "Forest Green", "Refresh", true,
        listOf(Color(0xFF11503B), Color(0xFF08241A), Color(0xFF04120C)),
        Color(0xFF34D399), Color(0xFF03271B), Color(0xFF0C2B20), Color(0xFF0F3427),
        Color(0xFFE9FFF4), Color(0xFF9CCDB5), Color(0xFFE4FFF1),
        listOf(Color(0xFF17604A), Color(0xFF11503B), Color(0xFF1C7A5A)),
        listOf(Color(0xFF2DD4A0), Color(0xFF0F9F72))
    ),
    AppTheme(
        "Warm Brown", "Hangat", true,
        listOf(Color(0xFF5A3822), Color(0xFF2D1B10), Color(0xFF160D07)),
        Color(0xFFF4A860), Color(0xFF2B1505), Color(0xFF2B1B12), Color(0xFF3A261A),
        Color(0xFFFFF1DE), Color(0xFFD2B59A), Color(0xFFFFEBD2),
        listOf(Color(0xFF6B4528), Color(0xFF5A3822), Color(0xFF8A5A30)),
        listOf(Color(0xFFF2A65A), Color(0xFFD2742A))
    ),
    AppTheme(
        "Light Clean", "Bersih", false,
        listOf(Color(0xFFDCE8FF), Color(0xFFF3F7FF), Color(0xFFF7F9FF)),
        Color(0xFF1456F0), Color.White, Color.White, Color.White,
        Color(0xFF0B1B3F), Color(0xFF5B6B8A), Color(0xFF14234A),
        listOf(Color(0xFFFAFCFF), Color(0xFFD9E7FF), Color(0xFF6C9BFF)),
        listOf(Color(0xFF3A86FF), Color(0xFF0B3FD6))
    ),
    AppTheme(
        "Graphite Grey", "Netral", true,
        listOf(Color(0xFF40434C), Color(0xFF24262C), Color(0xFF121316)),
        Color(0xFF93ABFF), Color(0xFF0B1230), Color(0xFF1D1F25), Color(0xFF2A2D35),
        Color(0xFFEEF0F5), Color(0xFFAAB0BE), Color(0xFFEDEFF4),
        listOf(Color(0xFF4A4E59), Color(0xFF383B44), Color(0xFF454A58)),
        listOf(Color(0xFF7C9BFF), Color(0xFF4A66E0))
    )
)

val LocalAppTheme = staticCompositionLocalOf { THEMES[0] }
