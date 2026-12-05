package com.example.domain

object BrowserTabGuardMatcher {

  private val CLOSE_TAB_LABELS =
    setOf("close tab", "close this tab", "close current tab")

  private val NEW_TAB_LABELS = setOf("new tab", "open new tab")

  fun isCloseTabMenuItem(text: String?, contentDesc: String?): Boolean {
    val t = text?.trim()?.lowercase().orEmpty()
    val d = contentDesc?.trim()?.lowercase().orEmpty()
    return CLOSE_TAB_LABELS.contains(t) || CLOSE_TAB_LABELS.contains(d)
  }

  fun isNewTabAction(text: String?, contentDesc: String?): Boolean {
    val t = text?.trim()?.lowercase().orEmpty()
    val d = contentDesc?.trim()?.lowercase().orEmpty()
    return NEW_TAB_LABELS.contains(t) || NEW_TAB_LABELS.contains(d)
  }

  fun isTabSwitcherScreen(viewIds: List<String>, texts: List<String>): Boolean {
    val hasGridId =
      viewIds.any { rawId ->
        val id = rawId.lowercase()
        id.contains("tab_list_recycler_view") ||
          id.contains("tab_grid") ||
          id.contains("tab_switcher_toolbar") ||
          id.contains("new_tab_view") ||
          id.endsWith(":id/new_tab_button") ||
          id.contains("tabs_tray")
      }
    if (hasGridId) return true

    val lowerTexts = texts.map { it.trim().lowercase() }
    val hasNewTab = lowerTexts.any { NEW_TAB_LABELS.contains(it) }
    val hasCloseCardButton =
      lowerTexts.any { it.startsWith("close ") && it.endsWith(" tab") }
    return hasNewTab && hasCloseCardButton
  }

  fun findMatchingTabCloseIndex(closeDescriptions: List<String>, blockedHints: List<String>): Int {
    if (closeDescriptions.isEmpty()) return -1
    if (closeDescriptions.size == 1) return 0

    val normalizedHints =
      blockedHints
        .map { it.trim().lowercase() }
        .filter { it.length >= 3 }
        .distinct()

    if (normalizedHints.isEmpty()) return -1

    var bestIndex = -1
    var bestScore = 0
    for ((index, desc) in closeDescriptions.withIndex()) {
      val lowerDesc = desc.trim().lowercase()
      var score = 0
      for (hint in normalizedHints) {
        if (lowerDesc.contains(hint)) {
          score += hint.length
        }
      }
      if (score > bestScore) {
        bestScore = score
        bestIndex = index
      }
    }
    return bestIndex
  }
}
