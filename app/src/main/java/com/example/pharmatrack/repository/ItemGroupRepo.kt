package com.example.pharmatrack.repository

import com.example.pharmatrack.model.ItemGroupModel

interface ItemGroupRepo {
    fun addGroup(group: ItemGroupModel, callback: (Boolean, String?) -> Unit)
    fun updateGroup(group: ItemGroupModel, callback: (Boolean, String?) -> Unit)
    fun deleteGroup(id: String, callback: (Boolean, String?) -> Unit)
    fun getGroups(callback: (List<ItemGroupModel>?, String?) -> Unit)
    fun getGroupById(id: String, callback: (ItemGroupModel?, String?) -> Unit)
}
