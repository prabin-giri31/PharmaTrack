package com.example.pharmatrack.repository

import com.example.pharmatrack.model.AlertSeverity
import com.example.pharmatrack.model.DashboardMetric
import com.example.pharmatrack.model.DashboardQuickAction
import com.example.pharmatrack.model.DashboardQuickActionType
import com.example.pharmatrack.model.DashboardSnapshot
import com.example.pharmatrack.model.DashboardTimeRange
import com.example.pharmatrack.model.DashboardAlert
import com.example.pharmatrack.model.TrendPoint
import com.google.firebase.database.*
import kotlinx.coroutines.suspendCancellableCoroutine
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

class DashboardRepoImpl : DashboardRepo {
    private val database: FirebaseDatabase = FirebaseDatabase.getInstance()
    private val salesRef: DatabaseReference = database.getReference("sales")
    private val inventoryRef: DatabaseReference = database.getReference("inventory")
    private val ordersRef: DatabaseReference = database.getReference("sales_orders")
    private val alertsRef: DatabaseReference = database.getReference("alerts")

    override suspend fun fetchSnapshot(timeRange: DashboardTimeRange): DashboardSnapshot {
        val (startTime, endTime) = getTimeRangeMillis(timeRange)
        
        // Fetch all data from Firebase
        val salesData = fetchSalesData(startTime, endTime)
        val inventoryData = fetchInventoryData()
        val pendingOrdersCount = fetchPendingOrdersCount()
        val firebaseAlerts = fetchAlerts()
        
        // Calculate metrics
        val totalRevenue = salesData.sumOf { it.amount }
        val totalOutstanding = salesData.filter { !it.isPaid }.sumOf { it.amount }
        val openInvoices = salesData.count { !it.isPaid }
        val lowStockCount = inventoryData.count { it.quantity <= it.reorderLevel }
        val expiringCount = inventoryData.count { isExpiringSoon(it.expiryDate) }
        
        val metrics = listOf(
            DashboardMetric(
                label = "Revenue",
                value = formatCurrency(totalRevenue.toLong()),
                changeDescription = "Total for ${timeRange.displayName.lowercase()}",
                trendPositive = totalRevenue > 0
            ),
            DashboardMetric(
                label = "Outstanding",
                value = formatCurrency(totalOutstanding.toLong()),
                changeDescription = "$openInvoices unpaid invoices",
                trendPositive = totalOutstanding == 0.0
            ),
            DashboardMetric(
                label = "Low Stock",
                value = "$lowStockCount items",
                changeDescription = "Below reorder level",
                trendPositive = lowStockCount == 0
            ),
            DashboardMetric(
                label = "Expiring",
                value = "$expiringCount items",
                changeDescription = "Within 30 days",
                trendPositive = expiringCount == 0
            )
        )
        
        // Build trend data
        val trend = buildTrendData(salesData, timeRange)
        
        // Build alerts from Firebase or inventory issues
        val alerts = if (firebaseAlerts.isNotEmpty()) {
            firebaseAlerts
        } else {
            buildDynamicAlerts(inventoryData, pendingOrdersCount)
        }
        
        val quickActions = listOf(
            DashboardQuickAction(
                id = "create_invoice",
                title = "Create Invoice",
                subtitle = "Generate PDF-ready invoice",
                type = DashboardQuickActionType.CREATE_INVOICE
            ),
            DashboardQuickAction(
                id = "record_purchase",
                title = "Record Purchase",
                subtitle = "Log fresh inventory",
                type = DashboardQuickActionType.RECORD_PURCHASE
            ),
            DashboardQuickAction(
                id = "reorder_stock",
                title = "Reorder Stock",
                subtitle = "Push purchase order",
                type = DashboardQuickActionType.REORDER_STOCK
            ),
            DashboardQuickAction(
                id = "view_reports",
                title = "View Reports",
                subtitle = "Export sales data",
                type = DashboardQuickActionType.VIEW_REPORT
            )
        )

        return DashboardSnapshot(metrics, trend, alerts, quickActions)
    }
    
    private fun getTimeRangeMillis(timeRange: DashboardTimeRange): Pair<Long, Long> {
        val calendar = Calendar.getInstance()
        val endTime = calendar.timeInMillis
        
        when (timeRange) {
            DashboardTimeRange.TODAY -> {
                calendar.set(Calendar.HOUR_OF_DAY, 0)
                calendar.set(Calendar.MINUTE, 0)
                calendar.set(Calendar.SECOND, 0)
                calendar.set(Calendar.MILLISECOND, 0)
            }
            DashboardTimeRange.YESTERDAY -> {
                calendar.add(Calendar.DAY_OF_YEAR, -1)
                calendar.set(Calendar.HOUR_OF_DAY, 0)
                calendar.set(Calendar.MINUTE, 0)
                calendar.set(Calendar.SECOND, 0)
                calendar.set(Calendar.MILLISECOND, 0)
            }
            DashboardTimeRange.LAST_WEEK -> {
                calendar.add(Calendar.DAY_OF_YEAR, -7)
            }
            DashboardTimeRange.LAST_MONTH -> {
                calendar.add(Calendar.MONTH, -1)
            }
        }
        
        return Pair(calendar.timeInMillis, endTime)
    }
    
