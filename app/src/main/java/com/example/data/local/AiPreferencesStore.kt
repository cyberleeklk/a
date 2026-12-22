package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ai.AiSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.aiPrefsDataStore: DataStore<Preferences> by preferencesDataStore(name = "death_anime_ai_prefs")

class AiPreferencesStore(private val context: Context) {

    val settingsFlow: Flow<AiSettings> = context.aiPrefsDataStore.data.map { prefs ->
        AiSettings(
            assistantEnabled = prefs[KEY_ENABLED] ?: true,
            preferredLanguage = prefs[KEY_LANG] ?: "auto",
            voiceAutoSpeak = prefs[KEY_VOICE_AUTO] ?: false,
            personalizationEnabled = prefs[KEY_PERSONALIZATION] ?: true,
            hideSpoilersByDefault = prefs[KEY_HIDE_SPOILERS] ?: true,
        )
    }

    val dislikedAnimeIdsFlow: Flow<Set<Int>> = context.aiPrefsDataStore.data.map { prefs ->
        prefs[KEY_DISLIKED_IDS]?.mapNotNull { it.toIntOrNull() }?.toSet().orEmpty()
    }

    val hiddenAnimeIdsFlow: Flow<Set<Int>> = context.aiPrefsDataStore.data.map { prefs ->
        prefs[KEY_HIDDEN_IDS]?.mapNotNull { it.toIntOrNull() }?.toSet().orEmpty()
    }

    suspend fun saveSettings(settings: AiSettings) {
        context.aiPrefsDataStore.edit { prefs ->
            prefs[KEY_ENABLED] = settings.assistantEnabled
            prefs[KEY_LANG] = settings.preferredLanguage
            prefs[KEY_VOICE_AUTO] = settings.voiceAutoSpeak
            prefs[KEY_PERSONALIZATION] = settings.personalizationEnabled
            prefs[KEY_HIDE_SPOILERS] = settings.hideSpoilersByDefault
        }
    }

    suspend fun markDisliked(animeId: Int) {
        context.aiPrefsDataStore.edit { prefs ->
            val cur = prefs[KEY_DISLIKED_IDS].orEmpty()
            prefs[KEY_DISLIKED_IDS] = cur + animeId.toString()
        }
    }

    suspend fun markHidden(animeId: Int) {
        context.aiPrefsDataStore.edit { prefs ->
            val cur = prefs[KEY_HIDDEN_IDS].orEmpty()
            prefs[KEY_HIDDEN_IDS] = cur + animeId.toString()
        }
    }

    suspend fun clearRecommendationSignals() {
        context.aiPrefsDataStore.edit { prefs ->
            prefs.remove(KEY_DISLIKED_IDS)
            prefs.remove(KEY_HIDDEN_IDS)
        }
    }

    private companion object {
        val KEY_ENABLED = booleanPreferencesKey("ai_enabled")
        val KEY_LANG = stringPreferencesKey("ai_lang")
        val KEY_VOICE_AUTO = booleanPreferencesKey("ai_voice_auto")
        val KEY_PERSONALIZATION = booleanPreferencesKey("ai_personalization")
        val KEY_HIDE_SPOILERS = booleanPreferencesKey("ai_hide_spoilers")
        val KEY_DISLIKED_IDS = stringSetPreferencesKey("ai_disliked_ids")
        val KEY_HIDDEN_IDS = stringSetPreferencesKey("ai_hidden_ids")
    }
}
