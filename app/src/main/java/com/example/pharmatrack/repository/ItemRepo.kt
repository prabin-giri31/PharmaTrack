package com.example.pharmatrack.repository

import com.example.pharmatrack.model.ItemModel

interface ItemRepo {
    fun addItem(item: ItemModel, callback: (Boolean, String?) -> Unit)
    fun updateItem(item: ItemModel, callback: (Boolean, String?) -> Unit)
    fun deleteItem(id: String, callback: (Boolean, String?) -> Unit)
    fun getItems(callback: (List<ItemModel>?, String?) -> Unit)
    fun getItemById(id: String, callback: (ItemModel?, String?) -> Unit)
    fun getItemsByGroup(groupId: String, callback: (List<ItemModel>?, String?) -> Unit)
    fun searchItems(query: String, callback: (List<ItemModel>?, String?) -> Unit)
}
