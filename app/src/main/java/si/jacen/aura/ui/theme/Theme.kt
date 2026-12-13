package si.jacen.aura.ui.theme

import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color

/**
 * 全 App 画在“天空”上，内容恒为浅色文字，因此只有一套深色方案：
 * 不跟随系统取色与深浅色，保证品牌观感在各家 ROM 上一致。
 */
private val AuraColorScheme = darkColorScheme(
    primary = AuraGold,
    onPrimary = AuraDeep,
    primaryContainer = Color(0xFF2C3C80),
    onPrimaryContainer = Color.White,
    secondary = AuraPeriwinkle,
    onSecondary = AuraDeep,
    secondaryContainer = Color(0xFF35427F),
    onSecondaryContainer = Color.White,
    tertiary = AuraLavender,
    onTertiary = AuraDeep,
    background = AuraDeep,
    onBackground = Color.White,
    surface = Color(0xFF111C45),
    onSurface = Color.White,
    surfaceVariant = Color(0xFF243060),
    onSurfaceVariant = Color(0xFFC3CBEA),
    surfaceContainerLowest = Color(0xFF0A1438),
    surfaceContainerLow = Color(0xFF101B44),
    surfaceContainer = Color(0xFF15214D),
    surfaceContainerHigh = Color(0xFF1B2857),
    surfaceContainerHighest = Color(0xFF233163),
    outline = Color(0xFF8B95C0),
    outlineVariant = Color(0x33FFFFFF),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
)

@Composable
fun AuraTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = AuraColorScheme, typography = Typography) {
        CompositionLocalProvider(LocalContentColor provides Color.White, content = content)
    }
}
