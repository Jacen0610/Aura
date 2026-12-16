package si.jacen.aura.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import si.jacen.aura.ui.brand.AuraRing
import si.jacen.aura.ui.brand.AuraWordmark
import si.jacen.aura.ui.components.CardTitle
import si.jacen.aura.ui.components.GlassCard
import si.jacen.aura.ui.theme.AuraGold
import si.jacen.aura.ui.theme.AuraLavender
import si.jacen.aura.ui.theme.AuraPeach
import si.jacen.aura.ui.theme.AuraPeriwinkle
import si.jacen.aura.ui.theme.Hairline
import si.jacen.aura.ui.theme.TextSecondary
import si.jacen.aura.ui.theme.TextTertiary

/**
 * 作者署名。新增署名只需在这里加一行；头像统一是用 [initial] 自绘的字母头像，
 * 没有使用任何 Anthropic 官方图标（其使用需要 Anthropic 事先书面许可）。
 */
private data class Author(val initial: String, val name: String, val role: String, val note: String)

private val authors = listOf(
    Author("J", "Jacen", "发起人 · 产品与开发", "需求、设计取向与实机验证"),
    Author("C", "Claude Sonnet 5.5", "AI 结对开发 · 代码与界面设计", "Anthropic 出品的大模型"),
)

private val AvatarSize = 46.dp
private val RingColors = listOf(AuraPeriwinkle, AuraLavender, AuraPeach, AuraGold, AuraPeriwinkle)

/** 品牌卡：光环、名称、标语、版本信息。 */
@Composable
fun AboutBrandCard(versionName: String, versionCode: Int, packageName: String) {
    GlassCard(Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            AuraRing(Modifier.size(132.dp))
            AuraWordmark()
            Text("感知身边的天气", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            Spacer(Modifier.height(10.dp))
            Text(
                "版本 $versionName",
                style = MaterialTheme.typography.labelLarge,
                color = AuraGold,
                modifier = Modifier
                    .clip(CircleShape)
                    .border(1.dp, AuraGold.copy(alpha = 0.55f), CircleShape)
                    .padding(horizontal = 14.dp, vertical = 5.dp),
            )
        }
        Spacer(Modifier.height(16.dp))
        InfoRow("构建号", versionCode.toString())
        InfoRow("包名", packageName)
    }
}

@Composable
fun AuthorsCard() {
    GlassCard(Modifier.fillMaxWidth()) {
        CardTitle(Icons.Rounded.Groups, "作者")
        Spacer(Modifier.height(8.dp))
        authors.forEach { AuthorRow(it) }
    }
}

@Composable
private fun AuthorRow(author: Author) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 8.dp).semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // 字母头像：沿用光环的渐变色描边
        Box(
            Modifier
                .size(AvatarSize)
                .clip(CircleShape)
                .background(Hairline)
                .border(1.5.dp, Brush.sweepGradient(RingColors), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(author.initial, style = MaterialTheme.typography.titleMedium, color = AuraLavender)
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(author.name, style = MaterialTheme.typography.titleSmall)
            Text(author.role, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            Text(author.note, style = MaterialTheme.typography.bodySmall, color = TextTertiary)
        }
    }
}

@Composable
fun ServicesCard() {
    GlassCard(Modifier.fillMaxWidth()) {
        CardTitle(Icons.Rounded.Cloud, "数据与服务")
        Spacer(Modifier.height(6.dp))
        InfoRow("天气 · 空气 · 预警", "和风天气")
        InfoRow("定位", "高德定位 / 系统定位")
        InfoRow("天气问答", "通义千问")
        Spacer(Modifier.height(6.dp))
        Text(
            "问答由大模型根据天气数据生成，仅供参考；灾害预警请以气象部门发布为准。",
            style = MaterialTheme.typography.bodySmall,
            color = TextTertiary,
        )
    }
}

@Composable
fun OpenSourceCard() {
    GlassCard(Modifier.fillMaxWidth()) {
        CardTitle(Icons.Rounded.Extension, "开源组件")
        Spacer(Modifier.height(8.dp))
        Text(
            "Kotlin · Jetpack Compose · Hilt · Retrofit · OkHttp · kotlinx.serialization · DataStore",
            style = MaterialTheme.typography.bodyMedium,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            "以上组件均以 Apache License 2.0 授权。高德定位 SDK 由高德开放平台提供，按其服务条款使用。",
            style = MaterialTheme.typography.bodySmall,
            color = TextTertiary,
        )
    }
}

@Composable
internal fun InfoRow(label: String, value: String) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        Text(
            value,
            style = MaterialTheme.typography.titleSmall,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f),
        )
    }
}
