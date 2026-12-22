package com.shortsforge.app.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.shortsforge.app.model.AppSettings
import com.shortsforge.app.model.YouTubeHandle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "shorts_forge_prefs")

class AppPreferences(private val context: Context) {

    private val gson = Gson()

    private object Keys {
        val GEMINI_API_KEY = stringPreferencesKey("gemini_api_key")
        val PRIVACY_STATUS = stringPreferencesKey("privacy_status")
        val DEFAULT_CLIP_COUNT = intPreferencesKey("default_clip_count")
        val DEFAULT_CLIP_SECONDS = intPreferencesKey("default_clip_seconds")
        val NICHE_HINT = stringPreferencesKey("niche_hint")
        val CATEGORY_ID = stringPreferencesKey("category_id")
        val HANDLES_JSON = stringPreferencesKey("handles_json")
        val SELECTED_TEXT_STYLE = stringPreferencesKey("selected_text_style")
        val SELECTED_SHORT_STYLE = stringPreferencesKey("selected_short_style")
        val IS_PRO_UNLOCKED = booleanPreferencesKey("is_pro_unlocked")
        val AUTO_SYNC_CAPTIONS = booleanPreferencesKey("auto_sync_captions")
    }

    val settingsFlow: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        AppSettings(
            geminiApiKey = prefs[Keys.GEMINI_API_KEY].orEmpty(),
            privacyStatus = prefs[Keys.PRIVACY_STATUS] ?: "private",
            defaultClipCount = prefs[Keys.DEFAULT_CLIP_COUNT] ?: 5,
            defaultClipSeconds = prefs[Keys.DEFAULT_CLIP_SECONDS] ?: 45,
            nicheHint = prefs[Keys.NICHE_HINT] ?: "General / Entertainment",
            categoryId = prefs[Keys.CATEGORY_ID] ?: "22",
            selectedTextStyleId = prefs[Keys.SELECTED_TEXT_STYLE] ?: "txt_clean_pop",
            selectedShortStyleId = prefs[Keys.SELECTED_SHORT_STYLE] ?: "sh_clean_center",
            isProUnlocked = prefs[Keys.IS_PRO_UNLOCKED] ?: false,
            autoSyncCaptions = prefs[Keys.AUTO_SYNC_CAPTIONS] ?: true
        )
    }

    val handlesFlow: Flow<List<YouTubeHandle>> = context.dataStore.data.map { prefs ->
        val raw = prefs[Keys.HANDLES_JSON].orEmpty()
        if (raw.isBlank()) {
            emptyList()
        } else {
            runCatching {
                val type = object : TypeToken<List<YouTubeHandle>>() {}.type
                gson.fromJson<List<YouTubeHandle>>(raw, type) ?: emptyList()
            }.getOrDefault(emptyList())
        }
    }

    suspend fun saveSettings(settings: AppSettings) {
        context.dataStore.edit { prefs ->
            prefs[Keys.GEMINI_API_KEY] = settings.geminiApiKey.trim()
            prefs[Keys.PRIVACY_STATUS] = settings.privacyStatus
            prefs[Keys.DEFAULT_CLIP_COUNT] = settings.defaultClipCount.coerceIn(1, 20)
            prefs[Keys.DEFAULT_CLIP_SECONDS] = settings.defaultClipSeconds.coerceIn(15, 59)
            prefs[Keys.NICHE_HINT] = settings.nicheHint.trim()
            prefs[Keys.CATEGORY_ID] = settings.categoryId.trim().ifBlank { "22" }
            prefs[Keys.SELECTED_TEXT_STYLE] = settings.selectedTextStyleId
            prefs[Keys.SELECTED_SHORT_STYLE] = settings.selectedShortStyleId
            prefs[Keys.IS_PRO_UNLOCKED] = settings.isProUnlocked
            prefs[Keys.AUTO_SYNC_CAPTIONS] = settings.autoSyncCaptions
        }
    }

    suspend fun saveHandles(handles: List<YouTubeHandle>) {
        val json = gson.toJson(handles)
        context.dataStore.edit { prefs ->
            prefs[Keys.HANDLES_JSON] = json
        }
    }
}
