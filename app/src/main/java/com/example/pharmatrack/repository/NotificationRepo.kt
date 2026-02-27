package com.example.pharmatrack.repository

import com.example.pharmatrack.model.NotificationModel
import com.example.pharmatrack.model.DashboardStatsModel
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*

interface NotificationRepo {
    fun getNotifications(callback: (List<NotificationModel>?, String?) -> Unit)
    fun markAsRead(notificationId: String, callback: (Boolean, String?) -> Unit)
    fun markAllAsRead(callback: (Boolean, String?) -> Unit)
    fun deleteNotification(notificationId: String, callback: (Boolean, String?) -> Unit)
    fun getUnreadCount(callback: (Int) -> Unit)
}

class NotificationRepoImpl : NotificationRepo {
    private val database: FirebaseDatabase = FirebaseDatabase.getInstance()
    private val notificationsRef: DatabaseReference = database.getReference("notifications")
    private val currentUserId: String? get() = FirebaseAuth.getInstance().currentUser?.uid

    override fun getNotifications(callback: (List<NotificationModel>?, String?) -> Unit) {
        val userId = currentUserId
        if (userId == null) {
            callback(emptyList(), null)
            return
        }
        
        notificationsRef.orderByChild("userId").equalTo(userId)
            .addValueEventListener(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val notifications = mutableListOf<NotificationModel>()
                    for (data in snapshot.children) {
                        val notification = data.getValue(NotificationModel::class.java)
                        if (notification != null) {
                            notifications.add(notification)
                        }
                    }
                    // Sort by createdAt descending (newest first)
                    notifications.sortByDescending { it.createdAt }
                    callback(notifications, null)
                }

                override fun onCancelled(error: DatabaseError) {
                    callback(null, error.message)
                }
            })
    }

    override fun markAsRead(notificationId: String, callback: (Boolean, String?) -> Unit) {
        notificationsRef.child(notificationId).child("isRead").setValue(true)
            .addOnCompleteListener {
                if (it.isSuccessful) {
                    callback(true, null)
                } else {
                    callback(false, it.exception?.message)
                }
            }
    }

    override fun markAllAsRead(callback: (Boolean, String?) -> Unit) {
        val userId = currentUserId
        if (userId == null) {
            callback(false, "Not logged in")
            return
        }
        
        notificationsRef.orderByChild("userId").equalTo(userId)
            .addListenerForSingleValueEvent(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val updates = mutableMapOf<String, Any>()
                    for (data in snapshot.children) {
                        updates["${data.key}/isRead"] = true
                    }
                    if (updates.isNotEmpty()) {
                        notificationsRef.updateChildren(updates).addOnCompleteListener {
                            callback(it.isSuccessful, it.exception?.message)
                        }
                    } else {
                        callback(true, null)
                    }
                }

                override fun onCancelled(error: DatabaseError) {
                    callback(false, error.message)
                }
            })
    }

    override fun deleteNotification(notificationId: String, callback: (Boolean, String?) -> Unit) {
        notificationsRef.child(notificationId).removeValue().addOnCompleteListener {
            if (it.isSuccessful) {
                callback(true, null)
            } else {
                callback(false, it.exception?.message)
            }
        }
    }

    override fun getUnreadCount(callback: (Int) -> Unit) {
        val userId = currentUserId
        if (userId == null) {
            callback(0)
            return
        }
        
        notificationsRef.orderByChild("userId").equalTo(userId)
            .addValueEventListener(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    var count = 0
                    for (data in snapshot.children) {
                        val notification = data.getValue(NotificationModel::class.java)
                        if (notification != null && !notification.isRead) {
                            count++
                        }
                    }
                    callback(count)
                }

                override fun onCancelled(error: DatabaseError) {
                    callback(0)
                }
            })
    }
}

interface DashboardStatsRepo {
    fun getDashboardStats(callback: (DashboardStatsModel?, String?) -> Unit)
    fun getSalesTrend(days: Int, callback: (List<Double>?, String?) -> Unit)
}

