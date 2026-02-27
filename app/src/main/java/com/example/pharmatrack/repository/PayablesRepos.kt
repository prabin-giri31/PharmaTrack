package com.example.pharmatrack.repository

import com.example.pharmatrack.model.*

// ==================== BILL REPOSITORY ====================

interface BillRepo {
    // CRUD operations
    fun getAllBills(callback: (List<BillModel>?, String?) -> Unit)
    fun getBillById(billId: String, callback: (BillModel?, String?) -> Unit)
    fun createBill(bill: BillModel, callback: (Boolean, String?) -> Unit)
    fun updateBill(bill: BillModel, callback: (Boolean, String?) -> Unit)
    fun deleteBill(billId: String, callback: (Boolean, String?) -> Unit)
    
    // Filtering
    fun getBillsByStatus(status: BillStatus, callback: (List<BillModel>?, String?) -> Unit)
    fun getBillsByVendor(vendorId: String, callback: (List<BillModel>?, String?) -> Unit)
    fun getOverdueBills(callback: (List<BillModel>?, String?) -> Unit)
    fun getUpcomingDueBills(daysAhead: Int, callback: (List<BillModel>?, String?) -> Unit)
    fun getBillsByPO(poId: String, callback: (List<BillModel>?, String?) -> Unit)
    
    // Actions
    fun recordPayment(billId: String, payment: BillPaymentRecord, callback: (Boolean, String?) -> Unit)
    fun markAsPaid(billId: String, callback: (Boolean, String?) -> Unit)
    fun voidBill(billId: String, callback: (Boolean, String?) -> Unit)
    
    // Summary
    fun getBillSummary(callback: (BillSummary?, String?) -> Unit)
}

// ==================== PAYMENT MADE REPOSITORY ====================

interface PaymentMadeRepo {
    // CRUD operations
    fun getAllPayments(callback: (List<PaymentMadeModel>?, String?) -> Unit)
    fun getPaymentById(paymentId: String, callback: (PaymentMadeModel?, String?) -> Unit)
    fun createPayment(payment: PaymentMadeModel, callback: (Boolean, String?) -> Unit)
    fun updatePayment(payment: PaymentMadeModel, callback: (Boolean, String?) -> Unit)
    
    // Filtering
    fun getPaymentsByVendor(vendorId: String, callback: (List<PaymentMadeModel>?, String?) -> Unit)
    fun getPaymentsByDateRange(startDate: Long, endDate: Long, callback: (List<PaymentMadeModel>?, String?) -> Unit)
    fun getPaymentsByMode(mode: PaymentMode, callback: (List<PaymentMadeModel>?, String?) -> Unit)
    fun getPaymentsByStatus(status: PaymentMadeStatus, callback: (List<PaymentMadeModel>?, String?) -> Unit)
    
    // Actions
    fun confirmPayment(paymentId: String, callback: (Boolean, String?) -> Unit)
    fun cancelPayment(paymentId: String, callback: (Boolean, String?) -> Unit)
    
    // Summary
    fun getPaymentSummary(callback: (PaymentSummary?, String?) -> Unit)
}

// ==================== VENDOR CREDIT REPOSITORY ====================

interface VendorCreditRepo {
    // CRUD operations
    fun getAllCredits(callback: (List<VendorCreditModel>?, String?) -> Unit)
    fun getCreditById(creditId: String, callback: (VendorCreditModel?, String?) -> Unit)
    fun createCredit(credit: VendorCreditModel, callback: (Boolean, String?) -> Unit)
    fun updateCredit(credit: VendorCreditModel, callback: (Boolean, String?) -> Unit)
    
    // Filtering
    fun getCreditsByVendor(vendorId: String, callback: (List<VendorCreditModel>?, String?) -> Unit)
    fun getCreditsByStatus(status: CreditStatus, callback: (List<VendorCreditModel>?, String?) -> Unit)
    fun getCreditsByReason(reason: CreditReason, callback: (List<VendorCreditModel>?, String?) -> Unit)
    fun getAvailableCredits(vendorId: String, callback: (List<VendorCreditModel>?, String?) -> Unit)
    
    // Actions
    fun applyToBill(creditId: String, application: CreditApplication, callback: (Boolean, String?) -> Unit)
    fun voidCredit(creditId: String, callback: (Boolean, String?) -> Unit)
    
    // Summary
    fun getCreditSummary(callback: (CreditSummary?, String?) -> Unit)
}

// ==================== PAYABLES DASHBOARD REPOSITORY ====================

interface PayablesDashboardRepo {
    fun getDashboardData(callback: (PayablesDashboardData?, String?) -> Unit)
    fun refreshDashboard(callback: (Boolean, String?) -> Unit)
}
