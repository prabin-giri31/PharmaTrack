package com.example.pharmatrack.repository

import com.example.pharmatrack.model.*
import com.pharmatrack.shared.models.MovementType
import com.pharmatrack.shared.models.StockMovement
import com.google.firebase.database.*

class InventoryRepoImpl : InventoryRepo {
    private val database: FirebaseDatabase = FirebaseDatabase.getInstance()
    private val inventoryRef: DatabaseReference = database.getReference("inventory")
    private val alertsRef: DatabaseReference = database.getReference("reorder_alerts")
    private val movementsRef: DatabaseReference = database.getReference("stock_movements")

    override fun getInventory(callback: (List<InventoryModel>?, String?) -> Unit) {
        inventoryRef.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val items = mutableListOf<InventoryModel>()
                for (data in snapshot.children) {
                    val item = data.getValue(InventoryModel::class.java)
                    if (item != null) {
                        items.add(item)
                    }
                }
                callback(items, null)
            }

            override fun onCancelled(error: DatabaseError) {
                callback(null, error.message)
            }
        })
    }

    override fun getInventoryItem(itemId: String, callback: (InventoryModel?, String?) -> Unit) {
        inventoryRef.child(itemId).addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val item = snapshot.getValue(InventoryModel::class.java)
                callback(item, null)
            }

            override fun onCancelled(error: DatabaseError) {
                callback(null, error.message)
            }
        })
    }

    override fun updateInventoryItem(item: InventoryModel, callback: (Boolean, String?) -> Unit) {
        inventoryRef.child(item.itemId).setValue(item).addOnCompleteListener {
            if (it.isSuccessful) {
                callback(true, "Inventory updated successfully")
            } else {
                callback(false, it.exception?.message)
            }
        }
    }

    override fun getStockLevels(callback: (List<InventoryModel>?, String?) -> Unit) {
        getInventory(callback)
    }

    override fun getLowStockItems(callback: (List<InventoryModel>?, String?) -> Unit) {
        getInventory { items, error ->
            if (error != null) {
                callback(null, error)
            } else {
                val lowStock = items?.filter { it.isLowStock } ?: emptyList()
                callback(lowStock, null)
            }
        }
    }

    override fun adjustStock(
        itemId: String,
        quantity: Int,
        reason: String,
        callback: (Boolean, String?) -> Unit
    ) {
        getInventoryItem(itemId) { item, error ->
            if (error != null || item == null) {
                callback(false, error ?: "Item not found")
                return@getInventoryItem
            }
            
            val previousStock = item.stockOnHand
            val newStock = (previousStock + quantity).coerceAtLeast(0)
            val updatedItem = item.copy(
                stockOnHand = newStock,
                lastUpdated = System.currentTimeMillis()
            )
            
            updateInventoryItem(updatedItem) { success, msg ->
                if (success) {
                    // Record the movement
                    val movement = StockMovement(
                        itemId = itemId,
                        itemName = item.itemName,
                        movementType = if (quantity >= 0) MovementType.IN else MovementType.OUT,
                        quantity = kotlin.math.abs(quantity),
                        previousStock = previousStock,
                        newStock = newStock,
                        reason = reason
                    )
                    recordStockMovement(movement) { _, _ -> }
                    
                    // Check if we need to create a reorder alert
                    if (updatedItem.isLowStock) {
                        val alert = ReorderAlert(
                            itemId = itemId,
                            itemName = item.itemName,
                            currentStock = newStock,
                            minStock = item.minStock,
                            suggestedReorder = item.reorderQuantity,
                            reorderReason = "Stock below minimum level",
                            priority = if (newStock == 0) ReorderPriority.CRITICAL else ReorderPriority.HIGH
                        )
                        createReorderAlert(alert) { _, _ -> }
                    }
                }
                callback(success, msg)
            }
        }
    }

    override fun getReorderAlerts(callback: (List<ReorderAlert>?, String?) -> Unit) {
        alertsRef.orderByChild("isAcknowledged").equalTo(false)
            .addValueEventListener(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val alerts = mutableListOf<ReorderAlert>()
                    for (data in snapshot.children) {
                        val alert = data.getValue(ReorderAlert::class.java)
                        if (alert != null) {
                            alerts.add(alert)
                        }
                    }
                    callback(alerts.sortedByDescending { it.priority.ordinal }, null)
                }

                override fun onCancelled(error: DatabaseError) {
                    callback(null, error.message)
                }
            })
    }

    override fun createReorderAlert(alert: ReorderAlert, callback: (Boolean, String?) -> Unit) {
        val id = alertsRef.push().key ?: return callback(false, "Failed to generate ID")
        val newAlert = alert.copy(id = id)
        alertsRef.child(id).setValue(newAlert).addOnCompleteListener {
            callback(it.isSuccessful, if (it.isSuccessful) "Alert created" else it.exception?.message)
        }
    }

    override fun acknowledgeAlert(
        alertId: String,
        acknowledgedBy: String,
        callback: (Boolean, String?) -> Unit
    ) {
        alertsRef.child(alertId).updateChildren(
            mapOf(
                "isAcknowledged" to true,
                "acknowledgedAt" to System.currentTimeMillis(),
                "acknowledgedBy" to acknowledgedBy
            )
        ).addOnCompleteListener {
            callback(it.isSuccessful, if (it.isSuccessful) "Alert acknowledged" else it.exception?.message)
        }
    }

    override fun requestReorder(
        itemId: String,
        quantity: Int,
        reason: String,
        callback: (Boolean, String?) -> Unit
    ) {
        getInventoryItem(itemId) { item, error ->
            if (error != null || item == null) {
                callback(false, error ?: "Item not found")
                return@getInventoryItem
            }
            
            val alert = ReorderAlert(
                itemId = itemId,
                itemName = item.itemName,
                currentStock = item.stockOnHand,
                minStock = item.minStock,
                suggestedReorder = quantity,
                reorderReason = reason,
                priority = ReorderPriority.HIGH
            )
            createReorderAlert(alert, callback)
        }
    }

    override fun getStockMovements(callback: (List<StockMovement>?, String?) -> Unit) {
        movementsRef.orderByChild("timestamp").limitToLast(50)
            .addValueEventListener(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val movements = mutableListOf<StockMovement>()
                    for (data in snapshot.children) {
                        val movement = data.getValue(StockMovement::class.java)
                        if (movement != null) {
                            movements.add(movement)
                        }
                    }
                    callback(movements.sortedByDescending { it.timestamp }, null)
                }

                override fun onCancelled(error: DatabaseError) {
                    callback(null, error.message)
                }
            })
    }

    override fun getStockMovementsForItem(
        itemId: String,
        callback: (List<StockMovement>?, String?) -> Unit
    ) {
        movementsRef.orderByChild("itemId").equalTo(itemId)
            .addListenerForSingleValueEvent(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val movements = mutableListOf<StockMovement>()
                    for (data in snapshot.children) {
                        val movement = data.getValue(StockMovement::class.java)
                        if (movement != null) {
                            movements.add(movement)
                        }
                    }
                    callback(movements.sortedByDescending { it.timestamp }, null)
                }

                override fun onCancelled(error: DatabaseError) {
                    callback(null, error.message)
                }
            })
    }

    override fun recordStockMovement(movement: StockMovement, callback: (Boolean, String?) -> Unit) {
        val id = movementsRef.push().key ?: return callback(false, "Failed to generate ID")
        val newMovement = movement.copy(id = id)
        movementsRef.child(id).setValue(newMovement).addOnCompleteListener {
            callback(it.isSuccessful, if (it.isSuccessful) "Movement recorded" else it.exception?.message)
        }
    }

    override fun getInventorySummary(callback: (InventorySummary?, String?) -> Unit) {
        getInventory { items, error ->
            if (error != null) {
                callback(null, error)
                return@getInventory
            }
            
            val inventory = items ?: emptyList()
            val summary = InventorySummary(
                totalItems = inventory.size,
                totalStockValue = inventory.sumOf { it.stockValue },
                lowStockCount = inventory.count { it.isLowStock },
                outOfStockCount = inventory.count { it.stockOnHand == 0 },
                overStockCount = inventory.count { it.isOverStock },
                recentMovements = 0, // Would need to query movements
                pendingReorders = 0 // Would need to query alerts
            )
            callback(summary, null)
        }
    }

    // Seed initial data (for testing/development)
    fun seedInventoryData() {
        val seedData = listOf(
            InventoryModel("inv1", "Paracetamol 500mg", "Pain Relief", 150, 50, 500, "Shelf A1", 25.0, System.currentTimeMillis(), "MED001", "PharmaCorp"),
            InventoryModel("inv2", "Amoxicillin 250mg", "Antibiotics", 30, 100, 300, "Shelf B2", 85.0, System.currentTimeMillis(), "MED002", "MedSupply"),
            InventoryModel("inv3", "Metformin 500mg", "Diabetes", 200, 75, 400, "Shelf C1", 45.0, System.currentTimeMillis(), "MED003", "HealthPharma"),
            InventoryModel("inv4", "Omeprazole 20mg", "Gastrointestinal", 15, 50, 200, "Shelf A3", 65.0, System.currentTimeMillis(), "MED004", "PharmaCorp"),
            InventoryModel("inv5", "Atorvastatin 10mg", "Cardiovascular", 0, 40, 150, "Shelf D1", 120.0, System.currentTimeMillis(), "MED005", "CardioMed"),
            InventoryModel("inv6", "Cetirizine 10mg", "Antihistamines", 80, 30, 200, "Shelf B1", 35.0, System.currentTimeMillis(), "MED006", "AllergyPlus"),
            InventoryModel("inv7", "Aspirin 100mg", "Pain Relief", 5, 25, 150, "Shelf A2", 15.0, System.currentTimeMillis(), "MED007", "PharmaCorp"),
            InventoryModel("inv8", "Insulin Glargine", "Diabetes", 45, 20, 100, "Cold Storage", 850.0, System.currentTimeMillis(), "MED008", "DiabetesCare"),
            InventoryModel("inv9", "Salbutamol Inhaler", "Respiratory", 12, 15, 80, "Shelf E1", 250.0, System.currentTimeMillis(), "MED009", "BreathEasy"),
            InventoryModel("inv10", "Vitamin D3 1000IU", "Vitamins", 300, 50, 1000, "Shelf F1", 18.0, System.currentTimeMillis(), "VIT001", "VitaHealth")
        )
        seedData.forEach { item ->
            inventoryRef.child(item.itemId).setValue(item)
        }
    }
}
