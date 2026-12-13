package si.jacen.aura.ui.weather.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import si.jacen.aura.domain.model.MinutelyPoint
import si.jacen.aura.domain.model.MinutelyPrecip
import si.jacen.aura.domain.model.WeatherWarning
import si.jacen.aura.ui.components.CardTitle
import si.jacen.aura.ui.components.GlassCard
import si.jacen.aura.ui.theme.Hairline
import si.jacen.aura.ui.theme.RainBlue
import si.jacen.aura.ui.theme.TextSecondary
import si.jacen.aura.ui.theme.TextTertiary
import si.jacen.aura.util.MinutelyRainAnalyzer
import si.jacen.aura.util.WeatherVisuals

/** 官方预警色；接口没给颜色时用警示橙。 */
private fun WeatherWarning.accent(): Color =
    if (red + green + blue > 0) Color(red / 255f, green / 255f, blue / 255f) else Color(0xFFFF9F4A)

/** 官方气象预警横幅：有预警时显示在天气内容最顶部，点击查看详情。 */
@Composable
fun WarningBanner(warning: WeatherWarning, onClick: () -> Unit, modifier: Modifier = Modifier) {
    GlassCard(modifier.fillMaxWidth(), onClick = onClick, tint = warning.accent().copy(alpha = 0.34f)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.WarningAmber, contentDescription = null, modifier = Modifier.size(26.dp))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("${warning.typeName}预警 · ${warning.level}", style = MaterialTheme.typography.titleSmall)
                Text(
                    warning.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "查看详情", tint = TextSecondary)
        }
    }
}

/** 预警详情弹层：全文 + 生效时段 + 发布单位。 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WarningDetailSheet(warning: WeatherWarning, onDismiss: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp).padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(12.dp).background(warning.accent(), CircleShape))
                Spacer(Modifier.width(10.dp))
                Text("${warning.typeName}预警（${warning.level}）", style = MaterialTheme.typography.titleLarge)
            }
            Column {
                warning.effectiveTime?.let {
                    DetailRow("生效时间", "${formatTime(it)} ~ ${warning.expireTime?.let(::formatTime) ?: ""}")
                }
                warning.issuedTime?.let { DetailRow("发布时间", formatTime(it)) }
                warning.sender?.let { DetailRow("发布单位", it) }
            }
            HorizontalDivider(color = Hairline)
            Text(warning.description, style = MaterialTheme.typography.bodyMedium)
            warning.instruction?.let {
                Text("防范措施", style = MaterialTheme.typography.titleSmall)
                Text(it, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            }
        }
    }
}

private fun formatTime(raw: String): String = WeatherVisuals.dateTimeLabel(raw)

/** 未来两小时降水：结论先行，有雨时附一排迷你柱。 */
@Composable
fun MinutelyRainCard(minutely: MinutelyPrecip, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val analysis = remember(minutely) { MinutelyRainAnalyzer.analyze(minutely.points) }
    GlassCard(modifier.fillMaxWidth(), onClick = onClick) {
        CardTitle(Icons.Rounded.WaterDrop, "未来两小时降水", trailing = "详情 ›")
        Spacer(Modifier.height(8.dp))
        Text(analysis.conclusion, style = MaterialTheme.typography.titleMedium)
        if (!analysis.noRain) {
            Spacer(Modifier.height(10.dp))
            MiniRainBars(minutely.points)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                listOf("现在", "1 小时后", "2 小时后").forEach {
                    Text(it, style = MaterialTheme.typography.labelSmall, color = TextTertiary)
                }
            }
        }
        // 无雨时数据源的概括与结论是同一句话，不重复
        if (!analysis.noRain) {
            Spacer(Modifier.height(4.dp))
            Text(minutely.summary, style = MaterialTheme.typography.bodySmall, color = TextTertiary)
        }
    }
}

@Composable
private fun MiniRainBars(points: List<MinutelyPoint>) {
    Canvas(Modifier.fillMaxWidth().height(40.dp).padding(bottom = 4.dp)) {
        if (points.isEmpty()) return@Canvas
        val gap = 3.dp.toPx()
        val width = (size.width - gap * (points.size - 1)) / points.size
        points.forEachIndexed { i, p ->
            val dry = p.precip <= 0.0
            val h = if (dry) 3.dp.toPx() else (size.height * (0.2 + 0.8 * (p.precip / 1.5).coerceAtMost(1.0))).toFloat()
            drawRoundRect(
                color = if (dry) Color(0x40FFFFFF) else RainBlue,
                topLeft = Offset(i * (width + gap), size.height - h),
                size = Size(width, h),
                cornerRadius = CornerRadius(width / 2),
            )
        }
    }
}

