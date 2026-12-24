package com.example.data

import com.example.model.Allergen
import com.example.model.KitchenStation
import com.example.model.Recipe
import com.example.model.RecipeCategory
import com.example.model.RecipeIngredient
import com.example.model.RecipeStep
import java.util.UUID

object TxtRecipeParser {

    /**
     * Serializes a Recipe into clean, standardized .txt format for professional kitchens.
     */
    fun toTxt(recipe: Recipe): String {
        return buildString {
            appendLine("=== SCHEDA TECNICA RICETTA - BRIGATA PROFESSIONALE ===")
            if (recipe.id.isNotBlank()) {
                appendLine("ID: ${recipe.id}")
            }
            appendLine("TITOLO: ${recipe.title}")
            appendLine("CATEGORIA: ${recipe.effectiveCategoryName}")
            appendLine("PARTITA: ${recipe.station.displayName}")
            appendLine("RESA: ${recipe.servings} porzioni")
            appendLine("TEMPO: ${recipe.prepTimeMinutes} min")
            if (recipe.allergens.isNotEmpty()) {
                appendLine("ALLERGENI: ${recipe.allergens.joinToString(", ") { it.displayName }}")
            }
            if (!recipe.imageUrl.isNullOrBlank()) {
                appendLine("FOTO: ${recipe.imageUrl}")
            }
            if (recipe.isFavorite) {
                appendLine("PREFERITO: true")
            }
            if (recipe.miseEnPlace.isNotBlank()) {
                appendLine("MISE EN PLACE: ${recipe.miseEnPlace}")
            }
            appendLine()
            appendLine("DESCRIZIONE:")
            appendLine(recipe.description)
            appendLine()
            appendLine("INGREDIENTI:")
            recipe.ingredients.forEach { ing ->
                val amountStr = if (ing.amount % 1.0 == 0.0) ing.amount.toInt().toString() else String.format("%.1f", ing.amount)
                val noteStr = if (!ing.note.isNullOrBlank()) " (${ing.note})" else ""
                appendLine("- ${ing.name}: $amountStr ${ing.unit}$noteStr")
            }
            appendLine()
            appendLine("PROCEDIMENTO:")
            recipe.steps.forEach { step ->
                val timerStr = if (step.timerMinutes != null && step.timerMinutes > 0) " [${step.timerMinutes} min]" else ""
                appendLine("${step.stepNumber}. ${step.instruction}$timerStr")
            }
            if (recipe.notes.isNotBlank()) {
                appendLine()
                appendLine("NOTE CHEF:")
                appendLine(recipe.notes)
            }
            appendLine("======================================================")
        }
    }

