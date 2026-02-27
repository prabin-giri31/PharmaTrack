package com.example.pharmatrack.repository

import com.example.pharmatrack.model.*
import com.google.firebase.database.*
import java.util.*

/**
 * SuperAdmin Repository Implementations with Firebase Realtime Database
 */

class SuperAdminDashboardRepoImpl : SuperAdminDashboardRepo {
    private val database = FirebaseDatabase.getInstance()
    private val alertsRef = database.getReference("system_alerts")
    private val activitiesRef = database.getReference("activity_logs")
    private val usersRef = database.getReference("admin_users")
    private val statsRef = database.getReference("dashboard_stats")

    override fun getDashboardStats(callback: (DashboardStats?, String?) -> Unit) {
        usersRef.addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(usersSnapshot: DataSnapshot) {
                val users = usersSnapshot.children.mapNotNull { it.getValue(AdminUserModel::class.java) }
                activitiesRef.orderByChild("timestamp").limitToLast(5)
                    .addListenerForSingleValueEvent(object : ValueEventListener {
                        override fun onDataChange(activitiesSnapshot: DataSnapshot) {
                            val activities = activitiesSnapshot.children.mapNotNull { it.getValue(ActivityModel::class.java) }
                            alertsRef.addListenerForSingleValueEvent(object : ValueEventListener {
                                override fun onDataChange(alertsSnapshot: DataSnapshot) {
                                    val alerts = alertsSnapshot.children.mapNotNull { it.getValue(SystemAlert::class.java) }
                                    callback(DashboardStats(
                                        totalUsers = users.size,
                                        activeUsers = users.count { it.status == UserStatus.ACTIVE },
                                        totalPharmacies = 1, // Single pharmacy system
                                        totalSales = 0.0, // Calculated from sales module
                                        totalRevenue = 0.0,
                                        recentActivities = activities.sortedByDescending { it.timestamp }.take(5),
                                        systemHealth = SystemHealth(
                                            status = SystemHealthStatus.HEALTHY,
                                            cpuUsage = 0f,
                                            memoryUsage = 0f,
                                            diskUsage = 0f,
                                            databaseStatus = "Connected",
                                            lastBackup = System.currentTimeMillis(),
                                            uptime = 0L
                                        ),
                                        alertsCount = alerts.count { !it.isRead }
                                    ), null)
                                }
                                override fun onCancelled(error: DatabaseError) {
                                    callback(null, error.message)
                                }
                            })
                        }
                        override fun onCancelled(error: DatabaseError) {
                            callback(null, error.message)
                        }
                    })
            }
            override fun onCancelled(error: DatabaseError) {
                callback(null, error.message)
            }
        })
    }

    override fun getChartData(days: Int, callback: (DashboardChartData?, String?) -> Unit) {
        // Chart data would be aggregated from sales module
        val calendar = Calendar.getInstance()
        val salesTrend = mutableListOf<SalesTrendPoint>()
        val userGrowth = mutableListOf<UserGrowthPoint>()

        for (i in days - 1 downTo 0) {
            calendar.time = Date()
            calendar.add(Calendar.DAY_OF_YEAR, -i)
            salesTrend.add(SalesTrendPoint(date = calendar.timeInMillis, amount = 0.0, orderCount = 0))
            userGrowth.add(UserGrowthPoint(date = calendar.timeInMillis, totalUsers = 0, newUsers = 0))
        }
        callback(DashboardChartData(salesTrend, userGrowth), null)
    }

    override fun getSystemHealth(callback: (SystemHealth?, String?) -> Unit) {
        callback(SystemHealth(
            status = SystemHealthStatus.HEALTHY,
            cpuUsage = 0f,
            memoryUsage = 0f,
            diskUsage = 0f,
            databaseStatus = "Connected",
            lastBackup = System.currentTimeMillis(),
            uptime = 0L
        ), null)
    }

    override fun getAlerts(callback: (List<SystemAlert>?, String?) -> Unit) {
        alertsRef.orderByChild("timestamp").addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val alerts = snapshot.children.mapNotNull { it.getValue(SystemAlert::class.java) }
                callback(alerts.sortedByDescending { it.timestamp }, null)
            }
            override fun onCancelled(error: DatabaseError) {
                callback(null, error.message)
            }
        })
    }

    override fun markAlertRead(alertId: String, callback: (Boolean, String?) -> Unit) {
        alertsRef.child(alertId).updateChildren(mapOf("isRead" to true))
            .addOnCompleteListener {
                callback(it.isSuccessful, if (it.isSuccessful) "Alert marked as read" else it.exception?.message)
            }
    }

    override fun refreshDashboard(callback: (DashboardStats?, String?) -> Unit) {
        getDashboardStats(callback)
    }

    // Seed data function for development/testing
    fun seedAlertsData() {
        val seedData = listOf(
            SystemAlert(id = "ALT001", title = "System Ready", message = "PharmaTrack system initialized",
                severity = AlertSeverity.INFO, timestamp = System.currentTimeMillis(), isRead = false),
            SystemAlert(id = "ALT002", title = "Backup Scheduled", message = "Daily backup configured",
                severity = AlertSeverity.INFO, timestamp = System.currentTimeMillis(), isRead = false)
        )
        seedData.forEach { alert -> alertsRef.child(alert.id).setValue(alert) }
    }
}

