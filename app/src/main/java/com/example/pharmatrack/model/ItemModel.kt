package com.example.pharmatrack.model

data class ItemModel(
    val id: String = "",
    val name: String = "",
    val description: String = "",
    val category: String = "",
    val groupId: String = "", // Reference to ItemGroupModel
    val price: Double = 0.0,
    val stockQuantity: Int = 0,
    val unitOfMeasure: String = "", // e.g., tablet, bottle, strip
    val expiryDate: Long = 0L, // Timestamp
    val barcode: String = "",
    val imageUrl: String = "",
    val manufacturer: String = "",
    val reorderLevel: Int = 10, // Minimum stock before reorder alert
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    // No-argument constructor required for Firebase
    constructor() : this("", "", "", "", "", 0.0, 0, "", 0L, "", "", "", 10, 0L, 0L)
}
