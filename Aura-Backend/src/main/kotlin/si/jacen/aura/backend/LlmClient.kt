package si.jacen.aura.backend

import io.ktor.client.HttpClient
import io.ktor.client.request.headers
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** 通义千问（阿里云百炼，OpenAI 兼容模式）对话补全客户端。 */
class LlmClient(
    private val client: HttpClient,
    private val apiKey: String,
    private val baseUrl: String,
    private val model: String,
) {

    // encodeDefaults 必须开启：否则取默认值的字段不会发出，思考模式与输出上限都会失效
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    @Serializable
    private data class Message(val role: String, val content: String? = null)

    @Serializable
    private data class ChatRequest(
        val model: String,
        val messages: List<Message>,
        val temperature: Double = 0.4,
        /** 限制单次输出，控制费用 */
        val max_tokens: Int = 800,
        /** qwen3.7-flash 默认开启思考模式，会拖慢回答并多耗输出 token */
        val enable_thinking: Boolean = false,
    )

    @Serializable
    private data class ChatResponse(val choices: List<Choice> = emptyList()) {
        @Serializable
        data class Choice(val message: Message? = null)
    }

    /** 生成回答。失败重试一次，最终失败抛异常由调用方记录并降级。 */
    suspend fun complete(systemPrompt: String, userPrompt: String): String {
        check(apiKey.isNotBlank()) { "未配置大模型密钥（llm.apiKey / LLM_API_KEY）" }
        return try {
            completeOnce(systemPrompt, userPrompt)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            delay(RETRY_DELAY_MS)
            completeOnce(systemPrompt, userPrompt)
        }
    }

    internal fun requestBody(systemPrompt: String, userPrompt: String): String = json.encodeToString(
        ChatRequest.serializer(),
        ChatRequest(
            model = model,
            messages = listOf(Message("system", systemPrompt), Message("user", userPrompt)),
        ),
    )

    internal fun parseAnswer(body: String): String =
        json.decodeFromString<ChatResponse>(body).choices.firstOrNull()?.message?.content?.trim()
            ?.takeIf { it.isNotEmpty() }
            ?: throw IllegalStateException("大模型返回空内容")

    private suspend fun completeOnce(systemPrompt: String, userPrompt: String): String {
        val resp = client.post("${baseUrl.trimEnd('/')}/chat/completions") {
            contentType(ContentType.Application.Json)
            headers { append(HttpHeaders.Authorization, "Bearer $apiKey") }
            setBody(requestBody(systemPrompt, userPrompt))
        }
        val body = resp.bodyAsText()
        if (resp.status.value != 200) {
            throw IllegalStateException("大模型 HTTP ${resp.status.value}: ${body.take(300)}")
        }
        return parseAnswer(body)
    }

    private companion object {
        const val RETRY_DELAY_MS = 800L
    }
}
