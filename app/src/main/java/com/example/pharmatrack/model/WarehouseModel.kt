package com.example.pharmatrack.model

data class WarehouseModel(
    val id: String = "",
    val name: String = "",
    val location: String = "",
    val capacity: Int = 0,
    val usedCapacity: Int = 0,
    val isActive: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
) {
    constructor() : this("", "", "", 0, 0, true, 0L)
}
