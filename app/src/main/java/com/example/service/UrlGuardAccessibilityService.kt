package com.example.service

import android.accessibilityservice.AccessibilityService
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.text.TextUtils
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.example.data.local.LexiDatabase
import com.example.data.local.VaultPreferences
import com.example.domain.StrictModeConfig
import com.example.domain.TamperGuardMatcher
import com.example.domain.UrlRuleMatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class UrlGuardAccessibilityService : AccessibilityService() {

  private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
  private val mainHandler = Handler(Looper.getMainLooper())

  @Volatile private var isBlockerEnabled: Boolean = true
  @Volatile private var strictModeConfig: StrictModeConfig = StrictModeConfig()
  @Volatile private var enabledPatterns: List<String> = emptyList()
  @Volatile private var lastBlockTimestamp: Long = 0L

  override fun onServiceConnected() {
    super.onServiceConnected()
    val db = LexiDatabase.getInstance(applicationContext)
    val prefs = VaultPreferences(applicationContext)

    serviceScope.launch {
      prefs.isBlockerEnabled.collectLatest { enabled -> isBlockerEnabled = enabled }
    }
    serviceScope.launch {
      prefs.strictModeConfig.collectLatest { config -> strictModeConfig = config }
    }
    serviceScope.launch {
      db.blockedRuleDao().getEnabledRulesFlow().collectLatest { rules ->
        enabledPatterns = rules.map { it.pattern }
      }
    }
  }

  override fun onAccessibilityEvent(event: AccessibilityEvent?) {
    if (event == null) return
    val now = System.currentTimeMillis()
    val isStrictActive = strictModeConfig.isActiveAt(now)
    val effectiveBlocking = isBlockerEnabled || isStrictActive
    if (!effectiveBlocking) return

    val pkg = event.packageName?.toString() ?: return
    if (pkg == packageName) return

    val root = rootInActiveWindow ?: return

    // 1. Settings & Uninstall tamper guard while Strict Mode is active
    if (isStrictActive && TamperGuardMatcher.isProtectedSystemPackage(pkg)) {
      val (texts, hasSwitch) = collectScreenTextsAndSwitch(root)
      if (TamperGuardMatcher.isTamperScreen(pkg, texts, hasSwitch)) {
        triggerBlockExit(now) {
          val postBackRoot = rootInActiveWindow ?: return@triggerBlockExit false
          val (postTexts, postHasSwitch) = collectScreenTextsAndSwitch(postBackRoot)
          TamperGuardMatcher.isTamperScreen(pkg, postTexts, postHasSwitch)
        }
        return
      }
    }

    // 2. Browser URL blocking
    val patterns = enabledPatterns
    if (patterns.isEmpty()) return
    if (!isBrowserOrWebContainer(pkg)) return

    val detectedUrl = findActiveUrlText(root, pkg) ?: return
    val matched = patterns.any { pattern -> UrlRuleMatcher.matchesBrowserText(detectedUrl, pattern) }
    if (!matched) return

    triggerBlockExit(now) {
      val postBackRoot = rootInActiveWindow ?: return@triggerBlockExit false
      val stillOnBlocked = findActiveUrlText(postBackRoot, pkg)
      stillOnBlocked != null &&
        patterns.any { pattern -> UrlRuleMatcher.matchesBrowserText(stillOnBlocked, pattern) }
    }
  }

  private fun triggerBlockExit(now: Long, stillBlockedCheck: () -> Boolean) {
    if (now - lastBlockTimestamp < BLOCK_DEBOUNCE_MS) return
    lastBlockTimestamp = now

    performGlobalAction(GLOBAL_ACTION_BACK)
    mainHandler.postDelayed(
      {
        if (stillBlockedCheck()) {
          performGlobalAction(GLOBAL_ACTION_HOME)
        }
      },
      240L,
    )
  }

  private fun collectScreenTextsAndSwitch(root: AccessibilityNodeInfo): Pair<List<String>, Boolean> {
    val texts = ArrayList<String>(24)
    var hasSwitch = false
    val stack = ArrayDeque<AccessibilityNodeInfo>()
    stack.add(root)
    var visited = 0
    while (stack.isNotEmpty() && visited < MAX_NODES_TRAVERSAL) {
      val node = stack.removeFirst()
      visited++
      val cls = node.className?.toString()?.lowercase() ?: ""
      if (cls.contains("switch")) {
        hasSwitch = true
      }
      node.text?.toString()?.trim()?.takeIf { it.isNotEmpty() }?.let { texts.add(it) }
      node.contentDescription?.toString()?.trim()?.takeIf { it.isNotEmpty() }?.let { texts.add(it) }
      for (i in 0 until node.childCount) {
        node.getChild(i)?.let { stack.add(it) }
      }
    }
    return texts to hasSwitch
  }

  override fun onInterrupt() = Unit

  override fun onDestroy() {
    mainHandler.removeCallbacksAndMessages(null)
    serviceScope.cancel()
    super.onDestroy()
  }

  private fun isBrowserOrWebContainer(pkg: String): Boolean {
    if (KNOWN_BROWSER_PACKAGES.contains(pkg)) return true
    val lower = pkg.lowercase()
    return lower.contains("browser") || lower.contains("chrome") || lower.contains("firefox")
  }

  private fun findActiveUrlText(root: AccessibilityNodeInfo, pkg: String): String? {
    val specificIds = BROWSER_URL_IDS[pkg]
    if (specificIds != null) {
      for (viewId in specificIds) {
        val nodes = root.findAccessibilityNodeInfosByViewId(viewId)
        for (node in nodes) {
          val text = node.text?.toString()
          if (!node.isFocused && !text.isNullOrBlank()) {
            return text
          }
        }
      }
    }

    // Generic fallback traversal for Chromium / Gecko / WebView URL bars
    val stack = ArrayDeque<AccessibilityNodeInfo>()
    stack.add(root)
    var visited = 0
    while (stack.isNotEmpty() && visited < MAX_NODES_TRAVERSAL) {
      val current = stack.removeFirst()
      visited++
      val viewId = current.viewIdResourceName?.lowercase() ?: ""
      if (
        !current.isFocused &&
          (viewId.contains("url_bar") ||
            viewId.contains("location_bar") ||
            viewId.contains("omnibar") ||
            viewId.contains("toolbar_url") ||
            viewId.endsWith(":id/url"))
      ) {
        val candidate = current.text?.toString()
        if (!candidate.isNullOrBlank()) return candidate
      }
      for (i in 0 until current.childCount) {
        current.getChild(i)?.let { stack.add(it) }
      }
    }
    return null
  }

  companion object {
    private const val BLOCK_DEBOUNCE_MS = 1000L
    private const val MAX_NODES_TRAVERSAL = 90

    private val KNOWN_BROWSER_PACKAGES =
      setOf(
        "com.android.chrome",
        "com.chrome.beta",
        "com.chrome.dev",
        "com.chrome.canary",
        "com.sec.android.app.sbrowser",
        "org.mozilla.firefox",
        "org.mozilla.firefox_beta",
        "org.mozilla.focus",
        "com.microsoft.emmx",
        "com.brave.browser",
        "com.opera.browser",
        "com.opera.mini.native",
        "com.duckduckgo.mobile.android",
        "com.vivaldi.browser",
        "com.kiwibrowser.browser",
      )

    private val BROWSER_URL_IDS =
      mapOf(
        "com.android.chrome" to listOf("com.android.chrome:id/url_bar"),
        "com.chrome.beta" to listOf("com.chrome.beta:id/url_bar"),
        "com.chrome.dev" to listOf("com.chrome.dev:id/url_bar"),
        "com.chrome.canary" to listOf("com.chrome.canary:id/url_bar"),
        "com.brave.browser" to listOf("com.brave.browser:id/url_bar"),
        "com.microsoft.emmx" to listOf("com.microsoft.emmx:id/url_bar"),
        "com.opera.browser" to listOf("com.opera.browser:id/url_field"),
        "com.vivaldi.browser" to listOf("com.vivaldi.browser:id/url_bar"),
        "com.kiwibrowser.browser" to listOf("com.kiwibrowser.browser:id/url_bar"),
        "com.sec.android.app.sbrowser" to
          listOf("com.sec.android.app.sbrowser:id/location_bar_edit_text"),
        "org.mozilla.firefox" to
          listOf("org.mozilla.firefox:id/mozac_browser_toolbar_url_view"),
        "org.mozilla.focus" to listOf("org.mozilla.focus:id/mozac_browser_toolbar_url_view"),
        "com.duckduckgo.mobile.android" to
          listOf("com.duckduckgo.mobile.android:id/omnibarTextInput"),
      )

    fun isServiceEnabled(context: Context): Boolean {
      val expectedComponent = ComponentName(context, UrlGuardAccessibilityService::class.java)
      val enabledServicesSetting =
        Settings.Secure.getString(
          context.contentResolver,
          Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
        ) ?: return false

      val splitter = TextUtils.SimpleStringSplitter(':')
      splitter.setString(enabledServicesSetting)
      while (splitter.hasNext()) {
        val componentName = ComponentName.unflattenFromString(splitter.next())
        if (componentName == expectedComponent) return true
      }
      return false
    }

    fun openAccessibilitySettings(context: Context) {
      val intent =
        Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
          addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
      context.startActivity(intent)
    }
  }
}
