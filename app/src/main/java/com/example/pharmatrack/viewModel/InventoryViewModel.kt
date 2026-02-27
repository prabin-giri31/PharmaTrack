package com.example.pharmatrack.viewModel

import androidx.lifecycle.ViewModel
import com.example.pharmatrack.model.*
import com.pharmatrack.shared.models.StockMovement
import com.example.pharmatrack.repository.InventoryRepo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

// UI State for Inventory screens
data class InventoryUiState(
    val inventory: List<InventoryModel> = emptyList(),
    val alerts: List<ReorderAlert> = emptyList(),
    val movements: List<StockMovement> = emptyList(),
    val summary: InventorySummary? = null,
    val selectedItem: InventoryModel? = null,
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val error: String? = null,
    val successMessage: String? = null,
    val currentTab: InventoryTab = InventoryTab.OVERVIEW
)

enum class InventoryTab {
    OVERVIEW,
    STOCK_LEVELS,
    REORDER_ALERTS
}

enum class StockSortOption {
    NAME_ASC, NAME_DESC, STOCK_ASC, STOCK_DESC, VALUE_ASC, VALUE_DESC, LOCATION
}

enum class StockFilter {
    ALL, LOW_STOCK, OUT_OF_STOCK, OVER_STOCK, IN_STOCK
}

class InventoryViewModel(private val repository: InventoryRepo) : ViewModel() {

    private val _inventory = MutableStateFlow<List<InventoryModel>>(emptyList())
    val inventory: StateFlow<List<InventoryModel>> = _inventory

    private val _alerts = MutableStateFlow<List<ReorderAlert>>(emptyList())
    val alerts: StateFlow<List<ReorderAlert>> = _alerts

    private val _movements = MutableStateFlow<List<StockMovement>>(emptyList())
    val movements: StateFlow<List<StockMovement>> = _movements

    private val _summary = MutableStateFlow<InventorySummary?>(null)
    val summary: StateFlow<InventorySummary?> = _summary

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error

    private val _successMessage = MutableStateFlow<String?>(null)
    val successMessage: StateFlow<String?> = _successMessage

    private val _currentTab = MutableStateFlow(InventoryTab.OVERVIEW)
    val currentTab: StateFlow<InventoryTab> = _currentTab

    private val _selectedItem = MutableStateFlow<InventoryModel?>(null)
    val selectedItem: StateFlow<InventoryModel?> = _selectedItem

    private val _sortOption = MutableStateFlow(StockSortOption.NAME_ASC)
    val sortOption: StateFlow<StockSortOption> = _sortOption

    private val _stockFilter = MutableStateFlow(StockFilter.ALL)
    val stockFilter: StateFlow<StockFilter> = _stockFilter

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery

    private val _locationFilter = MutableStateFlow<String?>(null)
    val locationFilter: StateFlow<String?> = _locationFilter

    init {
        loadAllData()
    }

    private fun loadAllData() {
        _isLoading.value = true
        loadInventory()
        loadAlerts()
        loadMovements()
        loadSummary()
    }

    private fun loadInventory() {
        repository.getInventory { items, errorMsg ->
            _inventory.value = items ?: emptyList()
            _isLoading.value = false
            _isRefreshing.value = false
            if (errorMsg != null) _error.value = errorMsg
        }
    }

    private fun loadAlerts() {
        repository.getReorderAlerts { alertList, errorMsg ->
            _alerts.value = alertList ?: emptyList()
            if (errorMsg != null) _error.value = errorMsg
        }
    }

    private fun loadMovements() {
        repository.getStockMovements { movementList, errorMsg ->
            _movements.value = movementList ?: emptyList()
            if (errorMsg != null) _error.value = errorMsg
        }
    }

    private fun loadSummary() {
        repository.getInventorySummary { summaryData, errorMsg ->
            _summary.value = summaryData
            if (errorMsg != null) _error.value = errorMsg
        }
    }

    fun refresh() {
        _isRefreshing.value = true
        loadAllData()
    }

