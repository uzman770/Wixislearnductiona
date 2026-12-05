package com.example.domain

data class DictionaryDefinition(
  val word: String,
  val displayWord: String,
  val phonetic: String,
  val partOfSpeech: String,
  val shortMeaning: String,
  val detailedDefinition: String,
  val examples: List<String>,
  val synonyms: List<String>,
  val antonyms: List<String>,
  val fromCache: Boolean = false,
)

data class BlockedRule(
  val id: Int,
  val pattern: String,
  val isEnabled: Boolean,
  val createdAt: Long,
)

data class StrictModeConfig(
  val isEnabled: Boolean = false,
  val startTimeMillis: Long = 0L,
  val endTimeMillis: Long = 0L,
) {
  fun isActiveAt(nowMillis: Long): Boolean =
    isEnabled && endTimeMillis > startTimeMillis && nowMillis in startTimeMillis until endTimeMillis

  fun isScheduledFutureAt(nowMillis: Long): Boolean =
    isEnabled && endTimeMillis > startTimeMillis && nowMillis < startTimeMillis

  fun isExpiredAt(nowMillis: Long): Boolean =
    isEnabled && endTimeMillis > 0L && nowMillis >= endTimeMillis
}
