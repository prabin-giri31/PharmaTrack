package com.example.pharmatrack.repository

import com.example.pharmatrack.model.*

// ==================== VENDOR REPOSITORY ====================

interface VendorRepo {
    fun getVendors(callback: (List<VendorModel>?, String?) -> Unit)
    fun getVendorById(vendorId: String, callback: (VendorModel?, String?) -> Unit)
    fun getVendorsByCategory(category: VendorCategory, callback: (List<VendorModel>?, String?) -> Unit)
    fun getActiveVendors(callback: (List<VendorModel>?, String?) -> Unit)
    fun searchVendors(query: String, callback: (List<VendorModel>?, String?) -> Unit)
    fun createVendor(vendor: VendorModel, callback: (Boolean, String?) -> Unit)
    fun updateVendor(vendor: VendorModel, callback: (Boolean, String?) -> Unit)
    fun deactivateVendor(vendorId: String, callback: (Boolean, String?) -> Unit)
    fun activateVendor(vendorId: String, callback: (Boolean, String?) -> Unit)
    fun getVendorOrders(vendorId: String, callback: (List<PurchaseOrderModel>?, String?) -> Unit)
    fun getVendorPerformance(vendorId: String, callback: (VendorPerformance?, String?) -> Unit)
    fun getVendorSummary(callback: (VendorSummary?, String?) -> Unit)
}

// ==================== PURCHASE ORDER REPOSITORY ====================

interface PurchaseOrderRepo {
    fun getPurchaseOrders(callback: (List<PurchaseOrderModel>?, String?) -> Unit)
    fun getPurchaseOrderById(poId: String, callback: (PurchaseOrderModel?, String?) -> Unit)
    fun getPurchaseOrdersByVendor(vendorId: String, callback: (List<PurchaseOrderModel>?, String?) -> Unit)
    fun getPurchaseOrdersByStatus(status: POStatus, callback: (List<PurchaseOrderModel>?, String?) -> Unit)
    fun getOverduePOs(callback: (List<PurchaseOrderModel>?, String?) -> Unit)
    fun createPurchaseOrder(po: PurchaseOrderModel, callback: (Boolean, String?) -> Unit)
    fun updatePurchaseOrder(po: PurchaseOrderModel, callback: (Boolean, String?) -> Unit)
    fun updatePOStatus(poId: String, status: POStatus, notes: String, callback: (Boolean, String?) -> Unit)
    fun sendToVendor(poId: String, callback: (Boolean, String?) -> Unit)
    fun cancelPO(poId: String, reason: String, callback: (Boolean, String?) -> Unit)
    fun approvePO(poId: String, approvedBy: String, callback: (Boolean, String?) -> Unit)
    fun getPOSummary(callback: (POSummary?, String?) -> Unit)
    fun getPOTimeline(poId: String, callback: (List<POStatusTimeline>?, String?) -> Unit)
}

// ==================== PURCHASE RECEIVE REPOSITORY ====================

interface PurchaseReceiveRepo {
    fun getPurchaseReceives(callback: (List<PurchaseReceiveModel>?, String?) -> Unit)
    fun getPurchaseReceiveById(receiveId: String, callback: (PurchaseReceiveModel?, String?) -> Unit)
    fun getPurchaseReceivesByPO(poId: String, callback: (List<PurchaseReceiveModel>?, String?) -> Unit)
    fun getPurchaseReceivesByVendor(vendorId: String, callback: (List<PurchaseReceiveModel>?, String?) -> Unit)
    fun getPurchaseReceivesByStatus(status: ReceiveStatus, callback: (List<PurchaseReceiveModel>?, String?) -> Unit)
    fun getPendingReceives(callback: (List<PurchaseReceiveModel>?, String?) -> Unit)
    fun createPurchaseReceive(receive: PurchaseReceiveModel, callback: (Boolean, String?) -> Unit)
    fun updatePurchaseReceive(receive: PurchaseReceiveModel, callback: (Boolean, String?) -> Unit)
    fun confirmReceipt(receiveId: String, confirmedBy: String, callback: (Boolean, String?) -> Unit)
    fun reportDiscrepancy(receiveId: String, notes: String, callback: (Boolean, String?) -> Unit)
    fun getReceiveSummary(callback: (ReceiveSummary?, String?) -> Unit)
    fun createReceiveFromPO(poId: String, callback: (PurchaseReceiveModel?, String?) -> Unit)
}

// ==================== PURCHASE DASHBOARD REPOSITORY ====================

interface PurchaseDashboardRepo {
    fun getDashboardData(callback: (PurchaseDashboardData?, String?) -> Unit)
    fun refreshDashboard(callback: (Boolean, String?) -> Unit)
}
