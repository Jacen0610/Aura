package si.jacen.aura.ui.air

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import si.jacen.aura.domain.model.AirHourlyItem
import si.jacen.aura.domain.model.AirIndex
import si.jacen.aura.domain.model.AirPollutant
import si.jacen.aura.ui.brand.AuraGauge
import si.jacen.aura.ui.brand.AuraMark
import si.jacen.aura.ui.components.CardTitle
import si.jacen.aura.ui.components.ErrorView
import si.jacen.aura.ui.components.GlassCard
import si.jacen.aura.ui.components.LoadingView
import si.jacen.aura.ui.components.OfflineBanner
import si.jacen.aura.ui.components.ScreenHeader
import si.jacen.aura.ui.theme.Hairline
import si.jacen.aura.ui.theme.LocalSky
import si.jacen.aura.ui.theme.TextSecondary
import si.jacen.aura.ui.theme.TextTertiary
import si.jacen.aura.util.AirStandards
import si.jacen.aura.util.WeatherVisuals

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AirScreen(viewModel: AirViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var selectedPollutant by remember { mutableStateOf<AirPollutant?>(null) }
    var showAqiDetail by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        ScreenHeader(
            title = "空气质量",
            subtitle = state.city?.displayName,
            leading = { AuraMark(Modifier.size(30.dp)) },
        )

        PullToRefreshBox(
            isRefreshing = state.refreshing,
            onRefresh = viewModel::refresh,
            modifier = Modifier.fillMaxSize(),
        ) {
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                val air = state.air
                when {
                    state.loading -> LoadingView(Modifier.fillMaxWidth(), "获取空气质量中…")
                    air == null -> ErrorView(
                        message = state.error ?: if (state.city == null) "先在天气页选择城市" else "暂无数据",
                        onRetry = if (state.city != null) viewModel::refresh else null,
                    )
                    else -> {
                        if (state.isOfflineData) OfflineBanner(Modifier.fillMaxWidth())
                        air.primaryIndex?.let { primary ->
                            AqiHero(
                                index = primary,
                                onOpenDetail = { showAqiDetail = true },
                                modifier = Modifier.align(Alignment.CenterHorizontally),
                            )
                        }
                        HealthAdviceCard(air.primaryIndex)
                        if (air.pollutants.isNotEmpty()) {
                            PollutantGrid(air.pollutants, onClick = { selectedPollutant = it })
                        }
                        if (air.hourly.isNotEmpty()) {
                            AirHourlyCard(air.hourly, banded = air.primaryIndex?.code in BANDED_STANDARDS)
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    val airData = state.air
    val airIndex = airData?.primaryIndex
    if (showAqiDetail && airData != null && airIndex != null) {
        AqiDetailSheet(
            index = airIndex,
            pollutants = airData.pollutants,
            onDismiss = { showAqiDetail = false },
        )
    }

    selectedPollutant?.let { pollutant ->
        PollutantDetailSheet(
            pollutant = pollutant,
            onDismiss = { selectedPollutant = null },
        )
    }
}

/** 这两套标准的分档与六级色一致，可以按数值着色；其他标准量纲不同。 */
private val BANDED_STANDARDS = setOf("cn-mee", "us-epa")

private val AirIndex.officialColor: Color get() = Color(red / 255f, green / 255f, blue / 255f)

/** 重度、严重污染的官方色在深色背景上看不清，提亮后再用于文字与图形。 */
private fun Color.onSky(): Color = if (luminance() < 0.18f) lerp(this, Color.White, 0.4f) else this

/** 等级色胶囊的文字色：亮底黑字、暗底白字（官方 AQI 配色的通行做法）。 */
private fun Color.onBandColor(): Color =
    if (0.299f * red + 0.587f * green + 0.114f * blue > 0.6f) Color(0xFF14224A) else Color.White

private fun formatConcentration(value: Double): String =
    if (value >= 100) value.toInt().toString() else String.format(java.util.Locale.US, "%.1f", value)

/** 光环仪表：亮起的弧长代表污染程度，颜色即官方等级色。 */
@Composable
private fun AqiHero(index: AirIndex, onOpenDetail: () -> Unit, modifier: Modifier = Modifier) {
    val color = index.officialColor
    val fraction = if (index.code in BANDED_STANDARDS) (index.aqi / 300f).coerceIn(0.04f, 1f) else 1f
    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        AuraGauge(
            fraction,
            color.onSky(),
            Modifier.widthIn(max = 340.dp).fillMaxWidth(0.86f).aspectRatio(1f)
                .clip(CircleShape).clickable(onClick = onOpenDetail),
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(index.display, style = MaterialTheme.typography.displayLarge)
                Text(
                    index.category,
                    style = MaterialTheme.typography.titleMedium,
                    color = color.onBandColor(),
                    modifier = Modifier.background(color, CircleShape).padding(horizontal = 18.dp, vertical = 3.dp),
                )
                Spacer(Modifier.height(8.dp))
                Text(index.name, style = MaterialTheme.typography.labelMedium, color = TextTertiary)
            }
        }
        Row(
            Modifier
                .clip(CircleShape)
                .background(LocalSky.current.card)
                .border(0.8.dp, Hairline, CircleShape)
                .clickable(onClick = onOpenDetail)
                .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                index.primaryPollutantName?.let { "首要污染物 $it" } ?: "查看分级标准",
                style = MaterialTheme.typography.labelLarge,
            )
            Icon(
                Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = "查看详情",
                tint = TextSecondary,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun HealthAdviceCard(index: AirIndex?) {
    if (index == null) return
    val advices = buildList {
        index.effect?.let { add("健康影响" to it) }
        index.generalAdvice?.let { add("一般人群" to it) }
        index.sensitiveAdvice?.let { add("敏感人群" to it) }
    }
    if (advices.isEmpty()) return

    GlassCard(Modifier.fillMaxWidth()) {
        CardTitle(Icons.Rounded.FavoriteBorder, "健康建议")
        advices.forEach { (title, body) ->
            Spacer(Modifier.height(10.dp))
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(body, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        }
    }
}

@Composable
private fun PollutantGrid(pollutants: List<AirPollutant>, onClick: (AirPollutant) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        pollutants.chunked(3).forEach { rowItems ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                rowItems.forEach { p ->
                    val level = remember(p) { AirStandards.evaluate(p) }
                    val levelColor = level?.let { Color(it.colorHex).onSky() }
                    GlassCard(
                        Modifier.weight(1f),
                        onClick = { onClick(p) },
                        contentPadding = PaddingValues(12.dp),
                    ) {
                        Text(p.name, style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                        Text(
                            formatConcentration(p.value),
                            style = MaterialTheme.typography.headlineSmall,
                            maxLines = 1,
                        )
                        Text(
                            p.unit,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextTertiary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(8.dp))
                        LevelBar(level?.let { it.iaqi / 300f } ?: 0f, levelColor)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            level?.category ?: "—",
                            style = MaterialTheme.typography.labelSmall,
                            color = levelColor ?: TextTertiary,
                        )
                    }
                }
                repeat(3 - rowItems.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun LevelBar(fraction: Float, color: Color?) {
    Canvas(Modifier.fillMaxWidth().height(4.dp)) {
        val radius = CornerRadius(size.height / 2)
        drawRoundRect(Color(0x26FFFFFF), cornerRadius = radius)
        if (color != null) {
            val width = (size.width * fraction.coerceIn(0f, 1f)).coerceAtLeast(size.height)
            drawRoundRect(color, size = Size(width, size.height), cornerRadius = radius)
        }
    }
}

@Composable
private fun AirHourlyCard(hourly: List<AirHourlyItem>, banded: Boolean) {
    GlassCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(vertical = 14.dp)) {
        CardTitle(Icons.Rounded.Schedule, "未来 24 小时 AQI", Modifier.padding(horizontal = 16.dp))
        Spacer(Modifier.height(12.dp))
        Row(
            Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 10.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            hourly.forEach { item ->
                val color = if (banded) {
                    Color(AQI_BANDS.first { item.aqi <= it.hi || it === AQI_BANDS.last() }.colorHex).onSky()
                } else {
                    Color(0xB3FFFFFF)
                }
                Column(Modifier.width(48.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(item.display, style = MaterialTheme.typography.labelMedium)
                    Spacer(Modifier.height(4.dp))
                    Canvas(Modifier.width(10.dp).height(72.dp)) {
                        val h = size.height * (item.aqi / 200f).coerceIn(0.1f, 1f)
                        drawRoundRect(
                            color,
                            topLeft = Offset(0f, size.height - h),
                            size = Size(size.width, h),
                            cornerRadius = CornerRadius(size.width / 2),
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        WeatherVisuals.localTime(item.time),
                        style = MaterialTheme.typography.labelSmall,
                        color = TextTertiary,
                    )
                }
            }
        }
    }
}

/** 污染物详情底部弹层：当前等级 + 单项 IAQI + 国标分级区间表。 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PollutantDetailSheet(pollutant: AirPollutant, onDismiss: () -> Unit) {
    val level = remember(pollutant) { AirStandards.evaluate(pollutant) }
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp).padding(bottom = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(pollutant.name, style = MaterialTheme.typography.titleLarge)
            if (level == null) {
                Text(
                    "当前浓度 ${formatConcentration(pollutant.value)} ${pollutant.unit}\n该污染物暂无国标分级对照",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    textAlign = TextAlign.Center,
                )
            } else {
                Text(
                    "${formatConcentration(pollutant.value)} ${pollutant.unit}",
                    style = MaterialTheme.typography.displaySmall,
                    color = Color(level.colorHex).onSky(),
                )
                Text("${level.category} · 单项指数 IAQI ${level.iaqi}", style = MaterialTheme.typography.bodyLarge)
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    level.bands.forEach { band ->
                        BandRow(band.category, "${band.rangeText} ${pollutant.unit}", Color(band.colorHex), band.isCurrent)
                    }
                }
                Text(
                    "分级依据：生态环境部《环境空气质量指数（AQI）技术规定》HJ 633-2012。\n实时浓度按标准对应时限的浓度区间对照，供理解数值水平参考。",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextTertiary,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

/** 分级标尺的一行，当前档高亮。 */
@Composable
private fun BandRow(label: String, range: String, color: Color, current: Boolean) {
    val shape = RoundedCornerShape(12.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (current) Color(0x24FFFFFF) else Color.Transparent)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(10.dp).background(color.onSky(), CircleShape))
        Spacer(Modifier.width(10.dp))
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Text(range, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        Box(Modifier.width(48.dp), contentAlignment = Alignment.CenterEnd) {
            if (current) Text("当前", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
        }
    }
}

/** AQI 官方分级档位（六档） */
private data class AqiBand(val label: String, val colorHex: Long, val range: String, val lo: Int, val hi: Int)

private val AQI_BANDS = listOf(
    AqiBand("优", AirStandards.bandColors[0], "0~50", 0, 50),
    AqiBand("良", AirStandards.bandColors[1], "51~100", 51, 100),
    AqiBand("轻度污染", AirStandards.bandColors[2], "101~150", 101, 150),
    AqiBand("中度污染", AirStandards.bandColors[3], "151~200", 151, 200),
    AqiBand("重度污染", AirStandards.bandColors[4], "201~300", 201, 300),
    AqiBand("严重污染", AirStandards.bandColors[5], ">300", 301, 500),
)

/** AQI 详情层：官方六档标尺（高亮当前档）+ 各污染物分指数（实时近似）。 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AqiDetailSheet(index: AirIndex, pollutants: List<AirPollutant>, onDismiss: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp).padding(bottom = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            val official = index.officialColor
            Text(index.display, style = MaterialTheme.typography.displayMedium, color = official.onSky())
            Text(
                index.category,
                style = MaterialTheme.typography.titleMedium,
                color = official.onBandColor(),
                modifier = Modifier.background(official, CircleShape).padding(horizontal = 18.dp, vertical = 4.dp),
            )

            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                AQI_BANDS.forEach { band ->
                    BandRow(band.label, band.range, Color(band.colorHex), index.aqi in band.lo..band.hi)
                }
            }

            if (pollutants.isNotEmpty()) {
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("各污染物分指数 IAQI（按实时浓度近似）", style = MaterialTheme.typography.titleSmall)
                    pollutants.forEach { p ->
                        val level = remember(p) { AirStandards.evaluate(p) }
                        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp)) {
                            Text(p.name, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                            Text(level?.iaqi?.toString() ?: "—", style = MaterialTheme.typography.titleSmall)
                            Box(Modifier.width(48.dp), contentAlignment = Alignment.CenterEnd) {
                                if (p.name == index.primaryPollutantName) {
                                    Text(
                                        "首要",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                        }
                    }
                    Text(
                        "综合 AQI = 各分指数最大值。官方 AQI 基于 24 小时平均浓度，分指数为实时浓度近似对照，两者可能略有差异。",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextTertiary,
                    )
                }
            }
        }
    }
}
