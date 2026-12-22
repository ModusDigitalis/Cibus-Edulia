package com.example.model

object DefaultKitchenPalette {
    const val BG_HEX: Long = 0xFF070B09L
    const val CARD_HEX: Long = 0xFF101714L
    const val SURFACE_HEX: Long = 0xFF16211CL
    const val BORDER_HEX: Long = 0xFF1D2B24L
    const val PRIMARY_HEX: Long = 0xFF10B981L
    const val TEXT_PRIMARY_HEX: Long = 0xFFF4F7F5L
    const val TEXT_SECONDARY_HEX: Long = 0xFF94A89EL
}

enum class KitchenFontSize(val displayName: String, val scaleFactor: Float) {
    SMALL("Compatto", 0.90f),
    MEDIUM("Standard", 1.0f),
    LARGE("Grande (Cucina)", 1.15f)
}

data class KitchenSettings(
    val chefName: String = "Executive Chef",
    val restaurantName: String = "Brigata Centrale",
    val kitchenName: String = "Brigata Centrale",
    val roleTitle: String = "Capo Partita / Executive",
    val defaultServings: Int = 4,
    val customBgHex: Long = DefaultKitchenPalette.BG_HEX,
    val customCardHex: Long = DefaultKitchenPalette.CARD_HEX,
    val customSurfaceHex: Long = DefaultKitchenPalette.SURFACE_HEX,
    val customBorderHex: Long = DefaultKitchenPalette.BORDER_HEX,
    val customPrimaryHex: Long = DefaultKitchenPalette.PRIMARY_HEX,
    val customTextPrimaryHex: Long = DefaultKitchenPalette.TEXT_PRIMARY_HEX,
    val customTextSecondaryHex: Long = DefaultKitchenPalette.TEXT_SECONDARY_HEX,
    val fontSize: KitchenFontSize = KitchenFontSize.MEDIUM,
    val keepScreenOn: Boolean = true,
    val isGridViewDefault: Boolean = false,
    val categoryOrder: List<String> = emptyList(),
    val customCategoryOrder: List<String> = emptyList(),
    val remoteServerIp: String = "",
    val autoSyncOnConnect: Boolean = true,
    val lastSyncTimestamp: Long = 0L,
    val lastSyncedRecipeCount: Int = 0,
    val showEsp32Option: Boolean = false
) {
    val hasCustomColors: Boolean
        get() = customBgHex != DefaultKitchenPalette.BG_HEX ||
            customCardHex != DefaultKitchenPalette.CARD_HEX ||
            customSurfaceHex != DefaultKitchenPalette.SURFACE_HEX ||
            customBorderHex != DefaultKitchenPalette.BORDER_HEX ||
            customPrimaryHex != DefaultKitchenPalette.PRIMARY_HEX ||
            customTextPrimaryHex != DefaultKitchenPalette.TEXT_PRIMARY_HEX ||
            customTextSecondaryHex != DefaultKitchenPalette.TEXT_SECONDARY_HEX
}
