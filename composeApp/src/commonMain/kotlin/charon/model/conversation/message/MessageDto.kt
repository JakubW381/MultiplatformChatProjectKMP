package dev.aamgasi.charon.model.conversation.message

import MessageType
import charon.model.conversation.message.ModelPersonality
import dev.aamgasi.charon.InstantSerializer
import dev.aamgasi.charon.model.UserInfo
import kotlinx.serialization.Serializable
import kotlin.time.Clock
import kotlin.time.ExperimentalTime
import kotlin.time.Instant

@Serializable
data class MessageDto @OptIn(ExperimentalTime::class) constructor(
    val id:String,
    val conversationId: String,
    val senderInfo: UserInfo,
    val content: String,
    @Serializable(with = InstantSerializer::class)
    val timestamp: Instant ?= Instant.DISTANT_FUTURE,
    val type: MessageType,
    val action: Action,
    val attachments: List<Attachment> ?= emptyList(),
    val personality : ModelPersonality ?= null
)