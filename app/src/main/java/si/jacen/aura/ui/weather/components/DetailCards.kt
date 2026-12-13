package si.jacen.aura.ui.weather.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.Umbrella
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import si.jacen.aura.domain.model.CurrentWeather
import si.jacen.aura.domain.model.DailyItem
import si.jacen.aura.domain.model.TempUnit
import si.jacen.aura.ui.components.CardTitle
import si.jacen.aura.ui.components.GlassCard
import si.jacen.aura.ui.theme.AuraGold
import si.jacen.aura.ui.theme.RainBlue
import si.jacen.aura.ui.theme.TextSecondary
import si.jacen.aura.ui.theme.TextTertiary
import si.jacen.aura.util.DayCycle
import si.jacen.aura.util.WeatherVisuals
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** 两列指标卡：实况与当日的细节数据。没有数据的项不占位。 */
@Composable
fun DetailGrid(current: CurrentWeather, today: DailyItem?, unit: TempUnit, modifier: Modifier = Modifier) {
    val cards = buildList<@Composable (Modifier) -> Unit> {
        today?.uvIndex?.let { uv -> add { UvCard(uv, it) } }
        if (today?.sunrise != null && today.sunset != null) {
            add { SunCard(today.sunrise, today.sunset, current.observedAt, it) }
        }
        current.windDir?.let { dir -> add { WindCard(dir, current.windScale, it) } }
        current.humidity?.let { value ->
            add {
                ValueCard(Icons.Rounded.WaterDrop, "湿度", "$value%", WeatherVisuals.humidityLabel(value), it) {
                    Meter(value / 100f, RainBlue)
                }
            }
        }
        current.feelsLike?.let { value ->
            add {
                ValueCard(
                    Icons.Rounded.Thermostat, "体感温度", WeatherVisuals.temp(value, unit),
                    WeatherVisuals.feelsLikeLabel(value, current.temperature), it,
                )
            }
        }
        current.visibilityKm?.let { value ->
            add { ValueCard(Icons.Rounded.Visibility, "能见度", "$value", WeatherVisuals.visibilityLabel(value), it, unit = "km") }
        }
        current.pressure?.let { value ->
            add { ValueCard(Icons.Rounded.Compress, "气压", "$value", "百帕 · ${WeatherVisuals.pressureLabel(value)}", it) }
        }
        current.precip?.let { value ->
            add { ValueCard(Icons.Rounded.Umbrella, "降水量", "$value", "当前时段", it, unit = "mm") }
        }
    }
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        cards.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                row.forEach { card -> card(Modifier.weight(1f).height(156.dp)) }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun DetailCard(icon: ImageVector, title: String, modifier: Modifier, content: @Composable ColumnScope.() -> Unit) {
    GlassCard(modifier, contentPadding = PaddingValues(14.dp)) {
        CardTitle(icon, title)
        content()
    }
}

@Composable
private fun ValueCard(
    icon: ImageVector,
    title: String,
    value: String,
    note: String,
    modifier: Modifier,
    unit: String? = null,
    extra: @Composable () -> Unit = {},
) = DetailCard(icon, title, modifier) {
    Spacer(Modifier.height(10.dp))
    Text(
        buildAnnotatedString {
            append(value)
            if (unit != null) withStyle(SpanStyle(fontSize = 18.sp)) { append(" $unit") }
        },
        style = MaterialTheme.typography.displaySmall,
        maxLines = 1,
    )
    Spacer(Modifier.weight(1f))
    extra()
    Text(note, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
}

@Composable
private fun Meter(fraction: Float, color: Color) {
    Canvas(Modifier.fillMaxWidth().height(12.dp)) {
        val h = 5.dp.toPx()
        drawRoundRect(Color(0x26FFFFFF), size = Size(size.width, h), cornerRadius = CornerRadius(h / 2))
        drawRoundRect(color, size = Size(size.width * fraction.coerceIn(0f, 1f), h), cornerRadius = CornerRadius(h / 2))
    }
}

@Composable
private fun UvCard(index: Int, modifier: Modifier) = DetailCard(Icons.Rounded.WbSunny, "紫外线", modifier) {
    Spacer(Modifier.height(10.dp))
    Text("$index", style = MaterialTheme.typography.displaySmall)
    Text(WeatherVisuals.uvLabel(index), style = MaterialTheme.typography.titleSmall)
    Spacer(Modifier.weight(1f))
    Canvas(Modifier.fillMaxWidth().height(12.dp)) {
        val h = 5.dp.toPx()
        val y = (size.height - h) / 2
        drawRoundRect(
            Brush.horizontalGradient(
                listOf(Color(0xFF8CE68C), Color(0xFFFFE066), Color(0xFFFF9F4A), Color(0xFFFF5F5F), Color(0xFFC58CFF)),
            ),
            topLeft = Offset(0f, y),
            size = Size(size.width, h),
            cornerRadius = CornerRadius(h / 2),
        )
        val x = (index / 11f).coerceIn(0f, 1f) * (size.width - 2 * h) + h
        drawCircle(Color(0x66000000), h * 1.1f, Offset(x, size.height / 2))
        drawCircle(Color.White, h * 0.8f, Offset(x, size.height / 2))
    }
}

@Composable
private fun SunCard(sunrise: String, sunset: String, observedAt: String?, modifier: Modifier) =
    DetailCard(Icons.Rounded.WbTwilight, "日出日落", modifier) {
        val progress = DayCycle.sunProgress(DayCycle.cityTime(observedAt), sunrise, sunset)
        Canvas(Modifier.fillMaxWidth().weight(1f)) {
            val horizon = size.height * 0.82f
            val radiusX = size.width * 0.44f
            val radiusY = horizon * 0.76f
            fun at(t: Float) = Offset(
                center.x - radiusX * cos(t * PI.toFloat()),
                horizon - radiusY * sin(t * PI.toFloat()),
            )
            val arc = Path().apply {
                moveTo(at(0f).x, at(0f).y)
                for (i in 1..40) lineTo(at(i / 40f).x, at(i / 40f).y)
            }
            drawPath(
                arc, Color(0x59FFFFFF),
                style = Stroke(1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))),
            )
            val day = progress != null && progress in 0f..1f
            if (day) {
                // 走过的弧段点亮
                clipRect(right = at(progress!!).x) {
                    drawPath(arc, AuraGold, style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round))
                }
            }
            drawLine(Color(0x40FFFFFF), Offset(0f, horizon), Offset(size.width, horizon), 1.dp.toPx())
            if (day) {
                val sun = at(progress!!)
                drawCircle(AuraGold, 10.dp.toPx(), sun, alpha = 0.3f)
                drawCircle(AuraGold, 5.5.dp.toPx(), sun)
            } else {
                val dim = Offset(if ((progress ?: 0f) < 0f) at(0f).x else at(1f).x, horizon)
                drawCircle(Color(0x80FFFFFF), 4.dp.toPx(), dim)
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            listOf("日出" to sunrise, "日落" to sunset).forEach { (label, time) ->
                Column(horizontalAlignment = if (label == "日出") Alignment.Start else Alignment.End) {
                    Text(label, style = MaterialTheme.typography.labelSmall, color = TextTertiary)
                    Text(time, style = MaterialTheme.typography.titleSmall)
                }
            }
        }
    }

