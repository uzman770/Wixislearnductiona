package com.example

import com.example.domain.StrictModeConfig
import java.util.Calendar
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
    // Original start time must be preserved while extending an active schedule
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
}
