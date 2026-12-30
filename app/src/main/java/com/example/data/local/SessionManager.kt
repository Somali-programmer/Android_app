package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.remote.SupabaseConfig
import com.example.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.sessionDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "taskflow_session"
)

class SessionManager(private val context: Context) {

    private object Keys {
        val ACTIVE_USER_ID = stringPreferencesKey("active_user_id")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val SUPABASE_URL = stringPreferencesKey("supabase_url")
        val SUPABASE_ANON_KEY = stringPreferencesKey("supabase_anon_key")
        val SUPABASE_ENABLED = booleanPreferencesKey("supabase_enabled")
        val SUPABASE_LAST_SYNC = longPreferencesKey("supabase_last_sync")
        val SUPABASE_ACCESS_TOKEN = stringPreferencesKey("supabase_access_token")
        val SUPABASE_USER_ID = stringPreferencesKey("supabase_user_id")
    }

    val activeUserId: Flow<String?> = context.sessionDataStore.data.map { prefs ->
        prefs[Keys.ACTIVE_USER_ID]?.takeIf { it.isNotBlank() }
    }

    val themeMode: Flow<ThemeMode> = context.sessionDataStore.data.map { prefs ->
        ThemeMode.fromStorageKey(prefs[Keys.THEME_MODE])
    }

    val supabaseConfig: Flow<SupabaseConfig> = context.sessionDataStore.data.map { prefs ->
        SupabaseConfig(
            projectUrl = prefs[Keys.SUPABASE_URL] ?: "",
            anonKey = prefs[Keys.SUPABASE_ANON_KEY] ?: "",
            isEnabled = prefs[Keys.SUPABASE_ENABLED] ?: false,
            lastSyncMillis = prefs[Keys.SUPABASE_LAST_SYNC]
        )
    }

    val supabaseAccessToken: Flow<String?> = context.sessionDataStore.data.map { prefs ->
        prefs[Keys.SUPABASE_ACCESS_TOKEN]?.takeIf { it.isNotBlank() }
    }

    val supabaseUserId: Flow<String?> = context.sessionDataStore.data.map { prefs ->
        prefs[Keys.SUPABASE_USER_ID]?.takeIf { it.isNotBlank() }
    }

    suspend fun setActiveUserId(userId: String) {
        context.sessionDataStore.edit { prefs ->
            prefs[Keys.ACTIVE_USER_ID] = userId
        }
    }

    suspend fun clearSession() {
        context.sessionDataStore.edit { prefs ->
            prefs.remove(Keys.ACTIVE_USER_ID)
            prefs.remove(Keys.SUPABASE_ACCESS_TOKEN)
            prefs.remove(Keys.SUPABASE_USER_ID)
        }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.sessionDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.storageKey
        }
    }

    suspend fun saveSupabaseConfig(projectUrl: String, anonKey: String, enabled: Boolean) {
        context.sessionDataStore.edit { prefs ->
            prefs[Keys.SUPABASE_URL] = projectUrl.trim().trimEnd('/')
            prefs[Keys.SUPABASE_ANON_KEY] = anonKey.trim()
            prefs[Keys.SUPABASE_ENABLED] = enabled
        }
    }

    suspend fun updateSupabaseLastSync(timestampMillis: Long) {
        context.sessionDataStore.edit { prefs ->
            prefs[Keys.SUPABASE_LAST_SYNC] = timestampMillis
        }
    }

    suspend fun saveSupabaseSession(accessToken: String, remoteUserId: String) {
        context.sessionDataStore.edit { prefs ->
            prefs[Keys.SUPABASE_ACCESS_TOKEN] = accessToken
            prefs[Keys.SUPABASE_USER_ID] = remoteUserId
        }
    }
}
