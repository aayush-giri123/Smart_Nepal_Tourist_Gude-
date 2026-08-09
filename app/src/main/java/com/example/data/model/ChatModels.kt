package com.example.data.model

import com.squareup.moshi.JsonClass
import io.realm.kotlin.types.RealmObject
import io.realm.kotlin.types.annotations.PrimaryKey
import java.util.UUID

class ChatMessage() : RealmObject {
    @PrimaryKey
    var id: String = UUID.randomUUID().toString()
    var role: String = "user" // "user" or "model"
    var content: String = ""
    var timestamp: Long = System.currentTimeMillis()
    var isVoice: Boolean = false
}

@JsonClass(generateAdapter = true)
data class AiTravelGuide(
    val title: String = "",
    val overview: String = "",
    val highlights: List<String> = emptyList(),
    val places: List<String> = emptyList(),
    val budget: String = "",
    val bestTime: String = "",
    val transport: String = "",
    val tips: List<String> = emptyList(),
    val warning: String = ""
)
