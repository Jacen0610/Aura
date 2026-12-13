package si.jacen.aura.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import si.jacen.aura.ui.theme.AuraGold
import si.jacen.aura.ui.theme.RainBlue
import si.jacen.aura.util.WeatherKind
import kotlin.math.cos
import kotlin.math.sin

/*
 * 自绘天气图标（100×100 坐标系）。不用 emoji：各家 ROM 画法不一，且无法与品牌配色统一。
 * 太阳用光环的金色，月亮用淡紫。
 */

private val SunColors = listOf(Color(0xFFFFEA8A), AuraGold, Color(0xFFFFAE4A))
private val MoonColors = listOf(Color(0xFFF1EBFF), Color(0xFFB9A6FF))
private val CloudLight = listOf(Color.White, Color(0xFFCFDCF8))
private val CloudDim = listOf(Color(0xFFC3CDE6), Color(0xFF8E9BC0))
private val SnowColor = Color(0xFFF2F7FF)
private val SandColor = Color(0xFFF0C98C)

@Composable
fun WeatherIcon(kind: WeatherKind, modifier: Modifier = Modifier, description: String? = null) {
    Canvas(
        modifier.semantics { if (description != null) contentDescription = description },
    ) {
        val u = size.minDimension / 100f
        val origin = Offset((size.width - 100 * u) / 2, (size.height - 100 * u) / 2)
        Painter(this, u, origin).paint(kind)
    }
}

private class Painter(val scope: DrawScope, val u: Float, val origin: Offset) {

    private fun p(x: Float, y: Float) = Offset(origin.x + x * u, origin.y + y * u)

    fun paint(kind: WeatherKind) {
        when (kind) {
            WeatherKind.SUNNY -> sun(50f, 50f, 21f)
            WeatherKind.HOT -> sun(50f, 50f, 23f)
            WeatherKind.CLEAR_NIGHT -> {
                moon(48f, 50f, 30f)
                star(78f, 26f, 6f)
                star(84f, 58f, 4f)
            }
            WeatherKind.PARTLY_DAY -> {
                sun(64f, 36f, 16f)
                cloud(45f, 62f, 1f, CloudLight)
            }
            WeatherKind.PARTLY_NIGHT -> {
                moon(66f, 34f, 20f)
                cloud(45f, 62f, 1f, CloudLight)
            }
            WeatherKind.OVERCAST, WeatherKind.UNKNOWN -> {
                cloud(62f, 40f, 0.72f, CloudDim)
                cloud(45f, 58f, 1f, CloudLight)
            }
            WeatherKind.SHOWER_DAY -> {
                sun(66f, 28f, 14f)
                cloud(45f, 48f, 0.95f, CloudLight)
                drops(listOf(36f, 58f), 76f, 12f)
            }
            WeatherKind.SHOWER_NIGHT -> {
                moon(68f, 26f, 17f)
                cloud(45f, 48f, 0.95f, CloudLight)
                drops(listOf(36f, 58f), 76f, 12f)
            }
            WeatherKind.LIGHT_RAIN -> {
                cloud(50f, 44f, 1.05f, CloudLight)
                drops(listOf(40f, 62f), 74f, 11f)
            }
            WeatherKind.RAIN -> {
                cloud(50f, 42f, 1.05f, CloudLight)
                drops(listOf(32f, 51f, 70f), 72f, 15f)
            }
            WeatherKind.HEAVY_RAIN -> {
                cloud(50f, 40f, 1.08f, CloudDim)
                drops(listOf(28f, 43f, 58f, 73f), 70f, 21f)
            }
            WeatherKind.THUNDER -> {
                cloud(50f, 40f, 1.08f, CloudDim)
                bolt()
                drops(listOf(30f, 74f), 71f, 13f)
            }
            WeatherKind.SLEET -> {
                cloud(50f, 42f, 1.05f, CloudLight)
                drops(listOf(36f, 68f), 73f, 13f)
                flake(52f, 82f, 7f)
            }
            WeatherKind.SNOW -> {
                cloud(50f, 42f, 1.05f, CloudLight)
                flake(31f, 76f, 7f)
                flake(52f, 87f, 7f)
                flake(72f, 75f, 7f)
            }
            WeatherKind.COLD -> flake(50f, 50f, 32f)
            WeatherKind.FOG -> {
                cloud(50f, 36f, 0.9f, CloudLight)
                line(20f, 72f, 62f, Color.White)
                line(34f, 83f, 82f, Color.White.copy(alpha = 0.75f))
                line(24f, 94f, 66f, Color.White.copy(alpha = 0.5f))
            }
            WeatherKind.HAZE -> {
                sun(50f, 38f, 17f)
                line(16f, 66f, 84f, SandColor)
                line(26f, 78f, 74f, SandColor.copy(alpha = 0.75f))
                line(36f, 90f, 64f, SandColor.copy(alpha = 0.5f))
            }
            WeatherKind.SAND -> {
                wave(28f, SandColor)
                wave(50f, SandColor.copy(alpha = 0.8f))
                wave(72f, SandColor.copy(alpha = 0.6f))
                listOf(24f to 88f, 52f to 92f, 78f to 86f).forEach { (x, y) ->
                    scope.drawCircle(SandColor, 3f * u, p(x, y))
                }
            }
        }
    }

