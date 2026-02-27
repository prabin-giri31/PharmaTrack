package com.example.pharmatrack.model

data class InventoryModel(
    val itemId: String = "",
    val itemName: String = "",
    val category: String = "",
    val stockOnHand: Int = 0,
    val minStock: Int = 0,
    val maxStock: Int = 100,
    val location: String = "",
    val unitPrice: Double = 0.0,
    val lastUpdated: Long = System.currentTimeMillis(),
    val barcode: String = "",
    val supplier: String = ""
) {
    // No-argument constructor required for Firebase
    constructor() : this("", "", "", 0, 0, 100, "", 0.0, 0L, "", "")
    
    val stockValue: Double get() = stockOnHand * unitPrice
    val isLowStock: Boolean get() = stockOnHand <= minStock
    val isOverStock: Boolean get() = stockOnHand > maxStock
    val stockPercentage: Float get() = if (maxStock > 0) (stockOnHand.toFloat() / maxStock.toFloat()).coerceIn(0f, 1f) else 0f
    val reorderQuantity: Int get() = (maxStock - stockOnHand).coerceAtLeast(0)
}

data class ReorderAlert(
    val id: String = "",
    val itemId: String = "",
    val itemName: String = "",
    val currentStock: Int = 0,
    val minStock: Int = 0,
    val suggestedReorder: Int = 0,
    val reorderReason: String = "",
    val priority: ReorderPriority = ReorderPriority.MEDIUM,
    val createdAt: Long = System.currentTimeMillis(),
    val isAcknowledged: Boolean = false,
    val acknowledgedAt: Long? = null,
    val acknowledgedBy: String? = null
) {
    // No-argument constructor required for Firebase
    constructor() : this("", "", "", 0, 0, 0, "", ReorderPriority.MEDIUM, 0L, false, null, null)
}

enum class ReorderPriority {
    LOW, MEDIUM, HIGH, CRITICAL
}

data class InventorySummary(
    val totalItems: Int = 0,
    val totalStockValue: Double = 0.0,
    val lowStockCount: Int = 0,
    val outOfStockCount: Int = 0,
    val overStockCount: Int = 0,
    val recentMovements: Int = 0,
    val pendingReorders: Int = 0
)
