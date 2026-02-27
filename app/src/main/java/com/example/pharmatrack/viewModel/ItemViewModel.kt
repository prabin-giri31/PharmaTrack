package com.example.pharmatrack.viewModel

import androidx.lifecycle.ViewModel
import com.example.pharmatrack.model.ItemGroupModel
import com.example.pharmatrack.model.ItemModel
import com.example.pharmatrack.repository.ItemGroupRepo
import com.example.pharmatrack.repository.ItemRepo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine

// UI State for Items screen
data class ItemsUiState(
    val items: List<ItemModel> = emptyList(),
    val groups: List<ItemGroupModel> = emptyList(),
    val selectedGroup: ItemGroupModel? = null,
    val selectedItem: ItemModel? = null,
    val searchQuery: String = "",
    val isLoading: Boolean = false,
    val error: String? = null,
    val currentTab: ItemsTab = ItemsTab.ALL_ITEMS
)

enum class ItemsTab {
    ALL_ITEMS,
    ITEM_GROUPS
}

class ItemViewModel(
    private val itemRepository: ItemRepo,
    private val groupRepository: ItemGroupRepo? = null
) : ViewModel() {
    
    // Legacy support
    private val _items = MutableStateFlow<List<ItemModel>>(emptyList())
    val items: StateFlow<List<ItemModel>> = _items

    private val _loading = MutableStateFlow(false)
    val loading: StateFlow<Boolean> = _loading

    // New state management
    private val _groups = MutableStateFlow<List<ItemGroupModel>>(emptyList())
    val groups: StateFlow<List<ItemGroupModel>> = _groups

    private val _selectedGroup = MutableStateFlow<ItemGroupModel?>(null)
    val selectedGroup: StateFlow<ItemGroupModel?> = _selectedGroup

    private val _selectedItem = MutableStateFlow<ItemModel?>(null)
    val selectedItem: StateFlow<ItemModel?> = _selectedItem

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error

    private val _currentTab = MutableStateFlow(ItemsTab.ALL_ITEMS)
    val currentTab: StateFlow<ItemsTab> = _currentTab

    // Filtered items based on search query and selected group
    val filteredItems: StateFlow<List<ItemModel>> = MutableStateFlow(emptyList())

    init {
        fetchItems()
        fetchGroups()
    }

    private fun fetchItems() {
        _loading.value = true
        itemRepository.getItems { list, errorMsg ->
            _items.value = list ?: emptyList()
            _loading.value = false
            _error.value = errorMsg
        }
    }

    private fun fetchGroups() {
        groupRepository?.getGroups { list, errorMsg ->
            _groups.value = list ?: emptyList()
            if (errorMsg != null) {
                _error.value = errorMsg
            }
        }
    }

    fun setCurrentTab(tab: ItemsTab) {
        _currentTab.value = tab
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectGroup(group: ItemGroupModel?) {
        _selectedGroup.value = group
    }

    fun selectItem(item: ItemModel?) {
        _selectedItem.value = item
    }

    fun clearError() {
        _error.value = null
    }

    fun getFilteredItems(): List<ItemModel> {
        val query = _searchQuery.value.lowercase()
        val group = _selectedGroup.value
        
        return _items.value.filter { item ->
            val matchesSearch = query.isEmpty() || 
                item.name.lowercase().contains(query) ||
                item.category.lowercase().contains(query) ||
                item.description.lowercase().contains(query)
            
            val matchesGroup = group == null || item.groupId == group.id
            
            matchesSearch && matchesGroup
        }
    }

    fun getItemsForGroup(groupId: String): List<ItemModel> {
        return _items.value.filter { it.groupId == groupId }
    }

    fun getItemCountForGroup(groupId: String): Int {
        return _items.value.count { it.groupId == groupId }
    }

    fun addItem(item: ItemModel, callback: (Boolean, String?) -> Unit) {
        itemRepository.addItem(item, callback)
    }

    fun updateItem(item: ItemModel, callback: (Boolean, String?) -> Unit) {
        itemRepository.updateItem(item, callback)
    }

    fun deleteItem(id: String, callback: (Boolean, String?) -> Unit) {
        itemRepository.deleteItem(id, callback)
    }

    // Group operations
    fun addGroup(group: ItemGroupModel, callback: (Boolean, String?) -> Unit) {
        groupRepository?.addGroup(group, callback) ?: callback(false, "Group repository not initialized")
    }

    fun updateGroup(group: ItemGroupModel, callback: (Boolean, String?) -> Unit) {
        groupRepository?.updateGroup(group, callback) ?: callback(false, "Group repository not initialized")
    }

    fun deleteGroup(id: String, callback: (Boolean, String?) -> Unit) {
        groupRepository?.deleteGroup(id, callback) ?: callback(false, "Group repository not initialized")
    }

    fun refreshItems() {
        fetchItems()
    }

    fun refreshGroups() {
        fetchGroups()
    }

    fun refresh() {
        fetchItems()
        fetchGroups()
    }
}
