package si.jacen.aura.ui.weather.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import si.jacen.aura.domain.model.CurrentWeather
import si.jacen.aura.domain.model.DailyItem
import si.jacen.aura.domain.model.HourlyItem
import si.jacen.aura.domain.model.TempUnit
import si.jacen.aura.ui.brand.AuraRing
import si.jacen.aura.ui.components.CardTitle
import si.jacen.aura.ui.components.GlassCard
import si.jacen.aura.ui.components.WeatherIcon
import si.jacen.aura.ui.theme.Hairline
import si.jacen.aura.ui.theme.RainBlue
import si.jacen.aura.ui.theme.TemperatureColors
import si.jacen.aura.ui.theme.TextSecondary
import si.jacen.aura.ui.theme.TextTertiary
import si.jacen.aura.util.WeatherVisuals
import si.jacen.aura.util.weatherKind

/** 首页主视觉：光环环抱当前气温。 */
@Composable
fun AuraHero(current: CurrentWeather, today: DailyItem?, unit: TempUnit, modifier: Modifier = Modifier) {
    AuraRing(modifier.widthIn(max = 360.dp).fillMaxWidth(0.94f).aspectRatio(1f)) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            WeatherIcon(weatherKind(current.iconCode), Modifier.size(44.dp), description = current.text)
            Text(
                WeatherVisuals.temp(current.temperature, unit),
                style = MaterialTheme.typography.displayLarge,
                // 度数符号占位在右侧，左补一点让数字视觉居中
                modifier = Modifier.padding(start = 18.dp),
            )
            Text(
                buildString {
                    append(current.text)
                    current.feelsLike?.let { append(" · 体感 ").append(WeatherVisuals.temp(it, unit)) }
                },
                style = MaterialTheme.typography.titleSmall,
            )
            if (today?.tempMax != null && today.tempMin != null) {
                Spacer(Modifier.height(2.dp))
                Text(
                    "最高 ${WeatherVisuals.temp(today.tempMax, unit)}　最低 ${WeatherVisuals.temp(today.tempMin, unit)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextTertiary,
                )
            }
        }
    }
}

private class HourColumn(val label: String, val iconCode: String, val text: String, val temp: Int?, val pop: Int?)

private val HourWidth = 56.dp

/** 24 小时预报：图标、降水概率与一条随气温变色的曲线。首列是当前实况。 */
@Composable
fun HourlyCard(current: CurrentWeather, hourly: List<HourlyItem>, unit: TempUnit, modifier: Modifier = Modifier) {
    val columns = listOf(HourColumn("现在", current.iconCode, current.text, current.temperature, null)) +
        hourly.map {
            HourColumn(WeatherVisuals.hourLabel(it.time), it.iconCode, it.text, it.temperature, it.precipProbability)
        }
    GlassCard(modifier.fillMaxWidth(), contentPadding = PaddingValues(vertical = 14.dp)) {
        CardTitle(Icons.Rounded.Schedule, "24 小时预报", Modifier.padding(horizontal = 16.dp))
        Spacer(Modifier.height(10.dp))
        Column(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 6.dp)) {
            Row {
                columns.forEach { column ->
                    Column(Modifier.width(HourWidth), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(column.label, style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                        Spacer(Modifier.height(6.dp))
                        WeatherIcon(weatherKind(column.iconCode), Modifier.size(28.dp), description = column.text)
                        Text(
                            column.pop?.takeIf { it > 0 }?.let { "$it%" } ?: "",
                            style = MaterialTheme.typography.labelSmall,
                            color = RainBlue,
                        )
                    }
                }
            }
            TemperatureCurve(columns.map { it.temp }, unit)
        }
    }
}

