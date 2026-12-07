package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface BlockedRuleDao {
  @Query("SELECT * FROM blocked_rules ORDER BY createdAt DESC")
  fun getAllRules(): Flow<List<BlockedRuleEntity>>

  @Query("SELECT * FROM blocked_rules WHERE isEnabled = 1 ORDER BY createdAt DESC")
  fun getEnabledRulesFlow(): Flow<List<BlockedRuleEntity>>

  @Query("SELECT * FROM blocked_rules WHERE pattern = :pattern LIMIT 1")
  suspend fun getRuleByPattern(pattern: String): BlockedRuleEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertRule(rule: BlockedRuleEntity)

  @Query("UPDATE blocked_rules SET isEnabled = :enabled WHERE id = :id")
  suspend fun setRuleEnabled(id: Int, enabled: Boolean)

  @Query("DELETE FROM blocked_rules WHERE id = :id")
  suspend fun deleteRule(id: Int)
}
