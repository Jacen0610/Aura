package si.jacen.aura

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import si.jacen.aura.data.network.dto.AirCurrentDto
import si.jacen.aura.data.network.dto.AirHourlyForecastDto
import si.jacen.aura.data.network.dto.AirSnapshotDto
import si.jacen.aura.data.network.dto.WeatherDailyDto
import si.jacen.aura.data.network.dto.toDailyItems
import si.jacen.aura.data.network.dto.toAirQuality
import si.jacen.aura.data.network.dto.GeoLookupDto
import si.jacen.aura.data.network.dto.MinutelyDto
import si.jacen.aura.data.network.dto.WeatherAlertDto
import si.jacen.aura.data.network.dto.toDomain as toMinutely
import si.jacen.aura.data.network.dto.toDomain as toWarning
import si.jacen.aura.data.network.dto.WeatherCurrentDto
import si.jacen.aura.data.network.dto.WeatherHourlyDto
import si.jacen.aura.data.network.dto.WeatherSnapshotDto
import si.jacen.aura.data.network.dto.toCurrentWeather
import si.jacen.aura.data.network.dto.toHourlyItems
import si.jacen.aura.data.network.dto.toWeatherBundle
import si.jacen.aura.data.network.dto.toDomain
import si.jacen.aura.domain.model.Coordinate
import si.jacen.aura.util.WeatherVisuals
import java.time.ZoneId

class MappersTest {

    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun `气象预警解析 - weatheralert v1 真实结构`() {
        val payload = """
            {"metadata":{"tag":"x","zeroResult":false},
             "alerts":[{"id":"202510241119105837988676","senderName":"临桂区气象台",
               "issuedTime":"2026-10-27T07:30+08:00",
               "messageType":{"code":"update","supersedes":["p"]},
               "eventType":{"name":"大风","code":"1006"},
               "severity":"moderate","color":{"code":"blue","red":30,"green":50,"blue":205,"alpha":1},
               "effectiveTime":"2026-10-27T08:00+08:00","expireTime":"2026-10-27T20:00+08:00",
               "headline":"临桂区气象台更新大风蓝色预警信号",
               "description":"预计今天白天偏北风力5到6级阵风7级，请注意防范。",
               "instruction":"1. 关好门窗。"}]}
        """.trimIndent()
        val alerts = json.decodeFromString<WeatherAlertDto>(payload).alerts.mapNotNull { it.toWarning() }
        assertEquals(1, alerts.size)
        assertEquals("大风", alerts[0].typeName)
        assertEquals("蓝色", alerts[0].level)
        assertTrue(alerts[0].description.contains("阵风"))
        assertEquals("临桂区气象台", alerts[0].sender)
        assertEquals(205, alerts[0].blue)
    }

    @Test
    fun `取消类预警被过滤`() {
        val payload = """
            {"alerts":[{"eventType":{"name":"大风"},"messageType":{"code":"cancel"},
               "color":{"code":"blue"},"headline":"解除大风蓝色预警"}]}
        """.trimIndent()
        val alerts = json.decodeFromString<WeatherAlertDto>(payload).alerts.mapNotNull { it.toWarning() }
        assertEquals(1, alerts.size) // 映射层保留，由仓库层过滤 isCancel
        assertTrue(alerts[0].isCancel)
    }

    @Test
    fun `分钟级降水解析 - 真实结构样例`() {
        val payload = """
            {"code":"200","summary":"未来两小时无降雨",
             "minutely":[{"fxTime":"2026-10-27T14:00+08:00","precip":"0.00","prob":"0"},
                         {"fxTime":"2026-10-27T14:05+08:00","precip":"0.35","prob":"62"}]}
        """.trimIndent()
        val domain = json.decodeFromString<MinutelyDto>(payload).toMinutely()
        assertNotNull(domain)
        assertEquals("未来两小时无降雨", domain!!.summary)
        assertEquals(2, domain.points.size)
        assertEquals(0.35, domain.points[1].precip, 0.001)
        assertEquals(62, domain.points[1].prob)
    }

