package si.jacen.aura.ui.ask

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import si.jacen.aura.ui.brand.AuraMark
import si.jacen.aura.ui.brand.AuraRing
import si.jacen.aura.ui.brand.AuraSpinner
import si.jacen.aura.ui.components.GlassCard
import si.jacen.aura.ui.components.GlassIconButton
import si.jacen.aura.ui.components.ScreenHeader
import si.jacen.aura.ui.components.pillTextFieldColors
import si.jacen.aura.ui.theme.AuraDeep
import si.jacen.aura.ui.theme.AuraGold
import si.jacen.aura.ui.theme.AuraLavender
import si.jacen.aura.ui.theme.AuraPeach
import si.jacen.aura.ui.theme.AuraPeriwinkle
import si.jacen.aura.ui.theme.LocalSky
import si.jacen.aura.ui.theme.TextSecondary

private val SUGGESTIONS = listOf(
    "今天需要带伞吗",
    "明天适合跑步吗",
    "这周末天气怎么样",
    "现在空气适合开窗吗",
)

/** 问 Aura：天气问答（数据为锚、模型为嘴）。 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AskScreen(
    onOpenCalendar: () -> Unit,
    viewModel: AskViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()

    LaunchedEffect(state.history.size, state.thinking) {
        val last = state.history.size + (if (state.thinking) 1 else 0) - 1
        if (last >= 0) listState.animateScrollToItem(last)
    }

    Column(Modifier.fillMaxSize().statusBarsPadding().imePadding()) {
        ScreenHeader(
            title = "问 Aura",
            subtitle = state.city?.displayName,
            leading = { AuraMark(Modifier.size(30.dp)) },
        ) {
            GlassIconButton(Icons.Rounded.EventAvailable, "日程天气", onOpenCalendar)
        }

        val fresh = state.history.isEmpty() && !state.thinking && state.error == null
        if (fresh) {
            Welcome(
                city = state.city?.name,
                onAsk = viewModel::ask,
                modifier = Modifier.weight(1f).fillMaxWidth(),
            )
        } else {
            LazyColumn(
                Modifier.weight(1f).fillMaxWidth(),
                state = listState,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                items(state.history) { qa ->
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        QuestionBubble(qa.question)
                        AnswerBubble(qa.answer)
                    }
                }
                if (state.thinking) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            state.pendingQuestion?.let { QuestionBubble(it) }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                AuraSpinner(Modifier.size(32.dp))
                                Spacer(Modifier.width(10.dp))
                                Text("正在结合天气数据思考…", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                            }
                        }
                    }
                }
                state.error?.let { error ->
                    item {
                        GlassCard(tint = MaterialTheme.colorScheme.error.copy(alpha = 0.22f)) {
                            Text(error, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
            LazyRow(
                Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(SUGGESTIONS) { suggestion ->
                    Text(
                        suggestion,
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(LocalSky.current.card)
                            .clickable(enabled = !state.thinking) { viewModel.ask(suggestion) }
                            .padding(horizontal = 14.dp, vertical = 9.dp),
                    )
                }
            }
        }

        // 输入行
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextField(
                value = state.input,
                onValueChange = viewModel::onInputChange,
                modifier = Modifier.weight(1f),
                placeholder = { Text("例如：明天几点会停雨？") },
                singleLine = true,
                enabled = !state.thinking,
                shape = CircleShape,
                colors = pillTextFieldColors(),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { viewModel.ask() }),
            )
            Spacer(Modifier.width(10.dp))
            SendButton(
                enabled = !state.thinking && state.input.isNotBlank(),
                onClick = { viewModel.ask() },
            )
        }
    }
}

@Composable
private fun Welcome(city: String?, onAsk: (String) -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(28.dp))
        AuraRing(Modifier.size(168.dp))
        Spacer(Modifier.height(12.dp))
        Text("问问 Aura", style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(4.dp))
        Text(
            if (city != null) "回答基于${city}的实时与预报数据" else "先在天气页选择城市，再来提问",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(24.dp))
        SUGGESTIONS.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { suggestion ->
                    GlassCard(
                        Modifier.weight(1f),
                        onClick = { onAsk(suggestion) },
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 16.dp),
                    ) {
                        Text(suggestion, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}

@Composable
private fun QuestionBubble(text: String) {
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
        Text(
            text,
            style = MaterialTheme.typography.bodyLarge,
            color = AuraDeep,
            modifier = Modifier
                .padding(start = 48.dp)
                .widthIn(min = 48.dp)
                .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 6.dp, bottomStart = 20.dp, bottomEnd = 20.dp))
                .background(Brush.horizontalGradient(listOf(AuraPeriwinkle, AuraLavender)))
                .padding(horizontal = 16.dp, vertical = 10.dp),
        )
    }
}

@Composable
private fun AnswerBubble(text: String) {
    Row(Modifier.fillMaxWidth().padding(end = 16.dp)) {
        AuraMark(Modifier.padding(top = 12.dp).size(26.dp))
        Spacer(Modifier.width(8.dp))
        GlassCard(Modifier.weight(1f)) {
            Text(text, style = MaterialTheme.typography.bodyLarge)
        }
    }
}

@Composable
private fun SendButton(enabled: Boolean, onClick: () -> Unit) {
    val brush = if (enabled) {
        Brush.verticalGradient(listOf(AuraGold, AuraPeach))
    } else {
        Brush.verticalGradient(listOf(LocalSky.current.card, LocalSky.current.card))
    }
    Box(
        Modifier.size(52.dp).clip(CircleShape).background(brush).clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            Icons.Rounded.ArrowUpward,
            contentDescription = "发送",
            tint = if (enabled) AuraDeep else Color.White.copy(alpha = 0.4f),
        )
    }
}
