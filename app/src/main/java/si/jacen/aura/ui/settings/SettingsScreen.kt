package si.jacen.aura.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import si.jacen.aura.domain.model.TempUnit
import si.jacen.aura.ui.brand.AuraRing
import si.jacen.aura.ui.brand.AuraWordmark
import si.jacen.aura.ui.components.GlassCard
import si.jacen.aura.ui.components.ScreenHeader
import si.jacen.aura.ui.theme.AuraDeep
import si.jacen.aura.ui.theme.AuraGold
import si.jacen.aura.ui.theme.Hairline
import si.jacen.aura.ui.theme.TextSecondary
import si.jacen.aura.ui.theme.TextTertiary

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val unit by viewModel.unit.collectAsStateWithLifecycle()

    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        ScreenHeader(title = "设置", onBack = onBack)

        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            GlassCard(Modifier.fillMaxWidth()) {
                Text("温度单位", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(10.dp))
                Row(
                    Modifier.fillMaxWidth().clip(CircleShape).background(Hairline).padding(4.dp).selectableGroup(),
                ) {
                    UnitOption("摄氏度 °C", unit == TempUnit.CELSIUS, Modifier.weight(1f)) {
                        viewModel.setUnit(TempUnit.CELSIUS)
                    }
                    UnitOption("华氏度 °F", unit == TempUnit.FAHRENHEIT, Modifier.weight(1f)) {
                        viewModel.setUnit(TempUnit.FAHRENHEIT)
                    }
                }
            }

            GlassCard(Modifier.fillMaxWidth()) {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    AuraRing(Modifier.size(132.dp))
                    AuraWordmark()
                    Text("感知身边的天气", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                }
                Spacer(Modifier.height(20.dp))
                SettingInfoRow("版本", viewModel.appVersion)
                SettingInfoRow("天气与空气数据", "和风天气")
                SettingInfoRow("问答模型", "通义千问")
                Spacer(Modifier.height(8.dp))
                Text(
                    "问答由大模型根据天气数据生成，仅供参考。",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextTertiary,
                )
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun UnitOption(label: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Text(
        label,
        style = MaterialTheme.typography.labelLarge,
        color = if (selected) AuraDeep else Color.White,
        textAlign = TextAlign.Center,
        modifier = modifier
            .clip(CircleShape)
            .background(if (selected) AuraGold else Color.Transparent)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(vertical = 10.dp),
    )
}

@Composable
private fun SettingInfoRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        Text(value, style = MaterialTheme.typography.titleSmall)
    }
}
