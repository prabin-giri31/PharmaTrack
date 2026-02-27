package com.example.pharmatrack.viewModel

import androidx.lifecycle.ViewModel
import com.example.pharmatrack.model.*
import com.example.pharmatrack.repository.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class SalesViewModel : ViewModel() {
    private val orderRepo: SalesOrderRepo = SalesOrderRepoImpl()
    private val customerRepo: CustomerRepo = CustomerRepoImpl()
    private val invoiceRepo: InvoiceRepo = InvoiceRepoImpl()

    // Orders State
    private val _orders = MutableStateFlow<List<SalesOrderModel>>(emptyList())
    val orders: StateFlow<List<SalesOrderModel>> = _orders.asStateFlow()

    private val _filteredOrders = MutableStateFlow<List<SalesOrderModel>>(emptyList())
    val filteredOrders: StateFlow<List<SalesOrderModel>> = _filteredOrders.asStateFlow()

    private val _salesSummary = MutableStateFlow<SalesSummary?>(null)
    val salesSummary: StateFlow<SalesSummary?> = _salesSummary.asStateFlow()

    private val _selectedOrder = MutableStateFlow<SalesOrderModel?>(null)
    val selectedOrder: StateFlow<SalesOrderModel?> = _selectedOrder.asStateFlow()

    // Customers State
    private val _customers = MutableStateFlow<List<CustomerModel>>(emptyList())
    val customers: StateFlow<List<CustomerModel>> = _customers.asStateFlow()

    private val _filteredCustomers = MutableStateFlow<List<CustomerModel>>(emptyList())
    val filteredCustomers: StateFlow<List<CustomerModel>> = _filteredCustomers.asStateFlow()

    private val _customerSummary = MutableStateFlow<CustomerSummary?>(null)
    val customerSummary: StateFlow<CustomerSummary?> = _customerSummary.asStateFlow()

    private val _selectedCustomer = MutableStateFlow<CustomerModel?>(null)
    val selectedCustomer: StateFlow<CustomerModel?> = _selectedCustomer.asStateFlow()

    private val _customerOrders = MutableStateFlow<List<SalesOrderModel>>(emptyList())
    val customerOrders: StateFlow<List<SalesOrderModel>> = _customerOrders.asStateFlow()

    // Invoices State
    private val _invoices = MutableStateFlow<List<InvoiceModel>>(emptyList())
    val invoices: StateFlow<List<InvoiceModel>> = _invoices.asStateFlow()

    private val _filteredInvoices = MutableStateFlow<List<InvoiceModel>>(emptyList())
    val filteredInvoices: StateFlow<List<InvoiceModel>> = _filteredInvoices.asStateFlow()

    private val _invoiceSummary = MutableStateFlow<InvoiceSummary?>(null)
    val invoiceSummary: StateFlow<InvoiceSummary?> = _invoiceSummary.asStateFlow()

    private val _selectedInvoice = MutableStateFlow<InvoiceModel?>(null)
    val selectedInvoice: StateFlow<InvoiceModel?> = _selectedInvoice.asStateFlow()

    // Loading/Error States
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _successMessage = MutableStateFlow<String?>(null)
    val successMessage: StateFlow<String?> = _successMessage.asStateFlow()

    // Filter States
    private val _orderStatusFilter = MutableStateFlow<OrderStatus?>(null)
    val orderStatusFilter: StateFlow<OrderStatus?> = _orderStatusFilter.asStateFlow()

    private val _customerTypeFilter = MutableStateFlow<CustomerType?>(null)
    val customerTypeFilter: StateFlow<CustomerType?> = _customerTypeFilter.asStateFlow()

    private val _invoiceStatusFilter = MutableStateFlow<InvoiceStatus?>(null)
    val invoiceStatusFilter: StateFlow<InvoiceStatus?> = _invoiceStatusFilter.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    init {
        loadAllData()
    }

    fun loadAllData() {
        loadOrders()
        loadCustomers()
        loadInvoices()
        loadSummaries()
    }

    // Orders Functions
    fun loadOrders() {
        _isLoading.value = true
        orderRepo.getOrders { orders, error ->
            _isLoading.value = false
            if (error != null) {
                _errorMessage.value = error
            } else {
                _orders.value = orders ?: emptyList()
                applyOrderFilters()
            }
        }
    }

    fun setOrderStatusFilter(status: OrderStatus?) {
        _orderStatusFilter.value = status
        applyOrderFilters()
    }

    fun setOrderSearchQuery(query: String) {
        _searchQuery.value = query
        applyOrderFilters()
    }

    private fun applyOrderFilters() {
        var result = _orders.value
        _orderStatusFilter.value?.let { status ->
            result = result.filter { it.status == status }
        }
        if (_searchQuery.value.isNotBlank()) {
            val q = _searchQuery.value.lowercase()
            result = result.filter {
                it.orderId.lowercase().contains(q) ||
                it.customerName.lowercase().contains(q) ||
                it.customerPhone.contains(q)
            }
        }
        _filteredOrders.value = result
    }

    fun selectOrder(order: SalesOrderModel?) {
        _selectedOrder.value = order
    }

    fun createOrder(order: SalesOrderModel) {
        _isLoading.value = true
        orderRepo.createOrder(order) { success, message ->
            _isLoading.value = false
            if (success) {
                _successMessage.value = message
                loadOrders()
            } else {
                _errorMessage.value = message
            }
        }
    }

    fun updateOrderStatus(orderId: String, status: OrderStatus) {
        _isLoading.value = true
        orderRepo.updateOrderStatus(orderId, status) { success, message ->
            _isLoading.value = false
            if (success) {
                _successMessage.value = message
                loadOrders()
            } else {
                _errorMessage.value = message
            }
        }
    }

    fun shipOrder(orderId: String) {
        _isLoading.value = true
        orderRepo.shipOrder(orderId) { success, message ->
            _isLoading.value = false
            if (success) {
                _successMessage.value = message
                loadOrders()
            } else {
                _errorMessage.value = message
            }
        }
    }

    fun cancelOrder(orderId: String, reason: String) {
        _isLoading.value = true
        orderRepo.cancelOrder(orderId, reason) { success, message ->
            _isLoading.value = false
            if (success) {
                _successMessage.value = message
                loadOrders()
            } else {
                _errorMessage.value = message
            }
        }
    }

    // Customers Functions
    fun loadCustomers() {
        _isLoading.value = true
        customerRepo.getCustomers { customers, error ->
            _isLoading.value = false
            if (error != null) {
                _errorMessage.value = error
            } else {
                _customers.value = customers ?: emptyList()
                applyCustomerFilters()
            }
        }
    }

    fun setCustomerTypeFilter(type: CustomerType?) {
        _customerTypeFilter.value = type
        applyCustomerFilters()
    }

    fun setCustomerSearchQuery(query: String) {
        _searchQuery.value = query
        applyCustomerFilters()
    }

    private fun applyCustomerFilters() {
        var result = _customers.value
        _customerTypeFilter.value?.let { type ->
            result = result.filter { it.type == type }
        }
        if (_searchQuery.value.isNotBlank()) {
            val q = _searchQuery.value.lowercase()
            result = result.filter {
                it.name.lowercase().contains(q) ||
                it.email.lowercase().contains(q) ||
                it.phone.contains(q) ||
                it.city.lowercase().contains(q)
            }
        }
        _filteredCustomers.value = result
    }

    fun selectCustomer(customer: CustomerModel?) {
        _selectedCustomer.value = customer
        customer?.let { loadCustomerOrders(it.customerId) }
    }

    fun loadCustomerOrders(customerId: String) {
        customerRepo.getCustomerOrders(customerId) { orders, _ ->
            _customerOrders.value = orders ?: emptyList()
        }
    }

    fun createCustomer(customer: CustomerModel) {
        _isLoading.value = true
        customerRepo.createCustomer(customer) { success, message ->
            _isLoading.value = false
            if (success) {
                _successMessage.value = message
                loadCustomers()
            } else {
                _errorMessage.value = message
            }
        }
    }

    fun updateCustomer(customer: CustomerModel) {
        _isLoading.value = true
        customerRepo.updateCustomer(customer) { success, message ->
            _isLoading.value = false
            if (success) {
                _successMessage.value = message
                loadCustomers()
            } else {
                _errorMessage.value = message
            }
        }
    }

    fun deleteCustomer(customerId: String) {
        _isLoading.value = true
        customerRepo.deleteCustomer(customerId) { success, message ->
            _isLoading.value = false
            if (success) {
                _successMessage.value = message
                loadCustomers()
            } else {
                _errorMessage.value = message
            }
        }
    }

    // Invoices Functions
    fun loadInvoices() {
        _isLoading.value = true
        invoiceRepo.getInvoices { invoices, error ->
            _isLoading.value = false
            if (error != null) {
                _errorMessage.value = error
            } else {
                _invoices.value = invoices ?: emptyList()
                applyInvoiceFilters()
            }
        }
    }

    fun setInvoiceStatusFilter(status: InvoiceStatus?) {
        _invoiceStatusFilter.value = status
        applyInvoiceFilters()
    }

    fun setInvoiceSearchQuery(query: String) {
        _searchQuery.value = query
        applyInvoiceFilters()
    }

    private fun applyInvoiceFilters() {
        var result = _invoices.value
        _invoiceStatusFilter.value?.let { status ->
            result = result.filter { it.status == status }
        }
        if (_searchQuery.value.isNotBlank()) {
            val q = _searchQuery.value.lowercase()
            result = result.filter {
                it.invoiceNumber.lowercase().contains(q) ||
                it.customerName.lowercase().contains(q)
            }
        }
        _filteredInvoices.value = result
    }

    fun selectInvoice(invoice: InvoiceModel?) {
        _selectedInvoice.value = invoice
    }

    fun createInvoice(invoice: InvoiceModel) {
        _isLoading.value = true
        invoiceRepo.createInvoice(invoice) { success, message ->
            _isLoading.value = false
            if (success) {
                _successMessage.value = message
                loadInvoices()
            } else {
                _errorMessage.value = message
            }
        }
    }

    fun recordPayment(invoiceId: String, payment: PaymentRecord) {
        _isLoading.value = true
        invoiceRepo.recordPayment(invoiceId, payment) { success, message ->
            _isLoading.value = false
            if (success) {
                _successMessage.value = message
                loadInvoices()
            } else {
                _errorMessage.value = message
            }
        }
    }

    fun voidInvoice(invoiceId: String, reason: String) {
        _isLoading.value = true
        invoiceRepo.voidInvoice(invoiceId, reason) { success, message ->
            _isLoading.value = false
            if (success) {
                _successMessage.value = message
                loadInvoices()
            } else {
                _errorMessage.value = message
            }
        }
    }

    // Summary Functions
    private fun loadSummaries() {
        orderRepo.getSalesSummary { summary, _ ->
            _salesSummary.value = summary
        }
        customerRepo.getCustomerSummary { summary, _ ->
            _customerSummary.value = summary
        }
        invoiceRepo.getInvoiceSummary { summary, _ ->
            _invoiceSummary.value = summary
        }
    }

    fun refreshSummaries() {
        loadSummaries()
    }

    // Clear Messages
    fun clearError() {
        _errorMessage.value = null
    }

    fun clearSuccess() {
        _successMessage.value = null
    }

    // Utility Functions
    fun getOrdersByStatus(status: OrderStatus): List<SalesOrderModel> {
        return _orders.value.filter { it.status == status }
    }

    fun getCustomersByType(type: CustomerType): List<CustomerModel> {
        return _customers.value.filter { it.type == type }
    }

    fun getOverdueInvoices(): List<InvoiceModel> {
        return _invoices.value.filter { it.isOverdue }
    }

    fun getPendingInvoices(): List<InvoiceModel> {
        return _invoices.value.filter { it.status == InvoiceStatus.SENT || it.status == InvoiceStatus.PARTIAL }
    }
}
