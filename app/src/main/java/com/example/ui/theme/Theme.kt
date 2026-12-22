package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import com.example.model.DefaultKitchenPalette
import com.example.model.KitchenFontSize

@Composable
fun MyApplicationTheme(
    fontSize: KitchenFontSize = KitchenFontSize.MEDIUM,
    customBgHex: Long = DefaultKitchenPalette.BG_HEX,
    customCardHex: Long = DefaultKitchenPalette.CARD_HEX,
    customSurfaceHex: Long = DefaultKitchenPalette.SURFACE_HEX,
    customBorderHex: Long = DefaultKitchenPalette.BORDER_HEX,
    customPrimaryHex: Long = DefaultKitchenPalette.PRIMARY_HEX,
    customTextPrimaryHex: Long = DefaultKitchenPalette.TEXT_PRIMARY_HEX,
    customTextSecondaryHex: Long = DefaultKitchenPalette.TEXT_SECONDARY_HEX,
    content: @Composable () -> Unit
) {
    DynamicKitchenColors.customBgHex = customBgHex
    DynamicKitchenColors.customCardHex = customCardHex
    DynamicKitchenColors.customSurfaceHex = customSurfaceHex
    DynamicKitchenColors.customBorderHex = customBorderHex
    DynamicKitchenColors.customPrimaryHex = customPrimaryHex
    DynamicKitchenColors.customTextPrimaryHex = customTextPrimaryHex
    DynamicKitchenColors.customTextSecondaryHex = customTextSecondaryHex

    val isLight = DynamicKitchenColors.isEffectiveLight

    val colorScheme = if (isLight) {
        lightColorScheme(
            primary = RicetteGreenPrimary,
            onPrimary = RicetteOnPrimary,
            primaryContainer = RicetteGreenTint,
            onPrimaryContainer = RicetteGreenPrimary,
            secondary = RicetteBlueFab,
            onSecondary = Color.White,
            background = RicetteDarkBg,
            onBackground = RicetteTextPrimary,
            surface = RicetteCardBg,
            onSurface = RicetteTextPrimary,
            surfaceVariant = RicetteSurfaceHighlight,
            onSurfaceVariant = RicetteTextSecondary,
            outline = RicetteCardBorder
        )
    } else {
        darkColorScheme(
            primary = RicetteGreenPrimary,
            onPrimary = RicetteOnPrimary,
            primaryContainer = RicetteGreenTint,
            onPrimaryContainer = RicetteGreenPrimary,
            secondary = RicetteBlueFab,
            onSecondary = Color.Black,
            background = RicetteDarkBg,
            onBackground = RicetteTextPrimary,
            surface = RicetteCardBg,
            onSurface = RicetteTextPrimary,
            surfaceVariant = RicetteSurfaceHighlight,
            onSurfaceVariant = RicetteTextSecondary,
            outline = RicetteCardBorder
        )
    }

    val currentDensity = LocalDensity.current
    val scaledDensity = remember(currentDensity.density, fontSize) {
        Density(
            density = currentDensity.density,
            fontScale = fontSize.scaleFactor
        )
    }

    CompositionLocalProvider(LocalDensity provides scaledDensity) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}
