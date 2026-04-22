package dev.aamgasi.charon.model.dto

import kotlinx.serialization.Serializable

@Serializable
data class SignatureDto(
    val userSignature : String
)