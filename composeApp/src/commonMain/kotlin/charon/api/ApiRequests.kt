package dev.aamgasi.charon.api

import MyThemeColor
import charon.model.dto.PermissionDto
import charon.model.dto.SignatureAnswerDto
import dev.aamgasi.charon.auth.AppConfig
import dev.aamgasi.charon.api.auth.dto.UploadResponse
import dev.aamgasi.charon.model.UserInfo
import dev.aamgasi.charon.model.dto.GroupConversationDto
import dev.aamgasi.charon.model.dto.SignatureDto
import io.ktor.client.*
import io.ktor.client.call.*
import io.ktor.client.plugins.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.client.request.*
import io.ktor.client.request.forms.*
import io.ktor.client.statement.*
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import io.ktor.util.logging.*
import kotlinx.serialization.json.Json

class ApiRequests{

    val client = HttpClient {
        install(ContentNegotiation) {
            json(Json {
                ignoreUnknownKeys = true
            })
        }
        install(HttpTimeout) {
            requestTimeoutMillis = 60_000
            connectTimeoutMillis = 60_000
            socketTimeoutMillis = 60_000
        }
    }
    private val baseUrl = AppConfig.baseUrl


    suspend fun getMe(token: String): HttpResponse {
        return client.get("$baseUrl/user/me") {
            header("Authorization", "Bearer $token")
        }
    }

    suspend fun uploadAvatar(
        token: String,
        fileBytes: ByteArray,
        fileName: String = "avatar.jpg"
    ): HttpResponse {
        return client.submitFormWithBinaryData(
            url = "$baseUrl/user/upload-avatar",
            formData = formData {
                append("avatar", fileBytes, Headers.build {
                    append(HttpHeaders.ContentType, "image/jpeg")
                    append(HttpHeaders.ContentDisposition, "filename=\"avatar$token.png\"")
                })
            }
        ) {
            method = HttpMethod.Post
            header("Authorization", "Bearer $token")
        }
    }

    suspend fun sendImages(
        token: String,
        images: List<ByteArray>
    ): UploadResponse {
        return client.submitFormWithBinaryData(
            url = "$baseUrl/user/send-images",
            formData = formData {
                images.forEachIndexed { index, imageBytes ->
                    append("images", imageBytes, Headers.build {
                        append(HttpHeaders.ContentType, "image/jpeg")
                        append(HttpHeaders.ContentDisposition, "filename=\"image_$index.jpg\"")
                    })
                }
            }
        ) {
            method = HttpMethod.Post
            header(HttpHeaders.Authorization, "Bearer $token")
        }.body()
    }



    suspend fun getSentRequests(token : String): HttpResponse{
        return client.get("$baseUrl/user/invitations/sent") {
            header("Authorization", "Bearer $token")
        }
    }
    suspend fun getReceivedRequests(token : String): HttpResponse{
        return client.get("$baseUrl/user/invitations/received") {
            header("Authorization", "Bearer $token")
        }
    }
    suspend fun declineInvitation(token : String, invitationId : String): HttpResponse{
        return client.delete("$baseUrl/user/decline-invite/$invitationId") {
            header("Authorization", "Bearer $token")
        }
    }
    suspend fun acceptInvitation(token : String, invitationId : String): HttpResponse{
        return client.post("$baseUrl/user/accept-invite/$invitationId") {
            header("Authorization", "Bearer $token")
        }
    }
    suspend fun updateBio(token : String, bio : String): HttpResponse{
        return client.put("$baseUrl/user/bio-update") {
            header("Authorization", "Bearer $token")
            contentType(ContentType.Application.Json)
            setBody(bio)
        }
    }
    suspend fun sendInvitation(token : String,userSignature : String): HttpResponse{
        return client.post("$baseUrl/user/send-invite") {
            header("Authorization", "Bearer $token")
            contentType(ContentType.Application.Json)
            setBody(SignatureDto(userSignature))
        }
    }
    suspend fun getUserConversations(token: String): HttpResponse {
        return client.get("$baseUrl/user/conversations/one_on_one") {
            header("Authorization", "Bearer $token")
            contentType(ContentType.Application.Json)
        }
    }
    suspend fun getAiConversation(token: String): HttpResponse {
        return client.get("$baseUrl/user/conversations/ai") {
            header("Authorization", "Bearer $token")
            contentType(ContentType.Application.Json)
        }
    }
    suspend fun getMutedConversations(token: String): HttpResponse {
        return client.get("$baseUrl/user/conversations-muted/") {
            header("Authorization", "Bearer $token")
            contentType(ContentType.Application.Json)
        }
    }
    suspend fun getBlockedConversations(token: String): HttpResponse {
        return client.get("$baseUrl/user/conversations-blocked/") {
            header("Authorization", "Bearer $token")
            contentType(ContentType.Application.Json)
        }
    }
    suspend fun getArchiveConversations(token: String): HttpResponse {
        return client.get("$baseUrl/user/conversations-archive/") {
            header("Authorization", "Bearer $token")
            contentType(ContentType.Application.Json)
        }
    }

