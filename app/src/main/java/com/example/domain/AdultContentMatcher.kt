package com.example.domain

import java.net.IDN
import java.text.Normalizer

object AdultContentMatcher {

  private val ADULT_TLDS = setOf("xxx", "adult", "porn", "sex", "sexy")

  // Curated offline set of major adult domains & portals (matched by exact host or subdomain)
  private val KNOWN_ADULT_DOMAINS =
    setOf(
      "pornhub.com",
      "pornhub.org",
      "pornhub.net",
      "pornhubpremium.com",
      "xvideos.com",
      "xvideos.red",
      "xvideos.net",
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
      "missav.ai",
      "jable.tv",
      "javhd.com",
      "javmost.com",
      "javbus.com",
      "chaturbate.com",
      "chaturbate.tv",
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
      "adultsite.com",
      "adult.com",
      "adultempire.com",
      "adultdvdempire.com",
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
      "cambro.io",
      "boyfriendtv.pro",
      "xorgasmo.com",
      "18lust.com",
      "3movs.blog",
      "11pornxxx.com",
      "blackchubbyporn.com",
      "cuckoldwish.com",
    )

  // Host tokens/stems on UNLISTED domains contribute at most 1 combined evidence toward the 3-evidence rule
  private val UNLISTED_HOST_CLUE_TOKENS =
    setOf(
      "porn",
      "porno",
      "pornography",
      "xxx",
      "nsfw",
      "hentai",
      "fap",
      "milf",
      "bdsm",
      "camgirl",
      "camgirls",
      "sexcam",
      "sexcams",
      "boobs",
      "tits",
      "pussy",
      "dildo",
      "orgasm",
      "slut",
      "sluts",
      "adult",
      "18plus",
      "sex",
      "sexy",
      "nude",
      "nudes",
      "naked",
      "escort",
      "escorts",
      "cam",
      "cams",
      "webcam",
      "erotic",
      "erotica",
      "lewd",
      "uncensored",
      "tube",
    )

  private val UNLISTED_HOST_CLUE_STEMS = listOf("porn", "porno", "hentai", "nsfw")

  // Common Cyrillic, Greek, and Latin homoglyphs mapped to ASCII equivalents for lookalike detection
  private val CONFUSABLE_CHAR_MAP =
    mapOf(
      'а' to "a",
      'в' to "b",
      'с' to "c",
      'ԁ' to "d",
      'е' to "e",
      'ё' to "e",
      'є' to "e",
      'ғ' to "f",
      'ɡ' to "g",
      'һ' to "h",
      'н' to "h",
      'і' to "i",
      'ї' to "i",
      'ӏ' to "l",
      'ј' to "j",
      'к' to "k",
      'қ' to "k",
      'м' to "m",
      'ո' to "n",
      'о' to "o",
      'ө' to "o",
      'р' to "p",
      'ԛ' to "q",
      'г' to "r",
      'ѕ' to "s",
      'т' to "t",
      'у' to "y",
      'ү' to "y",
      'ѵ' to "v",
      'ԝ' to "w",
      'х' to "x",
      'α' to "a",
      'β' to "b",
      'ε' to "e",
      'ζ' to "z",
      'η' to "n",
      'ι' to "i",
      'κ' to "k",
      'μ' to "m",
      'ν' to "v",
      'ο' to "o",
      'ρ' to "p",
      'ς' to "c",
      'σ' to "o",
      'τ' to "t",
      'υ' to "u",
      'χ' to "x",
      'ø' to "o",
      'ł' to "l",
      'đ' to "d",
      'ð' to "d",
      'þ' to "p",
      'ı' to "i",
      'ℓ' to "l",
      'ß' to "ss",
    )


  // Canonicalized unambiguous adult-entertainment page tokens (excludes clinical/educational terms like orgasm, masturbation, fetish, erotic so medical/Wikipedia articles are safe)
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
      "free sex" to "free_sex",
      "free sex video" to "sex_video",
      "free sex videos" to "sex_video",
      "watch sex" to "sex_video",
      "live sex" to "live_sex",
      "hot sex" to "hot_sex",
      "sex video" to "sex_video",
      "sex videos" to "sex_video",
      "sex clips" to "sex_video",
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
      "escort service" to "escort_service",
      "escorts near" to "escort_service",
    )

  private val TOKEN_SPLIT_REGEX = Regex("[^a-z0-9]+")
  private val COMBINING_MARKS_REGEX = Regex("\\p{InCombiningDiacriticalMarks}+")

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
   * Checks ONLY whether the bar text is a listed adult domain, adult TLD, or homoglyph/Punycode
   * lookalike of a listed adult domain. Never inspects paths, search queries, or non-URL text.
   */
  fun isAdultUrlOrQuery(browserBarText: String): Boolean {
    val trimmed = browserBarText.trim().lowercase()
    if (trimmed.isEmpty()) return false
    if (isInternalScheme(trimmed)) return false

    val host = extractHost(trimmed) ?: return false
    val skeletonHost = normalizeHostSkeleton(host)
    return isKnownOrExplicitAdultHost(host) || isKnownOrExplicitAdultHost(skeletonHost)
  }

  /**
   * Verifies doubtful / unlisted sites and search results by requiring [requiredEvidences]
   * (default 3) unique signals across page title, visible content, and at most 1 host clue.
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

    // 1. At most 1 combined host clue from an unlisted domain name (never blocks on its own)
    if (!browserBarText.isNullOrBlank()) {
      val trimmed = browserBarText.trim().lowercase()
      if (!isInternalScheme(trimmed)) {
        val host = extractHost(trimmed)
        if (host != null) {
          val skeleton = normalizeHostSkeleton(host)
          val hostWithoutTld = skeleton.substringBeforeLast(".")
          val hostTokens = hostWithoutTld.split(TOKEN_SPLIT_REGEX)
          val hasHostClue =
            hostTokens.any { token -> UNLISTED_HOST_CLUE_TOKENS.contains(token) } ||
              UNLISTED_HOST_CLUE_STEMS.any { stem -> hostWithoutTld.contains(stem) }
          if (hasHostClue) {
            evidences.add("host_clue")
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

  internal fun normalizeHostSkeleton(host: String): String {
    val unicodeHost =
      runCatching { IDN.toUnicode(host) }.getOrDefault(host).lowercase()
    val decomposed = Normalizer.normalize(unicodeHost, Normalizer.Form.NFD)
    val noMarks = COMBINING_MARKS_REGEX.replace(decomposed, "")
    val out = StringBuilder(noMarks.length)
    for (ch in noMarks) {
      val mapped = CONFUSABLE_CHAR_MAP[ch]
      if (mapped != null) {
        out.append(mapped)
      } else {
        out.append(ch)
      }
    }
    return out.toString().removePrefix("www.")
  }

  private fun isKnownOrExplicitAdultHost(host: String): Boolean {
    val tld = host.substringAfterLast(".")
    if (ADULT_TLDS.contains(tld)) return true

    return KNOWN_ADULT_DOMAINS.any { domain -> host == domain || host.endsWith(".$domain") }
  }
}
