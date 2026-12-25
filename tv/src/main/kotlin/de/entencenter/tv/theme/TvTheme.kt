package de.entencenter.tv.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.ColorScheme
import androidx.tv.material3.Shapes
import androidx.tv.material3.Surface
import androidx.tv.material3.TvMaterialTheme
import androidx.tv.material3.Typography
import de.entencenter.core.R

val TvTypography = Typography(
    displayLarge = TextStyle(fontSize = 32.sp, fontWeight = FontWeight.Bold),
    displayMedium = TextStyle(fontSize = 28.sp, fontWeight = FontWeight.Bold),
    displaySmall = TextStyle(fontSize = 24.sp, fontWeight = FontWeight.Bold),
    headlineLarge = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.Bold),
    headlineMedium = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.SemiBold),
    headlineSmall = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.SemiBold),
    titleLarge = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.Bold),
    titleMedium = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Medium),
    titleSmall = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Medium),
    bodyLarge = TextStyle(fontSize = 16.sp),
    bodyMedium = TextStyle(fontSize = 14.sp),
    bodySmall = TextStyle(fontSize = 12.sp),
    labelLarge = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Medium),
    labelMedium = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Medium),
    labelSmall = TextStyle(fontSize = 10.sp, fontWeight = FontWeight.Medium),
)

val TvShapes = Shapes(
    small = RoundedCornerShape(4.dp),
    medium = RoundedCornerShape(8.dp),
    large = RoundedCornerShape(12.dp)
)

@Composable
fun TvTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) darkColorScheme() else lightColorScheme()

    TvMaterialTheme(
        colorScheme = colorScheme,
        typography = TvTypography,
        shapes = TvShapes,
        content = {
            Surface(
                color = colorScheme.background,
                modifier = Modifier.fillMaxSize(),
                content = content
            )
        }
    )
}

@Composable
fun EntenCenterTvTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    TvTheme(darkTheme = darkTheme, content = content)
}

@Composable
private fun lightColorScheme(): ColorScheme {
    return ColorScheme(
        primary = colorResource(R.color.color_primary),
        onPrimary = colorResource(R.color.color_on_primary),
        primaryContainer = colorResource(R.color.color_primary_container),
        onPrimaryContainer = colorResource(R.color.color_on_primary_container),
        secondary = colorResource(R.color.color_secondary),
        onSecondary = colorResource(R.color.color_on_secondary),
        secondaryContainer = colorResource(R.color.color_secondary_container),
        onSecondaryContainer = colorResource(R.color.color_on_secondary_container),
        tertiary = colorResource(R.color.color_tertiary),
        onTertiary = colorResource(R.color.color_on_tertiary),
        tertiaryContainer = colorResource(R.color.color_tertiary_container),
        onTertiaryContainer = colorResource(R.color.color_on_tertiary_container),
        error = colorResource(R.color.color_error),
        onError = colorResource(R.color.color_on_error),
        errorContainer = colorResource(R.color.color_error_container),
        onErrorContainer = colorResource(R.color.color_on_error_container),
        background = colorResource(R.color.color_background),
        onBackground = colorResource(R.color.color_on_background),
        surface = colorResource(R.color.color_surface),
        onSurface = colorResource(R.color.color_on_surface),
        surfaceVariant = colorResource(R.color.color_surface_container_high),
        onSurfaceVariant = colorResource(R.color.color_on_surface),
        inverseSurface = colorResource(R.color.color_inverse_surface),
        inverseOnSurface = colorResource(R.color.color_inverse_on_surface),
        inversePrimary = colorResource(R.color.color_inverse_primary),
        border = colorResource(R.color.color_outline),
        borderVariant = colorResource(R.color.color_outline_variant),
        scrim = colorResource(R.color.color_scrim),
    )
}

@Composable
private fun darkColorScheme(): ColorScheme {
    return ColorScheme(
        primary = Color(0xFFBB86FC),
        onPrimary = Color(0xFF000000),
        primaryContainer = Color(0xFF3700B3),
        onPrimaryContainer = Color(0xFF000000),
        secondary = Color(0xFF03DAC6),
        onSecondary = Color(0xFF000000),
        secondaryContainer = Color(0xFF018786),
        onSecondaryContainer = Color(0xFF000000),
        tertiary = Color(0xFFCF6679),
        onTertiary = Color(0xFF000000),
        tertiaryContainer = Color(0xFFB3394D),
        onTertiaryContainer = Color(0xFF000000),
        error = Color(0xFFCF6679),
        onError = Color(0xFF000000),
        errorContainer = Color(0xFFB3394D),
        onErrorContainer = Color(0xFF000000),
        background = Color(0xFF121212),
        onBackground = Color(0xFFFFFFFF),
        surface = Color(0xFF121212),
        onSurface = Color(0xFFFFFFFF),
        surfaceVariant = Color(0xFF1E1E1E),
        onSurfaceVariant = Color(0xFFE0E0E0),
        inverseSurface = Color(0xFF121212),
        inverseOnSurface = Color(0xFFFFFFFF),
        inversePrimary = Color(0xFFBB86FC),
        border = Color(0xFF333333),
        borderVariant = Color(0xFF444444),
        scrim = Color(0xCC000000),
    )
}
