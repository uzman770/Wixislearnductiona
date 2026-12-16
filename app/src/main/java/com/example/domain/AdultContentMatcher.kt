package com.example.domain

import java.net.URLDecoder

object AdultContentMatcher {

  private val ADULT_TLDS = setOf("xxx", "adult", "porn", "sex", "sexy")

  // Curated offline set of major adult domains & portals (matched by exact host or subdomain)
  private val KNOWN_ADULT_DOMAINS =
    setOf(
      "pornhub.com",
      "pornhub.org",
      "pornhubpremium.com",
      "xvideos.com",
      "xvideos2.com",
      "xvideos.es",
      "xnxx.com",
      "xnxx2.com",
      "xnxx.tv",
      "xhamster.com",
      "xhamster2.com",
      "xhamster.desi",
      "xhamsterlive.com",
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
      "missav.ws",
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
      "adultfriendfinder.com",
      "ashleymadison.com",
      "literotica.com",
      "motherless.com",
      "heavy-r.com",
      "efukt.com",
      "theync.com",
      "rule34.xxx",
      "rule34.paheal.net",
      "rule34video.com",
      "e621.net",
      "nhentai.net",
      "hanime.tv",
      "hentaihaven.xxx",
      "fakku.net",
      "gelbooru.com",
      "danbooru.donmai.us",
      "xbooru.com",
      "luscious.net",
      "8muses.com",
      "asmhentai.com",
      "hitomi.la",
      "tsumino.com",
      "imhentai.xxx",
      "hdporncomics.com",
      "multporn.net",
      "sex.com",
      "porn.com",
      "xxx.com",
      "pornmd.com",
      "fuq.com",
      "findtubes.com",
      "nudevista.com",
      "lobstertube.com",
      "4tube.com",
      "3movs.com",
      "alohatube.com",
      "alphaporno.com",
      "analdin.com",
      "bigporn.com",
      "bois.com",
      "boundhub.com",
      "camwhores.tv",
      "cliphunter.com",
      "deviantclip.com",
      "extremetube.com",
      "fapality.com",
      "fapdu.com",
      "fapster.xxx",
      "freeones.com",
      "fux.com",
      "gaymaletube.com",
      "gaytube.com",
      "hdsex.org",
      "homemade.xxx",
      "hotmovs.com",
      "iceporn.com",
      "joymii.com",
      "keezmovies.com",
      "madthumbs.com",
      "nu-bay.com",
      "ok.xxx",
      "overthumbs.com",
      "pandamovies.pw",
      "perfectgirls.net",
      "porndoe.com",
      "pornerbros.com",
      "pornflip.com",
      "pornhost.com",
      "pornid.xxx",
      "pornjam.com",
      "pornkai.com",
      "pornrox.com",
      "pornstreams.tv",
      "porntube.com",
      "proporn.com",
      "pussyspace.com",
      "sexu.com",
      "shameless.com",
      "slutload.com",
      "spankwire.com",
      "stileproject.com",
      "submityourflicks.com",
      "taxi69.com",
      "tiava.com",
      "tjoob.com",
      "top1porn.com",
      "txxx.tube",
      "updatetube.com",
      "vporn.tv",
      "watchersweb.com",
      "wetplace.com",
      "xcafe.com",
      "xfantazy.com",
      "xmxx.com",
      "xozilla.com",
      "xxxfiles.com",
      "xxxkinky.com",
      "xxxbunker.com",
      "yespornplease.sexy",
      "zbporn.com",
    )

  // Unambiguous adult stems checked ONLY inside domain/hostnames (never URL paths or non-search tokens)
  private val DOMAIN_SUBSTRING_STEMS =
    listOf(
      "porn",
      "porno",
      "hentai",
      "nsfw",
      "xvideos",
      "pornhub",
      "xhamster",
      "xnxx",
      "redtube",
      "youporn",
      "spankbang",
      "chaturbate",
      "stripchat",
      "bongacams",
      "livejasmin",
      "onlyfans",
      "rule34",
      "nhentai",
      "camgirl",
      "sexcam",
      "sexchat",
      "sexvideo",
      "sexsite",
      "erotica",
      "milf",
      "bdsm",
      "futanari",
      "ahegao",
      "redgifs",
      "erome",
    )

