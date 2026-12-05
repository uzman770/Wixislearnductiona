package com.example

import com.example.domain.AdultContentMatcher
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AdultContentMatcherTest {

  @Test
  fun blocksKnownAdultDomainsAndSubdomains() {
    assertTrue(AdultContentMatcher.isAdultUrlOrQuery("https://www.pornhub.com/"))
    assertTrue(AdultContentMatcher.isAdultUrlOrQuery("m.xvideos.com/video123"))
    assertTrue(AdultContentMatcher.isAdultUrlOrQuery("https://chaturbate.com"))
    assertTrue(AdultContentMatcher.isAdultUrlOrQuery("onlyfans.com/somecreator"))
    assertTrue(AdultContentMatcher.isAdultUrlOrQuery("https://sub.xhamster.com/channels"))
  }

  @Test
  fun blocksAdultTldsAndAdultDomainStems() {
    assertTrue(AdultContentMatcher.isAdultUrlOrQuery("https://randomsite.xxx/watch"))
    assertTrue(AdultContentMatcher.isAdultUrlOrQuery("videos.adult"))
    assertTrue(AdultContentMatcher.isAdultUrlOrQuery("https://stream.porn/home"))
    assertTrue(AdultContentMatcher.isAdultUrlOrQuery("https://unknownpornportal.net"))
    assertTrue(AdultContentMatcher.isAdultUrlOrQuery("https://newhentaistream.org"))
  }

  @Test
  fun blocksExplicitSearchQueries_withoutBlockingSafeSearches() {
    assertTrue(
      AdultContentMatcher.isAdultUrlOrQuery("https://www.google.com/search?q=free+porn+videos")
    )
    assertTrue(
      AdultContentMatcher.isAdultUrlOrQuery("https://duckduckgo.com/?q=hot%20sex%20clips")
    )
    assertTrue(AdultContentMatcher.isAdultUrlOrQuery("https://www.bing.com/search?q=hentai"))

    assertFalse(
      AdultContentMatcher.isAdultUrlOrQuery("https://www.google.com/search?q=essex+weather+today")
    )
    assertFalse(
      AdultContentMatcher.isAdultUrlOrQuery("https://www.google.com/search?q=java+tutorial")
    )
    assertFalse(
      AdultContentMatcher.isAdultUrlOrQuery("https://en.wikipedia.org/wiki/Sussex")
    )
  }

  @Test
  fun doesNotFalsePositiveOnHarmlessWordsContainingSubstrings() {
    assertFalse(AdultContentMatcher.isAdultUrlOrQuery("https://en.wikipedia.org/wiki/Scunthorpe"))
    assertFalse(AdultContentMatcher.isAdultUrlOrQuery("https://www.espn.com/cockpit-cam"))
    assertFalse(AdultContentMatcher.isAdultUrlOrQuery("https://www.bbc.com/news/uk-england-sussex"))
    assertFalse(AdultContentMatcher.isAdultUrlOrQuery("https://developer.android.com/jetpack"))
    assertFalse(AdultContentMatcher.isAdultUrlOrQuery("chrome://newtab"))
  }

  @Test
  fun pageTextMatcher_blocksExplicitTitles_whileAllowingEducationalArticles() {
    assertTrue(
      AdultContentMatcher.isAdultPageText(
        listOf("Watch Free HD Porn Videos", "Trending Categories")
      )
    )
    assertTrue(
      AdultContentMatcher.isAdultPageText(
        listOf("Live Sex Cams - Join Free")
      )
    )

    assertFalse(
      AdultContentMatcher.isAdultPageText(
        listOf("Adult Education Night Classes", "Wikipedia: Biological sex", "Cockroach control guide")
      )
    )
  }
}