    suspend fun getCurrentConversation(token: String, id : String): HttpResponse {
        return client.get("$baseUrl/user/conversation/$id") {
            header("Authorization", "Bearer $token")
            contentType(ContentType.Application.Json)
        }
    }
    suspend fun getGroupConversations(token: String): HttpResponse {
        return client.get("$baseUrl/user/conversations/group") {
            header("Authorization", "Bearer $token")
            contentType(ContentType.Application.Json)
        }
    }

    suspend fun muteConversation(token: String, target : String): HttpResponse {
        return client.post("$baseUrl/user/mute/${target}") {
            header("Authorization", "Bearer $token")
            contentType(ContentType.Application.Json)
        }
    }
    suspend fun unmuteConversation(token: String, target : String): HttpResponse {
        return client.delete("$baseUrl/user/unmute/${target}") {
            header("Authorization", "Bearer $token")
            contentType(ContentType.Application.Json)
        }
    }
    suspend fun blockUser(token: String, target : String): HttpResponse {
        return client.post("$baseUrl/user/block/${target}") {
            header("Authorization", "Bearer $token")
            contentType(ContentType.Application.Json)
        }
    }
    suspend fun unblockUser(token: String, target : String): HttpResponse {
        return client.delete("$baseUrl/user/unblock/${target}") {
            header("Authorization", "Bearer $token")
            contentType(ContentType.Application.Json)
        }
    }
    suspend fun unfriendUser(token: String, targetFriendship : String): HttpResponse {
        return client.delete("$baseUrl/user/unfriend/${targetFriendship}") {
            header("Authorization", "Bearer $token")
            contentType(ContentType.Application.Json)
        }
    }

    suspend fun createGroupChat(token: String, dto : GroupConversationDto): HttpResponse {
        return client.post("$baseUrl/user/create-group") {
            header("Authorization", "Bearer $token")
            contentType(ContentType.Application.Json)
            setBody(dto)
        }
    }

    suspend fun grantPermission(token: String, permissionDto : PermissionDto): HttpResponse {
        return client.post("$baseUrl/user/grant-permissions/") {
            header("Authorization", "Bearer $token")
            contentType(ContentType.Application.Json)
            setBody(permissionDto)
        }
    }

    suspend fun removePermission(token: String, permissionDto : PermissionDto): HttpResponse {
        return client.delete("$baseUrl/user/remove-permissions") {
            header("Authorization", "Bearer $token")
            contentType(ContentType.Application.Json)
            setBody(permissionDto)
        }
    }

    suspend fun getFriendList(token: String): HttpResponse {
        return client.get("$baseUrl/user/friends") {
            header("Authorization", "Bearer $token")
            contentType(ContentType.Application.Json)
        }
    }

    suspend fun getNotifications(token: String): HttpResponse {
        return client.get("$baseUrl/user/notifications") {
            header("Authorization", "Bearer $token")
            contentType(ContentType.Application.Json)
        }
    }
    suspend fun readNotifications(token: String): HttpResponse {
        return client.put("$baseUrl/user/read-notification/") {
            header("Authorization", "Bearer $token")
            contentType(ContentType.Application.Json)
        }
    }
    suspend fun deleteNotification(token: String, notificationId : String): HttpResponse {
        return client.delete("$baseUrl/user/delete-notification/$notificationId") {
            header("Authorization", "Bearer $token")
            contentType(ContentType.Application.Json)
        }
    }
    suspend fun deleteAllNotification(token: String): HttpResponse {
        return client.delete("$baseUrl/user/deleteAll-notifications/") {
            header("Authorization", "Bearer $token")
            contentType(ContentType.Application.Json)
        }
    }


    suspend fun getConversationMessages(token: String, conversationId : String, beforeId : String?): HttpResponse {
        return client.get("$baseUrl/user/messages/$conversationId") {
            header("Authorization", "Bearer $token")
            parameter("beforeId", beforeId)
        }
    }
    suspend fun resetUserSignature(token: String): HttpResponse {
        return client.put("$baseUrl/user/reset-signature") {
            header("Authorization", "Bearer $token")
        }
    }


    suspend fun updateTheme(token: String, theme: MyThemeColor) : HttpResponse {
        return client.put("$baseUrl/user/theme-update") {
            header("Authorization", "Bearer $token")
            contentType(ContentType.Application.Json)
            setBody("\"${theme.name}\"")
        }
    }

    suspend fun answerSignatureAsk(token: String, signatureAnswerDto: SignatureAnswerDto) : HttpResponse {
        return client.put("$baseUrl/user/signature-answer") {
            header("Authorization", "Bearer $token")
            contentType(ContentType.Application.Json)
            setBody(signatureAnswerDto)
        }
    }

    suspend fun updateGroup(
        token: String,
        fileBytes: ByteArray?,
        newName: String = "",
        conversationId: String
    ): HttpResponse {
        return client.submitFormWithBinaryData(
            url = "$baseUrl/user/update-group/$conversationId",
            formData = formData {
                if (fileBytes != null) {
                    append("avatar", fileBytes, Headers.build {
                        append(HttpHeaders.ContentType, "image/jpeg")
                        append(HttpHeaders.ContentDisposition, "filename=\"avatar.jpg\"")
                    })
                }
                append("newName", newName)
            }
        ) {
            method = HttpMethod.Post
            header("Authorization", "Bearer $token")
        }
    }


}
