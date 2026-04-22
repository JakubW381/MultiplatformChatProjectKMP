package dev.aamgasi.charon.auth

internal fun normalizeHost(raw: String?, fallbackHost: String): String {
    val normalized = raw
        ?.trim()
        ?.removePrefix("http://")
        ?.removePrefix("https://")
        ?.removePrefix("ws://")
        ?.removePrefix("wss://")
        ?.substringBefore("/")
        ?.substringBefore(":")
        ?.trim()
        .orEmpty()

    return if (normalized.isBlank()) fallbackHost else normalized
}
