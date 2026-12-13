package si.jacen.aura.util

import java.time.Instant
import java.time.LocalTime
import java.time.OffsetDateTime
import java.time.ZoneId

/** 昼夜判断：按查询城市的当地时间，而不是手机时区。 */
object DayCycle {

    /** 城市当地的当前时刻；时区偏移取自数据时间 [observedAt]，缺失时退回手机时区。 */
    fun cityTime(
        observedAt: String?,
        now: Instant = Instant.now(),
        fallback: ZoneId = ZoneId.systemDefault(),
    ): LocalTime {
        val offset = observedAt?.let { runCatching { OffsetDateTime.parse(it).offset }.getOrNull() }
        return if (offset != null) now.atOffset(offset).toLocalTime() else now.atZone(fallback).toLocalTime()
    }

    /** 白昼进度：0 = 日出，1 = 日落，范围外即夜间；数据缺失返回 null。 */
    fun sunProgress(time: LocalTime, sunrise: String?, sunset: String?): Float? {
        val rise = parse(sunrise) ?: return null
        val set = parse(sunset) ?: return null
        val span = set.toSecondOfDay() - rise.toSecondOfDay()
        if (span <= 0) return null
        return (time.toSecondOfDay() - rise.toSecondOfDay()).toFloat() / span
    }

    /** 没有日出日落数据时，退回图标代码（150~199、350~399、450~499 为夜间）。 */
    fun isNight(time: LocalTime, sunrise: String?, sunset: String?, iconCode: String): Boolean {
        val progress = sunProgress(time, sunrise, sunset)
        if (progress != null) return progress < 0f || progress >= 1f
        val code = iconCode.toIntOrNull() ?: return false
        return code in 100..499 && code % 100 >= 50
    }

    private fun parse(clock: String?): LocalTime? =
        clock?.let { runCatching { LocalTime.parse(it) }.getOrNull() }
}
