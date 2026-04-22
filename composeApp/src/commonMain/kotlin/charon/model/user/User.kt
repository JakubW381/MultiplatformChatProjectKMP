package dev.aamgasi.charon.model.user.user

import MyThemeColor
import dev.aamgasi.charon.model.user.Status
import kotlinx.serialization.Serializable

@Serializable
data class User(
    val id : String,
    val avatar : String ?= null,
    val userSignature : String?= null,
    val username : String?= "",
    val email : String?= "",
    val password : String?= "",
    val status : Status? = null,
    val role : String?= null,
    val bio : String,
    val theme : MyThemeColor? = MyThemeColor.MAIN,
//    val mutedConversations : List<String>?= emptyList(),
//    val blockedUsers : List<String>?=emptyList(),
    val archivedConversations : List<String>?= emptyList()
)
