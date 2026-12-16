package com.example.domain

import java.util.Calendar

data class BlockedRule(
  val id: Int,
  val pattern: String,
  val isEnabled: Boolean,
  val createdAt: Long,
)

enum class StrictScheduleRepeat {
  DAILY,
  WEEKLY,
}

data class RecurringStrictSchedule(
  val id: String,
  val repeatType: StrictScheduleRepeat,
  val daysOfWeek: Set<Int> = ALL_DAYS_OF_WEEK,
  val startMinuteOfDay: Int,
  val endMinuteOfDay: Int,
  val isEnabled: Boolean = true,
) {
  val isOvernight: Boolean
    get() = endMinuteOfDay < startMinuteOfDay

  fun matchesDayOfWeek(calendarDayOfWeek: Int): Boolean {
    return when (repeatType) {
      StrictScheduleRepeat.DAILY -> true
      StrictScheduleRepeat.WEEKLY -> daysOfWeek.contains(calendarDayOfWeek)
    }
  }

  fun activeWindowEndMillisAt(nowMillis: Long): Long? {
    if (!isEnabled) return null
    if (startMinuteOfDay !in 0 until MINUTES_PER_DAY || endMinuteOfDay !in 0 until MINUTES_PER_DAY) {
      return null
    }
    if (startMinuteOfDay == endMinuteOfDay) return null

    val nowCal = Calendar.getInstance().apply { timeInMillis = nowMillis }
    val todayDow = nowCal.get(Calendar.DAY_OF_WEEK)
    val minuteOfDay = nowCal.get(Calendar.HOUR_OF_DAY) * 60 + nowCal.get(Calendar.MINUTE)
    val todayMidnightMillis = startOfDayMillis(nowCal)

    if (!isOvernight) {
      if (matchesDayOfWeek(todayDow) && minuteOfDay in startMinuteOfDay until endMinuteOfDay) {
        return todayMidnightMillis + endMinuteOfDay * MILLIS_PER_MINUTE
      }
      return null
    }

    // Overnight schedule (e.g., 22:00 -> 07:00)
    // 1. Check if started today and hasn't passed midnight yet
    if (matchesDayOfWeek(todayDow) && minuteOfDay >= startMinuteOfDay) {
      val tomorrowCal =
        (nowCal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 1) }
      return startOfDayMillis(tomorrowCal) + endMinuteOfDay * MILLIS_PER_MINUTE
    }

    // 2. Check if started yesterday and is currently before today's endMinuteOfDay
    val yesterdayCal = (nowCal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -1) }
    val yesterdayDow = yesterdayCal.get(Calendar.DAY_OF_WEEK)
    if (matchesDayOfWeek(yesterdayDow) && minuteOfDay < endMinuteOfDay) {
      return todayMidnightMillis + endMinuteOfDay * MILLIS_PER_MINUTE
    }

    return null
  }

  fun isActiveAt(nowMillis: Long): Boolean = activeWindowEndMillisAt(nowMillis) != null

  companion object {
    const val MINUTES_PER_DAY = 24 * 60
    private const val MILLIS_PER_MINUTE = 60_000L

    val ALL_DAYS_OF_WEEK: Set<Int> =
      setOf(
        Calendar.MONDAY,
        Calendar.TUESDAY,
        Calendar.WEDNESDAY,
        Calendar.THURSDAY,
        Calendar.FRIDAY,
        Calendar.SATURDAY,
        Calendar.SUNDAY,
      )

    fun validate(schedule: RecurringStrictSchedule): Result<RecurringStrictSchedule> {
      if (
        schedule.startMinuteOfDay !in 0 until MINUTES_PER_DAY ||
          schedule.endMinuteOfDay !in 0 until MINUTES_PER_DAY
      ) {
        return Result.failure(IllegalArgumentException("Invalid time range selected."))
      }
      if (schedule.startMinuteOfDay == schedule.endMinuteOfDay) {
        return Result.failure(
          IllegalArgumentException("Start time and end time must be different.")
        )
      }
      if (schedule.repeatType == StrictScheduleRepeat.WEEKLY) {
        val validDays =
          schedule.daysOfWeek.filter { it in Calendar.SUNDAY..Calendar.SATURDAY }.toSet()
        if (validDays.isEmpty()) {
          return Result.failure(
            IllegalArgumentException("Select at least one day for a weekly schedule.")
          )
        }
        return Result.success(schedule.copy(daysOfWeek = validDays))
      }
      return Result.success(schedule.copy(daysOfWeek = ALL_DAYS_OF_WEEK))
    }

    private fun startOfDayMillis(cal: Calendar): Long {
      return (cal.clone() as Calendar)
        .apply {
          set(Calendar.HOUR_OF_DAY, 0)
          set(Calendar.MINUTE, 0)
          set(Calendar.SECOND, 0)
          set(Calendar.MILLISECOND, 0)
        }
        .timeInMillis
    }
  }
}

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

  companion object {
    fun validateScheduleUpdate(
      current: StrictModeConfig,
      startMillis: Long,
      endMillis: Long,
      nowMillis: Long,
    ): Result<StrictModeConfig> {
      if (endMillis <= startMillis) {
        return Result.failure(IllegalArgumentException("End time must be after start time."))
      }
      if (endMillis <= nowMillis) {
        return Result.failure(IllegalArgumentException("End time must be in the future."))
      }
      if (current.isActiveAt(nowMillis)) {
        if (endMillis <= current.endTimeMillis) {
          return Result.failure(
            IllegalStateException("End time can only be extended later, never decreased.")
          )
        }
        return Result.success(
          StrictModeConfig(
            isEnabled = true,
            startTimeMillis = current.startTimeMillis,
            endTimeMillis = endMillis,
          )
        )
      }
      return Result.success(
        StrictModeConfig(
          isEnabled = true,
          startTimeMillis = startMillis,
          endTimeMillis = endMillis,
        )
      )
    }
  }
}

object StrictModeEvaluator {
  fun effectiveActiveEndMillisAt(
    oneTime: StrictModeConfig,
    recurring: List<RecurringStrictSchedule>,
    nowMillis: Long,
  ): Long? {
    var latestEnd: Long? = null
    if (oneTime.isActiveAt(nowMillis)) {
      latestEnd = oneTime.endTimeMillis
    }
    for (rule in recurring) {
      val ruleEnd = rule.activeWindowEndMillisAt(nowMillis) ?: continue
      if (latestEnd == null || ruleEnd > latestEnd) {
        latestEnd = ruleEnd
      }
    }
    return latestEnd
  }

  fun isEffectiveStrictActiveAt(
    oneTime: StrictModeConfig,
    recurring: List<RecurringStrictSchedule>,
    nowMillis: Long,
  ): Boolean {
    return effectiveActiveEndMillisAt(oneTime, recurring, nowMillis) != null
  }
}
