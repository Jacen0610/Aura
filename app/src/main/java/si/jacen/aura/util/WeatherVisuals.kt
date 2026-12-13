package si.jacen.aura.util

import si.jacen.aura.domain.model.TempUnit
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** 展示层格式化与描述（纯函数，便于单测）。 */
object WeatherVisuals {

    /** fxTime（2026-10-19T01:00+08:00）→ "01时"；解析失败原样返回。 */
    fun hourLabel(fxTime: String): String = runCatching {
        OffsetDateTime.parse(fxTime).format(DateTimeFormatter.ofPattern("HH时"))
    }.getOrDefault(fxTime)

    /** yyyy-MM-dd → "今天 / 明天 / 周三"。 */
    fun dayLabel(date: String, today: LocalDate = LocalDate.now()): String = runCatching {
        when (val d = LocalDate.parse(date)) {
            today -> "今天"
            today.plusDays(1) -> "明天"
            else -> WEEKDAYS[d.dayOfWeek.value - 1]
        }
    }.getOrDefault(date)

    private val WEEKDAYS = listOf("周一", "周二", "周三", "周四", "周五", "周六", "周日")

    /** 温度显示：6° / 43°（华氏换算）。 */
    fun temp(celsius: Int?, unit: TempUnit): String {
        if (celsius == null) return "--"
        val value = when (unit) {
            TempUnit.CELSIUS -> celsius
            TempUnit.FAHRENHEIT -> celsius * 9 / 5 + 32
        }
        return "$value°"
    }

    /** fxTime → "HH:mm"。 */
    fun shortTime(fxTime: String): String = runCatching {
        OffsetDateTime.parse(fxTime).format(DateTimeFormatter.ofPattern("HH:mm"))
    }.getOrDefault(fxTime)

    /** UTC 等任意时区的时刻 → [zone]（默认设备时区）的 "HH:mm"。 */
    fun localTime(raw: String, zone: ZoneId = ZoneId.systemDefault()): String = runCatching {
        OffsetDateTime.parse(raw).atZoneSameInstant(zone).format(DateTimeFormatter.ofPattern("HH:mm"))
    }.getOrDefault(raw)

    /** obsTime/updateTime → "MM-dd HH:mm"。 */
    fun dateTimeLabel(raw: String?): String {
        if (raw.isNullOrBlank()) return ""
        return runCatching {
            OffsetDateTime.parse(raw).format(DateTimeFormatter.ofPattern("MM-dd HH:mm"))
        }.getOrDefault(raw)
    }

    private val WIND_NAMES = listOf(
        "北风", "东北偏北风", "东北风", "东北偏东风", "东风", "东南偏东风", "东南风", "东南偏南风",
        "南风", "西南偏南风", "西南风", "西南偏西风", "西风", "西北偏西风", "西北风", "西北偏北风",
    )

    /** 风向名 → 来向角度（正北 0°，顺时针）；无持续风向返回 null。 */
    fun windDegree(name: String?): Float? =
        WIND_NAMES.indexOf(name).takeIf { it >= 0 }?.let { it * 22.5f }

    fun uvLabel(index: Int): String = when {
        index <= 2 -> "弱"
        index <= 5 -> "中等"
        index <= 7 -> "强"
        index <= 10 -> "很强"
        else -> "极强"
    }

    fun humidityLabel(percent: Int): String = when {
        percent < 40 -> "偏干燥"
        percent <= 70 -> "舒适"
        else -> "偏潮湿"
    }

    fun visibilityLabel(km: Double): String = when {
        km >= 10 -> "视野清晰"
        km >= 4 -> "视野一般"
        km >= 1 -> "视野较差"
        else -> "能见度很低"
    }

    fun pressureLabel(hpa: Int): String = when {
        hpa > 1020 -> "气压偏高"
        hpa < 1006 -> "气压偏低"
        else -> "气压正常"
    }

    fun feelsLikeLabel(feelsLike: Int, temperature: Int?): String {
        val diff = feelsLike - (temperature ?: feelsLike)
        return when {
            diff >= 2 -> "比实际气温更暖"
            diff <= -2 -> "比实际气温更冷"
            else -> "与实际气温接近"
        }
    }

    /** 某天的 [min, max] 在整周 [weekMin, weekMax] 中占据的区间（0~1）。 */
    fun rangeFraction(min: Int, max: Int, weekMin: Int, weekMax: Int): Pair<Float, Float> {
        val span = (weekMax - weekMin).toFloat()
        if (span <= 0f) return 0f to 1f
        return ((min - weekMin) / span).coerceIn(0f, 1f) to ((max - weekMin) / span).coerceIn(0f, 1f)
    }
}
