package si.jacen.aura.backend

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.doubleOrNull
import java.math.BigDecimal
import java.math.RoundingMode

/**
 * 把 weather v1 的返回精简成适合喂给 LLM 的紧凑 JSON：原始数据一次逐日 + 逐小时近 27KB，
 * 直接拼接会被上下文长度上限截断。比例值（湿度/降水概率）同时换算成百分数，避免模型误读。
 */
object WeatherContext {

    /** 对回答天气问题无用的字段 */
    private val DROPPED = setOf(
        "metadata", "forecastEndTime", "temperatureAvg", "windGust", "windGustMax",
        "dewPoint", "pressure", "cloudCover", "degree", "speed", "intensity",
    )
    /** 白天/夜间段里与整日数据重复的字段 */
    private val DROPPED_IN_HALF_DAY = setOf("forecastStartTime", "temperatureMax", "temperatureMin")
    private val ISO_TIME = Regex("""\d{4}-(\d{2}-\d{2})T(\d{2}:\d{2}).*""")
    private val RATIOS = setOf("humidity", "probability")
    private val ASTRO_KEPT = setOf("sunrise", "sunset")

    /** 不是 JSON 对象返回 null（调用方按“无数据”处理）。 */
    fun compact(raw: String): String? = runCatching {
        (Json.parseToJsonElement(raw) as? JsonObject)?.let { simplify(it).toString() }
    }.getOrNull()

    private fun simplify(element: JsonElement): JsonElement = when (element) {
        is JsonArray -> JsonArray(element.map { simplify(it) })
        is JsonObject -> simplifyObject(element)
        is JsonPrimitive -> shortenTime(element)
    }

    /** "2026-12-04T18:00+08:00" → "12-04 18:00"（请求带 localTime=true，已是当地时间） */
    private fun shortenTime(value: JsonPrimitive): JsonPrimitive {
        val match = if (value.isString) ISO_TIME.matchEntire(value.content) else null
        return match?.let { JsonPrimitive("${it.groupValues[1]} ${it.groupValues[2]}") } ?: value
    }

    /** {"direction":{"compass":"ene"},"scale":1} → "ene 1级" */
    private fun windText(wind: JsonObject): JsonPrimitive {
        val compass = ((wind["direction"] as? JsonObject)?.get("compass") as? JsonPrimitive)?.content
        val scale = (wind["scale"] as? JsonPrimitive)?.content
        return JsonPrimitive(listOfNotNull(compass, scale?.let { "${it}级" }).joinToString(" "))
    }

    private fun simplifyObject(obj: JsonObject): JsonElement {
        // {"value":18.98,"unit":"°C"} → "19°C"
        val value = (obj["value"] as? JsonPrimitive)?.doubleOrNull
        if (value != null && obj.keys == setOf("value", "unit")) {
            return JsonPrimitive(number(value) + (obj["unit"] as JsonPrimitive).content)
        }
        // {"text":"多云","code":"101"} → "多云"
        if (obj.keys == setOf("text", "code")) return obj.getValue("text")

        return JsonObject(
            obj.filter { (key, v) -> key !in DROPPED && v !is JsonNull && v != JsonPrimitive("none") }
                .mapValues { (key, v) ->
                    val ratio = (v as? JsonPrimitive)?.doubleOrNull
                    when {
                        key in RATIOS && ratio != null -> JsonPrimitive(number(ratio * 100) + "%")
                        key == "astro" && v is JsonObject -> simplify(JsonObject(v.filterKeys { it in ASTRO_KEPT }))
                        key == "wind" && v is JsonObject -> windText(v)
                        (key == "daytime" || key == "nighttime") && v is JsonObject ->
                            simplify(JsonObject(v - DROPPED_IN_HALF_DAY))
                        key == "hours" && v is JsonArray ->
                            // 逐小时能见度意义不大，实时部分已有
                            simplify(JsonArray(v.map { h -> if (h is JsonObject) JsonObject(h - "visibility") else h }))
                        else -> simplify(v)
                    }
                },
        )
    }

    private fun number(value: Double): String =
        BigDecimal.valueOf(value).setScale(0, RoundingMode.HALF_UP)
            .takeIf { kotlin.math.abs(value) >= 10 }?.toPlainString()
            ?: BigDecimal.valueOf(value).setScale(1, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()
}
