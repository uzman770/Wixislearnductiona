package com.example

import com.example.domain.TamperGuardMatcher
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TamperGuardMatcherTest {

  @Test
  fun blocksPackageInstallerUninstallPromptForQuickMeaning() {
    assertTrue(
      TamperGuardMatcher.isTamperScreen(
        pkg = "com.google.android.packageinstaller",
        visibleTexts = listOf("Quick Meaning", "Do you want to uninstall this app?", "Cancel", "OK"),
        hasSwitchWidget = false,
      )
    )
  }

  @Test
  fun doesNotBlockPackageInstallerForOtherApps() {
    assertFalse(
      TamperGuardMatcher.isTamperScreen(
        pkg = "com.google.android.packageinstaller",
        visibleTexts = listOf("Calculator", "Do you want to uninstall this app?", "Cancel", "OK"),
        hasSwitchWidget = false,
      )
    )
  }

  @Test
  fun blocksAppInfoScreenForQuickMeaning() {
    assertTrue(
      TamperGuardMatcher.isTamperScreen(
        pkg = "com.android.settings",
        visibleTexts = listOf("App info", "Quick Meaning", "Open", "Uninstall", "Force stop", "Permissions"),
        hasSwitchWidget = false,
      )
    )
  }

  @Test
  fun doesNotBlockScrollingAllAppsListContainingQuickMeaning() {
    assertFalse(
      TamperGuardMatcher.isTamperScreen(
        pkg = "com.android.settings",
        visibleTexts = listOf("All apps", "Chrome", "Messages", "Quick Meaning", "Settings", "YouTube"),
        hasSwitchWidget = false,
      )
    )
  }

  @Test
  fun blocksAccessibilityDetailToggleAndTurnOffConfirmation() {
    assertTrue(
      TamperGuardMatcher.isTamperScreen(
        pkg = "com.android.settings",
        visibleTexts =
          listOf(
            "Quick Meaning Link Guard",
            "Use Quick Meaning Link Guard",
            "Quick Meaning Link Guard shortcut",
          ),
        hasSwitchWidget = true,
      )
    )

    assertTrue(
      TamperGuardMatcher.isTamperScreen(
        pkg = "com.android.settings",
        visibleTexts = listOf("Turn off Quick Meaning Link Guard?", "Cancel", "Stop"),
        hasSwitchWidget = false,
      )
    )
  }

  @Test
  fun doesNotBlockNormalWifiSettings() {
    assertFalse(
      TamperGuardMatcher.isTamperScreen(
        pkg = "com.android.settings",
        visibleTexts = listOf("Internet", "Wi-Fi", "Use Wi-Fi", "Saved networks"),
        hasSwitchWidget = true,
      )
    )
  }
}
