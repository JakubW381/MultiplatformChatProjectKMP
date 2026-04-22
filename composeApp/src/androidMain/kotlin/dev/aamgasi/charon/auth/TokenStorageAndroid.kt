package dev.aamgasi.charon.auth

import android.app.Application
import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first

private val Context.dataStore by preferencesDataStore(name = "auth_prefs")
lateinit var appContext: Application
class TokenStorageAndroid(private val context: Context) : TokenStorage {
    private val jwtKey = stringPreferencesKey("jwt")

    override suspend fun saveToken(token: String) {
        context.dataStore.edit { prefs ->
            prefs[jwtKey] = token
        }
    }
    override suspend fun getToken(): String? {
        val prefs = context.dataStore.data.first()
        return prefs[jwtKey]
    }
    override suspend fun clearToken() {
        context.dataStore.edit { prefs ->
            prefs.remove(jwtKey)
        }
    }
}
actual fun provideTokenStorage(): TokenStorage {
    return TokenStorageAndroid(appContext)
}