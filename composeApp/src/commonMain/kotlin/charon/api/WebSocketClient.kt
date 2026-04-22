package dev.aamgasi.charon.api

import charon.model.conversation.message.ModelPersonality
import dev.aamgasi.charon.auth.AppConfig
import dev.aamgasi.charon.model.UserInfo
import dev.aamgasi.charon.model.conversation.Conversation
import dev.aamgasi.charon.model.conversation.message.Action
import dev.aamgasi.charon.model.conversation.message.Attachment
import dev.aamgasi.charon.model.conversation.message.MessageDto
import io.ktor.client.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.client.plugins.websocket.*
import io.ktor.client.request.*
import io.ktor.serialization.kotlinx.json.*
import io.ktor.websocket.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.serialization.json.*
import kotlinx.serialization.json.Json.Default.decodeFromJsonElement
import kotlin.time.Clock
import kotlin.time.Instant

@OptIn(kotlin.time.ExperimentalTime::class)
class WebSocketClient() {
    private val client = HttpClient {
        install(WebSockets)
        install(ContentNegotiation) {
            json(Json {
                ignoreUnknownKeys = true
                encodeDefaults = true
            })
        }
    }

    private var session: DefaultClientWebSocketSession? = null
    private var pingJob: Job? = null
    private val _messages = MutableSharedFlow<MessageDto>(extraBufferCapacity = 64)
    val messages: SharedFlow<MessageDto> = _messages
    private val _conversationUpdates = MutableSharedFlow<Conversation>(extraBufferCapacity = 64)
    val conversationUpdates: SharedFlow<Conversation> = _conversationUpdates

    private val _isConnected = MutableStateFlow(false)
    val isConnected: StateFlow<Boolean> = _isConnected

    private val _isSubscribed = MutableStateFlow(false)
    val isSubscribed: StateFlow<Boolean> = _isSubscribed

    private var reconnectJob: Job? = null
    private var shouldReconnect = true

    suspend fun connect(token: String) {
        println("🟢 Attempting WebSocket connect")

        try {
            client.webSocket(
                urlString = AppConfig.wsUrl,
                request = { header("Cookie", "CHARON=$token") }
            ) {
                session = this
                startPing()
                println("✅ WebSocket connected")
                _isConnected.value = true
                val receiveJob = launch {
                    try {
                        for (frame in incoming) {
                            if (frame is Frame.Text) {
                                val text = frame.readText()
                                val jsonElement = Json.parseToJsonElement(text)

                                val category = jsonElement.jsonObject["category"]?.jsonPrimitive?.contentOrNull
                                val dataElement = jsonElement.jsonObject["data"]

                                when (category) {
                                    "message" -> {
                                        val msg = Json.decodeFromJsonElement<MessageDto>(dataElement!!)
                                        _messages.emit(msg)
                                    }
                                    "conversation" -> {
                                        val conv = Json.decodeFromJsonElement<Conversation>(dataElement!!)
                                        _conversationUpdates.emit(conv)
                                    }
                                    else -> {
                                        println("Nieznany typ danych w WebSocket")
                                    }
                                }
                            }
                        }
                    } catch (e: Exception) {
                        println("💥 Error in receiving: ${e.message}")
                        _isConnected.value = false
                    }
                }

                receiveJob.join()
                println("📴 WebSocket session ended")
                _isConnected.value = false
                cleanupSession()
            }
        } catch (e: Exception) {
            println("❌ WebSocket connect failed: ${e.message}")
            _isConnected.value = false
        }

        if (shouldReconnect) {
            println("🔚 connect() exited — scheduling reconnect")
            scheduleReconnect(token)
        }
    }

    private fun scheduleReconnect(token: String) {
        if (reconnectJob?.isActive == true) return
        reconnectJob = CoroutineScope(Dispatchers.IO).launch {
            var delayTime = 2000L
            while (session == null && shouldReconnect) {
                println("♻️ Reconnecting in ${delayTime}ms...")
                delay(delayTime)
                try {
                    connect(token)
                    delayTime = 2000L
                } catch (e: Exception) {
                    delayTime = (delayTime * 2).coerceAtMost(30000L)
                }
            }
        }
    }

    private fun cleanupSession() {
        pingJob?.cancel()
        pingJob = null
        session = null
    }

    suspend fun disconnect() {
        shouldReconnect = false
        reconnectJob?.cancel()
        reconnectJob = null
        session?.close()
        _isConnected.value = false
        cleanupSession()
    }



