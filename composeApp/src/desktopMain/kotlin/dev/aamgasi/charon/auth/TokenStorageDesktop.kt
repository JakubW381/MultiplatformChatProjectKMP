package dev.aamgasi.charon.auth
import java.util.prefs.Preferences

class TokenStorageDesktop : TokenStorage {
    private val prefs = Preferences.userRoot().node("dev.aamgasi.charon")

    override suspend fun saveToken(token: String) {
        prefs.put("jwt", token)
    }

    override suspend fun getToken(): String? {
        return prefs.get("jwt", null)
    }

    override suspend fun clearToken() {
        prefs.remove("jwt")
    }
}
actual fun provideTokenStorage(): TokenStorage = TokenStorageDesktop()