@Composable
private fun WindCard(direction: String, scale: String?, modifier: Modifier) =
    DetailCard(Icons.Rounded.Air, "风", modifier) {
        val degree = WeatherVisuals.windDegree(direction)
        val measurer = rememberTextMeasurer()
        val labelStyle = MaterialTheme.typography.labelSmall.copy(color = TextTertiary)
        Canvas(Modifier.fillMaxWidth().weight(1f)) {
            val radius = size.minDimension / 2 * 0.94f
            drawCircle(Color(0x33FFFFFF), radius, style = Stroke(1.dp.toPx()))
            listOf("北" to 0f, "东" to 90f, "南" to 180f, "西" to 270f).forEach { (name, a) ->
                val rad = (a - 90f) * PI.toFloat() / 180f
                val layout = measurer.measure(name, labelStyle)
                val at = center + Offset(cos(rad), sin(rad)) * (radius - 8.dp.toPx())
                drawText(layout, topLeft = at - Offset(layout.size.width / 2f, layout.size.height / 2f))
            }
            if (degree != null) {
                // 箭头从来风方向指向下风方向
                val rad = (degree - 90f) * PI.toFloat() / 180f
                val unit = Offset(cos(rad), sin(rad))
                val normal = Offset(-unit.y, unit.x)
                val tail = center + unit * (radius * 0.52f)
                val head = center - unit * (radius * 0.52f)
                drawLine(Color.White, tail, head + unit * 6.dp.toPx(), 2.5.dp.toPx(), StrokeCap.Round)
                drawPath(
                    Path().apply {
                        moveTo(head.x, head.y)
                        val base = head + unit * 9.dp.toPx()
                        lineTo(base.x + normal.x * 5.dp.toPx(), base.y + normal.y * 5.dp.toPx())
                        lineTo(base.x - normal.x * 5.dp.toPx(), base.y - normal.y * 5.dp.toPx())
                        close()
                    },
                    Color.White,
                )
                drawCircle(Color.White, 2.5.dp.toPx(), tail)
            }
        }
        Text(
            listOfNotNull(direction, scale?.let { "$it 级" }).joinToString("　"),
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
            modifier = Modifier.align(Alignment.CenterHorizontally),
        )
    }