  // Whole labels checked inside domain names (e.g., sex.example.com or nsfw-hub.net)
  private val DOMAIN_WHOLE_LABELS =
    setOf("xxx", "sex", "sexy", "nsfw", "nude", "nudes", "fap", "porn", "hentai")

  // Doubtful/weak domain clues that contribute 1 evidence toward the 3-evidence rule on unlisted sites
  private val DOUBTFUL_HOST_CLUES =
    mapOf(
      "adult" to "host_adult",
      "18plus" to "host_18plus",
      "escort" to "host_escort",
      "cam" to "host_cam",
      "cams" to "host_cam",
      "webcam" to "host_cam",
      "fetish" to "host_fetish",
      "erotic" to "host_erotic",
      "naked" to "host_naked",
      "boobs" to "host_boobs",
      "tits" to "host_tits",
      "lewd" to "host_lewd",
      "uncensored" to "host_uncensored",
    )

  // Explicit search query tokens (checked ONLY on recognized search engines or plain omnibox searches)
  private val SEARCH_WHOLE_TOKENS =
    setOf(
      "xxx",
      "sex",
      "sexy",
      "porn",
      "porno",
      "pornography",
      "hentai",
      "nsfw",
      "nude",
      "nudes",
      "naked",
      "boobs",
      "tits",
      "pussy",
      "cock",
      "dick",
      "dildo",
      "vibrator",
      "fetish",
      "erotic",
      "erotica",
      "milf",
      "bdsm",
      "escort",
      "escorts",
      "stripper",
      "strippers",
      "camgirl",
      "camgirls",
      "webcamgirl",
      "fap",
      "onlyfans",
      "fansly",
      "chaturbate",
      "stripchat",
      "brazzers",
      "playboy",
      "hustler",
      "rule34",
      "nhentai",
      "redgifs",
      "erome",
      "javhd",
      "missav",
      "blowjob",
      "handjob",
      "creampie",
      "gangbang",
      "bukkake",
      "deepthroat",
      "anal",
      "orgasm",
      "masturbate",
      "masturbation",
    )

  // Canonicalized explicit page tokens for unlisted-site 3-evidence scoring
  private val PAGE_EXPLICIT_TOKEN_CANONICAL =
    mapOf(
      "porn" to "porn",
      "porno" to "porn",
      "pornography" to "porn",
      "xxx" to "xxx",
      "hentai" to "hentai",
      "nsfw" to "nsfw",
      "pornhub" to "pornhub",
      "xvideos" to "xvideos",
      "xnxx" to "xnxx",
      "xhamster" to "xhamster",
      "redtube" to "redtube",
      "youporn" to "youporn",
      "spankbang" to "spankbang",
      "chaturbate" to "chaturbate",
      "stripchat" to "stripchat",
      "bongacams" to "bongacams",
      "livejasmin" to "livejasmin",
      "onlyfans" to "onlyfans",
      "fansly" to "fansly",
      "brazzers" to "brazzers",
      "bangbros" to "bangbros",
      "rule34" to "rule34",
      "nhentai" to "nhentai",
      "redgifs" to "redgifs",
      "erome" to "erome",
      "milf" to "milf",
      "bdsm" to "bdsm",
      "blowjob" to "blowjob",
      "handjob" to "handjob",
      "creampie" to "creampie",
      "gangbang" to "gangbang",
      "bukkake" to "bukkake",
      "deepthroat" to "deepthroat",
      "camgirl" to "camgirl",
      "camgirls" to "camgirl",
      "sexcam" to "sexcam",
      "sexcams" to "sexcam",
      "pussy" to "pussy",
      "dildo" to "dildo",
      "fap" to "fap",
      "erotica" to "erotica",
      "erotic" to "erotica",
      "nudes" to "nudes",
      "masturbate" to "masturbation",
      "masturbation" to "masturbation",
      "orgasm" to "orgasm",
      "fetish" to "fetish",
    )

