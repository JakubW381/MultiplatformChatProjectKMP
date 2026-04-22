package dev.aamgasi.charon.auth.dto

import kotlinx.serialization.Serializable

@Serializable
data class AuthRequest(
    val email :String,
    val password : String
)