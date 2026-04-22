package dev.aamgasi.charon.model.conversation.message

import kotlinx.serialization.Serializable

@Serializable
data class Attachment(
    val id : String,
    val conversationId : String,
    val url : String
)