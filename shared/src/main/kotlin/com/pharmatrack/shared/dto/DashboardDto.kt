package com.pharmatrack.shared.dto

import kotlinx.serialization.Serializable

// ==================== Dashboard DTOs ====================

@Serializable
data class DashboardKpiResponse(
    val grossSales: MoneyAmount,
    val netRevenue: MoneyAmount,
    val pendingInvoices: InvoiceSummary,
    val receivables: MoneyAmount,
    val payables: MoneyAmount,
    val stockAlerts: StockAlertSummary,
    val recentActivity: List<ActivityItem>,
    val salesTrend: List<TrendPoint>,
    val topSellingItems: List<TopSellingItem>
)

@Serializable
data class MoneyAmount(
    val amount: Double,
    val currency: String = "NPR",
    val formatted: String,
    val changePercent: Double? = null,
    val changeDirection: ChangeDirection? = null
)

@Serializable
enum class ChangeDirection {
    UP, DOWN, NEUTRAL
}

@Serializable
data class InvoiceSummary(
    val count: Int,
    val totalAmount: MoneyAmount,
    val overdueCount: Int,
    val overdueAmount: MoneyAmount
)

@Serializable
data class StockAlertSummary(
    val lowStockCount: Int,
    val outOfStockCount: Int,
    val expiringCount: Int,
    val expiredCount: Int
)

@Serializable
data class ActivityItem(
    val id: String,
    val type: ActivityType,
    val title: String,
    val description: String,
    val timestamp: Long,
    val userId: String?,
    val entityId: String?,
    val entityType: String?
)

@Serializable
enum class ActivityType {
    SALE, PURCHASE, PAYMENT_RECEIVED, PAYMENT_MADE,
    STOCK_ADJUSTMENT, USER_LOGIN, INVOICE_CREATED,
    ORDER_CREATED, CUSTOMER_ADDED, SUPPLIER_ADDED
}

@Serializable
data class TrendPoint(
    val label: String,
    val value: Double,
    val date: String
)

@Serializable
data class TopSellingItem(
    val id: String,
    val name: String,
    val category: String,
    val quantitySold: Int,
    val revenue: MoneyAmount
)

// ==================== Quick Action DTOs ====================

@Serializable
data class QuickAction(
    val id: String,
    val label: String,
    val icon: String,
    val route: String,
    val enabled: Boolean = true,
    val badge: String? = null
)

@Serializable
data class DashboardConfig(
    val quickActions: List<QuickAction>,
    val refreshIntervalSeconds: Int = 300,
    val showWelcomeMessage: Boolean = true
)

// ==================== Filters ====================

@Serializable
data class DashboardFilter(
    val period: DashboardPeriod = DashboardPeriod.TODAY,
    val startDate: String? = null,
    val endDate: String? = null,
    val branchId: String? = null
)

@Serializable
enum class DashboardPeriod {
    TODAY, YESTERDAY, LAST_7_DAYS, LAST_30_DAYS, THIS_MONTH, LAST_MONTH, CUSTOM
}
