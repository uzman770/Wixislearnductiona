package com.example.data.repository

import com.example.data.local.VaultPreferences
import com.example.data.remote.GroqApiService
import com.example.data.remote.GroqChatRequest
import com.example.data.remote.GroqChatResponse
import com.example.data.remote.GroqMessage
import com.example.data.remote.GroqNetworkModule
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import retrofit2.HttpException

sealed interface LookupResult {
  data class Success(val formattedReply: String) : LookupResult

  data object MissingApiKey : LookupResult

  data class Error(val message: String) : LookupResult
}

class DictionaryRepository(
  private val vaultPreferences: VaultPreferences,
  private val groqApiService: GroqApiService = GroqNetworkModule.apiService,
) {
  private val errorResponseAdapter =
    GroqNetworkModule.moshi.adapter(GroqChatResponse::class.java)

  val groqApiKey: Flow<String> = vaultPreferences.groqApiKey

  suspend fun saveApiKey(key: String) {
    vaultPreferences.saveGroqApiKey(key)
  }

  suspend fun lookupWord(rawWord: String): LookupResult {
    val word = rawWord.trim()
    if (word.isEmpty()) return LookupResult.Error("Please enter an English word.")

    val apiKey = vaultPreferences.getEffectiveApiKey()
    if (apiKey.isBlank()) {
      return LookupResult.MissingApiKey
    }

    return try {
      val request =
        GroqChatRequest(
          model = "openai/gpt-oss-20b",
          messages =
            listOf(
              GroqMessage(
                role = "system",
                content =
                  "You are a concise dictionary. Give the clear English meaning, part of speech, and 1 short example sentence for the word provided. Wrap section labels and key terms in single asterisks like *Part of speech:*, *Meaning:*, and *Example:* so they appear bold. Keep it brief and easy to read.",
              ),
              GroqMessage(role = "user", content = word),
            ),
          temperature = 0.3,
          maxTokens = 220,
        )

      val response =
        groqApiService.createChatCompletion(
          authorization = "Bearer $apiKey",
          request = request,
        )

      if (response.error?.message != null) {
        return LookupResult.Error("Error: ${response.error.message}")
      }

      val reply =
        response.choices.firstOrNull()?.message?.content?.trim()
          ?: return LookupResult.Error("Error: Empty response from Groq.")

      LookupResult.Success(reply)
    } catch (e: HttpException) {
      val errorBody = e.response()?.errorBody()?.string()
      val parsedMsg =
        try {
          errorBody?.let { errorResponseAdapter.fromJson(it)?.error?.message }
        } catch (_: Exception) {
          null
        }
      LookupResult.Error("Error: ${parsedMsg ?: "HTTP ${e.code()}"}")
    } catch (_: IOException) {
      LookupResult.Error("Network error. Please check your internet connection.")
    } catch (_: Exception) {
      LookupResult.Error("Network error. Please check your internet connection.")
    }
  }
}
