package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AppLanguage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.creatorKhojDataStore by preferencesDataStore(name = "creatorkhoj_prefs")

data class LocalAppPrefs(
    val darkMode: Boolean = false,
    val language: AppLanguage = AppLanguage.EN
)

class LocalPreferencesStore(private val context: Context) {
    private val appContext = context.applicationContext

    private object Keys {
        val DARK_MODE = booleanPreferencesKey("dark_mode")
        val LANGUAGE = stringPreferencesKey("language_code")
    }

    val prefsFlow: Flow<LocalAppPrefs> = appContext.creatorKhojDataStore.data.map { prefs ->
        LocalAppPrefs(
            darkMode = prefs[Keys.DARK_MODE] ?: false,
            language = AppLanguage.fromCode(prefs[Keys.LANGUAGE])
        )
    }

    suspend fun setDarkMode(enabled: Boolean) {
        appContext.creatorKhojDataStore.edit { prefs ->
            prefs[Keys.DARK_MODE] = enabled
        }
    }

    suspend fun setLanguage(language: AppLanguage) {
        appContext.creatorKhojDataStore.edit { prefs ->
            prefs[Keys.LANGUAGE] = language.code
        }
    }
}
