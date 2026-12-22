package com.example.model

data class StockItem(
    val id: String,
    val barcode: String,
    val name: String,
    val category: String,
    val quantity: Double,
    val unit: String = "kg",
    val minThreshold: Double = 5.0,
    val supplier: String = "Metro Cash & Carry",
    val unitCost: Double = 0.0,
    val location: String = "Magazzino Secco",
    val inShoppingList: Boolean = false,
    val orderQuantity: Double = 0.0,
    val lastUpdated: Long = System.currentTimeMillis()
) {
    val isLowStock: Boolean
        get() = quantity <= minThreshold
}