/** 分钟级降水详情层：加高强度分层图表 + 绝对时刻轴 + 关键数据行。 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MinutelyDetailSheet(minutely: MinutelyPrecip, onDismiss: () -> Unit) {
    val analysis = remember(minutely) { MinutelyRainAnalyzer.analyze(minutely.points) }
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp).padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(analysis.conclusion, style = MaterialTheme.typography.titleLarge)
            Text("数据源概括：" + minutely.summary, style = MaterialTheme.typography.bodySmall, color = TextTertiary)
            IntensityChart(minutely.points)
            Column {
                analysis.startLabel?.let { DetailRow("开始时间", it) }
                analysis.endLabel?.let { DetailRow(if (analysis.ongoing) "预计停止" else "结束时间", it) }
                if (!analysis.noRain) DetailRow("降雨时长", "约 ${analysis.totalMinutes} 分钟")
                DetailRow("最大雨强", String.format(java.util.Locale.US, "%.2f mm/5min", analysis.maxPrecip5m))
                minutely.updatedAt?.let { DetailRow("数据更新", WeatherVisuals.dateTimeLabel(it)) }
            }
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = TextTertiary, modifier = Modifier.width(88.dp))
        Text(value, style = MaterialTheme.typography.bodyMedium)
    }
}

/**
 * 强度分层柱状图：高 180dp；横向参考线划分 弱(≤0.25)/中(≤0.75)/强(>0.75) mm/5min；
 * X 轴为绝对钟点（起点 / 1 小时 / 2 小时），每 30 分钟浅色刻度线。
 */
@Composable
private fun IntensityChart(points: List<MinutelyPoint>, modifier: Modifier = Modifier) {
    val textMeasurer = rememberTextMeasurer()
    val barColor = RainBlue
    val idleColor = Color(0x26FFFFFF)
    val gridColor = Color(0x2EFFFFFF)

    val labelStyle = MaterialTheme.typography.labelSmall.copy(color = TextTertiary)
    val xStart = points.firstOrNull()?.let { WeatherVisuals.shortTime(it.fxTime) } ?: ""
    val xMid = points.getOrNull(points.size / 2)?.let { WeatherVisuals.shortTime(it.fxTime) } ?: ""
    val xEnd = points.lastOrNull()?.let { WeatherVisuals.shortTime(it.fxTime) } ?: ""

    Canvas(modifier = modifier.fillMaxWidth().height(180.dp)) {
        if (points.isEmpty()) return@Canvas
        val topPad = 14.dp.toPx()
        val bottomPad = 20.dp.toPx()
        val chartH = size.height - topPad - bottomPad
        val chartBottom = size.height - bottomPad

        fun precipToHeight(v: Double): Float =
            (chartH * (0.18 + 0.82 * (v / 1.5).coerceAtMost(1.0))).toFloat()

        // 强度分层线：弱(<0.35)/中(0.35~0.75)/强(>0.75) mm/5min，标签置于各带中部
        listOf(0.175 to "弱", 0.55 to "中", 1.1 to "强").forEach { (bandVal, label) ->
            val y = chartBottom - precipToHeight(bandVal)
            drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.dp.toPx())
            drawText(textMeasurer, label, topLeft = Offset(0f, y - 14.dp.toPx()), style = labelStyle)
        }

        // 30 分钟刻度竖线（每 6 根柱）
        val n = points.size
        val gap = 3.dp.toPx()
        val barWidth = (size.width - gap * (n - 1)) / n
        for (i in 6 until n step 6) {
            val x = i * (barWidth + gap)
            drawLine(gridColor.copy(alpha = 0.1f), Offset(x, topPad), Offset(x, chartBottom), strokeWidth = 1.dp.toPx())
        }

        // 柱
        points.forEachIndexed { i, p ->
            val h = if (p.precip <= 0.0) chartH * 0.06f else precipToHeight(p.precip)
            drawRoundRect(
                color = if (p.precip <= 0.0) idleColor else barColor,
                topLeft = Offset(i * (barWidth + gap), chartBottom - h),
                size = Size(barWidth, h),
                cornerRadius = CornerRadius(barWidth / 2),
            )
        }

        // X 轴绝对时刻
        drawText(textMeasurer, xStart, topLeft = Offset(0f, size.height - 16.dp.toPx()), style = labelStyle)
        val midLayout = textMeasurer.measure(xMid, labelStyle)
        drawText(midLayout, topLeft = Offset((size.width - midLayout.size.width) / 2f, size.height - 16.dp.toPx()))
        val endLayout = textMeasurer.measure(xEnd, labelStyle)
        drawText(endLayout, topLeft = Offset(size.width - endLayout.size.width, size.height - 16.dp.toPx()))
    }
}
