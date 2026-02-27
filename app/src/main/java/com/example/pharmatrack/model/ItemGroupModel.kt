package com.example.pharmatrack.model

data class ItemGroupModel(
    val id: String = "",
    val name: String = "",
    val description: String = "",
    val iconName: String = "", // Icon identifier for UI
    val colorHex: String = "#305DCC", // Default blue color
    val itemCount: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    // No-argument constructor required for Firebase
    constructor() : this("", "", "", "", "#305DCC", 0, 0L, 0L)
}
