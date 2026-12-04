package si.jacen.aura.data.network.dto

import kotlinx.serialization.Serializable

/**
 * 与自建代理（透明转发和风）返回结构一一对应的 DTO。
 * 所有字段可空并带默认值：字段增删不应导致解析崩溃。
 */

// ---------- 天气 weather v1 ----------

/** 带单位的数值，如 {"value":18.98,"unit":"°C"} */
@Serializable
data class QuantityDto(val value: Double? = null, val unit: String? = null)

/** 天气现象；code 与图标代码同一套编号，但没有夜间代码 */
@Serializable
data class ConditionDto(val text: String? = null, val code: String? = null)

@Serializable
data class WindDto(val direction: WindDirectionDto? = null, val scale: Double? = null)

/** compass 为英文缩写（n/nne/…/none/vrb），lang=zh 时也不翻译 */
@Serializable
data class WindDirectionDto(val compass: String? = null)

/** probability 范围 0~1 */
@Serializable
data class PrecipitationDto(val amount: QuantityDto? = null, val probability: Double? = null)

@Serializable
data class WeatherCurrentDto(
    val validTime: String? = null,
    val condition: ConditionDto? = null,
    val temperature: QuantityDto? = null,
    val feelsLike: QuantityDto? = null,
    /** 0~1 */
    val humidity: Double? = null,
    val wind: WindDto? = null,
    val precipitation: PrecipitationDto? = null,
    val pressure: QuantityDto? = null,
    /** 单位：米 */
    val visibility: QuantityDto? = null,
    /** 0~1 */
    val cloudCover: Double? = null,
)

@Serializable
data class WeatherHourlyDto(
    val hours: List<HourDto> = emptyList(),
)

@Serializable
data class HourDto(
    val forecastTime: String? = null,
    val condition: ConditionDto? = null,
    val temperature: QuantityDto? = null,
    val precipitation: PrecipitationDto? = null,
)

@Serializable
data class WeatherDailyDto(
    val days: List<DayDto> = emptyList(),
)

@Serializable
data class DayDto(
    val forecastStartTime: String? = null,
    val astro: AstroDto? = null,
    val temperatureMax: QuantityDto? = null,
    val temperatureMin: QuantityDto? = null,
    val uvIndexMax: Double? = null,
    /** 当地 07:00~19:00 */
    val daytime: HalfDayDto? = null,
    /** 当地 19:00~次日 07:00 */
    val nighttime: HalfDayDto? = null,
)

@Serializable
data class AstroDto(val sunrise: String? = null, val sunset: String? = null)

@Serializable
data class HalfDayDto(
    val condition: ConditionDto? = null,
    val precipitation: PrecipitationDto? = null,
)

// ---------- 城市 / Geo v2 ----------

@Serializable
data class GeoLookupDto(
    val code: String? = null,
    val location: List<GeoLocationDto> = emptyList(),
)

@Serializable
data class GeoLocationDto(
    val name: String? = null,
    val id: String? = null,
    val lat: String? = null,
    val lon: String? = null,
    val adm1: String? = null,
    val adm2: String? = null,
    val country: String? = null,
)

// ---------- 空气质量 v1 ----------

@Serializable
data class AirCurrentDto(
    val indexes: List<AirIndexDto> = emptyList(),
    val pollutants: List<AirPollutantDto> = emptyList(),
)

@Serializable
data class AirIndexDto(
    val code: String? = null,
    val name: String? = null,
    /** 部分标准（如 QAQI）返回小数，不能按整数解析 */
    val aqi: Double? = null,
    val aqiDisplay: String? = null,
    val level: String? = null,
    val category: String? = null,
    val color: AirColorDto? = null,
    val primaryPollutant: AirPollutantRefDto? = null,
    val health: AirHealthDto? = null,
)

@Serializable
data class AirColorDto(val red: Int = 0, val green: Int = 0, val blue: Int = 0)

@Serializable
data class AirPollutantRefDto(val code: String? = null, val name: String? = null)

@Serializable
data class AirHealthDto(val effect: String? = null, val advice: AirAdviceDto? = null)

@Serializable
data class AirAdviceDto(val generalPopulation: String? = null, val sensitivePopulation: String? = null)

@Serializable
data class AirPollutantDto(
    val code: String? = null,
    val name: String? = null,
    val concentration: AirConcentrationDto? = null,
)

@Serializable
data class AirConcentrationDto(val value: Double? = null, val unit: String? = null)

@Serializable
data class AirHourlyForecastDto(
    val hours: List<AirHourlyEntryDto> = emptyList(),
)

@Serializable
data class AirHourlyEntryDto(
    /** UTC 时刻，如 2026-10-27T06:00Z */
    val forecastTime: String? = null,
    val indexes: List<AirIndexDto> = emptyList(),
)

// ---------- 离线快照包装 ----------

@Serializable
data class WeatherSnapshotDto(
    val current: WeatherCurrentDto = WeatherCurrentDto(),
    val hourly: WeatherHourlyDto = WeatherHourlyDto(),
    val daily: WeatherDailyDto = WeatherDailyDto(),
)

@Serializable
data class AirSnapshotDto(
    val current: AirCurrentDto = AirCurrentDto(),
    val hourly: AirHourlyForecastDto = AirHourlyForecastDto(),
)

// ---------- 预警与分钟级降水 ----------

/** 新版实时预警 weatheralert/v1（v7/warning/now 已于 2026-10-01 停服） */
@Serializable
data class WeatherAlertDto(
    val alerts: List<AlertDto> = emptyList(),
)

@Serializable
data class AlertDto(
    val id: String? = null,
    val senderName: String? = null,
    val issuedTime: String? = null,
    val messageType: AlertMessageTypeDto? = null,
    val eventType: AlertEventTypeDto? = null,
    val severity: String? = null,
    val color: AlertColorDto? = null,
    val effectiveTime: String? = null,
    val onsetTime: String? = null,
    val expireTime: String? = null,
    val headline: String? = null,
    val description: String? = null,
    val instruction: String? = null,
)

@Serializable
data class AlertMessageTypeDto(val code: String? = null, val supersedes: List<String> = emptyList())

@Serializable
data class AlertEventTypeDto(val name: String? = null, val code: String? = null)

@Serializable
data class AlertColorDto(val code: String? = null, val red: Int = 0, val green: Int = 0, val blue: Int = 0)

@Serializable
data class MinutelyDto(
    val code: String? = null,
    val updateTime: String? = null,
    val summary: String? = null,
    val minutely: List<MinutelyItemDto> = emptyList(),
)

@Serializable
data class MinutelyItemDto(
    val fxTime: String? = null,
    val precip: String? = null,
    val prob: String? = null,
)
