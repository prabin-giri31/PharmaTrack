package com.example.pharmatrack.model

/**
 * SuperAdmin Dashboard Models
 * Models for system-wide administration and oversight
 */

// ==================== ENUMS ====================

/**
 * User roles in the system
 */
enum class UserRole {
    SUPER_ADMIN,
    ADMIN,
    MANAGER,
    STAFF;

    fun displayName(): String = when (this) {
        SUPER_ADMIN -> "Super Admin"
        ADMIN -> "Admin"
        MANAGER -> "Manager"
        STAFF -> "Staff"
    }
}

/**
 * User account status
 */
enum class UserStatus {
    ACTIVE,
    INACTIVE,
    SUSPENDED;

    fun displayName(): String = name.lowercase().replaceFirstChar { it.uppercase() }
}

/**
 * Activity action types
 */
enum class ActivityAction {
    CREATE,
    UPDATE,
    DELETE,
    LOGIN,
    LOGOUT,
    VIEW,
    EXPORT,
    IMPORT,
    APPROVE,
    REJECT,
    SUSPEND,
    ACTIVATE;

    fun displayName(): String = name.lowercase().replaceFirstChar { it.uppercase() }
}

/**
 * System modules for activity tracking
 */
enum class SystemModule {
    DASHBOARD,
    INVENTORY,
    SALES,
    PURCHASE,
    PAYABLES,
    USERS,
    SETTINGS,
    REPORTS,
    AUTHENTICATION;

    fun displayName(): String = name.lowercase().replaceFirstChar { it.uppercase() }
}

/**
 * Backup frequency options
 */
enum class BackupFrequency {
    HOURLY,
    DAILY,
    WEEKLY,
    MONTHLY;

    fun displayName(): String = name.lowercase().replaceFirstChar { it.uppercase() }
}

/**
 * System health status
 */
enum class SystemHealthStatus {
    HEALTHY,
    WARNING,
    CRITICAL;

    fun displayName(): String = name.lowercase().replaceFirstChar { it.uppercase() }
}

// ==================== DASHBOARD MODELS ====================

/**
 * Dashboard summary statistics
 */
data class DashboardStats(
    val totalUsers: Int = 0,
    val activeUsers: Int = 0,
    val totalPharmacies: Int = 0,
    val totalSales: Double = 0.0,
    val totalRevenue: Double = 0.0,
    val recentActivities: List<ActivityModel> = emptyList(),
    val systemHealth: SystemHealth = SystemHealth(),
    val alertsCount: Int = 0
)

/**
 * System health information
 */
data class SystemHealth(
    val status: SystemHealthStatus = SystemHealthStatus.HEALTHY,
    val cpuUsage: Float = 0f,
    val memoryUsage: Float = 0f,
    val diskUsage: Float = 0f,
    val databaseStatus: String = "Connected",
    val lastBackup: Long = System.currentTimeMillis(),
    val uptime: Long = 0L // in milliseconds
)

/**
 * Sales trend data point
 */
data class SalesTrendPoint(
    val date: Long,
    val amount: Double,
    val orderCount: Int
)

/**
 * User growth data point
 */
data class UserGrowthPoint(
    val date: Long,
    val totalUsers: Int,
    val newUsers: Int
)

/**
 * Dashboard chart data
 */
data class DashboardChartData(
    val salesTrend: List<SalesTrendPoint> = emptyList(),
    val userGrowth: List<UserGrowthPoint> = emptyList()
)

/**
 * Alert model for system notifications
 */
data class SystemAlert(
    val id: String,
    val title: String,
    val message: String,
    val severity: AlertSeverity,
    val timestamp: Long,
    val isRead: Boolean = false
)

enum class AlertSeverity {
    INFO, WARNING, ERROR, CRITICAL
}

// ==================== USER MODELS ====================

/**
 * User model for user management
 */
data class AdminUserModel(
    val userId: String = "",
    val name: String = "",
    val email: String = "",
    val phone: String = "",
    val role: UserRole = UserRole.STAFF,
    val pharmacyId: String? = null,
    val pharmacyName: String? = null,
    val status: UserStatus = UserStatus.ACTIVE,
    val lastLogin: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val avatarUrl: String? = null
)

/**
 * User summary for lists
 */
data class UserSummary(
    val totalUsers: Int = 0,
    val activeUsers: Int = 0,
    val inactiveUsers: Int = 0,
    val suspendedUsers: Int = 0,
    val adminCount: Int = 0,
    val managerCount: Int = 0,
    val staffCount: Int = 0
)

/**
 * Create user request
 */
data class CreateUserRequest(
    val name: String,
    val email: String,
    val phone: String,
    val password: String,
    val role: UserRole,
    val pharmacyId: String?
)

/**
 * Update user request
 */
data class UpdateUserRequest(
    val name: String? = null,
    val email: String? = null,
    val phone: String? = null,
    val role: UserRole? = null,
    val pharmacyId: String? = null,
    val status: UserStatus? = null
)

// ==================== ACTIVITY MODELS ====================

/**
 * Activity log model
 */
data class ActivityModel(
    val activityId: String = "",
    val userId: String = "",
    val userName: String = "",
    val userRole: UserRole = UserRole.STAFF,
    val action: ActivityAction = ActivityAction.VIEW,
    val module: SystemModule = SystemModule.DASHBOARD,
    val description: String = "",
    val details: Map<String, String> = emptyMap(),
    val ipAddress: String = "",
    val userAgent: String = "",
    val timestamp: Long = System.currentTimeMillis()
)