@Composable
private fun TemperatureCurve(temps: List<Int?>, unit: TempUnit) {
    val known = temps.filterNotNull()
    if (known.isEmpty()) return
    val min = known.min()
    val max = known.max()
    val measurer = rememberTextMeasurer()
    val labelStyle = MaterialTheme.typography.titleSmall.copy(color = Color.White)

    Canvas(Modifier.width(HourWidth * temps.size).height(76.dp)) {
        val step = HourWidth.toPx()
        val top = 28.dp.toPx()
        val bottom = size.height - 8.dp.toPx()
        val points = temps.mapIndexedNotNull { i, t ->
            if (t == null) return@mapIndexedNotNull null
            val level = if (max == min) 0.5f else (t - min).toFloat() / (max - min)
            t to Offset(step * i + step / 2, bottom - level * (bottom - top))
        }
        val line = Path().apply {
            points.forEachIndexed { i, (_, p) ->
                if (i == 0) {
                    moveTo(p.x, p.y)
                } else {
                    val prev = points[i - 1].second
                    val mid = (prev.x + p.x) / 2
                    cubicTo(mid, prev.y, mid, p.y, p.x, p.y)
                }
            }
        }
        val colors = points.map { TemperatureColors.of(it.first) }.let { if (it.size == 1) it + it else it }
        val stroke = Brush.horizontalGradient(colors, startX = points.first().second.x, endX = points.last().second.x)
        val area = Path().apply {
            addPath(line)
            lineTo(points.last().second.x, size.height)
            lineTo(points.first().second.x, size.height)
            close()
        }
        drawPath(area, Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.13f), Color.Transparent), top, size.height))
        drawPath(line, stroke, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round))
        points.forEachIndexed { i, (t, p) ->
            if (i == 0) drawCircle(Color.White, 5.dp.toPx(), p)
            drawCircle(TemperatureColors.of(t), 3.dp.toPx(), p)
            val layout = measurer.measure(WeatherVisuals.temp(t, unit), labelStyle)
            drawText(layout, topLeft = Offset(p.x - layout.size.width / 2f, p.y - layout.size.height - 6.dp.toPx()))
        }
    }
}

/** 7 天预报：每行一天，区间条在整周温度范围内定位。 */
@Composable
fun DailyCard(current: CurrentWeather, daily: List<DailyItem>, unit: TempUnit, modifier: Modifier = Modifier) {
    val weekMin = daily.mapNotNull { it.tempMin }.minOrNull() ?: 0
    val weekMax = daily.mapNotNull { it.tempMax }.maxOrNull() ?: 0
    GlassCard(modifier.fillMaxWidth()) {
        CardTitle(Icons.Rounded.CalendarMonth, "7 天预报")
        daily.forEachIndexed { index, day ->
            if (index > 0) HorizontalDivider(color = Hairline)
            Row(
                Modifier.fillMaxWidth().padding(vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.width(58.dp)) {
                    val label = WeatherVisuals.dayLabel(day.date)
                    Text(label, style = MaterialTheme.typography.titleSmall)
                    Text(
                        day.textDay,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextTertiary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.width(4.dp))
                Column(Modifier.width(40.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    WeatherIcon(weatherKind(day.iconDay), Modifier.size(28.dp), description = day.textDay)
                    day.precipProbability?.takeIf { it > 0 }?.let {
                        Text("$it%", style = MaterialTheme.typography.labelSmall, color = RainBlue)
                    }
                }
                Text(
                    WeatherVisuals.temp(day.tempMin, unit),
                    style = MaterialTheme.typography.titleSmall,
                    color = TextTertiary,
                    textAlign = TextAlign.End,
                    modifier = Modifier.width(42.dp),
                )
                RangeBar(
                    min = day.tempMin,
                    max = day.tempMax,
                    weekMin = weekMin,
                    weekMax = weekMax,
                    marker = current.temperature.takeIf { WeatherVisuals.dayLabel(day.date) == "今天" },
                    modifier = Modifier.weight(1f).padding(horizontal = 10.dp).height(10.dp),
                )
                Text(
                    WeatherVisuals.temp(day.tempMax, unit),
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.width(36.dp),
                )
            }
        }
    }
}

@Composable
private fun RangeBar(min: Int?, max: Int?, weekMin: Int, weekMax: Int, marker: Int?, modifier: Modifier) {
    Canvas(modifier) {
        val barHeight = 5.dp.toPx()
        val y = (size.height - barHeight) / 2
        val radius = CornerRadius(barHeight / 2)
        drawRoundRect(Color(0x26000000), Offset(0f, y), Size(size.width, barHeight), radius)
        if (min == null || max == null) return@Canvas
        val (from, to) = WeatherVisuals.rangeFraction(min, max, weekMin, weekMax)
        val x = from * size.width
        val width = ((to - from) * size.width).coerceAtLeast(barHeight)
        drawRoundRect(
            Brush.horizontalGradient(TemperatureColors.range(min, max), startX = x, endX = x + width),
            Offset(x, y),
            Size(width, barHeight),
            radius,
        )
        if (marker != null) {
            val at = WeatherVisuals.rangeFraction(marker, marker, weekMin, weekMax).first * size.width
            val center = Offset(at.coerceIn(barHeight, size.width - barHeight), size.height / 2)
            drawCircle(Color(0x66000000), barHeight * 0.95f, center)
            drawCircle(Color.White, barHeight * 0.65f, center)
        }
    }
}