    fun setCurrentTab(tab: InventoryTab) {
        _currentTab.value = tab
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setSortOption(option: StockSortOption) {
        _sortOption.value = option
    }

    fun setStockFilter(filter: StockFilter) {
        _stockFilter.value = filter
    }

    fun setLocationFilter(location: String?) {
        _locationFilter.value = location
    }

    fun selectItem(item: InventoryModel?) {
        _selectedItem.value = item
    }

    fun clearError() {
        _error.value = null
    }

    fun clearSuccessMessage() {
        _successMessage.value = null
    }

    // Get filtered and sorted inventory
    fun getFilteredInventory(): List<InventoryModel> {
        var result = _inventory.value

        // Apply search filter
        val query = _searchQuery.value.lowercase()
        if (query.isNotEmpty()) {
            result = result.filter {
                it.itemName.lowercase().contains(query) ||
                        it.category.lowercase().contains(query) ||
                        it.barcode.lowercase().contains(query) ||
                        it.location.lowercase().contains(query)
            }
        }

        // Apply location filter
        _locationFilter.value?.let { location ->
            result = result.filter { it.location == location }
        }

        // Apply stock filter
        result = when (_stockFilter.value) {
            StockFilter.ALL -> result
            StockFilter.LOW_STOCK -> result.filter { it.isLowStock && it.stockOnHand > 0 }
            StockFilter.OUT_OF_STOCK -> result.filter { it.stockOnHand == 0 }
            StockFilter.OVER_STOCK -> result.filter { it.isOverStock }
            StockFilter.IN_STOCK -> result.filter { !it.isLowStock && it.stockOnHand > 0 }
        }

        // Apply sorting
        result = when (_sortOption.value) {
            StockSortOption.NAME_ASC -> result.sortedBy { it.itemName }
            StockSortOption.NAME_DESC -> result.sortedByDescending { it.itemName }
            StockSortOption.STOCK_ASC -> result.sortedBy { it.stockOnHand }
            StockSortOption.STOCK_DESC -> result.sortedByDescending { it.stockOnHand }
            StockSortOption.VALUE_ASC -> result.sortedBy { it.stockValue }
            StockSortOption.VALUE_DESC -> result.sortedByDescending { it.stockValue }
            StockSortOption.LOCATION -> result.sortedBy { it.location }
        }

        return result
    }

    // Get all unique locations for filtering
    fun getLocations(): List<String> {
        return _inventory.value.map { it.location }.distinct().sorted()
    }

    // Get all unique categories
    fun getCategories(): List<String> {
        return _inventory.value.map { it.category }.distinct().sorted()
    }

    // Calculate summary from current inventory
    fun calculateSummary(): InventorySummary {
        val items = _inventory.value
        return InventorySummary(
            totalItems = items.size,
            totalStockValue = items.sumOf { it.stockValue },
            lowStockCount = items.count { it.isLowStock && it.stockOnHand > 0 },
            outOfStockCount = items.count { it.stockOnHand == 0 },
            overStockCount = items.count { it.isOverStock },
            recentMovements = _movements.value.size,
            pendingReorders = _alerts.value.count { !it.isAcknowledged }
        )
    }

    // Stock operations
    fun adjustStock(itemId: String, quantity: Int, reason: String) {
        _isLoading.value = true
        repository.adjustStock(itemId, quantity, reason) { success, message ->
            _isLoading.value = false
            if (success) {
                _successMessage.value = message
                loadInventory()
                loadMovements()
            } else {
                _error.value = message
            }
        }
    }

    // Reorder operations
    fun requestReorder(itemId: String, quantity: Int, reason: String) {
        _isLoading.value = true
        repository.requestReorder(itemId, quantity, reason) { success, message ->
            _isLoading.value = false
            if (success) {
                _successMessage.value = "Reorder requested successfully"
                loadAlerts()
            } else {
                _error.value = message
            }
        }
    }

    fun acknowledgeAlert(alertId: String, acknowledgedBy: String = "Admin") {
        repository.acknowledgeAlert(alertId, acknowledgedBy) { success, message ->
            if (success) {
                _successMessage.value = "Alert acknowledged"
                loadAlerts()
            } else {
                _error.value = message
            }
        }
    }

    // Get low stock items
    fun getLowStockItems(): List<InventoryModel> {
        return _inventory.value.filter { it.isLowStock }.sortedBy { it.stockOnHand }
    }

    // Get out of stock items
    fun getOutOfStockItems(): List<InventoryModel> {
        return _inventory.value.filter { it.stockOnHand == 0 }
    }

    // Get recent movements (last 5)
    fun getRecentMovements(): List<StockMovement> {
        return _movements.value.take(5)
    }
}