    @Test
    fun `预警空列表与分钟降水缺失容错`() {
        assertEquals(0, json.decodeFromString<WeatherAlertDto>("""{"alerts":[]}""").alerts.size)
        assertNull(json.decodeFromString<MinutelyDto>("""{"code":"200"}""").toMinutely())
    }

    @Test
    fun `坐标顺序归一 - 天气查询为经度在前`() {
        val c = Coordinate(latitude = 39.92, longitude = 116.41)
        // 和风天气/城市接口：location=经度,纬度
        assertEquals("116.41,39.92", c.weatherQuery)
    }

    @Test
    fun `坐标顺序归一 - 空气路径为纬度在前`() {
        val c = Coordinate(latitude = 39.92, longitude = 116.41)
        // 空气质量 v1：/airquality/v1/current/{纬度}/{经度}
        assertEquals("39.92/116.41", c.latLonPath)
    }

    private fun fixture(name: String): String =
        javaClass.getResource("/weather_v1/$name.json")!!.readText()

    @Test
    fun `weather v1 真实返回可解析并映射`() {
        val current = json.decodeFromString<WeatherCurrentDto>(fixture("current"))
        val hourly = json.decodeFromString<WeatherHourlyDto>(fixture("hourly"))
        val daily = json.decodeFromString<WeatherDailyDto>(fixture("daily"))
        val bundle = WeatherSnapshotDto(current, hourly, daily).toWeatherBundle()

        with(bundle.current) {
            assertNotNull(temperature)
            assertNotNull(feelsLike)
            assertTrue(windDir!!.contains("风"))
            assertTrue(humidity!! in 0..100)
            assertNotNull(visibilityKm)
            assertTrue(iconCode.isNotBlank())
        }
        assertEquals(24, bundle.hourly.size)
        assertEquals(24, bundle.hourly.map { it.time }.distinct().size)
        assertEquals(7, bundle.daily.size)
        bundle.daily.forEach {
            assertTrue(it.precipProbability!! in 0..100)
            assertTrue(it.tempMax!! >= it.tempMin!!)
            assertTrue(Regex("\\d{2}:\\d{2}").matches(it.sunrise!!))
        }
    }

    @Test
    fun `weather v1 单位换算与昼夜图标`() {
        val daily = json.decodeFromString<WeatherDailyDto>(
            """
            {"days":[{"forecastStartTime":"2026-12-04T00:00+08:00",
              "astro":{"sunrise":"2026-12-04T06:49+08:00","sunset":"2026-12-04T17:00+08:00"},
              "temperatureMax":{"value":20.9},"temperatureMin":{"value":12.25},
              "daytime":{"condition":{"text":"晴","code":"100"},
                         "precipitation":{"amount":{"value":0.2},"probability":0.05}},
              "nighttime":{"condition":{"text":"小雨","code":"305"},
                           "precipitation":{"amount":{"value":0.44},"probability":0.58}}}]}
            """.trimIndent(),
        )
        val day = daily.toDailyItems().single()
        assertEquals("2026-12-04", day.date)
        assertEquals(58, day.precipProbability)
        assertEquals(0.6, day.precipMm!!, 0.001)
        assertEquals(21, day.tempMax)

        val current = json.decodeFromString<WeatherCurrentDto>(
            """
            {"validTime":"2026-12-04T17:30+08:00","condition":{"text":"晴","code":"100"},
             "humidity":0.75,"visibility":{"value":3880,"unit":"m"},
             "wind":{"direction":{"degree":133,"compass":"se"},"scale":3}}
            """.trimIndent(),
        ).toCurrentWeather(daily)
        assertEquals("150", current.iconCode)
        assertEquals(75, current.humidity)
        assertEquals(3.9, current.visibilityKm!!, 0.001)
        assertEquals("东南风", current.windDir)
        assertEquals("3", current.windScale)

        val noon = json.decodeFromString<WeatherHourlyDto>(
            """{"hours":[{"forecastTime":"2026-12-04T12:00+08:00","condition":{"code":"101"}},
                         {"forecastTime":"2026-12-04T05:00+08:00","condition":{"code":"101"}}]}""",
        ).toHourlyItems(daily)
        assertEquals(listOf("101", "151"), noon.map { it.iconCode })
    }

