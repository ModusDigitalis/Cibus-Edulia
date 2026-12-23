package com.example.data

import android.content.Context
import com.example.model.KitchenTask
import com.example.model.Recipe
import com.example.model.ShoppingCategory
import com.example.model.ShoppingItem
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class ShoppingListRepository(
    private val context: Context? = null
) {
    companion object {
        @Volatile
        private var INSTANCE: ShoppingListRepository? = null

        fun getInstance(context: Context): ShoppingListRepository {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: ShoppingListRepository(context.applicationContext).also { INSTANCE = it }
            }
        }
    }

    private val cacheFileName = "shopping_list_cache.json"
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _items = MutableStateFlow<List<ShoppingItem>>(loadItems())
    val items: StateFlow<List<ShoppingItem>> = _items.asStateFlow()

    private fun loadItems(): List<ShoppingItem> {
        if (context == null) return emptyList()
        return try {
            val file = File(context.filesDir, cacheFileName)
            if (!file.exists()) return emptyList()
            val arr = JSONArray(file.readText())
            (0 until arr.length()).mapNotNull { idx ->
                val obj = arr.optJSONObject(idx) ?: return@mapNotNull null
                val name = obj.optString("name", "").trim()
                if (name.isEmpty()) return@mapNotNull null
                ShoppingItem(
                    id = obj.optString("id", UUID.randomUUID().toString()),
                    name = name,
                    quantity = obj.optString("quantity", ""),
                    category = obj.optString("category", ShoppingCategory.ALTRO.displayName)
                        .ifBlank { ShoppingCategory.ALTRO.displayName },
                    note = obj.optString("note", ""),
                    checked = obj.optBoolean("checked", false),
                    sourceRecipeTitle = obj.optString("sourceRecipeTitle", "").ifBlank { null },
                    createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun persist(list: List<ShoppingItem>) {
        if (context == null) return
        ioScope.launch {
            try {
                val arr = JSONArray()
                list.forEach { item ->
                    val obj = JSONObject().apply {
                        put("id", item.id)
                        put("name", item.name)
                        put("quantity", item.quantity)
                        put("category", item.category)
                        put("note", item.note)
                        put("checked", item.checked)
                        put("sourceRecipeTitle", item.sourceRecipeTitle ?: "")
                        put("createdAt", item.createdAt)
                    }
                    arr.put(obj)
                }
                File(context.filesDir, cacheFileName).writeText(arr.toString())
            } catch (_: Exception) {
            }
        }
    }

    private fun updateItems(transform: (List<ShoppingItem>) -> List<ShoppingItem>) {
        val next = transform(_items.value)
        _items.value = next
        persist(next)
    }

    fun addItem(
        name: String,
        quantity: String = "",
        category: String = ShoppingCategory.ALTRO.displayName,
        note: String = "",
        sourceRecipeTitle: String? = null
    ) {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) return
        val newItem = ShoppingItem(
            id = "shop-${UUID.randomUUID()}",
            name = cleanName,
            quantity = quantity.trim(),
            category = category.trim().ifBlank { ShoppingCategory.ALTRO.displayName },
            note = note.trim(),
            checked = false,
            sourceRecipeTitle = sourceRecipeTitle?.trim()?.ifBlank { null },
            createdAt = System.currentTimeMillis()
        )
        updateItems { listOf(newItem) + it }
    }

    fun updateItem(updated: ShoppingItem) {
        val cleanName = updated.name.trim()
        if (cleanName.isEmpty()) return
        updateItems { list ->
            list.map {
                if (it.id == updated.id) updated.copy(
                    name = cleanName,
                    quantity = updated.quantity.trim(),
                    category = updated.category.trim().ifBlank { ShoppingCategory.ALTRO.displayName },
                    note = updated.note.trim()
                ) else it
            }
        }
    }

    fun toggleChecked(id: String) {
        updateItems { list ->
            list.map { if (it.id == id) it.copy(checked = !it.checked) else it }
        }
    }

    fun deleteItem(id: String) {
        updateItems { list -> list.filterNot { it.id == id } }
    }

    fun clearChecked() {
        updateItems { list -> list.filterNot { it.checked } }
    }

    fun clearAll() {
        updateItems { emptyList() }
    }

    fun reorderItems(fromId: String, toId: String) {
        if (fromId == toId) return
        updateItems { list ->
            val mutable = list.toMutableList()
            val fromIdx = mutable.indexOfFirst { it.id == fromId }
            val toIdx = mutable.indexOfFirst { it.id == toId }
            if (fromIdx < 0 || toIdx < 0 || fromIdx == toIdx) return@updateItems list
            val moved = mutable.removeAt(fromIdx)
            mutable.add(toIdx, moved)
            mutable
        }
    }

    fun moveItemToCategory(id: String, category: String) {
        val cleanCat = category.trim().ifBlank { ShoppingCategory.ALTRO.displayName }
        updateItems { list ->
            list.map { if (it.id == id) it.copy(category = cleanCat) else it }
        }
    }

    fun guessCategoryForName(name: String): String = guessCategory(name).displayName

    fun importFromRecipe(recipe: Recipe, targetServings: Int): Int {
        if (recipe.ingredients.isEmpty()) return 0
        val base = recipe.servings.coerceAtLeast(1).toDouble()
        val factor = targetServings.coerceAtLeast(1).toDouble() / base
        var added = 0
        updateItems { current ->
            val mutable = current.toMutableList()
            recipe.ingredients.forEach { ing ->
                val cleanName = ing.name.trim()
                if (cleanName.isEmpty()) return@forEach
                val scaled = ing.amount * factor
                val qtyStr = if (scaled > 0.0) {
                    val formatted = if (scaled >= 100.0 || scaled % 1.0 == 0.0) {
                        String.format(Locale.US, "%.0f", scaled)
                    } else {
                        String.format(Locale.US, "%.1f", scaled)
                    }
                    "$formatted ${ing.unit}".trim()
                } else ""
                val existingIdx = mutable.indexOfFirst { !it.checked && it.name.equals(cleanName, ignoreCase = true) }
                if (existingIdx >= 0) {
                    val old = mutable[existingIdx]
                    val mergedNote = listOfNotNull(
                        old.note.ifBlank { null },
                        if (qtyStr.isNotBlank() && qtyStr != old.quantity) "+ $qtyStr (${recipe.title})" else null
                    ).joinToString(" • ")
                    mutable[existingIdx] = old.copy(
                        quantity = old.quantity.ifBlank { qtyStr },
                        note = mergedNote
                    )
                } else {
                    mutable.add(
                        0,
                        ShoppingItem(
                            id = "shop-${UUID.randomUUID()}",
                            name = cleanName,
                            quantity = qtyStr,
                            category = guessCategory(cleanName).displayName,
                            note = ing.note?.trim().orEmpty(),
                            checked = false,
                            sourceRecipeTitle = recipe.title,
                            createdAt = System.currentTimeMillis()
                        )
                    )
                    added++
                }
            }
            mutable
        }
        return added
    }

    fun importFromPlannerTasks(tasks: List<KitchenTask>, recipes: List<Recipe>): Int {
        val totals = linkedMapOf<String, Pair<String, Double>>() // key -> (unit, total)
        val displayNames = linkedMapOf<String, String>()
        tasks.forEach { task ->
            val rId = task.recipeId ?: return@forEach
            val recipe = recipes.firstOrNull { it.id == rId } ?: return@forEach
            val portions = if (task.portions > 0) task.portions else recipe.servings
            val factor = portions.toDouble() / recipe.servings.coerceAtLeast(1).toDouble()
            recipe.ingredients.forEach { ing ->
                val cleanName = ing.name.trim()
                if (cleanName.isEmpty()) return@forEach
                val normUnit = ing.unit.trim().lowercase(Locale.US)
                val key = "${cleanName.lowercase(Locale.US)}|$normUnit"
                displayNames.putIfAbsent(key, cleanName)
                val prev = totals[key]
                val nextVal = (prev?.second ?: 0.0) + (ing.amount * factor)
                totals[key] = ing.unit.trim() to nextVal
            }
        }
        if (totals.isEmpty()) return 0
        var added = 0
        updateItems { current ->
            val mutable = current.toMutableList()
            totals.forEach { (key, unitAndTotal) ->
                val cleanName = displayNames[key] ?: return@forEach
                val (unit, total) = unitAndTotal
                val qtyStr = if (total > 0.0) {
                    val formatted = if (total >= 100.0 || total % 1.0 == 0.0) {
                        String.format(Locale.US, "%.0f", total)
                    } else {
                        String.format(Locale.US, "%.1f", total)
                    }
                    "$formatted $unit".trim()
                } else ""
                val existingIdx = mutable.indexOfFirst { !it.checked && it.name.equals(cleanName, ignoreCase = true) }
                if (existingIdx >= 0) {
                    val old = mutable[existingIdx]
                    mutable[existingIdx] = old.copy(
                        quantity = qtyStr.ifBlank { old.quantity },
                        sourceRecipeTitle = old.sourceRecipeTitle ?: "To-Do Linea"
                    )
                } else {
                    mutable.add(
                        0,
                        ShoppingItem(
                            id = "shop-${UUID.randomUUID()}",
                            name = cleanName,
                            quantity = qtyStr,
                            category = guessCategory(cleanName).displayName,
                            checked = false,
                            sourceRecipeTitle = "To-Do Linea",
                            createdAt = System.currentTimeMillis()
                        )
                    )
                    added++
                }
            }
            mutable
        }
        return added
    }

    fun exportTxt(): String {
        val current = _items.value
        val pending = current.filterNot { it.checked }
        val done = current.filter { it.checked }
        val dateStr = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.ITALY).format(Date())
        return buildString {
            appendLine("=== LISTA SPESA • CIBUS EDULIA ===")
            appendLine("Data: $dateStr")
            appendLine("Da comprare: ${pending.size} | Presi: ${done.size}")
            appendLine("==================================")
            pending.groupBy { it.category }.forEach { (cat, list) ->
                appendLine("\n${cat.uppercase(Locale.ITALY)}")
                list.forEach { item ->
                    val qty = if (item.quantity.isNotBlank()) " — ${item.quantity}" else ""
                    val note = if (item.note.isNotBlank()) " (${item.note})" else ""
                    appendLine("• [ ] ${item.name}$qty$note")
                }
            }
            if (done.isNotEmpty()) {
                appendLine("\nPRESI / COMPLETATI")
                done.forEach { item ->
                    val qty = if (item.quantity.isNotBlank()) " — ${item.quantity}" else ""
                    appendLine("• [x] ${item.name}$qty")
                }
            }
        }
    }

    private fun guessCategory(name: String): ShoppingCategory {
        val n = name.lowercase(Locale.ITALY)
        return when {
            listOf("pomodor", "cipoll", "agli", "carot", "sedan", "zucchin", "melanzan", "peperon", "insalat", "basilic", "prezzemol", "limon", "patat", "fungh", "rucol", "spina", "verdura", "erbe").any { n.contains(it) } -> ShoppingCategory.ORTOFRUTTA
            listOf("latte", "burro", "pann", "uov", "tuorl", "formagg", "parmigian", "pecorin", "mozzarell", "ricott", "mascarpon", "yogurt").any { n.contains(it) } -> ShoppingCategory.LATTICINI
            listOf("carn", "poll", "manz", "maial", "guancial", "pancett", "prosciutt", "salsicc", "pesc", "salmon", "tonn", "gamber", "cozz", "vongol", "merluzz").any { n.contains(it) } -> ShoppingCategory.CARNI_PESCE
            listOf("farin", "past", "ris", "zuccher", "sal", "pep", "lievit", "pane", "pangrattat", "spezi", "cioccolat", "caca", "miel", "conserv").any { n.contains(it) } -> ShoppingCategory.DISPENSA
            listOf("olio", "acet", "vin", "birr", "acqu", "brod", "succo", "sals", "soia").any { n.contains(it) } -> ShoppingCategory.OLI_BEVANDE
            listOf("surgelat", "gelat", "ghiacc").any { n.contains(it) } -> ShoppingCategory.SURGELATI
            listOf("detersiv", "carta", "guant", "pellicol", "allumin", "spugn", "sacchett").any { n.contains(it) } -> ShoppingCategory.PULIZIA
            else -> ShoppingCategory.ALTRO
        }
    }
}
