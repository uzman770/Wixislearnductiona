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
import com.example.domain.RecurringStrictSchedule
import com.example.domain.StrictModeConfig
import com.example.domain.StrictScheduleRepeat
import java.security.MessageDigest
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.vaultDataStore: DataStore<Preferences> by
  preferencesDataStore(name = "lexiquick_prefs")

class VaultPreferences internal constructor(private val dataStore: DataStore<Preferences>) {

  constructor(context: Context) : this(context.vaultDataStore)

  private object Keys {
    val SECRET_CODE_HASH = stringPreferencesKey("secret_code_hash")
    val IS_BLOCKER_ENABLED = booleanPreferencesKey("is_blocker_enabled")
    val ADULT_BLOCK_ENABLED = booleanPreferencesKey("adult_block_enabled")
    val GROQ_API_KEY = stringPreferencesKey("groq_api_key")
    val STRICT_MODE_ENABLED = booleanPreferencesKey("strict_mode_enabled")
    val STRICT_START_MILLIS = longPreferencesKey("strict_start_millis")
    val STRICT_END_MILLIS = longPreferencesKey("strict_end_millis")
    val RECURRING_STRICT_SCHEDULES_JSON = stringPreferencesKey("recurring_strict_schedules_json")
  }

  val isBlockerEnabled: Flow<Boolean> =
    dataStore.data.map { prefs -> prefs[Keys.IS_BLOCKER_ENABLED] ?: true }

  val isAdultBlockEnabled: Flow<Boolean> =
    dataStore.data.map { prefs -> prefs[Keys.ADULT_BLOCK_ENABLED] ?: false }

  val groqApiKey: Flow<String> =
    dataStore.data.map { prefs ->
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
    dataStore.edit { prefs -> prefs[Keys.GROQ_API_KEY] = trimmed }
  }

  suspend fun matchesSecretCode(rawInput: String): Boolean {
    val normalized = rawInput.trim()
    if (normalized.isEmpty()) return false
    val prefs = dataStore.data.first()
    val storedHash = prefs[Keys.SECRET_CODE_HASH] ?: DEFAULT_CODE_HASH
    return sha256(normalized) == storedHash
  }

  suspend fun updateSecretCode(newCode: String) {
    val trimmed = newCode.trim()
    require(trimmed.length >= 4) { "Secret code must be at least 4 characters" }
    dataStore.edit { prefs -> prefs[Keys.SECRET_CODE_HASH] = sha256(trimmed) }
  }

  val strictModeConfig: Flow<StrictModeConfig> =
    dataStore.data.map { prefs ->
      StrictModeConfig(
        isEnabled = prefs[Keys.STRICT_MODE_ENABLED] ?: false,
        startTimeMillis = prefs[Keys.STRICT_START_MILLIS] ?: 0L,
        endTimeMillis = prefs[Keys.STRICT_END_MILLIS] ?: 0L,
      )
    }

  val recurringSchedules: Flow<List<RecurringStrictSchedule>> =
    dataStore.data.map { prefs ->
      decodeRecurringSchedules(prefs[Keys.RECURRING_STRICT_SCHEDULES_JSON])
    }

  suspend fun getStrictModeConfig(): StrictModeConfig = strictModeConfig.first()

  suspend fun getRecurringSchedules(): List<RecurringStrictSchedule> = recurringSchedules.first()

  suspend fun saveStrictModeConfig(config: StrictModeConfig) {
    dataStore.edit { prefs ->
      prefs[Keys.STRICT_MODE_ENABLED] = config.isEnabled
      prefs[Keys.STRICT_START_MILLIS] = config.startTimeMillis
      prefs[Keys.STRICT_END_MILLIS] = config.endTimeMillis
    }
  }

  suspend fun saveRecurringSchedules(schedules: List<RecurringStrictSchedule>) {
    val encoded = encodeRecurringSchedules(schedules)
    dataStore.edit { prefs -> prefs[Keys.RECURRING_STRICT_SCHEDULES_JSON] = encoded }
  }

  suspend fun setBlockerEnabled(enabled: Boolean) {
    dataStore.edit { prefs -> prefs[Keys.IS_BLOCKER_ENABLED] = enabled }
  }

  suspend fun setAdultBlockEnabled(enabled: Boolean) {
    dataStore.edit { prefs -> prefs[Keys.ADULT_BLOCK_ENABLED] = enabled }
  }

  companion object {
    const val DEFAULT_SECRET_CODE = "##2580"
    private val DEFAULT_CODE_HASH = sha256(DEFAULT_SECRET_CODE)

    fun sha256(value: String): String {
      val digest = MessageDigest.getInstance("SHA-256").digest(value.toByteArray(Charsets.UTF_8))
      return digest.joinToString("") { "%02x".format(it) }
    }

    internal fun encodeRecurringSchedules(schedules: List<RecurringStrictSchedule>): String {
      return schedules.joinToString("\n") { item ->
        val safeId = item.id.replace("|", "_").replace("\n", "")
        val daysCsv = item.daysOfWeek.sorted().joinToString(",")
        listOf(
            safeId,
            item.repeatType.name,
            daysCsv,
            item.startMinuteOfDay.toString(),
            item.endMinuteOfDay.toString(),
            item.isEnabled.toString(),
          )
          .joinToString("|")
      }
    }

    internal fun decodeRecurringSchedules(raw: String?): List<RecurringStrictSchedule> {
      if (raw.isNullOrBlank()) return emptyList()
      return raw
        .lineSequence()
        .mapNotNull { line ->
          val parts = line.split("|")
          if (parts.size < 6) return@mapNotNull null
          val id = parts[0].trim()
          if (id.isEmpty()) return@mapNotNull null
          val repeatType =
            runCatching { StrictScheduleRepeat.valueOf(parts[1]) }
              .getOrDefault(StrictScheduleRepeat.DAILY)
          val days =
            parts[2]
              .split(",")
              .mapNotNull { it.trim().toIntOrNull() }
              .toSet()
          val startMin = parts[3].toIntOrNull() ?: return@mapNotNull null
          val endMin = parts[4].toIntOrNull() ?: return@mapNotNull null
          val enabled = parts[5].toBooleanStrictOrNull() ?: true
          if (startMin !in 0 until RecurringStrictSchedule.MINUTES_PER_DAY ||
              endMin !in 0 until RecurringStrictSchedule.MINUTES_PER_DAY ||
              startMin == endMin) {
            return@mapNotNull null
          }
          RecurringStrictSchedule(
            id = id,
            repeatType = repeatType,
            daysOfWeek =
              if (repeatType == StrictScheduleRepeat.DAILY)
                RecurringStrictSchedule.ALL_DAYS_OF_WEEK
              else days,
            startMinuteOfDay = startMin,
            endMinuteOfDay = endMin,
            isEnabled = enabled,
          )
        }
        .toList()
    }
  }
}
