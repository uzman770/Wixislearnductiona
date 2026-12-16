package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.RecurringStrictSchedule
import com.example.domain.StrictScheduleRepeat
import java.util.Calendar
import java.util.Locale

private val WEEK_DAYS_ORDERED =
  listOf(
    Calendar.MONDAY to "Mon",
    Calendar.TUESDAY to "Tue",
    Calendar.WEDNESDAY to "Wed",
    Calendar.THURSDAY to "Thu",
    Calendar.FRIDAY to "Fri",
    Calendar.SATURDAY to "Sat",
    Calendar.SUNDAY to "Sun",
  )

@Composable
fun RecurringScheduleRow(
  schedule: RecurringStrictSchedule,
  isActiveNow: Boolean,
  isStrictLocked: Boolean,
  onToggle: (Boolean) -> Unit,
  onEdit: () -> Unit,
  onDelete: () -> Unit,
) {
  Surface(
    shape = MaterialTheme.shapes.medium,
    color =
      if (isActiveNow) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
      else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
    border =
      BorderStroke(
        1.dp,
        if (isActiveNow) MaterialTheme.colorScheme.primary
        else MaterialTheme.colorScheme.outlineVariant,
      ),
    modifier = Modifier.fillMaxWidth().testTag("recurring_schedule_${schedule.id}"),
  ) {
    Row(
      modifier =
        Modifier.fillMaxWidth().padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.Repeat,
            contentDescription = null,
            tint =
              if (schedule.isEnabled) MaterialTheme.colorScheme.primary
              else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(16.dp),
          )
          Text(
            text = formatRepeatSummary(schedule),
            style = MaterialTheme.typography.labelLarge,
            color =
              if (schedule.isEnabled) MaterialTheme.colorScheme.onSurface
              else MaterialTheme.colorScheme.onSurfaceVariant,
          )
          if (isActiveNow) {
            Surface(
              shape = RoundedCornerShape(6.dp),
              color = MaterialTheme.colorScheme.primary,
            ) {
              Text(
                text = "ACTIVE",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
              )
            }
          }
        }
        Text(
          text =
            buildString {
              append(formatMinuteOfDay(schedule.startMinuteOfDay))
              append(" – ")
              append(formatMinuteOfDay(schedule.endMinuteOfDay))
              if (schedule.isOvernight) append(" (Next day)")
            },
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      Switch(
        checked = schedule.isEnabled,
        enabled = !isStrictLocked,
        onCheckedChange = onToggle,
        modifier = Modifier.testTag("toggle_recurring_${schedule.id}"),
      )

      if (isStrictLocked) {
        Box(
          modifier = Modifier.minimumInteractiveComponentSize(),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Rounded.Lock,
            contentDescription = "Schedule locked while Strict Mode is active",
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp),
          )
        }
      } else {
        IconButton(
          onClick = onEdit,
          modifier = Modifier.minimumInteractiveComponentSize().testTag("edit_recurring_${schedule.id}"),
        ) {
          Icon(
            imageVector = Icons.Rounded.Edit,
            contentDescription = "Edit schedule",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        IconButton(
          onClick = onDelete,
          modifier =
            Modifier.minimumInteractiveComponentSize().testTag("delete_recurring_${schedule.id}"),
        ) {
          Icon(
            imageVector = Icons.Rounded.DeleteOutline,
            contentDescription = "Delete schedule",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }
  }
}

private enum class RecurringTimeTarget {
  START,
  END,
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun RecurringScheduleEditorDialog(
  initialSchedule: RecurringStrictSchedule?,
  onDismiss: () -> Unit,
  onSave: (
    editingId: String?,
    repeatType: StrictScheduleRepeat,
    daysOfWeek: Set<Int>,
    startMinuteOfDay: Int,
    endMinuteOfDay: Int,
  ) -> Unit,
) {
  var repeatType by remember(initialSchedule) {
    mutableStateOf(initialSchedule?.repeatType ?: StrictScheduleRepeat.DAILY)
  }
  var selectedDays by remember(initialSchedule) {
    mutableStateOf(
      initialSchedule?.daysOfWeek?.takeIf { it.isNotEmpty() }
        ?: setOf(
          Calendar.MONDAY,
          Calendar.TUESDAY,
          Calendar.WEDNESDAY,
          Calendar.THURSDAY,
          Calendar.FRIDAY,
        )
    )
  }
  var startMinute by remember(initialSchedule) {
    mutableIntStateOf(initialSchedule?.startMinuteOfDay ?: (22 * 60))
  }
  var endMinute by remember(initialSchedule) {
    mutableIntStateOf(initialSchedule?.endMinuteOfDay ?: (7 * 60))
  }
  var activeTimeTarget by remember { mutableStateOf<RecurringTimeTarget?>(null) }

  val isSameTime = startMinute == endMinute
  val isMissingWeeklyDays =
    repeatType == StrictScheduleRepeat.WEEKLY && selectedDays.isEmpty()
  val canSave = !isSameTime && !isMissingWeeklyDays

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Text(
        text =
          if (initialSchedule == null) "Add Recurring Strict Schedule"
          else "Edit Recurring Strict Schedule",
        style = MaterialTheme.typography.titleMedium,
      )
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
          text = "Repeat",
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          FilterChip(
            selected = repeatType == StrictScheduleRepeat.DAILY,
            onClick = { repeatType = StrictScheduleRepeat.DAILY },
            label = { Text("Daily") },
            modifier = Modifier.minimumInteractiveComponentSize().testTag("repeat_daily_chip"),
          )
          FilterChip(
            selected = repeatType == StrictScheduleRepeat.WEEKLY,
            onClick = { repeatType = StrictScheduleRepeat.WEEKLY },
            label = { Text("Weekly") },
            modifier = Modifier.minimumInteractiveComponentSize().testTag("repeat_weekly_chip"),
          )
        }

        if (repeatType == StrictScheduleRepeat.WEEKLY) {
          Text(
            text = "Days of week",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
          )
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            WEEK_DAYS_ORDERED.forEach { (calDay, label) ->
              val isSelected = selectedDays.contains(calDay)
              FilterChip(
                selected = isSelected,
                onClick = {
                  selectedDays =
                    if (isSelected) selectedDays - calDay else selectedDays + calDay
                },
                label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                modifier =
                  Modifier.minimumInteractiveComponentSize().testTag("weekday_chip_$label"),
              )
            }
          }
          if (isMissingWeeklyDays) {
            Text(
              text = "Select at least one day.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.error,
            )
          }
        }

        Text(
          text = "Time Range",
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.onSurface,
        )

        OutlinedButton(
          onClick = { activeTimeTarget = RecurringTimeTarget.START },
          shape = RoundedCornerShape(12.dp),
          modifier =
            Modifier.fillMaxWidth()
              .minimumInteractiveComponentSize()
              .testTag("recurring_start_time_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.Schedule,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.size(8.dp))
          Text(
            text = "From: ${formatMinuteOfDay(startMinute)}",
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            modifier = Modifier.weight(1f),
          )
        }

        OutlinedButton(
          onClick = { activeTimeTarget = RecurringTimeTarget.END },
          shape = RoundedCornerShape(12.dp),
          modifier =
            Modifier.fillMaxWidth()
              .minimumInteractiveComponentSize()
              .testTag("recurring_end_time_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.Schedule,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.size(8.dp))
          Text(
            text = "To: ${formatMinuteOfDay(endMinute)}",
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            modifier = Modifier.weight(1f),
          )
        }

        if (endMinute < startMinute) {
          Text(
            text = "Spans overnight into the next morning (+1 day).",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.primary,
          )
        } else if (isSameTime) {
          Text(
            text = "Start time and end time must be different.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          onSave(
            initialSchedule?.id,
            repeatType,
            selectedDays,
            startMinute,
            endMinute,
          )
        },
        enabled = canSave,
        modifier = Modifier.minimumInteractiveComponentSize().testTag("save_recurring_button"),
      ) {
        Text("Save")
      }
    },
    dismissButton = {
      TextButton(
        onClick = onDismiss,
        modifier = Modifier.minimumInteractiveComponentSize(),
      ) {
        Text("Cancel")
      }
    },
  )

  activeTimeTarget?.let { target ->
    val initialMin = if (target == RecurringTimeTarget.START) startMinute else endMinute
    val pickerState =
      rememberTimePickerState(
        initialHour = initialMin / 60,
        initialMinute = initialMin % 60,
        is24Hour = false,
      )
    AlertDialog(
      onDismissRequest = { activeTimeTarget = null },
      title = {
        Text(
          text =
            if (target == RecurringTimeTarget.START) "Pick Start Time"
            else "Pick End Time",
          style = MaterialTheme.typography.titleMedium,
        )
      },
      text = { TimePicker(state = pickerState) },
      confirmButton = {
        Button(
          onClick = {
            val chosen = pickerState.hour * 60 + pickerState.minute
            if (target == RecurringTimeTarget.START) startMinute = chosen
            else endMinute = chosen
            activeTimeTarget = null
          },
          modifier = Modifier.minimumInteractiveComponentSize(),
        ) {
          Text("Set")
        }
      },
      dismissButton = {
        TextButton(
          onClick = { activeTimeTarget = null },
          modifier = Modifier.minimumInteractiveComponentSize(),
        ) {
          Text("Cancel")
        }
      },
    )
  }
}

private fun formatRepeatSummary(schedule: RecurringStrictSchedule): String {
  if (schedule.repeatType == StrictScheduleRepeat.DAILY) return "Daily"
  val orderedNames =
    WEEK_DAYS_ORDERED.filter { (day, _) -> schedule.daysOfWeek.contains(day) }
      .map { (_, label) -> label }
  if (orderedNames.size == 7) return "Every day"
  if (orderedNames.isEmpty()) return "Weekly"
  return orderedNames.joinToString(", ")
}

fun formatMinuteOfDay(minuteOfDay: Int): String {
  val clamped = minuteOfDay.coerceIn(0, 23 * 60 + 59)
  val hour24 = clamped / 60
  val minute = clamped % 60
  val period = if (hour24 < 12) "AM" else "PM"
  val hour12 =
    when (val mod = hour24 % 12) {
      0 -> 12
      else -> mod
    }
  return String.format(Locale.getDefault(), "%d:%02d %s", hour12, minute, period)
}
