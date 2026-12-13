package si.jacen.aura.ui.calendar

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Luggage
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.Umbrella
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import si.jacen.aura.domain.model.CalendarEvent
import si.jacen.aura.domain.model.CalendarInsight
import si.jacen.aura.domain.usecase.toEventTimeLabel
import si.jacen.aura.ui.brand.AuraRing
import si.jacen.aura.ui.brand.AuraSpinner
import si.jacen.aura.ui.components.GlassCard
import si.jacen.aura.ui.components.ScreenHeader
import si.jacen.aura.ui.theme.AuraGold
import si.jacen.aura.ui.theme.Hairline
import si.jacen.aura.ui.theme.TextSecondary
import si.jacen.aura.ui.theme.TextTertiary

/** 日程天气：日程 × 天气，匹配全部在本机完成。 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarInsightScreen(
    onBack: () -> Unit,
    viewModel: CalendarInsightViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.setEnabled(granted)
    }

    val requestEnable: () -> Unit = {
        val granted = ContextCompat.checkSelfPermission(
            context, Manifest.permission.READ_CALENDAR
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) viewModel.setEnabled(true) else permissionLauncher.launch(Manifest.permission.READ_CALENDAR)
    }

    LaunchedEffect(Unit) {
        val granted = ContextCompat.checkSelfPermission(
            context, Manifest.permission.READ_CALENDAR
        ) == PackageManager.PERMISSION_GRANTED
        if (state.enabled && !granted) {
            // 曾开启但权限被收回：关闭开关避免空转
            viewModel.setEnabled(false)
        }
    }

    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        ScreenHeader(title = "日程天气", subtitle = "未来 7 天的安排，撞上什么天气", onBack = onBack)

        if (state.enabled) {
            GlassCard(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("日历感知", style = MaterialTheme.typography.titleMedium)
                        Text("日程内容只在本机处理", style = MaterialTheme.typography.bodySmall, color = TextTertiary)
                    }
                    Switch(checked = true, onCheckedChange = { viewModel.setEnabled(false) })
                }
            }
            Spacer(Modifier.height(12.dp))
        }

        when {
            !state.enabled -> EnableHint(onEnable = requestEnable)
            !state.hasCity -> SimpleHint("先在天气页选好城市，再来开启日程提醒")
            state.loading -> Column(
                Modifier.fillMaxWidth().padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                AuraSpinner(Modifier.size(80.dp))
                Spacer(Modifier.height(16.dp))
                Text("正在分析未来 7 天的日程与天气…", color = TextSecondary)
            }
            state.error != null -> Column(
                Modifier.fillMaxWidth().padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(state.error ?: "", color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center)
                Spacer(Modifier.height(16.dp))
                Button(onClick = viewModel::retry) { Text("重试") }
            }
            state.insights.isEmpty() && state.quietEvents.isEmpty() -> SimpleHint(
                "未来 7 天没有日程。\n在任意日历 App 里建几个日程试试（写入系统日历的都行）",
            )
            else -> LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(state.insights, key = { it.event.id }) { insight ->
                    InsightCard(insight)
                }
                if (state.quietEvents.isNotEmpty()) {
                    item { QuietCard(state.quietEvents) }
                }
            }
        }
    }
}

private fun CalendarEvent.timeLabel(): String =
    if (allDay) "${startMillis.toEventTimeLabel().substringBefore(" ")} 全天" else startMillis.toEventTimeLabel()

/** 引擎给出的提示类型 → 图标。 */
private fun findingIcon(emoji: String): ImageVector = when {
    emoji.contains("🌧") -> Icons.Rounded.Umbrella
    emoji.contains("🌡") -> Icons.Rounded.Thermostat
    emoji.contains("🥵") -> Icons.Rounded.WbSunny
    emoji.contains("🥶") -> Icons.Rounded.AcUnit
    emoji.contains("🧳") -> Icons.Rounded.Luggage
    else -> Icons.Rounded.Info
}

@Composable
private fun InsightCard(insight: CalendarInsight) {
    GlassCard(Modifier.fillMaxWidth()) {
        Text(
            buildString {
                append(insight.event.timeLabel())
                if (!insight.event.allDay) {
                    append(" ~ ")
                    append(
                        java.time.Instant.ofEpochMilli(insight.event.endMillis)
                            .atZone(java.time.ZoneId.systemDefault())
                            .format(java.time.format.DateTimeFormatter.ofPattern("HH:mm"))
                    )
                }
                insight.cityName?.let { append(" · $it") }
            },
            style = MaterialTheme.typography.labelMedium,
            color = AuraGold,
        )
        Spacer(Modifier.height(4.dp))
        Text(insight.event.title, style = MaterialTheme.typography.titleMedium)
        insight.findings.forEach { finding ->
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(32.dp).background(Hairline, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(findingIcon(finding.emoji), contentDescription = null, modifier = Modifier.size(18.dp))
                }
                Spacer(Modifier.width(10.dp))
                Text(finding.text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun QuietCard(events: List<CalendarEvent>) {
    GlassCard(Modifier.fillMaxWidth()) {
        Text("天气平稳的日程", style = MaterialTheme.typography.labelMedium, color = TextTertiary)
        events.forEachIndexed { index, event ->
            if (index > 0) HorizontalDivider(color = Hairline)
            Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    event.timeLabel(),
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary,
                    modifier = Modifier.width(108.dp),
                )
                Text(event.title, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                Text("平稳", style = MaterialTheme.typography.labelMedium, color = TextTertiary)
            }
        }
    }
}

@Composable
private fun EnableHint(onEnable: () -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 32.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AuraRing(Modifier.size(180.dp)) {
            Icon(Icons.Rounded.EventAvailable, contentDescription = null, modifier = Modifier.size(48.dp))
        }
        Spacer(Modifier.height(16.dp))
        Text("提前知道日程撞上坏天气", style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
        Spacer(Modifier.height(10.dp))
        Text(
            "读取系统日历未来 7 天的日程，与天气交叉分析：\n雨天带伞 · 温差备衣 · 户外高温 · 异地提醒",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(10.dp))
        Text(
            "日程标题与内容只在本机处理；仅当日程填了地点时，地点文字会用于查询当地天气。",
            style = MaterialTheme.typography.bodySmall,
            color = TextTertiary,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(24.dp))
        Button(onClick = onEnable, modifier = Modifier.fillMaxWidth().height(52.dp)) { Text("开启日历感知") }
    }
}

@Composable
private fun SimpleHint(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.bodyMedium,
        color = TextSecondary,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().padding(32.dp),
    )
}
