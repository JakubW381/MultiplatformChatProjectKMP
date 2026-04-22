package dev.aamgasi.charon.api.auth.dto

import kotlinx.serialization.Serializable

@Serializable
data class UploadResponse(
    val imageUrls: List<String>
)