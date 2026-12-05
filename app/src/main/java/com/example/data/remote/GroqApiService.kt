package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.POST

@JsonClass(generateAdapter = true)
data class GroqChatRequest(
  val model: String = "openai/gpt-oss-20b",
  val messages: List<GroqMessage>,
  val temperature: Double = 0.3,
  @Json(name = "max_tokens") val maxTokens: Int = 150,
)

@JsonClass(generateAdapter = true)
data class GroqMessage(
  val role: String,
  val content: String,
)

@JsonClass(generateAdapter = true)
data class GroqChatResponse(
  val choices: List<GroqChoice> = emptyList(),
  val error: GroqApiError? = null,
)

@JsonClass(generateAdapter = true)
data class GroqApiError(
  val message: String? = null,
)

@JsonClass(generateAdapter = true)
data class GroqChoice(
  val message: GroqMessage? = null,
)

interface GroqApiService {
  @POST("openai/v1/chat/completions")
  suspend fun createChatCompletion(
    @Header("Authorization") authorization: String,
    @Body request: GroqChatRequest,
  ): GroqChatResponse
}