    private suspend fun fetchSalesData(startTime: Long, endTime: Long): List<SaleRecord> = 
        suspendCancellableCoroutine { continuation ->
            salesRef.orderByChild("createdAt")
                .startAt(startTime.toDouble())
                .endAt(endTime.toDouble())
                .addListenerForSingleValueEvent(object : ValueEventListener {
                    override fun onDataChange(snapshot: DataSnapshot) {
                        val sales = mutableListOf<SaleRecord>()
                        for (data in snapshot.children) {
                            val amount = data.child("totalAmount").getValue(Double::class.java) ?: 0.0
                            val createdAt = data.child("createdAt").getValue(Long::class.java) ?: 0L
                            val isPaid = data.child("isPaid").getValue(Boolean::class.java) ?: false
                            sales.add(SaleRecord(amount, createdAt, isPaid))
                        }
                        continuation.resume(sales)
                    }

                    override fun onCancelled(error: DatabaseError) {
                        continuation.resume(emptyList())
                    }
                })
        }
    
    private suspend fun fetchInventoryData(): List<InventoryItem> = 
        suspendCancellableCoroutine { continuation ->
            inventoryRef.addListenerForSingleValueEvent(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val items = mutableListOf<InventoryItem>()
                    for (data in snapshot.children) {
                        val name = data.child("name").getValue(String::class.java) ?: ""
                        val quantity = data.child("quantity").getValue(Int::class.java) ?: 0
                        val reorderLevel = data.child("reorderLevel").getValue(Int::class.java) ?: 10
                        val expiryDate = data.child("expiryDate").getValue(Long::class.java) ?: 0L
                        items.add(InventoryItem(name, quantity, reorderLevel, expiryDate))
                    }
                    continuation.resume(items)
                }

                override fun onCancelled(error: DatabaseError) {
                    continuation.resume(emptyList())
                }
            })
        }
    
    private suspend fun fetchPendingOrdersCount(): Int = 
        suspendCancellableCoroutine { continuation ->
            ordersRef.orderByChild("status").equalTo("pending")
                .addListenerForSingleValueEvent(object : ValueEventListener {
                    override fun onDataChange(snapshot: DataSnapshot) {
                        continuation.resume(snapshot.childrenCount.toInt())
                    }

                    override fun onCancelled(error: DatabaseError) {
                        continuation.resume(0)
                    }
                })
        }
    
    private suspend fun fetchAlerts(): List<DashboardAlert> = 
        suspendCancellableCoroutine { continuation ->
            alertsRef.orderByChild("createdAt").limitToLast(10)
                .addListenerForSingleValueEvent(object : ValueEventListener {
                    override fun onDataChange(snapshot: DataSnapshot) {
                        val alerts = mutableListOf<DashboardAlert>()
                        for (data in snapshot.children) {
                            val id = data.key ?: continue
                            val title = data.child("title").getValue(String::class.java) ?: ""
                            val details = data.child("details").getValue(String::class.java) ?: ""
                            val severityStr = data.child("severity").getValue(String::class.java) ?: "INFO"
                            val createdAt = data.child("createdAt").getValue(Long::class.java) ?: 0L
                            
                            val severity = when (severityStr.uppercase()) {
                                "CRITICAL" -> AlertSeverity.CRITICAL
                                "WARNING" -> AlertSeverity.WARNING
                                else -> AlertSeverity.INFO
                            }
                            
                            alerts.add(DashboardAlert(
                                id = id,
                                title = title,
                                details = details,
                                severity = severity,
                                timeLabel = getRelativeTimeLabel(createdAt)
                            ))
                        }
                        continuation.resume(alerts.reversed())
                    }

                    override fun onCancelled(error: DatabaseError) {
                        continuation.resume(emptyList())
                    }
                })
        }
    
    private fun buildTrendData(sales: List<SaleRecord>, timeRange: DashboardTimeRange): List<TrendPoint> {
        if (sales.isEmpty()) {
            return when (timeRange) {
                DashboardTimeRange.TODAY -> listOf("6am", "9am", "12pm", "3pm", "6pm", "9pm")
                DashboardTimeRange.YESTERDAY -> listOf("6am", "9am", "12pm", "3pm", "6pm", "9pm")
                DashboardTimeRange.LAST_WEEK -> listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
                DashboardTimeRange.LAST_MONTH -> listOf("Wk1", "Wk2", "Wk3", "Wk4")
            }.map { TrendPoint(it, 0f) }
        }
        
        return when (timeRange) {
            DashboardTimeRange.TODAY, DashboardTimeRange.YESTERDAY -> {
                val hourlyData = mutableMapOf<Int, Double>()
                val hours = listOf(6, 9, 12, 15, 18, 21)
                hours.forEach { hourlyData[it] = 0.0 }
                
                val calendar = Calendar.getInstance()
                sales.forEach { sale ->
                    calendar.timeInMillis = sale.createdAt
                    val hour = calendar.get(Calendar.HOUR_OF_DAY)
                    val bucket = hours.lastOrNull { it <= hour } ?: 6
                    hourlyData[bucket] = (hourlyData[bucket] ?: 0.0) + sale.amount
                }
                
                listOf("6am", "9am", "12pm", "3pm", "6pm", "9pm").mapIndexed { index, label ->
                    TrendPoint(label, hourlyData[hours[index]]?.toFloat() ?: 0f)
                }
            }
            DashboardTimeRange.LAST_WEEK -> {
                val dailyData = mutableMapOf<Int, Double>()
                (0..6).forEach { dailyData[it] = 0.0 }
                
                val calendar = Calendar.getInstance()
                sales.forEach { sale ->
                    calendar.timeInMillis = sale.createdAt
                    val dayOfWeek = (calendar.get(Calendar.DAY_OF_WEEK) + 5) % 7  // Monday = 0
                    dailyData[dayOfWeek] = (dailyData[dayOfWeek] ?: 0.0) + sale.amount
                }
                
                listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun").mapIndexed { index, label ->
                    TrendPoint(label, dailyData[index]?.toFloat() ?: 0f)
                }
            }
            DashboardTimeRange.LAST_MONTH -> {
                val weeklyData = mutableMapOf<Int, Double>()
                (0..3).forEach { weeklyData[it] = 0.0 }
                
                val calendar = Calendar.getInstance()
                val now = System.currentTimeMillis()
                sales.forEach { sale ->
                    val daysAgo = ((now - sale.createdAt) / (24 * 60 * 60 * 1000)).toInt()
                    val week = (daysAgo / 7).coerceIn(0, 3)
                    weeklyData[3 - week] = (weeklyData[3 - week] ?: 0.0) + sale.amount
                }
                
                listOf("Wk1", "Wk2", "Wk3", "Wk4").mapIndexed { index, label ->
                    TrendPoint(label, weeklyData[index]?.toFloat() ?: 0f)
                }
            }
        }
    }
    
    private fun buildDynamicAlerts(inventory: List<InventoryItem>, pendingOrders: Int): List<DashboardAlert> {
        val alerts = mutableListOf<DashboardAlert>()
        
        // Low stock alerts
        val lowStockItems = inventory.filter { it.quantity <= it.reorderLevel }.take(2)
        lowStockItems.forEachIndexed { index, item ->
            alerts.add(DashboardAlert(
                id = "low-stock-$index",
                title = "${item.name} stock running low",
                details = "Only ${item.quantity} units remain",
                severity = if (item.quantity <= 5) AlertSeverity.CRITICAL else AlertSeverity.WARNING,
                timeLabel = "Now"
            ))
        }
        
        // Expiring items alert
        val expiringItems = inventory.filter { isExpiringSoon(it.expiryDate) }
        if (expiringItems.isNotEmpty()) {
            alerts.add(DashboardAlert(
                id = "expiring-soon",
                title = "${expiringItems.size} items expiring soon",
                details = "Check inventory for items expiring within 30 days",
                severity = AlertSeverity.WARNING,
                timeLabel = "Review"
            ))
        }
        
        // Pending orders alert
        if (pendingOrders > 0) {
            alerts.add(DashboardAlert(
                id = "pending-orders",
                title = "$pendingOrders pending orders",
                details = "Orders awaiting fulfillment",
                severity = AlertSeverity.INFO,
                timeLabel = "Action"
            ))
        }
        
        return alerts.take(3)
    }
    
    private fun isExpiringSoon(expiryDate: Long): Boolean {
        if (expiryDate == 0L) return false
        val thirtyDaysMs = 30L * 24 * 60 * 60 * 1000
        return expiryDate - System.currentTimeMillis() <= thirtyDaysMs
    }
    
    private fun getRelativeTimeLabel(timestamp: Long): String {
        val now = System.currentTimeMillis()
        val diff = now - timestamp
        
        return when {
            diff < 60 * 1000 -> "Just now"
            diff < 60 * 60 * 1000 -> "${diff / (60 * 1000)}m ago"
            diff < 24 * 60 * 60 * 1000 -> "${diff / (60 * 60 * 1000)}h ago"
            else -> "${diff / (24 * 60 * 60 * 1000)}d ago"
        }
    }

    private fun formatCurrency(value: Long): String = "NPR %,d".format(value)

    private data class SaleRecord(
        val amount: Double,
        val createdAt: Long,
        val isPaid: Boolean
    )
    
    private data class InventoryItem(
        val name: String,
        val quantity: Int,
        val reorderLevel: Int,
        val expiryDate: Long
    )
}
