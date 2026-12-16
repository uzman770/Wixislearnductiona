package com.example

import com.example.domain.RecurringStrictSchedule
import com.example.domain.StrictModeConfig
import com.example.domain.StrictModeEvaluator
import com.example.domain.StrictScheduleRepeat
import java.util.Calendar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StrictModeConfigTest {

  private fun millisFor(year: Int, monthZeroBased: Int, day: Int, hour: Int, minute: Int): Long {
    return Calendar.getInstance()
      .apply {
        clear()
        set(year, monthZeroBased, day, hour, minute, 0)
      }
      .timeInMillis
  }

  @Test
  fun scheduleWindow_sep6ToNov10_enforcesExactStartAndEndBoundaries() {
    val start = millisFor(2026, Calendar.SEPTEMBER, 6, 6, 0)
    val end = millisFor(2026, Calendar.NOVEMBER, 10, 23, 0)
    val config = StrictModeConfig(isEnabled = true, startTimeMillis = start, endTimeMillis = end)

    val beforeStart = millisFor(2026, Calendar.SEPTEMBER, 6, 5, 59)
    val atStart = start
    val midWindow = millisFor(2026, Calendar.OCTOBER, 15, 12, 0)
    val atEnd = end

    assertTrue(config.isScheduledFutureAt(beforeStart))
    assertFalse(config.isActiveAt(beforeStart))

    assertTrue(config.isActiveAt(atStart))
    assertTrue(config.isActiveAt(midWindow))
    assertFalse(config.isScheduledFutureAt(midWindow))

    assertFalse(config.isActiveAt(atEnd))
    assertTrue(config.isExpiredAt(atEnd))
  }

  @Test
  fun disabledConfig_isNeverActiveOrScheduled() {
    val start = millisFor(2026, Calendar.SEPTEMBER, 6, 6, 0)
    val end = millisFor(2026, Calendar.NOVEMBER, 10, 23, 0)
    val config = StrictModeConfig(isEnabled = false, startTimeMillis = start, endTimeMillis = end)

    assertFalse(config.isActiveAt(start + 1000L))
    assertFalse(config.isScheduledFutureAt(start - 1000L))
    assertFalse(config.isExpiredAt(end + 1000L))
  }

  @Test
  fun activeSchedule_rejectsDecreasedOrEqualEndTime_andAllowsExtension() {
    val start = millisFor(2026, Calendar.SEPTEMBER, 6, 6, 0)
    val end = millisFor(2026, Calendar.SEPTEMBER, 6, 18, 0)
    val now = millisFor(2026, Calendar.SEPTEMBER, 6, 12, 0)
    val current = StrictModeConfig(isEnabled = true, startTimeMillis = start, endTimeMillis = end)

    val decreased =
      StrictModeConfig.validateScheduleUpdate(
        current = current,
        startMillis = start,
        endMillis = millisFor(2026, Calendar.SEPTEMBER, 6, 17, 0),
        nowMillis = now,
      )
    assertTrue(decreased.isFailure)

    val unchanged =
      StrictModeConfig.validateScheduleUpdate(
        current = current,
        startMillis = start,
        endMillis = end,
        nowMillis = now,
      )
    assertTrue(unchanged.isFailure)

    val extendedEnd = millisFor(2026, Calendar.SEPTEMBER, 6, 20, 0)
    val extended =
      StrictModeConfig.validateScheduleUpdate(
        current = current,
        startMillis = millisFor(2026, Calendar.SEPTEMBER, 6, 13, 0),
        endMillis = extendedEnd,
        nowMillis = now,
      )
    assertTrue(extended.isSuccess)
    val updated = extended.getOrThrow()
    assertTrue(updated.startTimeMillis == start)
    assertTrue(updated.endTimeMillis == extendedEnd)
    assertTrue(updated.isActiveAt(end))
    assertFalse(updated.isActiveAt(extendedEnd))
  }

  @Test
  fun expiredSchedule_stopsBeingActiveAtEndAndAllowsNewSchedule() {
    val start = millisFor(2026, Calendar.SEPTEMBER, 6, 6, 0)
    val end = millisFor(2026, Calendar.SEPTEMBER, 6, 18, 0)
    val current = StrictModeConfig(isEnabled = true, startTimeMillis = start, endTimeMillis = end)

    assertFalse(current.isActiveAt(end))
    assertTrue(current.isExpiredAt(end))

    val nextStart = millisFor(2026, Calendar.SEPTEMBER, 7, 8, 0)
    val nextEnd = millisFor(2026, Calendar.SEPTEMBER, 7, 10, 0)
    val nextSchedule =
      StrictModeConfig.validateScheduleUpdate(
        current = current,
        startMillis = nextStart,
        endMillis = nextEnd,
        nowMillis = end + 1_000L,
      )
    assertTrue(nextSchedule.isSuccess)
    assertTrue(nextSchedule.getOrThrow().isScheduledFutureAt(end + 1_000L))
  }

  @Test
  fun recurringDailySchedule_sameDayAndOvernightBoundaries() {
    val daytime =
      RecurringStrictSchedule(
        id = "daily-day",
        repeatType = StrictScheduleRepeat.DAILY,
        startMinuteOfDay = 9 * 60,
        endMinuteOfDay = 17 * 60,
      )
    assertFalse(daytime.isActiveAt(millisFor(2026, Calendar.DECEMBER, 15, 8, 59)))
    assertTrue(daytime.isActiveAt(millisFor(2026, Calendar.DECEMBER, 15, 9, 0)))
    assertTrue(daytime.isActiveAt(millisFor(2026, Calendar.DECEMBER, 15, 16, 59)))
    assertFalse(daytime.isActiveAt(millisFor(2026, Calendar.DECEMBER, 15, 17, 0)))

    val overnight =
      RecurringStrictSchedule(
        id = "daily-night",
        repeatType = StrictScheduleRepeat.DAILY,
        startMinuteOfDay = 22 * 60,
        endMinuteOfDay = 7 * 60,
      )
    assertTrue(overnight.isActiveAt(millisFor(2026, Calendar.DECEMBER, 15, 22, 30)))
    assertTrue(overnight.isActiveAt(millisFor(2026, Calendar.DECEMBER, 16, 6, 59)))
    assertFalse(overnight.isActiveAt(millisFor(2026, Calendar.DECEMBER, 16, 7, 0)))
    assertEquals(
      millisFor(2026, Calendar.DECEMBER, 16, 7, 0),
      overnight.activeWindowEndMillisAt(millisFor(2026, Calendar.DECEMBER, 15, 23, 0)),
    )
  }

  @Test
  fun recurringWeeklySchedule_respectsSelectedDaysAndOvernightSpill() {
    // Dec 18, 2026 is Friday; Dec 19, 2026 is Saturday
    val fridayNightRule =
      RecurringStrictSchedule(
        id = "weekly-fri",
        repeatType = StrictScheduleRepeat.WEEKLY,
        daysOfWeek = setOf(Calendar.FRIDAY),
        startMinuteOfDay = 22 * 60,
        endMinuteOfDay = 7 * 60,
      )

    assertFalse(fridayNightRule.isActiveAt(millisFor(2026, Calendar.DECEMBER, 17, 23, 0)))
    assertTrue(fridayNightRule.isActiveAt(millisFor(2026, Calendar.DECEMBER, 18, 22, 15)))
    // Saturday 02:00 AM is inside Friday night's overnight window
    assertTrue(fridayNightRule.isActiveAt(millisFor(2026, Calendar.DECEMBER, 19, 2, 0)))
    // Saturday 22:30 PM is NOT active because Saturday is not selected
    assertFalse(fridayNightRule.isActiveAt(millisFor(2026, Calendar.DECEMBER, 19, 22, 30)))

    assertTrue(
      StrictModeEvaluator.isEffectiveStrictActiveAt(
        oneTime = StrictModeConfig(isEnabled = false),
        recurring = listOf(fridayNightRule),
        nowMillis = millisFor(2026, Calendar.DECEMBER, 19, 2, 0),
      )
    )
  }

  @Test
  fun recurringValidation_rejectsSameTimeAndEmptyWeeklyDays() {
    val sameTime =
      RecurringStrictSchedule(
        id = "bad-1",
        repeatType = StrictScheduleRepeat.DAILY,
        startMinuteOfDay = 10 * 60,
        endMinuteOfDay = 10 * 60,
      )
    assertTrue(RecurringStrictSchedule.validate(sameTime).isFailure)

    val emptyWeekly =
      RecurringStrictSchedule(
        id = "bad-2",
        repeatType = StrictScheduleRepeat.WEEKLY,
        daysOfWeek = emptySet(),
        startMinuteOfDay = 10 * 60,
        endMinuteOfDay = 12 * 60,
      )
    assertTrue(RecurringStrictSchedule.validate(emptyWeekly).isFailure)
  }
}
