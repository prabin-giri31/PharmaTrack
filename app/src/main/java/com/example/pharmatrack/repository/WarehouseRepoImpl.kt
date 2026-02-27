package com.example.pharmatrack.repository

import com.example.pharmatrack.model.WarehouseModel
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener

class WarehouseRepoImpl : WarehouseRepo {
    private val database: FirebaseDatabase = FirebaseDatabase.getInstance()
    private val ref: DatabaseReference = database.getReference("warehouses")

    override fun addWarehouse(warehouse: WarehouseModel, callback: (Boolean, String?) -> Unit) {
        val id = ref.push().key ?: return callback(false, "Failed to generate ID")
        val newWarehouse = warehouse.copy(id = id)
        ref.child(id).setValue(newWarehouse).addOnCompleteListener {
            if (it.isSuccessful) {
                callback(true, "Warehouse added successfully")
            } else {
                callback(false, it.exception?.message)
            }
        }
    }

    override fun updateWarehouse(warehouse: WarehouseModel, callback: (Boolean, String?) -> Unit) {
        ref.child(warehouse.id).setValue(warehouse).addOnCompleteListener {
            if (it.isSuccessful) {
                callback(true, "Warehouse updated successfully")
            } else {
                callback(false, it.exception?.message)
            }
        }
    }

    override fun deleteWarehouse(id: String, callback: (Boolean, String?) -> Unit) {
        ref.child(id).removeValue().addOnCompleteListener {
            if (it.isSuccessful) {
                callback(true, "Warehouse deleted successfully")
            } else {
                callback(false, it.exception?.message)
            }
        }
    }

    override fun getWarehouses(callback: (List<WarehouseModel>?, String?) -> Unit) {
        ref.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val warehouses = mutableListOf<WarehouseModel>()
                for (data in snapshot.children) {
                    val warehouse = data.getValue(WarehouseModel::class.java)
                    if (warehouse != null) {
                        warehouses.add(warehouse)
                    }
                }
                callback(warehouses, null)
            }

            override fun onCancelled(error: DatabaseError) {
                callback(null, error.message)
            }
        })
    }
}
