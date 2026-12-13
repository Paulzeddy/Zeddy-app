package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

data class AppThemePreset(
    val mode: Int,
    val name: String,
    val subtitle: String,
    val swatchPrimary: Color,
    val swatchBg: Color
)

object AppThemeCatalog {
    val presets: List<AppThemePreset> = listOf(
        AppThemePreset(1, "Neon Midnight", "Signature obsidian & electric cyan", CatPuzzleCyan, ArcadeMidnight),
        AppThemePreset(3, "Emerald Stadium", "Floodlit turf green & gold accents", Color(0xFF00E096), Color(0xFF061610)),
        AppThemePreset(4, "Royal Gold", "Luxury velvet obsidian & champagne gold", Color(0xFFFFC13B), Color(0xFF100D18)),
        AppThemePreset(5, "Sunset Cyber", "Twilight plum, neon amber & rose", Color(0xFFFF7A3D), Color(0xFF180C1E)),
        AppThemePreset(2, "Light Crisp", "Bright porcelain daylight look", Color(0xFF007EA7), ArcadePorcelain),
        AppThemePreset(0, "System Auto", "Follows Android Dark/Light mode", Color(0xFF38BDF8), Color(0xFF1E293B))
    )
}

private val DarkArcadeColorScheme = darkColorScheme(
    primary = CatPuzzleCyan,
    onPrimary = ArcadeMidnight,
    primaryContainer = Color(0xFF00384D),
    onPrimaryContainer = Color(0xFFB3F2FF),
    secondary = CatArcadeCoral,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF4D1024),
    onSecondaryContainer = Color(0xFFFFD0DC),
    tertiary = CatStrategyGold,
    onTertiary = ArcadeMidnight,
    tertiaryContainer = Color(0xFF4D3300),
    onTertiaryContainer = Color(0xFFFFE5B4),
    background = ArcadeMidnight,
    onBackground = TextPrimaryDark,
    surface = ArcadeSurfaceDark,
    onSurface = TextPrimaryDark,
    surfaceVariant = ArcadeCardDark,
    onSurfaceVariant = TextSecondaryDark,
    surfaceContainerLowest = ArcadeMidnight,
    surfaceContainerLow = ArcadeSurfaceDark,
    surfaceContainer = ArcadeCardDark,
    surfaceContainerHigh = ArcadeElevatedDark,
    surfaceContainerHighest = Color(0xFF2D395F),
    outline = OutlineDark,
    outlineVariant = Color(0xFF222C4A),
    error = DangerRed,
    onError = Color.White
)

private val EmeraldStadiumColorScheme = darkColorScheme(
    primary = Color(0xFF00E096),
    onPrimary = Color(0xFF031A10),
    primaryContainer = Color(0xFF073B27),
    onPrimaryContainer = Color(0xFFA7FFE0),
    secondary = Color(0xFFFFC13B),
    onSecondary = Color(0xFF1F1600),
    secondaryContainer = Color(0xFF423100),
    onSecondaryContainer = Color(0xFFFFE6A8),
    tertiary = Color(0xFF38BDF8),
    onTertiary = Color(0xFF021A26),
    tertiaryContainer = Color(0xFF073247),
    onTertiaryContainer = Color(0xFFBAE6FD),
    background = Color(0xFF061610),
    onBackground = Color(0xFFECFDF5),
    surface = Color(0xFF0B2118),
    onSurface = Color(0xFFECFDF5),
    surfaceVariant = Color(0xFF112D22),
    onSurfaceVariant = Color(0xFF9AC5B2),
    surfaceContainerLowest = Color(0xFF04100B),
    surfaceContainerLow = Color(0xFF0B2118),
    surfaceContainer = Color(0xFF122E23),
    surfaceContainerHigh = Color(0xFF193C2E),
    surfaceContainerHighest = Color(0xFF214D3B),
    outline = Color(0xFF285E48),
    outlineVariant = Color(0xFF183B2D),
    error = DangerRed,
    onError = Color.White
)