    /**
     * Parses raw .txt string (from pasted text or scanned OCR) into a Recipe object.
     */
    fun parseTxt(rawText: String): Recipe {
        val lines = rawText.lines().map { it.trim() }

        var parsedId: String? = null
        var title = "Nuova Ricetta Professionale"
        var category = RecipeCategory.PRIMI
        var customCategory = ""
        var station = KitchenStation.TUTTE
        var servings = 4
        var prepTime = 30
        val allergens = mutableListOf<Allergen>()
        var miseEnPlace = ""
        var imageUrl: String? = null
        var isFavorite = false
        val descriptionLines = mutableListOf<String>()
        val ingredients = mutableListOf<RecipeIngredient>()
        val steps = mutableListOf<RecipeStep>()
        val notesLines = mutableListOf<String>()

        var currentSection = ""

        for (line in lines) {
            if (line.isBlank() || line.startsWith("===")) continue

            val upper = line.uppercase()

            if (upper.startsWith("ID:")) {
                parsedId = line.substringAfter(":").trim().ifBlank { null }
                continue
            }
            if (upper.startsWith("FOTO:") || upper.startsWith("IMMAGINE:") || upper.startsWith("IMAGE:")) {
                imageUrl = line.substringAfter(":").trim().ifBlank { null }
                continue
            }
            if (upper.startsWith("PREFERITO:")) {
                isFavorite = line.substringAfter(":").trim().toBoolean()
                continue
            }
            if (upper.startsWith("COSTO:") || upper.startsWith("LIVELLO COSTO:") || upper.startsWith("FOOD COST:") || upper.startsWith("PREZZO:") || upper.startsWith("PREZZO CONSIGLIATO:") || upper.startsWith("CONSERVAZIONE:")) {
                continue
            }
            if (upper.startsWith("TITOLO:") || upper.startsWith("RICETTA:") || upper.startsWith("NOME:")) {
                title = line.substringAfter(":").trim()
                currentSection = ""
                continue
            }
            if (upper.startsWith("CATEGORIA:")) {
                val catStr = line.substringAfter(":").trim()
                val mappedEnum = RecipeCategory.values().find { it.displayName.equals(catStr, ignoreCase = true) }
                category = mappedEnum ?: RecipeCategory.PRIMI
                customCategory = catStr
                continue
            }
            if (upper.startsWith("PARTITA:") || upper.startsWith("LINEA:")) {
                val partStr = line.substringAfter(":").trim()
                station = KitchenStation.values().find { it.displayName.contains(partStr, ignoreCase = true) } ?: KitchenStation.TUTTE
                continue
            }
            if (upper.startsWith("RESA:") || upper.startsWith("PORZIONI:")) {
                val num = Regex("\\d+").find(line.substringAfter(":"))?.value
                servings = num?.toIntOrNull() ?: 4
                continue
            }
            if (upper.startsWith("TEMPO:") || upper.startsWith("TEMPO PREP:")) {
                val num = Regex("\\d+").find(line.substringAfter(":"))?.value
                prepTime = num?.toIntOrNull() ?: 30
                continue
            }
            if (upper.startsWith("ALLERGENI:")) {
                val allStr = line.substringAfter(":").lowercase()
                Allergen.values().forEach { allergen ->
                    if (allStr.contains(allergen.displayName.lowercase()) || allStr.contains(allergen.code.lowercase())) {
                        allergens.add(allergen)
                    }
                }
                continue
            }
            if (upper.startsWith("MISE EN PLACE:")) {
                miseEnPlace = line.substringAfter(":").trim()
                continue
            }

            // Section markers
            if (upper == "DESCRIZIONE:") {
                currentSection = "DESCRIZIONE"
                continue
            }
            if (upper == "INGREDIENTI:") {
                currentSection = "INGREDIENTI"
                continue
            }
            if (upper == "PROCEDIMENTO:" || upper == "PREPARAZIONE:" || upper == "PASSAGGI:") {
                currentSection = "PROCEDIMENTO"
                continue
            }
            if (upper.startsWith("NOTE") || upper.startsWith("NOTE CHEF:")) {
                currentSection = "NOTE"
                continue
            }

            // Parsing section contents
            when (currentSection) {
                "DESCRIZIONE" -> {
                    descriptionLines.add(line)
                }
                "INGREDIENTI" -> {
                    val cleanLine = line.removePrefix("-").removePrefix("•").removePrefix("*").trim()
                    if (cleanLine.isNotBlank()) {
                        val parts = cleanLine.split(":")
                        if (parts.size >= 2) {
                            val ingName = parts[0].trim()
                            val qtyPart = parts[1].trim()
                            val qtyMatch = Regex("([\\d.,]+)\\s*([a-zA-Z%]+)?(.*)").find(qtyPart)
                            val amount = qtyMatch?.groupValues?.getOrNull(1)?.replace(",", ".")?.toDoubleOrNull() ?: 1.0
                            val unit = qtyMatch?.groupValues?.getOrNull(2)?.trim()?.ifBlank { "g" } ?: "g"
                            val note = qtyMatch?.groupValues?.getOrNull(3)?.trim()?.removePrefix("(")?.removeSuffix(")")
                            ingredients.add(RecipeIngredient(ingName, amount, unit, note))
                        } else {
                            val match = Regex("([\\d.,]+)\\s*([a-zA-Z]+)?\\s+(.*)").find(cleanLine)
                            if (match != null) {
                                val amount = match.groupValues[1].replace(",", ".").toDoubleOrNull() ?: 1.0
                                val unit = match.groupValues[2].ifBlank { "g" }
                                val name = match.groupValues[3]
                                ingredients.add(RecipeIngredient(name, amount, unit))
                            } else {
                                ingredients.add(RecipeIngredient(cleanLine, 1.0, "pz"))
                            }
                        }
                    }
                }
                "PROCEDIMENTO" -> {
                    val cleanStep = line.replaceFirst(Regex("^\\d+[.)]\\s*"), "").trim()
                    if (cleanStep.isNotBlank()) {
                        val timerMatch = Regex("\\[(\\d+)\\s*(?:min|m)?\\]", RegexOption.IGNORE_CASE).find(cleanStep)
                        val timerMinutes = timerMatch?.groupValues?.getOrNull(1)?.toIntOrNull()

                        var instruction = cleanStep
                        if (timerMatch != null) instruction = instruction.replace(timerMatch.value, "").trim()
                        instruction = instruction.replace(Regex("\\{[^}]*\\}"), "").trim()

                        steps.add(RecipeStep(
                            stepNumber = steps.size + 1,
                            instruction = instruction,
                            timerMinutes = timerMinutes
                        ))
                    }
                }
                "NOTE" -> {
                    notesLines.add(line)
                }
                else -> {
                    if (line.startsWith("-") || line.startsWith("•") || line.startsWith("*")) {
                        val cleanLine = line.removePrefix("-").removePrefix("•").removePrefix("*").trim()
                        ingredients.add(RecipeIngredient(cleanLine, 1.0, "pz"))
                    } else if (Regex("^\\d+[.)]").containsMatchIn(line)) {
                        val cleanStep = line.replaceFirst(Regex("^\\d+[.)]\\s*"), "").trim()
                        steps.add(RecipeStep(steps.size + 1, cleanStep))
                    }
                }
            }
        }

        if (ingredients.isEmpty()) {
            ingredients.add(RecipeIngredient("Ingredienti come da comanda", 1.0, "servizio"))
        }
        if (steps.isEmpty()) {
            steps.add(RecipeStep(1, "Procedere alla preparazione secondo protocollo di cucina."))
        }

        return Recipe(
            id = parsedId ?: UUID.randomUUID().toString(),
            title = title,
            category = category,
            station = station,
            prepTimeMinutes = prepTime,
            servings = servings,
            allergens = allergens,
            miseEnPlace = miseEnPlace,
            imageUrl = imageUrl,
            isFavorite = isFavorite,
            description = if (descriptionLines.isNotEmpty()) descriptionLines.joinToString(" ") else "Scheda tecnica di produzione professionale.",
            ingredients = ingredients,
            steps = steps,
            notes = notesLines.joinToString("\n"),
            customCategory = customCategory
        )
    }

