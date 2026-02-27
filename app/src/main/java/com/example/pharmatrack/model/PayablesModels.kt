package com.example.pharmatrack.model

// ==================== BILL MODELS ====================

data class BillModel(
    val id: String = "",
    val billNumber: String = "",
    val vendorId: String = "",
    val vendorName: String = "",
    val billDate: Long = System.currentTimeMillis(),
    val dueDate: Long = System.currentTimeMillis(),
    val status: BillStatus = BillStatus.DRAFT,
    val lineItems: List<BillLineItem> = emptyList(),
    val subTotal: Double = 0.0,
    val tax: Double = 0.0,
    val totalAmount: Double = 0.0,
    val paidAmount: Double = 0.0,
    val amountDue: Double = 0.0,
    val linkedPOId: String = "",
    val linkedPONumber: String = "",
    val paymentHistory: List<BillPaymentRecord> = emptyList(),
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

data class BillLineItem(
    val itemId: String = "",
    val description: String = "",
    val quantity: Int = 0,
    val unit: String = "Unit",
    val rate: Double = 0.0,
    val amount: Double = 0.0
)

data class BillPaymentRecord(
    val paymentId: String = "",
    val paymentDate: Long = 0L,
    val amount: Double = 0.0,
    val paymentMode: PaymentMode = PaymentMode.CASH,
    val referenceNumber: String = ""
)

enum class BillStatus {
    DRAFT,
    OPEN,
    PARTIAL,
    PAID,
    OVERDUE,
    VOID
}

data class BillSummary(
    val totalBills: Int = 0,
    val openBills: Int = 0,
    val overdueBills: Int = 0,
    val partialBills: Int = 0,
    val paidBills: Int = 0,
    val totalPayables: Double = 0.0,
    val overdueAmount: Double = 0.0,
    val upcomingDueAmount: Double = 0.0, // Due in next 7 days
    val thisPeriodPayments: Double = 0.0
)

// ==================== PAYMENT MADE MODELS ====================

data class PaymentMadeModel(
    val id: String = "",
    val paymentNumber: String = "",
    val vendorId: String = "",
    val vendorName: String = "",
    val paymentDate: Long = System.currentTimeMillis(),
    val paymentMode: PaymentMode = PaymentMode.CASH,
    val referenceNumber: String = "",
    val amount: Double = 0.0,
    val linkedBills: List<BillAllocation> = emptyList(),
    val notes: String = "",
    val status: PaymentMadeStatus = PaymentMadeStatus.PENDING,
    val createdAt: Long = System.currentTimeMillis(),
    val createdBy: String = ""
)

data class BillAllocation(
    val billId: String = "",
    val billNumber: String = "",
    val billAmount: Double = 0.0,
    val allocatedAmount: Double = 0.0
)

enum class PaymentMode {
    CASH,
    BANK_TRANSFER,
    CHEQUE,
    UPI,
    CREDIT_CARD
}

enum class PaymentMadeStatus {
    PENDING,
    COMPLETED,
    CANCELLED
}

data class PaymentSummary(
    val totalPayments: Int = 0,
    val pendingPayments: Int = 0,
    val completedPayments: Int = 0,
    val totalPaidAmount: Double = 0.0,
    val thisPeriodAmount: Double = 0.0 // This month
)

// ==================== VENDOR CREDIT MODELS ====================

data class VendorCreditModel(
    val id: String = "",
    val creditNumber: String = "",
    val vendorId: String = "",
    val vendorName: String = "",
    val creditDate: Long = System.currentTimeMillis(),
    val reason: CreditReason = CreditReason.RETURN,
    val lineItems: List<CreditLineItem> = emptyList(),
    val totalAmount: Double = 0.0,
    val appliedAmount: Double = 0.0,
    val balanceAmount: Double = 0.0,
    val status: CreditStatus = CreditStatus.OPEN,
    val linkedReceiveId: String = "",
    val linkedReceiveNumber: String = "",
    val applicationHistory: List<CreditApplication> = emptyList(),
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

data class CreditLineItem(
    val itemId: String = "",
    val description: String = "",
    val quantity: Int = 0,
    val unit: String = "Unit",
    val rate: Double = 0.0,
    val amount: Double = 0.0
)

data class CreditApplication(
    val billId: String = "",
    val billNumber: String = "",
    val appliedAmount: Double = 0.0,
    val appliedDate: Long = 0L,
    val appliedBy: String = ""
)

enum class CreditReason {
    RETURN,
    DAMAGED,
    OVERCHARGE,
    DISCOUNT,
    OTHER
}

enum class CreditStatus {
    OPEN,
    PARTIAL,
    APPLIED,
    VOID
}

data class CreditSummary(
    val totalCredits: Int = 0,
    val openCredits: Int = 0,
    val partialCredits: Int = 0,
    val appliedCredits: Int = 0,
    val totalCreditAmount: Double = 0.0,
    val availableBalance: Double = 0.0
)

// ==================== PAYABLES DASHBOARD ====================

data class PayablesDashboardData(
    val billSummary: BillSummary = BillSummary(),
    val paymentSummary: PaymentSummary = PaymentSummary(),
    val creditSummary: CreditSummary = CreditSummary(),
    val recentBills: List<BillModel> = emptyList(),
    val overdueBills: List<BillModel> = emptyList(),
    val recentPayments: List<PaymentMadeModel> = emptyList(),
    val upcomingDueBills: List<BillModel> = emptyList()
)
