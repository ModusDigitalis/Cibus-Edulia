package com.example.data

import com.example.model.Recipe
import com.example.model.StockItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

class StockRepository {
    companion object {
        @Volatile
        private var INSTANCE: StockRepository? = null

        fun getInstance(): StockRepository {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: StockRepository().also { INSTANCE = it }
            }
        }
    }

    private val _stockItems = MutableStateFlow<List<StockItem>>(getInitialStock())
    val stockItems: StateFlow<List<StockItem>> = _stockItems.asStateFlow()

    fun findByBarcode(barcode: String): StockItem? {
        val clean = barcode.trim()
        return _stockItems.value.find { it.barcode == clean }
    }

    fun addOrUpdate(item: StockItem) {
        val current = _stockItems.value.toMutableList()
        val index = current.indexOfFirst { it.id == item.id || it.barcode == item.barcode }
        if (index >= 0) {
            current[index] = item.copy(lastUpdated = System.currentTimeMillis())
        } else {
            current.add(0, item.copy(lastUpdated = System.currentTimeMillis()))
        }
        _stockItems.value = current
    }

    fun adjustQuantity(id: String, delta: Double) {
        _stockItems.value = _stockItems.value.map { item ->
            if (item.id == id) {
                val newQty = (item.quantity + delta).coerceAtLeast(0.0)
                item.copy(
                    quantity = newQty,
                    inShoppingList = item.inShoppingList || (newQty <= item.minThreshold),
                    lastUpdated = System.currentTimeMillis()
                )
            } else item
        }
    }

    fun toggleShoppingList(id: String) {
        _stockItems.value = _stockItems.value.map { item ->
            if (item.id == id) {
                val nextState = !item.inShoppingList
                val suggestedOrder = if (nextState) (item.minThreshold * 2 - item.quantity).coerceAtLeast(1.0) else 0.0
                item.copy(inShoppingList = nextState, orderQuantity = suggestedOrder)
            } else item
        }
    }

    fun setOrderQuantity(id: String, orderQty: Double) {
        _stockItems.value = _stockItems.value.map { item ->
            if (item.id == id) item.copy(orderQuantity = orderQty, inShoppingList = orderQty > 0) else item
        }
    }

    fun deleteStockItem(id: String) {
        _stockItems.value = _stockItems.value.filter { it.id != id }
    }

    fun clearAllStock() {
        _stockItems.value = emptyList()
    }

    fun deductRecipeIngredients(recipe: Recipe, batchMultiplier: Double = 1.0): List<String> {
        val deductedNames = mutableListOf<String>()
        val current = _stockItems.value.toMutableList()

        recipe.ingredients.forEach { ing ->
            val neededGrams = ing.amount * batchMultiplier
            val matchIndex = current.indexOfFirst {
                it.name.contains(ing.name, ignoreCase = true) || ing.name.contains(it.name, ignoreCase = true)
            }
            if (matchIndex >= 0) {
                val stockItem = current[matchIndex]
                val toDeduct = if (stockItem.unit.equals("kg", ignoreCase = true) && ing.unit.equals("g", ignoreCase = true)) {
                    neededGrams / 1000.0
                } else if (stockItem.unit.equals("L", ignoreCase = true) && ing.unit.equals("ml", ignoreCase = true)) {
                    neededGrams / 1000.0
                } else {
                    neededGrams
                }
                val newQty = (stockItem.quantity - toDeduct).coerceAtLeast(0.0)
                current[matchIndex] = stockItem.copy(
                    quantity = newQty,
                    inShoppingList = stockItem.inShoppingList || (newQty <= stockItem.minThreshold)
                )
                deductedNames.add("${stockItem.name}: -${String.format("%.2f", toDeduct)} ${stockItem.unit}")
            }
        }
        _stockItems.value = current
        return deductedNames
    }

    fun generateOrderTxt(): String {
        val toOrder = _stockItems.value.filter { it.inShoppingList || it.isLowStock }
        return buildString {
            appendLine("=== ORDINE FORNITORI / LISTA SPESA CUCINA ===")
            appendLine("Data: ${java.text.SimpleDateFormat("dd/MM/yyyy HH:mm", java.util.Locale.ITALY).format(java.util.Date())}")
            appendLine("Totale articoli da ordinare: ${toOrder.size}")
            appendLine("==============================================")
            toOrder.groupBy { it.supplier }.forEach { (supplier, items) ->
                appendLine("\nFORNITORE: ${supplier.uppercase()}")
                items.forEach { item ->
                    val qtyToOrder = if (item.orderQuantity > 0) item.orderQuantity else (item.minThreshold * 2 - item.quantity).coerceAtLeast(1.0)
                    appendLine("• [ ] ${item.name}: ${String.format("%.1f", qtyToOrder)} ${item.unit} (Giacenza attuale: ${item.quantity} ${item.unit} | Barcode: ${item.barcode})")
                }
            }
            appendLine("\nNote di consegna: Scarico merci ore 07:00 - 10:00 presso cucina.")
        }
    }

    fun resetToDefaults() {
        _stockItems.value = getInitialStock()
    }

    fun zeroStockForInventory() {
        _stockItems.value = _stockItems.value.map { it.copy(quantity = 0.0, lastUpdated = System.currentTimeMillis()) }
    }

    fun markAllLowStockForOrder(): Int {
        var count = 0
        _stockItems.value = _stockItems.value.map { item ->
            if (item.quantity <= item.minThreshold || item.inShoppingList) {
                count++
                val needed = (item.minThreshold * 2 - item.quantity).coerceAtLeast(1.0)
                item.copy(inShoppingList = true, orderQuantity = needed)
            } else item
        }
        return count
    }

    private fun getInitialStock(): List<StockItem> {
        return listOf(
            StockItem(
                id = "stk-1",
                barcode = "8001234567890",
                name = "Farina Manitoba W350 Sacco 25kg",
                category = "Farine",
                quantity = 3.5,
                unit = "kg",
                minThreshold = 10.0,
                supplier = "Metro Cash & Carry",
                unitCost = 1.20,
                location = "Magazzino Farine",
                inShoppingList = true,
                orderQuantity = 50.0
            ),
            StockItem(
                id = "stk-2",
                barcode = "8002345678901",
                name = "Guanciale Stagionato di Norcia",
                category = "Carni & Salumi",
                quantity = 1.2,
                unit = "kg",
                minThreshold = 3.0,
                supplier = "Marr Alimentari",
                unitCost = 16.50,
                location = "Cella Salumi +4°C",
                inShoppingList = true,
                orderQuantity = 6.0
            ),
            StockItem(
                id = "stk-3",
                barcode = "8003456789012",
                name = "Pecorino Romano DOP Stagionato",
                category = "Latticini",
                quantity = 4.8,
                unit = "kg",
                minThreshold = 2.0,
                supplier = "Caseificio Laziale",
                unitCost = 14.00,
                location = "Cella Formaggi +4°C",
                inShoppingList = false
            ),
            StockItem(
                id = "stk-4",
                barcode = "8004567890123",
                name = "Olio Extravergine d'Oliva 100% Italiano Latta 5L",
                category = "Oli & Condimenti",
                quantity = 15.0,
                unit = "L",
                minThreshold = 10.0,
                supplier = "Frantoio Locale",
                unitCost = 9.80,
                location = "Dispensa Principale",
                inShoppingList = false
            ),
            StockItem(
                id = "stk-5",
                barcode = "8005678901234",
                name = "Riso Carnaroli Autentico Superfino 5kg",
                category = "Riso & Cereali",
                quantity = 2.0,
                unit = "kg",
                minThreshold = 8.0,
                supplier = "Riseria Vercellese",
                unitCost = 3.20,
                location = "Magazzino Secco",
                inShoppingList = true,
                orderQuantity = 20.0
            ),
            StockItem(
                id = "stk-6",
                barcode = "8006789012345",
                name = "Aceto di Vino Bianco Secco Tanica 5L",
                category = "Oli & Condimenti",
                quantity = 8.0,
                unit = "L",
                minThreshold = 5.0,
                supplier = "Metro Cash & Carry",
                unitCost = 1.80,
                location = "Magazzino Secco",
                inShoppingList = false
            )
        )
    }
}
