package dev.aamgasi.charon.model.conversation.message

enum class Action {
    SUBSCRIBE,
    UNSUBSCRIBE,
    PARTICIPANTS_JOIN,
    PARTICIPANTS_LEAVE,
    MESSAGE,
    PROMPT,
    THINKING,
    AIRESPONSE,
    STILLTHINKING,
    ERROR,
    PING,
    STATUS_UPDATE,
    CONVERSATION_UPDATED
}
