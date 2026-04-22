package dev.aamgasi.charon.auth

import dev.aamgasi.charon.BuildConfig

actual object AppConfig {
    private val host: String by lazy {
        normalizeHost(BuildConfig.BASE_ADDR, fallbackHost = "10.0.2.2")
    }

    actual val baseUrl: String = "http://$host:8081/api"
    actual val wsUrl: String = "ws://$host:8081/ws/chat"
}