/**
 * Activity filter parameters
 */
data class ActivityFilter(
    val userId: String? = null,
    val module: SystemModule? = null,
    val action: ActivityAction? = null,
    val startDate: Long? = null,
    val endDate: Long? = null,
    val searchQuery: String = ""
)

/**
 * Activity summary
 */
data class ActivitySummary(
    val totalActivities: Int = 0,
    val todayActivities: Int = 0,
    val loginCount: Int = 0,
    val createCount: Int = 0,
    val updateCount: Int = 0,
    val deleteCount: Int = 0
)

/**
 * Paginated activity response
 */
data class PaginatedActivities(
    val activities: List<ActivityModel> = emptyList(),
    val totalCount: Int = 0,
    val currentPage: Int = 1,
    val totalPages: Int = 1,
    val hasMore: Boolean = false
)

// ==================== SETTINGS MODELS ====================

/**
 * System settings model
 */
data class SystemSettings(
    // General Settings
    val appName: String = "PharmaTrack",
    val currency: String = "NPR",
    val currencySymbol: String = "Rs.",
    val timezone: String = "Asia/Kathmandu",
    val dateFormat: String = "dd/MM/yyyy",
    val timeFormat: String = "HH:mm",
    val language: String = "en",

    // Inventory Settings
    val lowStockThreshold: Int = 10,
    val criticalStockThreshold: Int = 5,
    val enableExpiryAlerts: Boolean = true,
    val expiryAlertDays: Int = 30,
    val stockAlertEnabled: Boolean = true,
    val autoReorderEnabled: Boolean = false,
    val reorderPoint: Int = 5,

    // Notification Settings
    val emailNotifications: Boolean = true,
    val smsNotifications: Boolean = false,
    val pushNotifications: Boolean = true,
    val lowStockAlerts: Boolean = true,
    val expiryAlerts: Boolean = true,
    val salesAlerts: Boolean = false,
    val notificationEmail: String = "",

    // Security Settings
    val sessionTimeout: Int = 30, // minutes (also used as sessionTimeoutMinutes)
    val requireTwoFactor: Boolean = false,
    val passwordMinLength: Int = 8,
    val passwordRequireSpecialChar: Boolean = true,
    val maxLoginAttempts: Int = 5,
    val lockoutDuration: Int = 15, // minutes
    val passwordExpiryDays: Int = 90,

    // Backup Settings
    val backupFrequency: BackupFrequency = BackupFrequency.DAILY,
    val autoBackup: Boolean = true,
    val backupRetentionDays: Int = 30,
    val lastBackupTime: Long? = null,

    // System Settings
    val maintenanceMode: Boolean = false,
    val maintenanceMessage: String = "System is under maintenance. Please try again later.",
    val debugMode: Boolean = false,
    val maxUploadSizeMB: Int = 10,

    // Updated timestamp
    val updatedAt: Long = System.currentTimeMillis()
) {
    // Aliases for different naming conventions used in UI
    val twoFactorAuthEnabled: Boolean get() = requireTwoFactor
    val sessionTimeoutMinutes: Int get() = sessionTimeout
}

/**
 * Settings group for UI organization
 */
enum class SettingsGroup {
    GENERAL,
    INVENTORY,
    NOTIFICATIONS,
    SECURITY,
    BACKUP,
    SYSTEM;

    fun displayName(): String = name.lowercase().replaceFirstChar { it.uppercase() }

    fun description(): String = when (this) {
        GENERAL -> "Basic app configuration"
        INVENTORY -> "Stock and inventory settings"
        NOTIFICATIONS -> "Alert and notification preferences"
        SECURITY -> "Security and authentication settings"
        BACKUP -> "Data backup configuration"
        SYSTEM -> "System maintenance options"
    }
}

// ==================== UI STATE MODELS ====================

/**
 * Dashboard UI state
 */
data class DashboardUiState(
    val isLoading: Boolean = true,
    val stats: DashboardStats? = null,
    val chartData: DashboardChartData? = null,
    val error: String? = null,
    val isRefreshing: Boolean = false
)

/**
 * User management UI state
 */
data class UserManagementUiState(
    val isLoading: Boolean = true,
    val users: List<AdminUserModel> = emptyList(),
    val filteredUsers: List<AdminUserModel> = emptyList(),
    val summary: UserSummary = UserSummary(),
    val selectedUser: AdminUserModel? = null,
    val searchQuery: String = "",
    val roleFilter: UserRole? = null,
    val statusFilter: UserStatus? = null,
    val error: String? = null,
    val isCreatingUser: Boolean = false,
    val isUpdatingUser: Boolean = false
)

/**
 * Activity logs UI state
 */
data class ActivityLogsUiState(
    val isLoading: Boolean = true,
    val activities: PaginatedActivities = PaginatedActivities(),
    val summary: ActivitySummary = ActivitySummary(),
    val filter: ActivityFilter = ActivityFilter(),
    val selectedActivity: ActivityModel? = null,
    val error: String? = null,
    val isExporting: Boolean = false
)

/**
 * Settings UI state
 */
data class SettingsUiState(
    val isLoading: Boolean = true,
    val settings: SystemSettings = SystemSettings(),
    val originalSettings: SystemSettings = SystemSettings(),
    val hasChanges: Boolean = false,
    val isSaving: Boolean = false,
    val error: String? = null,
    val successMessage: String? = null,
    val expandedGroup: SettingsGroup? = SettingsGroup.GENERAL
)
