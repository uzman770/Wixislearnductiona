package com.example.ui

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle

fun formatDictionaryReply(raw: String): AnnotatedString {
  if (raw.isEmpty()) return AnnotatedString("")
  return buildAnnotatedString {
    val lines = raw.split("\n")
    lines.forEachIndexed { lineIndex, line ->
      appendFormattedLine(line)
      if (lineIndex < lines.lastIndex) {
        append('\n')
      }
    }
  }
}

private fun AnnotatedString.Builder.appendFormattedLine(line: String) {
  var i = 0
  val len = line.length
  while (i < len) {
    if (line[i] == '*') {
      // Try **bold** first
      if (i + 1 < len && line[i + 1] == '*') {
        val closeIdx = findClosingDoubleAsterisk(line, i + 2)
        if (closeIdx != -1) {
          val inner = line.substring(i + 2, closeIdx)
          withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
            append(inner)
          }
          i = closeIdx + 2
          continue
        }
      }

      // Try *bold* (ignore bullet prefixes like "* item" where '*' is followed by whitespace)
      if (i + 1 < len && !line[i + 1].isWhitespace() && line[i + 1] != '*') {
        val closeIdx = findClosingSingleAsterisk(line, i + 1)
        if (closeIdx != -1) {
          val inner = line.substring(i + 1, closeIdx)
          withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
            append(inner)
          }
          i = closeIdx + 1
          continue
        }
      }
    }

    append(line[i])
    i++
  }
}

private fun findClosingDoubleAsterisk(line: String, startFrom: Int): Int {
  var idx = startFrom
  while (idx + 1 < line.length) {
    if (line[idx] == '*' && line[idx + 1] == '*') {
      if (idx > startFrom) {
        return idx
      }
    }
    idx++
  }
  return -1
}

private fun findClosingSingleAsterisk(line: String, startFrom: Int): Int {
  var idx = startFrom
  while (idx < line.length) {
    if (line[idx] == '*') {
      val prevIsSpace = idx > startFrom && line[idx - 1].isWhitespace()
      val isDouble = idx + 1 < line.length && line[idx + 1] == '*'
      if (!prevIsSpace && !isDouble && idx > startFrom) {
        return idx
      }
    }
    idx++
  }
  return -1
}
