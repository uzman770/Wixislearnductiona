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

  @Test
  fun blocksSystemUiShortcutDialogForLinkGuard_butAllowsNormalVolumePanel() {
    assertTrue(
      TamperGuardMatcher.isTamperScreen(
        pkg = "com.android.systemui",
        visibleTexts =
          listOf(
            "Quick Meaning Link Guard",
            "Turn off Quick Meaning Link Guard shortcut?",
            "Cancel",
            "Turn off",
          ),
        hasSwitchWidget = false,
      )
    )

    assertTrue(
      TamperGuardMatcher.isTamperScreen(
        pkg = "android",
        visibleTexts =
          listOf(
            "Accessibility shortcut",
            "Quick Meaning Link Guard",
            "Hold Volume Up and Down for 3 seconds",
          ),
        hasSwitchWidget = false,
      )
    )

    assertFalse(
      TamperGuardMatcher.isTamperScreen(
        pkg = "com.android.systemui",
        visibleTexts = listOf("Media volume", "Ring", "Alarm", "Turn off"),
        hasSwitchWidget = false,
      )
    )
  }

  @Test
  fun blocksPackageInstallerUpdateAndInstallPromptsForQuickMeaning_butAllowsOtherApps() {
    assertTrue(
      TamperGuardMatcher.isTamperScreen(
        pkg = "com.google.android.packageinstaller",
        visibleTexts = listOf("Quick Meaning", "Do you want to update this app?", "Cancel", "Update"),
        hasSwitchWidget = false,
      )
    )

    assertTrue(
      TamperGuardMatcher.isTamperScreen(
        pkg = "com.samsung.android.packageinstaller",
        visibleTexts = listOf("Quick Meaning", "Install", "Cancel"),
        hasSwitchWidget = false,
      )
    )

    assertFalse(
      TamperGuardMatcher.isTamperScreen(
        pkg = "com.google.android.packageinstaller",
        visibleTexts = listOf("Calculator", "Do you want to update this app?", "Cancel", "Update"),
        hasSwitchWidget = false,
      )
    )
  }
}
