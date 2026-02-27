package com.example.pharmatrack.model

data class NotificationModel(
    val id: String = "",
    val title: String = "",
    val message: String = "",
    val type: String = "info", // info, warning, error, success
    val isRead: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val userId: String = ""
) {
    constructor() : this("", "", "", "info", false, 0L, "")
}

data class DashboardStatsModel(
    val totalSales: Double = 0.0,
    val totalPurchases: Double = 0.0,
    val totalEarnings: Double = 0.0,
    val totalSpending: Double = 0.0,
    val lowStockCount: Int = 0,
    val expiringCount: Int = 0,
    val pendingOrdersCount: Int = 0,
    val salesTrend: List<Double> = emptyList(),
    val lastUpdated: Long = System.currentTimeMillis()
) {
    constructor() : this(0.0, 0.0, 0.0, 0.0, 0, 0, 0, emptyList(), 0L)
}
