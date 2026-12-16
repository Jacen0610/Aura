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
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import si.jacen.aura.domain.model.TempUnit
import si.jacen.aura.ui.components.GlassCard
import si.jacen.aura.ui.components.ScreenHeader
import si.jacen.aura.ui.theme.AuraDeep
import si.jacen.aura.ui.theme.AuraGold
import si.jacen.aura.ui.theme.Hairline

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

            AboutBrandCard(viewModel.appVersion, viewModel.appBuild, viewModel.appId)
            AuthorsCard()
            ServicesCard()
            OpenSourceCard()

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
