package si.jacen.aura.data.network.dto

import si.jacen.aura.domain.model.AirHourlyItem
import si.jacen.aura.domain.model.AirIndex
import si.jacen.aura.domain.model.AirPollutant
import si.jacen.aura.domain.model.AirQuality
import si.jacen.aura.domain.model.CurrentWeather
import si.jacen.aura.domain.model.DailyItem
import si.jacen.aura.domain.model.GeoCity
import si.jacen.aura.domain.model.HourlyItem
import si.jacen.aura.domain.model.MinutelyPoint
import si.jacen.aura.domain.model.MinutelyPrecip
import si.jacen.aura.domain.model.WeatherBundle
import si.jacen.aura.domain.model.WeatherWarning
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

private fun String?.toIntOr() = this?.trim()?.toIntOrNull()

private fun QuantityDto?.rounded(): Int? = this?.value?.roundToInt()

/** 0~1 的比例 → 百分数 */
private fun Double?.toPercent(): Int? = this?.let { (it * 100).roundToInt() }

private fun Double.oneDecimal(): Double = (this * 10).roundToInt() / 10.0

private val WIND_DIRECTION_CN = mapOf(
    "n" to "北风", "nne" to "东北偏北风", "ne" to "东北风", "ene" to "东北偏东风",
    "e" to "东风", "ese" to "东南偏东风", "se" to "东南风", "sse" to "东南偏南风",
    "s" to "南风", "ssw" to "西南偏南风", "sw" to "西南风", "wsw" to "西南偏西风",
    "w" to "西风", "wnw" to "西北偏西风", "nw" to "西北风", "nnw" to "西北偏北风",
    "none" to "无持续风向", "vrb" to "风向不定",
)

private fun parseTime(raw: String?): OffsetDateTime? =
    raw?.let { runCatching { OffsetDateTime.parse(it) }.getOrNull() }

/** 日出日落 → 当地 "HH:mm" */
private fun clockTime(raw: String?): String? =
    parseTime(raw)?.format(DateTimeFormatter.ofPattern("HH:mm"))

/** weather v1 不区分昼夜代码：夜间的晴/云类（100~103）换成 150~153 图标。 */
private fun WeatherDailyDto.iconAt(code: String?, time: String?): String {
    val day = code ?: return ""
    val number = day.toIntOrNull()?.takeIf { it in 100..103 } ?: return day
    val moment = parseTime(time) ?: return day
    val astro = days.firstOrNull {
        parseTime(it.forecastStartTime)?.toLocalDate() == moment.toLocalDate()
    }?.astro ?: return day
    val sunrise = parseTime(astro.sunrise) ?: return day
    val sunset = parseTime(astro.sunset) ?: return day
    val isNight = moment.isBefore(sunrise) || !moment.isBefore(sunset)
    return if (isNight) (number + 50).toString() else day
}

fun GeoLocationDto.toDomain(): GeoCity? {
    val cityName = name ?: return null
    val cityId = id ?: return null
    val lat = lat?.toDoubleOrNull() ?: return null
    val lon = lon?.toDoubleOrNull() ?: return null
    return GeoCity(
        id = cityId,
        name = cityName,
        adm1 = adm1,
        adm2 = adm2,
        country = country,
        latitude = lat,
        longitude = lon,
    )
}

fun WeatherCurrentDto.toCurrentWeather(daily: WeatherDailyDto = WeatherDailyDto()): CurrentWeather =
    CurrentWeather(
        observedAt = validTime,
        temperature = temperature.rounded(),
        feelsLike = feelsLike.rounded(),
        text = condition?.text ?: "未知",
        iconCode = daily.iconAt(condition?.code, validTime),
        windDir = wind?.direction?.compass?.let { WIND_DIRECTION_CN[it.lowercase()] },
        windScale = wind?.scale?.roundToInt()?.toString(),
        humidity = humidity.toPercent(),
        precip = precipitation?.amount?.value?.oneDecimal(),
        pressure = pressure.rounded(),
        visibilityKm = visibility?.value?.let { (it / 1000).oneDecimal() },
        cloud = cloudCover.toPercent(),
    )

fun WeatherHourlyDto.toHourlyItems(daily: WeatherDailyDto = WeatherDailyDto()): List<HourlyItem> =
    hours.mapNotNull {
        val time = it.forecastTime ?: return@mapNotNull null
        HourlyItem(
            time = time,
            temperature = it.temperature.rounded(),
            text = it.condition?.text ?: "",
            iconCode = daily.iconAt(it.condition?.code, time),
            precipProbability = it.precipitation?.probability.toPercent(),
        )
    }

