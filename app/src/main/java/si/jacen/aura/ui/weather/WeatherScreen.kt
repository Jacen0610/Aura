package si.jacen.aura.ui.weather

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshState
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import si.jacen.aura.ui.brand.AuraMark
import si.jacen.aura.ui.brand.AuraSpinner
import si.jacen.aura.ui.components.ErrorView
import si.jacen.aura.ui.components.GlassIconButton
import si.jacen.aura.ui.components.LoadingView
import si.jacen.aura.ui.components.OfflineBanner
import si.jacen.aura.ui.components.ScreenHeader
import si.jacen.aura.ui.components.SetupCard
import si.jacen.aura.ui.theme.TextTertiary
import si.jacen.aura.ui.weather.components.AuraHero
import si.jacen.aura.ui.weather.components.DailyCard
import si.jacen.aura.ui.weather.components.DetailGrid
import si.jacen.aura.ui.weather.components.HourlyCard
import si.jacen.aura.ui.weather.components.MinutelyDetailSheet
import si.jacen.aura.ui.weather.components.MinutelyRainCard
import si.jacen.aura.ui.weather.components.WarningBanner
import si.jacen.aura.ui.weather.components.WarningDetailSheet
import si.jacen.aura.util.WeatherVisuals

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WeatherScreen(
    viewModel: WeatherViewModel,
    onNavigateSearch: () -> Unit,
    onNavigateSettings: () -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    // 首次打开且无历史城市：按需求直接请求定位权限
    var permissionRequested by rememberSaveable { mutableStateOf(false) }
    var showWarningDetail by remember { mutableStateOf(false) }
    var showMinutelyDetail by remember { mutableStateOf(false) }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        viewModel.onLocationPermission(grants.values.any { it })
    }

    // 必须等已存城市读完再判断，否则冷启动首帧会误触发定位并覆盖手选城市
    LaunchedEffect(state.storedCityRead) {
        if (state.storedCityRead && !permissionRequested && state.city == null) {
            permissionRequested = true
            val fine = ContextCompat.checkSelfPermission(
                context, Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
            val coarse = ContextCompat.checkSelfPermission(
                context, Manifest.permission.ACCESS_COARSE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
            if (fine || coarse) {
                viewModel.onLocationPermission(true)
            } else {
                permissionLauncher.launch(
                    arrayOf(
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION,
                    )
                )
            }
        }
    }

    val pullState = rememberPullToRefreshState()

    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        val observed = WeatherVisuals.shortTime(state.weather?.current?.observedAt ?: "")
        ScreenHeader(
            title = state.city?.displayName ?: "Aura",
            subtitle = if (observed.isBlank()) "Aura · 感知身边的天气" else "Aura · 数据时间 $observed",
            leading = { AuraMark(Modifier.size(30.dp)) },
            onTitleClick = onNavigateSearch,
        ) {
            GlassIconButton(Icons.Rounded.Search, "搜索城市", onNavigateSearch)
            GlassIconButton(Icons.Rounded.Settings, "设置", onNavigateSettings)
        }

        PullToRefreshBox(
            isRefreshing = state.refreshing,
            onRefresh = viewModel::refresh,
            state = pullState,
            modifier = Modifier.fillMaxSize(),
            indicator = { AuraRefreshIndicator(pullState, state.refreshing, Modifier.align(Alignment.TopCenter)) },
        ) {
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                when {
                    state.initialLoading -> LoadingView(Modifier.fillMaxWidth(), "获取天气中…")
                    // 无城市且尚未落定（定位中/权限流转中）显示加载态，不闪错误页
                    state.city == null && !state.needsSetup ->
                        LoadingView(
                            Modifier.fillMaxWidth(),
                            if (state.locating) "正在定位…" else "准备中…",
                        )
                    state.needsSetup -> Column(
                        Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        state.error?.let { ErrorNote(it) }
                        SetupCard(
                            locating = state.locating,
                            onUseLocation = {
                                permissionLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                        Manifest.permission.ACCESS_COARSE_LOCATION,
                                    )
                                )
                            },
                            onSearchCity = onNavigateSearch,
                        )
                    }
                    state.weather == null -> ErrorView(
                        message = state.error ?: "暂无数据",
                        onRetry = viewModel::retry,
                    )
                    else -> {
                        val weather = state.weather
                        if (weather != null) {
                            val today = weather.daily.firstOrNull()
                            state.warning?.let {
                                WarningBanner(warning = it, onClick = { showWarningDetail = true })
                            }
                            if (state.isOfflineData) OfflineBanner(Modifier.fillMaxWidth())
                            state.error?.let { ErrorNote(it) }
                            AuraHero(
                                current = weather.current,
                                today = today,
                                unit = state.unit,
                                modifier = Modifier.align(Alignment.CenterHorizontally),
                            )
                            state.minutely?.let {
                                MinutelyRainCard(minutely = it, onClick = { showMinutelyDetail = true })
                            }
                            HourlyCard(weather.current, weather.hourly, state.unit)
                            DailyCard(weather.current, weather.daily, state.unit)
                            DetailGrid(weather.current, today, state.unit)
                            DataCredit()
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
        }
    }

    if (showWarningDetail && state.warning != null) {
        WarningDetailSheet(warning = state.warning!!, onDismiss = { showWarningDetail = false })
    }

    if (showMinutelyDetail && state.minutely != null) {
        MinutelyDetailSheet(minutely = state.minutely!!, onDismiss = { showMinutelyDetail = false })
    }
}

@Composable
private fun ErrorNote(message: String) {
    Text(
        message,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.error,
        modifier = Modifier.padding(horizontal = 4.dp),
    )
}

/** 下拉刷新指示器：拉动时光环随之转动，刷新中持续旋转。 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuraRefreshIndicator(state: PullToRefreshState, refreshing: Boolean, modifier: Modifier = Modifier) {
    val fraction = if (refreshing) 1f else state.distanceFraction.coerceIn(0f, 1.3f)
    if (fraction <= 0f) return
    val indicator = modifier.offset(y = (fraction * 52).dp - 40.dp).size(36.dp)
    if (refreshing) {
        AuraSpinner(indicator)
    } else {
        AuraMark(indicator.graphicsLayer { rotationZ = fraction * 270f; alpha = fraction.coerceAtMost(1f) })
    }
}

@Composable
private fun DataCredit() {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AuraMark(Modifier.size(14.dp), tint = TextTertiary)
        Spacer(Modifier.width(6.dp))
        Text("Aura · 数据来源：和风天气", style = MaterialTheme.typography.labelSmall, color = TextTertiary)
    }
}
