package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class OpenAiRequest(
    val model: String = "gpt-4o-mini",
    val messages: List<OpenAiMessage>,
    val response_format: OpenAiResponseFormat? = null
)

@JsonClass(generateAdapter = true)
data class OpenAiResponseFormat(
    val type: String = "json_object"
)

@JsonClass(generateAdapter = true)
data class OpenAiMessage(
    val role: String,
    val content: String
)

@JsonClass(generateAdapter = true)
data class OpenAiResponse(
    val choices: List<OpenAiChoice>
)

@JsonClass(generateAdapter = true)
data class OpenAiChoice(
    val message: OpenAiMessage
)
