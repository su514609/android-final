package com.cuotiben.app.ai

import com.cuotiben.app.data.Question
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
            """{"question":"q","answer":"a","analysis":"x","knowledgePoints":["递归"," 递归 ","栈"],"difficulty":9,"subject":"数据结构","questionType":"判断题"}"""
        )
        val result = service.analyze("题干")
        assertTrue(result is AiResult.Success)
        val analysis = (result as AiResult.Success).data
        assertEquals("数据结构", analysis.subject)
        assertEquals(listOf("递归", "栈"), analysis.knowledgePoints)
        assertEquals(5, analysis.difficulty)
        assertEquals("a", analysis.answer)
        assertEquals("判断题", analysis.questionType)
    }

    @Test
    fun `题型缺失或不在枚举内时回退为选择题`() = runBlocking {
        enqueueAnalysis(
            """{"question":"q","answer":"a","analysis":"x","knowledgePoints":["栈"],"difficulty":3,"subject":"数据结构","questionType":"填空题"}"""
        )
        assertEquals("选择题", (service.analyze("题干") as AiResult.Success).data.questionType)

        enqueueAnalysis(
            """{"question":"q","answer":"a","analysis":"x","knowledgePoints":["栈"],"difficulty":3,"subject":"数据结构"}"""
        )
        assertEquals("选择题", (service.analyze("题干") as AiResult.Success).data.questionType)
    }

    @Test
    fun `变式题按原题生成并可解析`() = runBlocking {
        enqueueAnalysis("""{"question":"变式题干","answer":"正确","analysis":"解析"}""")
        val original = Question(
            ocrText = "栈是先进先出的线性结构",
            questionType = Question.TYPE_JUDGE,
            answer = "错误",
            analysis = "栈是先进后出",
            knowledgePoints = "栈",
            subject = "数据结构"
        )
        val result = service.generateVariant(original)
        assertTrue(result is AiResult.Success)
        assertEquals("变式题干", (result as AiResult.Success).data.question)
        assertEquals("正确", result.data.answer)

        val body = server.takeRequest().body.readUtf8()
        assertTrue(body.contains("栈是先进先出的线性结构"))
        assertTrue(body.contains("判断题"))
    }

    @Test
    fun `变式题内容无法解析时返回失败`() = runBlocking {
        repeat(3) { enqueueAnalysis("抱歉，我无法完成这个请求。") }
        val result = service.generateVariant(Question(ocrText = "题干"))
        assertEquals(AiResult.Failure(FailureReason.NETWORK_OR_PARSE), result)
        assertEquals(3, server.requestCount)
    }

    @Test
    fun `变式题请求使用高温度采样`() = runBlocking {
        enqueueAnalysis("""{"question":"队列只允许在队尾插入、队头删除，属于先进先出的线性结构","answer":"正确","analysis":"队列先进先出"}""")
        val original = Question(
            ocrText = "栈是先进后出的线性结构",
            questionType = Question.TYPE_JUDGE,
            answer = "错误",
            analysis = "栈是先进后出",
            knowledgePoints = "栈",
            subject = "数据结构"
        )
        assertTrue(service.generateVariant(original) is AiResult.Success)
        val body = server.takeRequest().body.readUtf8()
        assertTrue(body.contains("\"temperature\":0.8"))
    }

    @Test
    fun `变式题与原题雷同时自动重试生成`() = runBlocking {
        enqueueAnalysis("""{"question":"栈是先进后出的线性结构","answer":"正确","analysis":"栈是先进后出"}""")
        enqueueAnalysis("""{"question":"队列只允许在队尾插入元素、在队头删除元素，属于先进先出的线性结构","answer":"正确","analysis":"队列先进先出"}""")
        val original = Question(
            ocrText = "栈是先进后出的线性结构",
            questionType = Question.TYPE_JUDGE,
            answer = "错误",
            analysis = "栈是先进后出",
            knowledgePoints = "栈",
            subject = "数据结构"
        )
        val result = service.generateVariant(original)
        assertTrue(result is AiResult.Success)
        assertEquals(2, server.requestCount)
    }

    @Test
    fun `code fence 包裹的内容仍可解析`() = runBlocking {
        enqueueAnalysis(
            "```json\n{\"question\":\"q\",\"answer\":\"a\",\"analysis\":\"x\",\"knowledgePoints\":[\"TCP\"],\"difficulty\":3,\"subject\":\"网络\"}\n```"
        )
        val result = service.analyze("题干")
        assertTrue(result is AiResult.Success)
        assertEquals(listOf("TCP"), (result as AiResult.Success).data.knowledgePoints)
    }

    @Test
    fun `前后夹杂说明文字时通过正则截取 JSON`() = runBlocking {
        enqueueAnalysis(
            "好的，以下是对这道题的分析：{\"question\":\"q\",\"answer\":\"a\",\"analysis\":\"x\",\"knowledgePoints\":[\"OSI\"],\"difficulty\":2,\"subject\":\"网络\"} 希望有帮助！"
        )
        val result = service.analyze("题干")
        assertTrue(result is AiResult.Success)
        assertEquals("网络", (result as AiResult.Success).data.subject)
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
