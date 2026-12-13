package si.jacen.aura.ui

import androidx.activity.ComponentActivity
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Air
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import si.jacen.aura.ui.air.AirScreen
import si.jacen.aura.ui.ask.AskScreen
import si.jacen.aura.ui.brand.AuraMark
import si.jacen.aura.ui.calendar.CalendarInsightScreen
import si.jacen.aura.ui.components.SkyBackground
import si.jacen.aura.ui.components.skyStyleFor
import si.jacen.aura.ui.search.SearchScreen
import si.jacen.aura.ui.settings.SettingsScreen
import si.jacen.aura.ui.theme.TextTertiary
import si.jacen.aura.ui.weather.WeatherScreen
import si.jacen.aura.ui.weather.WeatherViewModel

/** 底部导航目的地；图标为空表示用 Aura 光环。 */
data class TopDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector?,
    val unselectedIcon: ImageVector?,
)

val topDestinations = listOf(
    TopDestination("weather", "天气", Icons.Rounded.WbSunny, Icons.Outlined.WbSunny),
    TopDestination("air", "空气", Icons.Rounded.Air, Icons.Outlined.Air),
    TopDestination("ai", "问 Aura", null, null),
)

object Routes {
    const val WEATHER = "weather"
    const val AIR = "air"
    const val AI = "ai"
    const val SEARCH = "search"
    const val SETTINGS = "settings"
    const val CALENDAR = "calendar"
}

@Composable
fun AuraApp() {
    val navController = rememberNavController()
    val activity = LocalContext.current as ComponentActivity

    // 活动级共享：搜索页选完城市要直接驱动天气页刷新
    val weatherViewModel: WeatherViewModel = hiltViewModel(activity)

    val weatherState by weatherViewModel.uiState.collectAsStateWithLifecycle()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    SkyBackground(skyStyleFor(weatherState.weather)) {
        Scaffold(
            containerColor = Color.Transparent,
            contentColor = Color.White,
            // 状态栏间距由各页面顶栏自己处理，避免重复留白
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            // 底部栏在所有页面恒定显示：若按路由显隐，返回转场时内容区高度会突变，
            // 退出中的页面被瞬间压扁，形成“整页缩小残影”的观感。
            bottomBar = {
                NavigationBar(containerColor = Color(0x80050D26), tonalElevation = 0.dp) {
                    topDestinations.forEach { dest ->
                        val selected = currentRoute == dest.route
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                navController.navigate(dest.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { DestinationIcon(dest, selected) },
                            label = { Text(dest.label) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = Color.White,
                                selectedTextColor = Color.White,
                                indicatorColor = Color(0x26FFFFFF),
                                unselectedIconColor = TextTertiary,
                                unselectedTextColor = TextTertiary,
                            ),
                        )
                    }
                }
            },
        ) { padding ->
            NavHost(
                navController = navController,
                startDestination = Routes.WEATHER,
                modifier = Modifier.padding(padding).consumeWindowInsets(padding),
                // 错峰过渡：旧页先淡出完成，新页再淡入，杜绝两页同屏叠影
                enterTransition = { fadeIn(animationSpec = tween(durationMillis = 200, delayMillis = 100)) },
                exitTransition = { fadeOut(animationSpec = tween(100)) },
                popEnterTransition = { fadeIn(animationSpec = tween(durationMillis = 200, delayMillis = 100)) },
                popExitTransition = { fadeOut(animationSpec = tween(100)) },
            ) {
                composable(Routes.WEATHER) {
                    WeatherScreen(
                        viewModel = weatherViewModel,
                        onNavigateSearch = { navController.navigate(Routes.SEARCH) },
                        onNavigateSettings = { navController.navigate(Routes.SETTINGS) },
                    )
                }
                composable(Routes.AIR) {
                    AirScreen()
                }
                composable(Routes.AI) {
                    AskScreen(onOpenCalendar = { navController.navigate(Routes.CALENDAR) })
                }
                composable(
                    Routes.CALENDAR,
                    enterTransition = { slideInHorizontally(tween(220)) { it / 2 } + fadeIn(tween(220)) },
                    popExitTransition = { slideOutHorizontally(tween(200)) { it / 2 } + fadeOut(tween(120)) },
                ) {
                    CalendarInsightScreen(onBack = { navController.popBackStack() })
                }
                composable(
                    Routes.SEARCH,
                    enterTransition = { slideInHorizontally(tween(220)) { it / 2 } + fadeIn(tween(220)) },
                    popExitTransition = { slideOutHorizontally(tween(200)) { it / 2 } + fadeOut(tween(120)) },
                ) {
                    SearchScreen(
                        onBack = { navController.popBackStack() },
                        onCitySelected = { city ->
                            weatherViewModel.onCitySelected(city)
                            navController.popBackStack()
                        },
                    )
                }
                composable(
                    Routes.SETTINGS,
                    enterTransition = { slideInHorizontally(tween(220)) { it / 2 } + fadeIn(tween(220)) },
                    popExitTransition = { slideOutHorizontally(tween(200)) { it / 2 } + fadeOut(tween(120)) },
                ) {
                    SettingsScreen(onBack = { navController.popBackStack() })
                }
            }
        }
    }
}

@Composable
private fun DestinationIcon(dest: TopDestination, selected: Boolean) {
    // 文字标签已经说明用途，图标不再重复朗读
    val icon = if (selected) dest.selectedIcon else dest.unselectedIcon
    if (icon != null) {
        Icon(icon, contentDescription = null)
    } else {
        AuraMark(Modifier.size(24.dp).clearAndSetSemantics {}, tint = if (selected) null else TextTertiary)
    }
}
