package si.jacen.aura.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.dp
import si.jacen.aura.domain.model.WeatherBundle
import si.jacen.aura.ui.theme.AuraGlow
import si.jacen.aura.ui.theme.AuraGold
import si.jacen.aura.ui.theme.AuraLavender
import si.jacen.aura.ui.theme.LocalSky
import si.jacen.aura.ui.theme.SkyStyle
import si.jacen.aura.util.DayCycle
import si.jacen.aura.util.SkyCondition
import si.jacen.aura.util.sky
import si.jacen.aura.util.weatherKind
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

/** 当前天气对应的天空；昼夜按城市当地时间判断。 */
fun skyStyleFor(weather: WeatherBundle?): SkyStyle {
    val current = weather?.current ?: return SkyStyle.Brand
    val today = weather.daily.firstOrNull()
    val night = DayCycle.isNight(
        DayCycle.cityTime(current.observedAt), today?.sunrise, today?.sunset, current.iconCode,
    )
    return SkyStyle.of(weatherKind(current.iconCode).sky, night)
}

/** 全 App 共用的一片天空：随天气与昼夜换色，叠加轻量的动态效果。 */
@Composable
fun SkyBackground(style: SkyStyle, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val top by animateColorAsState(style.top, tween(900), label = "skyTop")
    val mid by animateColorAsState(style.mid, tween(900), label = "skyMid")
    val bottom by animateColorAsState(style.bottom, tween(900), label = "skyBottom")

    CompositionLocalProvider(LocalSky provides style) {
        Box(modifier.fillMaxSize().background(Brush.verticalGradient(listOf(top, mid, bottom)))) {
            SkyEffects(style)
            content()
        }
    }
}

private class Particle(val x: Float, val y: Float, val size: Float, val speed: Int, val phase: Float)

private fun particles(count: Int, speeds: IntRange, seed: Int): List<Particle> {
    val random = Random(seed)
    return List(count) {
        Particle(
            x = random.nextFloat(),
            y = random.nextFloat(),
            size = random.nextFloat(),
            // 速度取整数，时间轴循环一周时粒子恰好回到原位
            speed = random.nextInt(speeds.first, speeds.last + 1),
            phase = random.nextFloat(),
        )
    }
}

private const val LOOP_MS = 24_000

@Composable
private fun SkyEffects(style: SkyStyle) {
    val condition = style.condition
    val drops = remember { particles(90, 22..32, 1) }
    val flakes = remember { particles(70, 2..4, 2) }
    val stars = remember { particles(70, 3..9, 3) }
    val clouds = remember { particles(5, 1..1, 4) }
    val dust = remember { particles(60, 1..3, 5) }

    val transition = rememberInfiniteTransition(label = "sky")
    val time = transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(LOOP_MS, easing = LinearEasing)),
        label = "skyTime",
    )

    Canvas(Modifier.fillMaxSize()) {
        // 在绘制阶段读取时间：只重绘，不重组
        val t = time.value
        when (condition) {
            null -> brandHalo()
            SkyCondition.CLEAR -> if (style.night) stars(stars, t) else sunGlow(t)
            SkyCondition.CLOUDY -> {
                if (style.night) stars(stars.take(30), t) else sunGlow(t)
                clouds(clouds, t, 0.10f)
            }
            SkyCondition.OVERCAST -> clouds(clouds, t, 0.13f)
            SkyCondition.RAIN, SkyCondition.THUNDER -> {
                clouds(clouds, t, 0.08f)
                rain(drops, t)
            }
            SkyCondition.SNOW -> snow(flakes, t)
            SkyCondition.FOG -> fog(t)
            SkyCondition.DUST -> dust(dust, t)
        }
    }
}

private fun wave(t: Float, cycles: Int, phase: Float) = sin((t * cycles + phase) * 2f * PI.toFloat())

private fun DrawScope.brandHalo() {
    val at = Offset(size.width * 0.5f, size.height * 0.34f)
    drawCircle(
        Brush.radialGradient(
            listOf(AuraLavender.copy(alpha = 0.16f), Color.Transparent),
            center = at,
            radius = size.width * 0.9f,
        ),
        radius = size.width * 0.9f,
        center = at,
    )
}

private fun DrawScope.sunGlow(t: Float) {
    val at = Offset(size.width * 0.92f, size.height * 0.03f)
    val radius = size.width * (0.85f + 0.05f * wave(t, 3, 0f))
    drawCircle(
        Brush.radialGradient(
            0f to AuraGlow.copy(alpha = 0.50f),
            0.25f to AuraGold.copy(alpha = 0.18f),
            1f to Color.Transparent,
            center = at,
            radius = radius,
        ),
        radius = radius,
        center = at,
    )
}

private fun DrawScope.stars(list: List<Particle>, t: Float) {
    list.forEach {
        val alpha = 0.18f + 0.5f * (0.5f + 0.5f * wave(t, it.speed, it.phase))
        drawCircle(
            Color.White,
            radius = (0.6f + it.size * 1.1f).dp.toPx(),
            center = Offset(it.x * size.width, it.y * size.height * 0.62f),
            alpha = alpha,
        )
    }
}

private fun DrawScope.clouds(list: List<Particle>, t: Float, alpha: Float) {
    list.forEachIndexed { i, it ->
        val x = ((it.x + t * it.speed) % 1f) * 2.2f - 0.6f
        val at = Offset(x * size.width, size.height * (0.02f + i * 0.09f))
        val radius = size.width * (0.35f + it.size * 0.3f)
        drawCircle(
            Brush.radialGradient(listOf(Color.White.copy(alpha = alpha), Color.Transparent), at, radius),
            radius = radius,
            center = at,
        )
    }
}

private fun DrawScope.rain(list: List<Particle>, t: Float) {
    list.forEach {
        val y = ((it.y + t * it.speed) % 1f) * size.height
        val x = it.x * size.width * 1.1f
        val length = (10f + it.size * 12f).dp.toPx()
        drawLine(
            Color.White,
            start = Offset(x, y),
            end = Offset(x - length * 0.22f, y + length),
            strokeWidth = 1.dp.toPx(),
            cap = StrokeCap.Round,
            alpha = 0.10f + it.size * 0.16f,
        )
    }
}

private fun DrawScope.snow(list: List<Particle>, t: Float) {
    list.forEach {
        val y = ((it.y + t * it.speed) % 1f) * size.height
        val x = it.x * size.width + wave(t, 4, it.phase) * 14.dp.toPx()
        drawCircle(Color.White, (1f + it.size * 2.2f).dp.toPx(), Offset(x, y), alpha = 0.25f + it.size * 0.45f)
    }
}

private fun DrawScope.fog(t: Float) {
    for (i in 0 until 5) {
        val y = size.height * (0.12f + i * 0.19f) + wave(t, 2, i * 0.2f) * 10.dp.toPx()
        val band = 70.dp.toPx()
        drawRect(
            Brush.verticalGradient(
                listOf(Color.Transparent, Color.White.copy(alpha = 0.09f), Color.Transparent),
                startY = y - band,
                endY = y + band,
            ),
            topLeft = Offset(0f, y - band),
            size = androidx.compose.ui.geometry.Size(size.width, band * 2),
        )
    }
}

private fun DrawScope.dust(list: List<Particle>, t: Float) {
    list.forEach {
        val x = ((it.x + t * it.speed) % 1f) * size.width
        val y = it.y * size.height + wave(t, 5, it.phase) * 8.dp.toPx()
        drawCircle(Color(0xFFFFDDA8), (0.8f + it.size * 1.8f).dp.toPx(), Offset(x, y), alpha = 0.18f + it.size * 0.2f)
    }
}
