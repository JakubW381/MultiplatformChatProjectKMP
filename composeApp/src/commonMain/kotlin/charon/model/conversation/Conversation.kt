package dev.aamgasi.charon.model.conversation

import charon.model.conversation.permission.Permission
import dev.aamgasi.charon.InstantSerializer
import dev.aamgasi.charon.model.UserInfo
import dev.aamgasi.charon.model.conversation.message.MessageDto
import kotlinx.serialization.Serializable
import kotlin.time.ExperimentalTime
import kotlin.time.Instant

@Serializable
data class Conversation @OptIn(ExperimentalTime::class) constructor(
    val id: String,
    val name: String? = "",
    val avatar: String? = null,
    val adminId : String?= null,
    val participants: Set<UserInfo>,
    var permissionList : List<Permission>?= emptyList(),
    val type: ConversationType,
    @Serializable(with = InstantSerializer::class)
    val modification: Instant?,
    val lastMessage : MessageDto?= null
)