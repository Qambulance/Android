package com.qambulance.androidapp.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.qambulance.androidapp.AppStrings

enum class AppThemeSetting(
    val title: String,
    val subtitle: String,
    val isDarkVariant: Boolean?,
) {
    SYSTEM(
        title = AppStrings.syncToSystem,
        subtitle = AppStrings.syncToSystemDescription,
        isDarkVariant = null,
    ),
    LIGHT_ISLANDS(
        title = AppStrings.lightIslands,
        subtitle = AppStrings.lightIslandsDescription,
        isDarkVariant = false,
    ),
    AMBER_SUNRISE(
        title = AppStrings.amberSunrise,
        subtitle = AppStrings.amberSunriseDescription,
        isDarkVariant = false,
    ),
    DARK_ISLANDS(
        title = AppStrings.darkIslands,
        subtitle = AppStrings.darkIslandsDescription,
        isDarkVariant = true,
    ),
    CYBER_EMERGENCY(
        title = AppStrings.cyberEmergency,
        subtitle = AppStrings.cyberEmergencyDescription,
        isDarkVariant = true,
    ),
    ECLIPSE_STEALTH(
        title = AppStrings.eclipseStealth,
        subtitle = AppStrings.eclipseStealthDescription,
        isDarkVariant = true,
    ),
    ARCTIC_RESPONSE(
        title = AppStrings.arcticResponse,
        subtitle = AppStrings.arcticResponseDescription,
        isDarkVariant = false,
    ),
    FOREST_RESOLVE(
        title = AppStrings.forestResolve,
        subtitle = AppStrings.forestResolveDescription,
        isDarkVariant = true,
    ),
    ROSE_ALERT(
        title = AppStrings.roseAlert,
        subtitle = AppStrings.roseAlertDescription,
        isDarkVariant = false,
    ),
    MIDNIGHT_AMBER(
        title = AppStrings.midnightAmber,
        subtitle = AppStrings.midnightAmberDescription,
        isDarkVariant = true,
    ),
}

data class AppThemePalette(
    val themeSetting: AppThemeSetting,
    val isDark: Boolean,
    val primary: Color,
    val secondary: Color,
    val accent: Color,
    val background: Color,
    val surface: Color,
    val cardBackground: Color,
    val cardBorder: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val mapBackground: Color,
    val mapGridColor: Color,
    val mapRingColor: Color,
    val buttonGradientStart: Color,
    val buttonGradientEnd: Color,
    val haloColor: Color,
    val chipBackground: Color,
)

