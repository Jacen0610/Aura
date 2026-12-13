package si.jacen.aura.ui.theme

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import si.jacen.aura.util.SkyCondition

/** 一种天空：竖向三段渐变 + 其上卡片的底色。所有渐变都保证白字可读。 */
data class SkyStyle(
    val top: Color,
    val mid: Color,
    val bottom: Color,
    val condition: SkyCondition?,
    val night: Boolean,
) {
    /** 白天天空亮，卡片压一层深色；夜空本身深，卡片提亮一点。 */
    val card: Color get() = if (night) Color(0x17FFFFFF) else Color(0x380A1840)

    companion object {
        /** 还没有天气数据时：logo 的深蓝底，与启动页无缝衔接。 */
        val Brand = SkyStyle(Color(0xFF133A7E), Color(0xFF0E2760), Color(0xFF081643), null, night = true)

        fun of(condition: SkyCondition, night: Boolean): SkyStyle {
            val (top, mid, bottom) = if (night) nightColors(condition) else dayColors(condition)
            return SkyStyle(top, mid, bottom, condition, night)
        }

        private fun dayColors(c: SkyCondition) = when (c) {
            SkyCondition.CLEAR -> Triple(Color(0xFF174CA8), Color(0xFF2C70C9), Color(0xFF5B93CF))
            SkyCondition.CLOUDY -> Triple(Color(0xFF28558F), Color(0xFF45739F), Color(0xFF6D8CAC))
            SkyCondition.OVERCAST -> Triple(Color(0xFF3F5068), Color(0xFF596B83), Color(0xFF77879B))
            SkyCondition.RAIN -> Triple(Color(0xFF22354F), Color(0xFF364E6B), Color(0xFF506882))
            SkyCondition.THUNDER -> Triple(Color(0xFF1E2140), Color(0xFF35345C), Color(0xFF4F4A72))
            SkyCondition.SNOW -> Triple(Color(0xFF38597F), Color(0xFF55779C), Color(0xFF7591B0))
            SkyCondition.FOG -> Triple(Color(0xFF455566), Color(0xFF607180), Color(0xFF7C8B96))
            SkyCondition.DUST -> Triple(Color(0xFF53463A), Color(0xFF75634E), Color(0xFF917D60))
        }

        private fun nightColors(c: SkyCondition) = when (c) {
            SkyCondition.CLEAR -> Triple(Color(0xFF060C24), Color(0xFF101D4A), Color(0xFF26316E))
            SkyCondition.CLOUDY -> Triple(Color(0xFF0A112C), Color(0xFF1A2548), Color(0xFF2F3C62))
            SkyCondition.OVERCAST -> Triple(Color(0xFF0F131E), Color(0xFF1D2432), Color(0xFF303949))
            SkyCondition.RAIN -> Triple(Color(0xFF080E1B), Color(0xFF142032), Color(0xFF233349))
            SkyCondition.THUNDER -> Triple(Color(0xFF0A0A18), Color(0xFF18162E), Color(0xFF2B2748))
            SkyCondition.SNOW -> Triple(Color(0xFF111C36), Color(0xFF24335A), Color(0xFF3C4E77))
            SkyCondition.FOG -> Triple(Color(0xFF141A23), Color(0xFF242D39), Color(0xFF39434F))
            SkyCondition.DUST -> Triple(Color(0xFF1A1511), Color(0xFF2D251D), Color(0xFF453A2D))
        }
    }
}

val LocalSky = staticCompositionLocalOf { SkyStyle.Brand }

/** 气温 → 颜色（冷蓝到热红），用于温度曲线与区间条。 */
object TemperatureColors {
    private val stops = listOf(
        -20 to Color(0xFF8C9BFF),
        0 to Color(0xFF76CCFF),
        10 to Color(0xFF6FE3C4),
        18 to Color(0xFFC0E673),
        25 to Color(0xFFFFD45E),
        31 to Color(0xFFFF9F4A),
        38 to Color(0xFFFF6257),
    )

    fun of(celsius: Int): Color {
        if (celsius <= stops.first().first) return stops.first().second
        if (celsius >= stops.last().first) return stops.last().second
        val upper = stops.indexOfFirst { it.first >= celsius }
        val (lo, loColor) = stops[upper - 1]
        val (hi, hiColor) = stops[upper]
        return lerp(loColor, hiColor, (celsius - lo).toFloat() / (hi - lo))
    }

    /** [from]~[to] 区间的渐变色带。 */
    fun range(from: Int, to: Int): List<Color> =
        if (to <= from) listOf(of(from), of(from))
        else (0..4).map { of(from + (to - from) * it / 4) }
}
