package com.pharmatrack.shared.models

import kotlinx.serialization.Serializable

@Serializable
enum class MovementType {
    IN, OUT, ADJUSTMENT, TRANSFER
}

@Serializable
data class StockMovement(
    val id: String = "",
    val itemId: String = "",
    val itemName: String = "",
    val movementType: MovementType = MovementType.ADJUSTMENT,
    val quantity: Int = 0,
    val previousStock: Int = 0,
    val newStock: Int = 0,
    val reason: String = "",
    val timestamp: Long = 0L
) {
    constructor() : this("", "", "", MovementType.ADJUSTMENT, 0, 0, 0, "", 0L)
}