fun resolvePalette(
    selectedTheme: AppThemeSetting,
    isSystemDark: Boolean,
): AppThemePalette {
    val effectiveTheme =
        when (selectedTheme) {
            AppThemeSetting.SYSTEM -> if (isSystemDark) AppThemeSetting.DARK_ISLANDS else AppThemeSetting.LIGHT_ISLANDS
            else -> selectedTheme
        }

    return when (effectiveTheme) {
        AppThemeSetting.LIGHT_ISLANDS, AppThemeSetting.SYSTEM ->
            AppThemePalette(
                themeSetting = selectedTheme,
                isDark = false,
                primary = LightIslandsPrimary,
                secondary = LightIslandsSecondary,
                accent = LightIslandsAccent,
                background = LightIslandsBg,
                surface = LightIslandsSurface,
                cardBackground = LightIslandsCard,
                cardBorder = Color(0xFFE0EBF2),
                textPrimary = LightIslandsTextPrimary,
                textSecondary = LightIslandsTextSecondary,
                mapBackground = LightIslandsMapBg,
                mapGridColor = LightIslandsMapGrid,
                mapRingColor = LightIslandsMapRing,
                buttonGradientStart = EmergencyRed,
                buttonGradientEnd = EmergencyRedDark,
                haloColor = EmergencyRed.copy(alpha = 0.2f),
                chipBackground = Color(0xFFE8F1F5),
            )

        AppThemeSetting.AMBER_SUNRISE ->
            AppThemePalette(
                themeSetting = selectedTheme,
                isDark = false,
                primary = AmberSunrisePrimary,
                secondary = AmberSunriseSecondary,
                accent = AmberSunriseAccent,
                background = AmberSunriseBg,
                surface = AmberSunriseSurface,
                cardBackground = AmberSunriseCard,
                cardBorder = Color(0xFFEFE6D8),
                textPrimary = AmberSunriseTextPrimary,
                textSecondary = AmberSunriseTextSecondary,
                mapBackground = AmberSunriseMapBg,
                mapGridColor = AmberSunriseMapGrid,
                mapRingColor = AmberSunriseMapRing,
                buttonGradientStart = Color(0xFFFF3D00),
                buttonGradientEnd = Color(0xFFDD2C00),
                haloColor = Color(0xFFFF6F00).copy(alpha = 0.22f),
                chipBackground = Color(0xFFF7EEDF),
            )

        AppThemeSetting.DARK_ISLANDS ->
            AppThemePalette(
                themeSetting = selectedTheme,
                isDark = true,
                primary = DarkIslandsPrimary,
                secondary = DarkIslandsSecondary,
                accent = DarkIslandsAccent,
                background = DarkIslandsBg,
                surface = DarkIslandsSurface,
                cardBackground = DarkIslandsCard,
                cardBorder = Color(0xFF1B2D42),
                textPrimary = DarkIslandsTextPrimary,
                textSecondary = DarkIslandsTextSecondary,
                mapBackground = DarkIslandsMapBg,
                mapGridColor = DarkIslandsMapGrid,
                mapRingColor = DarkIslandsMapRing,
                buttonGradientStart = Color(0xFFFF5722),
                buttonGradientEnd = Color(0xFFBF360C),
                haloColor = DarkIslandsPrimary.copy(alpha = 0.25f),
                chipBackground = Color(0xFF132233),
            )

        AppThemeSetting.CYBER_EMERGENCY ->
            AppThemePalette(
                themeSetting = selectedTheme,
                isDark = true,
                primary = CyberEmergencyPrimary,
                secondary = CyberEmergencySecondary,
                accent = CyberEmergencyAccent,
                background = CyberEmergencyBg,
                surface = CyberEmergencySurface,
                cardBackground = CyberEmergencyCard,
                cardBorder = Color(0xFF282F40),
                textPrimary = CyberEmergencyTextPrimary,
                textSecondary = CyberEmergencyTextSecondary,
                mapBackground = CyberEmergencyMapBg,
                mapGridColor = CyberEmergencyMapGrid,
                mapRingColor = CyberEmergencyMapRing,
                buttonGradientStart = Color(0xFFFF1744),
                buttonGradientEnd = Color(0xFF880E4F),
                haloColor = Color(0xFFFF1744).copy(alpha = 0.3f),
                chipBackground = Color(0xFF1E2230),
            )

        AppThemeSetting.ECLIPSE_STEALTH ->
            AppThemePalette(
                themeSetting = selectedTheme,
                isDark = true,
                primary = EclipseStealthPrimary,
                secondary = EclipseStealthSecondary,
                accent = EclipseStealthAccent,
                background = EclipseStealthBg,
                surface = EclipseStealthSurface,
                cardBackground = EclipseStealthCard,
                cardBorder = Color(0xFF2E333D),
                textPrimary = EclipseStealthTextPrimary,
                textSecondary = EclipseStealthTextSecondary,
                mapBackground = EclipseStealthMapBg,
                mapGridColor = EclipseStealthMapGrid,
                mapRingColor = EclipseStealthMapRing,
                buttonGradientStart = Color(0xFFFF9100),
                buttonGradientEnd = Color(0xFFE65100),
                haloColor = EclipseStealthPrimary.copy(alpha = 0.25f),
                chipBackground = Color(0xFF272B35),
            )

        AppThemeSetting.ARCTIC_RESPONSE ->
            AppThemePalette(
                themeSetting = selectedTheme,
                isDark = false,
                primary = ArcticResponsePrimary,
                secondary = ArcticResponseSecondary,
                accent = ArcticResponseAccent,
                background = ArcticResponseBg,
                surface = ArcticResponseSurface,
                cardBackground = ArcticResponseSurface,
                cardBorder = Color(0xFFD8E5EF),
                textPrimary = ArcticResponseTextPrimary,
                textSecondary = ArcticResponseTextSecondary,
                mapBackground = ArcticResponseMapBg,
                mapGridColor = ArcticResponseMapGrid,
                mapRingColor = ArcticResponsePrimary,
                buttonGradientStart = Color(0xFFE53935),
                buttonGradientEnd = Color(0xFFB71C1C),
                haloColor = ArcticResponseAccent.copy(alpha = 0.2f),
                chipBackground = Color(0xFFE8F1F7),
            )

        AppThemeSetting.FOREST_RESOLVE ->
            AppThemePalette(
                themeSetting = selectedTheme,
                isDark = true,
                primary = ForestResolvePrimary,
                secondary = ForestResolveSecondary,
                accent = ForestResolveAccent,
                background = ForestResolveBg,
                surface = ForestResolveSurface,
                cardBackground = Color(0xFF1A2B21),
                cardBorder = Color(0xFF2A4032),
                textPrimary = ForestResolveTextPrimary,
                textSecondary = ForestResolveTextSecondary,
                mapBackground = ForestResolveMapBg,
                mapGridColor = ForestResolveMapGrid,
                mapRingColor = ForestResolvePrimary,
                buttonGradientStart = Color(0xFFE65345),
                buttonGradientEnd = Color(0xFFAD302A),
                haloColor = ForestResolvePrimary.copy(alpha = 0.22f),
                chipBackground = Color(0xFF20352A),
            )

        AppThemeSetting.ROSE_ALERT ->
            AppThemePalette(
                themeSetting = selectedTheme,
                isDark = false,
                primary = RoseAlertPrimary,
                secondary = RoseAlertSecondary,
                accent = RoseAlertAccent,
                background = RoseAlertBg,
                surface = RoseAlertSurface,
                cardBackground = RoseAlertSurface,
                cardBorder = Color(0xFFF0D9E1),
                textPrimary = RoseAlertTextPrimary,
                textSecondary = RoseAlertTextSecondary,
                mapBackground = RoseAlertMapBg,
                mapGridColor = RoseAlertMapGrid,
                mapRingColor = RoseAlertPrimary,
                buttonGradientStart = Color(0xFFD32F2F),
                buttonGradientEnd = Color(0xFF9E1B32),
                haloColor = RoseAlertAccent.copy(alpha = 0.18f),
                chipBackground = Color(0xFFF7E6EB),
            )

        AppThemeSetting.MIDNIGHT_AMBER ->
            AppThemePalette(
                themeSetting = selectedTheme,
                isDark = true,
                primary = MidnightAmberPrimary,
                secondary = MidnightAmberSecondary,
                accent = MidnightAmberAccent,
                background = MidnightAmberBg,
                surface = MidnightAmberSurface,
                cardBackground = Color(0xFF202D3F),
                cardBorder = Color(0xFF33435A),
                textPrimary = MidnightAmberTextPrimary,
                textSecondary = MidnightAmberTextSecondary,
                mapBackground = MidnightAmberMapBg,
                mapGridColor = MidnightAmberMapGrid,
                mapRingColor = MidnightAmberPrimary,
                buttonGradientStart = Color(0xFFE84B43),
                buttonGradientEnd = Color(0xFFAE262E),
                haloColor = MidnightAmberPrimary.copy(alpha = 0.22f),
                chipBackground = Color(0xFF29364A),
            )
    }
}

