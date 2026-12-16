package com.example

import androidx.compose.ui.text.font.FontWeight
import com.example.ui.formatDictionaryReply
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DictionaryTextFormatterTest {

  @Test
  fun boldsSingleAndDoubleAsteriskSpans() {
    val input = "*Part of speech:* Noun\n**Meaning:** A **brief** and *clear* answer."
    val result = formatDictionaryReply(input)

    assertEquals("Part of speech: Noun\nMeaning: A brief and clear answer.", result.text)

    val boldTexts =
      result.spanStyles
        .filter { it.item.fontWeight == FontWeight.Bold }
        .map { result.text.substring(it.start, it.end) }

    assertEquals(listOf("Part of speech:", "Meaning:", "brief", "clear"), boldTexts)
  }

  @Test
  fun leavesBulletAsterisksAndUnmatchedAsterisksLiteral() {
    val input = "* First item with *unmatched\n* Second *bold* item"
    val result = formatDictionaryReply(input)

    assertEquals("* First item with *unmatched\n* Second bold item", result.text)

    val boldTexts =
      result.spanStyles
        .filter { it.item.fontWeight == FontWeight.Bold }
        .map { result.text.substring(it.start, it.end) }

    assertEquals(listOf("bold"), boldTexts)
    assertTrue(result.text.startsWith("* First item"))
  }
}
