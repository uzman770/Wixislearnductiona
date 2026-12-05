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

  // Unambiguous stems checked inside joined hostname / URL labels without spaces
  private val URL_SUBSTRING_STEMS =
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
      "blowjob",
      "handjob",
      "deepthroat",
      "creampie",
      "gangbang",
      "bukkake",
      "camgirl",
      "sexcam",
      "sexchat",
      "sexvideo",
      "sexsite",
      "livecam",
      "erotica",
      "milf",
      "bdsm",
      "futanari",
      "ahegao",
      "shemale",
      "redgifs",
      "erome",
    )

  // Whole-token keywords matched after tokenizing URL paths, host labels, and search queries
  private val URL_WHOLE_TOKENS =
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

  // Explicit page-title/heading tokens (omits ambiguous words like "sex" or "adult" alone to avoid false positives)
  private val PAGE_EXPLICIT_TOKENS =
    setOf(
      "porn",
      "porno",
      "pornography",
      "xxx",
      "hentai",
      "nsfw",
      "pornhub",
      "xvideos",
      "xnxx",
      "xhamster",
      "redtube",
      "youporn",
      "spankbang",
      "chaturbate",
      "stripchat",
      "bongacams",
      "livejasmin",
      "onlyfans",
      "fansly",
      "brazzers",
      "bangbros",
      "rule34",
      "nhentai",
      "redgifs",
      "erome",
      "milf",
      "bdsm",
      "blowjob",
      "handjob",
      "creampie",
      "gangbang",
      "bukkake",
      "deepthroat",
      "camgirl",
      "camgirls",
      "sexcam",
      "sexcams",
      "pussy",
      "dildo",
      "fap",
    )

  private val PAGE_EXPLICIT_PHRASES =
    listOf(
      "adult video",
      "adult videos",
      "adult site",
      "adult sites",
      "adult content",
      "adult entertainment",
      "adult cam",
      "adult cams",
      "adult chat",
      "free sex video",
      "free sex videos",
      "watch sex",
      "live sex",
      "hot sex",
      "sex video",
      "sex videos",
      "sex cam",
      "sex cams",
      "sex chat",
      "nude girls",
      "nude pics",
      "nude videos",
      "naked girls",
      "18+ only",
      "18+ videos",
    )

  private val SEARCH_QUERY_KEYS = setOf("q", "query", "p", "search_query", "k", "wd", "text")

  private val TOKEN_SPLIT_REGEX = Regex("[^a-z0-9]+")

  fun isAdultUrlOrQuery(browserBarText: String): Boolean {
    val trimmed = browserBarText.trim().lowercase()
    if (trimmed.isEmpty()) return false
    if (
      trimmed.startsWith("chrome://") ||
        trimmed.startsWith("about:") ||
        trimmed.startsWith("file://") ||
        trimmed.startsWith("edge://")
    ) {
      return false
    }

    val decoded = safeUrlDecode(trimmed)
    val withoutScheme =
      trimmed.removePrefix("https://").removePrefix("http://").removePrefix("www.")
    val hostPort = withoutScheme.substringBefore("/").substringBefore("?").substringBefore("#")
    val host = hostPort.substringBefore(":")

    // 1. Check host against known adult domains and adult TLDs if it looks like a web host
    if (host.contains(".") && !host.contains(" ")) {
      val tld = host.substringAfterLast(".")
      if (ADULT_TLDS.contains(tld)) return true

      if (KNOWN_ADULT_DOMAINS.any { domain -> host == domain || host.endsWith(".$domain") }) {
        return true
      }

      if (URL_SUBSTRING_STEMS.any { stem -> host.contains(stem) }) {
        return true
      }
    }

    // 2. Check search query parameters (?q=..., ?p=..., etc.) if present
    val queryPart = trimmed.substringAfter("?", "").substringBefore("#")
    if (queryPart.isNotEmpty()) {
      val pairs = queryPart.split("&")
      for (pair in pairs) {
        val key = pair.substringBefore("=").lowercase()
        if (SEARCH_QUERY_KEYS.contains(key)) {
          val queryVal = safeUrlDecode(pair.substringAfter("=", ""))
          if (containsAdultUrlTokensOrStems(queryVal)) return true
        }
      }
    }

    // 3. Check full URL path + tokens (or raw search text in omnibox)
    return containsAdultUrlTokensOrStems(decoded)
  }

  fun isAdultPageText(visibleTexts: List<String>): Boolean {
    if (visibleTexts.isEmpty()) return false
    for (raw in visibleTexts) {
      val lower = raw.trim().lowercase()
      if (lower.length < 3) continue
      if (PAGE_EXPLICIT_PHRASES.any { phrase -> lower.contains(phrase) }) {
        return true
      }
      val tokens = lower.split(TOKEN_SPLIT_REGEX)
      if (tokens.any { token -> token.isNotEmpty() && PAGE_EXPLICIT_TOKENS.contains(token) }) {
        return true
      }
    }
    return false
  }

  private fun containsAdultUrlTokensOrStems(text: String): Boolean {
    val lower = text.lowercase()
    if (PAGE_EXPLICIT_PHRASES.any { phrase -> lower.contains(phrase) }) {
      return true
    }
    val tokens = lower.split(TOKEN_SPLIT_REGEX)
    for (token in tokens) {
      if (token.isEmpty()) continue
      if (URL_WHOLE_TOKENS.contains(token)) return true
      if (URL_SUBSTRING_STEMS.any { stem -> token.contains(stem) }) return true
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
