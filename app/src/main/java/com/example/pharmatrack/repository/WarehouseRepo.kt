package com.example.pharmatrack.repository

import com.example.pharmatrack.model.WarehouseModel

interface WarehouseRepo {
    fun addWarehouse(warehouse: WarehouseModel, callback: (Boolean, String?) -> Unit)
    fun updateWarehouse(warehouse: WarehouseModel, callback: (Boolean, String?) -> Unit)
    fun deleteWarehouse(id: String, callback: (Boolean, String?) -> Unit)
    fun getWarehouses(callback: (List<WarehouseModel>?, String?) -> Unit)
}
