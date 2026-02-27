package com.example.pharmatrack.repository

import com.example.pharmatrack.model.InventoryModel
import com.example.pharmatrack.model.InventorySummary
import com.example.pharmatrack.model.ReorderAlert
import com.pharmatrack.shared.models.StockMovement

interface InventoryRepo {
    // Inventory CRUD
    fun getInventory(callback: (List<InventoryModel>?, String?) -> Unit)
    fun getInventoryItem(itemId: String, callback: (InventoryModel?, String?) -> Unit)
    fun updateInventoryItem(item: InventoryModel, callback: (Boolean, String?) -> Unit)
    
    // Stock operations
    fun getStockLevels(callback: (List<InventoryModel>?, String?) -> Unit)
    fun getLowStockItems(callback: (List<InventoryModel>?, String?) -> Unit)
    fun adjustStock(itemId: String, quantity: Int, reason: String, callback: (Boolean, String?) -> Unit)
    
    // Reorder alerts
    fun getReorderAlerts(callback: (List<ReorderAlert>?, String?) -> Unit)
    fun createReorderAlert(alert: ReorderAlert, callback: (Boolean, String?) -> Unit)
    fun acknowledgeAlert(alertId: String, acknowledgedBy: String, callback: (Boolean, String?) -> Unit)
    fun requestReorder(itemId: String, quantity: Int, reason: String, callback: (Boolean, String?) -> Unit)
    
    // Stock movements
    fun getStockMovements(callback: (List<StockMovement>?, String?) -> Unit)
    fun getStockMovementsForItem(itemId: String, callback: (List<StockMovement>?, String?) -> Unit)
    fun recordStockMovement(movement: StockMovement, callback: (Boolean, String?) -> Unit)
    
    // Summary
    fun getInventorySummary(callback: (InventorySummary?, String?) -> Unit)
}