    private fun startPing() {
        pingJob = CoroutineScope(Dispatchers.IO).launch {
            while (true) {
                delay(30000)
                session?.send(Frame.Text("""{"action":"PING"}"""))
            }
        }
    }

    suspend fun addParticipants(conversationId: String, senderInfo: UserInfo, participants : List<String> ) {
        send(
            MessageDto(
                id = "holder",
                action = Action.PARTICIPANTS_JOIN,
                conversationId = conversationId,
                senderInfo = senderInfo,
                content = participants.joinToString(";"),
                timestamp = null,
                type = MessageType.TEXT
            )
        )
    }
    suspend fun removeParticipant(conversationId: String, senderInfo: UserInfo, targetId : String ) {
        send(
            MessageDto(
                id = "holder",
                action = Action.PARTICIPANTS_LEAVE,
                conversationId = conversationId,
                senderInfo = senderInfo,
                content = targetId,
                timestamp = null,
                type = MessageType.TEXT
            )
        )
    }

    suspend fun leaveConversation(conversationId: String, senderInfo: UserInfo) {
        send(
            MessageDto(
                id = "holder",
                action = Action.PARTICIPANTS_LEAVE,
                conversationId = conversationId,
                senderInfo = senderInfo,
                content = senderInfo.id,
                timestamp = Clock.System.now(),
                type = MessageType.TEXT
            )
        )
    }
    suspend fun sendPrompt(
        conversationId: String,
        text: String,
        senderInfo: UserInfo,
        personality : ModelPersonality
    ) {
        println("sending Prompt =======================")
        send(
            MessageDto(
                id = "holder",
                action = Action.PROMPT,
                conversationId = conversationId,
                senderInfo = senderInfo,
                content = text,
                timestamp = Clock.System.now(),
                type = MessageType.TEXT,
                personality = personality
            )
        )
    }
    suspend fun sendMessage(
        conversationId: String,
        text: String,
        senderInfo: UserInfo
    ) {
        println("sending Message =======================")
        send(
            MessageDto(
                id = "holder",
                action = Action.MESSAGE,
                conversationId = conversationId,
                senderInfo = senderInfo,
                content = text,
                timestamp = Clock.System.now(),
                type = MessageType.TEXT
            )
        )
    }
    suspend fun sendImage(
        conversationId: String,
        senderInfo: UserInfo,
        images : List<Attachment>
    ) {
        send(
            MessageDto(
                id = "holder",
                action = Action.MESSAGE,
                conversationId = conversationId,
                senderInfo = senderInfo,
                content = "",
                timestamp = Clock.System.now(),
                type = MessageType.IMAGE,
                attachments = images
            )
        )
    }
    suspend fun sendImageMessage(
        conversationId: String,
        text: String,
        senderInfo: UserInfo,
        images : List<Attachment>
    ) {
        send(
            MessageDto(
                id = "holder",
                action = Action.MESSAGE,
                conversationId = conversationId,
                senderInfo = senderInfo,
                content = text,
                timestamp = Clock.System.now(),
                type = MessageType.TEXT_AND_IMAGE,
                attachments = images
            )
        )
    }


    suspend fun subscribe(
        conversationId: String,
        senderInfo: UserInfo
    ) {
        println("✅ Sub")
        send(
            MessageDto(
                id = "holder",
                action = Action.SUBSCRIBE,
                conversationId = conversationId,
                senderInfo = senderInfo,
                content = "",
                timestamp = Clock.System.now(),
                type = MessageType.TEXT
            )
        )
        _isSubscribed.value = true
    }
    suspend fun unsubscribe(
        conversationId: String,
        senderInfo: UserInfo
    ) {
        println("❌ Unsub")
        send(
            MessageDto(
                id = "holder",
                action = Action.UNSUBSCRIBE,
                conversationId = conversationId,
                senderInfo = senderInfo,
                content = "",
                timestamp = Clock.System.now(),
                type = MessageType.TEXT
            )
        )
        _isSubscribed.value = false
    }

    private suspend fun send(msg: MessageDto) {
        if (session == null) {
            println("❌ WebSocket session is null, cannot send")
        } else {
            println("✅ WebSocket session is active, sending message")
            session?.sendSerialized(msg)
        }
    }

    private suspend fun DefaultClientWebSocketSession.sendSerialized(message: MessageDto) {
        val json = Json.encodeToString(message)
        send(Frame.Text(json))
    }
}
