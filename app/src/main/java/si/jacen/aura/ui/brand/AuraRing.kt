package si.jacen.aura.ui.brand

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import si.jacen.aura.ui.theme.AuraGlow
import si.jacen.aura.ui.theme.AuraGold
import si.jacen.aura.ui.theme.AuraLavender
import si.jacen.aura.ui.theme.AuraPeach
import si.jacen.aura.ui.theme.AuraPeriwinkle
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/*
 * Aura 光环：logo 的矢量复刻，是名称与视觉的共同母题。
 * 首页它环绕气温，空气页它是 AQI 仪表，问答页它就是 Aura 本人，加载时它转动。
 */

/** 扫描渐变的色标（0 = 三点钟方向，顺时针）：顶部蓝紫、两侧蜜桃、底部金。 */
private val RingStops = arrayOf(
    0.00f to Color(0xFFFFC4AC),
    0.10f to Color(0xFFFFD070),
    0.25f to Color(0xFFFFE784),
    0.40f to Color(0xFFFFD070),
    0.50f to AuraPeach,
    0.62f to Color(0xFFDFACF2),
    0.75f to AuraPeriwinkle,
    0.88f to AuraLavender,
    1.00f to Color(0xFFFFC4AC),
)

/** 外缘是略扁的椭圆，内缘是下移的圆：两者在底部几乎相交，形成 logo 的月牙收口。 */
private fun DrawScope.drawRing(radius: Float, rim: Float, glow: Boolean, tint: Color?) {
    val c = center
    val brush = if (tint != null) Brush.linearGradient(listOf(tint, tint)) else Brush.sweepGradient(*RingStops, center = c)
    val outer = Rect(c.x - radius, c.y - radius * 0.93f, c.x + radius, c.y + radius * 0.93f)
    val innerCenter = Offset(c.x, c.y + radius * 0.055f)
    val innerRadius = radius * 0.83f
    val inner = Rect(innerCenter, innerRadius)

    if (glow) {
        // 多层低透明度描边叠出柔光，比实时模糊省得多；加色混合避免和蓝天调成灰色
        for (i in 1..7) {
            drawCircle(
                brush, radius * 0.915f, c,
                alpha = 0.035f, style = Stroke(radius * (0.12f + i * 0.04f)), blendMode = BlendMode.Plus,
            )
        }
    }
    val band = Path().apply {
        fillType = PathFillType.EvenOdd
        addOval(outer)
        addOval(inner)
    }
    drawPath(band, brush, alpha = if (glow) 0.86f else 0.95f)
    drawOval(brush, outer.topLeft, outer.size, style = Stroke(rim))
    drawCircle(brush, innerRadius, innerCenter, style = Stroke(rim))
    if (glow) {
        drawOval(Color.White, outer.topLeft, outer.size, alpha = 0.45f, style = Stroke(rim * 0.6f))
        drawCircle(Color.White, innerRadius, innerCenter, alpha = 0.35f, style = Stroke(rim * 0.6f))
    }
}

/** 底部收口处的光斑。 */
private fun DrawScope.drawFlare(at: Offset, radius: Float) {
    scale(scaleX = 2.3f, scaleY = 1f, pivot = at) {
        drawCircle(
            Brush.radialGradient(
                0f to Color.White,
                0.18f to AuraGlow.copy(alpha = 0.9f),
                0.45f to AuraGold.copy(alpha = 0.4f),
                1f to Color.Transparent,
                center = at,
                radius = radius * 0.17f,
            ),
            radius = radius * 0.17f,
            center = at,
        )
    }
    drawCircle(Color.White, radius * 0.022f, at)
}

private fun DrawScope.ringRadius() = size.minDimension / 2f / 1.14f

/** 环的尺寸是固定的，环内文字的系统字体放大设上限，避免压到环边。 */
@Composable
private fun DialContent(content: @Composable () -> Unit) {
    val density = LocalDensity.current
    val capped = Density(density.density, density.fontScale.coerceAtMost(1.1f))
    CompositionLocalProvider(LocalDensity provides capped, content = content)
}

/** 主光环：[content] 居中放在环内；光斑缓慢呼吸。 */
@Composable
fun AuraRing(
    modifier: Modifier = Modifier,
    breathing: Boolean = true,
    content: @Composable BoxScope.() -> Unit = {},
) {
    val transition = rememberInfiniteTransition(label = "aura")
    val breath by transition.animateFloat(
        initialValue = 0.6f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2600), RepeatMode.Reverse),
        label = "breath",
    )
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            drawRing(ringRadius(), rim = 1.6.dp.toPx(), glow = true, tint = null)
        }
        Canvas(Modifier.fillMaxSize().graphicsLayer { alpha = if (breathing) breath else 0.85f }) {
            val r = ringRadius()
            drawFlare(Offset(center.x, center.y + r * 0.905f), r)
        }
        DialContent { content() }
    }
}

/** 加载与“思考中”：整枚光环连同光斑旋转。 */
@Composable
fun AuraSpinner(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "spin")
    val angle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(1500, easing = LinearEasing)),
        label = "angle",
    )
    Canvas(modifier.graphicsLayer { rotationZ = angle }) {
        val r = ringRadius()
        drawRing(r, rim = 1.dp.toPx(), glow = true, tint = null)
        drawFlare(Offset(center.x, center.y + r * 0.905f), r * 1.5f)
    }
}

/** 小尺寸标记（导航、署名、头像）。[tint] 非空时画单色版本。 */
@Composable
fun AuraMark(modifier: Modifier = Modifier, tint: Color? = null) {
    Canvas(modifier) {
        val r = size.minDimension / 2f * 0.96f
        drawRing(r, rim = 1.dp.toPx(), glow = false, tint = tint)
        if (tint == null) drawFlare(Offset(center.x, center.y + r * 0.9f), r * 1.5f)
    }
}

/**
 * 仪表形态：从底部（logo 光斑处）顺时针亮起 [fraction] 圈。
 */
@Composable
fun AuraGauge(
    fraction: Float,
    color: Color,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit = {},
) {
    val animated by animateFloatAsState(fraction.coerceIn(0f, 1f), tween(900), label = "gauge")
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val r = ringRadius()
            val width = r * 0.11f
            val topLeft = Offset(center.x - r, center.y - r)
            val arcSize = Size(r * 2, r * 2)
            drawCircle(Color.White, r, alpha = 0.13f, style = Stroke(width))
            val sweep = 360f * animated
            for (i in 1..5) {
                drawArc(
                    color, 90f, sweep, false, topLeft, arcSize,
                    alpha = 0.06f, style = Stroke(width * (1f + i * 0.45f), cap = StrokeCap.Round),
                )
            }
            drawArc(color, 90f, sweep, false, topLeft, arcSize, style = Stroke(width, cap = StrokeCap.Round))
            val end = (90f + sweep) * PI.toFloat() / 180f
            val tip = Offset(center.x + r * cos(end), center.y + r * sin(end))
            drawCircle(Color.White, width * 0.3f, tip)
            // 起点保留 logo 底部的光斑
            drawFlare(Offset(center.x, center.y + r), r)
        }
        DialContent { content() }
    }
}

/** “Aura” 字标：文字用光环的渐变色。 */
@Composable
fun AuraWordmark(modifier: Modifier = Modifier, style: TextStyle = MaterialTheme.typography.displaySmall) {
    Text(
        "Aura",
        modifier = modifier,
        style = style.copy(
            brush = Brush.horizontalGradient(listOf(AuraPeriwinkle, AuraLavender, AuraPeach, AuraGold)),
            fontWeight = FontWeight.Light,
        ),
    )
}
