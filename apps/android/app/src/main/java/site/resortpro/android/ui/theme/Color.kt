package site.resortpro.android.ui.theme

import androidx.compose.ui.graphics.Color

/*
 * The ResortPro Mobile palette.
 *
 * Values come from the ResortPro Mobile design system, which is the web
 * `rp-*` token set (apps/web/src/app/globals.css) re-measured for touch.
 * Names match the token names there — do not rename one here without
 * renaming the token.
 *
 * This replaces the pre-migration green brand (ResortGreen #1A6B5E and the
 * green-tinted dark surfaces). Web moved to navy #183153 in July 2026; this
 * file had not followed.
 *
 * Light and dark are separate values because the brand inverts: navy reads as
 * ink on a light canvas and is unreadable on a dark one, so dark mode uses a
 * lightened navy and flips the colour that sits on top of it.
 */

// ---- Planes ----
val CanvasLight = Color(0xFFF7F7F2)
val CanvasDark = Color(0xFF0B1420)
val SurfaceLight = Color(0xFFFFFFFF)
val SurfaceDark = Color(0xFF10243F)
val SurfaceRaisedLight = Color(0xFFFFFFFF)
val SurfaceRaisedDark = Color(0xFF16304F)
val SurfaceSunkenLight = Color(0xFFF0EDE8)
val SurfaceSunkenDark = Color(0xFF081120)

// ---- Ink ----
val InkLight = Color(0xFF183153)
val InkDark = Color(0xFFF8FAFC)
val InkMutedLight = Color(0xFF64748B)
val InkMutedDark = Color(0xFFA9C1D0)

/** Glyphs and placeholders only — below 4.5:1. Never body text. */
val InkFaintLight = Color(0xFF94A3B8)
val InkFaintDark = Color(0xFF7F99AB)

// ---- Brand ----
val BrandLight = Color(0xFF183153)
val BrandDark = Color(0xFFA9C7F0)
val BrandPressedLight = Color(0xFF122846)
val BrandPressedDark = Color(0xFF8FB3E6)

/** Theme-invariant. Always pair with OnBrandFill, never with Ink. */
val BrandDeep = Color(0xFF0E223C)

val OnBrandFillLight = Color(0xFFF8FAFC)
val OnBrandFillDark = Color(0xFF0B1420)
val BrandSoftLight = Color(0xFFEEF2F8)
val BrandSoftDark = Color(0x24A9C7F0L) // 14% of BrandDark

// ---- Gold ----
/** Decoration and fills only — 2.97:1 on white. Not a text colour. */
val GoldLight = Color(0xFFB89040)
val GoldDark = Color(0xFFD4A853)

/** Gold as readable text or a small icon. */
val GoldInkLight = Color(0xFF8A6A28)
val GoldInkDark = Color(0xFFD4A853)

// ---- Signals ----
val SuccessLight = Color(0xFF1F7A5C)
val SuccessDark = Color(0xFF5FC9A3)
val WarningLight = Color(0xFF8A5E0C)
val WarningDark = Color(0xFFE0B35C)
val DangerLight = Color(0xFFC43C3C)
val DangerDark = Color(0xFFFF8A7A)
val InfoLight = Color(0xFF2F6EA8)
val InfoDark = Color(0xFF8EC2EF)

// ---- Signal fills, each contrast-checked against its own ink ----
val SuccessSoftLight = Color(0xFFE8F4EE)
val SuccessSoftDark = Color(0x295FC9A3L) // 16% of SuccessDark
val WarningSoftLight = Color(0xFFF4ECDA)
val WarningSoftDark = Color(0x29E0B35CL)
val DangerSoftLight = Color(0xFFFEF2F2)
val DangerSoftDark = Color(0x29FF8A7AL)
val InfoSoftLight = Color(0xFFE5F0F7)
val InfoSoftDark = Color(0x298EC2EFL)

// ---- Lines and overlays ----
val HairlineLight = Color(0x14000000L) // 8% black
val HairlineDark = Color(0x1AFFFFFFL) // 10% white
val DividerLight = Color(0x0F000000L) // 6% black
val DividerDark = Color(0x14FFFFFFL) // 8% white
val ScrimLight = Color(0x730B1420L) // 45%
val ScrimDark = Color(0x9E000000L) // 62%
val FocusRingLight = Color(0xFF2F6EA8)
val FocusRingDark = Color(0xFFA9C7F0)
