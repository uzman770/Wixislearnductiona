package com.example.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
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
  @Volatile private var tabCloseInFlightUntil: Long = 0L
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

    val effectiveBlocking = isBlockerEnabled || isStrictActive
    if (!effectiveBlocking) return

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

    // 2. Browser URL & Adult Content Shield blocking (Close tab -> about:blank -> Back; never Home)
    if (now < tabCloseInFlightUntil) return
    val patterns = enabledPatterns
    val effectiveAdultBlocking = isAdultBlockEnabled || isStrictActive
    if (patterns.isEmpty() && !effectiveAdultBlocking) return
    if (!isBrowserOrWebContainer(pkg)) return

    val detectedUrl = findActiveUrlText(root, pkg)
    val pageTexts = if (effectiveAdultBlocking) collectBrowserPageTexts(root) else emptyList()
    if (!isCurrentBrowserPageBlocked(detectedUrl, pageTexts, patterns, effectiveAdultBlocking)) {
      return
    }

    val blockedHost = extractHostHint(detectedUrl)
    val blockedHintTexts = pageTexts.take(4)
    triggerBrowserTabCloseChain(
      now = now,
      pkg = pkg,
      blockedHost = blockedHost,
      blockedHints = blockedHintTexts,
    ) {
      val postRoot = rootInActiveWindow ?: return@triggerBrowserTabCloseChain false
      val postStrict = strictModeConfig.isActiveAt(System.currentTimeMillis())
      val postAdult = isAdultBlockEnabled || postStrict
      val postUrl = findActiveUrlText(postRoot, pkg)
      val postPageTexts = if (postAdult) collectBrowserPageTexts(postRoot) else emptyList()
      isCurrentBrowserPageBlocked(postUrl, postPageTexts, patterns, postAdult)
    }
  }

  private fun isCurrentBrowserPageBlocked(
    detectedUrl: String?,
    pageTexts: List<String>,
    patterns: List<String>,
    effectiveAdultBlocking: Boolean,
  ): Boolean {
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

  private fun triggerBrowserTabCloseChain(
    now: Long,
    pkg: String,
    blockedHost: String?,
    blockedHints: List<String>,
    stillBlockedCheck: () -> Boolean,
  ) {
    if (now - lastBrowserBlockTimestamp < BLOCK_DEBOUNCE_MS) return
    lastBrowserBlockTimestamp = now

    val root = rootInActiveWindow
    val tabSwitcherBtn = if (root != null) findTabSwitcherButton(root, pkg) else null
    if (tabSwitcherBtn != null && performClickOnNode(tabSwitcherBtn)) {
      tabCloseInFlightUntil = now + TAB_CLOSE_IN_FLIGHT_MS
      mainHandler.postDelayed(
        {
          val switcherRoot = rootInActiveWindow
          val closeBtn =
            if (switcherRoot != null) {
              findActiveTabCloseButton(switcherRoot, blockedHost, blockedHints)
            } else {
              null
            }
          if (closeBtn != null && performClickOnNode(closeBtn)) {
            mainHandler.postDelayed(
              {
                tabCloseInFlightUntil = 0L
                if (stillBlockedCheck()) {
                  tryNavigateBlankOrBack(pkg, stillBlockedCheck)
                }
              },
              320L,
            )
          } else {
            // Did not find a certain close button for this tab: exit switcher cleanly, then blank/Back
            performGlobalAction(GLOBAL_ACTION_BACK)
            mainHandler.postDelayed(
              {
                tabCloseInFlightUntil = 0L
                if (stillBlockedCheck()) {
                  tryNavigateBlankOrBack(pkg, stillBlockedCheck)
                }
              },
              280L,
            )
          }
        },
        360L,
      )
      return
    }

    tryNavigateBlankOrBack(pkg, stillBlockedCheck)
  }

  private fun tryNavigateBlankOrBack(pkg: String, stillBlockedCheck: () -> Boolean) {
    val root = rootInActiveWindow
    val urlNode = if (root != null) findActiveUrlNode(root, pkg) else null
    if (urlNode != null && performClickOnNode(urlNode)) {
      tabCloseInFlightUntil = System.currentTimeMillis() + TAB_CLOSE_IN_FLIGHT_MS
      mainHandler.postDelayed(
        {
          val focusedRoot = rootInActiveWindow
          val inputNode =
            focusedRoot?.findFocus(AccessibilityNodeInfo.FOCUS_INPUT)
              ?: if (focusedRoot != null) findActiveUrlNode(focusedRoot, pkg, allowFocused = true)
              else null

          val textSet =
            if (inputNode != null) {
              val args =
                Bundle().apply {
                  putCharSequence(
                    AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE,
                    "about:blank",
                  )
                }
              inputNode.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)
            } else {
              false
            }

          val submitted =
            if (textSet && inputNode != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
              inputNode.performAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_IME_ENTER.id)
            } else {
              false
            }

          if (!submitted) {
            tabCloseInFlightUntil = 0L
            performGlobalAction(GLOBAL_ACTION_BACK)
            mainHandler.postDelayed(
              {
                if (stillBlockedCheck()) {
                  performGlobalAction(GLOBAL_ACTION_BACK)
                }
              },
              350L,
            )
          } else {
            mainHandler.postDelayed(
              {
                tabCloseInFlightUntil = 0L
                if (stillBlockedCheck()) {
                  performGlobalAction(GLOBAL_ACTION_BACK)
                }
              },
              380L,
            )
          }
        },
        180L,
      )
      return
    }

    tabCloseInFlightUntil = 0L
    performGlobalAction(GLOBAL_ACTION_BACK)
    mainHandler.postDelayed(
      {
        if (stillBlockedCheck()) {
          performGlobalAction(GLOBAL_ACTION_BACK)
        }
      },
      400L,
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

  private fun findActiveUrlText(root: AccessibilityNodeInfo, pkg: String): String? {
    return findActiveUrlNode(root, pkg)?.text?.toString()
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

  private fun findTabSwitcherButton(root: AccessibilityNodeInfo, pkg: String): AccessibilityNodeInfo? {
    val specificIds = BROWSER_TAB_SWITCHER_IDS[pkg]
    if (specificIds != null) {
      for (viewId in specificIds) {
        val nodes = root.findAccessibilityNodeInfosByViewId(viewId)
        for (node in nodes) {
          if (node.isVisibleToUser) return node
        }
      }
    }

    val stack = ArrayDeque<AccessibilityNodeInfo>()
    stack.add(root)
    var visited = 0
    while (stack.isNotEmpty() && visited < MAX_NODES_TRAVERSAL) {
      val node = stack.removeFirst()
      visited++
      val viewId = node.viewIdResourceName?.lowercase() ?: ""
      val desc = node.contentDescription?.toString()?.trim()?.lowercase() ?: ""
      val isTabSwitcherId =
        viewId.contains("tab_switcher") ||
          viewId.contains("tab_counter") ||
          viewId.endsWith(":id/tabs_button") ||
          viewId.endsWith(":id/tabsbutton")
      val isTabSwitcherDesc =
        desc.contains("switch or close tabs") ||
          desc == "tabs" ||
          desc.startsWith("open tabs")
      if (node.isVisibleToUser && (isTabSwitcherId || isTabSwitcherDesc)) {
        return node
      }
      for (i in 0 until node.childCount) {
        node.getChild(i)?.let { stack.add(it) }
      }
    }
    return null
  }

  private fun findActiveTabCloseButton(
    switcherRoot: AccessibilityNodeInfo,
    blockedHost: String?,
    blockedHints: List<String>,
  ): AccessibilityNodeInfo? {
    val candidates = ArrayList<AccessibilityNodeInfo>(8)
    val stack = ArrayDeque<AccessibilityNodeInfo>()
    stack.add(switcherRoot)
    var visited = 0
    while (stack.isNotEmpty() && visited < MAX_TAB_GRID_NODES) {
      val node = stack.removeFirst()
      visited++
      val viewId = node.viewIdResourceName?.lowercase() ?: ""
      val desc = node.contentDescription?.toString()?.trim()?.lowercase() ?: ""
      val isCloseAll = desc.contains("close all") || viewId.contains("close_all")
      val isCloseControl =
        !isCloseAll &&
          node.isVisibleToUser &&
          (viewId.endsWith(":id/action_button") ||
            viewId.contains("close_button") ||
            viewId.contains("tab_close") ||
            viewId.contains("close_tab") ||
            (desc.startsWith("close ") && desc.contains("tab")) ||
            desc == "close tab")
      if (isCloseControl) {
        candidates.add(node)
      }
      for (i in 0 until node.childCount) {
        node.getChild(i)?.let { stack.add(it) }
      }
    }

    if (candidates.isEmpty()) return null

    // 1. Prefer close button whose own description or ancestor tab card matches selected/blocked tab
    val loweredHints =
      blockedHints.map { it.trim().lowercase() }.filter { it.length >= 4 }.take(3)
    for (candidate in candidates) {
      val candidateDesc = candidate.contentDescription?.toString()?.lowercase() ?: ""
      if (blockedHost != null && candidateDesc.contains(blockedHost)) return candidate
      if (loweredHints.any { hint -> candidateDesc.contains(hint) }) return candidate

      var ancestor: AccessibilityNodeInfo? = candidate.parent
      var depth = 0
      while (ancestor != null && depth < 4) {
        val stateDesc =
          if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            ancestor.stateDescription?.toString()?.lowercase() ?: ""
          } else {
            ""
          }
        val ancestorDesc = ancestor.contentDescription?.toString()?.lowercase() ?: ""
        val ancestorText = ancestor.text?.toString()?.lowercase() ?: ""
        if (
          ancestor.isSelected ||
            stateDesc.contains("selected") ||
            ancestorDesc.contains("selected") ||
            ancestorDesc.contains("current tab")
        ) {
          return candidate
        }
        if (
          blockedHost != null &&
            (ancestorDesc.contains(blockedHost) || ancestorText.contains(blockedHost))
        ) {
          return candidate
        }
        if (
          loweredHints.any { hint -> ancestorDesc.contains(hint) || ancestorText.contains(hint) }
        ) {
          return candidate
        }
        ancestor = ancestor.parent
        depth++
      }
    }

    // 2. If only a single tab is open in the switcher, closing it leaves the browser on the switcher
    if (candidates.size == 1) return candidates.first()

    return null
  }

  private fun performClickOnNode(node: AccessibilityNodeInfo): Boolean {
    var current: AccessibilityNodeInfo? = node
    var depth = 0
    while (current != null && depth < 4) {
      if (current.isClickable && current.performAction(AccessibilityNodeInfo.ACTION_CLICK)) {
        return true
      }
      current = current.parent
      depth++
    }
    return node.performAction(AccessibilityNodeInfo.ACTION_CLICK)
  }

  private fun extractHostHint(urlText: String?): String? {
    val trimmed = urlText?.trim()?.lowercase() ?: return null
    val noScheme = trimmed.removePrefix("https://").removePrefix("http://").removePrefix("www.")
    val host = noScheme.substringBefore("/").substringBefore("?").substringBefore(":").trim()
    return host.takeIf { it.contains(".") && !it.contains(" ") && it.length >= 4 }
  }

  companion object {
    private const val BLOCK_DEBOUNCE_MS = 900L
    private const val TAB_CLOSE_IN_FLIGHT_MS = 1_600L
    private const val TAMPER_DEBOUNCE_MS = 600L
    private const val VOLUME_HOLD_RESET_MS = 15_000L
    private const val MAX_NODES_TRAVERSAL = 90
    private const val MAX_TAB_GRID_NODES = 160

    private val BROWSER_TAB_SWITCHER_IDS =
      mapOf(
        "com.android.chrome" to listOf("com.android.chrome:id/tab_switcher_button"),
        "com.chrome.beta" to listOf("com.chrome.beta:id/tab_switcher_button"),
        "com.chrome.dev" to listOf("com.chrome.dev:id/tab_switcher_button"),
        "com.chrome.canary" to listOf("com.chrome.canary:id/tab_switcher_button"),
        "com.brave.browser" to listOf("com.brave.browser:id/tab_switcher_button"),
        "com.microsoft.emmx" to listOf("com.microsoft.emmx:id/tab_switcher_button"),
        "com.vivaldi.browser" to listOf("com.vivaldi.browser:id/tab_switcher_button"),
        "com.kiwibrowser.browser" to listOf("com.kiwibrowser.browser:id/tab_switcher_button"),
        "com.sec.android.app.sbrowser" to
          listOf(
            "com.sec.android.app.sbrowser:id/tabs_button",
            "com.sec.android.app.sbrowser:id/tab_button",
          ),
        "org.mozilla.firefox" to
          listOf("org.mozilla.firefox:id/counter_root", "org.mozilla.firefox:id/tab_counter"),
        "org.mozilla.firefox_beta" to
          listOf(
            "org.mozilla.firefox_beta:id/counter_root",
            "org.mozilla.firefox_beta:id/tab_counter",
          ),
        "com.opera.browser" to
          listOf("com.opera.browser:id/tab_switcher_button", "com.opera.browser:id/tabs_button"),
        "com.duckduckgo.mobile.android" to listOf("com.duckduckgo.mobile.android:id/tabsButton"),
      )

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
