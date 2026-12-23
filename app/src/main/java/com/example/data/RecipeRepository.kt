package com.example.data

import android.content.Context
import com.example.R
import com.example.model.Allergen
import com.example.model.KitchenStation
import com.example.model.Recipe
import com.example.model.RecipeCategory
import com.example.model.RecipeIngredient
import com.example.model.RecipeStep
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File

import kotlinx.coroutines.SupervisorJob

class RecipeRepository(
    private val context: Context? = null
) {
    companion object {
        @Volatile
        private var INSTANCE: RecipeRepository? = null

        fun getInstance(context: Context): RecipeRepository {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: RecipeRepository(context.applicationContext).also { INSTANCE = it }
            }
        }
    }

    private val cacheFileName = "recipes_cache.txt"
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _recipes = MutableStateFlow<List<Recipe>>(loadRecipes())
    val recipes: StateFlow<List<Recipe>> = _recipes.asStateFlow()

    private fun sanitizeLegacyText(text: String): String {
        if (text.isBlank()) return ""
        return text
            .replace(Regex("(?i)standard haccp:.*"), "")
            .replace(Regex("(?i)food cost.*"), "")
            .replace(Regex("\\{HACCP:[^}]*\\}", RegexOption.IGNORE_CASE), "")
            .trim()
    }

    private fun loadRecipes(): List<Recipe> {
        if (context != null) {
            try {
                val file = File(context.filesDir, cacheFileName)
                if (file.exists()) {
                    val content = file.readText()
                    val chunks = content.split("=== SCHEDA TECNICA RICETTA").filter { it.isNotBlank() }
                    if (chunks.isNotEmpty()) {
                        val parsed = chunks.map { TxtRecipeParser.parseTxt("=== SCHEDA TECNICA RICETTA$it") }
                        val initials = getInitialRecipes().associateBy { it.id }
                        return parsed.map { r ->
                            val matched = initials[r.id] ?: initials.values.find { it.title.equals(r.title, ignoreCase = true) }
                            val cleanedNotes = sanitizeLegacyText(r.notes).ifBlank { matched?.notes ?: "" }
                            val cleanedSteps = r.steps.map { s ->
                                s.copy(instruction = sanitizeLegacyText(s.instruction))
                            }
                            if (matched != null && r.drawableResId == null) {
                                r.copy(drawableResId = matched.drawableResId, notes = cleanedNotes, steps = cleanedSteps)
                            } else {
                                r.copy(notes = cleanedNotes, steps = cleanedSteps)
                            }
                        }
                    }
                }
            } catch (_: Exception) {}
        }
        return getInitialRecipes()
    }

    private fun saveToDisk() {
        val ctx = context ?: return
        val snapshot = _recipes.value
        ioScope.launch {
            try {
                val file = File(ctx.filesDir, cacheFileName)
                val allTxt = snapshot.joinToString("\n\n") { TxtRecipeParser.toTxt(it) }
                file.writeText(allTxt)

                val db = com.example.data.local.AppDatabase.getDatabase(ctx)
                db.cachedWebContentDao().insertContent(
                    com.example.data.local.CachedWebContentEntity(
                        url = "local://recipes_cache",
                        title = "Ricettario Brigata Cache Locale",
                        content = allTxt,
                        contentType = "RECIPE_TXT",
                        timestamp = System.currentTimeMillis()
                    )
                )
            } catch (_: Exception) {}
        }
    }

    fun getRecipeById(id: String): Recipe? {
        return _recipes.value.find { it.id == id }
    }

    private fun ensurePrivatePhotoUri(recipe: Recipe): Recipe {
        val url = recipe.imageUrl
        if (context != null && !url.isNullOrBlank() && url.startsWith("content://")) {
            val privateUri = com.example.ai.RecipeAIEngine.saveUriToPrivateStorage(context, android.net.Uri.parse(url))
            if (!privateUri.isNullOrBlank()) {
                return recipe.copy(imageUrl = privateUri)
            }
        }
        return recipe
    }

    fun addRecipe(recipe: Recipe) {
        val secured = ensurePrivatePhotoUri(recipe)
        _recipes.value = listOf(secured) + _recipes.value.filter { it.id != secured.id }
        saveToDisk()
    }

    fun updateRecipe(updatedRecipe: Recipe) {
        val secured = ensurePrivatePhotoUri(updatedRecipe)
        _recipes.value = _recipes.value.map {
            if (it.id == secured.id) secured else it
        }
        saveToDisk()
    }

    fun deleteRecipe(id: String) {
        val toRemove = _recipes.value.find { it.id == id }
        _recipes.value = _recipes.value.filter { it.id != id }
        if (toRemove != null && !toRemove.imageUrl.isNullOrBlank() && toRemove.imageUrl.contains("private_recipe_photos")) {
            val stillUsed = _recipes.value.any { it.imageUrl == toRemove.imageUrl }
            if (!stillUsed) {
                try {
                    val path = android.net.Uri.parse(toRemove.imageUrl).path
                    if (!path.isNullOrBlank()) {
                        val f = File(path)
                        if (f.exists()) f.delete()
                    }
                } catch (_: Exception) {}
            }
        }
        saveToDisk()
    }

    fun toggleFavorite(id: String) {
        _recipes.value = _recipes.value.map {
            if (it.id == id) it.copy(isFavorite = !it.isFavorite) else it
        }
        saveToDisk()
    }

    fun reorderRecipes(fromId: String, toId: String) {
        if (fromId == toId) return
        val mutable = _recipes.value.toMutableList()
        val fromIdx = mutable.indexOfFirst { it.id == fromId }
        val toIdx = mutable.indexOfFirst { it.id == toId }
        if (fromIdx < 0 || toIdx < 0 || fromIdx == toIdx) return
        val moved = mutable.removeAt(fromIdx)
        mutable.add(toIdx, moved)
        _recipes.value = mutable
        saveToDisk()
    }

    fun importAndSaveRecipes(incoming: List<Recipe>): Int {
        val current = _recipes.value.toMutableList()
        incoming.forEach { inc ->
            val existingIndex = current.indexOfFirst {
                it.id == inc.id || it.title.trim().equals(inc.title.trim(), ignoreCase = true)
            }
            if (existingIndex >= 0) {
                val existing = current[existingIndex]
                current[existingIndex] = inc.copy(
                    isFavorite = existing.isFavorite,
                    drawableResId = inc.drawableResId ?: existing.drawableResId
                )
            } else {
                current.add(0, inc)
            }
        }
        _recipes.value = current
        saveToDisk()
        return incoming.size
    }

    fun resetToDefaults() {
        _recipes.value = getInitialRecipes()
        saveToDisk()
    }

    fun clearAllRecipes() {
        _recipes.value = emptyList()
        saveToDisk()
    }

    fun seedTestRecipes(): Int {
        val testRecipes = listOf(
            Recipe(
                id = "test-risotto-zafferano",
                title = "Risotto allo Zafferano e Midollo",
                category = RecipeCategory.PRIMI,
                station = KitchenStation.PRIMI,
                prepTimeMinutes = 22,
                servings = 4,
                allergens = listOf(Allergen.LATTE),
                miseEnPlace = "",
                description = "",
                ingredients = listOf(
                    RecipeIngredient("Riso Carnaroli", 320.0, "g"),
                    RecipeIngredient("Zafferano in pistilli", 0.5, "g"),
                    RecipeIngredient("Midollo di bue", 60.0, "g"),
                    RecipeIngredient("Brodo di manzo", 1200.0, "ml"),
                    RecipeIngredient("Burro freddo", 80.0, "g"),
                    RecipeIngredient("Parmigiano Reggiano DOP", 60.0, "g")
                ),
                steps = listOf(
                    RecipeStep(1, "Sciogliere il midollo a fuoco dolce con 20g di burro.", 3),
                    RecipeStep(2, "Tostare il riso Carnaroli per 2 minuti.", 2),
                    RecipeStep(3, "Cuocere aggiungendo brodo bollente e unire lo zafferano a 3 minuti dal termine.", 14),
                    RecipeStep(4, "Mantecare fuori dal fuoco con burro freddo e Parmigiano.", 3)
                )
            ),
            Recipe(
                id = "test-filetto-rossini",
                title = "Filetto alla Rossini",
                category = RecipeCategory.SECONDI,
                station = KitchenStation.SECONDI,
                prepTimeMinutes = 18,
                servings = 2,
                allergens = listOf(Allergen.LATTE, Allergen.SOLFITI),
                miseEnPlace = "",
                description = "",
                ingredients = listOf(
                    RecipeIngredient("Filetto di manzo", 400.0, "g"),
                    RecipeIngredient("Scaloppa foie gras", 100.0, "g"),
                    RecipeIngredient("Pan brioche", 2.0, "fette"),
                    RecipeIngredient("Fondo bruno al Madeira", 150.0, "ml"),
                    RecipeIngredient("Tartufo nero", 10.0, "g"),
                    RecipeIngredient("Burro chiarificato", 30.0, "g")
                ),
                steps = listOf(
                    RecipeStep(1, "Tostare il pan brioche nel burro chiarificato.", 2),
                    RecipeStep(2, "Rosolare il filetto 3 minuti per lato (52°C al cuore).", 6),
                    RecipeStep(3, "Scottare il foie gras a calore vivo 45 secondi per lato.", 2),
                    RecipeStep(4, "Adagiare filetto e foie gras sul crostone, nappare col fondo bruno e affettare il tartufo.", 2)
                )
            ),
            Recipe(
                id = "test-tiramisu-sifone",
                title = "Tiramisù al Sifone",
                category = RecipeCategory.DOLCI,
                station = KitchenStation.PASTICCERIA,
                prepTimeMinutes = 15,
                servings = 6,
                allergens = listOf(Allergen.UOVA, Allergen.LATTE, Allergen.GLUTINE),
                miseEnPlace = "",
                description = "",
                ingredients = listOf(
                    RecipeIngredient("Mascarpone", 350.0, "g"),
                    RecipeIngredient("Tuorli", 80.0, "g"),
                    RecipeIngredient("Zucchero semolato", 90.0, "g"),
                    RecipeIngredient("Panna fresca 38%", 150.0, "ml"),
                    RecipeIngredient("Savoiardi", 180.0, "g"),
                    RecipeIngredient("Caffè espresso", 150.0, "ml"),
                    RecipeIngredient("Cacao amaro", 15.0, "g")
                ),
                steps = listOf(
                    RecipeStep(1, "Montare tuorli e zucchero, incorporare mascarpone e panna liquida.", 5),
                    RecipeStep(2, "Filtrare al colino, versare nel sifone da 1L e caricare 2 capsule N2O.", 3),
                    RecipeStep(3, "Bagnare i savoiardi nel caffè freddo, sifonare la crema e spolverare col cacao.", 2)
                )
            )
        )
        return importAndSaveRecipes(testRecipes)
    }

    private fun getInitialRecipes(): List<Recipe> {
        return listOf(
            Recipe(
                id = "grissini-1",
                title = "Grissini Stirati",
                category = RecipeCategory.LIEVITATI,
                station = KitchenStation.LIEVITATI_FORNO,
                prepTimeMinutes = 25,
                servings = 4,
                allergens = listOf(Allergen.GLUTINE, Allergen.SESAMO),
                miseEnPlace = "",
                drawableResId = R.drawable.recipe_grissini,
                description = "",
                ingredients = listOf(
                    RecipeIngredient("Farina Tipo 0 W260", 250.0, "g"),
                    RecipeIngredient("Acqua (22°C)", 140.0, "ml"),
                    RecipeIngredient("Olio extravergine d'oliva", 25.0, "g"),
                    RecipeIngredient("Lievito di birra fresco", 5.0, "g"),
                    RecipeIngredient("Sale fino", 5.0, "g"),
                    RecipeIngredient("Malto diastasico", 3.0, "g"),
                    RecipeIngredient("Semi di sesamo", 15.0, "g")
                ),
                steps = listOf(
                    RecipeStep(1, "Sciogliere lievito e malto nell'acqua a 22°C.", 2),
                    RecipeStep(2, "Impastare con la farina per 3 minuti, unire l'olio a filo e il sale fino a incordatura.", 8),
                    RecipeStep(3, "Lasciare lievitare in contenitore oliato coperto a 24°C per 60 minuti.", 60),
                    RecipeStep(4, "Tagliare strisce da 1 cm, stirare dalle estremità e disporre su teglia.", 5),
                    RecipeStep(5, "Cuocere a 200°C statico per 17 minuti fino a doratura.", 17)
                ),
                difficulty = "Professionale",
                isFavorite = true,
                createdAt = System.currentTimeMillis() - 10000000,
                notes = ""
            ),
            Recipe(
                id = "pane-rustico",
                title = "Pane Rustico",
                category = RecipeCategory.LIEVITATI,
                station = KitchenStation.LIEVITATI_FORNO,
                prepTimeMinutes = 180,
                servings = 8,
                allergens = listOf(Allergen.GLUTINE),
                miseEnPlace = "",
                drawableResId = R.drawable.recipe_pane,
                description = "",
                ingredients = listOf(
                    RecipeIngredient("Farina Manitoba W320", 500.0, "g"),
                    RecipeIngredient("Farina Tipo 1", 500.0, "g"),
                    RecipeIngredient("Acqua", 720.0, "ml"),
                    RecipeIngredient("Lievito madre solido", 160.0, "g"),
                    RecipeIngredient("Sale fino", 22.0, "g")
                ),
                steps = listOf(
                    RecipeStep(1, "Autolisi: unire le farine con 650 ml d'acqua e riposare 45 minuti.", 45),
                    RecipeStep(2, "Aggiungere il lievitante, l'acqua residua a filo e il sale fino a velo.", 10),
                    RecipeStep(3, "Eseguire 3 giri di pieghe ogni 30 minuti.", 90),
                    RecipeStep(4, "Formare le pagnotte e maturare a 4°C per 16 ore.", 120),
                    RecipeStep(5, "Cuocere a 240°C con vapore per 25 minuti, poi a 200°C valvola aperta per 20 minuti.", 45)
                ),
                difficulty = "Maestro Fornaio",
                isFavorite = true,
                createdAt = System.currentTimeMillis() - 8000000,
                notes = ""
            ),
            Recipe(
                id = "giardiniera-soluzione",
                title = "Giardiniera in Agrodolce",
                category = RecipeCategory.ANTIPASTI,
                station = KitchenStation.ANTIPASTI_GARDE_MANGER,
                prepTimeMinutes = 15,
                servings = 6,
                allergens = listOf(Allergen.SOLFITI, Allergen.SEDANO),
                miseEnPlace = "",
                drawableResId = R.drawable.recipe_giardiniera,
                description = "",
                ingredients = listOf(
                    RecipeIngredient("Aceto di vino bianco", 500.0, "ml"),
                    RecipeIngredient("Vino bianco secco", 500.0, "ml"),
                    RecipeIngredient("Acqua", 300.0, "ml"),
                    RecipeIngredient("Zucchero semolato", 50.0, "g"),
                    RecipeIngredient("Sale grosso", 30.0, "g"),
                    RecipeIngredient("Carote, sedano, cavolfiore e peperoni", 800.0, "g")
                ),
                steps = listOf(
                    RecipeStep(1, "Portare a bollore aceto, vino, acqua, zucchero e sale.", 5),
                    RecipeStep(2, "Sbollentare carote e cavolfiore per 4 minuti.", 4),
                    RecipeStep(3, "Unire peperoni e sedano e cuocere per altri 2 minuti.", 2),
                    RecipeStep(4, "Scolare le verdure nei vasi e coprire col liquido bollente filtrato.", 2)
                ),
                difficulty = "Professionale",
                isFavorite = false,
                createdAt = System.currentTimeMillis() - 5000000,
                notes = ""
            ),
            Recipe(
                id = "carbonara-perfetta",
                title = "Spaghetti alla Carbonara",
                category = RecipeCategory.PRIMI,
                station = KitchenStation.PRIMI,
                prepTimeMinutes = 20,
                servings = 4,
                allergens = listOf(Allergen.GLUTINE, Allergen.UOVA, Allergen.LATTE),
                miseEnPlace = "",
                drawableResId = R.drawable.recipe_carbonara,
                description = "",
                ingredients = listOf(
                    RecipeIngredient("Spaghetti", 400.0, "g"),
                    RecipeIngredient("Guanciale", 200.0, "g"),
                    RecipeIngredient("Tuorli", 5.0, "pz"),
                    RecipeIngredient("Uovo intero", 1.0, "pz"),
                    RecipeIngredient("Pecorino Romano DOP", 100.0, "g"),
                    RecipeIngredient("Pepe nero in grani", 5.0, "g")
                ),
                steps = listOf(
                    RecipeStep(1, "Rosolare il guanciale a listarelle a fuoco dolce per 8 minuti e tenere il grasso fuso.", 8),
                    RecipeStep(2, "Emulsionare tuorli, uovo, Pecorino, pepe macinato e 2 cucchiai di grasso tiepido.", 3),
                    RecipeStep(3, "Cuocere gli spaghetti in acqua salata e scolarli al dente.", 9),
                    RecipeStep(4, "Saltare la pasta in padella col grasso del guanciale e poca acqua di cottura.", 1),
                    RecipeStep(5, "Mantecare fuori dal fuoco con la crema d'uova e completare col guanciale croccante.", 2)
                ),
                difficulty = "Capo Partita",
                isFavorite = true,
                createdAt = System.currentTimeMillis() - 2000000,
                notes = ""
            ),
            Recipe(
                id = "filetto-pepe-verde",
                title = "Filetto al Pepe Verde",
                category = RecipeCategory.SECONDI,
                station = KitchenStation.SECONDI,
                prepTimeMinutes = 15,
                servings = 4,
                allergens = listOf(Allergen.LATTE, Allergen.SENAPE, Allergen.SOLFITI),
                miseEnPlace = "",
                description = "",
                ingredients = listOf(
                    RecipeIngredient("Filetto di manzo", 800.0, "g"),
                    RecipeIngredient("Pepe verde in salamoia", 25.0, "g"),
                    RecipeIngredient("Burro chiarificato", 40.0, "g"),
                    RecipeIngredient("Brandy", 50.0, "ml"),
                    RecipeIngredient("Panna fresca 38%", 160.0, "ml"),
                    RecipeIngredient("Fondo bruno", 80.0, "ml"),
                    RecipeIngredient("Senape di Digione", 10.0, "g"),
                    RecipeIngredient("Sale fino", 6.0, "g")
                ),
                steps = listOf(
                    RecipeStep(1, "Rosolare i medaglioni nel burro chiarificato 3 minuti per lato.", 6),
                    RecipeStep(2, "Unire il pepe verde, sfumare col Brandy e flambare.", 2),
                    RecipeStep(3, "Rimuovere la carne in caldo, aggiungere senape, fondo bruno e panna nel fondo di cottura.", 4),
                    RecipeStep(4, "Ridurre la salsa a densità nappante e servire sui filetti.", 3)
                ),
                difficulty = "Capo Partita",
                isFavorite = false,
                createdAt = System.currentTimeMillis() - 1500000,
                notes = ""
            ),
            Recipe(
                id = "crema-pasticcera-base",
                title = "Crema Pasticcera",
                category = RecipeCategory.DOLCI,
                station = KitchenStation.PASTICCERIA,
                prepTimeMinutes = 15,
                servings = 6,
                allergens = listOf(Allergen.LATTE, Allergen.UOVA),
                miseEnPlace = "",
                description = "",
                ingredients = listOf(
                    RecipeIngredient("Latte intero fresco", 400.0, "ml"),
                    RecipeIngredient("Panna fresca 35%", 100.0, "ml"),
                    RecipeIngredient("Tuorli", 120.0, "g"),
                    RecipeIngredient("Zucchero semolato", 140.0, "g"),
                    RecipeIngredient("Amido di mais", 22.0, "g"),
                    RecipeIngredient("Amido di riso", 18.0, "g"),
                    RecipeIngredient("Bacca di vaniglia", 1.0, "pz")
                ),
                steps = listOf(
                    RecipeStep(1, "Portare a sfiorare il bollore latte, panna e semi di vaniglia.", 5),
                    RecipeStep(2, "Lavorare tuorli, zucchero e amidi setacciati senza incorporare aria.", 2),
                    RecipeStep(3, "Stemperare col liquido caldo e cuocere a 83°C mescolando.", 4),
                    RecipeStep(4, "Abbattere a +4°C con pellicola a contatto.", 4)
                ),
                difficulty = "Pasticcere",
                isFavorite = true,
                createdAt = System.currentTimeMillis() - 1000000,
                notes = ""
            ),
            Recipe(
                id = "fondo-bruno-vitello",
                title = "Fondo Bruno di Vitello",
                category = RecipeCategory.BASI,
                station = KitchenStation.BASI_FONDI,
                prepTimeMinutes = 240,
                servings = 10,
                allergens = listOf(Allergen.SEDANO, Allergen.SOLFITI),
                miseEnPlace = "",
                description = "",
                ingredients = listOf(
                    RecipeIngredient("Ossa e parature di vitello", 2000.0, "g"),
                    RecipeIngredient("Carote", 200.0, "g"),
                    RecipeIngredient("Sedano", 150.0, "g"),
                    RecipeIngredient("Cipolle dorate", 250.0, "g"),
                    RecipeIngredient("Concentrato di pomodoro", 50.0, "g"),
                    RecipeIngredient("Vino rosso secco", 250.0, "ml"),
                    RecipeIngredient("Acqua fredda e ghiaccio", 4000.0, "ml")
                ),
                steps = listOf(
                    RecipeStep(1, "Tostare le ossa in forno a 220°C per 40 minuti.", 40),
                    RecipeStep(2, "Unire mirepoix e concentrato e tostare altri 15 minuti.", 15),
                    RecipeStep(3, "Trasferire in marmitta, deglassare la teglia col vino rosso e coprire con acqua fredda e ghiaccio.", 5),
                    RecipeStep(4, "Sobbollire per 3 ore schiumando, poi filtrare allo chinois.", 180)
                ),
                difficulty = "Professionale",
                isFavorite = false,
                createdAt = System.currentTimeMillis() - 500000,
                notes = ""
            )
        )
    }
}
