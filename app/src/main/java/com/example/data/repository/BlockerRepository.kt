package com.example.data.repository

import com.example.data.local.BlockedRuleDao
import com.example.data.local.BlockedRuleEntity
import com.example.data.local.VaultPreferences
import com.example.domain.BlockedRule
import com.example.domain.StrictModeConfig
import com.example.domain.UrlRuleMatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class BlockerRepository(
  private val blockedRuleDao: BlockedRuleDao,
  private val vaultPreferences: VaultPreferences,
  private val nowProvider: () -> Long = { System.currentTimeMillis() },
) {
  val allRules: Flow<List<BlockedRule>> =
    blockedRuleDao.getAllRules().map { entities ->
      entities.map { BlockedRule(it.id, it.pattern, it.isEnabled, it.createdAt) }
    }

  val isBlockerEnabled: Flow<Boolean> = vaultPreferences.isBlockerEnabled

  val isAdultBlockEnabled: Flow<Boolean> = vaultPreferences.isAdultBlockEnabled

  val strictModeConfig: Flow<StrictModeConfig> = vaultPreferences.strictModeConfig

  suspend fun matchesSecretCode(input: String): Boolean =
    vaultPreferences.matchesSecretCode(input)

  suspend fun updateSecretCode(newCode: String) = vaultPreferences.updateSecretCode(newCode)

  suspend fun setBlockerEnabled(enabled: Boolean): Result<Unit> {
    val now = nowProvider()
    val strict = vaultPreferences.getStrictModeConfig()
    if (!enabled && strict.isActiveAt(now)) {
      return Result.failure(
        IllegalStateException("Blocking cannot be turned off while Strict Mode is active.")
      )
    }
    vaultPreferences.setBlockerEnabled(enabled)
    return Result.success(Unit)
  }

  suspend fun setAdultBlockEnabled(enabled: Boolean): Result<Unit> {
    val now = nowProvider()
    val strict = vaultPreferences.getStrictModeConfig()
    if (!enabled && strict.isActiveAt(now)) {
      return Result.failure(
        IllegalStateException("Adult Content Shield cannot be turned off while Strict Mode is active.")
      )
    }
    vaultPreferences.setAdultBlockEnabled(enabled)
    return Result.success(Unit)
  }

  suspend fun activateStrictSchedule(startMillis: Long, endMillis: Long): Result<Unit> {
    val now = nowProvider()
    val current = vaultPreferences.getStrictModeConfig()
    val validated =
      StrictModeConfig.validateScheduleUpdate(
          current = current,
          startMillis = startMillis,
          endMillis = endMillis,
          nowMillis = now,
        )
        .getOrElse {
          return Result.failure(it)
        }

    vaultPreferences.saveStrictModeConfig(validated)
    if (now >= validated.startTimeMillis) {
      vaultPreferences.setBlockerEnabled(true)
      vaultPreferences.setAdultBlockEnabled(true)
    }
    return Result.success(Unit)
  }

  suspend fun clearExpiredScheduleIfNeeded(): Boolean {
    val now = nowProvider()
    val current = vaultPreferences.getStrictModeConfig()
    if (current.isExpiredAt(now)) {
      vaultPreferences.saveStrictModeConfig(StrictModeConfig(isEnabled = false))
      return true
    }
    return false
  }

  suspend fun cancelStrictSchedule(): Result<Unit> {
    val now = nowProvider()
    val current = vaultPreferences.getStrictModeConfig()
    if (current.isActiveAt(now)) {
      return Result.failure(
        IllegalStateException("Strict Mode cannot be turned off until the scheduled end time.")
      )
    }
    vaultPreferences.saveStrictModeConfig(StrictModeConfig(isEnabled = false))
    return Result.success(Unit)
  }

  suspend fun addRule(rawUrl: String): Result<String> {
    val normalized = UrlRuleMatcher.normalizePattern(rawUrl)
    if (!UrlRuleMatcher.isValidPattern(normalized)) {
      return Result.failure(
        IllegalArgumentException("Enter a valid domain or link, e.g. instagram.com")
      )
    }
    val existing = blockedRuleDao.getRuleByPattern(normalized)
    if (existing != null) {
      blockedRuleDao.setRuleEnabled(existing.id, true)
      return Result.success(normalized)
    }
    blockedRuleDao.insertRule(BlockedRuleEntity(pattern = normalized, isEnabled = true))
    return Result.success(normalized)
  }

  suspend fun toggleRule(id: Int, enabled: Boolean): Result<Unit> {
    val now = nowProvider()
    val current = vaultPreferences.getStrictModeConfig()
    if (!enabled && current.isActiveAt(now)) {
      return Result.failure(
        IllegalStateException("Rules cannot be paused while Strict Mode is active.")
      )
    }
    blockedRuleDao.setRuleEnabled(id, enabled)
    return Result.success(Unit)
  }

  suspend fun deleteRule(id: Int): Result<Unit> {
    val now = nowProvider()
    val current = vaultPreferences.getStrictModeConfig()
    if (current.isActiveAt(now)) {
      return Result.failure(
        IllegalStateException("Rules cannot be deleted while Strict Mode is active.")
      )
    }
    blockedRuleDao.deleteRule(id)
    return Result.success(Unit)
  }
}
