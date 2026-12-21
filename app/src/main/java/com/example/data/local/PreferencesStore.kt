package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AppLanguage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.majedifyDataStore by preferencesDataStore(name = "majedify_preferences")

class PreferencesStore(private val context: Context) {
  private val keyLanguage = stringPreferencesKey("app_language")

  val languageFlow: Flow<AppLanguage> =
    context.majedifyDataStore.data.map { prefs ->
      val code = prefs[keyLanguage] ?: AppLanguage.EN.code
      AppLanguage.entries.firstOrNull { it.code == code } ?: AppLanguage.EN
    }

  suspend fun setLanguage(language: AppLanguage) {
    context.majedifyDataStore.edit { prefs ->
      prefs[keyLanguage] = language.code
    }
  }
}