fun WeatherDailyDto.toDailyItems(): List<DailyItem> = days.mapNotNull {
    val date = parseTime(it.forecastStartTime)?.toLocalDate()?.toString() ?: return@mapNotNull null
    val halves = listOfNotNull(it.daytime?.precipitation, it.nighttime?.precipitation)
    val amounts = halves.mapNotNull { p -> p.amount?.value }
    DailyItem(
        date = date,
        textDay = it.daytime?.condition?.text ?: "",
        textNight = it.nighttime?.condition?.text,
        iconDay = it.daytime?.condition?.code ?: "",
        tempMax = it.temperatureMax.rounded(),
        tempMin = it.temperatureMin.rounded(),
        // 全天概率取白天、夜间的较大值；雨量为两段之和
        precipProbability = halves.mapNotNull { p -> p.probability }.maxOrNull().toPercent(),
        precipMm = if (amounts.isEmpty()) null else amounts.sum().oneDecimal(),
        uvIndex = it.uvIndexMax?.roundToInt(),
        sunrise = clockTime(it.astro?.sunrise),
        sunset = clockTime(it.astro?.sunset),
    )
}

fun WeatherSnapshotDto.toWeatherBundle(): WeatherBundle = WeatherBundle(
    updatedAt = current.validTime,
    current = current.toCurrentWeather(daily),
    hourly = hourly.toHourlyItems(daily),
    daily = daily.toDailyItems(),
)

fun AirIndexDto.toDomain(): AirIndex? {
    val aqiValue = aqi?.roundToInt() ?: return null
    return AirIndex(
        code = code ?: "",
        name = name ?: "",
        aqi = aqiValue,
        display = aqiDisplay ?: aqiValue.toString(),
        level = level,
        category = category ?: "未知",
        primaryPollutantName = primaryPollutant?.name,
        red = color?.red ?: 0,
        green = color?.green ?: 0,
        blue = color?.blue ?: 0,
        effect = health?.effect,
        generalAdvice = health?.advice?.generalPopulation,
        sensitiveAdvice = health?.advice?.sensitivePopulation,
    )
}

fun AirPollutantDto.toDomain(): AirPollutant? {
    val v = concentration?.value ?: return null
    return AirPollutant(
        code = code ?: "",
        name = name ?: code ?: "",
        value = v,
        unit = concentration?.unit ?: "",
    )
}

fun AirHourlyEntryDto.toDomain(): AirHourlyItem? {
    val time = forecastTime ?: return null
    // 与实时卡一致：优先中国国标，否则第一个
    val index = indexes.firstOrNull { it.code == "cn-mee" } ?: indexes.firstOrNull() ?: return null
    val aqiValue = index.aqi?.roundToInt() ?: return null
    return AirHourlyItem(
        time = time,
        aqi = aqiValue,
        category = index.category ?: "",
        display = index.aqiDisplay ?: aqiValue.toString(),
    )
}

fun AirSnapshotDto.toAirQuality(): AirQuality = AirQuality(
    indexes = current.indexes.mapNotNull { it.toDomain() },
    pollutants = current.pollutants.mapNotNull { it.toDomain() },
    hourly = hourly.hours.mapNotNull { it.toDomain() },
)

private val ALERT_LEVEL_CN = mapOf(
    "blue" to "蓝色", "yellow" to "黄色", "amber" to "橙色", "orange" to "橙色",
    "red" to "红色", "purple" to "紫色", "black" to "黑色", "white" to "白色",
    "gray" to "灰色", "green" to "绿色",
)

fun AlertDto.toDomain(): WeatherWarning? {
    val name = eventType?.name ?: return null
    val isCancel = messageType?.code == "cancel"
    return WeatherWarning(
        typeName = name,
        level = color?.code?.let { ALERT_LEVEL_CN[it] } ?: severity ?: "",
        headline = headline ?: "$name 预警",
        description = description ?: "",
        instruction = instruction,
        effectiveTime = effectiveTime,
        expireTime = expireTime,
        issuedTime = issuedTime,
        sender = senderName,
        isCancel = isCancel,
        red = color?.red ?: 0,
        green = color?.green ?: 0,
        blue = color?.blue ?: 0,
    )
}

fun MinutelyDto.toDomain(): MinutelyPrecip? {
    val s = summary ?: return null
    return MinutelyPrecip(
        summary = s,
        updatedAt = updateTime,
        points = minutely.mapNotNull { m ->
            val time = m.fxTime ?: return@mapNotNull null
            MinutelyPoint(
                fxTime = time,
                precip = m.precip?.toDoubleOrNull() ?: 0.0,
                prob = m.prob?.toIntOrNull(),
            )
        },
    )
}
