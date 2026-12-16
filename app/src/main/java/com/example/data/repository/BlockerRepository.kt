package com.example.data.repository

import com.example.data.local.BlockedRuleDao
import com.example.data.local.VaultPreferences
import com.example.domain.RecurringStrictSchedule
import com.example.domain.StrictModeConfig
import com.example.domain.StrictModeEvaluator
import kotlinx.coroutines.flow.Flow

class BlockerRepository(
  @Suppress("unused") private val blockedRuleDao: BlockedRuleDao? = null,
  private val vaultPreferences: VaultPreferences,
  private val nowProvider: () -> Long = { System.currentTimeMillis() },
) {
  val isAdultBlockEnabled: Flow<Boolean> = vaultPreferences.isAdultBlockEnabled

  val strictModeConfig: Flow<StrictModeConfig> = vaultPreferences.strictModeConfig

  val recurringSchedules: Flow<List<RecurringStrictSchedule>> =
    vaultPreferences.recurringSchedules

  suspend fun matchesSecretCode(input: String): Boolean =
    vaultPreferences.matchesSecretCode(input)

  suspend fun updateSecretCode(newCode: String) = vaultPreferences.updateSecretCode(newCode)

  private suspend fun isEffectiveStrictActiveAt(now: Long): Boolean {
    val oneTime = vaultPreferences.getStrictModeConfig()
    val recurring = vaultPreferences.getRecurringSchedules()
    return StrictModeEvaluator.isEffectiveStrictActiveAt(oneTime, recurring, now)
  }

  suspend fun setAdultBlockEnabled(enabled: Boolean): Result<Unit> {
    val now = nowProvider()
    if (!enabled && isEffectiveStrictActiveAt(now)) {
      return Result.failure(
        IllegalStateException("Clean Focus Filter cannot be turned off while Strict Mode is active.")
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

  suspend fun saveRecurringSchedule(schedule: RecurringStrictSchedule): Result<Unit> {
    val now = nowProvider()
    if (isEffectiveStrictActiveAt(now)) {
      return Result.failure(
        IllegalStateException("Schedules can only be edited when Strict Mode is off.")
      )
    }
    val validated =
      RecurringStrictSchedule.validate(schedule).getOrElse {
        return Result.failure(it)
      }
    val currentList = vaultPreferences.getRecurringSchedules()
    val updatedList =
      if (currentList.any { it.id == validated.id }) {
        currentList.map { if (it.id == validated.id) validated else it }
      } else {
        currentList + validated
      }
    vaultPreferences.saveRecurringSchedules(updatedList)
    if (validated.isActiveAt(now)) {
      vaultPreferences.setAdultBlockEnabled(true)
    }
    return Result.success(Unit)
  }

  suspend fun toggleRecurringSchedule(id: String, enabled: Boolean): Result<Unit> {
    val now = nowProvider()
    if (isEffectiveStrictActiveAt(now)) {
      return Result.failure(
        IllegalStateException("Schedules can only be edited when Strict Mode is off.")
      )
    }
    val currentList = vaultPreferences.getRecurringSchedules()
    val updatedList =
      currentList.map { item -> if (item.id == id) item.copy(isEnabled = enabled) else item }
    vaultPreferences.saveRecurringSchedules(updatedList)
    if (enabled && updatedList.any { it.id == id && it.isActiveAt(now) }) {
      vaultPreferences.setAdultBlockEnabled(true)
    }
    return Result.success(Unit)
  }

  suspend fun deleteRecurringSchedule(id: String): Result<Unit> {
    val now = nowProvider()
    if (isEffectiveStrictActiveAt(now)) {
      return Result.failure(
        IllegalStateException("Schedules can only be edited when Strict Mode is off.")
      )
    }
    val currentList = vaultPreferences.getRecurringSchedules()
    vaultPreferences.saveRecurringSchedules(currentList.filterNot { it.id == id })
    return Result.success(Unit)
  }
}
