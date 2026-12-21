package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AppLanguage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.util.UUID

private val Context.majedifyDataStore by preferencesDataStore(name = "majedify_preferences")

class PreferencesStore(private val context: Context) {
  private val keyLanguage = stringPreferencesKey("app_language")
  private val keyDeviceId = stringPreferencesKey("viewer_device_key")
  private val keyCachedFavourites = stringSetPreferencesKey("cached_favourite_ids")

  val languageFlow: Flow<AppLanguage> =
    context.majedifyDataStore.data.map { prefs ->
      val code = prefs[keyLanguage] ?: AppLanguage.EN.code
      AppLanguage.entries.firstOrNull { it.code == code } ?: AppLanguage.EN
    }

  val cachedFavouritesFlow: Flow<Set<String>> =
    context.majedifyDataStore.data.map { prefs ->
      prefs[keyCachedFavourites] ?: emptySet()
    }

  suspend fun setLanguage(language: AppLanguage) {
    context.majedifyDataStore.edit { prefs ->
      prefs[keyLanguage] = language.code
    }
  }

  suspend fun getOrCreateDeviceKey(): String {
    val existing = context.majedifyDataStore.data.first()[keyDeviceId]
    if (!existing.isNullOrBlank()) return existing
    val generated = UUID.randomUUID().toString()
    context.majedifyDataStore.edit { prefs ->
      prefs[keyDeviceId] = generated
    }
    return generated
  }

  suspend fun saveCachedFavourites(ids: Set<String>) {
    context.majedifyDataStore.edit { prefs ->
      prefs[keyCachedFavourites] = ids
    }
  }
}
