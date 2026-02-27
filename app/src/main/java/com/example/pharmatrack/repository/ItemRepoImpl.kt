package com.example.pharmatrack.repository

import com.example.pharmatrack.model.ItemModel
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener

class ItemRepoImpl : ItemRepo {
    private val database: FirebaseDatabase = FirebaseDatabase.getInstance()
    private val ref: DatabaseReference = database.getReference("items")

    override fun addItem(item: ItemModel, callback: (Boolean, String?) -> Unit) {
        val id = ref.push().key ?: return callback(false, "Failed to generate ID")
        val newItem = item.copy(id = id)
        ref.child(id).setValue(newItem).addOnCompleteListener {
            if (it.isSuccessful) {
                callback(true, "Item added successfully")
            } else {
                callback(false, it.exception?.message)
            }
        }
    }

    override fun updateItem(item: ItemModel, callback: (Boolean, String?) -> Unit) {
        ref.child(item.id).setValue(item).addOnCompleteListener {
            if (it.isSuccessful) {
                callback(true, "Item updated successfully")
            } else {
                callback(false, it.exception?.message)
            }
        }
    }

    override fun deleteItem(id: String, callback: (Boolean, String?) -> Unit) {
        ref.child(id).removeValue().addOnCompleteListener {
            if (it.isSuccessful) {
                callback(true, "Item deleted successfully")
            } else {
                callback(false, it.exception?.message)
            }
        }
    }

    override fun getItems(callback: (List<ItemModel>?, String?) -> Unit) {
        ref.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val items = mutableListOf<ItemModel>()
                for (data in snapshot.children) {
                    val item = data.getValue(ItemModel::class.java)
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

    override fun getItemById(id: String, callback: (ItemModel?, String?) -> Unit) {
        ref.child(id).addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val item = snapshot.getValue(ItemModel::class.java)
                callback(item, null)
            }

            override fun onCancelled(error: DatabaseError) {
                callback(null, error.message)
            }
        })
    }

    override fun getItemsByGroup(groupId: String, callback: (List<ItemModel>?, String?) -> Unit) {
        ref.orderByChild("groupId").equalTo(groupId)
            .addListenerForSingleValueEvent(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val items = mutableListOf<ItemModel>()
                    for (data in snapshot.children) {
                        val item = data.getValue(ItemModel::class.java)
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

    override fun searchItems(query: String, callback: (List<ItemModel>?, String?) -> Unit) {
        ref.addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val items = mutableListOf<ItemModel>()
                val lowerQuery = query.lowercase()
                for (data in snapshot.children) {
                    val item = data.getValue(ItemModel::class.java)
                    if (item != null) {
                        if (item.name.lowercase().contains(lowerQuery) ||
                            item.category.lowercase().contains(lowerQuery) ||
                            item.description.lowercase().contains(lowerQuery) ||
                            item.barcode.lowercase().contains(lowerQuery)
                        ) {
                            items.add(item)
                        }
                    }
                }
                callback(items, null)
            }

            override fun onCancelled(error: DatabaseError) {
                callback(null, error.message)
            }
        })
    }
}
