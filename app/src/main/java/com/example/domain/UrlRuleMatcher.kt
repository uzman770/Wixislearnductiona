package com.example.domain

object UrlRuleMatcher {

  fun normalizePattern(rawInput: String): String {
    var s = rawInput.trim().lowercase()
    if (s.isEmpty()) return ""
    s = s.removePrefix("https://").removePrefix("http://")
    s = s.removePrefix("www.")
    s = s.substringBefore("#").substringBefore("?")
    while (s.endsWith("/")) {
      s = s.dropLast(1)
    }
    return s.trim()
  }

  fun isValidPattern(normalized: String): Boolean {
    if (normalized.isBlank() || normalized.contains(" ")) return false
    val host = normalized.substringBefore("/").substringBefore(":")
    return host.contains(".") && !host.startsWith(".") && !host.endsWith(".")
  }

  fun matchesBrowserText(browserBarText: String, normalizedRule: String): Boolean {
    if (normalizedRule.isBlank()) return false
    val trimmed = browserBarText.trim().lowercase()
    if (trimmed.isEmpty() || trimmed.contains(" ")) return false

    // Ignore non-web internal schemes
    if (
      trimmed.startsWith("chrome://") ||
        trimmed.startsWith("about:") ||
        trimmed.startsWith("file://") ||
        trimmed.startsWith("edge://")
    ) {
      return false
    }

    val stripped = trimmed.removePrefix("https://").removePrefix("http://")
    val candidateHostPort = stripped.substringBefore("/").substringBefore("?").substringBefore("#")
    val candidateHost = candidateHostPort.substringBefore(":")
    if (!candidateHost.contains(".")) return false

    val candidatePath =
      if (stripped.contains("/")) "/" + stripped.substringAfter("/").substringBefore("#") else ""

    val ruleHost = normalizedRule.substringBefore("/").substringBefore(":")
    val rulePath =
      if (normalizedRule.contains("/")) "/" + normalizedRule.substringAfter("/") else ""

    val hostMatches = candidateHost == ruleHost || candidateHost.endsWith(".$ruleHost")
    if (!hostMatches) return false

    if (rulePath.isEmpty()) return true
    return candidatePath == rulePath ||
      candidatePath.startsWith("$rulePath/") ||
      candidatePath.startsWith("$rulePath?")
  }
}
