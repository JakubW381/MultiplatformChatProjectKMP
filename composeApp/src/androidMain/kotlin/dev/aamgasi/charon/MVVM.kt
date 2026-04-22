package dev.aamgasi.charon

import MyThemeColor
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import charon.model.conversation.message.ModelPersonality
import charon.model.conversation.permission.Permission
import charon.model.dto.PermissionDto
import charon.model.dto.SignatureAnswerDto
import charon.model.notifications.Notification
import dev.aamgasi.charon.api.ApiRequests
import dev.aamgasi.charon.api.WebSocketClient
import dev.aamgasi.charon.api.auth.dto.UploadResponse
import dev.aamgasi.charon.model.Friendship.FriendshipDTO
import dev.aamgasi.charon.model.UserInfo
import dev.aamgasi.charon.model.conversation.Conversation
import dev.aamgasi.charon.model.conversation.ConversationType
import dev.aamgasi.charon.model.conversation.message.Attachment
import dev.aamgasi.charon.model.conversation.message.MessageDto
import dev.aamgasi.charon.model.dto.GroupConversationDto
import dev.aamgasi.charon.model.user.Status
import dev.aamgasi.charon.model.user.user.User
import io.ktor.client.call.*
import io.ktor.client.statement.*
import io.ktor.http.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.ByteArrayOutputStream
import kotlin.time.ExperimentalTime

class MVVM : ViewModel() {

    private val apiRequestHandler = ApiRequests()

    private val _currentUser = MutableStateFlow<User?>(null)
    val currentUser: StateFlow<User?> = _currentUser

    fun getCurrentUser(token: String) {
        viewModelScope.launch {
            _currentUser.value = apiRequestHandler.getMe(token).body<User>()
        }
    }

    private val _currentConversation = MutableStateFlow<Conversation?>(null)
    val currentConversation: StateFlow<Conversation?> = _currentConversation

    fun getCurrentConversation(token: String, id : String) {
        viewModelScope.launch {
            _currentConversation.value = apiRequestHandler.getCurrentConversation(token, id).body<Conversation>()
            updateConversationMessages(token,id)
        }
    }
    fun clearCurrentConversation() {
        _currentConversation.value = null
    }

    private val _aiConversation = MutableStateFlow<Conversation?>(null)
    val aiConversation: StateFlow<Conversation?> = _aiConversation

    fun getAiConversation(token: String) {
        viewModelScope.launch {
            _aiConversation.value = apiRequestHandler.getAiConversation(token).body<List<Conversation>>().get(0)
        }
    }

    private val _currentConversationMessages = MutableStateFlow<List<MessageDto>>(emptyList())
    val currentConversationMessages: StateFlow<List<MessageDto>> = _currentConversationMessages

    fun clearCurrentMessages(){
        viewModelScope.launch {
            _currentConversationMessages.value = emptyList()
        }
    }

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading

    private val _isEnd = MutableStateFlow(false)
    val isEnd : StateFlow<Boolean> = _isEnd

    private val _selectedPersonality = MutableStateFlow(ModelPersonality.CLANK)
    val selectedPersonality: StateFlow<ModelPersonality> = _selectedPersonality

    fun changePersonality(value : ModelPersonality){
        viewModelScope.launch {
            _selectedPersonality.value = value
        }
    }
    fun setIsEnd(value : Boolean){
        viewModelScope.launch {
            _isEnd.value = value
        }
    }
    private val _webSocket = MutableStateFlow<WebSocketClient?>(null)
    val webSocket: StateFlow<WebSocketClient?> = _webSocket

    private var currentToken: String? = null

    private val _subscribed = MutableStateFlow(false)
    val subscribed : StateFlow<Boolean> = _subscribed

    private val _isConnected = MutableStateFlow(false)
    val isConnected : StateFlow<Boolean> = _isConnected



