package si.jacen.aura.util

/** 天气现象归类：决定图标画法。 */
enum class WeatherKind {
    SUNNY, CLEAR_NIGHT, PARTLY_DAY, PARTLY_NIGHT, OVERCAST,
    SHOWER_DAY, SHOWER_NIGHT, THUNDER, LIGHT_RAIN, RAIN, HEAVY_RAIN,
    SLEET, SNOW, FOG, HAZE, SAND, HOT, COLD, UNKNOWN,
}

/** 天空类型：决定背景。 */
enum class SkyCondition { CLEAR, CLOUDY, OVERCAST, RAIN, THUNDER, SNOW, FOG, DUST }

/** 和风天气现象代码（与图标代码同一套编号）→ 归类。 */
fun weatherKind(iconCode: String): WeatherKind = when (iconCode.toIntOrNull()) {
    100 -> WeatherKind.SUNNY
    150 -> WeatherKind.CLEAR_NIGHT
    101, 102, 103 -> WeatherKind.PARTLY_DAY
    151, 152, 153 -> WeatherKind.PARTLY_NIGHT
    104 -> WeatherKind.OVERCAST
    300, 301 -> WeatherKind.SHOWER_DAY
    350, 351 -> WeatherKind.SHOWER_NIGHT
    302, 303, 304 -> WeatherKind.THUNDER
    305, 309 -> WeatherKind.LIGHT_RAIN
    306, 313, 314, 315, 399 -> WeatherKind.RAIN
    307, 308, 310, 311, 312, 316, 317, 318 -> WeatherKind.HEAVY_RAIN
    404, 405, 406, 456 -> WeatherKind.SLEET
    in 400..499 -> WeatherKind.SNOW
    500, 501, 509, 510, 514, 515 -> WeatherKind.FOG
    502, 511, 512, 513 -> WeatherKind.HAZE
    503, 504, 507, 508 -> WeatherKind.SAND
    900 -> WeatherKind.HOT
    901 -> WeatherKind.COLD
    else -> WeatherKind.UNKNOWN
}

val WeatherKind.sky: SkyCondition
    get() = when (this) {
        WeatherKind.SUNNY, WeatherKind.CLEAR_NIGHT, WeatherKind.HOT -> SkyCondition.CLEAR
        WeatherKind.PARTLY_DAY, WeatherKind.PARTLY_NIGHT, WeatherKind.UNKNOWN -> SkyCondition.CLOUDY
        WeatherKind.OVERCAST -> SkyCondition.OVERCAST
        WeatherKind.SHOWER_DAY, WeatherKind.SHOWER_NIGHT, WeatherKind.LIGHT_RAIN,
        WeatherKind.RAIN, WeatherKind.HEAVY_RAIN,
        -> SkyCondition.RAIN
        WeatherKind.THUNDER -> SkyCondition.THUNDER
        WeatherKind.SLEET, WeatherKind.SNOW, WeatherKind.COLD -> SkyCondition.SNOW
        WeatherKind.FOG -> SkyCondition.FOG
        WeatherKind.HAZE, WeatherKind.SAND -> SkyCondition.DUST
    }
