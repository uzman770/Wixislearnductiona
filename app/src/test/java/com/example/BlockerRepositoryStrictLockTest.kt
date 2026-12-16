package com.example

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.example.data.local.VaultPreferences
import com.example.data.repository.BlockerRepository
import com.example.domain.RecurringStrictSchedule
import com.example.domain.StrictScheduleRepeat
import java.util.Calendar
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class BlockerRepositoryStrictLockTest {

  @get:Rule val tempFolder = TemporaryFolder()

  private fun millisFor(year: Int, monthZeroBased: Int, day: Int, hour: Int, minute: Int): Long {
    return Calendar.getInstance()
      .apply {
        clear()
        set(year, monthZeroBased, day, hour, minute, 0)
      }
      .timeInMillis
  }

  @Test
  fun recurringSchedules_canBeEditedWhenStrictOff_andLockedWhenStrictActive() = runTest {
    val dataStore =
      PreferenceDataStoreFactory.create(
        scope = backgroundScope,
        produceFile = { tempFolder.newFile("test_prefs.preferences_pb") },
      )
    val prefs = VaultPreferences(dataStore)
    var currentNow = millisFor(2026, Calendar.DECEMBER, 15, 8, 0) // Outside 9am-5pm
    val repo = BlockerRepository(vaultPreferences = prefs, nowProvider = { currentNow })

    val rule =
      RecurringStrictSchedule(
        id = "workday",
        repeatType = StrictScheduleRepeat.DAILY,
        startMinuteOfDay = 9 * 60,
        endMinuteOfDay = 17 * 60,
        isEnabled = true,
      )

    // Strict Mode is OFF at 08:00 -> saving succeeds
    assertTrue(repo.saveRecurringSchedule(rule).isSuccess)
    assertEquals(1, repo.recurringSchedules.first().size)

    // Advance clock into active window (10:00 AM) -> Strict Mode is now ON
    currentNow = millisFor(2026, Calendar.DECEMBER, 15, 10, 0)

    assertTrue(repo.toggleRecurringSchedule("workday", false).isFailure)
    assertTrue(repo.deleteRecurringSchedule("workday").isFailure)
    assertTrue(repo.saveRecurringSchedule(rule.copy(endMinuteOfDay = 16 * 60)).isFailure)
    assertTrue(repo.setAdultBlockEnabled(false).isFailure)

    // Advance clock past window (17:05 PM) -> Strict Mode is OFF again -> editing & deleting succeed
    currentNow = millisFor(2026, Calendar.DECEMBER, 15, 17, 5)
    assertTrue(repo.toggleRecurringSchedule("workday", false).isSuccess)
    assertTrue(repo.deleteRecurringSchedule("workday").isSuccess)
    assertTrue(repo.recurringSchedules.first().isEmpty())
  }
}
