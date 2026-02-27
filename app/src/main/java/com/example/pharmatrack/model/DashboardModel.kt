package com.example.pharmatrack.model

enum class DashboardTimeRange(val displayName: String) {
    TODAY("Today"),
    YESTERDAY("Yesterday"),
    LAST_WEEK("Last Week"),
    LAST_MONTH("Last Month")
}



enum class DashboardQuickActionType {
    CREATE_INVOICE,
    RECORD_PURCHASE,
    REORDER_STOCK,
    VIEW_REPORT
}

data class DashboardMetric(
    val label: String,
    val value: String,
    val changeDescription: String,
    val trendPositive: Boolean
)

data class TrendPoint(
    val label: String,
    val value: Float
)

data class DashboardAlert(
    val id: String,
    val title: String,
    val details: String,
    val severity: AlertSeverity,
    val timeLabel: String
)

data class DashboardQuickAction(
    val id: String,
    val title: String,
    val subtitle: String,
    val type: DashboardQuickActionType
)

data class DashboardSnapshot(
    val metrics: List<DashboardMetric>,
    val trend: List<TrendPoint>,
    val alerts: List<DashboardAlert>,
    val quickActions: List<DashboardQuickAction>
) {
    companion object {
        val EMPTY = DashboardSnapshot(emptyList(), emptyList(), emptyList(), emptyList())
    }
}
