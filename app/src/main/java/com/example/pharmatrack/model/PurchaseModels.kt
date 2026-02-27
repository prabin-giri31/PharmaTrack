package com.example.pharmatrack.model

// ==================== VENDOR MODELS ====================

data class VendorModel(
    val vendorId: String = "",
    val name: String = "",
    val contactPerson: String = "",
    val email: String = "",
    val phone: String = "",
    val altPhone: String = "",
    val address: String = "",
    val city: String = "",
    val state: String = "",
    val postalCode: String = "",
    val category: VendorCategory = VendorCategory.PHARMACEUTICAL,
    val paymentTerms: PaymentTerms = PaymentTerms.NET_30,
    val creditLimit: Double = 0.0,
    val currentBalance: Double = 0.0,
    val rating: Double = 0.0,
    val totalOrders: Int = 0,
    val activeStatus: Boolean = true,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

enum class VendorCategory {
    PHARMACEUTICAL,
    MEDICAL_EQUIPMENT,
    CONSUMABLES,
    LABORATORY,
    GENERIC,
    BRANDED,
    OTHER
}

enum class PaymentTerms {
    IMMEDIATE,
    NET_15,
    NET_30,
    NET_45,
    NET_60,
    COD
}

data class VendorSummary(
    val totalVendors: Int = 0,
    val activeVendors: Int = 0,
    val inactiveVendors: Int = 0,
    val totalOutstanding: Double = 0.0,
    val vendorsByCategory: Map<VendorCategory, Int> = emptyMap(),
    val topRatedVendors: List<VendorModel> = emptyList()
)

data class VendorPerformance(
    val vendorId: String = "",
    val totalOrders: Int = 0,
    val completedOrders: Int = 0,
    val pendingOrders: Int = 0,
    val cancelledOrders: Int = 0,
    val onTimeDeliveryRate: Double = 0.0,
    val averageDeliveryDays: Double = 0.0,
    val totalOrderValue: Double = 0.0,
    val averageOrderValue: Double = 0.0,
    val qualityRating: Double = 0.0,
    val lastOrderDate: Long? = null,
    val creditBalance: Double = 0.0
)

// ==================== PURCHASE ORDER MODELS ====================

data class PurchaseOrderModel(
    val poId: String = "",
    val poNumber: String = "",
    val vendorId: String = "",
    val vendorName: String = "",
    val orderDate: Long = System.currentTimeMillis(),
    val expectedDelivery: Long = System.currentTimeMillis(),
    val status: POStatus = POStatus.DRAFT,
    val lineItems: List<POLineItem> = emptyList(),
    val subtotal: Double = 0.0,
    val taxAmount: Double = 0.0,
    val discountAmount: Double = 0.0,
    val shippingCost: Double = 0.0,
    val totalAmount: Double = 0.0,
    val paymentTerms: PaymentTerms = PaymentTerms.NET_30,
    val notes: String = "",
    val shippingAddress: String = "",
    val createdBy: String = "",
    val approvedBy: String = "",
    val approvedAt: Long? = null,
    val sentAt: Long? = null,
    val receivedAt: Long? = null,
    val cancelledAt: Long? = null,
    val cancellationReason: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

data class POLineItem(
    val lineId: String = "",
    val itemId: String = "",
    val itemName: String = "",
    val itemSku: String = "",
    val quantity: Int = 0,
    val receivedQuantity: Int = 0,
    val unitPrice: Double = 0.0,
    val discount: Double = 0.0,
    val taxRate: Double = 0.0,
    val total: Double = 0.0
)

enum class POStatus {
    DRAFT,
    PENDING_APPROVAL,
    APPROVED,
    SENT,
    PARTIAL,
    RECEIVED,
    CANCELLED,
    CLOSED
}

data class POSummary(
    val totalPOs: Int = 0,
    val draftPOs: Int = 0,
    val pendingPOs: Int = 0,
    val sentPOs: Int = 0,
    val partialPOs: Int = 0,
    val receivedPOs: Int = 0,
    val cancelledPOs: Int = 0,
    val totalValue: Double = 0.0,
    val pendingValue: Double = 0.0,
    val overdueDeliveries: Int = 0,
    val thisMonthPOs: Int = 0,
    val thisMonthValue: Double = 0.0
)

data class POStatusTimeline(
    val status: POStatus,
    val timestamp: Long,
    val user: String,
    val notes: String = ""
)

// ==================== PURCHASE RECEIVE MODELS ====================

data class PurchaseReceiveModel(
    val receiveId: String = "",
    val receiveNumber: String = "",
    val poId: String = "",
    val poNumber: String = "",
    val vendorId: String = "",
    val vendorName: String = "",
    val receivedDate: Long = System.currentTimeMillis(),
    val status: ReceiveStatus = ReceiveStatus.PENDING,
    val lineItems: List<ReceiveLineItem> = emptyList(),
    val totalOrdered: Int = 0,
    val totalReceived: Int = 0,
    val totalDamaged: Int = 0,
    val notes: String = "",
    val receivedBy: String = "",
    val confirmedBy: String = "",
    val confirmedAt: Long? = null,
    val hasDiscrepancy: Boolean = false,
    val discrepancyNotes: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

data class ReceiveLineItem(
    val lineId: String = "",
    val itemId: String = "",
    val itemName: String = "",
    val itemSku: String = "",
    val orderedQty: Int = 0,
    val receivedQty: Int = 0,
    val damagedQty: Int = 0,
    val acceptedQty: Int = 0,
    val unitPrice: Double = 0.0,
    val batchNumber: String = "",
    val expiryDate: Long? = null,
    val notes: String = ""
)

enum class ReceiveStatus {
    PENDING,
    PARTIAL,
    COMPLETE,
    CONFIRMED,
    DISCREPANCY_REPORTED
}

data class ReceiveSummary(
    val totalReceives: Int = 0,
    val pendingReceives: Int = 0,
    val partialReceives: Int = 0,
    val completedReceives: Int = 0,
    val confirmedReceives: Int = 0,
    val withDiscrepancies: Int = 0,
    val totalItemsReceived: Int = 0,
    val totalDamagedItems: Int = 0,
    val pendingConfirmation: Int = 0
)

// ==================== SHARED/UTILITY MODELS ====================

data class PurchaseDashboardData(
    val vendorSummary: VendorSummary = VendorSummary(),
    val poSummary: POSummary = POSummary(),
    val receiveSummary: ReceiveSummary = ReceiveSummary(),
    val recentPOs: List<PurchaseOrderModel> = emptyList(),
    val pendingReceives: List<PurchaseReceiveModel> = emptyList(),
    val topVendors: List<VendorModel> = emptyList()
)

data class VendorCredit(
    val creditId: String = "",
    val vendorId: String = "",
    val receiveId: String = "",
    val amount: Double = 0.0,
    val reason: String = "",
    val status: PurchaseCreditStatus = PurchaseCreditStatus.PENDING,
    val createdAt: Long = System.currentTimeMillis()
)

enum class PurchaseCreditStatus {
    PENDING,
    APPROVED,
    APPLIED,
    REJECTED
}
