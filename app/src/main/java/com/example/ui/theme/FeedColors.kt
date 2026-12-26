package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

/**
 * Semantic light/dark surface tokens for the DH 01 WhatsApp/Facebook-style Home & Community feeds.
 * Strictly built from the official DH 01 palette:
 * Light: EmeraldDeep (#123D2B), EmeraldMedium (#1D6245), GoldAccent (#C9A44C), GoldLight (#F6EED9),
 *        CreamBackground (#F7F3E8), BorderWarm (#E2DAC6), PureWhite (#FFFFFF).
 * Dark:  DarkSurface (#0E1D16), DarkSurfaceElevated (#152A20), DarkCreamText (#F3EFE4).
 */
@Immutable
data class DhFeedColors(
    val isDark: Boolean,
    val background: Color,
    val cardSurface: Color,
    val cardBorder: Color,
    val divider: Color,
    val titleText: Color,
    val bodyText: Color,
    val mutedText: Color,
    val softEmeraldSurface: Color,
    val softGoldSurface: Color,
    val accentGoldText: Color,
    val accentEmeraldText: Color,
    val chipSelectedBg: Color,
    val chipSelectedFg: Color,
    val chipSelectedBorder: Color,
    val chipUnselectedBg: Color,
    val chipUnselectedFg: Color,
    val chipUnselectedBorder: Color
)

@Composable
fun rememberDhFeedColors(): DhFeedColors {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    return if (isDark) {
        DhFeedColors(
            isDark = true,
            background = DarkSurface,
            cardSurface = DarkSurfaceElevated,
            cardBorder = EmeraldMedium.copy(alpha = 0.72f),
            divider = EmeraldMedium.copy(alpha = 0.48f),
            titleText = DarkCreamText,
            bodyText = DarkCreamText.copy(alpha = 0.92f),
            mutedText = GoldLight.copy(alpha = 0.74f),
            softEmeraldSurface = EmeraldDeep,
            softGoldSurface = EmeraldDeep,
            accentGoldText = GoldAccent,
            accentEmeraldText = GoldLight,
            chipSelectedBg = EmeraldDeep,
            chipSelectedFg = GoldLight,
            chipSelectedBorder = GoldAccent,
            chipUnselectedBg = DarkSurfaceElevated,
            chipUnselectedFg = DarkCreamText,
            chipUnselectedBorder = EmeraldMedium.copy(alpha = 0.8f)
        )
    } else {
        DhFeedColors(
            isDark = false,
            background = CreamBackground,
            cardSurface = PureWhite,
            cardBorder = BorderWarm,
            divider = BorderWarm,
            titleText = EmeraldDeep,
            bodyText = InkPrimary,
            mutedText = InkMuted,
            softEmeraldSurface = EmeraldSoft,
            softGoldSurface = GoldLight,
            accentGoldText = GoldDark,
            accentEmeraldText = EmeraldMedium,
            chipSelectedBg = EmeraldDeep,
            chipSelectedFg = GoldLight,
            chipSelectedBorder = EmeraldDeep,
            chipUnselectedBg = PureWhite,
            chipUnselectedFg = InkPrimary,
            chipUnselectedBorder = BorderWarm
        )
    }
}
