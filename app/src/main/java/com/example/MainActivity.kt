package com.example

import android.Manifest
import android.app.Application
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.service.StrictAdminReceiver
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
        val isDeviceAdminActive by viewModel.isDeviceAdminActive.collectAsStateWithLifecycle()
        val hasNotificationPermission by
          viewModel.hasNotificationPermission.collectAsStateWithLifecycle()
        val strictState by viewModel.strictUiState.collectAsStateWithLifecycle()
        val blockedRules by viewModel.blockedRules.collectAsStateWithLifecycle()
        val ruleInput by viewModel.ruleInput.collectAsStateWithLifecycle()
        val ruleError by viewModel.ruleError.collectAsStateWithLifecycle()
        val newSecretCode by viewModel.newSecretCode.collectAsStateWithLifecycle()
        val codeFeedback by viewModel.codeFeedback.collectAsStateWithLifecycle()

        val refreshPermissions = {
          viewModel.refreshSystemPermissions(
            isAccessibilityEnabled = UrlGuardAccessibilityService.isServiceEnabled(context),
            isVolumeShortcutEnabled =
              UrlGuardAccessibilityService.isVolumeShortcutEnabled(context),
            isDeviceAdminActive = StrictAdminReceiver.isAdminActive(context),
            hasNotificationPermission = hasPostNotificationsPermission(context),
          )
        }

        val adminLauncher =
          rememberLauncherForActivityResult(
            contract = ActivityResultContracts.StartActivityForResult()
          ) {
            refreshPermissions()
          }

        val notificationPermissionLauncher =
          rememberLauncherForActivityResult(
            contract = ActivityResultContracts.RequestPermission()
          ) {
            refreshPermissions()
          }

        val lifecycleOwner = LocalLifecycleOwner.current
        DisposableEffect(lifecycleOwner) {
          val observer = LifecycleEventObserver { _, event ->
            when (event) {
              Lifecycle.Event.ON_RESUME -> {
                viewModel.refreshClock()
                refreshPermissions()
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
              isDeviceAdminActive = isDeviceAdminActive,
              hasNotificationPermission = hasNotificationPermission,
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
              onEnableDeviceAdmin = {
                adminLauncher.launch(StrictAdminReceiver.createEnableAdminIntent(context))
              },
              onDisableDeviceAdmin = {
                StrictAdminReceiver.disableAdmin(context)
                refreshPermissions()
              },
              onRequestNotificationPermission = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                  notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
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

private fun hasPostNotificationsPermission(context: Context): Boolean {
  return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
      PackageManager.PERMISSION_GRANTED
  } else {
    true
  }
}
