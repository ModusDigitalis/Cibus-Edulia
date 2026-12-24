package com.example.model

enum class Allergen(val displayName: String, val code: String) {
    GLUTINE("Glutine", "GLU"),
    CROSTACEI("Crostacei", "CRO"),
    UOVA("Uova", "UOV"),
    PESCE("Pesce", "PES"),
    ARACHIDI("Arachidi", "ARA"),
    SOIA("Soia", "SOI"),
    LATTE("Latte/Lattosio", "LAT"),
    FRUTTA_GUSCIO("Frutta a guscio", "GUS"),
    SEDANO("Sedano", "SED"),
    SENAPE("Senape", "SEN"),
    SESAMO("Semi di sesamo", "SES"),
    SOLFITI("Anidride solforosa/Solfiti", "SOL"),
    LUPINI("Lupini", "LUP"),
    MOLLUSCHI("Molluschi", "MOL")
}

enum class KitchenStation(val displayName: String) {
    TUTTE("Tutte"),
    PRIMI("Primi Piatti"),
    SECONDI("Secondi"),
    ANTIPASTI_GARDE_MANGER("Garde Manger / Antipasti"),
    LIEVITATI_FORNO("Lievitati / Forno"),
    PASTICCERIA("Pasticceria"),
    BASI_FONDI("Basi & Fondi")
}

enum class RecipeCategory(val displayName: String) {
    TUTTE("Tutte"),
    ANTIPASTI("Antipasti"),
    PRIMI("Primi"),
    SECONDI("Secondi"),
    CONTORNI("Contorni"),
    DOLCI("Dolci"),
    LIEVITATI("Lievitati"),
    BASI("Basi & Fondi")
}

enum class SortOption(val displayName: String) {
    MANUALE("Ordina: manuale"),
    RECENTI("Ordina: recenti"),
    ALFABETICO("Ordina: A-Z")
}

data class RecipeIngredient(
    val name: String,
    val amount: Double,
    val unit: String,
    val note: String? = null
)

data class RecipeStep(
    val stepNumber: Int,
    val instruction: String,
    val timerMinutes: Int? = null
)

data class Recipe(
    val id: String,
    val title: String,
    val category: RecipeCategory,
    val station: KitchenStation = KitchenStation.TUTTE,
    val prepTimeMinutes: Int,
    val servings: Int,
    val allergens: List<Allergen> = emptyList(),
    val drawableResId: Int? = null,
    val imageUrl: String? = null,
    val description: String,
    val ingredients: List<RecipeIngredient>,
    val steps: List<RecipeStep>,
    val difficulty: String = "",
    val isFavorite: Boolean = false,
    val isStoredOffline: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
    val notes: String = "",
    val miseEnPlace: String = "",
    val customCategory: String = ""
) {
    val imageRes: Int? get() = drawableResId
    val effectiveCategoryName: String
        get() = customCategory.trim().ifBlank { category.displayName }
}
