package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

private enum class PickerTarget {
  START,
  END,
}

private enum class PickerStep {
  DATE,
  TIME,
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StrictScheduleCard(
  strictState: StrictUiState,
  onSelectStartMillis: (Long) -> Unit,
  onSelectEndMillis: (Long) -> Unit,
  onApplyPresetDuration: (Long) -> Unit,
  onEnableOrUpdate: () -> Unit,
  onCancelSchedule: () -> Unit,
) {
  var activePickerTarget by remember { mutableStateOf<PickerTarget?>(null) }

  val isLockedActive = strictState.isActiveNow
  val isScheduledFuture = strictState.isScheduledFuture

  Card(
    shape = MaterialTheme.shapes.large,
    colors =
      CardDefaults.cardColors(
        containerColor =
          if (isLockedActive) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
          else MaterialTheme.colorScheme.surface
      ),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = Modifier.fillMaxWidth().testTag("strict_schedule_card"),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            imageVector = if (isLockedActive) Icons.Rounded.Lock else Icons.Rounded.Schedule,
            contentDescription = null,
            tint =
              if (isLockedActive) MaterialTheme.colorScheme.primary
              else MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Text(
            text = stringResource(R.string.strict_mode_heading),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
        }

        Surface(
          shape = RoundedCornerShape(8.dp),
          color =
            when {
              isLockedActive -> MaterialTheme.colorScheme.primary
              isScheduledFuture -> MaterialTheme.colorScheme.primaryContainer
              else -> MaterialTheme.colorScheme.surfaceVariant
            },
        ) {
          Text(
            text =
              when {
                isLockedActive -> "LOCKED"
                isScheduledFuture -> "SCHEDULED"
                else -> "OFF"
              },
            style = MaterialTheme.typography.labelSmall,
            color =
              when {
                isLockedActive -> MaterialTheme.colorScheme.onPrimary
                isScheduledFuture -> MaterialTheme.colorScheme.onPrimaryContainer
                else -> MaterialTheme.colorScheme.onSurfaceVariant
              },
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
          )
        }
      }

      Text(
        text =
          when {
            isLockedActive ->
              "Active until ${formatDateTime(strictState.activeEndMillis)} (${formatRemaining(strictState.activeEndMillis - strictState.nowMillis)} left). Rules, permission removal, and uninstall in Settings are blocked."
            isScheduledFuture ->
              "Scheduled from ${formatDateTime(strictState.activeStartMillis)} to ${formatDateTime(strictState.activeEndMillis)}."
            else -> stringResource(R.string.strict_mode_desc_off)
          },
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      // Start & End Date-Time Selectors
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(
          onClick = { activePickerTarget = PickerTarget.START },
          enabled = !isLockedActive,
          shape = RoundedCornerShape(12.dp),
          modifier =
            Modifier.fillMaxWidth()
              .minimumInteractiveComponentSize()
              .testTag("strict_start_picker_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.CalendarMonth,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.size(8.dp))
          Text(
            text = "From: ${formatDateTime(strictState.draftStartMillis)}",
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            modifier = Modifier.weight(1f),
          )
        }

        OutlinedButton(
          onClick = { activePickerTarget = PickerTarget.END },
          enabled = true,
          shape = RoundedCornerShape(12.dp),
          modifier =
            Modifier.fillMaxWidth()
              .minimumInteractiveComponentSize()
              .testTag("strict_end_picker_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.CalendarMonth,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.size(8.dp))
          Text(
            text = "To: ${formatDateTime(strictState.draftEndMillis)}",
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            modifier = Modifier.weight(1f),
          )
        }
      }

      if (!isLockedActive) {
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          SuggestionChip(
            onClick = { onApplyPresetDuration(1L * 60L * 60L * 1000L) },
            label = { Text("Now + 1h", style = MaterialTheme.typography.bodySmall) },
          )
          SuggestionChip(
            onClick = { onApplyPresetDuration(24L * 60L * 60L * 1000L) },
            label = { Text("Now + 24h", style = MaterialTheme.typography.bodySmall) },
          )
          SuggestionChip(
            onClick = { onApplyPresetDuration(7L * 24L * 60L * 60L * 1000L) },
            label = { Text("Now + 7d", style = MaterialTheme.typography.bodySmall) },
          )
          SuggestionChip(
            onClick = { onApplyPresetDuration(30L * 24L * 60L * 60L * 1000L) },
            label = { Text("Now + 30d", style = MaterialTheme.typography.bodySmall) },
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        val canExtend =
          isLockedActive && strictState.draftEndMillis > strictState.activeEndMillis
        Button(
          onClick = onEnableOrUpdate,
          enabled = !isLockedActive || canExtend,
          modifier =
            Modifier.weight(1f)
              .minimumInteractiveComponentSize()
              .testTag("enable_strict_button"),
        ) {
          Text(
            text =
              when {
                isLockedActive -> stringResource(R.string.strict_mode_extend_btn)
                isScheduledFuture -> stringResource(R.string.strict_mode_update_btn)
                else -> stringResource(R.string.strict_mode_enable_btn)
              }
          )
        }

        if (isScheduledFuture) {
          OutlinedButton(
            onClick = onCancelSchedule,
            modifier =
              Modifier.minimumInteractiveComponentSize().testTag("cancel_strict_button"),
          ) {
            Text(text = stringResource(R.string.strict_mode_cancel_btn))
          }
        }
      }

      if (strictState.feedbackMessage != null) {
        Text(
          text = strictState.feedbackMessage,
          style = MaterialTheme.typography.bodySmall,
          color =
            if (strictState.isError) MaterialTheme.colorScheme.error
            else MaterialTheme.colorScheme.primary,
          modifier = Modifier.testTag("strict_feedback_text"),
        )
      }
    }
  }

  activePickerTarget?.let { target ->
    val initialMillis =
      if (target == PickerTarget.START) strictState.draftStartMillis
      else strictState.draftEndMillis
    DateTimePickerFlowDialog(
      title =
        if (target == PickerTarget.START) "Pick Start Date & Time"
        else "Pick End Date & Time",
      initialLocalMillis = initialMillis,
      onDismiss = { activePickerTarget = null },
      onConfirm = { pickedMillis ->
        if (target == PickerTarget.START) {
          onSelectStartMillis(pickedMillis)
        } else {
          onSelectEndMillis(pickedMillis)
        }
        activePickerTarget = null
      },
    )
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DateTimePickerFlowDialog(
  title: String,
  initialLocalMillis: Long,
  onDismiss: () -> Unit,
  onConfirm: (Long) -> Unit,
) {
  val initialLocalCal =
    remember(initialLocalMillis) {
      Calendar.getInstance().apply { timeInMillis = initialLocalMillis }
    }
  val initialUtcMidnight =
    remember(initialLocalMillis) {
      Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        .apply {
          clear()
          set(
            initialLocalCal.get(Calendar.YEAR),
            initialLocalCal.get(Calendar.MONTH),
            initialLocalCal.get(Calendar.DAY_OF_MONTH),
          )
        }
        .timeInMillis
    }

  var step by remember { mutableStateOf(PickerStep.DATE) }
  val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialUtcMidnight)
  val timePickerState =
    rememberTimePickerState(
      initialHour = initialLocalCal.get(Calendar.HOUR_OF_DAY),
      initialMinute = initialLocalCal.get(Calendar.MINUTE),
      is24Hour = false,
    )

  if (step == PickerStep.DATE) {
    DatePickerDialog(
      onDismissRequest = onDismiss,
      confirmButton = {
        TextButton(onClick = { step = PickerStep.TIME }) { Text("Next: Time") }
      },
      dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    ) {
      DatePicker(
        state = datePickerState,
        title = {
          Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(start = 24.dp, top = 16.dp),
          )
        },
      )
    }
  } else {
    AlertDialog(
      onDismissRequest = onDismiss,
      title = { Text(text = title, style = MaterialTheme.typography.titleMedium) },
      text = { TimePicker(state = timePickerState) },
      confirmButton = {
        Button(
          onClick = {
            val utcDateMillis = datePickerState.selectedDateMillis ?: initialUtcMidnight
            val utcCal =
              Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                timeInMillis = utcDateMillis
              }
            val combinedLocal =
              Calendar.getInstance().apply {
                clear()
                set(
                  utcCal.get(Calendar.YEAR),
                  utcCal.get(Calendar.MONTH),
                  utcCal.get(Calendar.DAY_OF_MONTH),
                  timePickerState.hour,
                  timePickerState.minute,
                  0,
                )
              }
            onConfirm(combinedLocal.timeInMillis)
          }
        ) {
          Text("Set")
        }
      },
      dismissButton = {
        TextButton(onClick = { step = PickerStep.DATE }) { Text("Back") }
      },
    )
  }
}

fun formatDateTime(millis: Long): String {
  val fmt = SimpleDateFormat("MMM d, yyyy • h:mm a", Locale.getDefault())
  return fmt.format(Date(millis))
}

private fun formatRemaining(remainingMillis: Long): String {
  val totalMinutes = (remainingMillis / 60_000L).coerceAtLeast(1L)
  val days = totalMinutes / (60L * 24L)
  val hours = (totalMinutes % (60L * 24L)) / 60L
  val mins = totalMinutes % 60L
  return when {
    days > 0L -> "${days}d ${hours}h"
    hours > 0L -> "${hours}h ${mins}m"
    else -> "${mins}m"
  }
}