    init {
        _webSocket.value = WebSocketClient()
        viewModelScope.launch {
            _webSocket.value?.isConnected?.collect { connected ->
                println("con == " + connected)
                _isConnected.value = connected

                if(connected && (_currentConversation.value!= null && _currentUser.value != null)){
                    val id = _currentConversation.value!!.id
                    _currentUser.value?.let { user ->
                        val senderInfo = UserInfo(
                            user.id,
                            user.username ?: "",
                            user.avatar ?: "",
                            user.bio ?: "",
                            user.status ?: Status.ONLINE
                        )
                        webSocketSubscribe(id, senderInfo)
                    }
                }
            }
        }
        viewModelScope.launch {
            _webSocket.value?.isSubscribed?.collect { sub ->
                println("sub == " + sub)
                _subscribed.value = sub
            }
        }
    }

    fun webSocketConnect(token: String) {
        if (_isConnected.value) return
        currentToken = token
        viewModelScope.launch {
            _webSocket.value?.connect(token)
        }
    }

    fun webSocketDisconnect() {
        if (!_isConnected.value) return
        viewModelScope.launch {
            _webSocket.value?.disconnect()
        }
    }

    fun webSocketSendMsg(conversationId: String, text: String, senderInfo: UserInfo) {
        viewModelScope.launch(Dispatchers.IO) {
            println("WS::::"+ _webSocket.value.toString())
            _webSocket.value?.sendMessage(conversationId, text, senderInfo)
        }
    }
    fun webSocketSendPrompt(conversationId: String, text: String, senderInfo: UserInfo, personality : ModelPersonality) {
        viewModelScope.launch(Dispatchers.IO) {
            _webSocket.value?.sendPrompt(conversationId, text, senderInfo , personality)
        }
    }

    fun webSocketSubscribe(conversationId: String, senderInfo: UserInfo) {
        viewModelScope.launch {
            println("WS::::"+ _webSocket.value.toString())
            _webSocket.value?.subscribe(conversationId, senderInfo)
        }
    }

    fun webSocketUnsubscribe(conversationId: String, senderInfo: UserInfo) {
        viewModelScope.launch {
            println("WS::::"+ _webSocket.value.toString())
            _webSocket.value?.unsubscribe(conversationId, senderInfo)
        }
    }

    fun compressImage(
        context: Context,
        uri: Uri,
        format: Bitmap.CompressFormat = Bitmap.CompressFormat.WEBP,
        quality: Int = 60
    ): ByteArray {
        val inputStream = context.contentResolver.openInputStream(uri)
            ?: throw IllegalArgumentException("Nie można otworzyć pliku z Uri")

        val inputBytes = inputStream.readBytes()
        val exif = ExifInterface(inputBytes.inputStream())
        val orientation = exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)

        val bitmap = BitmapFactory.decodeByteArray(inputBytes, 0, inputBytes.size)
        val rotatedBitmap = when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> rotateBitmap(bitmap, 90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> rotateBitmap(bitmap, 180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> rotateBitmap(bitmap, 270f)
            else -> bitmap
        }

        val outputStream = ByteArrayOutputStream()
        rotatedBitmap.compress(format, quality, outputStream)
        return outputStream.toByteArray()
    }

