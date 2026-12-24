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

data class ToDoColorSlot(
    val index: Int,
    val label: String,
    val colorHex: Long
)

object DefaultToDoColors {
    val DEFAULT_SLOTS: List<ToDoColorSlot> = listOf(
        ToDoColorSlot(0, "Generale", 0xFF10B981L),
        ToDoColorSlot(1, "Spesa", 0xFF38BDF8L),
        ToDoColorSlot(2, "Priorità", 0xFFF59E0BL),
        ToDoColorSlot(3, "Urgente", 0xFFEF4444L),
        ToDoColorSlot(4, "Personale", 0xFFA855F7L)
    )

    val QUICK_PALETTE: List<Long> = listOf(
        0xFF10B981L, // Smeraldo
        0xFF14B8A6L, // Ottanio
        0xFF06B6D4L, // Ciano
        0xFF38BDF8L, // Azzurro
        0xFF3B82F6L, // Blu
        0xFF6366F1L, // Indaco
        0xFFA855F7L, // Viola
        0xFFEC4899L, // Rosa/Fucsia
        0xFFEF4444L, // Rosso
        0xFFF97316L, // Arancione
        0xFFF59E0BL, // Ambra
        0xFF84CC16L  // Lime
    )

    fun normalized(list: List<ToDoColorSlot>): List<ToDoColorSlot> {
        return (0 until 5).map { idx ->
            val found = list.getOrNull(idx)
            val fallback = DEFAULT_SLOTS[idx]
            if (found != null) {
                ToDoColorSlot(
                    index = idx,
                    label = found.label.trim().take(16).ifBlank { fallback.label },
                    colorHex = found.colorHex
                )
            } else {
                fallback
            }
        }
    }
}

object DefaultRecipeCategories {
    val DEFAULT_LIST: List<String> = listOf(
        "Antipasti",
        "Primi",
        "Secondi",
        "Contorni",
        "Lievitati",
        "Dolci al cucchiaio",
        "Dolci",
        "Basi & Fondi"
    )

    fun normalizeName(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ""
        return when (trimmed.uppercase()) {
            "TUTTE", "PREFERITI" -> ""
            "ANTIPASTI" -> "Antipasti"
            "PRIMI" -> "Primi"
            "SECONDI" -> "Secondi"
            "CONTORNI" -> "Contorni"
            "LIEVITATI" -> "Lievitati"
            "DOLCI" -> "Dolci"
            "BASI", "BASI & FONDI" -> "Basi & Fondi"
            else -> trimmed
        }
    }

    fun normalizedList(rawList: List<String>): List<String> {
        val seen = LinkedHashSet<String>()
        rawList.forEach { item ->
            val n = normalizeName(item)
            if (n.isNotEmpty() && seen.none { it.equals(n, ignoreCase = true) }) {
                seen.add(n)
            }
        }
        return if (seen.isEmpty()) DEFAULT_LIST else seen.toList()
    }
}

enum class KitchenFontSize(val displayName: String, val scaleFactor: Float) {
    SMALL("Compatto", 0.90f),
    MEDIUM("Standard", 1.0f),
    LARGE("Grande (Cucina)", 1.15f)
}

data class KitchenSettings(
    val chefName: String = "",
    val restaurantName: String = "",
    val kitchenName: String = "",
    val roleTitle: String = "",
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
    val showEsp32Option: Boolean = false,
    val todoColors: List<ToDoColorSlot> = DefaultToDoColors.DEFAULT_SLOTS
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
