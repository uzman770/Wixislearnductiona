package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "blocked_rules")
data class BlockedRuleEntity(
  @PrimaryKey(autoGenerate = true) val id: Int = 0,
  val pattern: String,
  val isEnabled: Boolean = true,
  val createdAt: Long = System.currentTimeMillis(),
)
