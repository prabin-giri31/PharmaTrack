package com.example.pharmatrack.model

// ==================== SALES ORDER MODELS ====================

data class SalesOrderModel(
    val orderId: String = "",
    val customerId: String = "",
    val customerName: String = "",
    val customerPhone: String = "",
    val lineItems: List<OrderLineItem> = emptyList(),
    val subtotal: Double = 0.0,
    val taxAmount: Double = 0.0,
    val discountAmount: Double = 0.0,
    val totalAmount: Double = 0.0,
    val status: OrderStatus = OrderStatus.PENDING,
    val paymentStatus: PaymentStatus = PaymentStatus.UNPAID,
    val paymentMethod: String = "",
    val notes: String = "",
    val shippingAddress: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val shippedAt: Long? = null,
    val deliveredAt: Long? = null,
    val createdBy: String = ""
) {
    constructor() : this("", "", "", "", emptyList(), 0.0, 0.0, 0.0, 0.0, 
        OrderStatus.PENDING, PaymentStatus.UNPAID, "", "", "", 0L, 0L, null, null, "")
}

data class OrderLineItem(
    val itemId: String = "",
    val itemName: String = "",
    val quantity: Int = 0,
    val unitPrice: Double = 0.0,
    val discount: Double = 0.0,
    val total: Double = 0.0
) {
    constructor() : this("", "", 0, 0.0, 0.0, 0.0)
}

enum class OrderStatus {
    PENDING, CONFIRMED, PROCESSING, SHIPPED, DELIVERED, CANCELLED, RETURNED
}

enum class PaymentStatus {
    UNPAID, PARTIAL, PAID, REFUNDED
}

data class SalesSummary(
    val totalOrders: Int = 0,
    val totalRevenue: Double = 0.0,
    val pendingOrders: Int = 0,
    val processingOrders: Int = 0,
    val shippedOrders: Int = 0,
    val completedOrders: Int = 0,
    val todayOrders: Int = 0,
    val todayRevenue: Double = 0.0
)

// ==================== CUSTOMER MODELS ====================

data class CustomerModel(
    val customerId: String = "",
    val name: String = "",
    val email: String = "",
    val phone: String = "",
    val alternatePhone: String = "",
    val type: CustomerType = CustomerType.RETAIL,
    val address: String = "",
    val city: String = "",
    val state: String = "",
    val pincode: String = "",
    val creditLimit: Double = 0.0,
    val currentBalance: Double = 0.0,
    val totalPurchases: Double = 0.0,
    val orderCount: Int = 0,
    val preferredItems: List<String> = emptyList(),
    val notes: String = "",
    val isActive: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
    val lastOrderAt: Long? = null
) {
    constructor() : this("", "", "", "", "", CustomerType.RETAIL, "", "", "", "",
        0.0, 0.0, 0.0, 0, emptyList(), "", true, 0L, null)
    
    val fullAddress: String get() = listOf(address, city, state, pincode)
        .filter { it.isNotEmpty() }.joinToString(", ")
    
    val availableCredit: Double get() = (creditLimit - currentBalance).coerceAtLeast(0.0)
}

enum class CustomerType {
    RETAIL, WHOLESALE, HOSPITAL, CLINIC, PHARMACY, DISTRIBUTOR
}

data class CustomerSummary(
    val totalCustomers: Int = 0,
    val activeCustomers: Int = 0,
    val newCustomersThisMonth: Int = 0,
    val totalOutstanding: Double = 0.0,
    val customersByType: Map<CustomerType, Int> = emptyMap()
)

// ==================== INVOICE MODELS ====================

data class InvoiceModel(
    val invoiceId: String = "",
    val invoiceNumber: String = "",
    val orderId: String = "",
    val customerId: String = "",
    val customerName: String = "",
    val customerAddress: String = "",
    val lineItems: List<InvoiceLineItem> = emptyList(),
    val subtotal: Double = 0.0,
    val taxAmount: Double = 0.0,
    val discountAmount: Double = 0.0,
    val totalAmount: Double = 0.0,
    val paidAmount: Double = 0.0,
    val dueAmount: Double = 0.0,
    val status: InvoiceStatus = InvoiceStatus.DRAFT,
    val dueDate: Long = System.currentTimeMillis(),
    val payments: List<PaymentRecord> = emptyList(),
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    constructor() : this("", "", "", "", "", "", emptyList(), 0.0, 0.0, 0.0, 0.0, 0.0, 0.0,
        InvoiceStatus.DRAFT, 0L, emptyList(), "", 0L, 0L)
    
    val isOverdue: Boolean get() = status != InvoiceStatus.PAID && dueDate < System.currentTimeMillis()
    val daysOverdue: Int get() = if (isOverdue) 
        ((System.currentTimeMillis() - dueDate) / (24 * 60 * 60 * 1000)).toInt() else 0
}

data class InvoiceLineItem(
    val itemId: String = "",
    val itemName: String = "",
    val description: String = "",
    val quantity: Int = 0,
    val unitPrice: Double = 0.0,
    val taxRate: Double = 0.0,
    val discount: Double = 0.0,
    val total: Double = 0.0
) {
    constructor() : this("", "", "", 0, 0.0, 0.0, 0.0, 0.0)
}

data class PaymentRecord(
    val paymentId: String = "",
    val amount: Double = 0.0,
    val method: String = "",
    val reference: String = "",
    val notes: String = "",
    val recordedBy: String = "",
    val recordedAt: Long = System.currentTimeMillis()
) {
    constructor() : this("", 0.0, "", "", "", "", 0L)
}

enum class InvoiceStatus {
    DRAFT, SENT, VIEWED, PARTIAL, PAID, OVERDUE, CANCELLED, VOID
}

data class InvoiceSummary(
    val totalInvoices: Int = 0,
    val totalAmount: Double = 0.0,
    val paidAmount: Double = 0.0,
    val pendingAmount: Double = 0.0,
    val overdueCount: Int = 0,
    val overdueAmount: Double = 0.0,
    val thisMonthInvoices: Int = 0,
    val thisMonthAmount: Double = 0.0
)
