package site.resortpro.android.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider

/*
 * Material 3 scheme mapped from the ResortPro Mobile tokens in Color.kt.
 *
 * The mapping, so it is not guesswork at the call site:
 *   primary / onPrimary          brand-fill / on-brand-fill   filled buttons, FAB
 *   primaryContainer             brand-soft                   selected chip, active cell
 *   secondary / secondaryContainer  gold-ink / warning-soft    tier and rating badges
 *   tertiary / tertiaryContainer    info / info-soft           neutral information
 *   background / onBackground    canvas / ink                 the screen behind content
 *   surface / onSurface          surface / ink                cards, bars, sheets
 *   surfaceVariant               surface-sunken               wells inside a card
 *   onSurfaceVariant             ink-muted                    second lines
 *   surfaceContainerHigh         surface-raised               sheets, menus, toasts
 *   outline / outlineVariant     ink-faint / hairline         control edges
 *   error / errorContainer       danger / danger-soft         failures, destructive
 *   inverseSurface               brand-deep                   dark hero blocks
 *
 * Material 3 has no slot for success, warning or the pressed brand. Those are
 * available through ResortProDesign.colors, selected for the current theme.
 */

private val LightColors = lightColorScheme(
    primary = BrandLight,
    onPrimary = OnBrandFillLight,
    primaryContainer = BrandSoftLight,
    onPrimaryContainer = BrandLight,
    secondary = GoldInkLight,
    onSecondary = OnBrandFillLight,
    secondaryContainer = WarningSoftLight,
    onSecondaryContainer = GoldInkLight,
    tertiary = InfoLight,
    onTertiary = OnBrandFillLight,
    tertiaryContainer = InfoSoftLight,
    onTertiaryContainer = InfoLight,
    background = CanvasLight,
    onBackground = InkLight,
    surface = SurfaceLight,
    onSurface = InkLight,
    surfaceVariant = SurfaceSunkenLight,
    onSurfaceVariant = InkMutedLight,
    surfaceContainerHigh = SurfaceRaisedLight,
    outline = InkFaintLight,
    outlineVariant = HairlineLight,
    error = DangerLight,
    onError = OnBrandFillLight,
    errorContainer = DangerSoftLight,
    onErrorContainer = DangerLight,
    scrim = ScrimLight,
    inverseSurface = BrandDeep,
    inverseOnSurface = OnBrandFillLight,
)

private val DarkColors = darkColorScheme(
    primary = BrandDark,
    onPrimary = OnBrandFillDark,
    primaryContainer = BrandSoftDark,
    onPrimaryContainer = BrandDark,
    secondary = GoldInkDark,
    onSecondary = OnBrandFillDark,
    secondaryContainer = WarningSoftDark,
    onSecondaryContainer = GoldInkDark,
    tertiary = InfoDark,
    onTertiary = OnBrandFillDark,
    tertiaryContainer = InfoSoftDark,
    onTertiaryContainer = InfoDark,
    background = CanvasDark,
    onBackground = InkDark,
    surface = SurfaceDark,
    onSurface = InkDark,
    surfaceVariant = SurfaceSunkenDark,
    onSurfaceVariant = InkMutedDark,
    surfaceContainerHigh = SurfaceRaisedDark,
    outline = InkFaintDark,
    outlineVariant = HairlineDark,
    error = DangerDark,
    onError = OnBrandFillDark,
    errorContainer = DangerSoftDark,
    onErrorContainer = DangerDark,
    scrim = ScrimDark,
    inverseSurface = BrandDeep,
    // BrandDeep remains dark in both themes, so its foreground must remain light.
    inverseOnSurface = OnBrandFillLight,
)

/** Dynamic wallpaper color is intentionally not supported. */
@Composable
fun ResortProTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalResortProColors provides if (darkTheme) DarkExtendedColors else LightExtendedColors) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColors else LightColors,
            typography = ResortProTypography,
            shapes = ResortProShapes,
            content = content,
        )
    }
}

object ResortProDesign {
    val colors: ResortProColors
        @Composable get() = LocalResortProColors.current
}
