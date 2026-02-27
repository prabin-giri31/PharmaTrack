package com.example.pharmatrack.viewModel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.pharmatrack.model.*
import com.example.pharmatrack.repository.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class PayablesViewModel : ViewModel() {
    
    private val billRepo: BillRepo = BillRepoImpl()
    private val paymentRepo: PaymentMadeRepo = PaymentMadeRepoImpl()
    private val creditRepo: VendorCreditRepo = VendorCreditRepoImpl()
    private val dashboardRepo: PayablesDashboardRepo = PayablesDashboardRepoImpl()

    // ==================== DASHBOARD STATE ====================
    private val _dashboardData = MutableStateFlow<PayablesDashboardData?>(null)
    val dashboardData: StateFlow<PayablesDashboardData?> = _dashboardData.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    // ==================== BILLS STATE ====================
    private val _bills = MutableStateFlow<List<BillModel>>(emptyList())
    val bills: StateFlow<List<BillModel>> = _bills.asStateFlow()

    private val _filteredBills = MutableStateFlow<List<BillModel>>(emptyList())
    val filteredBills: StateFlow<List<BillModel>> = _filteredBills.asStateFlow()

    private val _selectedBill = MutableStateFlow<BillModel?>(null)
    val selectedBill: StateFlow<BillModel?> = _selectedBill.asStateFlow()

    private val _billSummary = MutableStateFlow<BillSummary?>(null)
    val billSummary: StateFlow<BillSummary?> = _billSummary.asStateFlow()

    private val _billStatusFilter = MutableStateFlow<BillStatus?>(null)
    val billStatusFilter: StateFlow<BillStatus?> = _billStatusFilter.asStateFlow()

    // ==================== PAYMENTS STATE ====================
    private val _payments = MutableStateFlow<List<PaymentMadeModel>>(emptyList())
    val payments: StateFlow<List<PaymentMadeModel>> = _payments.asStateFlow()

    private val _filteredPayments = MutableStateFlow<List<PaymentMadeModel>>(emptyList())
    val filteredPayments: StateFlow<List<PaymentMadeModel>> = _filteredPayments.asStateFlow()

    private val _selectedPayment = MutableStateFlow<PaymentMadeModel?>(null)
    val selectedPayment: StateFlow<PaymentMadeModel?> = _selectedPayment.asStateFlow()

    private val _paymentSummary = MutableStateFlow<PaymentSummary?>(null)
    val paymentSummary: StateFlow<PaymentSummary?> = _paymentSummary.asStateFlow()

    private val _paymentModeFilter = MutableStateFlow<PaymentMode?>(null)
    val paymentModeFilter: StateFlow<PaymentMode?> = _paymentModeFilter.asStateFlow()

    private val _paymentStatusFilter = MutableStateFlow<PaymentMadeStatus?>(null)
    val paymentStatusFilter: StateFlow<PaymentMadeStatus?> = _paymentStatusFilter.asStateFlow()

    // ==================== VENDOR CREDITS STATE ====================
    private val _credits = MutableStateFlow<List<VendorCreditModel>>(emptyList())
    val credits: StateFlow<List<VendorCreditModel>> = _credits.asStateFlow()

    private val _filteredCredits = MutableStateFlow<List<VendorCreditModel>>(emptyList())
    val filteredCredits: StateFlow<List<VendorCreditModel>> = _filteredCredits.asStateFlow()

    private val _selectedCredit = MutableStateFlow<VendorCreditModel?>(null)
    val selectedCredit: StateFlow<VendorCreditModel?> = _selectedCredit.asStateFlow()

    private val _creditSummary = MutableStateFlow<CreditSummary?>(null)
    val creditSummary: StateFlow<CreditSummary?> = _creditSummary.asStateFlow()

    private val _creditStatusFilter = MutableStateFlow<CreditStatus?>(null)
    val creditStatusFilter: StateFlow<CreditStatus?> = _creditStatusFilter.asStateFlow()

    private val _creditReasonFilter = MutableStateFlow<CreditReason?>(null)
    val creditReasonFilter: StateFlow<CreditReason?> = _creditReasonFilter.asStateFlow()

    // ==================== SEARCH STATE ====================
    private val _billSearchQuery = MutableStateFlow("")
    val billSearchQuery: StateFlow<String> = _billSearchQuery.asStateFlow()

    private val _paymentSearchQuery = MutableStateFlow("")
    val paymentSearchQuery: StateFlow<String> = _paymentSearchQuery.asStateFlow()

    private val _creditSearchQuery = MutableStateFlow("")
    val creditSearchQuery: StateFlow<String> = _creditSearchQuery.asStateFlow()

    // ==================== UNPAID BILLS FOR PAYMENT ====================
    private val _unpaidBills = MutableStateFlow<List<BillModel>>(emptyList())
    val unpaidBills: StateFlow<List<BillModel>> = _unpaidBills.asStateFlow()

    // ==================== AVAILABLE CREDITS FOR APPLICATION ====================
    private val _availableCredits = MutableStateFlow<List<VendorCreditModel>>(emptyList())
    val availableCredits: StateFlow<List<VendorCreditModel>> = _availableCredits.asStateFlow()

    init {
        loadDashboard()
        loadAllBills()
        loadAllPayments()
        loadAllCredits()
    }

    // ==================== DASHBOARD FUNCTIONS ====================

    fun loadDashboard() {
        _isLoading.value = true
        viewModelScope.launch {
            dashboardRepo.getDashboardData { data, error ->
                _isLoading.value = false
                if (error != null) {
                    _errorMessage.value = error
                } else {
                    _dashboardData.value = data
                }
            }
        }
    }

    fun refreshDashboard() {
        loadDashboard()
        loadAllBills()
        loadAllPayments()
        loadAllCredits()
    }

    // ==================== BILL FUNCTIONS ====================

    fun loadAllBills() {
        _isLoading.value = true
        billRepo.getAllBills { result, error ->
            _isLoading.value = false
            if (error != null) {
                _errorMessage.value = error
            } else {
                _bills.value = result ?: emptyList()
                applyBillFilters()
            }
        }
        billRepo.getBillSummary { summary, _ ->
            _billSummary.value = summary
        }
    }

    fun loadBillById(billId: String) {
        _isLoading.value = true
        billRepo.getBillById(billId) { bill, error ->
            _isLoading.value = false
            if (error != null) {
                _errorMessage.value = error
            } else {
                _selectedBill.value = bill
            }
        }
    }

    fun setBillStatusFilter(status: BillStatus?) {
        _billStatusFilter.value = status
        applyBillFilters()
    }

    fun setBillSearchQuery(query: String) {
        _billSearchQuery.value = query
        applyBillFilters()
    }

    private fun applyBillFilters() {
        var filtered = _bills.value
        
        _billStatusFilter.value?.let { status ->
            filtered = filtered.filter { it.status == status }
        }
        
        if (_billSearchQuery.value.isNotBlank()) {
            val query = _billSearchQuery.value.lowercase()
            filtered = filtered.filter {
                it.billNumber.lowercase().contains(query) ||
                it.vendorName.lowercase().contains(query) ||
                it.linkedPONumber?.lowercase()?.contains(query) == true
            }
        }
        
        _filteredBills.value = filtered
    }

    fun createBill(bill: BillModel, onResult: (Boolean, String?) -> Unit) {
        _isLoading.value = true
        billRepo.createBill(bill) { success, error ->
            _isLoading.value = false
            if (success) {
                loadAllBills()
                loadDashboard()
            }
            onResult(success, error)
        }
    }

    fun updateBill(bill: BillModel, onResult: (Boolean, String?) -> Unit) {
        _isLoading.value = true
        billRepo.updateBill(bill) { success, error ->
            _isLoading.value = false
            if (success) {
                loadAllBills()
                _selectedBill.value = bill
            }
            onResult(success, error)
        }
    }

    fun recordBillPayment(billId: String, payment: BillPaymentRecord, onResult: (Boolean, String?) -> Unit) {
        _isLoading.value = true
        billRepo.recordPayment(billId, payment) { success, error ->
            _isLoading.value = false
            if (success) {
                loadBillById(billId)
                loadAllBills()
                loadDashboard()
            }
            onResult(success, error)
        }
    }

    fun markBillAsPaid(billId: String, onResult: (Boolean, String?) -> Unit) {
        _isLoading.value = true
        billRepo.markAsPaid(billId) { success, error ->
            _isLoading.value = false
            if (success) {
                loadBillById(billId)
                loadAllBills()
                loadDashboard()
            }
            onResult(success, error)
        }
    }

    fun voidBill(billId: String, onResult: (Boolean, String?) -> Unit) {
        _isLoading.value = true
        billRepo.voidBill(billId) { success, error ->
            _isLoading.value = false
            if (success) {
                loadBillById(billId)
                loadAllBills()
                loadDashboard()
            }
            onResult(success, error)
        }
    }

    fun deleteBill(billId: String, onResult: (Boolean, String?) -> Unit) {
        _isLoading.value = true
        billRepo.deleteBill(billId) { success, error ->
            _isLoading.value = false
            if (success) {
                loadAllBills()
                loadDashboard()
            }
            onResult(success, error)
        }
    }

    fun loadUnpaidBills() {
        billRepo.getAllBills { result, _ ->
            _unpaidBills.value = (result ?: emptyList()).filter { 
                it.status in listOf(BillStatus.OPEN, BillStatus.PARTIAL, BillStatus.OVERDUE) 
            }
        }
    }

    fun loadUnpaidBillsForVendor(vendorId: String) {
        billRepo.getBillsByVendor(vendorId) { result, _ ->
            _unpaidBills.value = (result ?: emptyList()).filter {
                it.status in listOf(BillStatus.OPEN, BillStatus.PARTIAL, BillStatus.OVERDUE)
            }
        }
    }

    // ==================== PAYMENT FUNCTIONS ====================

    fun loadAllPayments() {
        _isLoading.value = true
        paymentRepo.getAllPayments { result, error ->
            _isLoading.value = false
            if (error != null) {
                _errorMessage.value = error
            } else {
                _payments.value = result ?: emptyList()
                applyPaymentFilters()
            }
        }
        paymentRepo.getPaymentSummary { summary, _ ->
            _paymentSummary.value = summary
        }
    }

    fun loadPaymentById(paymentId: String) {
        _isLoading.value = true
        paymentRepo.getPaymentById(paymentId) { payment, error ->
            _isLoading.value = false
            if (error != null) {
                _errorMessage.value = error
            } else {
                _selectedPayment.value = payment
            }
        }
    }

    fun setPaymentModeFilter(mode: PaymentMode?) {
        _paymentModeFilter.value = mode
        applyPaymentFilters()
    }

    fun setPaymentStatusFilter(status: PaymentMadeStatus?) {
        _paymentStatusFilter.value = status
        applyPaymentFilters()
    }

    fun setPaymentSearchQuery(query: String) {
        _paymentSearchQuery.value = query
        applyPaymentFilters()
    }

    private fun applyPaymentFilters() {
        var filtered = _payments.value
        
        _paymentModeFilter.value?.let { mode ->
            filtered = filtered.filter { it.paymentMode == mode }
        }
        
        _paymentStatusFilter.value?.let { status ->
            filtered = filtered.filter { it.status == status }
        }
        
        if (_paymentSearchQuery.value.isNotBlank()) {
            val query = _paymentSearchQuery.value.lowercase()
            filtered = filtered.filter {
                it.paymentNumber.lowercase().contains(query) ||
                it.vendorName.lowercase().contains(query) ||
                it.referenceNumber.lowercase().contains(query)
            }
        }
        
        _filteredPayments.value = filtered
    }

    fun createPayment(payment: PaymentMadeModel, onResult: (Boolean, String?) -> Unit) {
        _isLoading.value = true
        paymentRepo.createPayment(payment) { success, error ->
            _isLoading.value = false
            if (success) {
                // Update linked bills
                payment.linkedBills.forEach { allocation ->
                    val paymentRecord = BillPaymentRecord(
                        paymentId = payment.id,
                        paymentDate = payment.paymentDate,
                        amount = allocation.allocatedAmount,
                        paymentMode = payment.paymentMode,
                        referenceNumber = payment.referenceNumber
                    )
                    billRepo.recordPayment(allocation.billId, paymentRecord) { _, _ -> }
                }
                loadAllPayments()
                loadAllBills()
                loadDashboard()
            }
            onResult(success, error)
        }
    }

    fun confirmPayment(paymentId: String, onResult: (Boolean, String?) -> Unit) {
        _isLoading.value = true
        paymentRepo.confirmPayment(paymentId) { success, error ->
            _isLoading.value = false
            if (success) {
                loadPaymentById(paymentId)
                loadAllPayments()
                loadDashboard()
            }
            onResult(success, error)
        }
    }

    fun cancelPayment(paymentId: String, onResult: (Boolean, String?) -> Unit) {
        _isLoading.value = true
        paymentRepo.cancelPayment(paymentId) { success, error ->
            _isLoading.value = false
            if (success) {
                loadPaymentById(paymentId)
                loadAllPayments()
                loadDashboard()
            }
            onResult(success, error)
        }
    }

    // ==================== VENDOR CREDIT FUNCTIONS ====================

    fun loadAllCredits() {
        _isLoading.value = true
        creditRepo.getAllCredits { result, error ->
            _isLoading.value = false
            if (error != null) {
                _errorMessage.value = error
            } else {
                _credits.value = result ?: emptyList()
                applyCreditFilters()
            }
        }
        creditRepo.getCreditSummary { summary, _ ->
            _creditSummary.value = summary
        }
    }

    fun loadCreditById(creditId: String) {
        _isLoading.value = true
        creditRepo.getCreditById(creditId) { credit, error ->
            _isLoading.value = false
            if (error != null) {
                _errorMessage.value = error
            } else {
                _selectedCredit.value = credit
            }
        }
    }

    fun setCreditStatusFilter(status: CreditStatus?) {
        _creditStatusFilter.value = status
        applyCreditFilters()
    }

    fun setCreditReasonFilter(reason: CreditReason?) {
        _creditReasonFilter.value = reason
        applyCreditFilters()
    }

    fun setCreditSearchQuery(query: String) {
        _creditSearchQuery.value = query
        applyCreditFilters()
    }

    private fun applyCreditFilters() {
        var filtered = _credits.value
        
        _creditStatusFilter.value?.let { status ->
            filtered = filtered.filter { it.status == status }
        }
        
        _creditReasonFilter.value?.let { reason ->
            filtered = filtered.filter { it.reason == reason }
        }
        
        if (_creditSearchQuery.value.isNotBlank()) {
            val query = _creditSearchQuery.value.lowercase()
            filtered = filtered.filter {
                it.creditNumber.lowercase().contains(query) ||
                it.vendorName.lowercase().contains(query) ||
                it.linkedReceiveNumber?.lowercase()?.contains(query) == true
            }
        }
        
        _filteredCredits.value = filtered
    }

    fun createCredit(credit: VendorCreditModel, onResult: (Boolean, String?) -> Unit) {
        _isLoading.value = true
        creditRepo.createCredit(credit) { success, error ->
            _isLoading.value = false
            if (success) {
                loadAllCredits()
                loadDashboard()
            }
            onResult(success, error)
        }
    }

    fun applyCredit(creditId: String, application: CreditApplication, onResult: (Boolean, String?) -> Unit) {
        _isLoading.value = true
        creditRepo.applyToBill(creditId, application) { success, error ->
            _isLoading.value = false
            if (success) {
                // Update the bill with the credit application
                val paymentRecord = BillPaymentRecord(
                    paymentId = "credit_$creditId",
                    paymentDate = application.appliedDate,
                    amount = application.appliedAmount,
                    paymentMode = PaymentMode.CREDIT_CARD, // Placeholder
                    referenceNumber = "Credit Applied: $creditId"
                )
                billRepo.recordPayment(application.billId, paymentRecord) { _, _ -> }
                
                loadCreditById(creditId)
                loadAllCredits()
                loadAllBills()
                loadDashboard()
            }
            onResult(success, error)
        }
    }

    fun voidCredit(creditId: String, onResult: (Boolean, String?) -> Unit) {
        _isLoading.value = true
        creditRepo.voidCredit(creditId) { success, error ->
            _isLoading.value = false
            if (success) {
                loadCreditById(creditId)
                loadAllCredits()
                loadDashboard()
            }
            onResult(success, error)
        }
    }

    fun loadAvailableCreditsForVendor(vendorId: String) {
        creditRepo.getAvailableCredits(vendorId) { result, _ ->
            _availableCredits.value = result ?: emptyList()
        }
    }

    // ==================== UTILITY FUNCTIONS ====================

    fun clearError() {
        _errorMessage.value = null
    }

    fun clearSelectedBill() {
        _selectedBill.value = null
    }

    fun clearSelectedPayment() {
        _selectedPayment.value = null
    }

    fun clearSelectedCredit() {
        _selectedCredit.value = null
    }

    fun clearAllFilters() {
        _billStatusFilter.value = null
        _billSearchQuery.value = ""
        _paymentModeFilter.value = null
        _paymentStatusFilter.value = null
        _paymentSearchQuery.value = ""
        _creditStatusFilter.value = null
        _creditReasonFilter.value = null
        _creditSearchQuery.value = ""
        applyBillFilters()
        applyPaymentFilters()
        applyCreditFilters()
    }

    // Generate next bill number
    fun generateBillNumber(): String {
        val year = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR)
        val maxNum = _bills.value
            .filter { it.billNumber.startsWith("BILL-$year") }
            .mapNotNull { it.billNumber.substringAfterLast("-").toIntOrNull() }
            .maxOrNull() ?: 0
        return "BILL-$year-${String.format("%03d", maxNum + 1)}"
    }

    // Generate next payment number
    fun generatePaymentNumber(): String {
        val year = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR)
        val maxNum = _payments.value
            .filter { it.paymentNumber.startsWith("PAY-$year") }
            .mapNotNull { it.paymentNumber.substringAfterLast("-").toIntOrNull() }
            .maxOrNull() ?: 0
        return "PAY-$year-${String.format("%03d", maxNum + 1)}"
    }

    // Generate next credit number
    fun generateCreditNumber(): String {
        val year = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR)
        val maxNum = _credits.value
            .filter { it.creditNumber.startsWith("CN-$year") }
            .mapNotNull { it.creditNumber.substringAfterLast("-").toIntOrNull() }
            .maxOrNull() ?: 0
        return "CN-$year-${String.format("%03d", maxNum + 1)}"
    }
}