class UserManagementRepoImpl : UserManagementRepo {
    private val database = FirebaseDatabase.getInstance()
    private val usersRef = database.getReference("admin_users")

    override fun getAllUsers(callback: (List<AdminUserModel>?, String?) -> Unit) {
        usersRef.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val users = snapshot.children.mapNotNull { it.getValue(AdminUserModel::class.java) }
                callback(users.sortedBy { it.name }, null)
            }
            override fun onCancelled(error: DatabaseError) {
                callback(null, error.message)
            }
        })
    }

    override fun getUserById(userId: String, callback: (AdminUserModel?, String?) -> Unit) {
        usersRef.child(userId).addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val user = snapshot.getValue(AdminUserModel::class.java)
                callback(user, if (user == null) "User not found" else null)
            }
            override fun onCancelled(error: DatabaseError) {
                callback(null, error.message)
            }
        })
    }

    override fun createUser(request: CreateUserRequest, callback: (AdminUserModel?, String?) -> Unit) {
        val id = usersRef.push().key ?: return callback(null, "Failed to generate ID")
        val newUser = AdminUserModel(
            userId = id,
            name = request.name,
            email = request.email,
            phone = request.phone,
            role = request.role,
            pharmacyId = request.pharmacyId,
            pharmacyName = if (request.pharmacyId != null) "PharmaTrack" else null,
            status = UserStatus.ACTIVE,
            createdAt = System.currentTimeMillis()
        )
        usersRef.child(id).setValue(newUser).addOnCompleteListener {
            callback(if (it.isSuccessful) newUser else null, it.exception?.message)
        }
    }

    override fun updateUser(userId: String, request: UpdateUserRequest, callback: (AdminUserModel?, String?) -> Unit) {
        getUserById(userId) { existing, error ->
            if (error != null || existing == null) {
                callback(null, error ?: "User not found")
                return@getUserById
            }
            val updated = existing.copy(
                name = request.name ?: existing.name,
                email = request.email ?: existing.email,
                phone = request.phone ?: existing.phone,
                role = request.role ?: existing.role,
                pharmacyId = request.pharmacyId ?: existing.pharmacyId,
                status = request.status ?: existing.status,
                updatedAt = System.currentTimeMillis()
            )
            usersRef.child(userId).setValue(updated).addOnCompleteListener {
                callback(if (it.isSuccessful) updated else null, it.exception?.message)
            }
        }
    }

    override fun deleteUser(userId: String, callback: (Boolean, String?) -> Unit) {
        usersRef.child(userId).removeValue().addOnCompleteListener {
            callback(it.isSuccessful, if (it.isSuccessful) "User deleted" else it.exception?.message)
        }
    }

    override fun suspendUser(userId: String, callback: (AdminUserModel?, String?) -> Unit) {
        updateUser(userId, UpdateUserRequest(status = UserStatus.SUSPENDED), callback)
    }

    override fun activateUser(userId: String, callback: (AdminUserModel?, String?) -> Unit) {
        updateUser(userId, UpdateUserRequest(status = UserStatus.ACTIVE), callback)
    }

    override fun getUsersByRole(role: UserRole, callback: (List<AdminUserModel>?, String?) -> Unit) {
        getAllUsers { users, error ->
            if (error != null) callback(null, error)
            else callback(users?.filter { it.role == role }, null)
        }
    }

    override fun getUsersByStatus(status: UserStatus, callback: (List<AdminUserModel>?, String?) -> Unit) {
        getAllUsers { users, error ->
            if (error != null) callback(null, error)
            else callback(users?.filter { it.status == status }, null)
        }
    }

    override fun searchUsers(query: String, callback: (List<AdminUserModel>?, String?) -> Unit) {
        getAllUsers { users, error ->
            if (error != null) callback(null, error)
            else callback(users?.filter {
                it.name.contains(query, ignoreCase = true) || it.email.contains(query, ignoreCase = true)
            }, null)
        }
    }

    override fun getUserSummary(callback: (UserSummary?, String?) -> Unit) {
        getAllUsers { users, error ->
            if (error != null) {
                callback(null, error)
                return@getAllUsers
            }
            val list = users ?: emptyList()
            callback(UserSummary(
                totalUsers = list.size,
                activeUsers = list.count { it.status == UserStatus.ACTIVE },
                inactiveUsers = list.count { it.status == UserStatus.INACTIVE },
                suspendedUsers = list.count { it.status == UserStatus.SUSPENDED },
                adminCount = list.count { it.role == UserRole.ADMIN || it.role == UserRole.SUPER_ADMIN },
                managerCount = list.count { it.role == UserRole.MANAGER },
                staffCount = list.count { it.role == UserRole.STAFF }
            ), null)
        }
    }

    override fun bulkActivate(userIds: List<String>, callback: (Boolean, String?) -> Unit) {
        val updates = userIds.associateWith { mapOf("status" to UserStatus.ACTIVE.name, "updatedAt" to System.currentTimeMillis()) }
        updates.forEach { (userId, update) -> usersRef.child(userId).updateChildren(update) }
        callback(true, null)
    }

    override fun bulkDeactivate(userIds: List<String>, callback: (Boolean, String?) -> Unit) {
        val updates = userIds.associateWith { mapOf("status" to UserStatus.INACTIVE.name, "updatedAt" to System.currentTimeMillis()) }
        updates.forEach { (userId, update) -> usersRef.child(userId).updateChildren(update) }
        callback(true, null)
    }

    override fun bulkDelete(userIds: List<String>, callback: (Boolean, String?) -> Unit) {
        userIds.forEach { userId -> usersRef.child(userId).removeValue() }
        callback(true, null)
    }

    // Seed data function for development/testing
    fun seedUsersData() {
        val seedData = listOf(
            AdminUserModel(
                userId = "admin001", name = "Super Admin", email = "admin@pharmatrack.com",
                phone = "+977 9801234567", role = UserRole.SUPER_ADMIN, status = UserStatus.ACTIVE,
                createdAt = System.currentTimeMillis()
            ),
            AdminUserModel(
                userId = "manager001", name = "Branch Manager", email = "manager@pharmatrack.com",
                phone = "+977 9812345678", role = UserRole.MANAGER, pharmacyId = "PH01",
                pharmacyName = "PharmaTrack Main", status = UserStatus.ACTIVE,
                createdAt = System.currentTimeMillis()
            ),
            AdminUserModel(
                userId = "staff001", name = "Sales Staff", email = "staff@pharmatrack.com",
                phone = "+977 9823456789", role = UserRole.STAFF, pharmacyId = "PH01",
                pharmacyName = "PharmaTrack Main", status = UserStatus.ACTIVE,
                createdAt = System.currentTimeMillis()
            )
        )
        seedData.forEach { user -> usersRef.child(user.userId).setValue(user) }
    }
}