  // Explicit multi-word phrases mapped to canonical concept keys so variations don't double-count
  private val PAGE_EXPLICIT_PHRASE_CANONICAL =
    listOf(
      "adult video" to "adult_video",
      "adult videos" to "adult_video",
      "adult site" to "adult_site",
      "adult sites" to "adult_site",
      "adult content" to "adult_content",
      "adult entertainment" to "adult_entertainment",
      "adult cam" to "sex_cam",
      "adult cams" to "sex_cam",
      "adult chat" to "sex_chat",
      "free sex video" to "sex_video",
      "free sex videos" to "sex_video",
      "watch sex" to "sex_video",
      "live sex" to "live_sex",
      "hot sex" to "hot_sex",
      "sex video" to "sex_video",
      "sex videos" to "sex_video",
      "sex cam" to "sex_cam",
      "sex cams" to "sex_cam",
      "sex chat" to "sex_chat",
      "nude girls" to "nude_girls",
      "nude pics" to "nude_pics",
      "nude videos" to "nude_videos",
      "naked girls" to "nude_girls",
      "18+ only" to "18_plus",
      "18+ videos" to "18_plus",
      "explicit content" to "explicit_content",
      "hot girls live" to "live_cam_girls",
      "amateur clips" to "amateur_clips",
    )

  private val SEARCH_ENGINE_DOMAINS =
    setOf(
      "google.com",
      "bing.com",
      "duckduckgo.com",
      "yahoo.com",
      "search.yahoo.com",
      "search.brave.com",
      "ecosia.org",
      "qwant.com",
      "startpage.com",
      "yandex.com",
      "yandex.ru",
      "baidu.com",
      "ask.com",
      "perplexity.ai",
      "kagi.com",
      "dogpile.com",
      "searx.be",
    )

  private val SEARCH_QUERY_KEYS = setOf("q", "query", "p", "search_query", "k", "wd", "text")

  private val TOKEN_SPLIT_REGEX = Regex("[^a-z0-9]+")

  const val REQUIRED_UNLISTED_EVIDENCES = 3

  fun isBlockedContent(browserBarText: String?, pageTexts: List<String>): Boolean {
    if (!browserBarText.isNullOrBlank() && isAdultUrlOrQuery(browserBarText)) {
      return true
    }
    return evaluateUnlistedSite(
      browserBarText = browserBarText,
      pageTexts = pageTexts,
      requiredEvidences = REQUIRED_UNLISTED_EVIDENCES,
    )
  }

  /**
   * Checks ONLY:
   * 1. The domain/hostname (never URL path segments, video IDs, or non-search params like ?pwd=...)
   * 2. Search query parameters when on a recognized search engine, OR plain non-URL search text
   */
  fun isAdultUrlOrQuery(browserBarText: String): Boolean {
    val trimmed = browserBarText.trim().lowercase()
    if (trimmed.isEmpty()) return false
    if (isInternalScheme(trimmed)) return false

    val host = extractHost(trimmed)

    // 1. If it looks like a web host, inspect ONLY the domain/host (never paths or non-search params)
    if (host != null) {
      if (isKnownOrExplicitAdultHost(host)) return true

      // Only inspect search query parameters on recognized search engine domains
      if (isSearchEngineHost(host)) {
        val queryPart = trimmed.substringAfter("?", "").substringBefore("#")
        if (queryPart.isNotEmpty()) {
          val pairs = queryPart.split("&")
          for (pair in pairs) {
            val key = pair.substringBefore("=").lowercase()
            if (SEARCH_QUERY_KEYS.contains(key)) {
              val queryVal = safeUrlDecode(pair.substringAfter("=", ""))
              if (containsAdultSearchTokensOrStems(queryVal)) return true
            }
          }
        }
      }
      return false
    }

    // 2. Plain omnibox search text (not a URL/domain)
    return containsAdultSearchTokensOrStems(safeUrlDecode(trimmed))
  }

  /**
   * Verifies doubtful / unlisted sites by requiring [requiredEvidences] (default 3) unique
   * signals across page title, visible content, and weak host clues.
   * Repeated instances of the same term/concept only count once.
   */
  fun evaluateUnlistedSite(
    browserBarText: String?,
    pageTexts: List<String>,
    requiredEvidences: Int = REQUIRED_UNLISTED_EVIDENCES,
  ): Boolean {
    val evidences = collectUniquePageEvidences(browserBarText, pageTexts)
    return evidences.size >= requiredEvidences
  }

  fun isAdultPageText(
    visibleTexts: List<String>,
    requiredEvidences: Int = REQUIRED_UNLISTED_EVIDENCES,
  ): Boolean {
    return evaluateUnlistedSite(
      browserBarText = null,
      pageTexts = visibleTexts,
      requiredEvidences = requiredEvidences,
    )
  }

