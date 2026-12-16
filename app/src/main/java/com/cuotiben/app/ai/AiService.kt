package com.cuotiben.app.ai

import com.cuotiben.app.data.SettingsRepository
import com.google.gson.Gson
import com.google.gson.annotations.SerializedName
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.delay
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

sealed class AiResult {
    data class Success(val analysis: AiAnalysis) : AiResult()
    data class Failure(val message: String) : AiResult()
}

/**
 * 大模型解析服务：
 * 1. 组装 Prompt 调用智谱 GLM-4-Flash（OpenAI 兼容接口）；
 * 2. 失败自动重试，最多 2 次；
 * 3. 返回非法 JSON 时用正则截取 {...} 再解析；
 * 4. 全部失败返回 Failure，由 UI 层进入手动填写兜底。
 */
class AiService(private val settingsRepository: SettingsRepository) {

    private val gson = Gson()

    private val api: AiApi by lazy {
        val client = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .build()
        Retrofit.Builder()
            .baseUrl("https://open.bigmodel.cn/")
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(AiApi::class.java)
    }

    suspend fun analyze(ocrText: String): AiResult {
        val apiKey = settingsRepository.apiKey
        if (apiKey.isBlank()) {
            return AiResult.Failure("请先在设置页配置 API Key")
        }
        val prompt = PromptBuilder.build(ocrText)
        val request = ChatRequest(messages = listOf(ChatMessage(role = "user", content = prompt)))

        repeat(MAX_ATTEMPTS) { attempt ->
            val response = runCatching { api.chat("Bearer $apiKey", request) }.getOrNull()
            if (response != null) {
                if (response.error != null) {
                    return AiResult.Failure("API 返回错误：${response.error.message ?: "未知错误"}")
                }
                val content = response.choices?.firstOrNull()?.message?.content.orEmpty()
                if (content.isNotBlank()) {
                    val parsed = parseContent(content)
                    if (parsed != null) return AiResult.Success(parsed)
                }
            }
            if (attempt < MAX_ATTEMPTS - 1) {
                delay(RETRY_DELAY_BASE_MS * (attempt + 1))
            }
        }
        return AiResult.Failure("AI 解析失败，网络异常或额度不足，可重试或手动填写")
    }

    /** 返回结构的可空 DTO，避免 Gson 把缺失字段填成 null 导致非空类型崩溃 */
    private data class AiAnalysisDto(
        val question: String? = null,
        val answer: String? = null,
        val analysis: String? = null,
        @SerializedName("knowledgePoints") val knowledgePoints: List<String>? = null,
        val difficulty: Int? = null,
        val subject: String? = null
    )

    private fun parseContent(content: String): AiAnalysis? {
        val cleaned = content.trim()
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
        val jsonCandidates = listOfNotNull(
            cleaned.takeIf { it.isNotBlank() },
            Regex("""\{[\s\S]*\}""").find(content)?.value
        )
        for (candidate in jsonCandidates) {
            val dto = runCatching { gson.fromJson(candidate, AiAnalysisDto::class.java) }.getOrNull()
                ?: continue
            if (dto.question.isNullOrBlank() && dto.answer.isNullOrBlank()) continue
            return AiAnalysis(
                question = dto.question.orEmpty(),
                answer = dto.answer.orEmpty(),
                analysis = dto.analysis.orEmpty(),
                knowledgePoints = dto.knowledgePoints.orEmpty().map { it.trim() }.filter { it.isNotBlank() }.distinct(),
                difficulty = (dto.difficulty ?: 3).coerceIn(1, 5),
                subject = dto.subject.orEmpty().ifBlank { DEFAULT_SUBJECT }
            )
        }
        return null
    }

    companion object {
        private const val MAX_ATTEMPTS = 3
        private const val RETRY_DELAY_BASE_MS = 1000L
        private const val DEFAULT_SUBJECT = "其他"
    }
}
