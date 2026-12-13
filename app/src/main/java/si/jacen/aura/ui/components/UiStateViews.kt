package si.jacen.aura.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import si.jacen.aura.ui.brand.AuraMark
import si.jacen.aura.ui.brand.AuraRing
import si.jacen.aura.ui.brand.AuraSpinner
import si.jacen.aura.ui.brand.AuraWordmark
import si.jacen.aura.ui.theme.TextSecondary
import si.jacen.aura.ui.theme.TextTertiary

@Composable
fun LoadingView(modifier: Modifier = Modifier, label: String = "加载中…") {
    Column(
        modifier = modifier.fillMaxWidth().padding(vertical = 96.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AuraSpinner(Modifier.size(96.dp))
        Spacer(Modifier.height(20.dp))
        Text(label, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
    }
}

@Composable
fun ErrorView(message: String, modifier: Modifier = Modifier, onRetry: (() -> Unit)? = null) {
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 72.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AuraMark(Modifier.size(88.dp), tint = Color.White.copy(alpha = 0.35f))
        Spacer(Modifier.height(20.dp))
        Text(message, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
        if (onRetry != null) {
            Spacer(Modifier.height(24.dp))
            Button(onClick = onRetry) { Text("重试") }
        }
    }
}

/** 无城市时的引导页：光环与字标 + 使用定位 / 搜索城市。 */
@Composable
fun SetupCard(
    modifier: Modifier = Modifier,
    locating: Boolean = false,
    onUseLocation: () -> Unit,
    onSearchCity: () -> Unit,
) {
    Column(
        modifier = modifier.fillMaxWidth().padding(top = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AuraRing(Modifier.size(220.dp)) { AuraWordmark() }
        Spacer(Modifier.height(24.dp))
        Text("添加一个城市开始", style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(8.dp))
        Text(
            "允许定位自动获取本地天气，或手动搜索城市",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(28.dp))
        Button(
            onClick = onUseLocation,
            enabled = !locating,
            modifier = Modifier.fillMaxWidth().height(52.dp),
            colors = ButtonDefaults.buttonColors(
                disabledContainerColor = Color.White.copy(alpha = 0.18f),
                disabledContentColor = TextSecondary,
            ),
        ) {
            if (locating) {
                AuraSpinner(Modifier.size(22.dp))
            } else {
                Icon(Icons.Rounded.MyLocation, contentDescription = null, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.width(8.dp))
            Text(if (locating) "定位中…" else "使用定位")
        }
        Spacer(Modifier.height(12.dp))
        OutlinedButton(onClick = onSearchCity, modifier = Modifier.fillMaxWidth().height(52.dp)) {
            Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp), tint = Color.White)
            Spacer(Modifier.width(8.dp))
            Text("搜索城市", color = Color.White)
        }
    }
}

/** 顶部离线提示条：当前展示的是缓存快照。 */
@Composable
fun OfflineBanner(modifier: Modifier = Modifier) {
    GlassCard(modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(Icons.Rounded.CloudOff, contentDescription = null, tint = TextTertiary, modifier = Modifier.size(16.dp))
            Text("离线数据 · 网络恢复后下拉刷新", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
        }
    }
}
