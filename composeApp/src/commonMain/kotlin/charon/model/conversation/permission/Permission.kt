package charon.model.conversation.permission

import kotlinx.serialization.Serializable


@Serializable
data class Permission (
    val userId : String,
    val permissionType : PermissionType
)