package com.example.pharmatrack.repository

import com.example.pharmatrack.model.*

/**
 * SuperAdmin Dashboard Repository Interfaces
 */

/**
 * Repository for admin dashboard data
 */
interface SuperAdminDashboardRepo {
    /**
     * Get dashboard summary statistics
     */
    fun getDashboardStats(callback: (DashboardStats?, String?) -> Unit)

    /**
     * Get chart data for dashboard
     */
    fun getChartData(days: Int, callback: (DashboardChartData?, String?) -> Unit)

    /**
     * Get system health information
     */
    fun getSystemHealth(callback: (SystemHealth?, String?) -> Unit)

    /**
     * Get system alerts
     */
    fun getAlerts(callback: (List<SystemAlert>?, String?) -> Unit)

    /**
     * Mark alert as read
     */
    fun markAlertRead(alertId: String, callback: (Boolean, String?) -> Unit)

    /**
     * Refresh dashboard data
     */
    fun refreshDashboard(callback: (DashboardStats?, String?) -> Unit)
}

/**
 * Repository for user management
 */
interface UserManagementRepo {
    /**
     * Get all users
     */
    fun getAllUsers(callback: (List<AdminUserModel>?, String?) -> Unit)

    /**
     * Get user by ID
     */
    fun getUserById(userId: String, callback: (AdminUserModel?, String?) -> Unit)

    /**
     * Create new user
     */
    fun createUser(request: CreateUserRequest, callback: (AdminUserModel?, String?) -> Unit)

    /**
     * Update existing user
     */
    fun updateUser(userId: String, request: UpdateUserRequest, callback: (AdminUserModel?, String?) -> Unit)

    /**
     * Delete user
     */
    fun deleteUser(userId: String, callback: (Boolean, String?) -> Unit)

    /**
     * Suspend user
     */
    fun suspendUser(userId: String, callback: (AdminUserModel?, String?) -> Unit)

    /**
     * Activate user
     */
    fun activateUser(userId: String, callback: (AdminUserModel?, String?) -> Unit)

    /**
     * Get users by role
     */
    fun getUsersByRole(role: UserRole, callback: (List<AdminUserModel>?, String?) -> Unit)

    /**
     * Get users by status
     */
    fun getUsersByStatus(status: UserStatus, callback: (List<AdminUserModel>?, String?) -> Unit)

    /**
     * Search users
     */
    fun searchUsers(query: String, callback: (List<AdminUserModel>?, String?) -> Unit)

    /**
     * Get user summary statistics
     */
    fun getUserSummary(callback: (UserSummary?, String?) -> Unit)

    /**
     * Bulk activate users
     */
    fun bulkActivate(userIds: List<String>, callback: (Boolean, String?) -> Unit)

    /**
     * Bulk deactivate users
     */
    fun bulkDeactivate(userIds: List<String>, callback: (Boolean, String?) -> Unit)

    /**
     * Bulk delete users
     */
    fun bulkDelete(userIds: List<String>, callback: (Boolean, String?) -> Unit)
}

/**
 * Repository for activity logs
 */
interface ActivityLogRepo {
    /**
     * Get all activities with pagination
     */
    fun getActivities(
        page: Int,
        pageSize: Int,
        filter: ActivityFilter,
        callback: (PaginatedActivities?, String?) -> Unit
    )

    /**
     * Get activity by ID
     */
    fun getActivityById(activityId: String, callback: (ActivityModel?, String?) -> Unit)

    /**
     * Get activities by user
     */
    fun getActivitiesByUser(userId: String, callback: (List<ActivityModel>?, String?) -> Unit)

    /**
     * Get activities by module
     */
    fun getActivitiesByModule(module: SystemModule, callback: (List<ActivityModel>?, String?) -> Unit)

    /**
     * Get activity summary
     */
    fun getActivitySummary(callback: (ActivitySummary?, String?) -> Unit)

    /**
     * Log new activity
     */
    fun logActivity(activity: ActivityModel, callback: (Boolean, String?) -> Unit)

    /**
     * Export activities (stub)
     */
    fun exportActivities(
        filter: ActivityFilter,
        format: String,
        callback: (String?, String?) -> Unit // Returns file path or URL
    )
}

/**
 * Repository for system settings
 */
interface SystemSettingsRepo {
    /**
     * Get current system settings
     */
    fun getSettings(callback: (SystemSettings?, String?) -> Unit)

    /**
     * Update system settings
     */
    fun updateSettings(settings: SystemSettings, callback: (SystemSettings?, String?) -> Unit)

    /**
     * Reset settings to default
     */
    fun resetToDefault(callback: (SystemSettings?, String?) -> Unit)

    /**
     * Toggle maintenance mode
     */
    fun toggleMaintenanceMode(enabled: Boolean, message: String?, callback: (Boolean, String?) -> Unit)

    /**
     * Trigger manual backup
     */
    fun triggerBackup(callback: (Boolean, String?) -> Unit)

    /**
     * Get last backup info
     */
    fun getLastBackupInfo(callback: (Long?, String?) -> Unit)

    /**
     * Test email notification
     */
    fun testEmailNotification(email: String, callback: (Boolean, String?) -> Unit)

    /**
     * Test SMS notification
     */
    fun testSmsNotification(phone: String, callback: (Boolean, String?) -> Unit)
}
