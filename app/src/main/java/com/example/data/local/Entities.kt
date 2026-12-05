package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "dictionary_entries")
data class DictionaryEntryEntity(
  @PrimaryKey val word: String,
  val displayWord: String,
  val phonetic: String,
  val partOfSpeech: String,
  val shortMeaning: String,
  val detailedDefinition: String,
  val examplesJson: String,
  val synonymsJson: String,
  val antonymsJson: String,
  val lookedUpAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "blocked_rules")
data class BlockedRuleEntity(
  @PrimaryKey(autoGenerate = true) val id: Int = 0,
  val pattern: String,
  val isEnabled: Boolean = true,
  val createdAt: Long = System.currentTimeMillis(),
)
