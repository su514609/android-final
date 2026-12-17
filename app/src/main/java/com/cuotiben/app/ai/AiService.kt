package com.cuotiben.app.ai

import com.cuotiben.app.data.Question
import com.google.gson.Gson
import com.google.gson.annotations.SerializedName
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.delay
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

sealed class AiResult<out T> {
    data class Success<T>(val data: T) : AiResult<T>()
    data class Failure(val reason: FailureReason) : AiResult<Nothing>()
}

/** AI 解析失败原因，UI 层据此映射 strings.xml 文案与兜底入口 */
enum class FailureReason {
    /** 未配置 API Key，UI 引导跳转设置页 */
    NO_API_KEY,

    /** 接口返回错误（Key 无效、额度不足、限流等） */
    API_ERROR,

    /** 网络异常或返回内容无法解析 */
    NETWORK_OR_PARSE
}

/**
 * 大模型解析服务：
 * 1. 组装 Prompt 调用大模型（OpenAI 兼容接口）；
 * 2. 失败自动重试，最多 2 次；
 * 3. 返回非法 JSON 时用正则截取 {...} 再解析；
 * 4. 全部失败返回 Failure，由 UI 层进入手动填写兜底。
 * baseUrlResolver 与 retryDelayBaseMs 供单元测试注入 MockWebServer 与免等待重试。
 */
class AiService(
    private val config: AiConfig,
    private val baseUrlResolver: (AiProvider) -> String = { it.baseUrl },
    private val retryDelayBaseMs: Long = RETRY_DELAY_BASE_MS
) {

    private val gson = Gson()

    private val apiCache = mutableMapOf<AiProvider, AiApi>()

    private fun apiFor(provider: AiProvider): AiApi = apiCache.getOrPut(provider) {
        val client = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .build()
        Retrofit.Builder()
            .baseUrl(baseUrlResolver(provider))
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(AiApi::class.java)
    }

    suspend fun analyze(ocrText: String): AiResult<AiAnalysis> =
        requestParsed(PromptBuilder.build(ocrText), DEFAULT_TEMPERATURE) { parseAnalysis(it) }

    /** 基于一道错题生成变式题，供复习时拓展练习；高温度采样提升多样性，客户端校验雷同并重试 */
    suspend fun generateVariant(q: Question): AiResult<VariantQuestion> =
        requestParsed(PromptBuilder.buildVariant(q), VARIANT_TEMPERATURE) { content ->
            parseVariant(content)?.takeUnless { isTooSimilar(q.ocrText, it.question) }
        }

    /** 调用大模型并把返回内容解析为目标类型；解析失败与网络失败同样触发重试 */
    private suspend fun <T : Any> requestParsed(
        prompt: String,
        temperature: Double,
        parse: (String) -> T?
    ): AiResult<T> {
        val apiKey = config.apiKey
        if (apiKey.isBlank()) {
            return AiResult.Failure(FailureReason.NO_API_KEY)
        }
        val provider = AiProvider.fromPref(config.provider)
        val request = ChatRequest(
            model = provider.model,
            messages = listOf(ChatMessage(role = "user", content = prompt)),
            temperature = temperature
        )
        val api = apiFor(provider)

        repeat(MAX_ATTEMPTS) { attempt ->
            val response = runCatching { api.chat("Bearer $apiKey", request) }.getOrNull()
            if (response != null) {
                if (response.error != null) {
                    return AiResult.Failure(FailureReason.API_ERROR)
                }
                val content = response.choices?.firstOrNull()?.message?.content.orEmpty()
                if (content.isNotBlank()) {
                    parse(content)?.let { return AiResult.Success(it) }
                }
            }
            if (attempt < MAX_ATTEMPTS - 1) {
                delay(retryDelayBaseMs * (attempt + 1))
            }
        }
        return AiResult.Failure(FailureReason.NETWORK_OR_PARSE)
    }

    /** 返回结构的可空 DTO，避免 Gson 把缺失字段填成 null 导致非空类型崩溃 */
    private data class AiAnalysisDto(
        val question: String? = null,
        val answer: String? = null,
        val analysis: String? = null,
        @SerializedName("knowledgePoints") val knowledgePoints: List<String>? = null,
        val difficulty: Int? = null,
        val subject: String? = null,
        val questionType: String? = null
    )

    private data class VariantQuestionDto(
        val question: String? = null,
        val answer: String? = null,
        val analysis: String? = null
    )

    /** 去掉 markdown 代码块标记后，按整体与 {...} 截取两种候选依次尝试解析 */
    private inline fun <T : Any> parseJson(content: String, convert: (String) -> T?): T? {
        val cleaned = content.trim()
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
        val candidates = listOfNotNull(
            cleaned.takeIf { it.isNotBlank() },
            Regex("""\{[\s\S]*\}""").find(content)?.value
        )
        for (candidate in candidates) {
            convert(candidate)?.let { return it }
        }
        return null
    }

    private fun parseAnalysis(content: String): AiAnalysis? = parseJson(content) { candidate ->
        val dto = runCatching { gson.fromJson(candidate, AiAnalysisDto::class.java) }.getOrNull()
            ?: return@parseJson null
        if (dto.question.isNullOrBlank() && dto.answer.isNullOrBlank()) return@parseJson null
        AiAnalysis(
            question = dto.question.orEmpty(),
            answer = dto.answer.orEmpty(),
            analysis = dto.analysis.orEmpty(),
            knowledgePoints = dto.knowledgePoints.orEmpty().map { it.trim() }.filter { it.isNotBlank() }.distinct(),
            difficulty = (dto.difficulty ?: 3).coerceIn(1, 5),
            subject = dto.subject.orEmpty().ifBlank { DEFAULT_SUBJECT },
            questionType = Question.normalizeType(dto.questionType)
        )
    }

    private fun parseVariant(content: String): VariantQuestion? = parseJson(content) { candidate ->
        val dto = runCatching { gson.fromJson(candidate, VariantQuestionDto::class.java) }.getOrNull()
            ?: return@parseJson null
        if (dto.question.isNullOrBlank() && dto.answer.isNullOrBlank()) return@parseJson null
        VariantQuestion(
            question = dto.question.orEmpty(),
            answer = dto.answer.orEmpty(),
            analysis = dto.analysis.orEmpty()
        )
    }

    private fun normalize(s: String): String = s.replace(Regex("\\s+"), "")

    /**
     * 变式题防雷同校验：去空白后完全相同、一方包含另一方，
     * 或字符级重合度达到 90% 均视为与原题雷同。
     */
    private fun isTooSimilar(original: String, variant: String): Boolean {
        val a = normalize(original)
        val b = normalize(variant)
        if (a.isBlank() || b.isBlank()) return false
        if (a == b) return true
        if (a.contains(b) || b.contains(a)) return true
        val freqA = a.groupingBy { it }.eachCount()
        val freqB = b.groupingBy { it }.eachCount()
        var overlap = 0
        for ((ch, count) in freqA) overlap += minOf(count, freqB[ch] ?: 0)
        return overlap.toDouble() / maxOf(a.length, b.length) >= 0.9
    }

    companion object {
        private const val MAX_ATTEMPTS = 3
        private const val RETRY_DELAY_BASE_MS = 1000L
        private const val DEFAULT_SUBJECT = "其他"
        private const val DEFAULT_TEMPERATURE = 0.2
        private const val VARIANT_TEMPERATURE = 0.8
    }
}
