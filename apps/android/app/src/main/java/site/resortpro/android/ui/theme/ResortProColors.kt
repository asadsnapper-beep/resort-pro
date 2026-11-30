package site.resortpro.android.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class ResortProColors(
    val canvas: Color, val surface: Color, val surfaceRaised: Color, val surfaceSunken: Color,
    val ink: Color, val inkMuted: Color, val inkFaint: Color,
    val brand: Color, val brandPressed: Color, val brandDeep: Color,
    val brandFill: Color, val onBrandFill: Color, val brandSoft: Color,
    val gold: Color, val goldInk: Color,
    val success: Color, val successSoft: Color, val warning: Color, val warningSoft: Color,
    val danger: Color, val dangerSoft: Color, val info: Color, val infoSoft: Color,
    val hairline: Color, val divider: Color, val scrim: Color, val focusRing: Color,
)

internal val LightExtendedColors = ResortProColors(
    canvas = CanvasLight, surface = SurfaceLight, surfaceRaised = SurfaceRaisedLight,
    surfaceSunken = SurfaceSunkenLight, ink = InkLight, inkMuted = InkMutedLight,
    inkFaint = InkFaintLight, brand = BrandLight, brandPressed = BrandPressedLight,
    brandDeep = BrandDeep, brandFill = BrandLight, onBrandFill = OnBrandFillLight,
    brandSoft = BrandSoftLight, gold = GoldLight, goldInk = GoldInkLight,
    success = SuccessLight, successSoft = SuccessSoftLight,
    warning = WarningLight, warningSoft = WarningSoftLight,
    danger = DangerLight, dangerSoft = DangerSoftLight, info = InfoLight, infoSoft = InfoSoftLight,
    hairline = HairlineLight, divider = DividerLight, scrim = ScrimLight, focusRing = FocusRingLight,
)

internal val DarkExtendedColors = ResortProColors(
    canvas = CanvasDark, surface = SurfaceDark, surfaceRaised = SurfaceRaisedDark,
    surfaceSunken = SurfaceSunkenDark, ink = InkDark, inkMuted = InkMutedDark,
    inkFaint = InkFaintDark, brand = BrandDark, brandPressed = BrandPressedDark,
    brandDeep = BrandDeep, brandFill = BrandDark, onBrandFill = OnBrandFillDark,
    brandSoft = BrandSoftDark, gold = GoldDark, goldInk = GoldInkDark,
    success = SuccessDark, successSoft = SuccessSoftDark,
    warning = WarningDark, warningSoft = WarningSoftDark,
    danger = DangerDark, dangerSoft = DangerSoftDark, info = InfoDark, infoSoft = InfoSoftDark,
    hairline = HairlineDark, divider = DividerDark, scrim = ScrimDark, focusRing = FocusRingDark,
)

internal val LocalResortProColors = staticCompositionLocalOf { LightExtendedColors }
