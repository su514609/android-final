package com.cuotiben.app.ai

/** OpenAI 兼容格式的请求/响应模型 */
data class ChatRequest(
    val model: String,
    val messages: List<ChatMessage>,
    val temperature: Double = 0.2
)

data class ChatMessage(val role: String, val content: String)

data class ChatResponse(
    val choices: List<ChatChoice>? = null,
    val error: ApiError? = null
)

data class ChatChoice(val message: ChatMessageDto? = null)

data class ChatMessageDto(val content: String? = null)

data class ApiError(val message: String? = null)
