package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.VpnKey
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.StrictScheduleRepeat

private enum class VaultUtilityDrawer {
  NONE,
  API_KEY,
  SECRET_CODE,
}

@Composable
fun HiddenBlockerScreen(
  isAdultBlockEnabled: Boolean,
  isAccessibilityEnabled: Boolean,
  strictState: StrictUiState,
  newSecretCode: String,
  codeFeedback: String?,
  currentApiKey: String,
  apiKeyInput: String,
  apiKeyFeedback: String?,
  onToggleAdultBlock: (Boolean) -> Unit,
  onSelectStrictStart: (Long) -> Unit,
  onSelectStrictEnd: (Long) -> Unit,
  onApplyStrictPreset: (Long) -> Unit,
  onEnableOrUpdateStrict: () -> Unit,
  onCancelStrict: () -> Unit,
  onSaveRecurringSchedule: (
    editingId: String?,
    repeatType: StrictScheduleRepeat,
    daysOfWeek: Set<Int>,
    startMinuteOfDay: Int,
    endMinuteOfDay: Int,
  ) -> Unit,
  onToggleRecurringSchedule: (String, Boolean) -> Unit,
  onDeleteRecurringSchedule: (String) -> Unit,
  onOpenAccessibilitySettings: () -> Unit,
  onNewSecretCodeChange: (String) -> Unit,
  onUpdateSecretCode: () -> Unit,
  onApiKeyInputChange: (String) -> Unit,
  onSaveApiKey: () -> Unit,
  onClearApiKey: () -> Unit,
  onLockVault: () -> Unit,
) {
  BackHandler(onBack = onLockVault)
  val keyboardController = LocalSoftwareKeyboardController.current
  var showApiKey by remember { mutableStateOf(false) }
  var activeDrawer by remember { mutableStateOf(VaultUtilityDrawer.NONE) }

  val isStrictLocked = strictState.isActiveNow
  val effectiveAdultChecked = isAdultBlockEnabled || isStrictLocked

  Scaffold(
    containerColor = MaterialTheme.colorScheme.background,
    contentWindowInsets = WindowInsets.safeDrawing,
  ) { innerPadding ->
    Box(
      modifier = Modifier.fillMaxSize().padding(innerPadding),
      contentAlignment = Alignment.TopCenter,
    ) {
      LazyColumn(
        modifier = Modifier.fillMaxSize().widthIn(max = 620.dp),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        // Header with immediate Lock button
        item {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = stringResource(R.string.vault_title),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
              )
              Text(
                text = stringResource(R.string.vault_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }

            FilledTonalButton(
              onClick = onLockVault,
              modifier = Modifier.minimumInteractiveComponentSize().testTag("vault_lock_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.Lock,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.size(6.dp))
              Text(text = stringResource(R.string.vault_lock_now))
            }
          }
        }

        // Only show Accessibility prompt when permission is missing
        if (!isAccessibilityEnabled) {
          item {
            BrowserGuardPermissionCard(
              onOpenAccessibilitySettings = onOpenAccessibilitySettings,
            )
          }
        }

        // Clean Focus Filter Toggle (primary guard card)
        item {
          Card(
            shape = MaterialTheme.shapes.large,
            colors =
              CardDefaults.cardColors(
                containerColor =
                  if (effectiveAdultChecked)
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                  else MaterialTheme.colorScheme.surface
              ),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth().testTag("adult_block_card"),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(18.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
              Icon(
                imageVector = if (isStrictLocked) Icons.Rounded.Lock else Icons.Rounded.VerifiedUser,
                contentDescription = null,
                tint =
                  if (effectiveAdultChecked) MaterialTheme.colorScheme.primary
                  else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(28.dp),
              )
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = stringResource(R.string.adult_block_title),
                  style = MaterialTheme.typography.titleMedium,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                  text =
                    when {
                      isStrictLocked ->
                        "Locked ON until ${formatDateTime(strictState.activeEndMillis)}"
                      isAdultBlockEnabled -> stringResource(R.string.adult_block_on)
                      else -> stringResource(R.string.adult_block_off)
                    },
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Switch(
                checked = effectiveAdultChecked,
                enabled = !isStrictLocked,
                onCheckedChange = onToggleAdultBlock,
                modifier = Modifier.testTag("adult_block_switch"),
              )
            }
          }
        }

        // Strict Mode Schedule Card (One-Time + Daily/Weekly)
        item {
          StrictScheduleCard(
            strictState = strictState,
            onSelectStartMillis = onSelectStrictStart,
            onSelectEndMillis = onSelectStrictEnd,
            onApplyPresetDuration = onApplyStrictPreset,
            onEnableOrUpdate = onEnableOrUpdateStrict,
            onCancelSchedule = onCancelStrict,
            onSaveRecurringSchedule = onSaveRecurringSchedule,
            onToggleRecurringSchedule = onToggleRecurringSchedule,
            onDeleteRecurringSchedule = onDeleteRecurringSchedule,
          )
        }

        // Compact Expandable Action Buttons & Drawers for API Key and Secret Code
        item {
          Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              val isApiOpen = activeDrawer == VaultUtilityDrawer.API_KEY
              val isCodeOpen = activeDrawer == VaultUtilityDrawer.SECRET_CODE

              OutlinedButton(
                onClick = {
                  activeDrawer =
                    if (isApiOpen) VaultUtilityDrawer.NONE else VaultUtilityDrawer.API_KEY
                },
                colors =
                  if (isApiOpen)
                    ButtonDefaults.outlinedButtonColors(
                      containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                    )
                  else ButtonDefaults.outlinedButtonColors(),
                modifier =
                  Modifier.weight(1f)
                    .minimumInteractiveComponentSize()
                    .testTag("toggle_api_key_drawer"),
              ) {
                Icon(
                  imageVector = Icons.Rounded.VpnKey,
                  contentDescription = null,
                  modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.size(6.dp))
                Text(text = "API Key", style = MaterialTheme.typography.labelMedium)
              }

              OutlinedButton(
                onClick = {
                  activeDrawer =
                    if (isCodeOpen) VaultUtilityDrawer.NONE else VaultUtilityDrawer.SECRET_CODE
                },
                colors =
                  if (isCodeOpen)
                    ButtonDefaults.outlinedButtonColors(
                      containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                    )
                  else ButtonDefaults.outlinedButtonColors(),
                modifier =
                  Modifier.weight(1f)
                    .minimumInteractiveComponentSize()
                    .testTag("toggle_secret_code_drawer"),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Key,
                  contentDescription = null,
                  modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.size(6.dp))
                Text(text = "Secret Code", style = MaterialTheme.typography.labelMedium)
              }
            }

            AnimatedVisibility(visible = activeDrawer == VaultUtilityDrawer.API_KEY) {
              Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Column(
                  modifier = Modifier.fillMaxWidth().padding(18.dp),
                  verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  Text(
                    text = stringResource(R.string.hidden_api_key_heading),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                  Text(
                    text = stringResource(R.string.hidden_api_key_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                  Text(
                    text =
                      if (currentApiKey.isNotBlank()) "Active key: ${maskApiKey(currentApiKey)}"
                      else "Active key: Not configured",
                    style = MaterialTheme.typography.labelMedium,
                    color =
                      if (currentApiKey.isNotBlank()) MaterialTheme.colorScheme.primary
                      else MaterialTheme.colorScheme.error,
                    modifier = Modifier.testTag("hidden_api_key_status"),
                  )
                  OutlinedTextField(
                    value = apiKeyInput,
                    onValueChange = onApiKeyInputChange,
                    placeholder = { Text(stringResource(R.string.api_key_placeholder)) },
                    singleLine = true,
                    visualTransformation =
                      if (showApiKey) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                      IconButton(
                        onClick = { showApiKey = !showApiKey },
                        modifier = Modifier.minimumInteractiveComponentSize(),
                      ) {
                        Icon(
                          imageVector =
                            if (showApiKey) Icons.Rounded.VisibilityOff
                            else Icons.Rounded.Visibility,
                          contentDescription = if (showApiKey) "Hide API key" else "Show API key",
                        )
                      }
                    },
                    textStyle = MaterialTheme.typography.labelMedium,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions =
                      KeyboardActions(
                        onDone = {
                          keyboardController?.hide()
                          onSaveApiKey()
                        }
                      ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("hidden_api_key_input"),
                  )
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                  ) {
                    Button(
                      onClick = {
                        keyboardController?.hide()
                        onSaveApiKey()
                      },
                      modifier =
                        Modifier.weight(1f)
                          .minimumInteractiveComponentSize()
                          .testTag("hidden_save_api_key_button"),
                    ) {
                      Text(text = stringResource(R.string.save_key_button))
                    }
                    if (currentApiKey.isNotBlank()) {
                      OutlinedButton(
                        onClick = {
                          keyboardController?.hide()
                          onClearApiKey()
                        },
                        modifier =
                          Modifier.minimumInteractiveComponentSize()
                            .testTag("hidden_clear_api_key_button"),
                      ) {
                        Text(text = stringResource(R.string.clear_key_button))
                      }
                    }
                  }
                  if (apiKeyFeedback != null) {
                    Text(
                      text = apiKeyFeedback,
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.primary,
                      modifier = Modifier.testTag("hidden_api_key_feedback"),
                    )
                  }
                }
              }
            }

            AnimatedVisibility(visible = activeDrawer == VaultUtilityDrawer.SECRET_CODE) {
              Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Column(
                  modifier = Modifier.fillMaxWidth().padding(18.dp),
                  verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  Text(
                    text = stringResource(R.string.secret_code_heading),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                  Text(
                    text = stringResource(R.string.secret_code_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    OutlinedTextField(
                      value = newSecretCode,
                      onValueChange = onNewSecretCodeChange,
                      placeholder = { Text(stringResource(R.string.new_code_placeholder)) },
                      singleLine = true,
                      textStyle = MaterialTheme.typography.labelMedium,
                      shape = RoundedCornerShape(14.dp),
                      modifier = Modifier.weight(1f).testTag("new_secret_code_input"),
                    )
                    FilledTonalButton(
                      onClick = {
                        keyboardController?.hide()
                        onUpdateSecretCode()
                      },
                      modifier =
                        Modifier.minimumInteractiveComponentSize()
                          .testTag("update_secret_code_button"),
                    ) {
                      Text(text = stringResource(R.string.update_code_button))
                    }
                  }
                  if (codeFeedback != null) {
                    Text(
                      text = codeFeedback,
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.primary,
                    )
                  }
                }
              }
            }
          }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
      }
    }
  }
}

