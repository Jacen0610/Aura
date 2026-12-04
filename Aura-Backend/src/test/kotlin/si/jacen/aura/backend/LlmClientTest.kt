package si.jacen.aura.backend

import io.ktor.client.HttpClient
import io.ktor.client.engine.cio.CIO
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class LlmClientTest {

    private val llm = LlmClient(HttpClient(CIO), "k", "https://example.invalid/v1", "qwen3.7-flash")

    @Test
    fun `请求体显式关闭思考并限制输出长度`() {
        val body = llm.requestBody("系统", "问题")

        assertTrue(body.contains("\"model\":\"qwen3.7-flash\""), body)
        assertTrue(body.contains("\"enable_thinking\":false"), body)
        assertTrue(body.contains("\"max_tokens\":800"), body)
        assertTrue(body.contains("\"role\":\"system\""), body)
    }

    @Test
    fun `解析 OpenAI 兼容返回`() {
        val body = """{"choices":[{"message":{"role":"assistant","content":" 需要带伞 "}}],"usage":{"total_tokens":9}}"""
        assertEquals("需要带伞", llm.parseAnswer(body))
        assertFailsWith<IllegalStateException> { llm.parseAnswer("""{"choices":[]}""") }
    }
}