private val RoyalGoldColorScheme = darkColorScheme(
    primary = Color(0xFFFFC13B),
    onPrimary = Color(0xFF1D1300),
    primaryContainer = Color(0xFF473300),
    onPrimaryContainer = Color(0xFFFFEAB5),
    secondary = Color(0xFFFF4D6D),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF4D1024),
    onSecondaryContainer = Color(0xFFFFD0DC),
    tertiary = Color(0xFFA855F7),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFF371657),
    onTertiaryContainer = Color(0xFFEBD4FF),
    background = Color(0xFF100D18),
    onBackground = Color(0xFFFAF6EE),
    surface = Color(0xFF181324),
    onSurface = Color(0xFFFAF6EE),
    surfaceVariant = Color(0xFF221C33),
    onSurfaceVariant = Color(0xFFC2B7D6),
    surfaceContainerLowest = Color(0xFF0B0912),
    surfaceContainerLow = Color(0xFF181324),
    surfaceContainer = Color(0xFF231D35),
    surfaceContainerHigh = Color(0xFF2D2645),
    surfaceContainerHighest = Color(0xFF393057),
    outline = Color(0xFF4C3F73),
    outlineVariant = Color(0xFF2E2747),
    error = DangerRed,
    onError = Color.White
)

private val SunsetCyberColorScheme = darkColorScheme(
    primary = Color(0xFFFF7A3D),
    onPrimary = Color(0xFF220A00),
    primaryContainer = Color(0xFF522008),
    onPrimaryContainer = Color(0xFFFFDAC8),
    secondary = Color(0xFFFF3D8B),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF520B2B),
    onSecondaryContainer = Color(0xFFFFCCE2),
    tertiary = Color(0xFF22D3EE),
    onTertiary = Color(0xFF001F26),
    tertiaryContainer = Color(0xFF053844),
    onTertiaryContainer = Color(0xFFCFFAFE),
    background = Color(0xFF180C1E),
    onBackground = Color(0xFFFFF5F7),
    surface = Color(0xFF22122A),
    onSurface = Color(0xFFFFF5F7),
    surfaceVariant = Color(0xFF2E1839),
    onSurfaceVariant = Color(0xFFD1B3DB),
    surfaceContainerLowest = Color(0xFF110815),
    surfaceContainerLow = Color(0xFF22122A),
    surfaceContainer = Color(0xFF2E1938),
    surfaceContainerHigh = Color(0xFF3B2148),
    surfaceContainerHighest = Color(0xFF4A2A5A),
    outline = Color(0xFF633B78),
    outlineVariant = Color(0xFF3E224C),
    error = DangerRed,
    onError = Color.White
)

private val LightArcadeColorScheme = lightColorScheme(
    primary = Color(0xFF007EA7),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD0F4FF),
    onPrimaryContainer = Color(0xFF002A3A),
    secondary = Color(0xFFD91E5B),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFD9E3),
    onSecondaryContainer = Color(0xFF4A0019),
    tertiary = Color(0xFFC47A00),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFECC2),
    onTertiaryContainer = Color(0xFF3E2400),
    background = ArcadePorcelain,
    onBackground = TextPrimaryLight,
    surface = ArcadeSurfaceLight,
    onSurface = TextPrimaryLight,
    surfaceVariant = ArcadeCardLight,
    onSurfaceVariant = TextSecondaryLight,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF7F9FE),
    surfaceContainer = ArcadeCardLight,
    surfaceContainerHigh = Color(0xFFDFE6F5),
    surfaceContainerHighest = Color(0xFFD3DCEE),
    outline = ArcadeOutlineLight,
    outlineVariant = Color(0xFFDCE3F1),
    error = Color(0xFFD92344),
    onError = Color.White
)

val ArcadeShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun MegaArcadeTheme(
    darkThemeMode: Int = 1, // 0=System, 1=Neon Midnight, 2=Light Crisp, 3=Emerald Stadium, 4=Royal Gold, 5=Sunset Cyber
    content: @Composable () -> Unit
) {
    val colorScheme = when (darkThemeMode) {
        1 -> DarkArcadeColorScheme
        2 -> LightArcadeColorScheme
        3 -> EmeraldStadiumColorScheme
        4 -> RoyalGoldColorScheme
        5 -> SunsetCyberColorScheme
        else -> if (isSystemInDarkTheme()) DarkArcadeColorScheme else LightArcadeColorScheme
    }
    MaterialTheme(
        colorScheme = colorScheme,
        typography = ArcadeTypography,
        shapes = ArcadeShapes,
        content = content
    )
}
