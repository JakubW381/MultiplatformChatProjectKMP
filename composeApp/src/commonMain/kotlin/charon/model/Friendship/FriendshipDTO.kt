package dev.aamgasi.charon.model.Friendship

import FriendshipStatus
import dev.aamgasi.charon.model.UserInfo
import kotlinx.serialization.Serializable

@Serializable
data class FriendshipDTO(
    val id : String,
    val requester : UserInfo,
    val receiver : UserInfo,
    val status : FriendshipStatus
)