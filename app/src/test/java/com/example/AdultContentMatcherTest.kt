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
  fun blocksAdultTlds_whileUnlistedUrlsRequireThreeEvidences() {
    assertTrue(AdultContentMatcher.isAdultUrlOrQuery("https://randomsite.xxx/watch"))
    assertTrue(AdultContentMatcher.isAdultUrlOrQuery("videos.adult"))
    assertTrue(AdultContentMatcher.isAdultUrlOrQuery("https://stream.porn/home"))

    // Unlisted domains never block from domain/substring alone (1 host evidence max)
    assertFalse(AdultContentMatcher.isAdultUrlOrQuery("https://eporn.com/"))
    assertFalse(AdultContentMatcher.isAdultUrlOrQuery("https://unknownpornportal.net"))
    assertFalse(AdultContentMatcher.isAdultUrlOrQuery("https://newhentaistream.org"))
    assertFalse(
      AdultContentMatcher.isBlockedContent(
        "https://eporn.com/",
        listOf("Welcome", "Information Portal"),
      )
    )

    // Unlisted domain + 2 additional unique page evidences (total 3) blocks
    assertTrue(
      AdultContentMatcher.isBlockedContent(
        "https://unknownpornportal.net/watch",
        listOf("Watch Free XXX", "Live Sex Cams"),
      )
    )
  }

  @Test
  fun neverBlocksNonUrlSearchText_andChecksSearchResultsWithThreeEvidences() {
    assertFalse(AdultContentMatcher.isAdultUrlOrQuery("eporn"))
    assertFalse(AdultContentMatcher.isAdultUrlOrQuery("porn"))
    assertFalse(AdultContentMatcher.isAdultUrlOrQuery("free porn videos"))
    assertFalse(AdultContentMatcher.isAdultUrlOrQuery("https://www.google.com/search?q=eporn"))
    assertFalse(AdultContentMatcher.isAdultUrlOrQuery("https://www.bing.com/search?q=hentai"))

    // Search results with 0-2 evidences are allowed
    assertFalse(
      AdultContentMatcher.isBlockedContent(
        "https://www.google.com/search?q=eporn",
        listOf("eporn - Search Results", "e-Procurement Portal Guide"),
      )
    )

    // Search results with 3+ unique explicit adult evidences are blocked
    assertTrue(
      AdultContentMatcher.isBlockedContent(
        "https://www.google.com/search?q=eporn",
        listOf("Free Porn Videos", "Pornhub Official", "Watch XXX Clips"),
      )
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
