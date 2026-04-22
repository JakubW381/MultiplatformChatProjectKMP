package dev.aamgasi.charon.model.dto

import kotlinx.serialization.Serializable

@Serializable
data class GroupConversationDto (
    val name : String,
    val participantsIds : List<String>
)