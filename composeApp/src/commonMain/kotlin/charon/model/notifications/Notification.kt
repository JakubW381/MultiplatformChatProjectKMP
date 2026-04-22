package charon.model.notifications

import dev.aamgasi.charon.InstantSerializer
import dev.aamgasi.charon.model.UserInfo
import kotlinx.serialization.Serializable
import kotlin.time.ExperimentalTime
import kotlin.time.Instant

@Serializable
data class Notification @OptIn(ExperimentalTime::class) constructor(
    val id : String,
    val sender : UserInfo?,
    val receiver : UserInfo,
    val content : String?,
    @Serializable(with = InstantSerializer::class)
    val timestamp : Instant?,
    val notificationType : NotificationType,
    val read : Boolean
)