    /**
     * Generates a sample template .txt that the chef can copy and fill out.
     */
    fun getSampleTemplateTxt(): String {
        return """
TITOLO: Risotto ai Funghi Porcini e Timo
CATEGORIA: Primi
PARTITA: Primi Piatti
RESA: 12 porzioni
TEMPO: 25 min
ALLERGENI: Latte/Lattosio, Sedano
MISE EN PLACE: Brodo vegetale caldo a 90°C, burro ghiacciato a cubetti

DESCRIZIONE:
Risotto mantecato all'onda con porcini freschi trifolati, brodo vegetale aromatico e Parmigiano Reggiano 24 mesi.

INGREDIENTI:
- Riso Carnaroli superfino: 1200 g
- Funghi Porcini freschi (o surgelati IQF): 800 g
- Scalogno tritato finemente: 100 g
- Vino bianco secco: 200 ml
- Brodo vegetale: 3000 ml
- Burro di malga ghiacciato: 150 g
- Parmigiano Reggiano 24 mesi grattugiato: 120 g
- Timo fresco e prezzemolo: 10 g
- Olio EVO: 50 ml
- Sale e pepe bianco: qb

PROCEDIMENTO:
1. Pulisci e taglia i porcini a fette regolari. Trifolali vivacemente in padella con olio e timo per 4 minuti. [4 min]
2. Tosta il riso a secco in casseruola d'alluminio a 160°C finché i chicchi non sono caldi e traslucidi. [3 min]
3. Sfuma col vino bianco e lascia evaporare completamente l'alcool. [2 min]
4. Bagna con brodo bollente mescolando regolarmente per 14 minuti. [14 min]
5. Unisci i porcini trifolati al 12° minuto di cottura.
6. A fuoco spento manteca con burro ghiacciato e Parmigiano creando l'onda vellutata. Riposo 1 minuto prima di impiattare. [1 min]

NOTE CHEF:
Il burro freddissimo da freezer favorisce l'emulsione perfetta coi grassi e l'amido rilasciato dal riso.
        """.trimIndent()
    }
}
