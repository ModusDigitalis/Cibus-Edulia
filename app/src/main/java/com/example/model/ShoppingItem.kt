package com.example.model

enum class ShoppingCategory(val displayName: String, val shortLabel: String) {
    ORTOFRUTTA("Ortofrutta", "Ortofrutta"),
    LATTICINI("Latticini & Uova", "Latticini"),
    CARNI_PESCE("Carni & Pesce", "Carni/Pesce"),
    DISPENSA("Dispensa & Farine", "Dispensa"),
    OLI_BEVANDE("Oli & Bevande", "Oli/Bevande"),
    SURGELATI("Surgelati", "Surgelati"),
    PULIZIA("Pulizia & Monouso", "Pulizia"),
    ALTRO("Altro", "Altro");

    companion object {
        fun fromKeyOrLabel(raw: String?): ShoppingCategory {
            if (raw.isNullOrBlank()) return ALTRO
            val norm = raw.trim()
            return values().firstOrNull {
                it.name.equals(norm, ignoreCase = true) ||
                    it.displayName.equals(norm, ignoreCase = true) ||
                    it.shortLabel.equals(norm, ignoreCase = true)
            } ?: ALTRO
        }
    }
}

data class ShoppingItem(
    val id: String,
    val name: String,
    val quantity: String = "",
    val category: String = ShoppingCategory.ALTRO.displayName,
    val note: String = "",
    val checked: Boolean = false,
    val sourceRecipeTitle: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)
