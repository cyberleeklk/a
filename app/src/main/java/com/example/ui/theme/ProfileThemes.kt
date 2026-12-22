package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

data class ProfileThemeSpec(
    val id: String,
    val displayName: String,
    val description: String,
    val primaryAccent: Color,
    val secondaryAccent: Color,
    val backdropTop: Color,
    val backdropBottom: Color,
    val cardTint: Color,
    val borderTint: Color,
    val isPremiumCosmetic: Boolean = false,
) {
    val backgroundBrush: Brush
        get() = Brush.verticalGradient(listOf(backdropTop, backdropBottom))

    val accentBrush: Brush
        get() = Brush.linearGradient(listOf(primaryAccent, secondaryAccent))
}

object ProfileThemes {
    const val MIDNIGHT = "midnight"
    const val OBSIDIAN = "obsidian"
    const val AURORA = "aurora"
    const val SAKURA = "sakura"
    const val CYBERPUNK = "cyberpunk"
    const val CRIMSON = "crimson"
    const val OCEAN = "ocean"
    const val MINIMAL_GLASS = "minimal_glass"
    const val ANIME_CINEMA = "anime_cinema"
    const val CUSTOM = "custom"

    val all: List<ProfileThemeSpec> = listOf(
        ProfileThemeSpec(
            id = MIDNIGHT,
            displayName = "Midnight",
            description = "Deep indigo obsidian with warm ember glow",
            primaryAccent = Color(0xFFFF6B2B),
            secondaryAccent = Color(0xFF6366F1),
            backdropTop = Color(0xFF101324),
            backdropBottom = Color(0xFF060609),
            cardTint = Color(0xCC111320),
            borderTint = Color(0x3D818CF8),
        ),
        ProfileThemeSpec(
            id = OBSIDIAN,
            displayName = "Obsidian",
            description = "Signature Death Anime charcoal & ember",
            primaryAccent = Color(0xFFFF6B2B),
            secondaryAccent = Color(0xFFFFA057),
            backdropTop = Color(0xFF141112),
            backdropBottom = Color(0xFF050507),
            cardTint = Color(0xCC111116),
            borderTint = Color(0x38FF6B2B),
        ),
        ProfileThemeSpec(
            id = AURORA,
            displayName = "Aurora",
            description = "Emerald and teal northern-lights glass",
            primaryAccent = Color(0xFF2DD4BF),
            secondaryAccent = Color(0xFF34D399),
            backdropTop = Color(0xFF081F1D),
            backdropBottom = Color(0xFF050809),
            cardTint = Color(0xCC0D1B1A),
            borderTint = Color(0x402DD4BF),
            isPremiumCosmetic = true,
        ),
        ProfileThemeSpec(
            id = SAKURA,
            displayName = "Sakura",
            description = "Soft twilight rose and petal glass",
            primaryAccent = Color(0xFFF472B6),
            secondaryAccent = Color(0xFFFB7185),
            backdropTop = Color(0xFF22111B),
            backdropBottom = Color(0xFF070508),
            cardTint = Color(0xCC1B1018),
            borderTint = Color(0x40F472B6),
            isPremiumCosmetic = true,
        ),
        ProfileThemeSpec(
            id = CYBERPUNK,
            displayName = "Cyberpunk",
            description = "High-contrast neon cyan and violet",
            primaryAccent = Color(0xFF22D3EE),
            secondaryAccent = Color(0xFFA855F7),
            backdropTop = Color(0xFF130E26),
            backdropBottom = Color(0xFF050508),
            cardTint = Color(0xCC110F22),
            borderTint = Color(0x4522D3EE),
            isPremiumCosmetic = true,
        ),
        ProfileThemeSpec(
            id = CRIMSON,
            displayName = "Crimson",
            description = "Dark cinema scarlet and graphite",
            primaryAccent = Color(0xFFEF4444),
            secondaryAccent = Color(0xFFF97316),
            backdropTop = Color(0xFF210D0F),
            backdropBottom = Color(0xFF060506),
            cardTint = Color(0xCC1A0E10),
            borderTint = Color(0x40EF4444),
        ),
        ProfileThemeSpec(
            id = OCEAN,
            displayName = "Ocean",
            description = "Deep abyssal blue with crisp sapphire highlights",
            primaryAccent = Color(0xFF38BDF8),
            secondaryAccent = Color(0xFF3B82F6),
            backdropTop = Color(0xFF091829),
            backdropBottom = Color(0xFF04070B),
            cardTint = Color(0xCC0D1724),
            borderTint = Color(0x4038BDF8),
        ),
        ProfileThemeSpec(
            id = MINIMAL_GLASS,
            displayName = "Minimal Glass",
            description = "Refined monochrome silver and frost",
            primaryAccent = Color(0xFFE5E7EB),
            secondaryAccent = Color(0xFF9CA3AF),
            backdropTop = Color(0xFF18181C),
            backdropBottom = Color(0xFF08080A),
            cardTint = Color(0xB818181D),
            borderTint = Color(0x45FFFFFF),
        ),
        ProfileThemeSpec(
            id = ANIME_CINEMA,
            displayName = "Anime Cinema",
            description = "Warm amber theater vignette & gold sheen",
            primaryAccent = Color(0xFFFFB547),
            secondaryAccent = Color(0xFFFF6B2B),
            backdropTop = Color(0xFF1F160A),
            backdropBottom = Color(0xFF060506),
            cardTint = Color(0xCC19130D),
            borderTint = Color(0x42FFB547),
        ),
        ProfileThemeSpec(
            id = CUSTOM,
            displayName = "Custom",
            description = "Your personal accent tint over obsidian glass",
            primaryAccent = EmberOrange,
            secondaryAccent = EmberOrangeBright,
            backdropTop = Color(0xFF121218),
            backdropBottom = Color(0xFF050507),
            cardTint = Color(0xCC111116),
            borderTint = GlassBorderLight,
        ),
    )

    fun resolve(themeId: String, customAccentHex: String? = null): ProfileThemeSpec {
        val base = all.firstOrNull { it.id == themeId } ?: all.first { it.id == OBSIDIAN }
        if (themeId == CUSTOM && !customAccentHex.isNullOrBlank()) {
            val parsed = parseHexColorOrNull(customAccentHex)
            if (parsed != null) {
                return base.copy(
                    primaryAccent = parsed,
                    secondaryAccent = parsed.copy(alpha = 0.78f),
                    borderTint = parsed.copy(alpha = 0.42f),
                )
            }
        }
        return base
    }

    fun parseHexColorOrNull(hex: String): Color? = runCatching {
        val cleaned = hex.trim().removePrefix("#")
        val value = when (cleaned.length) {
            6 -> cleaned.toLong(16) or 0xFF000000L
            8 -> cleaned.toLong(16)
            else -> return null
        }
        Color(value)
    }.getOrNull()
}
