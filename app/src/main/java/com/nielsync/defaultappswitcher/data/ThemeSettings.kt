package com.nielsync.defaultappswitcher.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "settings")

/** User-selectable theme mode; persisted in DataStore. */
enum class ThemeMode { SYSTEM, LIGHT, DARK }

class ThemeSettings(private val context: Context) {

    private val key = stringPreferencesKey("theme_mode")

    val mode: Flow<ThemeMode> = context.dataStore.data.map { prefs ->
        when (prefs[key]) {
            "light" -> ThemeMode.LIGHT
            "dark" -> ThemeMode.DARK
            else -> ThemeMode.SYSTEM
        }
    }

    suspend fun setMode(mode: ThemeMode) {
        context.dataStore.edit { it[key] = mode.name.lowercase() }
    }
}
