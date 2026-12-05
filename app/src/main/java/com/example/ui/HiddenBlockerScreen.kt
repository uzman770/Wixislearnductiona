package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.VpnKey
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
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
import com.example.domain.BlockedRule

private val PRESET_BLOCKED_URLS =
  listOf("youtube.com/shorts", "instagram.com", "tiktok.com", "reddit.com")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HiddenBlockerScreen(
  isBlockerEnabled: Boolean,
  isAdultBlockEnabled: Boolean,
  isAccessibilityEnabled: Boolean,
  isVolumeShortcutEnabled: Boolean,
  isDeviceAdminActive: Boolean,
  hasNotificationPermission: Boolean,
  strictState: StrictUiState,
  blockedRules: List<BlockedRule>,
  ruleInput: String,
  ruleError: String?,
  newSecretCode: String,
  codeFeedback: String?,
  currentApiKey: String,
  apiKeyInput: String,
  apiKeyFeedback: String?,
  onToggleBlocker: (Boolean) -> Unit,
  onToggleAdultBlock: (Boolean) -> Unit,
  onSelectStrictStart: (Long) -> Unit,
  onSelectStrictEnd: (Long) -> Unit,
  onApplyStrictPreset: (Long) -> Unit,
  onEnableOrUpdateStrict: () -> Unit,
  onCancelStrict: () -> Unit,
  onOpenAccessibilitySettings: () -> Unit,
  onEnableDeviceAdmin: () -> Unit,
  onDisableDeviceAdmin: () -> Unit,
  onRequestNotificationPermission: () -> Unit,
  onRuleInputChange: (String) -> Unit,
  onAddRule: (String?) -> Unit,
  onToggleRule: (Int, Boolean) -> Unit,
  onDeleteRule: (Int) -> Unit,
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
  val isStrictLocked = strictState.isActiveNow
  val effectiveBlockerChecked = isBlockerEnabled || isStrictLocked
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

        // Priority Accessibility prompt at the very top when turned off (e.g., after an APK update)
        if (!isAccessibilityEnabled) {
          item {
            BrowserGuardPermissionCard(
              isAccessibilityEnabled = false,
              isVolumeShortcutEnabled = isVolumeShortcutEnabled,
              isStrictLocked = isStrictLocked,
              hasNotificationPermission = hasNotificationPermission,
              onOpenAccessibilitySettings = onOpenAccessibilitySettings,
              onRequestNotificationPermission = onRequestNotificationPermission,
            )
          }
        }

        // Master URL Guard Toggle (locked ON during active Strict Mode)
        item {
          Card(
            shape = MaterialTheme.shapes.large,
            colors =
              CardDefaults.cardColors(
                containerColor =
                  if (effectiveBlockerChecked)
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                  else MaterialTheme.colorScheme.surface
              ),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(18.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
              Icon(
                imageVector = if (isStrictLocked) Icons.Rounded.Lock else Icons.Rounded.Shield,
                contentDescription = null,
                tint =
                  if (effectiveBlockerChecked) MaterialTheme.colorScheme.primary
                  else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(28.dp),
              )
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = stringResource(R.string.guard_toggle_title),
                  style = MaterialTheme.typography.titleMedium,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                  text =
                    when {
                      isStrictLocked ->
                        "Locked ON until ${formatDateTime(strictState.activeEndMillis)}"
                      isBlockerEnabled -> stringResource(R.string.guard_toggle_on)
                      else -> stringResource(R.string.guard_toggle_off)
                    },
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Switch(
                checked = effectiveBlockerChecked,
                enabled = !isStrictLocked,
                onCheckedChange = onToggleBlocker,
                modifier = Modifier.testTag("guard_master_switch"),
              )
            }
          }
        }

        // Built-in Block Adult Content Master Toggle (locked ON during active Strict Mode)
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

        // Strict Mode Schedule Card
        item {
          StrictScheduleCard(
            strictState = strictState,
            onSelectStartMillis = onSelectStrictStart,
            onSelectEndMillis = onSelectStrictEnd,
            onApplyPresetDuration = onApplyStrictPreset,
            onEnableOrUpdate = onEnableOrUpdateStrict,
            onCancelSchedule = onCancelStrict,
          )
        }

        // Accessibility Browser Guard Permission Card (shown here when already enabled)
        if (isAccessibilityEnabled) {
          item {
            BrowserGuardPermissionCard(
              isAccessibilityEnabled = true,
              isVolumeShortcutEnabled = isVolumeShortcutEnabled,
              isStrictLocked = isStrictLocked,
              hasNotificationPermission = hasNotificationPermission,
              onOpenAccessibilitySettings = onOpenAccessibilitySettings,
              onRequestNotificationPermission = onRequestNotificationPermission,
            )
          }
        }

        // OS Uninstall Lock (Device Admin) Card — persists across APK updates
        item {
          UninstallLockCard(
            isDeviceAdminActive = isDeviceAdminActive,
            isStrictLocked = isStrictLocked,
            activeEndMillis = strictState.activeEndMillis,
            onEnableDeviceAdmin = onEnableDeviceAdmin,
            onDisableDeviceAdmin = onDisableDeviceAdmin,
          )
        }

        // Add URL Rule Card
        item {
          Card(
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(18.dp),
              verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Text(
                text = stringResource(R.string.add_url_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
              )

              OutlinedTextField(
                value = ruleInput,
                onValueChange = onRuleInputChange,
                placeholder = {
                  Text(
                    text = stringResource(R.string.add_url_placeholder),
                    style = MaterialTheme.typography.bodyMedium,
                  )
                },
                leadingIcon = {
                  Icon(imageVector = Icons.Rounded.Language, contentDescription = null)
                },
                singleLine = true,
                isError = ruleError != null,
                supportingText = ruleError?.let { err -> { Text(err) } },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions =
                  KeyboardActions(
                    onDone = {
                      keyboardController?.hide()
                      onAddRule(null)
                    }
                  ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("blocked_url_input"),
              )

              Button(
                onClick = {
                  keyboardController?.hide()
                  onAddRule(null)
                },
                modifier =
                  Modifier.fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("add_url_button"),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Add,
                  contentDescription = null,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.size(6.dp))
                Text(text = stringResource(R.string.add_url_button))
              }

              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                PRESET_BLOCKED_URLS.forEach { preset ->
                  SuggestionChip(
                    onClick = { onAddRule(preset) },
                    label = { Text("+ $preset", style = MaterialTheme.typography.bodySmall) },
                  )
                }
              }
            }
          }
        }

        // Blocked Rules List Header
        item {
          Text(
            text = "${stringResource(R.string.blocked_list_heading)} (${blockedRules.size})",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
          )
        }

        if (blockedRules.isEmpty()) {
          item {
            Surface(
              shape = MaterialTheme.shapes.medium,
              color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text(
                text = stringResource(R.string.blocked_list_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(18.dp),
              )
            }
          }
        } else {
          items(items = blockedRules, key = { it.id }) { rule ->
            BlockedRuleRow(
              rule = rule,
              isStrictLocked = isStrictLocked,
              onToggle = { enabled -> onToggleRule(rule.id, enabled) },
              onDelete = { onDeleteRule(rule.id) },
            )
          }
        }

        // Groq API Key Editor Card inside Hidden Space
        item {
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
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(
                  imageVector = Icons.Rounded.VpnKey,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                )
                Text(
                  text = stringResource(R.string.hidden_api_key_heading),
                  style = MaterialTheme.typography.titleMedium,
                  color = MaterialTheme.colorScheme.onSurface,
                )
              }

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

        // Secret Code Editor Card
        item {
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
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Key,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                )
                Text(
                  text = stringResource(R.string.secret_code_heading),
                  style = MaterialTheme.typography.titleMedium,
                  color = MaterialTheme.colorScheme.onSurface,
                )
              }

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
private fun BlockedRuleRow(
  rule: BlockedRule,
  isStrictLocked: Boolean,
  onToggle: (Boolean) -> Unit,
  onDelete: () -> Unit,
) {
  Surface(
    shape = MaterialTheme.shapes.medium,
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = Modifier.fillMaxWidth().testTag("blocked_rule_${rule.pattern}"),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = rule.pattern,
          style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
          color =
            if (rule.isEnabled) MaterialTheme.colorScheme.onSurface
            else MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
          text =
            when {
              isStrictLocked && rule.isEnabled -> "Locked blocked"
              rule.isEnabled -> "Blocked"
              else -> "Paused"
            },
          style = MaterialTheme.typography.bodySmall,
          color =
            if (rule.isEnabled) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      Switch(
        checked = rule.isEnabled,
        enabled = !(isStrictLocked && rule.isEnabled),
        onCheckedChange = onToggle,
        modifier = Modifier.testTag("toggle_rule_${rule.pattern}"),
      )

      if (isStrictLocked) {
        Box(
          modifier = Modifier.minimumInteractiveComponentSize(),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Rounded.Lock,
            contentDescription = "Rule locked by Strict Mode",
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp),
          )
        }
      } else {
        IconButton(
          onClick = onDelete,
          modifier = Modifier.minimumInteractiveComponentSize().testTag("delete_rule_${rule.pattern}"),
        ) {
          Icon(
            imageVector = Icons.Rounded.DeleteOutline,
            contentDescription = "Delete ${rule.pattern}",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BrowserGuardPermissionCard(
  isAccessibilityEnabled: Boolean,
  isVolumeShortcutEnabled: Boolean,
  isStrictLocked: Boolean,
  hasNotificationPermission: Boolean,
  onOpenAccessibilitySettings: () -> Unit,
  onRequestNotificationPermission: () -> Unit,
) {
  Card(
    shape = MaterialTheme.shapes.large,
    colors =
      CardDefaults.cardColors(
        containerColor =
          if (isAccessibilityEnabled) MaterialTheme.colorScheme.surface
          else MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f)
      ),
    border =
      BorderStroke(
        1.dp,
        if (isAccessibilityEnabled) MaterialTheme.colorScheme.outlineVariant
        else MaterialTheme.colorScheme.error.copy(alpha = 0.65f),
      ),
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
          imageVector =
            if (isAccessibilityEnabled) Icons.Rounded.CheckCircle
            else Icons.Rounded.WarningAmber,
          contentDescription = null,
          tint =
            if (isAccessibilityEnabled) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.error,
        )
        Text(
          text = stringResource(R.string.accessibility_card_title),
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )
      }

      Text(
        text =
          if (isAccessibilityEnabled) stringResource(R.string.accessibility_granted)
          else stringResource(R.string.accessibility_needed),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      if (!isAccessibilityEnabled) {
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
      } else if (isVolumeShortcutEnabled) {
        Text(
          text = stringResource(R.string.accessibility_shortcut_warning),
          style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
          color = MaterialTheme.colorScheme.error,
          modifier = Modifier.testTag("accessibility_shortcut_warning_text"),
        )
      } else {
        Text(
          text = stringResource(R.string.accessibility_shortcut_tip),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        if (!isAccessibilityEnabled) {
          Button(
            onClick = onOpenAccessibilitySettings,
            modifier =
              Modifier.minimumInteractiveComponentSize().testTag("open_accessibility_button"),
          ) {
            Text(text = stringResource(R.string.open_accessibility_settings))
          }
        } else if (isVolumeShortcutEnabled && !isStrictLocked) {
          OutlinedButton(
            onClick = onOpenAccessibilitySettings,
            modifier =
              Modifier.minimumInteractiveComponentSize()
                .testTag("open_accessibility_shortcut_settings_button"),
          ) {
            Text(text = stringResource(R.string.open_accessibility_settings))
          }
        }

        if (!hasNotificationPermission) {
          OutlinedButton(
            onClick = onRequestNotificationPermission,
            modifier =
              Modifier.minimumInteractiveComponentSize().testTag("enable_update_alerts_button"),
          ) {
            Text(text = stringResource(R.string.enable_update_alerts))
          }
        }
      }
    }
  }
}

@Composable
private fun UninstallLockCard(
  isDeviceAdminActive: Boolean,
  isStrictLocked: Boolean,
  activeEndMillis: Long,
  onEnableDeviceAdmin: () -> Unit,
  onDisableDeviceAdmin: () -> Unit,
) {
  Card(
    shape = MaterialTheme.shapes.large,
    colors =
      CardDefaults.cardColors(
        containerColor =
          if (isDeviceAdminActive) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
          else MaterialTheme.colorScheme.surface
      ),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = Modifier.fillMaxWidth().testTag("uninstall_lock_card"),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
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
            imageVector =
              if (isDeviceAdminActive) Icons.Rounded.Lock else Icons.Rounded.Shield,
            contentDescription = null,
            tint =
              if (isDeviceAdminActive) MaterialTheme.colorScheme.primary
              else MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Text(
            text = stringResource(R.string.uninstall_lock_title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
        }

        Surface(
          shape = RoundedCornerShape(8.dp),
          color =
            if (isDeviceAdminActive) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.surfaceVariant,
        ) {
          Text(
            text = if (isDeviceAdminActive) "ACTIVE" else "OFF",
            style = MaterialTheme.typography.labelSmall,
            color =
              if (isDeviceAdminActive) MaterialTheme.colorScheme.onPrimary
              else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
          )
        }
      }

      Text(
        text =
          when {
            isDeviceAdminActive && isStrictLocked ->
              "Locked ON until ${formatDateTime(activeEndMillis)} — blocks uninstalling even after app updates."
            isDeviceAdminActive -> stringResource(R.string.uninstall_lock_active)
            else -> stringResource(R.string.uninstall_lock_off)
          },
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      if (!isDeviceAdminActive) {
        Button(
          onClick = onEnableDeviceAdmin,
          modifier =
            Modifier.minimumInteractiveComponentSize().testTag("enable_uninstall_lock_button"),
        ) {
          Text(text = stringResource(R.string.uninstall_lock_enable_btn))
        }
      } else if (!isStrictLocked) {
        OutlinedButton(
          onClick = onDisableDeviceAdmin,
          modifier =
            Modifier.minimumInteractiveComponentSize().testTag("disable_uninstall_lock_button"),
        ) {
          Text(text = stringResource(R.string.uninstall_lock_disable_btn))
        }
      }
    }
  }
}