val LocalAppThemePalette =
    staticCompositionLocalOf {
        resolvePalette(AppThemeSetting.SYSTEM, false)
    }

object AppTheme {
    val colors: AppThemePalette
        @Composable
        @ReadOnlyComposable
        get() = LocalAppThemePalette.current
}

@Composable
fun AndroidAppTheme(
    themeSetting: AppThemeSetting = AppThemeSetting.SYSTEM,
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val palette = resolvePalette(themeSetting, darkTheme)

    val materialColorScheme =
        if (palette.isDark) {
            darkColorScheme(
                primary = palette.primary,
                secondary = palette.secondary,
                tertiary = palette.accent,
                background = palette.background,
                surface = palette.surface,
                onPrimary = contentColorFor(palette.primary),
                onSecondary = contentColorFor(palette.secondary),
                onTertiary = contentColorFor(palette.accent),
                onBackground = palette.textPrimary,
                onSurface = palette.textPrimary,
            )
        } else {
            lightColorScheme(
                primary = palette.primary,
                secondary = palette.secondary,
                tertiary = palette.accent,
                background = palette.background,
                surface = palette.surface,
                onPrimary = contentColorFor(palette.primary),
                onSecondary = contentColorFor(palette.secondary),
                onTertiary = contentColorFor(palette.accent),
                onBackground = palette.textPrimary,
                onSurface = palette.textPrimary,
            )
        }

    CompositionLocalProvider(LocalAppThemePalette provides palette) {
        MaterialTheme(
            colorScheme = materialColorScheme,
            typography = Typography,
            content = content,
        )
    }
}

private fun contentColorFor(background: Color): Color = if (background.luminance() > 0.179f) Color.Black else Color.White
