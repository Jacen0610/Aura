package si.jacen.aura.backend

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class WeatherContextTest {

    private fun fixture(name: String): String =
        javaClass.getResource("/weather_v1/$name.json")!!.readText()

    @Test
    fun `真实返回精简后整体放得进上下文上限`() {
        val parts = listOf("current", "daily", "hourly").map { assertNotNull(WeatherContext.compact(fixture(it))) }
        val total = parts.sumOf { it.length }
        // 留出空气质量(600)、分节标题以及文字更长的天气现象的余量
        assertTrue(total < AskService.MAX_CONTEXT_CHARS - 1500, "精简后仍有 $total 字符")
        assertFalse(parts.any { it.contains("metadata") || it.contains("moonrise") })
    }

    @Test
    fun `单位合并与比例换算`() {
        val compact = WeatherContext.compact(
            """{"condition":{"text":"多云","code":"101"},"temperature":{"value":18.98,"unit":"°C"},
                "humidity":0.89,"precipitation":{"amount":{"value":0.44,"unit":"mm"},"probability":0.58}}""",
        )
        assertTrue(compact!!.contains("\"condition\":\"多云\""))
        assertTrue(compact.contains("\"temperature\":\"19°C\""))
        assertTrue(compact.contains("\"humidity\":\"89%\""))
        assertTrue(compact.contains("\"probability\":\"58%\""))
        assertTrue(compact.contains("\"amount\":\"0.4mm\""))
    }

    @Test
    fun `时间缩短且风力合并`() {
        val compact = WeatherContext.compact(
            """{"hours":[{"forecastTime":"2026-12-04T18:00+08:00","wind":{"direction":{"degree":68,"compass":"ene"},"scale":1},
                "visibility":{"value":18740,"unit":"m"}}]}""",
        )
        assertEquals("""{"hours":[{"forecastTime":"12-04 18:00","wind":"ene 1级"}]}""", compact)
    }

    @Test
    fun `非 JSON 返回 null`() {
        assertNull(WeatherContext.compact("<html>"))
    }
}
