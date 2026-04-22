package dev.aamgasi.charon.model

import dev.aamgasi.charon.model.user.Status
import kotlinx.serialization.Serializable

@Serializable
data class UserInfo(
    val id : String,
    val username : String,
    val avatar : String?,
    val bio : String?="",
    var status : Status?
)