    private fun sun(cx: Float, cy: Float, r: Float) {
        val c = p(cx, cy)
        for (i in 0 until 8) {
            val a = (i * 45f) * Math.PI.toFloat() / 180f
            val from = c + Offset(cos(a), sin(a)) * (r * 1.38f * u)
            val to = c + Offset(cos(a), sin(a)) * (r * 1.78f * u)
            scope.drawLine(AuraGold, from, to, strokeWidth = r * 0.22f * u, cap = StrokeCap.Round)
        }
        scope.drawCircle(
            Brush.linearGradient(SunColors, start = c - Offset(r, r) * u, end = c + Offset(r, r) * u),
            r * u,
            c,
        )
    }

    private fun moon(cx: Float, cy: Float, r: Float) {
        val c = p(cx, cy)
        val full = Path().apply { addOval(Rect(c, r * u)) }
        val bite = Path().apply { addOval(Rect(c + Offset(r * 0.55f, -r * 0.38f) * u, r * 0.86f * u)) }
        val crescent = Path().apply { op(full, bite, PathOperation.Difference) }
        scope.drawPath(
            crescent,
            Brush.linearGradient(MoonColors, start = c - Offset(r, r) * u, end = c + Offset(r, r) * u),
        )
    }

    private fun star(cx: Float, cy: Float, r: Float) {
        val path = Path().apply {
            val c = p(cx, cy)
            moveTo(c.x, c.y - r * u)
            quadraticTo(c.x, c.y, c.x + r * u, c.y)
            quadraticTo(c.x, c.y, c.x, c.y + r * u)
            quadraticTo(c.x, c.y, c.x - r * u, c.y)
            quadraticTo(c.x, c.y, c.x, c.y - r * u)
        }
        scope.drawPath(path, Color(0xFFEDE7FF))
    }

    /** 以 (cx, cy) 为中心、基准宽 66 的云。 */
    private fun cloud(cx: Float, cy: Float, s: Float, colors: List<Color>) {
        fun circle(dx: Float, dy: Float, r: Float) = Path().apply {
            addOval(Rect(p(cx + dx * s, cy + dy * s), r * s * u))
        }
        var shape = Path().apply {
            addRoundRect(
                RoundRect(
                    Rect(p(cx - 33 * s, cy - 2 * s), Size(66 * s * u, 24 * s * u)),
                    CornerRadius(12 * s * u),
                ),
            )
        }
        listOf(circle(-14f, 0f, 15f), circle(6f, -8f, 21f), circle(22f, 4f, 12f)).forEach { puff ->
            shape = Path().apply { op(shape, puff, PathOperation.Union) }
        }
        scope.drawPath(
            shape,
            Brush.verticalGradient(colors, startY = p(cx, cy - 29 * s).y, endY = p(cx, cy + 22 * s).y),
        )
    }

    private fun drops(xs: List<Float>, top: Float, length: Float) {
        xs.forEach { x ->
            scope.drawLine(
                RainBlue, p(x + length * 0.22f, top), p(x - length * 0.22f, top + length),
                strokeWidth = 5.5f * u, cap = StrokeCap.Round,
            )
        }
    }

    private fun flake(cx: Float, cy: Float, r: Float) {
        for (i in 0 until 3) {
            val a = (i * 60f + 30f) * Math.PI.toFloat() / 180f
            val d = Offset(cos(a), sin(a)) * (r * u)
            val c = p(cx, cy)
            scope.drawLine(SnowColor, c - d, c + d, strokeWidth = (r * 0.32f).coerceAtMost(5f) * u, cap = StrokeCap.Round)
        }
    }

    private fun bolt() {
        val path = Path().apply {
            val points = listOf(54f to 54f, 40f to 77f, 50f to 77f, 45f to 96f, 66f to 68f, 55f to 68f, 63f to 54f)
            points.forEachIndexed { i, (x, y) ->
                val at = p(x, y)
                if (i == 0) moveTo(at.x, at.y) else lineTo(at.x, at.y)
            }
            close()
        }
        scope.drawPath(path, Brush.verticalGradient(SunColors, startY = p(0f, 54f).y, endY = p(0f, 96f).y))
    }

    private fun line(from: Float, y: Float, to: Float, color: Color) {
        scope.drawLine(color, p(from, y), p(to, y), strokeWidth = 6f * u, cap = StrokeCap.Round)
    }

    private fun wave(y: Float, color: Color) {
        val path = Path().apply {
            val start = p(12f, y)
            moveTo(start.x, start.y)
            cubicTo(p(32f, y - 14).x, p(32f, y - 14).y, p(48f, y + 12).x, p(48f, y + 12).y, p(68f, y).x, p(68f, y).y)
            quadraticTo(p(80f, y - 7).x, p(80f, y - 7).y, p(88f, y - 1).x, p(88f, y - 1).y)
        }
        scope.drawPath(path, color, style = Stroke(6f * u, cap = StrokeCap.Round))
    }
}
