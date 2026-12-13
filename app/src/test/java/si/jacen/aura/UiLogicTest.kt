package si.jacen.aura

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import si.jacen.aura.util.DayCycle
import si.jacen.aura.util.SkyCondition
import si.jacen.aura.util.WeatherKind
import si.jacen.aura.util.WeatherVisuals
import si.jacen.aura.util.sky
import si.jacen.aura.util.weatherKind
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime

class UiLogicTest {

    @Test
    fun `雷阵雨与沙尘归类正确`() {
        // 旧的 emoji 映射里这几个代码被前面的区间分支截走
        listOf("302", "303", "304").forEach { assertEquals(WeatherKind.THUNDER, weatherKind(it)) }
        listOf("507", "508").forEach { assertEquals(WeatherKind.SAND, weatherKind(it)) }
        assertEquals(WeatherKind.FOG, weatherKind("501"))
        assertEquals(WeatherKind.HAZE, weatherKind("511"))
        assertEquals(WeatherKind.UNKNOWN, weatherKind(""))
    }

    @Test
    fun `天气归类决定天空类型`() {
        assertEquals(SkyCondition.CLEAR, weatherKind("150").sky)
        assertEquals(SkyCondition.RAIN, weatherKind("305").sky)
        assertEquals(SkyCondition.SNOW, weatherKind("401").sky)
        assertEquals(SkyCondition.DUST, weatherKind("502").sky)
    }

    @Test
    fun `昼夜按查询城市的时区判断`() {
        val now = Instant.parse("2026-12-13T12:00:00Z")
        val london = DayCycle.cityTime("2026-12-13T12:00Z", now)
        val beijing = DayCycle.cityTime("2026-12-13T20:00+08:00", now)
        assertEquals(LocalTime.of(12, 0), london)
        assertEquals(LocalTime.of(20, 0), beijing)
        assertFalse(DayCycle.isNight(london, "08:00", "16:00", "100"))
        assertTrue(DayCycle.isNight(beijing, "07:00", "17:00", "100"))
    }

    @Test
    fun `缺少日出日落时按图标代码判断昼夜`() {
        val noon = LocalTime.NOON
        assertNull(DayCycle.sunProgress(noon, null, "17:00"))
        assertTrue(DayCycle.isNight(noon, null, null, "150"))
        assertTrue(DayCycle.isNight(noon, null, null, "350"))
        assertFalse(DayCycle.isNight(noon, null, null, "100"))
        assertFalse(DayCycle.isNight(noon, null, null, "501"))
    }

    @Test
    fun `风向名换算为角度`() {
        assertEquals(0f, WeatherVisuals.windDegree("北风"))
        assertEquals(135f, WeatherVisuals.windDegree("东南风"))
        assertEquals(337.5f, WeatherVisuals.windDegree("西北偏北风"))
        assertNull(WeatherVisuals.windDegree("无持续风向"))
    }

    @Test
    fun `温度区间在整周范围内定位`() {
        assertEquals(0.25f to 0.75f, WeatherVisuals.rangeFraction(5, 15, 0, 20))
        // 整周温度完全相同时铺满
        assertEquals(0f to 1f, WeatherVisuals.rangeFraction(8, 8, 8, 8))
    }

    @Test
    fun `日期标签`() {
        val today = LocalDate.parse("2026-12-13")
        assertEquals("今天", WeatherVisuals.dayLabel("2026-12-13", today))
        assertEquals("明天", WeatherVisuals.dayLabel("2026-12-14", today))
        assertEquals("周二", WeatherVisuals.dayLabel("2026-12-15", today))
    }
}
