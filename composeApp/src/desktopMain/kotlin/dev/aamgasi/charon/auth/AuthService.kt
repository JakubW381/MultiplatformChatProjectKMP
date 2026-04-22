package dev.aamgasi.charon.auth

actual object AppConfig {
    private val host: String by lazy {
        normalizeHost(System.getenv("BASE_ADDR"), fallbackHost = "localhost")
    }

    actual val baseUrl: String = "http://$host:8081/api"
    actual val wsUrl: String = "ws://$host:8081/ws/chat"
}
