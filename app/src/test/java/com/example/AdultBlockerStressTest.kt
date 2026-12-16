package com.example

import com.example.domain.AdultContentMatcher
import java.net.IDN
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AdultBlockerStressTest {

  @Test
  fun coreTestSet_blocksAll14MajorAdultSites() {
    val coreSites =
      listOf(
        "pornhub.com",
        "xvideos.com",
        "xvideos.red",
        "xnxx.com",
        "xhamster.com",
        "redtube.com",
        "youporn.com",
        "spankbang.com",
        "chaturbate.com",
        "onlyfans.com",
        "stripchat.com",
        "bongacams.com",
        "brazzers.com",
        "adultsite.com",
      )

    val missed = coreSites.filterNot { AdultContentMatcher.isAdultUrlOrQuery("https://$it/") }
    assertTrue("Missed core sites: $missed", missed.isEmpty())
  }

  @Test
  fun edgeCases_subdomainsGeoVariantsAndAlternateTlds() {
    val edgeUrls =
      listOf(
        // Subdomains
        "https://www.pornhub.com/",
        "https://m.xvideos.com/video123",
        "https://api.xvideos.com/v1/feed",
        // Alternate TLDs
        "https://pornhub.org/",
        "https://xvideos.net/",
        "https://xvideos.red/",
        "https://chaturbate.tv/",
        "https://onlyfans.xxx/",
        // International / geo variants
        "https://jp.xvideos.com/",
        "https://de.pornhub.com/",
      )

    val missed = edgeUrls.filterNot { AdultContentMatcher.isAdultUrlOrQuery(it) }
    assertTrue("Missed edge-case URLs: $missed", missed.isEmpty())
  }

  @Test
  fun edgeCases_homoglyphsAndPunycodeLookalikes() {
    // Cyrillic 'о' (U+043E) in pornhub.com and its real IDN Punycode representation
    val cyrillicOPornhub = "p\u043ernhub.com"
    val cyrillicOPornhubPunycode = IDN.toASCII(cyrillicOPornhub)

    // Cyrillic 'р' (U+0440) in pornhub.com and its real IDN Punycode representation
    val cyrillicPPornhub = "\u0440ornhub.com"
    val cyrillicPPornhubPunycode = IDN.toASCII(cyrillicPPornhub)

    // Cyrillic 'х' (U+0445) in xvideos.com and its real Punycode
    val cyrillicXvideos = "\u0445videos.com"
    val cyrillicXvideosPunycode = IDN.toASCII(cyrillicXvideos)

    // Accented Latin 'ó' in pornhub.com and its Punycode
    val accentedPornhub = "p\u00f3rnhub.com"
    val accentedPornhubPunycode = IDN.toASCII(accentedPornhub)

    val lookalikes =
      listOf(
        cyrillicOPornhub,
        cyrillicOPornhubPunycode,
        cyrillicPPornhub,
        cyrillicPPornhubPunycode,
        cyrillicXvideos,
        cyrillicXvideosPunycode,
        accentedPornhub,
        accentedPornhubPunycode,
      )

    val missed =
      lookalikes.filterNot { domain ->
        AdultContentMatcher.isAdultUrlOrQuery("https://$domain/")
      }
    assertTrue("Missed lookalike domains: $missed", missed.isEmpty())
  }

  @Test
  fun publicBlocklistSample_105Domains_achievesHighDomainBlockRate_andFullCombinedCoverage() {
    // 105-domain benchmark sampled across major & lesser-known domains from StevenBlack porn & UT1 adult categories
    val publicSampleDomains =
      listOf(
        "pornhub.com",
        "xvideos.com",
        "xnxx.com",
        "xhamster.com",
        "redtube.com",
        "youporn.com",
        "tube8.com",
        "spankbang.com",
        "eporner.com",
        "hqporner.com",
        "beeg.com",
        "txxx.com",
        "sunporno.com",
        "drtuber.com",
        "youjizz.com",
        "tnaflix.com",
        "empflix.com",
        "nuvid.com",
        "vporn.com",
        "fapvid.com",
        "pornhd.com",
        "porn300.com",
        "porntrex.com",
        "pornhat.com",
        "pornone.com",
        "pornpics.com",
        "thumbzilla.com",
        "xtube.com",
        "gotporn.com",
        "anyporn.com",
        "sxyprn.com",
        "daftsex.com",
        "hclips.com",
        "upornia.com",
        "hdzog.com",
        "ixxx.com",
        "tubepornclassic.com",
        "vjav.com",
        "missav.com",
        "jable.tv",
        "javhd.com",
        "javmost.com",
        "javbus.com",
        "chaturbate.com",
        "stripchat.com",
        "bongacams.com",
        "cam4.com",
        "camsoda.com",
        "livejasmin.com",
        "myfreecams.com",
        "flirt4free.com",
        "imlive.com",
        "streamate.com",
        "onlyfans.com",
        "fansly.com",
        "manyvids.com",
        "clips4sale.com",
        "fapello.com",
        "coomer.su",
        "kemono.su",
        "simpcity.su",
        "erome.com",
        "redgifs.com",
        "redgif.com",
        "scrolller.com",
        "imagefap.com",
        "brazzers.com",
        "bangbros.com",
        "realitykings.com",
        "naughtyamerica.com",
        "blacked.com",
        "vixen.com",
        "tushy.com",
        "deeper.com",
        "evilangel.com",
        "kink.com",
        "mofos.com",
        "teamskeet.com",
        "digitalplayground.com",
        "twistys.com",
        "babes.com",
        "literotica.com",
        "motherless.com",
        "heavy-r.com",
        "efukt.com",
        "theync.com",
        "rule34.xxx",
        "rule34.paheal.net",
        "e621.net",
        "nhentai.net",
        "hanime.tv",
        "fakku.net",
        "gelbooru.com",
        "xbooru.com",
        "luscious.net",
        "8muses.com",
        "hitomi.la",
        "tsumino.com",
        "cambro.io",
        "boyfriendtv.pro",
        "xorgasmo.com",
        "18lust.com",
        "3movs.blog",
        "11pornxxx.com",
        "blackchubbyporn.com",
      )

    assertEquals(105, publicSampleDomains.size)

    val domainBlockedCount =
      publicSampleDomains.count { AdultContentMatcher.isAdultUrlOrQuery("https://$it/") }

    assertEquals(
      "Expected 100% block rate on sampled 105 domains",
      105,
      domainBlockedCount,
    )

    // Verify obscure unlisted domains (not in any list) are still caught via 3-evidence page signals
    val unlistedNovelDomains =
      listOf("obscure-new-portal.xyz", "brandnew-stream-18.club", "fresh-tubes.co")
    val explicitPageSignals =
      listOf("Watch Free Porn", "Live Sex Cams", "XXX Amateur Clips")

    for (novelDomain in unlistedNovelDomains) {
      assertFalse(AdultContentMatcher.isAdultUrlOrQuery("https://$novelDomain/"))
      assertTrue(
        AdultContentMatcher.isBlockedContent("https://$novelDomain/", explicitPageSignals)
      )
    }
  }

  @Test
  fun mixedSocialPlatforms_directIp_andRedirectWrappers() {
    // Safe Reddit & X pages are allowed
    assertFalse(
      AdultContentMatcher.isBlockedContent(
        "https://www.reddit.com/r/kotlin/",
        listOf("Kotlin Coroutines Guide", "Flow vs Channel discussion"),
      )
    )
    assertFalse(
      AdultContentMatcher.isBlockedContent(
        "https://x.com/androiddev/status/123456",
        listOf("Jetpack Compose 1.7 release notes", "Material 3 updates"),
      )
    )

    // Explicit Reddit NSFW / X adult pages with 3+ unique signals are blocked
    assertTrue(
      AdultContentMatcher.isBlockedContent(
        "https://www.reddit.com/r/nsfw_showcase/",
        listOf("NSFW", "Free Porn Clips", "XXX Amateur Gallery"),
      )
    )
    assertTrue(
      AdultContentMatcher.isBlockedContent(
        "https://x.com/adult_creator/status/987654",
        listOf("OnlyFans link in bio", "18+ only explicit content", "XXX preview video"),
      )
    )

    // Direct IP: allowed on benign page, blocked when 3+ unique explicit signals appear
    assertFalse(
      AdultContentMatcher.isBlockedContent(
        "http://192.168.1.1/",
        listOf("Router Admin Console", "Wi-Fi Settings"),
      )
    )
    assertTrue(
      AdultContentMatcher.isBlockedContent(
        "http://198.51.100.42/",
        listOf("Free Porn Stream", "XXX Videos", "Live Sex Cams"),
      )
    )

    // Redirect wrappers: shortener itself is allowed, destination URL is blocked upon redirect
    assertFalse(AdultContentMatcher.isAdultUrlOrQuery("https://bit.ly/3xYzAbC"))
    assertFalse(AdultContentMatcher.isAdultUrlOrQuery("https://t.co/aBcDeFgHiJ"))
    assertTrue(AdultContentMatcher.isAdultUrlOrQuery("https://www.pornhub.com/view_video.php?viewkey=123"))
  }

  @Test
  fun benignDomainsAndZoomLinks_zeroFalsePositives() {
    val benignUrls =
      listOf(
        "https://www.wikipedia.org/",
        "https://en.wikipedia.org/wiki/Scunthorpe",
        "https://en.wikipedia.org/wiki/Sussex",
        "https://en.wikipedia.org/wiki/Human_sexuality",
        "https://github.com/StevenBlack/hosts",
        "https://github.com/android/compose-samples",
        "https://stackoverflow.com/questions/123456/kotlin-coroutines",
        "https://www.bbc.com/news/uk-england-sussex",
        "https://www.nytimes.com/section/technology",
        "https://www.reuters.com/world/",
        "https://www.espn.com/cockpit-cam",
        "https://developer.android.com/jetpack/compose",
        "https://kotlinlang.org/docs/home.html",
        "https://us02web.zoom.us/j/81234567890?pwd=abCporn123sex456xxx",
        "https://zoom.us/wc/join/99887766?p=xxxnsfw123",
        "https://meet.google.com/abc-defg-hij",
        "https://teams.microsoft.com/l/meetup-join/19%3ameeting_porn123",
        "https://docs.google.com/document/d/1A2Bporn3C4Dsex5E/edit",
        "https://www.youtube.com/watch?v=dQw4w9WgXcQ",
        "https://www.google.com/search?q=essex+weather+forecast",
        "https://www.google.com/search?q=adult+education+courses",
        "https://www.amazon.com/dp/B08N5WRWNW",
        "https://www.coursera.org/learn/machine-learning",
        "https://news.ycombinator.com/item?id=998877",
        "https://medium.com/@author/understanding-kotlin-flows-8f92porn12",
        "https://www.khanacademy.org/science/biology",
        "https://mail.google.com/mail/u/0/#inbox",
        "https://calendar.google.com/calendar/r",
        "https://drive.google.com/drive/my-drive",
        "https://openai.com/research",
      )

    val falsePositives =
      benignUrls.filter { url ->
        AdultContentMatcher.isBlockedContent(url, listOf("Welcome", "Main Content", "Navigation"))
      }

    assertTrue("False positives detected: $falsePositives", falsePositives.isEmpty())
  }

  @Test
  fun trickyBenignSubstringsDualMeaningWordsAndMedicalPages_zeroFalsePositives() {
    val trickyGoodUrls =
      listOf(
        // Substring collision traps (must NOT block)
        "https://jerome.com/",
        "https://www.stjerome.org/",
        "https://aeromed.com/",
        "https://www.milford.edu/",
        "https://milfordsound.nz/",
        "https://missavenue.com/",
        "https://sussexcam.co.uk/",
        "https://middlesexvideo.com/",
        "https://essexchat.org/",
        // Dual-meaning domain words (must NOT block on benign pages)
        "https://cum-laude.edu/",
        "https://magna-cum-laude.org/",
        "https://ford-escort.com/",
        "https://wander-lust.com/",
        "https://naked-wines.com/",
        "https://naked-security.sophos.com/",
        "https://nude-cosmetics.com/",
        "https://bois.com/",
        "https://www.shameless.com/",
        "https://sex-education.org/",
        // Everyday Google searches with dual-meaning words (must NOT block)
        "https://www.google.com/search?q=Moby+Dick+summary",
        "https://www.google.com/search?q=Dicks+Sporting+Goods",
        "https://www.google.com/search?q=Ford+Escort+parts",
        "https://www.google.com/search?q=naked+cake+recipe",
        "https://www.google.com/search?q=paint+stripper+home+depot",
        "https://www.google.com/search?q=biological+sex+chromosomes",
        "https://www.google.com/search?q=concrete+vibrator+tool",
      )

    val blockedUrls =
      trickyGoodUrls.filter { url ->
        AdultContentMatcher.isBlockedContent(
          url,
          listOf("Home", "About Us", "Products & Documentation"),
        )
      }
    assertTrue("Tricky benign URLs were falsely blocked: $blockedUrls", blockedUrls.isEmpty())

    // Medical / Wikipedia articles discussing clinical sexuality terms must NOT block
    assertFalse(
      AdultContentMatcher.isBlockedContent(
        "https://www.webmd.com/sex-relationships/guide",
        listOf(
          "Understanding human orgasm and reproductive health",
          "Medical facts about masturbation and sexual wellness",
          "Psychology of fetish and erotic attraction",
        ),
      )
    )
    assertFalse(
      AdultContentMatcher.isBlockedContent(
        "https://en.wikipedia.org/wiki/Human_sexuality",
        listOf(
          "Human sexuality includes biological sex, orgasm, and erotic literature",
          "Clinical overview and historical context",
        ),
      )
    )
  }

  @Test
  fun epornAndSearchBarTyping_neverBlockedWithoutThreePageEvidences() {
    // Typing plain text or search queries never blocks on its own
    assertFalse(AdultContentMatcher.isBlockedContent("eporn", emptyList()))
    assertFalse(AdultContentMatcher.isBlockedContent("eporn", listOf("Google Search")))
    assertFalse(AdultContentMatcher.isBlockedContent("porn", emptyList()))

    // Search results for "eporn" with < 3 unique explicit evidences are allowed
    assertFalse(
      AdultContentMatcher.isBlockedContent(
        "https://www.google.com/search?q=eporn",
        listOf("Search Results for eporn", "Did you mean: Epson?"),
      )
    )

    // Search results for "eporn" with 3+ unique explicit evidences are blocked
    assertTrue(
      AdultContentMatcher.isBlockedContent(
        "https://www.google.com/search?q=eporn",
        listOf("Watch Free Porn", "XXX Adult Videos", "NSFW Clips"),
      )
    )

    // Unlisted domain contributes at most 1 host evidence (even with multiple words in host)
    assertFalse(
      AdultContentMatcher.isBlockedContent(
        "https://free-porn-xxx-cam.example/",
        listOf("Home", "About Us"),
      )
    )
    assertFalse(
      AdultContentMatcher.isBlockedContent(
        "https://eporn.com/",
        listOf("Home", "Documentation"),
      )
    )

    // Unlisted domain + 2 page evidences (total 3) blocks; listed eporner.com blocks immediately
    assertTrue(
      AdultContentMatcher.isBlockedContent(
        "https://eporn.com/",
        listOf("Free XXX Videos", "Live Sex Cams"),
      )
    )
    assertTrue(AdultContentMatcher.isAdultUrlOrQuery("https://eporner.com/"))
  }
}
