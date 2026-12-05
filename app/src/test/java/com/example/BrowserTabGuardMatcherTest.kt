package com.example

import com.example.domain.BrowserTabGuardMatcher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BrowserTabGuardMatcherTest {

  @Test
  fun detectsCloseTabPopupMenuItem() {
    assertTrue(BrowserTabGuardMatcher.isCloseTabMenuItem("Close tab", null))
    assertTrue(BrowserTabGuardMatcher.isCloseTabMenuItem(null, "Close this tab"))
    assertFalse(BrowserTabGuardMatcher.isCloseTabMenuItem("Close all tabs", null))
    assertFalse(BrowserTabGuardMatcher.isCloseTabMenuItem("New tab", null))
  }

  @Test
  fun detectsTabSwitcherScreenToPreventLoopingOnTabCards() {
    assertTrue(
      BrowserTabGuardMatcher.isTabSwitcherScreen(
        viewIds = listOf("com.android.chrome:id/tab_list_recycler_view"),
        texts = listOf("New tab", "Pornhub"),
      )
    )
    assertTrue(
      BrowserTabGuardMatcher.isTabSwitcherScreen(
        viewIds = emptyList(),
        texts = listOf("New tab", "Close Pornhub tab"),
      )
    )
    assertFalse(
      BrowserTabGuardMatcher.isTabSwitcherScreen(
        viewIds = listOf("com.android.chrome:id/url_bar"),
        texts = listOf("Watch HD Videos", "Home"),
      )
    )
  }

  @Test
  fun selectsMatchingBlockedTabCloseButton() {
    val closeButtons =
      listOf(
        "Close Google tab",
        "Close Pornhub - Free Videos tab",
        "Close Wikipedia tab",
      )
    val index =
      BrowserTabGuardMatcher.findMatchingTabCloseIndex(
        closeDescriptions = closeButtons,
        blockedHints = listOf("pornhub.com", "pornhub"),
      )
    assertEquals(1, index)

    // Single open tab closes index 0 directly
    assertEquals(
      0,
      BrowserTabGuardMatcher.findMatchingTabCloseIndex(
        closeDescriptions = listOf("Close Tab"),
        blockedHints = listOf("xvideos"),
      ),
    )
  }
}