class ActivityLogRepoImpl : ActivityLogRepo {
    private val database = FirebaseDatabase.getInstance()
    private val activitiesRef = database.getReference("activity_logs")

    override fun getActivities(
        page: Int,
        pageSize: Int,
        filter: ActivityFilter,
        callback: (PaginatedActivities?, String?) -> Unit
    ) {
        activitiesRef.addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                var filtered = snapshot.children.mapNotNull { it.getValue(ActivityModel::class.java) }
                    .sortedByDescending { it.timestamp }

                // Apply filters
                filter.userId?.let { userId -> filtered = filtered.filter { it.userId == userId } }
                filter.module?.let { module -> filtered = filtered.filter { it.module == module } }
                filter.action?.let { action -> filtered = filtered.filter { it.action == action } }
                filter.startDate?.let { start -> filtered = filtered.filter { it.timestamp >= start } }
                filter.endDate?.let { end -> filtered = filtered.filter { it.timestamp <= end } }
                if (filter.searchQuery.isNotBlank()) {
                    filtered = filtered.filter {
                        it.userName.contains(filter.searchQuery, ignoreCase = true) ||
                        it.description.contains(filter.searchQuery, ignoreCase = true)
                    }
                }

                val totalCount = filtered.size
                val totalPages = (totalCount + pageSize - 1) / pageSize
                val startIndex = (page - 1) * pageSize
                val endIndex = minOf(startIndex + pageSize, totalCount)
                val pagedItems = if (startIndex < totalCount) filtered.subList(startIndex, endIndex) else emptyList()

                callback(PaginatedActivities(
                    activities = pagedItems,
                    totalCount = totalCount,
                    currentPage = page,
                    totalPages = totalPages,
                    hasMore = page < totalPages
                ), null)
            }
            override fun onCancelled(error: DatabaseError) {
                callback(null, error.message)
            }
        })
    }

    override fun getActivityById(activityId: String, callback: (ActivityModel?, String?) -> Unit) {
        activitiesRef.child(activityId).addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val activity = snapshot.getValue(ActivityModel::class.java)
                callback(activity, if (activity == null) "Activity not found" else null)
            }
            override fun onCancelled(error: DatabaseError) {
                callback(null, error.message)
            }
        })
    }

    override fun getActivitiesByUser(userId: String, callback: (List<ActivityModel>?, String?) -> Unit) {
        activitiesRef.orderByChild("userId").equalTo(userId).addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val activities = snapshot.children.mapNotNull { it.getValue(ActivityModel::class.java) }
                callback(activities.sortedByDescending { it.timestamp }, null)
            }
            override fun onCancelled(error: DatabaseError) {
                callback(null, error.message)
            }
        })
    }

    override fun getActivitiesByModule(module: SystemModule, callback: (List<ActivityModel>?, String?) -> Unit) {
        activitiesRef.addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val activities = snapshot.children.mapNotNull { it.getValue(ActivityModel::class.java) }
                    .filter { it.module == module }
                callback(activities.sortedByDescending { it.timestamp }, null)
            }
            override fun onCancelled(error: DatabaseError) {
                callback(null, error.message)
            }
        })
    }

    override fun getActivitySummary(callback: (ActivitySummary?, String?) -> Unit) {
        activitiesRef.addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val activities = snapshot.children.mapNotNull { it.getValue(ActivityModel::class.java) }
                val today = Calendar.getInstance().apply {
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                }.timeInMillis

                callback(ActivitySummary(
                    totalActivities = activities.size,
                    todayActivities = activities.count { it.timestamp >= today },
                    loginCount = activities.count { it.action == ActivityAction.LOGIN },
                    createCount = activities.count { it.action == ActivityAction.CREATE },
                    updateCount = activities.count { it.action == ActivityAction.UPDATE },
                    deleteCount = activities.count { it.action == ActivityAction.DELETE }
                ), null)
            }
            override fun onCancelled(error: DatabaseError) {
                callback(null, error.message)
            }
        })
    }

    override fun logActivity(activity: ActivityModel, callback: (Boolean, String?) -> Unit) {
        val id = activity.activityId.ifEmpty { activitiesRef.push().key ?: return callback(false, "Failed to generate ID") }
        val activityToSave = activity.copy(activityId = id)
        activitiesRef.child(id).setValue(activityToSave).addOnCompleteListener {
            callback(it.isSuccessful, it.exception?.message)
        }
    }

    override fun exportActivities(
        filter: ActivityFilter,
        format: String,
        callback: (String?, String?) -> Unit
    ) {
        callback("/exports/activities_${System.currentTimeMillis()}.$format", null)
    }

    // Seed data function for development/testing
    fun seedActivityData() {
        val seedData = listOf(
            ActivityModel(
                activityId = "act001", userId = "admin001", userName = "Super Admin",
                userRole = UserRole.SUPER_ADMIN, action = ActivityAction.LOGIN,
                module = SystemModule.AUTHENTICATION, description = "User logged in to the system",
                ipAddress = "192.168.1.100", timestamp = System.currentTimeMillis()
            ),
            ActivityModel(
                activityId = "act002", userId = "admin001", userName = "Super Admin",
                userRole = UserRole.SUPER_ADMIN, action = ActivityAction.CREATE,
                module = SystemModule.INVENTORY, description = "Created new inventory item: Paracetamol 500mg",
                ipAddress = "192.168.1.100", timestamp = System.currentTimeMillis() - 3600000
            ),
            ActivityModel(
                activityId = "act003", userId = "manager001", userName = "Branch Manager",
                userRole = UserRole.MANAGER, action = ActivityAction.CREATE,
                module = SystemModule.SALES, description = "Created new sales order #SO-2024-0156",
                ipAddress = "192.168.1.105", timestamp = System.currentTimeMillis() - 7200000
            )
        )
        seedData.forEach { activity -> activitiesRef.child(activity.activityId).setValue(activity) }
    }
}