    private fun rotateBitmap(bitmap: Bitmap, degrees: Float): Bitmap {
        val matrix = Matrix()
        matrix.postRotate(degrees)
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    suspend fun sendImages(
        context: Context,
        token: String,
        images: List<Uri>
    ): UploadResponse {
        val compressedImages = images.map { compressImage(context, it) }
        return apiRequestHandler.sendImages(token, compressedImages)
    }

    fun webSocketSendImageMessage(context: Context,conversationId: String,senderInfo : UserInfo, text : String, token: String, images: List<Uri>) {
        viewModelScope.launch(Dispatchers.IO){
            try {
                val response = sendImages(context, token, images)
                val urls = response.imageUrls
                val attachments = mutableListOf<Attachment>()
                urls.forEach { url ->
                    val attachment = Attachment("holder" , conversationId,url)
                    attachments.add(attachment)
                }
                webSocket.value?.sendImageMessage(conversationId,text,senderInfo,attachments)

            } catch (e: Exception) {
                Log.e("webSocketSendImageMessage", "Upload error", e)
            }
        }
    }
    fun webSocketSendImages(context: Context,conversationId: String,senderInfo : UserInfo, token: String, images: List<Uri>) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val response = sendImages(context, token, images)
                val urls = response.imageUrls
                val attachments = mutableListOf<Attachment>()
                urls.forEach { url ->
                    val attachment = Attachment("holder" , conversationId,url)
                    attachments.add(attachment)
                }
                webSocket.value?.sendImage(conversationId,senderInfo,attachments)

            } catch (e: Exception) {
                Log.e("webSocketSendImageMessage", "Upload error", e)
            }
        }
    }



    fun uploadAvatar(context: Context, token: String, avatar: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            _isLoading.value = true
            try {
                val compressedBytes = compressImage(context, avatar)
                val fileName = "avatar.jpg"
                val response = apiRequestHandler.uploadAvatar(token, compressedBytes, fileName)

                if (!response.status.isSuccess()) {
                    Log.e("uploadAvatar", "Upload failed: ${response.status}")
                }
                getCurrentUser(token)
            } catch (e: Exception) {
                Log.e("uploadAvatar", "Upload error", e)
            }
            _isLoading.value = false
        }
    }


    fun reloadSignature(token: String) {
        viewModelScope.launch {
            apiRequestHandler.resetUserSignature(token)
            getCurrentUser(token)
        }
    }

    private val _invitationsReceived = MutableStateFlow<List<FriendshipDTO>>(emptyList())
    val invitationsReceived: StateFlow<List<FriendshipDTO>> = _invitationsReceived

    fun getReceivedInvites(token: String) {
        viewModelScope.launch {
            _invitationsReceived.value = apiRequestHandler.getReceivedRequests(token).body<List<FriendshipDTO>>()
        }
    }

    fun declineInvitation(token: String, invitationId: String) {
        viewModelScope.launch {
            apiRequestHandler.declineInvitation(token, invitationId)
            getReceivedInvites(token)
        }
    }

    fun acceptInvitation(token: String, invitationId: String) {
        viewModelScope.launch {
            apiRequestHandler.acceptInvitation(token, invitationId)
            getReceivedInvites(token)
        }
    }

    @OptIn(ExperimentalTime::class)
    fun grantPermissions(token: String, permissionDto: PermissionDto) {
        viewModelScope.launch {
            apiRequestHandler.grantPermission(token, permissionDto)
            _groupChats.value = _groupChats.value.map { chat ->
                if (chat.id == permissionDto.conversationId) {
                    chat.copy(
                        permissionList = (chat.permissionList ?: emptyList()) +
                            Permission(permissionDto.targetId, permissionDto.permissionType)
                    )
                } else chat
            }
        }
    }

    @OptIn(ExperimentalTime::class)
    fun removePermissions(token: String, permissionDto: PermissionDto) {
        viewModelScope.launch {
            apiRequestHandler.removePermission(token, permissionDto)
            _groupChats.value = _groupChats.value.map { chat ->
                if (chat.id == permissionDto.conversationId) {
                    chat.copy(
                        permissionList = chat.permissionList
                            ?.filterNot { it.userId == permissionDto.targetId && it.permissionType == permissionDto.permissionType }
                    )
                } else chat
            }
        }
    }


    fun bioUpdate(token: String, bio: String) {
        viewModelScope.launch {
            apiRequestHandler.updateBio(token, bio)
            getCurrentUser(token)
        }
    }
    fun updateGroup(
    context: Context,
    token: String,
    avatar: Uri?,
    name: String,
    conversationId: String
) {
    viewModelScope.launch(Dispatchers.IO) {
        _isLoading.value = true
        try {
            val fileBytes = avatar?.let { compressImage(context, it) }

            val response = apiRequestHandler.updateGroup(
                token = token,
                fileBytes = fileBytes,
                newName = name,
                conversationId = conversationId
            )

            if (!response.status.isSuccess()) {
                Log.e("updateGroup", "Upload failed: ${response.status}")
            }

            getConversations(token)
        } catch (e: Exception) {
            Log.e("updateGroup", "Upload error", e)
        } finally {
            _isLoading.value = false
        }
    }
}

    fun themeUpdate(token: String, theme: MyThemeColor) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                apiRequestHandler.updateTheme(token, theme).body<MyThemeColor>()
                getCurrentUserSuspend(token)
            } catch (e: Exception) {
                Log.e("VM", "Error fetching theme", e)
            }
        }
    }

    private suspend fun getCurrentUserSuspend(token: String) {
        _currentUser.value = apiRequestHandler.getMe(token).body<User>()
    }


    fun sendInvitation(token: String, userSignature: String) {
        viewModelScope.launch {
            apiRequestHandler.sendInvitation(token, userSignature)
            getSentInvites(token)
        }
    }

    private val _invitationsSent = MutableStateFlow<List<FriendshipDTO>>(emptyList())
    val invitationsSent: StateFlow<List<FriendshipDTO>> = _invitationsSent

    fun getSentInvites(token: String) {
        viewModelScope.launch {
            _invitationsReceived.value = apiRequestHandler.getSentRequests(token).body<List<FriendshipDTO>>()
        }
    }

    private val _currentTab = MutableStateFlow<String>("Conversations")
    val currentTab: StateFlow<String> = _currentTab

    fun setCurrentTab(tab: String) {
        viewModelScope.launch {
            _currentTab.value = tab
        }
    }
    suspend fun muteConversation(token: String, target: String, type : String) {
        try {
            _isLoading.value = true

            apiRequestHandler.muteConversation(token, target)
            if(type == "ONE"){
                val conversation = _conversations.value.firstOrNull { it.id == target }
                if (conversation != null) {
                    _conversations.value -= conversation
                }
            }else{
                val group = _groupChats.value.firstOrNull { it.id == target }
                if (group != null) {
                    _groupChats.value -= group
                }
            }
            getMutedChats(token)
        } catch (e: Exception) {

            println("Mute failed: ${e.message}")
        } finally {
            _isLoading.value = false
        }
    }

    suspend fun unmuteConversation(token: String, target: String) {
        try {
            _isLoading.value = true

            apiRequestHandler.unmuteConversation(token, target)

            val conversation = _mutedChats.value.firstOrNull { it.id == target }
            if (conversation != null) {
                _mutedChats.value -= conversation
            }
            getConversations(token)
            getGroupChats(token)
        } catch (e: Exception) {
            println("Unmute failed: ${e.message}")
        } finally {
            _isLoading.value = false
        }
    }

    suspend fun blockUser(token : String , target : String){
        try {
            _isLoading.value = true

            apiRequestHandler.blockUser(token, target)

            val conversation = _conversations.value.firstOrNull { it.participants.any{ it.id == target } }
            if (conversation != null) {
                _conversations.value = _conversations.value - conversation
            }

            getBlockedChats(token)
        } catch (e: Exception) {

            println("Block failed: ${e.message}")
        } finally {
            _isLoading.value = false
        }
    }
    suspend fun unblockUser(token : String , target : String){
        try {
            _isLoading.value = true

            apiRequestHandler.unblockUser(token, target)

            val conversation = _conversations.value.firstOrNull { it.participants.any{ it.id == target } }
            if (conversation != null) {
                _conversations.value = _conversations.value - conversation
            }

            getConversations(token)
        } catch (e: Exception) {
            println("Unmute failed: ${e.message}")
        } finally {
            _isLoading.value = false
        }
    }
    suspend fun unfriendUser(token : String , userInfo : UserInfo){
        try {
            _isLoading.value = true

            apiRequestHandler.unfriendUser(token, userInfo.id)
            val conversation = _conversations.value.firstOrNull { it.participants.any{ it.id == userInfo.id } }
            if (conversation != null) {
                _conversations.value = _conversations.value - conversation
            }

            getArchiveChats(token)
        } catch (e: Exception) {
            println("Unmute failed: ${e.message}")
        } finally {
            _isLoading.value = false
        }
    }

    private val _conversations = MutableStateFlow<List<Conversation>>(emptyList())
    val conversations: StateFlow<List<Conversation>> = _conversations

    private val _groupChats = MutableStateFlow<List<Conversation>>(emptyList())
    val groupChats: StateFlow<List<Conversation>> = _groupChats

    private val _mutedChats = MutableStateFlow<List<Conversation>>(emptyList())
    val mutedChats: StateFlow<List<Conversation>> = _mutedChats

    private val _blockedChats = MutableStateFlow<List<Conversation>>(emptyList())
    val blockedChats: StateFlow<List<Conversation>> = _blockedChats

    private val _archiveChats = MutableStateFlow<List<Conversation>>(emptyList())
    val archiveChats: StateFlow<List<Conversation>> = _archiveChats

    fun updateChats(conversation : Conversation){
        if (conversation.type == ConversationType.ONE_ON_ONE){
            val updatedList = _conversations.value.map {
                if (it.id == conversation.id) conversation else it
            }
            _conversations.value = updatedList
        }else if (conversation.type == ConversationType.GROUP){
            val updatedList = _groupChats.value.map {
                if (it.id == conversation.id) conversation else it
            }
            _groupChats.value = updatedList
        }
    }




    @OptIn(ExperimentalTime::class)
    suspend fun getArchiveChats(token: String) {
        val response = apiRequestHandler.getArchiveConversations(token)
        if (response.status == HttpStatusCode.OK) {
            val bodyString = response.bodyAsText()
            _archiveChats.value = try {
                Json.decodeFromString<List<Conversation>>(bodyString).sortedBy { it.modification } ?: emptyList()
            } catch (e: Exception) {
                emptyList()
            }
        } else {
            _archiveChats.value = emptyList()
        }
    }

    @OptIn(ExperimentalTime::class)
    suspend fun getMutedChats(token: String) {
        val response = apiRequestHandler.getMutedConversations(token)
        if (response.status == HttpStatusCode.OK) {
            val bodyString = response.bodyAsText()
            _mutedChats.value = try {
                Json.decodeFromString<List<Conversation>>(bodyString).sortedBy { it.modification } ?: emptyList()
            } catch (e: Exception) {
                emptyList()
            }
        } else {
            _mutedChats.value = emptyList()
        }
    }

    @OptIn(ExperimentalTime::class)
    suspend fun getBlockedChats(token: String) {
        val response = apiRequestHandler.getBlockedConversations(token)
        if (response.status == HttpStatusCode.OK) {
            val bodyString = response.bodyAsText()
            _blockedChats.value = try {
                Json.decodeFromString<List<Conversation>>(bodyString).sortedBy { it.modification } ?: emptyList()
            } catch (e: Exception) {
                emptyList()
            }
        } else {
            _blockedChats.value = emptyList()
        }
    }


    @OptIn(ExperimentalTime::class)
    suspend fun getConversations(token: String) {
        val response = apiRequestHandler.getUserConversations(token)
        if (response.status == HttpStatusCode.OK) {
            val bodyString = response.bodyAsText()
            _conversations.value = try {
                Json.decodeFromString<List<Conversation>>(bodyString).sortedBy { it.modification } ?: emptyList()
            } catch (e: Exception) {
                emptyList()
            }
        } else {
            _conversations.value = emptyList()
        }
    }
    @OptIn(ExperimentalTime::class)
    fun updateUserStatus(userId: String, status: Status) {
        _conversations.update { list ->
            list.map { conv ->
                if (conv.participants.any { it.id == userId }) {
                    val updatedParticipants = conv.participants.map { user ->
                        if (user.id == userId && user.status != status) user.copy(status = status) else user
                    }.toSet()
                    conv.copy(participants = updatedParticipants)
                } else {
                    conv
                }
            }
        }
        _groupChats.update { list ->
            list.map { conv ->
                if (conv.participants.any { it.id == userId }) {
                    val updatedParticipants = conv.participants.map { user ->
                        if (user.id == userId && user.status != status) user.copy(status = status) else user
                    }.toSet()
                    conv.copy(participants = updatedParticipants)
                } else {
                    conv
                }
            }
        }
    }

    @OptIn(ExperimentalTime::class)
    suspend fun getGroupChats(token: String) {
            val response = apiRequestHandler.getGroupConversations(token)
            if (response.status == HttpStatusCode.OK) {
                val bodyString = response.bodyAsText()
                _groupChats.value = try {
                    Json.decodeFromString<List<Conversation>>(bodyString).sortedBy { it.modification } ?: emptyList<Conversation>()
                } catch (e: Exception) {
                    emptyList()
                }
            } else {
                _groupChats.value = emptyList()
            }
    }

    private val _friends = MutableStateFlow<List<FriendshipDTO>>(emptyList())
    val friends: StateFlow<List<FriendshipDTO>> = _friends

    fun getFriendList(token: String) {
        viewModelScope.launch {
            _friends.value = apiRequestHandler.getFriendList(token).body<List<FriendshipDTO>>()
        }
    }

    suspend fun createGroupChat(token: String, dto: GroupConversationDto): HttpStatusCode {
        return withContext(Dispatchers.IO) {
            apiRequestHandler.createGroupChat(token, dto).status
        }
    }
    fun addIncomingMessage(msg: MessageDto) {
        _currentConversationMessages.value = listOf(msg) + _currentConversationMessages.value
    }
    suspend fun addParticipants(token : String , dto: GroupConversationDto, conversationId: String,senderInfo: UserInfo) {
            try {
                webSocket.value?.addParticipants(conversationId, senderInfo, dto.participantsIds)
            }finally {
                getGroupChats(token)
                updateConversationMessages(token,conversationId,null)
            }
    }
    @OptIn(ExperimentalTime::class)
    suspend fun removeParticipant(
        token: String,
        targetId: String,
        conversationId: String,
        senderInfo: UserInfo
    ) {
        try {
            webSocket.value?.removeParticipant(conversationId, senderInfo, targetId)

            _groupChats.value = _groupChats.value.map { chat ->
                if (chat.id == conversationId) {
                    chat.copy(
                        participants = chat.participants.filterNot { it.id == targetId }.toSet()
                    )
                } else chat
            }
        } finally {
            getGroupChats(token)
            updateConversationMessages(token, conversationId, null)
        }
    }

    fun leaveConversation(token: String, conversationId: String,senderInfo: UserInfo) {
        viewModelScope.launch(Dispatchers.IO) {
            webSocket.value?.leaveConversation(conversationId, senderInfo)
        }
    }

    fun updateConversationMessages(token: String, conversationId: String, beforeId: String? = null) {
        viewModelScope.launch(Dispatchers.IO) {
            _isLoading.value = true
            try {
                val messages = apiRequestHandler.getConversationMessages(token, conversationId, beforeId).body<List<MessageDto>>()
                if (messages.size <32){
                    _isEnd.value = true
                }
                if (beforeId == null) {
                    _currentConversationMessages.value = messages
                } else {
                    _currentConversationMessages.value =
                        _currentConversationMessages.value + messages
                }
            } catch (e: Exception) {
                Log.e("VM", "Error fetching messages", e)
                _isLoading.value = false
            }
            _isLoading.value = false
        }
    }

    private val _notifications = MutableStateFlow<List<Notification>>(emptyList())
    val notifications: StateFlow<List<Notification>> = _notifications

    fun getNotifications(token: String) {
        viewModelScope.launch {
            _notifications.value = apiRequestHandler.getNotifications(token).body<List<Notification>>()
        }
    }
    fun deleteNotification(token: String, notificationId: String) {
        viewModelScope.launch {
            apiRequestHandler.deleteNotification(token, notificationId)
            _notifications.value = _notifications.value?.filterNot { it.id == notificationId }!!
        }
    }
    fun deleteAllNotifications(token: String) {
        viewModelScope.launch {
            if (!_notifications.value.isEmpty()){
                apiRequestHandler.deleteAllNotification(token)
                _notifications.value = emptyList()
            }
        }
    }

    fun signatureAnswer(token: String, signatureAnswerDto: SignatureAnswerDto) {
        viewModelScope.launch {
            apiRequestHandler.answerSignatureAsk(token, signatureAnswerDto)
            _notifications.value = _notifications.value?.filterNot { it.id == signatureAnswerDto.notificationId }!!
        }
    }


}