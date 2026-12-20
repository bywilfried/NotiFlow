package co.adityarajput.notifilter.views

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import co.adityarajput.notifilter.R

enum class Brightness(val icon: Int, val description: Int) {
    LIGHT(R.drawable.light_mode, R.string.light),
    SYSTEM(R.drawable.brightness_medium, R.string.system),
    DARK(R.drawable.dark_mode, R.string.dark),
}

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF5948B5),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE7DFFF),
    onPrimaryContainer = Color(0xFF21105D),
    secondary = Color(0xFF276443),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFC0EED0),
    onSecondaryContainer = Color(0xFF092F1A),
    tertiary = Color(0xFF904A49),
    onTertiary = Color.White,
    error = Color(0xFFBA1A1A),
    background = Color(0xFFF9F7FC),
    onBackground = Color(0xFF1C1B22),
    surface = Color(0xFFF9F7FC),
    onSurface = Color(0xFF1C1B22),
    surfaceVariant = Color(0xFFE8E3ED),
    onSurfaceVariant = Color(0xFF494550),
    surfaceContainerLow = Color(0xFFF3EFF7),
    surfaceContainer = Color(0xFFEEEAF3),
    surfaceContainerHigh = Color(0xFFE8E4ED),
    surfaceContainerHighest = Color(0xFFE2DEE7),
    outline = Color(0xFF79747F),
    outlineVariant = Color(0xFFCCC5D2),
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFFCABEFF),
    onPrimary = Color(0xFF302178),
    primaryContainer = Color(0xFF453596),
    onPrimaryContainer = Color(0xFFE7DFFF),
    secondary = Color(0xFF9AD9B1),
    onSecondary = Color(0xFF00391F),
    secondaryContainer = Color(0xFF145133),
    onSecondaryContainer = Color(0xFFC0EED0),
    tertiary = Color(0xFFFFB4AB),
    onTertiary = Color(0xFF561E1D),
    error = Color(0xFFFFB4AB),
    background = Color(0xFF15141B),
    onBackground = Color(0xFFE7E1EC),
    surface = Color(0xFF15141B),
    onSurface = Color(0xFFE7E1EC),
    surfaceVariant = Color(0xFF494550),
    onSurfaceVariant = Color(0xFFCCC5D2),
    surfaceContainerLow = Color(0xFF1E1C25),
    surfaceContainer = Color(0xFF22202A),
    surfaceContainerHigh = Color(0xFF2D2A35),
    surfaceContainerHighest = Color(0xFF383540),
    outline = Color(0xFF96909E),
    outlineVariant = Color(0xFF494550),
)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

private val AppTypography = Typography()

data class AppColors(val warning: Color) {
    companion object {
        val Light = AppColors(warning = Color(0xFF8C4F28))
        val Dark = AppColors(warning = Color(0xFFFFAD7D))
    }
}

private val LocalAppColors = compositionLocalOf { AppColors.Dark }

object AppTheme {
    val colors: AppColors
        @Composable
        get() = LocalAppColors.current
}

@Composable
fun Theme(
    brightness: Brightness = Brightness.SYSTEM,
    dynamicColors: Boolean = false,
    content: @Composable () -> Unit,
) {
    val isLightTheme =
        brightness == Brightness.LIGHT || (brightness == Brightness.SYSTEM && !isSystemInDarkTheme())

    val context = LocalContext.current
    val fallback = if (isLightTheme) LightColorScheme else DarkColorScheme
    val colors = if (dynamicColors && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val systemColors = if (isLightTheme) dynamicLightColorScheme(context) else dynamicDarkColorScheme(context)
        // Keep semantic success and destructive colors consistent across wallpaper palettes.
        systemColors.copy(
            secondary = fallback.secondary,
            onSecondary = fallback.onSecondary,
            secondaryContainer = fallback.secondaryContainer,
            onSecondaryContainer = fallback.onSecondaryContainer,
            tertiary = fallback.tertiary,
            onTertiary = fallback.onTertiary,
        )
    } else fallback

    CompositionLocalProvider(LocalAppColors provides if (isLightTheme) AppColors.Light else AppColors.Dark) {
        MaterialTheme(
            colorScheme = colors,
            shapes = AppShapes,
            typography = AppTypography,
            content = content,
        )
    }
}