class SystemSettingsRepoImpl : SystemSettingsRepo {
    private val database = FirebaseDatabase.getInstance()
    private val settingsRef = database.getReference("system_settings")
    private val settingsKey = "global"

    override fun getSettings(callback: (SystemSettings?, String?) -> Unit) {
        settingsRef.child(settingsKey).addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val settings = snapshot.getValue(SystemSettings::class.java) ?: SystemSettings()
                callback(settings, null)
            }
            override fun onCancelled(error: DatabaseError) {
                callback(null, error.message)
            }
        })
    }

    override fun updateSettings(settings: SystemSettings, callback: (SystemSettings?, String?) -> Unit) {
        val updated = settings.copy(updatedAt = System.currentTimeMillis())
        settingsRef.child(settingsKey).setValue(updated).addOnCompleteListener {
            callback(if (it.isSuccessful) updated else null, it.exception?.message)
        }
    }

    override fun resetToDefault(callback: (SystemSettings?, String?) -> Unit) {
        val defaultSettings = SystemSettings()
        settingsRef.child(settingsKey).setValue(defaultSettings).addOnCompleteListener {
            callback(if (it.isSuccessful) defaultSettings else null, it.exception?.message)
        }
    }

    override fun toggleMaintenanceMode(enabled: Boolean, message: String?, callback: (Boolean, String?) -> Unit) {
        getSettings { current, error ->
            if (error != null) {
                callback(false, error)
                return@getSettings
            }
            val updated = (current ?: SystemSettings()).copy(
                maintenanceMode = enabled,
                maintenanceMessage = message ?: current?.maintenanceMessage ?: "",
                updatedAt = System.currentTimeMillis()
            )
            settingsRef.child(settingsKey).setValue(updated).addOnCompleteListener {
                callback(it.isSuccessful, it.exception?.message)
            }
        }
    }

    override fun triggerBackup(callback: (Boolean, String?) -> Unit) {
        getSettings { current, error ->
            if (error != null) {
                callback(false, error)
                return@getSettings
            }
            val updated = (current ?: SystemSettings()).copy(lastBackupTime = System.currentTimeMillis())
            settingsRef.child(settingsKey).setValue(updated).addOnCompleteListener {
                callback(it.isSuccessful, it.exception?.message)
            }
        }
    }

    override fun getLastBackupInfo(callback: (Long?, String?) -> Unit) {
        getSettings { settings, error ->
            if (error != null) callback(null, error)
            else callback(settings?.lastBackupTime, null)
        }
    }

    override fun testEmailNotification(email: String, callback: (Boolean, String?) -> Unit) {
        // Stub - in real implementation would send test email
        callback(true, null)
    }

    override fun testSmsNotification(phone: String, callback: (Boolean, String?) -> Unit) {
        // Stub - in real implementation would send test SMS
        callback(true, null)
    }

    // Seed data function for development/testing
    fun seedSettingsData() {
        val defaultSettings = SystemSettings(
            appName = "PharmaTrack",
            currency = "NPR",
            timezone = "Asia/Kathmandu",
            dateFormat = "dd/MM/yyyy",
            lowStockThreshold = 10,
            expiryAlertDays = 30,
            emailNotifications = true,
            smsNotifications = false,
            maintenanceMode = false,
            updatedAt = System.currentTimeMillis()
        )
        settingsRef.child(settingsKey).setValue(defaultSettings)
    }
}
