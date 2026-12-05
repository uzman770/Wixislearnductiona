package com.example.domain

object TamperGuardMatcher {

  private val SETTINGS_AND_INSTALLER_PACKAGES =
    setOf(
      "com.android.settings",
      "com.google.android.packageinstaller",
      "com.android.packageinstaller",
      "com.samsung.android.packageinstaller",
      "com.miui.securitycenter",
      "com.miui.packageinstaller",
      "com.oplus.appdetail",
      "com.coloros.safecenter",
    )

  private val SYSTEM_DIALOG_PACKAGES = setOf("android", "com.android.systemui")

  fun isProtectedSystemPackage(pkg: String): Boolean {
    if (SETTINGS_AND_INSTALLER_PACKAGES.contains(pkg)) return true
    if (SYSTEM_DIALOG_PACKAGES.contains(pkg)) return true
    val lower = pkg.lowercase()
    return lower.contains("packageinstaller") || lower == "com.android.settings"
  }

  fun isTamperScreen(pkg: String, visibleTexts: List<String>, hasSwitchWidget: Boolean): Boolean {
    if (!isProtectedSystemPackage(pkg) || visibleTexts.isEmpty()) return false

    val normalized = visibleTexts.map { it.trim().lowercase() }.filter { it.isNotEmpty() }
    val joined = normalized.joinToString(" | ")

    // 0. SystemUI / Android OS confirmation dialog for Accessibility shortcut / turning off Link Guard
    if (SYSTEM_DIALOG_PACKAGES.contains(pkg)) {
      val mentionsThisService =
        joined.contains("quick meaning") || joined.contains("link guard")
      val mentionsShortcutOrTurnOff =
        joined.contains("shortcut") ||
          joined.contains("turn off") ||
          joined.contains("stop") ||
          joined.contains("disable") ||
          joined.contains("accessibility")
      return mentionsThisService && mentionsShortcutOrTurnOff
    }

    // 1. Package Installer uninstall confirmation dialog for Quick Meaning
    if (pkg.lowercase().contains("packageinstaller")) {
      val mentionsApp = joined.contains("quick meaning")
      val mentionsUninstall =
        joined.contains("uninstall") ||
          joined.contains("remove") ||
          joined.contains("delete")
      if (mentionsApp && mentionsUninstall) return true
    }

    // 2. App Info / Force Stop / Uninstall / Restricted Settings / Device Admin screen for Quick Meaning
    val mentionsQuickMeaning =
      normalized.any { it == "quick meaning" || it.contains("quick meaning") }
    if (mentionsQuickMeaning) {
      val isAppInfoOrAdminScreen =
        normalized.any {
          it == "uninstall" ||
            it == "force stop" ||
            it == "app info" ||
            it.contains("uninstall quick meaning") ||
            it.contains("do you want to uninstall") ||
            it.contains("allow restricted settings") ||
            it.contains("deactivate") ||
            it.contains("device admin") ||
            it.contains("remove active admin")
        }
      if (isAppInfoOrAdminScreen) return true
    }

    // 3. Accessibility service detail toggle or disable-confirmation dialog for Quick Meaning Link Guard
    val mentionsServiceLabel =
      normalized.any { it.contains("quick meaning link guard") || it.contains("link guard") }
    if (mentionsServiceLabel) {
      val isServiceDetailScreen =
        (hasSwitchWidget && normalized.size <= 16) ||
          normalized.any {
            it.startsWith("use quick meaning") ||
              it.contains("monitors active browser address bars") ||
              it.contains("accessibility shortcut") ||
              it.contains("shortcut") ||
              it.contains("turn off") ||
              it == "stop" ||
              it.contains("full control of your device")
          }
      if (isServiceDetailScreen) return true
    }

    return false
  }
}