private fun maskApiKey(key: String): String {
  val trimmed = key.trim()
  if (trimmed.length <= 8) return "••••••••"
  return "${trimmed.take(4)}••••${trimmed.takeLast(4)}"
}

@Composable
private fun BrowserGuardPermissionCard(
  onOpenAccessibilitySettings: () -> Unit,
) {
  Card(
    shape = MaterialTheme.shapes.large,
    colors =
      CardDefaults.cardColors(
        containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f)
      ),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.65f)),
    modifier = Modifier.fillMaxWidth().testTag("accessibility_permission_card"),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.WarningAmber,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.error,
        )
        Text(
          text = stringResource(R.string.accessibility_card_title),
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )
      }

      Text(
        text = stringResource(R.string.accessibility_needed),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      Text(
        text =
          "In Settings, open Installed apps / Downloaded services and enable “${stringResource(R.string.accessibility_service_label)}”.",
        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
        color = MaterialTheme.colorScheme.onSurface,
      )

      Text(
        text = stringResource(R.string.accessibility_update_note),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      Button(
        onClick = onOpenAccessibilitySettings,
        modifier =
          Modifier.minimumInteractiveComponentSize().testTag("open_accessibility_button"),
      ) {
        Text(text = stringResource(R.string.open_accessibility_settings))
      }
    }
  }
}
