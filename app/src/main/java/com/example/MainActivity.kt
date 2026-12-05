package com.example

import android.app.Application
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.service.UrlGuardAccessibilityService
import com.example.ui.DictionaryScreen
import com.example.ui.HiddenBlockerScreen
import com.example.ui.LexiViewModel
import com.example.ui.LexiViewModelFactory
import com.example.ui.theme.LexiQuickTheme

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      LexiQuickTheme {
        val context = LocalContext.current
        val app = context.applicationContext as Application
        val viewModel: LexiViewModel = viewModel(factory = LexiViewModelFactory(app))

        val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
        val dictionaryState by viewModel.dictionaryState.collectAsStateWithLifecycle()
        val apiKeyInput by viewModel.apiKeyInput.collectAsStateWithLifecycle()
        val apiKeyFeedback by viewModel.apiKeyFeedback.collectAsStateWithLifecycle()
        val currentApiKey by viewModel.currentApiKey.collectAsStateWithLifecycle()
        val isVaultUnlocked by viewModel.isVaultUnlocked.collectAsStateWithLifecycle()
        val isBlockerEnabled by viewModel.isBlockerEnabled.collectAsStateWithLifecycle()
        val isAdultBlockEnabled by viewModel.isAdultBlockEnabled.collectAsStateWithLifecycle()
        val isAccessibilityEnabled by viewModel.isAccessibilityEnabled.collectAsStateWithLifecycle()
        val isVolumeShortcutEnabled by
          viewModel.isVolumeShortcutEnabled.collectAsStateWithLifecycle()
        val strictState by viewModel.strictUiState.collectAsStateWithLifecycle()
        val blockedRules by viewModel.blockedRules.collectAsStateWithLifecycle()
        val ruleInput by viewModel.ruleInput.collectAsStateWithLifecycle()
        val ruleError by viewModel.ruleError.collectAsStateWithLifecycle()
        val newSecretCode by viewModel.newSecretCode.collectAsStateWithLifecycle()
        val codeFeedback by viewModel.codeFeedback.collectAsStateWithLifecycle()

        val lifecycleOwner = LocalLifecycleOwner.current
        DisposableEffect(lifecycleOwner) {
          val observer = LifecycleEventObserver { _, event ->
            when (event) {
              Lifecycle.Event.ON_RESUME -> {
                viewModel.refreshClock()
                viewModel.refreshAccessibilityStatus(
                  isEnabled = UrlGuardAccessibilityService.isServiceEnabled(context),
                  isVolumeShortcutEnabled =
                    UrlGuardAccessibilityService.isVolumeShortcutEnabled(context),
                )
              }
              Lifecycle.Event.ON_STOP -> {
                viewModel.lockVault()
              }
              else -> Unit
            }
          }
          lifecycleOwner.lifecycle.addObserver(observer)
          onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
        }

        Crossfade(targetState = isVaultUnlocked, label = "vault_switch") { unlocked ->
          if (!unlocked) {
            DictionaryScreen(
              searchQuery = searchQuery,
              uiState = dictionaryState,
              onQueryChange = viewModel::onSearchQueryChanged,
              onClearSearch = viewModel::clearSearch,
              onSubmitSearch = { override -> viewModel.submitSearch(overrideQuery = override) },
            )
          } else {
            HiddenBlockerScreen(
              isBlockerEnabled = isBlockerEnabled,
              isAdultBlockEnabled = isAdultBlockEnabled,
              isAccessibilityEnabled = isAccessibilityEnabled,
              isVolumeShortcutEnabled = isVolumeShortcutEnabled,
              strictState = strictState,
              blockedRules = blockedRules,
              ruleInput = ruleInput,
              ruleError = ruleError,
              newSecretCode = newSecretCode,
              codeFeedback = codeFeedback,
              currentApiKey = currentApiKey,
              apiKeyInput = apiKeyInput,
              apiKeyFeedback = apiKeyFeedback,
              onToggleBlocker = viewModel::setBlockerEnabled,
              onToggleAdultBlock = viewModel::setAdultBlockEnabled,
              onSelectStrictStart = viewModel::setDraftStartMillis,
              onSelectStrictEnd = viewModel::setDraftEndMillis,
              onApplyStrictPreset = viewModel::applyStrictPreset,
              onEnableOrUpdateStrict = viewModel::enableOrUpdateStrictSchedule,
              onCancelStrict = viewModel::cancelStrictSchedule,
              onOpenAccessibilitySettings = {
                UrlGuardAccessibilityService.openAccessibilitySettings(context)
              },
              onRuleInputChange = viewModel::onRuleInputChanged,
              onAddRule = viewModel::addBlockedRule,
              onToggleRule = viewModel::toggleRule,
              onDeleteRule = viewModel::deleteRule,
              onNewSecretCodeChange = viewModel::onNewSecretCodeChanged,
              onUpdateSecretCode = viewModel::updateSecretCode,
              onApiKeyInputChange = viewModel::onApiKeyInputChanged,
              onSaveApiKey = viewModel::saveApiKey,
              onClearApiKey = viewModel::clearCustomApiKey,
              onLockVault = viewModel::lockVault,
            )
          }
        }
      }
    }
  }
}
