package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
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
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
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

private enum class VaultUtilityDrawer {
  NONE,
  API_KEY,
  SECRET_CODE,
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HiddenBlockerScreen(
  isBlockerEnabled: Boolean,
  isAdultBlockEnabled: Boolean,
  isAccessibilityEnabled: Boolean,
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
  var showCustomUrls by remember { mutableStateOf(false) }
  var activeDrawer by remember { mutableStateOf(VaultUtilityDrawer.NONE) }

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

        // Collapsible Custom URL Rules Section (Optional, collapsed by default)
        item {
          Card(
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(modifier = Modifier.fillMaxWidth()) {
              Row(
                modifier =
                  Modifier.fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clickable { showCustomUrls = !showCustomUrls }
                    .padding(horizontal = 18.dp, vertical = 14.dp)
                    .testTag("custom_urls_toggle_header"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Language,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                )
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = stringResource(R.string.custom_urls_section_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                  Text(
                    text =
                      if (blockedRules.isEmpty()) "Optional • Tap to add specific sites"
                      else "${blockedRules.size} rules • ${if (effectiveBlockerChecked) "Active" else "Paused"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                Icon(
                  imageVector =
                    if (showCustomUrls) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                  contentDescription =
                    if (showCustomUrls) "Collapse custom URLs" else "Expand custom URLs",
                  tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }

              AnimatedVisibility(visible = showCustomUrls) {
                Column(
                  modifier = Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, bottom = 18.dp),
                  verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                  HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                  // Custom URL Blocker Switch
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                  ) {
                    Icon(
                      imageVector = if (isStrictLocked) Icons.Rounded.Lock else Icons.Rounded.Shield,
                      contentDescription = null,
                      tint =
                        if (effectiveBlockerChecked) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                      modifier = Modifier.size(22.dp),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                      Text(
                        text = stringResource(R.string.guard_toggle_title),
                        style = MaterialTheme.typography.titleSmall,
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

                  Text(
                    text = stringResource(R.string.add_url_title),
                    style = MaterialTheme.typography.labelLarge,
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

                  Text(
                    text = "${stringResource(R.string.blocked_list_heading)} (${blockedRules.size})",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                  )

                  if (blockedRules.isEmpty()) {
                    Surface(
                      shape = MaterialTheme.shapes.medium,
                      color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                      modifier = Modifier.fillMaxWidth(),
                    ) {
                      Text(
                        text = stringResource(R.string.blocked_list_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(14.dp),
                      )
                    }
                  } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                      blockedRules.forEach { rule ->
                        BlockedRuleRow(
                          rule = rule,
                          isStrictLocked = isStrictLocked,
                          onToggle = { enabled -> onToggleRule(rule.id, enabled) },
                          onDelete = { onDeleteRule(rule.id) },
                        )
                      }
                    }
                  }
                }
              }
            }
          }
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
      modifier =
        Modifier.fillMaxWidth().padding(start = 16.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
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
          modifier =
            Modifier.minimumInteractiveComponentSize().testTag("delete_rule_${rule.pattern}"),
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
