package com.example

import com.example.domain.UrlRuleMatcher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UrlRuleMatcherTest {

  @Test
  fun normalizePattern_stripsSchemeWwwAndTrailingSlash() {
    assertEquals("instagram.com", UrlRuleMatcher.normalizePattern("https://www.Instagram.com/"))
    assertEquals(
      "youtube.com/shorts",
      UrlRuleMatcher.normalizePattern("http://youtube.com/shorts/?feature=share"),
    )
  }

  @Test
  fun matchesBrowserText_matchesDomainAndSubdomainsWithoutFalsePositives() {
    assertTrue(UrlRuleMatcher.matchesBrowserText("instagram.com", "instagram.com"))
    assertTrue(UrlRuleMatcher.matchesBrowserText("https://m.instagram.com/explore", "instagram.com"))
    assertTrue(UrlRuleMatcher.matchesBrowserText("www.instagram.com/reel/123", "instagram.com"))
    assertFalse(UrlRuleMatcher.matchesBrowserText("notinstagram.com", "instagram.com"))
    assertFalse(UrlRuleMatcher.matchesBrowserText("google.com/search?q=instagram.com", "instagram.com"))
  }

  @Test
  fun matchesBrowserText_matchesSpecificPathOnly() {
    assertTrue(UrlRuleMatcher.matchesBrowserText("m.youtube.com/shorts/abc123", "youtube.com/shorts"))
    assertFalse(UrlRuleMatcher.matchesBrowserText("youtube.com/watch?v=abc123", "youtube.com/shorts"))
  }
}
