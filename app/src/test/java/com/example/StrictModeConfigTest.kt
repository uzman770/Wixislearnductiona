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
}