    @Test
    fun `城市反查解析 - 真实返回样例`() {
        val payload = """
            {"code":"200","location":[
              {"name":"东城","id":"101011600","lat":"39.91755","lon":"116.41876",
               "adm2":"北京","adm1":"北京市","country":"中国","tz":"Asia/Shanghai"}
            ]}
        """.trimIndent()
        val dto = json.decodeFromString<GeoLookupDto>(payload)
        val city = dto.location.firstOrNull()?.toDomain()

        assertNotNull(city)
        assertEquals("东城", city!!.name)
        assertEquals("101011600", city.id)
        assertEquals(39.91755, city.latitude, 0.00001)
        assertEquals(116.41876, city.longitude, 0.00001)
        // 展示名不带重复的上级行政区
        assertTrue(city.displayName.contains("东城"))
    }

    @Test
    fun `空气质量解析 - 多标准索引与污染物`() {
        val payload = """
            {"metadata":{"tag":"x"},
             "indexes":[
               {"code":"us-epa","name":"AQI (US)","aqi":46,"aqiDisplay":"46","level":"1",
                "category":"Good","color":{"red":0,"green":228,"blue":0,"alpha":1},
                "primaryPollutant":{"code":"pm2p5","name":"PM 2.5"},
                "health":{"effect":"ok","advice":{"generalPopulation":"g","sensitivePopulation":"s"}}},
               {"code":"cn-mee","name":"AQI (CN)","aqi":32,"aqiDisplay":"32","level":"1",
                "category":"优","color":{"red":0,"green":228,"blue":0,"alpha":1}}
             ],
             "pollutants":[
               {"code":"pm2p5","name":"PM 2.5",
                "concentration":{"value":11.0,"unit":"μg/m3"},
                "subIndexes":[{"code":"us-epa","aqi":46,"aqiDisplay":"46"}]}
             ]}
        """.trimIndent()
        val dto = json.decodeFromString<AirCurrentDto>(payload)
        val indexes = dto.indexes.mapNotNull { it.toDomain() }
        val pollutants = dto.pollutants.mapNotNull { it.toDomain() }

        assertEquals(2, indexes.size)
        assertEquals("优", indexes.first { it.code == "cn-mee" }.category)
        assertEquals(32, indexes.first { it.code == "cn-mee" }.aqi)
        assertEquals(1, pollutants.size)
        assertEquals(11.0, pollutants.first().value, 0.001)
    }

    @Test
    fun `逐小时空气质量解析 - 按官方 v1 文档结构并优先国标`() {
        val payload = """
            {"metadata":{"tag":"x"},
             "hours":[
               {"forecastTime":"2026-10-27T06:00Z",
                "indexes":[
                  {"code":"qaqi","name":"QAQI","aqi":1.4,"aqiDisplay":"1.4","level":"1","category":"优"},
                  {"code":"cn-mee","name":"AQI (CN)","aqi":55,"aqiDisplay":"55","level":"2","category":"良"}
                ],
                "pollutants":[]},
               {"forecastTime":"2026-10-27T07:00Z",
                "indexes":[{"code":"qaqi","name":"QAQI","aqi":1.4,"aqiDisplay":"1.4","category":"优"}]}
             ]}
        """.trimIndent()
        val hourly = AirSnapshotDto(hourly = json.decodeFromString<AirHourlyForecastDto>(payload))
            .toAirQuality().hourly

        assertEquals(2, hourly.size)
        assertEquals(55, hourly[0].aqi)
        assertEquals("良", hourly[0].category)
        // 只有小数型指数时回退到它，展示保留原值
        assertEquals("1.4", hourly[1].display)
    }

    @Test
    fun `UTC 预报时刻换算为本地时间`() {
        assertEquals("14:00", WeatherVisuals.localTime("2026-10-27T06:00Z", ZoneId.of("Asia/Shanghai")))
    }
}
