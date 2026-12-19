package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// Reference-inspired Ambient Aura Gradient Colors (Deep Cobalt, Royal Indigo, Violet & Fiery Coral Rose)
val AuraCobaltBlue = Color(0xFF1E3A8A)
val AuraElectricBlue = Color(0xFF2563EB)
val AuraBrightIndigo = Color(0xFF4338CA)
val AuraRoyalViolet = Color(0xFF6D28D9)
val AuraVividPurple = Color(0xFF9333EA)
val AuraMagentaPink = Color(0xFFC026D3)
val AuraCoralRose = Color(0xFFE11D48)
val AuraWarmCoral = Color(0xFFF43F5E)

// Ambient Gradients
val AuraMeshGradient = Brush.verticalGradient(
    colors = listOf(
        Color(0xFF2E1065), // Deep Violet top
        Color(0xFF4338CA), // Electric Indigo
        Color(0xFF86198F), // Vivid Magenta
        Color(0xFFBE123C), // Fiery Rose
        Color(0xFF1E3A8A)  // Deep Blue bottom
    )
)

val AuraDiagonalGradient = Brush.linearGradient(
    colors = listOf(
        Color(0xFF3B0764),
        Color(0xFF6B21A8),
        Color(0xFFBE185D),
        Color(0xFF1D4ED8)
    )
)

// Glassmorphism Pill & Stadium Surface Tints (As seen in the reference's frosted rounded pills)
val FrostedPillLavender = Color(0xFFF3E8FF).copy(alpha = 0.92f)
val FrostedPillLavenderDark = Color(0xFF2E1F47).copy(alpha = 0.88f)
val FrostedCardGlass = Color(0xFFFFFFFF).copy(alpha = 0.15f)
val FrostedCardGlassHigh = Color(0xFFFFFFFF).copy(alpha = 0.25f)
val FrostedCardOutline = Color(0xFFFFFFFF).copy(alpha = 0.35f)
val FrostedCardSurface = Color(0xFF18152E).copy(alpha = 0.85f)
val ElevatedGlassSurface = Color(0xFF221B40).copy(alpha = 0.90f)

// Vibrant Reference Badges (Coral Hand, Lavender Box, Indigo Key, Cyan Tap)
val VibrantCoralBadge = Color(0xFFFB7185)
val VibrantLilacBadge = Color(0xFFA855F7)
val VibrantIndigoBadge = Color(0xFF6366F1)
val VibrantCyanBadge = Color(0xFF06B6D4)
val VibrantAmberBadge = Color(0xFFF59E0B)
val VibrantEmeraldBadge = Color(0xFF10B981)

// Verification & Security Semantic Tokens (Preserved for full engine status reporting)
val EmeraldPrimary = Color(0xFF10B981)
val EmeraldLight = Color(0xFF34D399)
val EmeraldDark = Color(0xFF059669)
val EmeraldContainer = Color(0xFF064E3B)
val OnEmeraldContainer = Color(0xFFA7F3D0)

val CyanAccent = Color(0xFF38BDF8)
val CyanContainer = Color(0xFF0369A1)
val OnCyanContainer = Color(0xFFE0F2FE)

val WarningAmber = Color(0xFFF59E0B)
val WarningContainer = Color(0xFF78350F)
val DangerRed = Color(0xFFF43F5E)
val DangerContainer = Color(0xFF881337)

// Surfaces & Dark Theme
val DeepNavyBg = Color(0xFF0F0B1E)
val CardNavySurface = Color(0xFF1C1536)
val ElevatedNavySurface = Color(0xFF261D49)
val BorderNavy = Color(0xFF3F306E)
val TextMuted = Color(0xFFCBD5E1)
val TextLight = Color(0xFFFFFFFF)
val TextSubtle = Color(0xFF94A3B8)

// Pill Text on Light Frosted Cards
val DarkPillText = Color(0xFF1E1B4B)
val DarkPillSubtext = Color(0xFF4338CA)

// Light Theme Neutrals
val LightBg = Color(0xFFFDF4FF)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceVariant = Color(0xFFF5F3FF)
val LightBorder = Color(0xFFDDD6FE)
val LightTextPrimary = Color(0xFF1E1B4B)
val LightTextMuted = Color(0xFF6B7280)
