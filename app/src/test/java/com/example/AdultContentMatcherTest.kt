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
  fun neverBlocksZoomLinksOrRandomUrlIdsAndPaths() {
    assertFalse(
      AdultContentMatcher.isAdultUrlOrQuery(
        "https://us02web.zoom.us/j/81234567890?pwd=abCporn123sex456xxx"
      )
    )
    assertFalse(
      AdultContentMatcher.isAdultUrlOrQuery("https://zoom.us/wc/join/99887766?p=xxxnsfw123")
    )
    assertFalse(
      AdultContentMatcher.isAdultUrlOrQuery(
        "https://docs.example.com/item/id-8f92porn12/view?token=sexy999&p=nsfw"
      )
    )
    assertFalse(AdultContentMatcher.isAdultUrlOrQuery("https://en.wikipedia.org/wiki/Scunthorpe"))
    assertFalse(AdultContentMatcher.isAdultUrlOrQuery("https://www.espn.com/cockpit-cam"))
    assertFalse(AdultContentMatcher.isAdultUrlOrQuery("https://www.bbc.com/news/uk-england-sussex"))
    assertFalse(AdultContentMatcher.isAdultUrlOrQuery("https://developer.android.com/jetpack"))
    assertFalse(AdultContentMatcher.isAdultUrlOrQuery("chrome://newtab"))
  }

  @Test
  fun unlistedSitesRequireThreeUniqueEvidences_andAllowZoomOrSingleMentions() {
    // 0, 1, or 2 signals must NOT block
    assertFalse(
      AdultContentMatcher.isBlockedContent(
        "https://us02web.zoom.us/j/81234567890?pwd=xyzporn123",
        listOf("Launch Meeting - Zoom", "Enter meeting passcode", "Join Audio"),
      )
    )
    assertFalse(
      AdultContentMatcher.isBlockedContent(
        "https://en.wikipedia.org/wiki/Film",
        listOf("Wikipedia: Pornography", "History of adult entertainment"),
      )
    )
    // Same term repeated multiple times only counts as 1 unique evidence
    assertFalse(
      AdultContentMatcher.isBlockedContent(
        "https://community.example.com/thread/441",
        listOf("NSFW tag", "Marked NSFW", "NSFW discussion"),
      )
    )

    // 3+ distinct evidences across page content / title / weak host clues DO block
    assertTrue(
      AdultContentMatcher.isBlockedContent(
        "https://unlisted-videos.example/watch",
        listOf("Free XXX Movies", "Live Sex Cams - Join Free", "Trending Hentai & NSFW Categories"),
      )
    )
    assertTrue(
      AdultContentMatcher.isBlockedContent(
        "https://adult-club.example/home",
        listOf("Watch Free Porn", "18+ only exclusive clips"),
      )
    )
  }
}
