package com.example.ui.theme

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.example.model.DefaultKitchenPalette

// Dynamic Color State for Ricette Cucina (Full Custom Parameter Control)
object DynamicKitchenColors {
    var customBgHex by mutableLongStateOf(DefaultKitchenPalette.BG_HEX)
    var customCardHex by mutableLongStateOf(DefaultKitchenPalette.CARD_HEX)
    var customSurfaceHex by mutableLongStateOf(DefaultKitchenPalette.SURFACE_HEX)
    var customBorderHex by mutableLongStateOf(DefaultKitchenPalette.BORDER_HEX)
    var customPrimaryHex by mutableLongStateOf(DefaultKitchenPalette.PRIMARY_HEX)
    var customTextPrimaryHex by mutableLongStateOf(DefaultKitchenPalette.TEXT_PRIMARY_HEX)
    var customTextSecondaryHex by mutableLongStateOf(DefaultKitchenPalette.TEXT_SECONDARY_HEX)

    val isEffectiveLight: Boolean
        get() = Color(customBgHex).luminance() > 0.45f

    val darkBg: Color
        get() = Color(customBgHex)

    val cardBg: Color
        get() = Color(customCardHex)

    val cardBorder: Color
        get() = Color(customBorderHex)

    val surfaceHighlight: Color
        get() = Color(customSurfaceHex)

    val greenPrimary: Color
        get() = Color(customPrimaryHex)

    val greenDark: Color
        get() = greenPrimary.copy(alpha = 0.75f)

    val greenTint: Color
        get() = greenPrimary.copy(alpha = if (isEffectiveLight) 0.12f else 0.15f)

    val onPrimary: Color
        get() = if (greenPrimary.luminance() > 0.45f) Color(0xFF04130D) else Color.White

    val textPrimary: Color
        get() = Color(customTextPrimaryHex)

    val textSecondary: Color
        get() = Color(customTextSecondaryHex)

    val textMuted: Color
        get() = Color(customTextSecondaryHex).copy(alpha = 0.72f)

    val bottomBarBg: Color
        get() = cardBg
}

// Accessible properties so all screens automatically update when any color parameter changes
val RicetteDarkBg: Color get() = DynamicKitchenColors.darkBg
val RicetteCardBg: Color get() = DynamicKitchenColors.cardBg
val RicetteCardBorder: Color get() = DynamicKitchenColors.cardBorder
val RicetteSurfaceHighlight: Color get() = DynamicKitchenColors.surfaceHighlight

val RicetteGreenPrimary: Color get() = DynamicKitchenColors.greenPrimary
val RicetteGreenDark: Color get() = DynamicKitchenColors.greenDark
val RicetteGreenTint: Color get() = DynamicKitchenColors.greenTint
val RicetteOnPrimary: Color get() = DynamicKitchenColors.onPrimary

val RicetteBlueFab = Color(0xFF0EA5E9)
val RicetteGoldAccent = Color(0xFFF59E0B)

val RicetteTextPrimary: Color get() = DynamicKitchenColors.textPrimary
val RicetteTextSecondary: Color get() = DynamicKitchenColors.textSecondary
val RicetteTextMuted: Color get() = DynamicKitchenColors.textMuted

val RicetteTagBg: Color get() = DynamicKitchenColors.surfaceHighlight
val RicetteBottomBarBg: Color get() = DynamicKitchenColors.bottomBarBg

// Atmospheric & Refined Brushes matching ios_webapp.html
val RicetteAmbientHeaderBrush: Brush
    get() = Brush.verticalGradient(
        colors = listOf(
            RicetteGreenPrimary.copy(alpha = if (DynamicKitchenColors.isEffectiveLight) 0.12f else 0.16f),
            RicetteGreenPrimary.copy(alpha = if (DynamicKitchenColors.isEffectiveLight) 0.04f else 0.05f),
            RicetteDarkBg.copy(alpha = 0.0f)
        )
    )

val RicetteCardGradientBrush: Brush
    get() = Brush.verticalGradient(
        colors = listOf(
            RicetteSurfaceHighlight,
            RicetteCardBg
        )
    )

val RicettePrimaryButtonBrush: Brush
    get() = Brush.horizontalGradient(
        colors = listOf(
            RicetteGreenPrimary,
            RicetteGreenPrimary
        )
    )
