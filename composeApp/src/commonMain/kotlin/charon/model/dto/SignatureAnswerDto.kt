package charon.model.dto

import kotlinx.serialization.Serializable


@Serializable
data class SignatureAnswerDto(
    val notificationId : String,
    val accepted: Boolean
)
