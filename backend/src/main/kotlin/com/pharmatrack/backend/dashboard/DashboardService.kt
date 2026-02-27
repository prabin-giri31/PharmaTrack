package com.pharmatrack.backend.dashboard

import com.pharmatrack.shared.dto.*
import org.jetbrains.exposed.sql.transactions.transaction
import org.slf4j.LoggerFactory
import kotlin.random.Random

class DashboardService {
    private val logger = LoggerFactory.getLogger(DashboardService::class.java)

    fun getKpis(filter: DashboardFilter, userId: Long): DashboardKpiResponse {
        // In real implementation, this would query the database based on filter
        // For Phase 1, returning sample data that demonstrates the structure
        
        return transaction {
            val salesAmount = Random.nextDouble(50000.0, 200000.0)
            val revenueAmount = salesAmount * 0.85
            val receivable = Random.nextDouble(10000.0, 50000.0)
            val payable = Random.nextDouble(5000.0, 30000.0)

            DashboardKpiResponse(
                grossSales = MoneyAmount(
                    amount = salesAmount,
                    formatted = "NPR ${String.format("%,.2f", salesAmount)}",
                    changePercent = Random.nextDouble(-10.0, 20.0),
                    changeDirection = if (Random.nextBoolean()) ChangeDirection.UP else ChangeDirection.DOWN
                ),
                netRevenue = MoneyAmount(
                    amount = revenueAmount,
                    formatted = "NPR ${String.format("%,.2f", revenueAmount)}",
                    changePercent = Random.nextDouble(-5.0, 15.0),
                    changeDirection = ChangeDirection.UP
                ),
                pendingInvoices = InvoiceSummary(
                    count = Random.nextInt(5, 25),
                    totalAmount = MoneyAmount(
                        amount = receivable * 0.8,
                        formatted = "NPR ${String.format("%,.2f", receivable * 0.8)}"
                    ),
                    overdueCount = Random.nextInt(0, 10),
                    overdueAmount = MoneyAmount(
                        amount = receivable * 0.2,
                        formatted = "NPR ${String.format("%,.2f", receivable * 0.2)}"
                    )
                ),
                receivables = MoneyAmount(
                    amount = receivable,
                    formatted = "NPR ${String.format("%,.2f", receivable)}"
                ),
                payables = MoneyAmount(
                    amount = payable,
                    formatted = "NPR ${String.format("%,.2f", payable)}"
                ),
                stockAlerts = StockAlertSummary(
                    lowStockCount = Random.nextInt(3, 15),
                    outOfStockCount = Random.nextInt(0, 5),
                    expiringCount = Random.nextInt(5, 20),
                    expiredCount = Random.nextInt(0, 3)
                ),
                recentActivity = generateRecentActivity(),
                salesTrend = generateSalesTrend(filter.period),
                topSellingItems = generateTopSellingItems()
            )
        }
    }

    fun getQuickActions(userRole: String): List<QuickAction> {
        val baseActions = listOf(
            QuickAction("new-invoice", "New Invoice", "receipt", "/invoices/new"),
            QuickAction("receive-stock", "Receive Stock", "package", "/purchase-orders/receive"),
            QuickAction("new-sale", "New Sale", "shopping-cart", "/sales/new"),
            QuickAction("view-reports", "Reports", "bar-chart", "/reports")
        )

        val adminActions = listOf(
            QuickAction("manage-users", "Users", "users", "/admin/users"),
            QuickAction("settings", "Settings", "settings", "/admin/settings")
        )

        return when (userRole) {
            "SUPER_ADMIN", "ADMIN" -> baseActions + adminActions
            "MANAGER" -> baseActions + QuickAction("approve-orders", "Approvals", "check-circle", "/approvals")
            else -> baseActions
        }
    }

    fun getDashboardConfig(userRole: String): DashboardConfig {
        return DashboardConfig(
            quickActions = getQuickActions(userRole),
            refreshIntervalSeconds = 300,
            showWelcomeMessage = true
        )
    }

    private fun generateRecentActivity(): List<ActivityItem> {
        val types = listOf(
            ActivityType.SALE to "Sale completed",
            ActivityType.PURCHASE to "Purchase received",
            ActivityType.PAYMENT_RECEIVED to "Payment received",
            ActivityType.STOCK_ADJUSTMENT to "Stock adjusted",
            ActivityType.INVOICE_CREATED to "Invoice created"
        )

        return (1..5).map { i ->
            val (type, desc) = types.random()
            ActivityItem(
                id = "act_$i",
                type = type,
                title = desc,
                description = "Transaction #${1000 + i} - ${desc.lowercase()}",
                timestamp = System.currentTimeMillis() - (i * 3600000L),
                userId = "user_1",
                entityId = "entity_$i",
                entityType = type.name
            )
        }
    }

    private fun generateSalesTrend(period: DashboardPeriod): List<TrendPoint> {
        val points = when (period) {
            DashboardPeriod.TODAY -> 24
            DashboardPeriod.YESTERDAY -> 24
            DashboardPeriod.LAST_7_DAYS -> 7
            DashboardPeriod.LAST_30_DAYS -> 30
            DashboardPeriod.THIS_MONTH -> 30
            DashboardPeriod.LAST_MONTH -> 30
            DashboardPeriod.CUSTOM -> 7
        }

        return (1..points).map { i ->
            TrendPoint(
                label = if (points <= 7) "Day $i" else if (points == 24) "${i}:00" else "$i",
                value = Random.nextDouble(1000.0, 10000.0),
                date = "2026-02-${String.format("%02d", (26 - points + i).coerceIn(1, 28))}"
            )
        }
    }

    private fun generateTopSellingItems(): List<TopSellingItem> {
        val medicines = listOf(
            "Paracetamol 500mg" to "Pain Relief",
            "Amoxicillin 250mg" to "Antibiotics",
            "Omeprazole 20mg" to "Gastric",
            "Metformin 500mg" to "Diabetes",
            "Atorvastatin 10mg" to "Cardiovascular"
        )

        return medicines.mapIndexed { index, (name, category) ->
            val qty = Random.nextInt(50, 500)
            val price = Random.nextDouble(50.0, 500.0)
            TopSellingItem(
                id = "item_${index + 1}",
                name = name,
                category = category,
                quantitySold = qty,
                revenue = MoneyAmount(
                    amount = qty * price,
                    formatted = "NPR ${String.format("%,.2f", qty * price)}"
                )
            )
        }.sortedByDescending { it.quantitySold }
    }
}
