package com.example.pharmatrack.viewModel

import androidx.lifecycle.ViewModel
import com.example.pharmatrack.model.*
import com.example.pharmatrack.repository.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class PurchaseViewModel : ViewModel() {
    private val vendorRepo: VendorRepo = VendorRepoImpl()
    private val poRepo: PurchaseOrderRepo = PurchaseOrderRepoImpl()
    private val receiveRepo: PurchaseReceiveRepo = PurchaseReceiveRepoImpl()

    // ==================== VENDOR STATE ====================
    private val _vendors = MutableStateFlow<List<VendorModel>>(emptyList())
    val vendors: StateFlow<List<VendorModel>> = _vendors.asStateFlow()

    private val _filteredVendors = MutableStateFlow<List<VendorModel>>(emptyList())
    val filteredVendors: StateFlow<List<VendorModel>> = _filteredVendors.asStateFlow()

    private val _selectedVendor = MutableStateFlow<VendorModel?>(null)
    val selectedVendor: StateFlow<VendorModel?> = _selectedVendor.asStateFlow()

    private val _vendorOrders = MutableStateFlow<List<PurchaseOrderModel>>(emptyList())
    val vendorOrders: StateFlow<List<PurchaseOrderModel>> = _vendorOrders.asStateFlow()

    private val _vendorPerformance = MutableStateFlow<VendorPerformance?>(null)
    val vendorPerformance: StateFlow<VendorPerformance?> = _vendorPerformance.asStateFlow()

    private val _vendorSummary = MutableStateFlow<VendorSummary?>(null)
    val vendorSummary: StateFlow<VendorSummary?> = _vendorSummary.asStateFlow()

    // ==================== PURCHASE ORDER STATE ====================
    private val _purchaseOrders = MutableStateFlow<List<PurchaseOrderModel>>(emptyList())
    val purchaseOrders: StateFlow<List<PurchaseOrderModel>> = _purchaseOrders.asStateFlow()

    private val _filteredPOs = MutableStateFlow<List<PurchaseOrderModel>>(emptyList())
    val filteredPOs: StateFlow<List<PurchaseOrderModel>> = _filteredPOs.asStateFlow()

    private val _selectedPO = MutableStateFlow<PurchaseOrderModel?>(null)
    val selectedPO: StateFlow<PurchaseOrderModel?> = _selectedPO.asStateFlow()

    private val _poSummary = MutableStateFlow<POSummary?>(null)
    val poSummary: StateFlow<POSummary?> = _poSummary.asStateFlow()

    private val _poTimeline = MutableStateFlow<List<POStatusTimeline>>(emptyList())
    val poTimeline: StateFlow<List<POStatusTimeline>> = _poTimeline.asStateFlow()

    // ==================== PURCHASE RECEIVE STATE ====================
    private val _purchaseReceives = MutableStateFlow<List<PurchaseReceiveModel>>(emptyList())
    val purchaseReceives: StateFlow<List<PurchaseReceiveModel>> = _purchaseReceives.asStateFlow()

    private val _filteredReceives = MutableStateFlow<List<PurchaseReceiveModel>>(emptyList())
    val filteredReceives: StateFlow<List<PurchaseReceiveModel>> = _filteredReceives.asStateFlow()

    private val _selectedReceive = MutableStateFlow<PurchaseReceiveModel?>(null)
    val selectedReceive: StateFlow<PurchaseReceiveModel?> = _selectedReceive.asStateFlow()

    private val _receiveSummary = MutableStateFlow<ReceiveSummary?>(null)
    val receiveSummary: StateFlow<ReceiveSummary?> = _receiveSummary.asStateFlow()

    // ==================== COMMON STATE ====================
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _successMessage = MutableStateFlow<String?>(null)
    val successMessage: StateFlow<String?> = _successMessage.asStateFlow()

    // Filter States
    private val _vendorCategoryFilter = MutableStateFlow<VendorCategory?>(null)
    val vendorCategoryFilter: StateFlow<VendorCategory?> = _vendorCategoryFilter.asStateFlow()

    private val _vendorStatusFilter = MutableStateFlow<Boolean?>(null) // true=active, false=inactive, null=all
    val vendorStatusFilter: StateFlow<Boolean?> = _vendorStatusFilter.asStateFlow()

    private val _poStatusFilter = MutableStateFlow<POStatus?>(null)
    val poStatusFilter: StateFlow<POStatus?> = _poStatusFilter.asStateFlow()

    private val _receiveStatusFilter = MutableStateFlow<ReceiveStatus?>(null)
    val receiveStatusFilter: StateFlow<ReceiveStatus?> = _receiveStatusFilter.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    // Form state for creating PO
    private val _draftPO = MutableStateFlow<PurchaseOrderModel?>(null)
    val draftPO: StateFlow<PurchaseOrderModel?> = _draftPO.asStateFlow()

    // Form state for recording receipt
    private val _draftReceive = MutableStateFlow<PurchaseReceiveModel?>(null)
    val draftReceive: StateFlow<PurchaseReceiveModel?> = _draftReceive.asStateFlow()

    init {
        loadAllData()
    }

    fun loadAllData() {
        loadVendors()
        loadPurchaseOrders()
        loadPurchaseReceives()
        loadSummaries()
    }

    // ==================== VENDOR FUNCTIONS ====================

    fun loadVendors() {
        _isLoading.value = true
        vendorRepo.getVendors { vendors, error ->
            _isLoading.value = false
            if (error != null) {
                _errorMessage.value = error
            } else {
                _vendors.value = vendors ?: emptyList()
                applyVendorFilters()
            }
        }
    }

    fun setVendorCategoryFilter(category: VendorCategory?) {
        _vendorCategoryFilter.value = category
        applyVendorFilters()
    }

    fun setVendorStatusFilter(active: Boolean?) {
        _vendorStatusFilter.value = active
        applyVendorFilters()
    }

    fun setVendorSearchQuery(query: String) {
        _searchQuery.value = query
        applyVendorFilters()
    }

    private fun applyVendorFilters() {
        var result = _vendors.value
        _vendorCategoryFilter.value?.let { category ->
            result = result.filter { it.category == category }
        }
        _vendorStatusFilter.value?.let { active ->
            result = result.filter { it.activeStatus == active }
        }
        if (_searchQuery.value.isNotBlank()) {
            val q = _searchQuery.value.lowercase()
            result = result.filter {
                it.name.lowercase().contains(q) ||
                it.contactPerson.lowercase().contains(q) ||
                it.email.lowercase().contains(q) ||
                it.phone.contains(q)
            }
        }
        _filteredVendors.value = result
    }

    fun selectVendor(vendor: VendorModel?) {
        _selectedVendor.value = vendor
        vendor?.let {
            loadVendorOrders(it.vendorId)
            loadVendorPerformance(it.vendorId)
        }
    }

    fun loadVendorById(vendorId: String) {
        _isLoading.value = true
        vendorRepo.getVendorById(vendorId) { vendor, error ->
            _isLoading.value = false
            if (vendor != null) {
                selectVendor(vendor)
            } else {
                _errorMessage.value = error ?: "Vendor not found"
            }
        }
    }

    fun loadVendorOrders(vendorId: String) {
        vendorRepo.getVendorOrders(vendorId) { orders, _ ->
            _vendorOrders.value = orders ?: emptyList()
        }
    }

    fun loadVendorPerformance(vendorId: String) {
        vendorRepo.getVendorPerformance(vendorId) { performance, _ ->
            _vendorPerformance.value = performance
        }
    }

    fun createVendor(vendor: VendorModel) {
        _isLoading.value = true
        vendorRepo.createVendor(vendor) { success, message ->
            _isLoading.value = false
            if (success) {
                _successMessage.value = message
                loadVendors()
            } else {
                _errorMessage.value = message
            }
        }
    }

    fun updateVendor(vendor: VendorModel) {
        _isLoading.value = true
        vendorRepo.updateVendor(vendor) { success, message ->
            _isLoading.value = false
            if (success) {
                _successMessage.value = message
                loadVendors()
            } else {
                _errorMessage.value = message
            }
        }
    }

    fun deactivateVendor(vendorId: String) {
        // Check for open POs first
        val openPOs = _purchaseOrders.value.filter {
            it.vendorId == vendorId && it.status in listOf(POStatus.DRAFT, POStatus.SENT, POStatus.PARTIAL)
        }
        if (openPOs.isNotEmpty()) {
            _errorMessage.value = "Cannot deactivate vendor with ${openPOs.size} open purchase orders"
            return
        }
        _isLoading.value = true
        vendorRepo.deactivateVendor(vendorId) { success, message ->
            _isLoading.value = false
            if (success) {
                _successMessage.value = message
                loadVendors()
            } else {
                _errorMessage.value = message
            }
        }
    }

    fun activateVendor(vendorId: String) {
        _isLoading.value = true
        vendorRepo.activateVendor(vendorId) { success, message ->
            _isLoading.value = false
            if (success) {
                _successMessage.value = message
                loadVendors()
            } else {
                _errorMessage.value = message
            }
        }
    }

    // ==================== PURCHASE ORDER FUNCTIONS ====================

    fun loadPurchaseOrders() {
        _isLoading.value = true
        poRepo.getPurchaseOrders { orders, error ->
            _isLoading.value = false
            if (error != null) {
                _errorMessage.value = error
            } else {
                _purchaseOrders.value = orders ?: emptyList()
                applyPOFilters()
            }
        }
    }

    fun setPOStatusFilter(status: POStatus?) {
        _poStatusFilter.value = status
        applyPOFilters()
    }

    fun setPOSearchQuery(query: String) {
        _searchQuery.value = query
        applyPOFilters()
    }

    private fun applyPOFilters() {
        var result = _purchaseOrders.value
        _poStatusFilter.value?.let { status ->
            result = result.filter { it.status == status }
        }
        if (_searchQuery.value.isNotBlank()) {
            val q = _searchQuery.value.lowercase()
            result = result.filter {
                it.poNumber.lowercase().contains(q) ||
                it.vendorName.lowercase().contains(q)
            }
        }
        _filteredPOs.value = result
    }

    fun selectPO(po: PurchaseOrderModel?) {
        _selectedPO.value = po
        po?.let { loadPOTimeline(it.poId) }
    }

    fun loadPOById(poId: String) {
        _isLoading.value = true
        poRepo.getPurchaseOrderById(poId) { po, error ->
            _isLoading.value = false
            if (error != null) {
                _errorMessage.value = error
            } else {
                _selectedPO.value = po
                po?.let { loadPOTimeline(it.poId) }
            }
        }
    }

    fun loadPOTimeline(poId: String) {
        poRepo.getPOTimeline(poId) { timeline, _ ->
            _poTimeline.value = timeline ?: emptyList()
        }
    }

    fun initNewPO() {
        _draftPO.value = PurchaseOrderModel(
            poNumber = "PO-${System.currentTimeMillis()}",
            status = POStatus.DRAFT,
            createdBy = "Admin"
        )
    }

    fun updateDraftPO(po: PurchaseOrderModel) {
        _draftPO.value = po
    }

    fun validatePO(po: PurchaseOrderModel): List<String> {
        val errors = mutableListOf<String>()
        if (po.vendorId.isBlank()) errors.add("Please select a vendor")
        if (po.lineItems.isEmpty()) errors.add("Please add at least one item")
        po.lineItems.forEach { item ->
            if (item.quantity <= 0) errors.add("Quantity must be greater than 0 for ${item.itemName}")
            if (item.unitPrice <= 0) errors.add("Price must be greater than 0 for ${item.itemName}")
        }
        return errors
    }

    fun createPurchaseOrder(po: PurchaseOrderModel) {
        val errors = validatePO(po)
        if (errors.isNotEmpty()) {
            _errorMessage.value = errors.joinToString("\n")
            return
        }
        _isLoading.value = true
        poRepo.createPurchaseOrder(po) { success, message ->
            _isLoading.value = false
            if (success) {
                _successMessage.value = message
                _draftPO.value = null
                loadPurchaseOrders()
            } else {
                _errorMessage.value = message
            }
        }
    }

    fun updatePurchaseOrder(po: PurchaseOrderModel) {
        _isLoading.value = true
        poRepo.updatePurchaseOrder(po) { success, message ->
            _isLoading.value = false
            if (success) {
                _successMessage.value = message
                loadPurchaseOrders()
            } else {
                _errorMessage.value = message
            }
        }
    }

    fun sendPOToVendor(poId: String) {
        _isLoading.value = true
        poRepo.sendToVendor(poId) { success, message ->
            _isLoading.value = false
            if (success) {
                _successMessage.value = "PO sent to vendor"
                loadPurchaseOrders()
            } else {
                _errorMessage.value = message
            }
        }
    }

    fun approvePO(poId: String) {
        _isLoading.value = true
        poRepo.approvePO(poId, "Admin") { success, message ->
            _isLoading.value = false
            if (success) {
                _successMessage.value = "PO approved"
                loadPurchaseOrders()
            } else {
                _errorMessage.value = message
            }
        }
    }

    fun cancelPO(poId: String, reason: String) {
        _isLoading.value = true
        poRepo.cancelPO(poId, reason) { success, message ->
            _isLoading.value = false
            if (success) {
                _successMessage.value = "PO cancelled"
                loadPurchaseOrders()
            } else {
                _errorMessage.value = message
            }
        }
    }

    // ==================== PURCHASE RECEIVE FUNCTIONS ====================

    fun loadPurchaseReceives() {
        _isLoading.value = true
        receiveRepo.getPurchaseReceives { receives, error ->
            _isLoading.value = false
            if (error != null) {
                _errorMessage.value = error
            } else {
                _purchaseReceives.value = receives ?: emptyList()
                applyReceiveFilters()
            }
        }
    }

    fun setReceiveStatusFilter(status: ReceiveStatus?) {
        _receiveStatusFilter.value = status
        applyReceiveFilters()
    }

    fun setReceiveSearchQuery(query: String) {
        _searchQuery.value = query
        applyReceiveFilters()
    }

    private fun applyReceiveFilters() {
        var result = _purchaseReceives.value
        _receiveStatusFilter.value?.let { status ->
            result = result.filter { it.status == status }
        }
        if (_searchQuery.value.isNotBlank()) {
            val q = _searchQuery.value.lowercase()
            result = result.filter {
                it.receiveNumber.lowercase().contains(q) ||
                it.poNumber.lowercase().contains(q) ||
                it.vendorName.lowercase().contains(q)
            }
        }
        _filteredReceives.value = result
    }

    fun selectReceive(receive: PurchaseReceiveModel?) {
        _selectedReceive.value = receive
    }

    fun initReceiveFromPO(poId: String) {
        receiveRepo.createReceiveFromPO(poId) { receive, error ->
            if (error != null) {
                _errorMessage.value = error
            } else {
                _draftReceive.value = receive
            }
        }
    }

    fun updateDraftReceive(receive: PurchaseReceiveModel) {
        _draftReceive.value = receive
    }

    fun validateReceive(receive: PurchaseReceiveModel): List<String> {
        val errors = mutableListOf<String>()
        receive.lineItems.forEach { item ->
            if (item.receivedQty > item.orderedQty) {
                errors.add("Warning: Received qty (${item.receivedQty}) exceeds ordered qty (${item.orderedQty}) for ${item.itemName}")
            }
            if (item.damagedQty > item.receivedQty) {
                errors.add("Damaged qty cannot exceed received qty for ${item.itemName}")
            }
        }
        return errors
    }

    fun createPurchaseReceive(receive: PurchaseReceiveModel) {
        val errors = validateReceive(receive).filter { !it.startsWith("Warning") }
        if (errors.isNotEmpty()) {
            _errorMessage.value = errors.joinToString("\n")
            return
        }
        
        val totalReceived = receive.lineItems.sumOf { it.receivedQty }
        val totalOrdered = receive.lineItems.sumOf { it.orderedQty }
        val totalDamaged = receive.lineItems.sumOf { it.damagedQty }
        
        val status = when {
            totalReceived == 0 -> ReceiveStatus.PENDING
            totalReceived < totalOrdered -> ReceiveStatus.PARTIAL
            else -> ReceiveStatus.COMPLETE
        }
        
        val finalReceive = receive.copy(
            totalReceived = totalReceived,
            totalOrdered = totalOrdered,
            totalDamaged = totalDamaged,
            status = status,
            hasDiscrepancy = totalDamaged > 0 || receive.lineItems.any { it.receivedQty != it.orderedQty }
        )
        
        _isLoading.value = true
        receiveRepo.createPurchaseReceive(finalReceive) { success, message ->
            _isLoading.value = false
            if (success) {
                _successMessage.value = message
                _draftReceive.value = null
                loadPurchaseReceives()
                loadPurchaseOrders() // Refresh POs to update status
            } else {
                _errorMessage.value = message
            }
        }
    }

    fun confirmReceipt(receiveId: String) {
        _isLoading.value = true
        receiveRepo.confirmReceipt(receiveId, "Admin") { success, message ->
            _isLoading.value = false
            if (success) {
                _successMessage.value = "Receipt confirmed"
                loadPurchaseReceives()
            } else {
                _errorMessage.value = message
            }
        }
    }

    fun reportDiscrepancy(receiveId: String, notes: String) {
        _isLoading.value = true
        receiveRepo.reportDiscrepancy(receiveId, notes) { success, message ->
            _isLoading.value = false
            if (success) {
                _successMessage.value = "Discrepancy reported"
                loadPurchaseReceives()
            } else {
                _errorMessage.value = message
            }
        }
    }

    // ==================== SUMMARY FUNCTIONS ====================

    private fun loadSummaries() {
        vendorRepo.getVendorSummary { summary, _ ->
            _vendorSummary.value = summary
        }
        poRepo.getPOSummary { summary, _ ->
            _poSummary.value = summary
        }
        receiveRepo.getReceiveSummary { summary, _ ->
            _receiveSummary.value = summary
        }
    }

    fun refreshSummaries() {
        loadSummaries()
    }

    // ==================== UTILITY FUNCTIONS ====================

    fun clearError() {
        _errorMessage.value = null
    }

    fun clearSuccess() {
        _successMessage.value = null
    }

    fun clearDraftPO() {
        _draftPO.value = null
    }

    fun clearDraftReceive() {
        _draftReceive.value = null
    }

    fun getActiveVendorsList(): List<VendorModel> {
        return _vendors.value.filter { it.activeStatus }
    }

    fun getPOsByVendor(vendorId: String): List<PurchaseOrderModel> {
        return _purchaseOrders.value.filter { it.vendorId == vendorId }
    }

    fun getReceivablePOs(): List<PurchaseOrderModel> {
        return _purchaseOrders.value.filter { it.status in listOf(POStatus.SENT, POStatus.PARTIAL) }
    }

    fun getOverduePOs(): List<PurchaseOrderModel> {
        val now = System.currentTimeMillis()
        return _purchaseOrders.value.filter {
            it.expectedDelivery < now && it.status in listOf(POStatus.SENT, POStatus.PARTIAL)
        }
    }

    fun getPendingReceives(): List<PurchaseReceiveModel> {
        return _purchaseReceives.value.filter {
            it.status in listOf(ReceiveStatus.PENDING, ReceiveStatus.PARTIAL)
        }
    }
}
