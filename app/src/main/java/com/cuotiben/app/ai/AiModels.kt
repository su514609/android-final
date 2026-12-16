package com.cuotiben.app.ai

/** 智谱 API（OpenAI 兼容格式）请求/响应模型 */
data class ChatRequest(
    val model: String = MODEL_GLM_4_FLASH,
    val messages: List<ChatMessage>,
    val temperature: Double = 0.2
) {
    companion object {
        const val MODEL_GLM_4_FLASH = "glm-4-flash"
    }
}

data class ChatMessage(val role: String, val content: String)

data class ChatResponse(
    val choices: List<ChatChoice>? = null,
    val error: ApiError? = null
)

data class ChatChoice(val message: ChatMessageDto? = null)

data class ChatMessageDto(val content: String? = null)

data class ApiError(val message: String? = null)