class DashboardStatsRepoImpl : DashboardStatsRepo {
    private val database: FirebaseDatabase = FirebaseDatabase.getInstance()
    private val statsRef: DatabaseReference = database.getReference("dashboard_stats")
    private val salesRef: DatabaseReference = database.getReference("sales")
    private val inventoryRef: DatabaseReference = database.getReference("inventory")
    private val ordersRef: DatabaseReference = database.getReference("sales_orders")

    override fun getDashboardStats(callback: (DashboardStatsModel?, String?) -> Unit) {
        // Aggregate data from multiple sources
        var totalSales = 0.0
        var totalPurchases = 0.0
        var lowStockCount = 0
        var expiringCount = 0
        var pendingOrdersCount = 0
        var callsCompleted = 0
        val totalCalls = 3

        fun checkComplete() {
            callsCompleted++
            if (callsCompleted >= totalCalls) {
                callback(
                    DashboardStatsModel(
                        totalSales = totalSales,
                        totalPurchases = totalPurchases,
                        totalEarnings = totalSales,
                        totalSpending = totalPurchases,
                        lowStockCount = lowStockCount,
                        expiringCount = expiringCount,
                        pendingOrdersCount = pendingOrdersCount,
                        lastUpdated = System.currentTimeMillis()
                    ),
                    null
                )
            }
        }

        // Get sales data
        salesRef.addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                for (data in snapshot.children) {
                    val total = data.child("totalAmount").getValue(Double::class.java) ?: 0.0
                    totalSales += total
                }
                checkComplete()
            }

            override fun onCancelled(error: DatabaseError) {
                checkComplete()
            }
        })

        // Get inventory stats
        inventoryRef.addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val currentTime = System.currentTimeMillis()
                val thirtyDaysMs = 30L * 24 * 60 * 60 * 1000

                for (data in snapshot.children) {
                    val quantity = data.child("quantity").getValue(Int::class.java) ?: 0
                    val reorderLevel = data.child("reorderLevel").getValue(Int::class.java) ?: 10
                    val expiryDate = data.child("expiryDate").getValue(Long::class.java) ?: 0L

                    if (quantity <= reorderLevel) {
                        lowStockCount++
                    }
                    if (expiryDate > 0 && expiryDate - currentTime <= thirtyDaysMs) {
                        expiringCount++
                    }
                }
                checkComplete()
            }

            override fun onCancelled(error: DatabaseError) {
                checkComplete()
            }
        })

        // Get pending orders
        ordersRef.orderByChild("status").equalTo("pending")
            .addListenerForSingleValueEvent(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    pendingOrdersCount = snapshot.childrenCount.toInt()
                    checkComplete()
                }

                override fun onCancelled(error: DatabaseError) {
                    checkComplete()
                }
            })
    }

    override fun getSalesTrend(days: Int, callback: (List<Double>?, String?) -> Unit) {
        val currentTime = System.currentTimeMillis()
        val daysMs = days.toLong() * 24 * 60 * 60 * 1000
        val startTime = currentTime - daysMs

        salesRef.orderByChild("createdAt").startAt(startTime.toDouble())
            .addListenerForSingleValueEvent(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    // Group sales by day
                    val dailySales = mutableMapOf<Int, Double>()
                    
                    for (data in snapshot.children) {
                        val createdAt = data.child("createdAt").getValue(Long::class.java) ?: continue
                        val amount = data.child("totalAmount").getValue(Double::class.java) ?: 0.0
                        
                        val dayIndex = ((currentTime - createdAt) / (24 * 60 * 60 * 1000)).toInt()
                        val adjustedIndex = days - 1 - dayIndex
                        if (adjustedIndex in 0 until days) {
                            dailySales[adjustedIndex] = (dailySales[adjustedIndex] ?: 0.0) + amount
                        }
                    }
                    
                    // Create list for all days
                    val trend = (0 until days).map { dailySales[it] ?: 0.0 }
                    callback(trend, null)
                }

                override fun onCancelled(error: DatabaseError) {
                    callback(null, error.message)
                }
            })
    }
}
