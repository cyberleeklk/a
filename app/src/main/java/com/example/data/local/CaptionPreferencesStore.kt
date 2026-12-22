package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.captionDataStore by preferencesDataStore(name = "death_anime_captions")

enum class CaptionFontChoice(val key: String, val label: String) {
    SINHALA_NOTO("sinhala_noto", "Noto Sans Sinhala"),
    PLUS_JAKARTA("plus_jakarta", "Plus Jakarta Sans"),
    OUTFIT("outfit", "Outfit Display"),
    JETBRAINS_MONO("mono", "JetBrains Mono"),
}

enum class CaptionPosition(val key: String, val label: String) {
    BOTTOM("bottom", "Bottom"),
    LOWER_CENTER("lower_center", "Slightly Raised"),
    TOP("top", "Top"),
}

data class CaptionStyleSettings(
    val primaryLanguageCode: String = "si",
    val secondaryLanguageCode: String = "en",
    val dualSubtitlesEnabled: Boolean = true,
    val fontChoice: String = CaptionFontChoice.SINHALA_NOTO.key,
    val fontSizeSp: Float = 18f,
    val secondaryFontSizeSp: Float = 14f,
    val boldText: Boolean = true,
    val textColorHex: String = "#FFFFFF",
    val secondaryTextColorHex: String = "#FFD27D",
    val backgroundColorHex: String = "#000000",
    val backgroundOpacity: Float = 0.62f,
    val outlineEnabled: Boolean = true,
    val shadowEnabled: Boolean = true,
    val position: String = CaptionPosition.BOTTOM.key,
    val verticalMarginDp: Float = 24f,
    val lineSpacingMultiplier: Float = 1.25f,
    val dualSpacingDp: Float = 4f,
    val delayOffsetMs: Int = 0,
) {
    companion object {
        val supportedLanguages: List<Pair<String, String>> = listOf(
            "si" to "Sinhala (සිංහල)",
            "en" to "English",
            "ja" to "Japanese (日本語)",
            "ta" to "Tamil (தமிழ்)",
            "hi" to "Hindi (हिन्दी)",
        )
    }
}

class CaptionPreferencesStore(private val context: Context) {
    private object Keys {
        val PRIMARY_LANG = stringPreferencesKey("primary_lang")
        val SECONDARY_LANG = stringPreferencesKey("secondary_lang")
        val DUAL_ENABLED = booleanPreferencesKey("dual_enabled")
        val FONT_CHOICE = stringPreferencesKey("font_choice")
        val FONT_SIZE = floatPreferencesKey("font_size_sp")
        val SECONDARY_FONT_SIZE = floatPreferencesKey("secondary_font_size_sp")
        val BOLD_TEXT = booleanPreferencesKey("bold_text")
        val TEXT_COLOR = stringPreferencesKey("text_color_hex")
        val SECONDARY_TEXT_COLOR = stringPreferencesKey("secondary_text_color_hex")
        val BG_COLOR = stringPreferencesKey("bg_color_hex")
        val BG_OPACITY = floatPreferencesKey("bg_opacity")
        val OUTLINE_ENABLED = booleanPreferencesKey("outline_enabled")
        val SHADOW_ENABLED = booleanPreferencesKey("shadow_enabled")
        val POSITION = stringPreferencesKey("position")
        val VERTICAL_MARGIN = floatPreferencesKey("vertical_margin_dp")
        val LINE_SPACING = floatPreferencesKey("line_spacing")
        val DUAL_SPACING = floatPreferencesKey("dual_spacing_dp")
        val DELAY_OFFSET_MS = intPreferencesKey("delay_offset_ms")
    }

    val settingsFlow: Flow<CaptionStyleSettings> = context.captionDataStore.data.map { prefs ->
        CaptionStyleSettings(
            primaryLanguageCode = prefs[Keys.PRIMARY_LANG] ?: "si",
            secondaryLanguageCode = prefs[Keys.SECONDARY_LANG] ?: "en",
            dualSubtitlesEnabled = prefs[Keys.DUAL_ENABLED] ?: true,
            fontChoice = prefs[Keys.FONT_CHOICE] ?: CaptionFontChoice.SINHALA_NOTO.key,
            fontSizeSp = prefs[Keys.FONT_SIZE] ?: 18f,
            secondaryFontSizeSp = prefs[Keys.SECONDARY_FONT_SIZE] ?: 14f,
            boldText = prefs[Keys.BOLD_TEXT] ?: true,
            textColorHex = prefs[Keys.TEXT_COLOR] ?: "#FFFFFF",
            secondaryTextColorHex = prefs[Keys.SECONDARY_TEXT_COLOR] ?: "#FFD27D",
            backgroundColorHex = prefs[Keys.BG_COLOR] ?: "#000000",
            backgroundOpacity = prefs[Keys.BG_OPACITY] ?: 0.62f,
            outlineEnabled = prefs[Keys.OUTLINE_ENABLED] ?: true,
            shadowEnabled = prefs[Keys.SHADOW_ENABLED] ?: true,
            position = prefs[Keys.POSITION] ?: CaptionPosition.BOTTOM.key,
            verticalMarginDp = prefs[Keys.VERTICAL_MARGIN] ?: 24f,
            lineSpacingMultiplier = prefs[Keys.LINE_SPACING] ?: 1.25f,
            dualSpacingDp = prefs[Keys.DUAL_SPACING] ?: 4f,
            delayOffsetMs = prefs[Keys.DELAY_OFFSET_MS] ?: 0,
        )
    }

    suspend fun save(settings: CaptionStyleSettings) {
        context.captionDataStore.edit { prefs ->
            prefs[Keys.PRIMARY_LANG] = settings.primaryLanguageCode
            prefs[Keys.SECONDARY_LANG] = settings.secondaryLanguageCode
            prefs[Keys.DUAL_ENABLED] = settings.dualSubtitlesEnabled
            prefs[Keys.FONT_CHOICE] = settings.fontChoice
            prefs[Keys.FONT_SIZE] = settings.fontSizeSp.coerceIn(12f, 34f)
            prefs[Keys.SECONDARY_FONT_SIZE] = settings.secondaryFontSizeSp.coerceIn(10f, 26f)
            prefs[Keys.BOLD_TEXT] = settings.boldText
            prefs[Keys.TEXT_COLOR] = settings.textColorHex
            prefs[Keys.SECONDARY_TEXT_COLOR] = settings.secondaryTextColorHex
            prefs[Keys.BG_COLOR] = settings.backgroundColorHex
            prefs[Keys.BG_OPACITY] = settings.backgroundOpacity.coerceIn(0f, 1f)
            prefs[Keys.OUTLINE_ENABLED] = settings.outlineEnabled
            prefs[Keys.SHADOW_ENABLED] = settings.shadowEnabled
            prefs[Keys.POSITION] = settings.position
            prefs[Keys.VERTICAL_MARGIN] = settings.verticalMarginDp.coerceIn(8f, 96f)
            prefs[Keys.LINE_SPACING] = settings.lineSpacingMultiplier.coerceIn(1.0f, 1.8f)
            prefs[Keys.DUAL_SPACING] = settings.dualSpacingDp.coerceIn(0f, 16f)
            prefs[Keys.DELAY_OFFSET_MS] = settings.delayOffsetMs.coerceIn(-10_000, 10_000)
        }
    }

    suspend fun resetToDefaults() {
        save(CaptionStyleSettings())
    }
}