  fun collectUniquePageEvidences(browserBarText: String?, pageTexts: List<String>): Set<String> {
    val evidences = LinkedHashSet<String>()

    // 1. Weak host clues from unlisted domain name (if present)
    if (!browserBarText.isNullOrBlank()) {
      val trimmed = browserBarText.trim().lowercase()
      if (!isInternalScheme(trimmed)) {
        val host = extractHost(trimmed)
        if (host != null) {
          val hostTokens = host.split(TOKEN_SPLIT_REGEX)
          for (token in hostTokens) {
            DOUBTFUL_HOST_CLUES[token]?.let { evidences.add(it) }
          }
        }
      }
    }

    // 2. Unique explicit phrases and tokens from page title, headings, and visible body text
    for (raw in pageTexts) {
      val lower = raw.trim().lowercase()
      if (lower.length < 3) continue

      for ((phrase, canonicalKey) in PAGE_EXPLICIT_PHRASE_CANONICAL) {
        if (lower.contains(phrase)) {
          evidences.add("phrase:$canonicalKey")
        }
      }

      val tokens = lower.split(TOKEN_SPLIT_REGEX)
      for (token in tokens) {
        if (token.isEmpty()) continue
        PAGE_EXPLICIT_TOKEN_CANONICAL[token]?.let { canonicalKey ->
          evidences.add("token:$canonicalKey")
        }
      }
    }

    return evidences
  }

  private fun isInternalScheme(trimmedLower: String): Boolean {
    return trimmedLower.startsWith("chrome://") ||
      trimmedLower.startsWith("about:") ||
      trimmedLower.startsWith("file://") ||
      trimmedLower.startsWith("edge://")
  }

  internal fun extractHost(trimmedLowerUrl: String): String? {
    val withoutScheme =
      trimmedLowerUrl
        .removePrefix("https://")
        .removePrefix("http://")
        .removePrefix("www.")
    val authority = withoutScheme.substringBefore("/").substringBefore("?").substringBefore("#")
    if (authority.contains(" ")) return null
    val hostOnly = authority.substringAfterLast("@").substringBefore(":")
    if (!hostOnly.contains(".") || hostOnly.startsWith(".") || hostOnly.endsWith(".")) {
      return null
    }
    return hostOnly
  }

  private fun isKnownOrExplicitAdultHost(host: String): Boolean {
    val tld = host.substringAfterLast(".")
    if (ADULT_TLDS.contains(tld)) return true

    if (KNOWN_ADULT_DOMAINS.any { domain -> host == domain || host.endsWith(".$domain") }) {
      return true
    }

    val hostWithoutTld = host.substringBeforeLast(".")
    if (DOMAIN_SUBSTRING_STEMS.any { stem -> hostWithoutTld.contains(stem) }) {
      return true
    }

    val hostLabels = hostWithoutTld.split(TOKEN_SPLIT_REGEX)
    return hostLabels.any { label -> label.isNotEmpty() && DOMAIN_WHOLE_LABELS.contains(label) }
  }

  private fun isSearchEngineHost(host: String): Boolean {
    if (host == "google" || host.startsWith("google.") || host.contains(".google.")) return true
    if (host.startsWith("yandex.") || host.contains(".yandex.")) return true
    return SEARCH_ENGINE_DOMAINS.any { domain -> host == domain || host.endsWith(".$domain") }
  }

  private fun containsAdultSearchTokensOrStems(text: String): Boolean {
    val lower = text.lowercase()
    if (PAGE_EXPLICIT_PHRASE_CANONICAL.any { (phrase, _) -> lower.contains(phrase) }) {
      return true
    }
    val tokens = lower.split(TOKEN_SPLIT_REGEX)
    for (token in tokens) {
      if (token.isEmpty()) continue
      if (SEARCH_WHOLE_TOKENS.contains(token)) return true
      if (DOMAIN_SUBSTRING_STEMS.any { stem -> token.contains(stem) }) return true
    }
    return false
  }

  private fun safeUrlDecode(value: String): String {
    return try {
      URLDecoder.decode(value.replace("+", " "), "UTF-8").lowercase()
    } catch (_: Exception) {
      value.lowercase()
    }
  }
}
