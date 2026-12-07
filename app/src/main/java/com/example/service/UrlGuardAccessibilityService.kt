package com.example.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.text.TextUtils
import android.view.KeyEvent
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.example.data.local.LexiDatabase
import com.example.data.local.VaultPreferences
import com.example.domain.AdultContentMatcher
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
  private val keyLock = Any()

  @Volatile private var isBlockerEnabled: Boolean = true
  @Volatile private var isAdultBlockEnabled: Boolean = false
  @Volatile private var strictModeConfig: StrictModeConfig = StrictModeConfig()
  @Volatile private var enabledPatterns: List<String> = emptyList()
  @Volatile private var lastBrowserBlockTimestamp: Long = 0L
  @Volatile private var redirectInFlightUntil: Long = 0L
  @Volatile private var lastTamperBlockTimestamp: Long = 0L
  @Volatile private var isKeyFilterEnabled: Boolean = false
  @Volatile private var isServiceConnectedFlag: Boolean = false

  private var volumeUpDownAt: Long = 0L
  private var volumeDownDownAt: Long = 0L
  private val consumedComboKeyCodes = HashSet<Int>()

  override fun onServiceConnected() {
    super.onServiceConnected()
    isServiceConnectedFlag = true
    val db = LexiDatabase.getInstance(applicationContext)
    val prefs = VaultPreferences(applicationContext)

    syncKeyFilterFlag(strictModeConfig.isActiveAt(System.currentTimeMillis()))

    serviceScope.launch {
      prefs.isBlockerEnabled.collectLatest { enabled -> isBlockerEnabled = enabled }
    }
    serviceScope.launch {
      prefs.isAdultBlockEnabled.collectLatest { enabled -> isAdultBlockEnabled = enabled }
    }
    serviceScope.launch {
      prefs.strictModeConfig.collectLatest { config ->
        strictModeConfig = config
        syncKeyFilterFlag(config.isActiveAt(System.currentTimeMillis()))
      }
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
    syncKeyFilterFlag(isStrictActive)

    val effectiveCustomBlocking = isBlockerEnabled || isStrictActive
    val effectiveAdultBlocking = isAdultBlockEnabled || isStrictActive
    if (!effectiveCustomBlocking && !effectiveAdultBlocking) return

    val pkg = event.packageName?.toString() ?: return
    if (pkg == packageName) return

    val root = rootInActiveWindow ?: return

    // 1. Settings, Uninstall & Accessibility Shortcut tamper guard while Strict Mode is active
    if (isStrictActive && TamperGuardMatcher.isProtectedSystemPackage(pkg)) {
      val (texts, hasSwitch) = collectScreenTextsAndSwitch(root)
      if (TamperGuardMatcher.isTamperScreen(pkg, texts, hasSwitch)) {
        triggerTamperExit(now) {
          val postBackRoot = rootInActiveWindow ?: return@triggerTamperExit false
          val (postTexts, postHasSwitch) = collectScreenTextsAndSwitch(postBackRoot)
          TamperGuardMatcher.isTamperScreen(pkg, postTexts, postHasSwitch)
        }
        return
      }
    }

    // 2. Browser URL & Clean Focus Filter: redirect blocked tab in-place to REDIRECT_URL
    if (now < redirectInFlightUntil) return
    val patterns = if (effectiveCustomBlocking) enabledPatterns else emptyList()
    if (patterns.isEmpty() && !effectiveAdultBlocking) return
    if (!isBrowserOrWebContainer(pkg)) return

    val urlNode = findActiveUrlNode(root, pkg, allowFocused = true)
    val detectedUrl = urlNode?.text?.toString()
    if (isRedirectTargetUrl(detectedUrl)) {
      redirectInFlightUntil = 0L
      return
    }

    val pageTexts = if (effectiveAdultBlocking) collectBrowserPageTexts(root) else emptyList()
    if (!isCurrentBrowserPageBlocked(detectedUrl, pageTexts, patterns, effectiveAdultBlocking)) {
      return
    }

    val wasUrlBarFocused = urlNode?.isFocused == true
    triggerRedirectToUrl(now = now, pkg = pkg, dismissFocusedBar = wasUrlBarFocused) {
      val postRoot = rootInActiveWindow ?: return@triggerRedirectToUrl false
      val postUrl = findActiveUrlText(postRoot, pkg, allowFocused = true)
      if (isRedirectTargetUrl(postUrl)) return@triggerRedirectToUrl false

      val postStrict = strictModeConfig.isActiveAt(System.currentTimeMillis())
      val postCustom = isBlockerEnabled || postStrict
      val postAdult = isAdultBlockEnabled || postStrict
      val postPatterns = if (postCustom) enabledPatterns else emptyList()
      val postPageTexts = if (postAdult) collectBrowserPageTexts(postRoot) else emptyList()
      isCurrentBrowserPageBlocked(postUrl, postPageTexts, postPatterns, postAdult)
    }
  }

  private fun isRedirectTargetUrl(urlText: String?): Boolean {
    val lowered = urlText?.trim()?.lowercase() ?: return false
    return lowered.contains(REDIRECT_URL_MATCH_TOKEN)
  }

  private fun isCurrentBrowserPageBlocked(
    detectedUrl: String?,
    pageTexts: List<String>,
    patterns: List<String>,
    effectiveAdultBlocking: Boolean,
  ): Boolean {
    if (isRedirectTargetUrl(detectedUrl)) return false

    if (detectedUrl != null) {
      if (patterns.any { pattern -> UrlRuleMatcher.matchesBrowserText(detectedUrl, pattern) }) {
        return true
      }
      if (effectiveAdultBlocking && AdultContentMatcher.isAdultUrlOrQuery(detectedUrl)) {
        return true
      }
    }
    if (effectiveAdultBlocking && AdultContentMatcher.isAdultPageText(pageTexts)) {
      return true
    }
    return false
  }

  override fun onKeyEvent(event: KeyEvent?): Boolean {
    if (event == null) return false
    val now = System.currentTimeMillis()
    if (!strictModeConfig.isActiveAt(now)) {
      synchronized(keyLock) {
        volumeUpDownAt = 0L
        volumeDownDownAt = 0L
        consumedComboKeyCodes.clear()
      }
      return false
    }

    val keyCode = event.keyCode
    if (keyCode != KeyEvent.KEYCODE_VOLUME_UP && keyCode != KeyEvent.KEYCODE_VOLUME_DOWN) {
      return false
    }

    synchronized(keyLock) {
      if (volumeUpDownAt > 0L && now - volumeUpDownAt > VOLUME_HOLD_RESET_MS) {
        volumeUpDownAt = 0L
      }
      if (volumeDownDownAt > 0L && now - volumeDownDownAt > VOLUME_HOLD_RESET_MS) {
        volumeDownDownAt = 0L
      }

      return when (event.action) {
        KeyEvent.ACTION_DOWN -> {
          if (keyCode == KeyEvent.KEYCODE_VOLUME_UP) {
            if (volumeUpDownAt == 0L) volumeUpDownAt = now
            if (volumeDownDownAt > 0L) {
              consumedComboKeyCodes.add(keyCode)
              true
            } else {
              false
            }
          } else {
            if (volumeDownDownAt == 0L) volumeDownDownAt = now
            if (volumeUpDownAt > 0L) {
              consumedComboKeyCodes.add(keyCode)
              true
            } else {
              false
            }
          }
        }
        KeyEvent.ACTION_UP -> {
          if (keyCode == KeyEvent.KEYCODE_VOLUME_UP) {
            volumeUpDownAt = 0L
          } else {
            volumeDownDownAt = 0L
          }
          consumedComboKeyCodes.remove(keyCode)
        }
        else -> false
      }
    }
  }

  private fun syncKeyFilterFlag(shouldEnable: Boolean) {
    if (!isServiceConnectedFlag || isKeyFilterEnabled == shouldEnable) return
    mainHandler.post {
      if (!isServiceConnectedFlag || isKeyFilterEnabled == shouldEnable) return@post
      try {
        val info = serviceInfo ?: return@post
        val updatedFlags =
          if (shouldEnable) {
            info.flags or AccessibilityServiceInfo.FLAG_REQUEST_FILTER_KEY_EVENTS
          } else {
            info.flags and AccessibilityServiceInfo.FLAG_REQUEST_FILTER_KEY_EVENTS.inv()
          }
        if (info.flags != updatedFlags) {
          info.flags = updatedFlags
          serviceInfo = info
        }
        isKeyFilterEnabled = shouldEnable
      } catch (_: Exception) {
        // Ignore if service is mid-disconnect
      }
    }
  }

  private fun triggerRedirectToUrl(
    now: Long,
    pkg: String,
    dismissFocusedBar: Boolean,
    stillBlockedCheck: () -> Boolean,
  ) {
    if (now - lastBrowserBlockTimestamp < BLOCK_DEBOUNCE_MS) return
    lastBrowserBlockTimestamp = now
    redirectInFlightUntil = now + REDIRECT_IN_FLIGHT_MS

    if (dismissFocusedBar) {
      // Close the active omnibox/keyboard before launching the redirect URL
      performGlobalAction(GLOBAL_ACTION_BACK)
      mainHandler.postDelayed(
        {
          if (!openRedirectUrlInBrowser(pkg)) {
            performBackFallback(stillBlockedCheck)
          } else {
            scheduleRedirectVerification(stillBlockedCheck)
          }
        },
        120L,
      )
      return
    }

    if (!openRedirectUrlInBrowser(pkg)) {
      performBackFallback(stillBlockedCheck)
      return
    }
    scheduleRedirectVerification(stillBlockedCheck)
  }

  private fun scheduleRedirectVerification(stillBlockedCheck: () -> Boolean) {
    mainHandler.postDelayed(
      {
        redirectInFlightUntil = 0L
        if (stillBlockedCheck()) {
          performBackFallback(stillBlockedCheck)
        }
      },
      1_200L,
    )
  }

  private fun openRedirectUrlInBrowser(pkg: String): Boolean {
    val targetUri = Uri.parse(REDIRECT_URL)
    if (KNOWN_BROWSER_PACKAGES.contains(pkg) || isBrowserOrWebContainer(pkg)) {
      try {
        val targetedIntent =
          Intent(Intent.ACTION_VIEW, targetUri).apply {
            setPackage(pkg)
            putExtra("com.android.browser.application_id", packageName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
          }
        startActivity(targetedIntent)
        return true
      } catch (_: Exception) {
        // Fall through to generic browser VIEW intent
      }
    }

    return try {
      val genericIntent =
        Intent(Intent.ACTION_VIEW, targetUri).apply {
          putExtra("com.android.browser.application_id", packageName)
          addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
      startActivity(genericIntent)
      true
    } catch (_: Exception) {
      false
    }
  }

  private fun performBackFallback(stillBlockedCheck: () -> Boolean) {
    redirectInFlightUntil = 0L
    performGlobalAction(GLOBAL_ACTION_BACK)
    mainHandler.postDelayed(
      {
        if (stillBlockedCheck()) {
          performGlobalAction(GLOBAL_ACTION_BACK)
        }
      },
      320L,
    )
  }

  private fun triggerTamperExit(now: Long, stillBlockedCheck: () -> Boolean) {
    if (now - lastTamperBlockTimestamp < TAMPER_DEBOUNCE_MS) return
    lastTamperBlockTimestamp = now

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

  private fun collectBrowserPageTexts(root: AccessibilityNodeInfo): List<String> {
    val texts = ArrayList<String>(24)
    val stack = ArrayDeque<AccessibilityNodeInfo>()
    stack.add(root)
    var visited = 0
    while (stack.isNotEmpty() && visited < MAX_NODES_TRAVERSAL && texts.size < 28) {
      val node = stack.removeFirst()
      visited++
      if (!node.isFocused) {
        val text = node.text?.toString()?.trim()
        if (!text.isNullOrEmpty() && text.length in 3..120) {
          texts.add(text)
        }
        val desc = node.contentDescription?.toString()?.trim()
        if (!desc.isNullOrEmpty() && desc.length in 3..120) {
          texts.add(desc)
        }
      }
      for (i in 0 until node.childCount) {
        node.getChild(i)?.let { stack.add(it) }
      }
    }
    return texts
  }

  override fun onInterrupt() = Unit

  override fun onDestroy() {
    isServiceConnectedFlag = false
    mainHandler.removeCallbacksAndMessages(null)
    serviceScope.cancel()
    super.onDestroy()
  }

  private fun isBrowserOrWebContainer(pkg: String): Boolean {
    if (KNOWN_BROWSER_PACKAGES.contains(pkg)) return true
    val lower = pkg.lowercase()
    return lower.contains("browser") || lower.contains("chrome") || lower.contains("firefox")
  }

  private fun findActiveUrlText(
    root: AccessibilityNodeInfo,
    pkg: String,
    allowFocused: Boolean = false,
  ): String? {
    return findActiveUrlNode(root, pkg, allowFocused)?.text?.toString()
  }

  private fun findActiveUrlNode(
    root: AccessibilityNodeInfo,
    pkg: String,
    allowFocused: Boolean = false,
  ): AccessibilityNodeInfo? {
    val specificIds = BROWSER_URL_IDS[pkg]
    if (specificIds != null) {
      for (viewId in specificIds) {
        val nodes = root.findAccessibilityNodeInfosByViewId(viewId)
        for (node in nodes) {
          val text = node.text?.toString()
          if ((allowFocused || !node.isFocused) && !text.isNullOrBlank()) {
            return node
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
        (allowFocused || !current.isFocused) &&
          (viewId.contains("url_bar") ||
            viewId.contains("location_bar") ||
            viewId.contains("omnibar") ||
            viewId.contains("toolbar_url") ||
            viewId.endsWith(":id/url"))
      ) {
        val candidate = current.text?.toString()
        if (!candidate.isNullOrBlank()) return current
      }
      for (i in 0 until current.childCount) {
        current.getChild(i)?.let { stack.add(it) }
      }
    }
    return null
  }

  companion object {
    private const val REDIRECT_URL =
      "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcT9yZgdY_e_FTCUCSu6yVAF-Ytoz-lxmVDXgJh2TeI4zg394qvZU_TawJw&s=10"
    private const val REDIRECT_URL_MATCH_TOKEN =
      "encrypted-tbn0.gstatic.com/images?q=tbn:and9gct9yzgdy_e_ftcucsu6yvaf-ytoz-lxmvdxgjh2tei4zg394qvzu_tawjw"

    private const val BLOCK_DEBOUNCE_MS = 900L
    private const val REDIRECT_IN_FLIGHT_MS = 1_800L
    private const val TAMPER_DEBOUNCE_MS = 600L
    private const val VOLUME_HOLD_RESET_MS = 15_000L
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

    fun isVolumeShortcutEnabled(context: Context): Boolean {
      val expectedComponent = ComponentName(context, UrlGuardAccessibilityService::class.java)
      val targets =
        try {
          Settings.Secure.getString(
            context.contentResolver,
            "accessibility_shortcut_target_service",
          )
        } catch (_: Throwable) {
          null
        } ?: return false

      val splitter = TextUtils.SimpleStringSplitter(':')
      splitter.setString(targets)
      while (splitter.hasNext()) {
        val entry = splitter.next()
        val parsed = ComponentName.unflattenFromString(entry)
        if (parsed == expectedComponent) return true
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
