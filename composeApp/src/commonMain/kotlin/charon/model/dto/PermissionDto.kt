package charon.model.dto

import charon.model.conversation.permission.PermissionType
import kotlinx.serialization.Serializable

@Serializable
data class PermissionDto(
    val targetId : String,
    val conversationId : String,
    val permissionType : PermissionType
)
