package dev.aamgasi.charon.auth

import kotlinx.cinterop.toKString
import platform.posix.getenv

actual object AppConfig {
    private val host: String by lazy {
        normalizeHost(getenv("BASE_ADDR")?.toKString(), fallbackHost = "localhost")
    }

    actual val baseUrl: String = "http://$host:8081/api"
    actual val wsUrl: String = "ws://$host:8081/ws/chat"
}
