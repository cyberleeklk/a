package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.onboardingDataStore by preferencesDataStore(name = "death_anime_onboarding")

data class OnboardingPreferences(
    val completedOrSkipped: Boolean = false,
    val pendingCloudSync: Boolean = false,
    val favoriteAnimeIds: Set<Int> = emptySet(),
    val favoriteGenres: Set<String> = emptySet(),
    val preferredLanguages: Set<String> = setOf("Japanese", "English"),
    val subtitleLanguageCode: String = "en",
    val subtitlesEnabled: Boolean = true,
    val useSinhalaFont: Boolean = false,
)

class OnboardingPreferencesStore(private val context: Context) {

    private object Keys {
        val COMPLETED = booleanPreferencesKey("onboarding_completed")
        val PENDING_SYNC = booleanPreferencesKey("onboarding_pending_sync")
        val ANIME_IDS = stringSetPreferencesKey("onboarding_anime_ids")
        val GENRES = stringSetPreferencesKey("onboarding_genres")
        val LANGUAGES = stringSetPreferencesKey("onboarding_languages")
        val SUBTITLE_LANG = stringPreferencesKey("onboarding_subtitle_lang")
        val SUBTITLES_ENABLED = booleanPreferencesKey("onboarding_subtitles_enabled")
        val SINHALA_FONT = booleanPreferencesKey("onboarding_sinhala_font")
    }

    val preferencesFlow: Flow<OnboardingPreferences> = context.onboardingDataStore.data.map { prefs ->
        OnboardingPreferences(
            completedOrSkipped = prefs[Keys.COMPLETED] ?: false,
            pendingCloudSync = prefs[Keys.PENDING_SYNC] ?: false,
            favoriteAnimeIds = prefs[Keys.ANIME_IDS].orEmpty().mapNotNull { it.toIntOrNull() }.toSet(),
            favoriteGenres = prefs[Keys.GENRES].orEmpty(),
            preferredLanguages = prefs[Keys.LANGUAGES] ?: setOf("Japanese", "English"),
            subtitleLanguageCode = prefs[Keys.SUBTITLE_LANG] ?: "en",
            subtitlesEnabled = prefs[Keys.SUBTITLES_ENABLED] ?: true,
            useSinhalaFont = prefs[Keys.SINHALA_FONT] ?: false,
        )
    }

    suspend fun saveSelections(
        favoriteAnimeIds: Set<Int>,
        favoriteGenres: Set<String>,
        preferredLanguages: Set<String>,
        subtitleLanguageCode: String,
        subtitlesEnabled: Boolean,
        useSinhalaFont: Boolean,
    ) {
        context.onboardingDataStore.edit { prefs ->
            prefs[Keys.COMPLETED] = true
            prefs[Keys.PENDING_SYNC] = favoriteAnimeIds.isNotEmpty() || favoriteGenres.isNotEmpty() || preferredLanguages.isNotEmpty()
            prefs[Keys.ANIME_IDS] = favoriteAnimeIds.map { it.toString() }.toSet()
            prefs[Keys.GENRES] = favoriteGenres
            prefs[Keys.LANGUAGES] = preferredLanguages
            prefs[Keys.SUBTITLE_LANG] = subtitleLanguageCode
            prefs[Keys.SUBTITLES_ENABLED] = subtitlesEnabled
            prefs[Keys.SINHALA_FONT] = useSinhalaFont
        }
    }

    suspend fun markCompleted() {
        context.onboardingDataStore.edit { prefs ->
            prefs[Keys.COMPLETED] = true
        }
    }

    suspend fun markCloudSynced() {
        context.onboardingDataStore.edit { prefs ->
            prefs[Keys.PENDING_SYNC] = false
        }
    }
}
