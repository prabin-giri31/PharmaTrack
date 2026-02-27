package com.example.pharmatrack.repository

import com.example.pharmatrack.model.ItemGroupModel
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener

class ItemGroupRepoImpl : ItemGroupRepo {
    private val database: FirebaseDatabase = FirebaseDatabase.getInstance()
    private val ref: DatabaseReference = database.getReference("item_groups")

    override fun addGroup(group: ItemGroupModel, callback: (Boolean, String?) -> Unit) {
        val id = ref.push().key ?: return callback(false, "Failed to generate ID")
        val newGroup = group.copy(id = id)
        ref.child(id).setValue(newGroup).addOnCompleteListener {
            if (it.isSuccessful) {
                callback(true, "Group added successfully")
            } else {
                callback(false, it.exception?.message)
            }
        }
    }

    override fun updateGroup(group: ItemGroupModel, callback: (Boolean, String?) -> Unit) {
        ref.child(group.id).setValue(group).addOnCompleteListener {
            if (it.isSuccessful) {
                callback(true, "Group updated successfully")
            } else {
                callback(false, it.exception?.message)
            }
        }
    }

    override fun deleteGroup(id: String, callback: (Boolean, String?) -> Unit) {
        ref.child(id).removeValue().addOnCompleteListener {
            if (it.isSuccessful) {
                callback(true, "Group deleted successfully")
            } else {
                callback(false, it.exception?.message)
            }
        }
    }

    override fun getGroups(callback: (List<ItemGroupModel>?, String?) -> Unit) {
        ref.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val groups = mutableListOf<ItemGroupModel>()
                for (data in snapshot.children) {
                    val group = data.getValue(ItemGroupModel::class.java)
                    if (group != null) {
                        groups.add(group)
                    }
                }
                callback(groups, null)
            }

            override fun onCancelled(error: DatabaseError) {
                callback(null, error.message)
            }
        })
    }

    override fun getGroupById(id: String, callback: (ItemGroupModel?, String?) -> Unit) {
        ref.child(id).addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val group = snapshot.getValue(ItemGroupModel::class.java)
                callback(group, null)
            }

            override fun onCancelled(error: DatabaseError) {
                callback(null, error.message)
            }
        })
    }

    // Helper function to seed initial groups (for testing)
    fun seedGroups() {
        val defaultGroups = listOf(
            ItemGroupModel(name = "Antibiotics", description = "Medications for bacterial infections", iconName = "medication"),
            ItemGroupModel(name = "Pain Relief", description = "Analgesics and anti-inflammatory drugs", iconName = "healing"),
            ItemGroupModel(name = "Cardiovascular", description = "Heart and blood pressure medications", iconName = "favorite"),
            ItemGroupModel(name = "Diabetes", description = "Insulin and glucose management", iconName = "bloodtype"),
            ItemGroupModel(name = "Respiratory", description = "Asthma, cough, and cold medications", iconName = "air"),
            ItemGroupModel(name = "Gastrointestinal", description = "Digestive system medications", iconName = "restaurant"),
            ItemGroupModel(name = "Vitamins & Supplements", description = "Nutritional supplements", iconName = "bolt"),
            ItemGroupModel(name = "First Aid", description = "Bandages, antiseptics, and wound care", iconName = "medical_services")
        )
        
        defaultGroups.forEach { group ->
            addGroup(group) { _, _ -> }
        }
    }
}
