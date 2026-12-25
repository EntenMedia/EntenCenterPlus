package de.entencenter.mobile.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.entencenter.core.R

val MobileTypography = Typography(
    displayLarge = TextStyle(fontSize = 57.sp, fontWeight = FontWeight.Bold),
    displayMedium = TextStyle(fontSize = 45.sp, fontWeight = FontWeight.Bold),
    displaySmall = TextStyle(fontSize = 36.sp, fontWeight = FontWeight.Bold),
    headlineLarge = TextStyle(fontSize = 32.sp, fontWeight = FontWeight.Bold),
    headlineMedium = TextStyle(fontSize = 28.sp, fontWeight = FontWeight.Bold),
    headlineSmall = TextStyle(fontSize = 24.sp, fontWeight = FontWeight.Bold),
    titleLarge = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.Medium),
    titleMedium = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Medium),
    titleSmall = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Medium),
    bodyLarge = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Normal),
    bodyMedium = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Normal),
    bodySmall = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Normal),
    labelLarge = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Medium),
    labelMedium = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Medium),
    labelSmall = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Medium),
)

val MobileShapes = Shapes(
    small = RoundedCornerShape(4.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(24.dp),
)

@Composable
fun MobileTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) {
        darkColorScheme(
            primary = colorResource(id = R.color.color_dark_primary),
            onPrimary = colorResource(id = R.color.color_dark_on_primary),
            primaryContainer = colorResource(id = R.color.color_dark_primary_container),
            onPrimaryContainer = colorResource(id = R.color.color_dark_on_primary_container),
            secondary = colorResource(id = R.color.color_dark_secondary),
            onSecondary = colorResource(id = R.color.color_dark_on_secondary),
            secondaryContainer = colorResource(id = R.color.color_dark_secondary_container),
            onSecondaryContainer = colorResource(id = R.color.color_dark_on_secondary_container),
            tertiary = colorResource(id = R.color.color_dark_tertiary),
            onTertiary = colorResource(id = R.color.color_dark_on_tertiary),
            tertiaryContainer = colorResource(id = R.color.color_dark_tertiary_container),
            onTertiaryContainer = colorResource(id = R.color.color_dark_on_tertiary_container),
            error = colorResource(id = R.color.color_error),
            onError = colorResource(id = R.color.color_on_error),
            errorContainer = colorResource(id = R.color.color_dark_error_container),
            onErrorContainer = colorResource(id = R.color.color_dark_on_error_container),
            background = colorResource(id = R.color.color_dark_background),
            onBackground = colorResource(id = R.color.color_dark_on_background),
            surface = colorResource(id = R.color.color_dark_surface),
            onSurface = colorResource(id = R.color.color_dark_on_surface),
            surfaceContainerLowest = colorResource(id = R.color.color_dark_surface_container_lowest),
            surfaceContainerLow = colorResource(id = R.color.color_dark_surface_container_low),
            surfaceContainer = colorResource(id = R.color.color_dark_surface_container),
            surfaceContainerHigh = colorResource(id = R.color.color_dark_surface_container_high),
            surfaceContainerHighest = colorResource(id = R.color.color_dark_surface_container_highest),
            surfaceTint = colorResource(id = R.color.color_dark_primary),
            outline = colorResource(id = R.color.color_dark_outline),
            outlineVariant = colorResource(id = R.color.color_dark_outline_variant),
            scrim = colorResource(id = R.color.color_dark_scrim),
            inverseSurface = colorResource(id = R.color.color_dark_inverse_surface),
            inverseOnSurface = colorResource(id = R.color.color_dark_inverse_on_surface),
            inversePrimary = colorResource(id = R.color.color_dark_inverse_primary),
        )
    } else {
        lightColorScheme(
            primary = colorResource(id = R.color.color_primary),
            onPrimary = colorResource(id = R.color.color_on_primary),
            primaryContainer = colorResource(id = R.color.color_primary_container),
            onPrimaryContainer = colorResource(id = R.color.color_on_primary_container),
            secondary = colorResource(id = R.color.color_secondary),
            onSecondary = colorResource(id = R.color.color_on_secondary),
            secondaryContainer = colorResource(id = R.color.color_secondary_container),
            onSecondaryContainer = colorResource(id = R.color.color_on_secondary_container),
            tertiary = colorResource(id = R.color.color_tertiary),
            onTertiary = colorResource(id = R.color.color_on_tertiary),
            tertiaryContainer = colorResource(id = R.color.color_tertiary_container),
            onTertiaryContainer = colorResource(id = R.color.color_on_tertiary_container),
            error = colorResource(id = R.color.color_error),
            onError = colorResource(id = R.color.color_on_error),
            errorContainer = colorResource(id = R.color.color_error_container),
            onErrorContainer = colorResource(id = R.color.color_on_error_container),
            background = colorResource(id = R.color.color_background),
            onBackground = colorResource(id = R.color.color_on_background),
            surface = colorResource(id = R.color.color_surface),
            onSurface = colorResource(id = R.color.color_on_surface),
            surfaceContainerLowest = colorResource(id = R.color.color_surface_container_lowest),
            surfaceContainerLow = colorResource(id = R.color.color_surface_container_low),
            surfaceContainer = colorResource(id = R.color.color_surface_container),
            surfaceContainerHigh = colorResource(id = R.color.color_surface_container_high),
            surfaceContainerHighest = colorResource(id = R.color.color_surface_container_highest),
            surfaceTint = colorResource(id = R.color.color_primary),
            outline = colorResource(id = R.color.color_outline),
            outlineVariant = colorResource(id = R.color.color_outline_variant),
            scrim = colorResource(id = R.color.color_scrim),
            inverseSurface = colorResource(id = R.color.color_inverse_surface),
            inverseOnSurface = colorResource(id = R.color.color_inverse_on_surface),
            inversePrimary = colorResource(id = R.color.color_inverse_primary),
        )
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = MobileTypography,
        shapes = MobileShapes,
        content = content
    )
}
