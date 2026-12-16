package com.cuotiben.app.ai

import com.google.gson.Gson
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class AiServiceTest {

    private lateinit var server: MockWebServer
    private lateinit var service: AiService

    private class FakeConfig(override val apiKey: String, override val provider: String) : AiConfig

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        service = AiService(
            config = FakeConfig("test-key", "deepseek"),
            baseUrlResolver = { server.url("/").toString() },
            retryDelayBaseMs = 0
        )
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    /** 把 AI 返回的分析 JSON 包装成 OpenAI 兼容响应体入队 */
    private fun enqueueAnalysis(rawContent: String) {
        val body = Gson().toJson(
            mapOf("choices" to listOf(mapOf("message" to mapOf("content" to rawContent))))
        )
        server.enqueue(
            MockResponse().setResponseCode(200)
                .setHeader("Content-Type", "application/json")
                .setBody(body)
        )
    }

    @Test
    fun `正常 JSON 解析成功且字段规范化`() = runBlocking {
        enqueueAnalysis(
            """{"question":"q","answer":"a","analysis":"x","knowledgePoints":["递归"," 递归 ","栈"],"difficulty":9,"subject":"数据结构"}"""
        )
        val result = service.analyze("题干")
        assertTrue(result is AiResult.Success)
        val analysis = (result as AiResult.Success).analysis
        assertEquals("数据结构", analysis.subject)
        assertEquals(listOf("递归", "栈"), analysis.knowledgePoints)
        assertEquals(5, analysis.difficulty)
        assertEquals("a", analysis.answer)
    }

    @Test
    fun `code fence 包裹的内容仍可解析`() = runBlocking {
        enqueueAnalysis(
            "```json\n{\"question\":\"q\",\"answer\":\"a\",\"analysis\":\"x\",\"knowledgePoints\":[\"TCP\"],\"difficulty\":3,\"subject\":\"网络\"}\n```"
        )
        val result = service.analyze("题干")
        assertTrue(result is AiResult.Success)
        assertEquals(listOf("TCP"), (result as AiResult.Success).analysis.knowledgePoints)
    }

    @Test
    fun `前后夹杂说明文字时通过正则截取 JSON`() = runBlocking {
        enqueueAnalysis(
            "好的，以下是对这道题的分析：{\"question\":\"q\",\"answer\":\"a\",\"analysis\":\"x\",\"knowledgePoints\":[\"OSI\"],\"difficulty\":2,\"subject\":\"网络\"} 希望有帮助！"
        )
        val result = service.analyze("题干")
        assertTrue(result is AiResult.Success)
        assertEquals("网络", (result as AiResult.Success).analysis.subject)
    }

    @Test
    fun `接口返回错误时判定 API_ERROR 且不重试`() = runBlocking {
        server.enqueue(
            MockResponse().setResponseCode(200)
                .setHeader("Content-Type", "application/json")
                .setBody("""{"error":{"message":"Invalid API key"}}""")
        )
        val result = service.analyze("题干")
        assertEquals(AiResult.Failure(FailureReason.API_ERROR), result)
        assertEquals(1, server.requestCount)
    }

    @Test
    fun `内容无法解析时重试三次后返回 NETWORK_OR_PARSE`() = runBlocking {
        repeat(3) {
            server.enqueue(
                MockResponse().setResponseCode(200)
                    .setHeader("Content-Type", "application/json")
                    .setBody("""{"choices":[{"message":{"content":"这不是JSON"}}]}""")
            )
        }
        val result = service.analyze("题干")
        assertEquals(AiResult.Failure(FailureReason.NETWORK_OR_PARSE), result)
        assertEquals(3, server.requestCount)
    }

    @Test
    fun `未配置 API Key 时不发请求直接失败`() = runBlocking {
        service = AiService(
            config = FakeConfig("", "deepseek"),
            baseUrlResolver = { server.url("/").toString() },
            retryDelayBaseMs = 0
        )
        val result = service.analyze("题干")
        assertEquals(AiResult.Failure(FailureReason.NO_API_KEY), result)
        assertEquals(0, server.requestCount)
    }
}
