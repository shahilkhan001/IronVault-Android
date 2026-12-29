package com.ironvault.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

// ---- Dark Mode: Modern Midnight Studio (energetic, rich depth — not cave-black) ----
val ObsidianBackground = Color(0xFF101622)
val ObsidianSurface = Color(0xFF161E2E)
val ObsidianSurfaceRaised = Color(0xFF1D273B)
val ObsidianSurfaceHigh = Color(0xFF25324B)
val ObsidianBorder = Color(0xFF2F3E59)
val ObsidianBorderStrong = Color(0xFF415375)

val CyanTealPrimary = Color(0xFF2CE5C6)
val CyanTealBright = Color(0xFF6EF5DE)
val CyanTealDim = Color(0xFF149E8B)
val CyanTealContainer = Color(0xFF123C3B)
val OnCyanTeal = Color(0xFF032620)

val IvoryText = Color(0xFFF1F6FC)
val SlateSecondary = Color(0xFF9EB0C9)
val SlateMuted = Color(0xFF6B7F9E)

val AmberWarning = Color(0xFFFBBF24)
val AmberContainer = Color(0xFF3A2C10)
val CrimsonDanger = Color(0xFFFB7185)
val CrimsonContainer = Color(0xFF3E1924)
val EmeraldVerified = Color(0xFF34D399)
val EmeraldContainer = Color(0xFF113529)

val CharDigitColor = Color(0xFF60A5FA)
val CharSymbolColor = Color(0xFFFBBF24)

// ---- Light Mode: Crisp Porcelain Studio (airy, energetic, high-contrast) ----
val LightBackground = Color(0xFFF1F5FA)
val LightSurface = Color(0xFFF8FAFC)
val LightSurfaceRaised = Color(0xFFFFFFFF)
val LightSurfaceHigh = Color(0xFFE7EEF6)
val LightBorder = Color(0xFFD6E1EE)
val LightBorderStrong = Color(0xFFB3C3D6)

val LightPrimary = Color(0xFF0D9488)
val LightPrimaryBright = Color(0xFF0F766E)
val LightPrimaryContainer = Color(0xFFCCFBF1)
val LightOnPrimary = Color(0xFFFFFFFF)

val LightText = Color(0xFF0F172A)
val LightTextSecondary = Color(0xFF4B5E78)
val LightTextMuted = Color(0xFF7B8CA4)

val LightAmber = Color(0xFFD97706)
val LightAmberContainer = Color(0xFFFEF3C7)
val LightDanger = Color(0xFFDC2626)
val LightDangerContainer = Color(0xFFFEE2E2)
val LightEmerald = Color(0xFF059669)
val LightEmeraldContainer = Color(0xFFD1FAE5)

val LightDigitColor = Color(0xFF2563EB)
val LightSymbolColor = Color(0xFFD97706)

@Immutable
data class VaultExtendedColors(
    val isDark: Boolean,
    val backgroundGlowTop: Color,
    val backgroundGlowSecondary: Color,
    val verified: Color,
    val verifiedContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val danger: Color,
    val dangerContainer: Color,
    val primaryBright: Color,
    val digitChar: Color,
    val symbolChar: Color,
    val mutedText: Color,
    val cardAccentTeal: Color,
    val cardAccentMint: Color,
    val cardAccentAmber: Color,
    val cardAccentBlue: Color,
    val cardAccentViolet: Color,
    val cardAccentRose: Color,
    val cardAccentEmerald: Color,
    val cardAccentSlate: Color
)

val DarkVaultExtendedColors = VaultExtendedColors(
    isDark = true,
    backgroundGlowTop = Color(0xFF143547),
    backgroundGlowSecondary = Color(0xFF1E2448),
    verified = EmeraldVerified,
    verifiedContainer = EmeraldContainer,
    warning = AmberWarning,
    warningContainer = AmberContainer,
    danger = CrimsonDanger,
    dangerContainer = CrimsonContainer,
    primaryBright = CyanTealBright,
    digitChar = CharDigitColor,
    symbolChar = CharSymbolColor,
    mutedText = SlateMuted,
    cardAccentTeal = Color(0xFF2CE5C6),
    cardAccentMint = Color(0xFF5EEAD4),
    cardAccentAmber = Color(0xFFFBBF24),
    cardAccentBlue = Color(0xFF60A5FA),
    cardAccentViolet = Color(0xFFA78BFA),
    cardAccentRose = Color(0xFFFB7185),
    cardAccentEmerald = Color(0xFF34D399),
    cardAccentSlate = Color(0xFF94A3B8)
)

val LightVaultExtendedColors = VaultExtendedColors(
    isDark = false,
    backgroundGlowTop = Color(0xFFCCFBF1),
    backgroundGlowSecondary = Color(0xFFDBEAFE),
    verified = LightEmerald,
    verifiedContainer = LightEmeraldContainer,
    warning = LightAmber,
    warningContainer = LightAmberContainer,
    danger = LightDanger,
    dangerContainer = LightDangerContainer,
    primaryBright = LightPrimaryBright,
    digitChar = LightDigitColor,
    symbolChar = LightSymbolColor,
    mutedText = LightTextMuted,
    cardAccentTeal = Color(0xFF0D9488),
    cardAccentMint = Color(0xFF0891B2),
    cardAccentAmber = Color(0xFFD97706),
    cardAccentBlue = Color(0xFF2563EB),
    cardAccentViolet = Color(0xFF7C3AED),
    cardAccentRose = Color(0xFFE11D48),
    cardAccentEmerald = Color(0xFF059669),
    cardAccentSlate = Color(0xFF475569)
)
