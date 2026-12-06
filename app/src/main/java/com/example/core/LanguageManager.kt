package com.example.core

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

enum class AppLanguage(val code: String, val label: String, val nativeName: String) {
    EN("en", "EN", "English"),
    UZ("uz", "UZ", "O'zbekcha"),
    RU("ru", "RU", "Русский");

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: EN
    }
}

private val Context.studioDataStore: DataStore<Preferences> by preferencesDataStore(name = "magic_ai_studio_prefs")

class LanguageManager(private val context: Context) {
    private val langKey = stringPreferencesKey("preferred_language")

    val languageFlow: Flow<AppLanguage> = context.studioDataStore.data.map { prefs ->
        AppLanguage.fromCode(prefs[langKey])
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.studioDataStore.edit { prefs ->
            prefs[langKey] = language.code
        }
    }
}
