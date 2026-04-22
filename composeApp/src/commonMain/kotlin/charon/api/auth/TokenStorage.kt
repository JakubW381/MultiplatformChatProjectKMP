package dev.aamgasi.charon.auth

interface TokenStorage {
    suspend fun saveToken(token: String)
    suspend fun getToken(): String?
    suspend fun clearToken()
}
expect fun provideTokenStorage(): TokenStorage