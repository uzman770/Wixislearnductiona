package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.BuildConfig
import com.example.domain.StrictModeConfig
import java.security.MessageDigest
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.vaultDataStore: DataStore<Preferences> by
  preferencesDataStore(name = "lexiquick_prefs")

class VaultPreferences(private val context: Context) {

  private object Keys {
    val SECRET_CODE_HASH = stringPreferencesKey("secret_code_hash")
    val IS_BLOCKER_ENABLED = booleanPreferencesKey("is_blocker_enabled")
    val ADULT_BLOCK_ENABLED = booleanPreferencesKey("adult_block_enabled")
    val GROQ_API_KEY = stringPreferencesKey("groq_api_key")
    val STRICT_MODE_ENABLED = booleanPreferencesKey("strict_mode_enabled")
    val STRICT_START_MILLIS = longPreferencesKey("strict_start_millis")
    val STRICT_END_MILLIS = longPreferencesKey("strict_end_millis")
  }

  val isBlockerEnabled: Flow<Boolean> =
    context.vaultDataStore.data.map { prefs -> prefs[Keys.IS_BLOCKER_ENABLED] ?: true }

  val isAdultBlockEnabled: Flow<Boolean> =
    context.vaultDataStore.data.map { prefs -> prefs[Keys.ADULT_BLOCK_ENABLED] ?: false }

  val groqApiKey: Flow<String> =
    context.vaultDataStore.data.map { prefs ->
      val saved = prefs[Keys.GROQ_API_KEY]?.trim().orEmpty()
      if (saved.isNotEmpty()) {
        saved
      } else {
        val buildKey = BuildConfig.GROQ_API_KEY.trim()
        if (buildKey.isNotEmpty() && buildKey != "MY_GROQ_API_KEY") buildKey else ""
      }
    }

  suspend fun getEffectiveApiKey(): String = groqApiKey.first()

  suspend fun saveGroqApiKey(key: String) {
    val trimmed = key.trim()
    context.vaultDataStore.edit { prefs -> prefs[Keys.GROQ_API_KEY] = trimmed }
  }

  suspend fun matchesSecretCode(rawInput: String): Boolean {
    val normalized = rawInput.trim()
    if (normalized.isEmpty()) return false
    val prefs = context.vaultDataStore.data.first()
    val storedHash = prefs[Keys.SECRET_CODE_HASH] ?: DEFAULT_CODE_HASH
    return sha256(normalized) == storedHash
  }

  suspend fun updateSecretCode(newCode: String) {
    val trimmed = newCode.trim()
    require(trimmed.length >= 4) { "Secret code must be at least 4 characters" }
    context.vaultDataStore.edit { prefs -> prefs[Keys.SECRET_CODE_HASH] = sha256(trimmed) }
  }

  val strictModeConfig: Flow<StrictModeConfig> =
    context.vaultDataStore.data.map { prefs ->
      StrictModeConfig(
        isEnabled = prefs[Keys.STRICT_MODE_ENABLED] ?: false,
        startTimeMillis = prefs[Keys.STRICT_START_MILLIS] ?: 0L,
        endTimeMillis = prefs[Keys.STRICT_END_MILLIS] ?: 0L,
      )
    }

  suspend fun getStrictModeConfig(): StrictModeConfig = strictModeConfig.first()

  suspend fun saveStrictModeConfig(config: StrictModeConfig) {
    context.vaultDataStore.edit { prefs ->
      prefs[Keys.STRICT_MODE_ENABLED] = config.isEnabled
      prefs[Keys.STRICT_START_MILLIS] = config.startTimeMillis
      prefs[Keys.STRICT_END_MILLIS] = config.endTimeMillis
    }
  }

  suspend fun setBlockerEnabled(enabled: Boolean) {
    context.vaultDataStore.edit { prefs -> prefs[Keys.IS_BLOCKER_ENABLED] = enabled }
  }

  suspend fun setAdultBlockEnabled(enabled: Boolean) {
    context.vaultDataStore.edit { prefs -> prefs[Keys.ADULT_BLOCK_ENABLED] = enabled }
  }

  companion object {
    const val DEFAULT_SECRET_CODE = "##2580"
    private val DEFAULT_CODE_HASH = sha256(DEFAULT_SECRET_CODE)

    fun sha256(value: String): String {
      val digest = MessageDigest.getInstance("SHA-256").digest(value.toByteArray(Charsets.UTF_8))
      return digest.joinToString("") { "%02x".format(it) }
    }
  }
}
