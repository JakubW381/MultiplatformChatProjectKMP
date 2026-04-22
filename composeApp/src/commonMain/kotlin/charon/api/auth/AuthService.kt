package dev.aamgasi.charon.auth

import RegisterRequest
import dev.aamgasi.charon.auth.dto.AuthRequest
import io.ktor.client.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import kotlinx.serialization.json.Json

expect object AppConfig{
    val baseUrl : String
    val wsUrl: String
}

class AuthService {

    val client = HttpClient {
        install(ContentNegotiation) {
            json(Json {
                ignoreUnknownKeys = true
            })
        }
    }
    private val baseUrl = AppConfig.baseUrl

    suspend fun login(email: String, password: String): String? {
        val response = client.post("$baseUrl/auth/login") {
            contentType(ContentType.Application.Json)
            setBody(AuthRequest(email, password))
        }
        return response.headers["Set-Cookie"]
            ?.split(";")
            ?.firstOrNull { it.startsWith("CHARON=") }
            ?.substringAfter("=")
    }
    suspend fun logout(){
        val response = client.post("$baseUrl/auth/logout") {
            contentType(ContentType.Application.Json)
        }
    }

    suspend fun register(email : String , username : String , password : String) : String{
        return client.post("$baseUrl/auth/register"){
            contentType(ContentType.Application.Json)
            setBody(RegisterRequest(username,password,email))
        }.bodyAsText()
    }
}
